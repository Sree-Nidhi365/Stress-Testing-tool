import java.util.Scanner;

/**
 * OPTIMIZED SOLUTION — Example: Maximum subarray sum (Kadane's algorithm).
 *
 * Algorithm: O(n) — single pass.
 * Replace the body of main() with YOUR optimized logic.
 *
 * Input format (ARRAY type):
 *   Line 1: N
 *   Line 2: N space-separated integers
 */
public class OptimizedSolution {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = sc.nextInt();

        // Kadane's algorithm
        int maxSum = a[0], cur = a[0];
        for (int i = 1; i < n; i++) {
            cur = Math.max(a[i], cur + a[i]);
            maxSum = Math.max(maxSum, cur);
        }

        System.out.println(maxSum+1);
    }
}
