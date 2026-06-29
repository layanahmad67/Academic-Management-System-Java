package academic.util;

import academic.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

public class StatisticsGenerator {

    public static String generateSystemStatistics() {
        StringBuilder report = new StringBuilder();
        Connection conn = DatabaseConnection.getConnection();

        try {
            report.append("==========================================\n");
            report.append("    ACADEMIC SYSTEM STATISTICS\n");
            report.append("==========================================\n\n");
            report.append("Date: ").append(java.time.LocalDate.now()).append("\n\n");

            report.append("--- USER STATISTICS ---\n");
            report.append(getUserStatistics(conn));
            report.append("\n");

            report.append("--- COURSE STATISTICS ---\n");
            report.append(getCourseStatistics(conn));
            report.append("\n");

            report.append("--- ENROLLMENT STATISTICS ---\n");
            report.append(getEnrollmentStatistics(conn));
            report.append("\n");

            report.append("--- GRADE DISTRIBUTION ---\n");
            report.append(getGradeDistribution(conn));
            report.append("\n");

            report.append("--- PERFORMANCE ANALYTICS ---\n");
            report.append(getPerformanceAnalytics(conn));
            report.append("\n");

            report.append("==========================================\n");

        } catch (SQLException e) {
            System.err.println("Error generating statistics");
            e.printStackTrace();
            report.append("Error generating statistics: ").append(e.getMessage()).append("\n");
        }

        return report.toString();
    }

    private static String getUserStatistics(Connection conn) throws SQLException {
        StringBuilder stats = new StringBuilder();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT ROLE, COUNT(*) as COUNT FROM USERS GROUP BY ROLE";
            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            int totalUsers = 0;
            Map<String, Integer> userCounts = new HashMap<>();

            while (rs.next()) {
                String role = rs.getString("ROLE");
                int count = rs.getInt("COUNT");
                userCounts.put(role, count);
                totalUsers += count;
            }

            stats.append("Total Users: ").append(totalUsers).append("\n");
            stats.append("  - Students: ").append(userCounts.getOrDefault("STUDENT", 0)).append("\n");
            stats.append("  - Instructors: ").append(userCounts.getOrDefault("INSTRUCTOR", 0)).append("\n");
            stats.append("  - Administrators: ").append(userCounts.getOrDefault("ADMIN", 0)).append("\n");

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
        }

