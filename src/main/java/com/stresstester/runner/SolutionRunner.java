package com.stresstester.runner;

import java.io.*;
import java.nio.file.*;
import java.util.concurrent.*;

/**
 * Compiles a .java file and runs it with a given input, capturing stdout.
 *
 * Each run copies the source to the class output dir first, then compiles
 * from that copy — this guarantees we always compile the latest saved version
 * and avoids any stale .class caching issues on Windows.
 */
public class SolutionRunner {

    private static final int DEFAULT_TIMEOUT_SECONDS = 5;
    private final int timeoutSeconds;

    public SolutionRunner() { this(DEFAULT_TIMEOUT_SECONDS); }
    public SolutionRunner(int timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }

    // ── public API ────────────────────────────────────────────────────────────

    /**
     * Compile the given .java source file into outputDir.
     * The source is first copied into outputDir to ensure the compiler
     * reads the latest bytes from disk, not a cached version.
     */
    public String compile(File javaFile, File outputDir) throws IOException, InterruptedException {
        // 1. Read the source bytes right now
        byte[] sourceBytes = Files.readAllBytes(javaFile.toPath());

        // 2. Write them into the output dir (so javac reads from there)
        File localCopy = new File(outputDir, javaFile.getName());
        Files.write(localCopy.toPath(), sourceBytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

        // 3. Print first line so we can confirm in console what's being compiled
        String firstLine = new String(sourceBytes).lines()
            .filter(l -> !l.isBlank()).findFirst().orElse("(empty)");
        System.out.println("[compile] " + javaFile.getName() + " → first non-blank line: " + firstLine);
        System.out.println("[compile] source size: " + sourceBytes.length + " bytes");

        // 4. Compile the local copy
        ProcessBuilder pb = new ProcessBuilder(
            "javac", "-d", outputDir.getAbsolutePath(), localCopy.getAbsolutePath()
        );
        pb.redirectErrorStream(true);
        Process p = pb.start();
        String output = readStream(p.getInputStream());
        p.waitFor();

        if (!output.isBlank()) {
            System.out.println("[compile ERROR] " + javaFile.getName() + ": " + output);
        } else {
            System.out.println("[compile OK] " + javaFile.getName());
        }

        return output;
    }

    /**
     * Run a compiled class with the given input and return its stdout.
     */
    public RunResult run(String className, File classDir, String input)
            throws IOException, InterruptedException {

        ProcessBuilder pb = new ProcessBuilder("java", "-cp", classDir.getAbsolutePath(), className);
        pb.redirectErrorStream(false);
        Process p = pb.start();

        ExecutorService writer = Executors.newSingleThreadExecutor();
        writer.submit(() -> {
            try (OutputStream os = p.getOutputStream()) {
                os.write(input.getBytes());
                os.flush();
            } catch (IOException ignored) {}
        });
        writer.shutdown();

        Future<String> stdoutFuture = captureAsync(p.getInputStream());
        Future<String> stderrFuture = captureAsync(p.getErrorStream());

        boolean finished = p.waitFor(timeoutSeconds, TimeUnit.SECONDS);

        if (!finished) {
            p.destroyForcibly();
            return RunResult.timeout(timeoutSeconds);
        }

        String stdout, stderr;
        try {
            stdout = stdoutFuture.get(1, TimeUnit.SECONDS);
            stderr = stderrFuture.get(1, TimeUnit.SECONDS);
        } catch (ExecutionException | TimeoutException e) {
            stdout = "";
            stderr = "Output capture failed: " + e.getMessage();
        }

        int exitCode = p.exitValue();
        if (exitCode != 0) {
            return RunResult.runtimeError(stderr.isBlank() ? "Exit code " + exitCode : stderr);
        }
        return RunResult.success(stdout.trim());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private Future<String> captureAsync(InputStream is) {
        ExecutorService ex = Executors.newSingleThreadExecutor();
        Future<String> f = ex.submit(() -> readStream(is));
        ex.shutdown();
        return f;
    }

    private String readStream(InputStream is) throws IOException {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            return sb.toString().trim();
        }
    }

    // ── result value object ───────────────────────────────────────────────────

    public static class RunResult {
        public enum Kind { SUCCESS, RUNTIME_ERROR, TIMEOUT }

        public final Kind kind;
        public final String output;

        private RunResult(Kind kind, String output) { this.kind = kind; this.output = output; }

        public static RunResult success(String out)      { return new RunResult(Kind.SUCCESS, out); }
        public static RunResult runtimeError(String err) { return new RunResult(Kind.RUNTIME_ERROR, err); }
        public static RunResult timeout(int secs)        { return new RunResult(Kind.TIMEOUT, "TLE: exceeded " + secs + "s"); }

        public boolean isSuccess() { return kind == Kind.SUCCESS; }
    }
}
