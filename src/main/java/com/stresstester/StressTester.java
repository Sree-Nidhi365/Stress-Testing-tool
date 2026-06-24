package com.stresstester;

import com.stresstester.comparator.OutputComparator;
import com.stresstester.comparator.OutputComparator.CompareResult;
import com.stresstester.fileio.FileManager;
import com.stresstester.generator.TestCaseGenerator;
import com.stresstester.model.TestCase;
import com.stresstester.model.TestCase.InputType;
import com.stresstester.model.TestCase.Status;
import com.stresstester.runner.SolutionRunner;
import com.stresstester.runner.SolutionRunner.RunResult;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Core orchestrator for the stress testing pipeline.
 *
 * Pipeline per test case:
 *   1. Generate random input
 *   2. Write input to file
 *   3. Run brute force solution → capture output
 *   4. Run optimized solution  → capture output
 *   5. Compare outputs
 *   6. Log failures to disk
 *
 * Progress updates are pushed via a Consumer<TestCase> callback so the
 * GUI can update its table live without blocking the EDT.
 */
public class StressTester {

    private final File           bruteFile;
    private final File           optimizedFile;
    private final InputType      inputType;
    private final int            testCount;
    private final FileManager    fileManager;
    private final SolutionRunner runner;
    private final OutputComparator comparator;

    private volatile boolean stopRequested = false;

    public StressTester(File bruteFile, File optimizedFile, InputType inputType, int testCount)
            throws IOException {
        this.bruteFile     = bruteFile;
        this.optimizedFile = optimizedFile;
        this.inputType     = inputType;
        this.testCount     = testCount;
        this.fileManager   = new FileManager();
        this.runner        = new SolutionRunner();
        this.comparator    = new OutputComparator();
    }

    /**
     * Run the full stress test suite.
     *
     * @param onTestComplete called after each test case completes (on the calling thread)
     * @return list of all TestCase results
     */
    public List<TestCase> run(Consumer<TestCase> onTestComplete) throws IOException, InterruptedException {
        fileManager.clearFailedCases();
        fileManager.cleanClassDirs();

        // ── Compile both solutions once ───────────────────────────────────────
        String bruteCompileErr = runner.compile(bruteFile, fileManager.getBruteClassDir());
        if (!bruteCompileErr.isBlank()) {
            throw new IllegalStateException("Brute force compile error:\n" + bruteCompileErr);
        }

        String optCompileErr = runner.compile(optimizedFile, fileManager.getOptClassDir());
        if (!optCompileErr.isBlank()) {
            throw new IllegalStateException("Optimized solution compile error:\n" + optCompileErr);
        }

        String bruteClassName = classNameFrom(bruteFile);
        String optClassName   = classNameFrom(optimizedFile);

        TestCaseGenerator gen = new TestCaseGenerator(inputType);
        List<TestCase> results = new ArrayList<>();

        // ── Test loop ─────────────────────────────────────────────────────────
        for (int i = 1; i <= testCount && !stopRequested; i++) {
            String input = gen.generate();
            TestCase tc  = new TestCase(i, input);

            fileManager.writeInput(input);

            // Run brute force
            RunResult bruteResult = runner.run(bruteClassName, fileManager.getBruteClassDir(), input);
            tc.setBruteOutput(bruteResult.output);

            // Run optimized
            RunResult optResult = runner.run(optClassName, fileManager.getOptClassDir(), input);
            tc.setOptimizedOutput(optResult.output);

            // Handle runner errors
            if (!bruteResult.isSuccess() || !optResult.isSuccess()) {
                String errMsg = "";
                if (!bruteResult.isSuccess()) errMsg += "Brute: " + bruteResult.output + "\n";
                if (!optResult.isSuccess())   errMsg += "Opt: "   + optResult.output;
                tc.setStatus(Status.ERROR);
                tc.setErrorMessage(errMsg.trim());
                fileManager.appendFailedCase(tc);
            } else {
                // Compare
                CompareResult cmp = comparator.compare(bruteResult.output, optResult.output);
                fileManager.writeBruteOutput(bruteResult.output);
                fileManager.writeOptOutput(optResult.output);

                if (cmp.passed) {
                    tc.setStatus(Status.PASS);
                } else {
                    tc.setStatus(Status.FAIL);
                    tc.setErrorMessage(cmp.details);
                    fileManager.appendFailedCase(tc);
                }
            }

            results.add(tc);
            if (onTestComplete != null) onTestComplete.accept(tc);
        }

        return results;
    }

    /** Signal the test loop to stop after the current test case. */
    public void requestStop() { stopRequested = true; }

    public FileManager getFileManager() { return fileManager; }

    // ─── helpers ─────────────────────────────────────────────────────────────

    /** Derive the public class name from the .java filename. */
    private static String classNameFrom(File javaFile) {
        String name = javaFile.getName();
        return name.endsWith(".java") ? name.substring(0, name.length() - 5) : name;
    }
}
