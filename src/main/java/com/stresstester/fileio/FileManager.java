package com.stresstester.fileio;

import com.stresstester.model.TestCase;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Centralises all file I/O for the stress tester.
 *
 * Workspace layout (created under the working directory):
 *   stress_workspace/
 *     input.txt              — current test case input
 *     brute_output.txt       — brute force output
 *     opt_output.txt         — optimized solution output
 *     failed_cases.txt       — all failed test cases (appended each run)
 *     classes/brute/         — compiled .class for brute solution
 *     classes/opt/           — compiled .class for optimized solution
 */
public class FileManager {

    private static final String WORKSPACE   = "stress_workspace";
    private static final String CLASSES_DIR = WORKSPACE + File.separator + "classes";

    private final Path workspaceDir;
    private final Path inputFile;
    private final Path bruteOutputFile;
    private final Path optOutputFile;
    private final Path failedCasesFile;
    private final Path bruteClassDir;
    private final Path optClassDir;

    public FileManager() throws IOException {
        workspaceDir     = Paths.get(WORKSPACE);
        inputFile        = workspaceDir.resolve("input.txt");
        bruteOutputFile  = workspaceDir.resolve("brute_output.txt");
        optOutputFile    = workspaceDir.resolve("opt_output.txt");
        failedCasesFile  = workspaceDir.resolve("failed_cases.txt");
        bruteClassDir    = Paths.get(CLASSES_DIR, "brute");
        optClassDir      = Paths.get(CLASSES_DIR, "opt");

        Files.createDirectories(workspaceDir);
        Files.createDirectories(bruteClassDir);
        Files.createDirectories(optClassDir);
    }

    // ─── write / read ────────────────────────────────────────────────────────

    public void writeInput(String content) throws IOException {
        Files.writeString(inputFile, content);
    }

    public void writeBruteOutput(String content) throws IOException {
        Files.writeString(bruteOutputFile, content);
    }

    public void writeOptOutput(String content) throws IOException {
        Files.writeString(optOutputFile, content);
    }

    /** Appends failed test cases to failed_cases.txt with a timestamp header. */
    public void appendFailedCase(TestCase tc) throws IOException {
        String separator = "=".repeat(60);
        String header = String.format(
            "%n%s%nFAILED TEST #%d  [%s]%n%s%n",
            separator, tc.getId(),
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
            separator
        );
        String body = String.format(
            "--- INPUT ---%n%s%n%n--- BRUTE OUTPUT ---%n%s%n%n--- OPTIMIZED OUTPUT ---%n%s%n",
            tc.getInput(),
            tc.getBruteOutput()      != null ? tc.getBruteOutput()      : "(none)",
            tc.getOptimizedOutput()  != null ? tc.getOptimizedOutput()  : "(none)"
        );
        if (tc.getErrorMessage() != null) {
            body += String.format("%n--- ERROR ---%n%s%n", tc.getErrorMessage());
        }
        Files.writeString(failedCasesFile, header + body,
            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Clears the failed cases log (call at the start of a new run). */
    public void clearFailedCases() throws IOException {
        Files.deleteIfExists(failedCasesFile);
    }

    // ─── accessors ───────────────────────────────────────────────────────────

    public File getBruteClassDir()    { return bruteClassDir.toFile(); }
    public File getOptClassDir()      { return optClassDir.toFile(); }
    public Path getWorkspaceDir()     { return workspaceDir; }
    public Path getInputFilePath()    { return inputFile; }
    public Path getFailedCasesPath()  { return failedCasesFile; }
    public String readInput() throws IOException { return Files.readString(inputFile); }

    /** Wipe and recreate class output directories (avoids stale .class files). */
    public void cleanClassDirs() throws IOException {
        deleteRecursive(bruteClassDir);
        deleteRecursive(optClassDir);
        Files.createDirectories(bruteClassDir);
        Files.createDirectories(optClassDir);
    }

    private void deleteRecursive(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (var stream = Files.walk(dir)) {
            stream.sorted((a, b) -> b.compareTo(a))
                  .forEach(p -> { try { Files.delete(p); } catch (IOException ignored) {} });
        }
    }
}
