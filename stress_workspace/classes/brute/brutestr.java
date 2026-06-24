import java.util.*;

public class brutestr {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        String s = sc.nextLine().trim();

        String reversed = new StringBuilder(s).reverse().toString();
        System.out.println(s.equals(reversed));
    }
}