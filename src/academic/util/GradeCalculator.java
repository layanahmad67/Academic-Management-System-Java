package academic.util;

public class GradeCalculator {

    public static double getGradePoints(String grade) {
        if (grade == null) {
            return 0.0;
        }

        switch (grade.toUpperCase()) {
            case "A":
                return 4.0;
            case "B":
                return 3.0;
            case "C":
                return 2.0;
            case "D":
                return 1.0;
            case "F":
                return 0.0;
            default:
                return 0.0;
        }
    }

    public static double calculateGPA(String[] grades, int[] credits) {
        if (grades == null || credits == null || grades.length != credits.length) {
            return 0.0;
        }

        double totalPoints = 0.0;
        int totalCredits = 0;

        for (int i = 0; i < grades.length; i++) {
            if (grades[i] != null) {
                totalPoints += getGradePoints(grades[i]) * credits[i];
                totalCredits += credits[i];
            }
        }

        if (totalCredits == 0) {
            return 0.0;
        }

        return totalPoints / totalCredits;
    }

    public static String formatGPA(double gpa) {
        return String.format("%.2f", gpa);
    }

    public static boolean isPassing(String grade) {
        if (grade == null) {
            return false;
        }
        return !grade.equalsIgnoreCase("F");
    }
}
