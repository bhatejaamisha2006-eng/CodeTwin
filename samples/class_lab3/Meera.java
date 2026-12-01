import java.util.Arrays;

public class Meera {

    record Report(double average, int highest, String grade) { }

    static Report analyse(int[] marks) {
        double average = Arrays.stream(marks).average().orElse(0);
        int highest = Arrays.stream(marks).max().orElse(0);
        String grade = switch ((int) average / 10) {
            case 10, 9 -> "A";
            case 8, 7 -> "B";
            case 6 -> "C";
            case 5, 4 -> "D";
            default -> "F";
        };
        return new Report(average, highest, grade);
    }

    public static void main(String[] args) {
        Report report = analyse(new int[] {70, 85, 91, 66, 78});
        System.out.printf("Average %.2f, highest %d, grade %s%n",
                report.average(), report.highest(), report.grade());
    }
}
