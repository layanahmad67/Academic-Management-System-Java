package academic.util;

import java.io.*;
import java.util.ArrayList;
import java.util.List;


public class FileHandler {

 
    public static List<String[]> importStudentsFromCSV(String filePath) {
        List<String[]> students = new ArrayList<>();
        BufferedReader reader = null;

        try {
            reader = new BufferedReader(new FileReader(filePath));
            String line;

            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split(",");

                if (data.length == 4) {
                    students.add(data);
                } else {
                    System.err.println("Invalid line format: " + line);
                }
            }

            System.out.println("Imported " + students.size() + " students from file");

        } catch (FileNotFoundException e) {
            System.err.println("File not found: " + filePath);
            e.printStackTrace();
        } catch (IOException e) {
            System.err.println("Error reading file: " + filePath);
            e.printStackTrace();
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        return students;
    }

    public static boolean exportToFile(String content, String filePath) {
        BufferedWriter writer = null;

        try {
            writer = new BufferedWriter(new FileWriter(filePath));
            writer.write(content);
            System.out.println("File exported successfully to: " + filePath);
            return true;

        } catch (IOException e) {
            System.err.println("Error writing to file: " + filePath);
            e.printStackTrace();
            return false;
        } finally {
            try {
                if (writer != null) {
                    writer.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static String generateTranscript(String studentName, List<String> courses,
                                           List<String> grades, List<Integer> credits, double gpa) {
        StringBuilder transcript = new StringBuilder();

        transcript.append("==========================================\n");
        transcript.append("         ACADEMIC TRANSCRIPT\n");
        transcript.append("==========================================\n\n");
        transcript.append("Student Name: ").append(studentName).append("\n");
        transcript.append("Date: ").append(java.time.LocalDate.now()).append("\n\n");
        transcript.append("------------------------------------------\n");
        transcript.append(String.format("%-30s %-10s %-10s\n", "Course", "Grade", "Credits"));
        transcript.append("------------------------------------------\n");

        int totalCredits = 0;
        for (int i = 0; i < courses.size(); i++) {
            String course = courses.get(i);
            String grade = grades.get(i);
            int credit = credits.get(i);

            transcript.append(String.format("%-30s %-10s %-10d\n", course,
                                           (grade != null ? grade : "N/A"), credit));
            if (grade != null) {
                totalCredits += credit;
            }
        }

        transcript.append("------------------------------------------\n");
        transcript.append("Total Credits Earned: ").append(totalCredits).append("\n");
        transcript.append("GPA: ").append(GradeCalculator.formatGPA(gpa)).append("\n");
        transcript.append("==========================================\n");

        return transcript.toString();
    }

    public static List<String[]> importGradesFromCSV(String filePath) {
        List<String[]> grades = new ArrayList<>();
        BufferedReader reader = null;

        try {
            reader = new BufferedReader(new FileReader(filePath));
            String line;

            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split(",");

                if (data.length == 3) {
                    grades.add(data);
                } else {
                    System.err.println("Invalid line format: " + line);
                }
            }

            System.out.println("Imported " + grades.size() + " grade records from file");

        } catch (FileNotFoundException e) {
            System.err.println("File not found: " + filePath);
            e.printStackTrace();
        } catch (IOException e) {
            System.err.println("Error reading file: " + filePath);
            e.printStackTrace();
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        return grades;
    }

    public static String generateCourseReport(String courseCode, String courseName,
                                             List<String> students, List<String> grades) {
        StringBuilder report = new StringBuilder();

        report.append("==========================================\n");
        report.append("         COURSE REPORT\n");
        report.append("==========================================\n\n");
        report.append("Course: ").append(courseCode).append(" - ").append(courseName).append("\n");
        report.append("Date: ").append(java.time.LocalDate.now()).append("\n\n");
        report.append("------------------------------------------\n");
        report.append(String.format("%-30s %-10s\n", "Student Name", "Grade"));
        report.append("------------------------------------------\n");

        int countA = 0, countB = 0, countC = 0, countD = 0, countF = 0, countNull = 0;

        for (int i = 0; i < students.size(); i++) {
            String student = students.get(i);
            String grade = grades.get(i);

            report.append(String.format("%-30s %-10s\n", student,
                                       (grade != null ? grade : "Not Graded")));

            // Count grades
            if (grade == null) {
                countNull++;
            } else {
                switch (grade) {
                    case "A": countA++; break;
                    case "B": countB++; break;
                    case "C": countC++; break;
                    case "D": countD++; break;
                    case "F": countF++; break;
                }
            }
        }

        report.append("------------------------------------------\n");
        report.append("Statistics:\n");
        report.append("Total Students: ").append(students.size()).append("\n");
        report.append("A: ").append(countA).append("\n");
        report.append("B: ").append(countB).append("\n");
        report.append("C: ").append(countC).append("\n");
        report.append("D: ").append(countD).append("\n");
        report.append("F: ").append(countF).append("\n");
        report.append("Not Graded: ").append(countNull).append("\n");
        report.append("==========================================\n");

        return report.toString();
    }
}
