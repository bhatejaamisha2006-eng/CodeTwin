public class Kabir {

    public static void main(String[] args) {
        int[] m = {55, 73, 90, 62, 84};
        double a = avg(m);
        System.out.println("Average = " + a);
        System.out.println("Highest = " + maxMark(m));
        System.out.println("Grade = " + gradeOf(a));
    }

    static int maxMark(int[] m) {
        int max = m[0];
        for (int i = 1; i < m.length; i++) {
            if (m[i] > max) {
                max = m[i];
            }
        }
        return max;
    }

    static double avg(int[] m) {
        int s = 0;
        for (int i = 0; i < m.length; i++) {
            s += m[i];
        }
        return (double) s / m.length;
    }

    static char gradeOf(double a) {
        if (a >= 90) return 'A';
        else if (a >= 75) return 'B';
        else if (a >= 60) return 'C';
        else if (a >= 40) return 'D';
        return 'F';
    }
}
