import java.util.Scanner;

public class Sneha {

    static double calcAverage(int[] arr) {
        int sum = 0;
        for (int i = 0; i < arr.length; i++) {
            sum += arr[i];
        }
        return (double) sum / arr.length;
    }

    static char calcGrade(double avg) {
        if (avg >= 90) return 'A';
        else if (avg >= 75) return 'B';
        else if (avg >= 60) return 'C';
        else if (avg >= 40) return 'D';
        return 'F';
    }

    static int countAbove(int[] arr, double limit) {
        int count = 0;
        for (int value : arr)
            if (value > limit)
                count++;
        return count;
    }

    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        System.out.print("How many subjects? ");
        int n = in.nextInt();
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) {
            System.out.print("Mark " + (i + 1) + ": ");
            arr[i] = in.nextInt();
        }
        double avg = calcAverage(arr);
        System.out.println("Average " + avg + ", grade " + calcGrade(avg));
        System.out.println(countAbove(arr, avg) + " subjects above average");
        in.close();
    }
}
