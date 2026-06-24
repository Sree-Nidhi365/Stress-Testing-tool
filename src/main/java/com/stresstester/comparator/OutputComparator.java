package com.stresstester.comparator;

/**
 * Compares two solution outputs and produces a verdict.
 *
 * Normalization applied before comparison:
 *   - Leading/trailing whitespace stripped per line
 *   - Multiple consecutive spaces collapsed to one
 *   - Blank trailing lines ignored
 *   - Case-insensitive comparison (configurable)
 */
public class OutputComparator {

    private final boolean caseInsensitive;

    public OutputComparator() {
        this(false);
    }

    public OutputComparator(boolean caseInsensitive) {
        this.caseInsensitive = caseInsensitive;
    }

    // ─── public API ──────────────────────────────────────────────────────────

    public CompareResult compare(String bruteOutput, String optimizedOutput) {
        if (bruteOutput == null || optimizedOutput == null) {
            return CompareResult.fail("One or both outputs are null");
        }

        String[] bruteLines = normalize(bruteOutput);
        String[] optLines   = normalize(optimizedOutput);

        if (bruteLines.length != optLines.length) {
            return CompareResult.fail(String.format(
                "Line count mismatch: brute=%d, optimized=%d",
                bruteLines.length, optLines.length
            ));
        }

        for (int i = 0; i < bruteLines.length; i++) {
            String b = bruteLines[i];
            String o = optLines[i];
            boolean eq = caseInsensitive ? b.equalsIgnoreCase(o) : b.equals(o);
            if (!eq) {
                return CompareResult.fail(String.format(
                    "Mismatch on line %d:\n  Brute:     \"%s\"\n  Optimized: \"%s\"",
                    i + 1, b, o
                ));
            }
        }

        return CompareResult.pass();
    }

    // ─── helpers ─────────────────────────────────────────────────────────────

    private String[] normalize(String output) {
        return output.lines()
            .map(line -> line.strip().replaceAll("\\s+", " "))
            .filter(line -> !line.isEmpty())
            .toArray(String[]::new);
    }

    // ─── result ──────────────────────────────────────────────────────────────

    public static class CompareResult {
        public final boolean passed;
        public final String  details; // null when passed

        private CompareResult(boolean passed, String details) {
            this.passed  = passed;
            this.details = details;
        }

        public static CompareResult pass()              { return new CompareResult(true, null); }
        public static CompareResult fail(String reason) { return new CompareResult(false, reason); }
    }
}
