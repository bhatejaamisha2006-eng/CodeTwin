import java.util.ArrayList;
import java.util.List;

public class Rohan {

    private final List<Integer> marks = new ArrayList<>();

    void add(int mark) {
        if (mark < 0 || mark > 100)
            throw new IllegalArgumentException("Mark out of range: " + mark);
        marks.add(mark);
    }

    double mean() {
        double total = 0;
        for (int mark : marks)
            total += mark;
        return marks.isEmpty() ? 0 : total / marks.size();
    }

    String band() {
        double m = mean();
        return m >= 75 ? "Distinction" : m >= 60 ? "First class" : m >= 40 ? "Pass" : "Fail";
    }

    public static void main(String[] args) {
        Rohan r = new Rohan();
        for (int mark : new int[] {88, 74, 69, 95, 80})
            r.add(mark);
        System.out.println(r.mean() + " " + r.band());
    }
}
