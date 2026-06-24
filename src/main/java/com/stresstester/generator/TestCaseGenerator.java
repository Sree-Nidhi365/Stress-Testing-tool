package com.stresstester.generator;

import com.stresstester.model.TestCase.InputType;

import java.util.Random;

/**
 * Generates random test case inputs based on the selected input type.
 *
 * Output format per type:
 *   ARRAY  → first line: N, second line: N space-separated integers
 *   STRING → single line: random lowercase string
 *   MATRIX → first line: R C, then R lines each with C integers
 */
public class TestCaseGenerator {

    private final Random random;
    private final InputType inputType;

    // Configurable bounds — exposed for future settings panel
    private int minArraySize  = 1;
    private int maxArraySize  = 20;
    private int minValue      = -100;
    private int maxValue      = 100;
    private int minStringLen  = 1;
    private int maxStringLen  = 30;
    private int minRows       = 1;
    private int maxRows       = 5;
    private int minCols       = 1;
    private int maxCols       = 5;

    public TestCaseGenerator(InputType inputType) {
        this.inputType = inputType;
        this.random = new Random();
    }

    /** Generate one test case input string ready to be written to a file. */
    public String generate() {
        return switch (inputType) {
            case ARRAY  -> generateArray();
            case STRING -> generateString();
            case MATRIX -> generateMatrix();
        };
    }

    // ─── private generators ──────────────────────────────────────────────────

    private String generateArray() {
        int n = randInt(minArraySize, maxArraySize);
        StringBuilder sb = new StringBuilder();
        sb.append(n).append('\n');
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(' ');
            sb.append(randInt(minValue, maxValue));
        }
        return sb.toString();
    }

    private String generateString() {
        int len = randInt(minStringLen, maxStringLen);
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append((char) ('a' + random.nextInt(26)));
        }
        return sb.toString();
    }

    private String generateMatrix() {
        int r = randInt(minRows, maxRows);
        int c = randInt(minCols, maxCols);
        StringBuilder sb = new StringBuilder();
        sb.append(r).append(' ').append(c).append('\n');
        for (int i = 0; i < r; i++) {
            for (int j = 0; j < c; j++) {
                if (j > 0) sb.append(' ');
                sb.append(randInt(minValue, maxValue));
            }
            sb.append('\n');
        }
        return sb.toString().trim();
    }

    private int randInt(int min, int max) {
        return min + random.nextInt(max - min + 1);
    }

    // ─── fluent setters ──────────────────────────────────────────────────────

    public TestCaseGenerator arraySize(int min, int max)  { minArraySize = min; maxArraySize = max; return this; }
    public TestCaseGenerator valueRange(int min, int max) { minValue = min; maxValue = max; return this; }
    public TestCaseGenerator stringLen(int min, int max)  { minStringLen = min; maxStringLen = max; return this; }
    public TestCaseGenerator matrixRows(int min, int max) { minRows = min; maxRows = max; return this; }
    public TestCaseGenerator matrixCols(int min, int max) { minCols = min; maxCols = max; return this; }
}