        return stats.toString();
    }

    private static String getCourseStatistics(Connection conn) throws SQLException {
        StringBuilder stats = new StringBuilder();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query1 = "SELECT COUNT(*) as TOTAL FROM COURSES";
            stmt = conn.prepareStatement(query1);
            rs = stmt.executeQuery();
            int totalCourses = 0;
            if (rs.next()) {
                totalCourses = rs.getInt("TOTAL");
            }
            rs.close();
            stmt.close();

            // Average credits
            String query2 = "SELECT AVG(CREDITS) as AVG_CREDITS FROM COURSES";
            stmt = conn.prepareStatement(query2);
            rs = stmt.executeQuery();
            double avgCredits = 0;
            if (rs.next()) {
                avgCredits = rs.getDouble("AVG_CREDITS");
            }
            rs.close();
            stmt.close();

            String query3 = "SELECT c.COURSE_CODE, c.COURSE_NAME, COUNT(e.ENROLLMENT_ID) as ENROLLED " +
                           "FROM COURSES c " +
                           "LEFT JOIN ENROLLMENTS e ON c.COURSE_ID = e.COURSE_ID " +
                           "GROUP BY c.COURSE_ID, c.COURSE_CODE, c.COURSE_NAME " +
                           "ORDER BY ENROLLED DESC";
            stmt = conn.prepareStatement(query3);
            rs = stmt.executeQuery();

            stats.append("Total Courses: ").append(totalCourses).append("\n");
            stats.append("Average Credits per Course: ").append(String.format("%.2f", avgCredits)).append("\n");
            stats.append("\nTop Enrolled Courses:\n");

            int count = 0;
            while (rs.next() && count < 5) {
                String code = rs.getString("COURSE_CODE");
                String name = rs.getString("COURSE_NAME");
                int enrolled = rs.getInt("ENROLLED");
                stats.append(String.format("  %d. %s - %s (%d students)\n",
                                          ++count, code, name, enrolled));
            }

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
        }

        return stats.toString();
    }

    private static String getEnrollmentStatistics(Connection conn) throws SQLException {
        StringBuilder stats = new StringBuilder();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query1 = "SELECT COUNT(*) as TOTAL FROM ENROLLMENTS";
            stmt = conn.prepareStatement(query1);
            rs = stmt.executeQuery();
            int totalEnrollments = 0;
            if (rs.next()) {
                totalEnrollments = rs.getInt("TOTAL");
            }
            rs.close();
            stmt.close();

            String query2 = "SELECT " +
                           "SUM(CASE WHEN GRADE IS NOT NULL THEN 1 ELSE 0 END) as GRADED, " +
                           "SUM(CASE WHEN GRADE IS NULL THEN 1 ELSE 0 END) as UNGRADED " +
                           "FROM ENROLLMENTS";
            stmt = conn.prepareStatement(query2);
            rs = stmt.executeQuery();

            int graded = 0, ungraded = 0;
            if (rs.next()) {
                graded = rs.getInt("GRADED");
                ungraded = rs.getInt("UNGRADED");
            }
            rs.close();
            stmt.close();

            String query3 = "SELECT AVG(ENROLLMENT_COUNT) as AVG_ENROLLMENTS " +
                           "FROM (SELECT STUDENT_ID, COUNT(*) as ENROLLMENT_COUNT " +
                           "FROM ENROLLMENTS GROUP BY STUDENT_ID)";
            stmt = conn.prepareStatement(query3);
            rs = stmt.executeQuery();

            double avgEnrollments = 0;
            if (rs.next()) {
                avgEnrollments = rs.getDouble("AVG_ENROLLMENTS");
            }

            stats.append("Total Enrollments: ").append(totalEnrollments).append("\n");
            stats.append("Graded Enrollments: ").append(graded).append("\n");
            stats.append("Pending Grades: ").append(ungraded).append("\n");
            stats.append("Average Enrollments per Student: ")
                 .append(String.format("%.2f", avgEnrollments)).append("\n");

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
        }

        return stats.toString();
    }

    private static String getGradeDistribution(Connection conn) throws SQLException {
        StringBuilder stats = new StringBuilder();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT GRADE, COUNT(*) as COUNT " +
                          "FROM ENROLLMENTS " +
                          "WHERE GRADE IS NOT NULL " +
                          "GROUP BY GRADE " +
                          "ORDER BY GRADE";

            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            Map<String, Integer> gradeCounts = new HashMap<>();
            int totalGraded = 0;

            while (rs.next()) {
                String grade = rs.getString("GRADE");
                int count = rs.getInt("COUNT");
                gradeCounts.put(grade, count);
                totalGraded += count;
            }

            stats.append("Total Graded Enrollments: ").append(totalGraded).append("\n");

            for (String grade : new String[]{"A", "B", "C", "D", "F"}) {
                int count = gradeCounts.getOrDefault(grade, 0);
                double percentage = totalGraded > 0 ? (count * 100.0 / totalGraded) : 0;
                stats.append(String.format("  %s: %d (%.1f%%)\n", grade, count, percentage));
            }

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
        }

        return stats.toString();
    }

    private static String getPerformanceAnalytics(Connection conn) throws SQLException {
        StringBuilder stats = new StringBuilder();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query1 = "SELECT AVG(CASE GRADE " +
                           "WHEN 'A' THEN 4.0 " +
                           "WHEN 'B' THEN 3.0 " +
                           "WHEN 'C' THEN 2.0 " +
                           "WHEN 'D' THEN 1.0 " +
                           "WHEN 'F' THEN 0.0 " +
                           "END) as SYSTEM_GPA " +
                           "FROM ENROLLMENTS " +
                           "WHERE GRADE IS NOT NULL";

            stmt = conn.prepareStatement(query1);
            rs = stmt.executeQuery();

            double systemGPA = 0;
            if (rs.next()) {
                systemGPA = rs.getDouble("SYSTEM_GPA");
            }
            rs.close();
            stmt.close();

            String query2 = "SELECT u.FULL_NAME, " +
                           "AVG(CASE e.GRADE " +
                           "WHEN 'A' THEN 4.0 " +
                           "WHEN 'B' THEN 3.0 " +
                           "WHEN 'C' THEN 2.0 " +
                           "WHEN 'D' THEN 1.0 " +
                           "WHEN 'F' THEN 0.0 " +
                           "END) as GPA " +
                           "FROM USERS u " +
                           "JOIN ENROLLMENTS e ON u.USER_ID = e.STUDENT_ID " +
                           "WHERE u.ROLE = 'STUDENT' AND e.GRADE IS NOT NULL " +
                           "GROUP BY u.USER_ID, u.FULL_NAME " +
                           "ORDER BY GPA DESC";

            stmt = conn.prepareStatement(query2);
            rs = stmt.executeQuery();

            stats.append("System-wide Average GPA: ")
                 .append(String.format("%.2f", systemGPA)).append("\n");
            stats.append("\nTop Performing Students:\n");

            int count = 0;
            while (rs.next() && count < 5) {
                String name = rs.getString("FULL_NAME");
                double gpa = rs.getDouble("GPA");
                stats.append(String.format("  %d. %s - GPA: %.2f\n", ++count, name, gpa));
            }

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
        }

        return stats.toString();
    }


    public static String generateDepartmentReport(String departmentName) {
        return "Department reports feature coming soon...";
    }


    public static String generateTrendAnalysis() {
        return "Trend analysis feature coming soon...\n" +
               "(Would show GPA trends over semesters, enrollment patterns, etc.)";
    }
}
