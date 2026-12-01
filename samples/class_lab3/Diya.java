/*
 * Lab 3 - Marks Report
 * Author: Diya
 * This program calculates the average, grade and top score.
 */
public class Diya
{
    // finds the mean of all scores
    static double findMean(int[] scores)
    {
        int total = 0;
        for (int k = 0; k < scores.length; k++)
        {
            total += scores[k];   // add each score
        }
        return (double) total / scores.length;
    }

    // converts mean to a letter grade
    static char letterGrade(double mean)
    {
        if (mean >= 85) return 'A';
        else if (mean >= 70) return 'B';
        else if (mean >= 55) return 'C';
        else if (mean >= 35) return 'D';
        return 'F';
    }

    // returns the best score
    static int topScore(int[] scores)
    {
        int best = scores[0];
        for (int k = 1; k < scores.length; k++)
        {
            if (scores[k] > best)
            {
                best = scores[k];
            }
        }
        return best;
    }

    public static void main(String[] args)
    {
        int[] scores = {81, 67, 95, 72, 88};
        double mean = findMean(scores);
        System.out.println("Mean marks: " + mean);
        System.out.println("Letter grade: " + letterGrade(mean));
        System.out.println("Top score: " + topScore(scores));
    }
}
