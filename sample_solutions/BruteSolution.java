import java.util.Scanner;

/**
 * BRUTE FORCE SOLUTION — Example: Find the maximum subarray sum.
 *
 * Algorithm: O(n²) naive — check every subarray.
 * Replace the body of main() with YOUR brute force logic.
 * The stress tester feeds input via stdin.
 *
 * Input format (ARRAY type):
 *   Line 1: N (array size)
 *   Line 2: N space-separated integers
 */
public class BruteSolution {

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int n = sc.nextInt();
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = sc.nextInt();

        // O(n²) brute force: try every subarray
        int maxSum = Integer.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            int cur = 0;
            for (int j = i; j < n; j++) {
                cur += a[j];
                maxSum = Math.max(maxSum, cur);
            }
        }

        System.out.println(maxSum);
    }
}
