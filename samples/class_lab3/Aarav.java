// Lab 3: student marks report
public class Aarav {

    static double average(int[] marks) {
        int sum = 0;
        for (int i = 0; i < marks.length; i++) {
            sum += marks[i];
        }
        return (double) sum / marks.length;
    }

    static char grade(double avg) {
        if (avg >= 90) return 'A';
        else if (avg >= 75) return 'B';
        else if (avg >= 60) return 'C';
        else if (avg >= 40) return 'D';
        return 'F';
    }

    static int highest(int[] marks) {
        int max = marks[0];
        for (int i = 1; i < marks.length; i++) {
            if (marks[i] > max) {
                max = marks[i];
            }
        }
        return max;
    }

    public static void main(String[] args) {
        int[] marks = {78, 92, 65, 88, 71};
        double avg = average(marks);
        System.out.println("Average: " + avg);
        System.out.println("Grade: " + grade(avg));
        System.out.println("Highest: " + highest(marks));
    }
}
