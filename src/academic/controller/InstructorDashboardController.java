package academic.controller;

import academic.database.DatabaseConnection;
import academic.model.Course;
import academic.model.Enrollment;
import academic.model.User;
import academic.util.FileHandler;
import academic.util.GradeCalculator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;


public class InstructorDashboardController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Button logoutButton;

    @FXML
    private Label contentTitle;

    @FXML
    private TableView<Course> coursesTable;

    @FXML
    private TableColumn<Course, String> courseCodeCol;

    @FXML
    private TableColumn<Course, String> courseNameCol;

    @FXML
    private TableColumn<Course, Integer> creditsCol;

    @FXML
    private TableColumn<Course, Integer> enrolledCol;

    @FXML
    private VBox manageGradesSection;

    @FXML
    private ComboBox<Course> courseComboBox;

    @FXML
    private TableView<Enrollment> studentsTable;

    @FXML
    private TableColumn<Enrollment, String> studentNameCol;

    @FXML
    private TableColumn<Enrollment, String> studentGradeCol;

    @FXML
    private ComboBox<String> gradeComboBox;

    @FXML
    private Label totalStudentsLabel;

    @FXML
    private Label gradedStudentsLabel;

    @FXML
    private Label avgGradeLabel;

    private User currentUser;
    private ObservableList<Course> instructorCourses;

    @FXML
    public void initialize() {
        currentUser = LoginController.getCurrentUser();

        if (currentUser != null) {
            welcomeLabel.setText("Welcome, " + currentUser.getFullName());
        }

        courseCodeCol.setCellValueFactory(new PropertyValueFactory<>("courseCode"));
        courseNameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        creditsCol.setCellValueFactory(new PropertyValueFactory<>("credits"));
        enrolledCol.setCellValueFactory(new PropertyValueFactory<>("enrolled"));

        studentNameCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        studentGradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));

        gradeComboBox.getItems().addAll("A", "B", "C", "D", "F");

        showMyCourses();
    }

    @FXML
    private void showMyCourses() {
        contentTitle.setText("My Courses");
        coursesTable.setVisible(true);
        manageGradesSection.setVisible(false);

        loadInstructorCourses();
    }

    @FXML
    private void showManageGrades() {
        contentTitle.setText("Manage Grades");
        coursesTable.setVisible(false);
        manageGradesSection.setVisible(true);

        loadCoursesForComboBox();
    }

    private void loadInstructorCourses() {
        instructorCourses = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT c.COURSE_ID, c.COURSE_CODE, c.COURSE_NAME, c.CREDITS, " +
                          "COUNT(e.ENROLLMENT_ID) as ENROLLED_COUNT " +
                          "FROM COURSES c " +
                          "LEFT JOIN ENROLLMENTS e ON c.COURSE_ID = e.COURSE_ID " +
                          "WHERE c.INSTRUCTOR_ID = ? " +
                          "GROUP BY c.COURSE_ID, c.COURSE_CODE, c.COURSE_NAME, c.CREDITS";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            while (rs.next()) {
                Course course = new Course();
                course.setCourseId(rs.getInt("COURSE_ID"));
                course.setCourseCode(rs.getString("COURSE_CODE"));
                course.setCourseName(rs.getString("COURSE_NAME"));
                course.setCredits(rs.getInt("CREDITS"));
                course.setInstructorId(currentUser.getUserId());
                course.setEnrolled(rs.getInt("ENROLLED_COUNT"));
                instructorCourses.add(course);
            }

            coursesTable.setItems(instructorCourses);

        } catch (SQLException e) {
            System.err.println("Error loading courses");
            e.printStackTrace();
            showAlert("Error", "Error loading courses");
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void loadCoursesForComboBox() {
        if (instructorCourses == null) {
            loadInstructorCourses();
        }

        courseComboBox.setItems(instructorCourses);

        courseComboBox.setCellFactory(param -> new ListCell<Course>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                if (empty || course == null) {
                    setText(null);
                } else {
                    setText(course.getCourseCode() + " - " + course.getCourseName());
                }
            }
        });

        courseComboBox.setButtonCell(new ListCell<Course>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                if (empty || course == null) {
                    setText(null);
                } else {
                    setText(course.getCourseCode() + " - " + course.getCourseName());
                }
            }
        });
    }

    @FXML
    private void loadStudentsForCourse() {
        Course selectedCourse = courseComboBox.getValue();

        if (selectedCourse == null) {
            return;
        }

        ObservableList<Enrollment> students = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT e.ENROLLMENT_ID, e.STUDENT_ID, e.COURSE_ID, e.GRADE, " +
                          "u.FULL_NAME as STUDENT_NAME " +
                          "FROM ENROLLMENTS e " +
                          "JOIN USERS u ON e.STUDENT_ID = u.USER_ID " +
                          "WHERE e.COURSE_ID = ?";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, selectedCourse.getCourseId());
            rs = stmt.executeQuery();

            while (rs.next()) {
                Enrollment enrollment = new Enrollment();
                enrollment.setEnrollmentId(rs.getInt("ENROLLMENT_ID"));
                enrollment.setStudentId(rs.getInt("STUDENT_ID"));
                enrollment.setCourseId(rs.getInt("COURSE_ID"));
                enrollment.setGrade(rs.getString("GRADE"));
                enrollment.setStudentName(rs.getString("STUDENT_NAME"));
                students.add(enrollment);
            }

            studentsTable.setItems(students);
            updateStatistics(students);

        } catch (SQLException e) {
            System.err.println("Error loading students");
            e.printStackTrace();
            showAlert("Error", "Error loading students");
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void updateGrade() {
        Enrollment selectedEnrollment = studentsTable.getSelectionModel().getSelectedItem();
        String newGrade = gradeComboBox.getValue();

        if (selectedEnrollment == null) {
            showAlert("Error", "Please select a student");
            return;
        }

        if (newGrade == null) {
            showAlert("Error", "Please select a grade");
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query = "UPDATE ENROLLMENTS SET GRADE = ? WHERE ENROLLMENT_ID = ?";

            stmt = conn.prepareStatement(query);
            stmt.setString(1, newGrade);
            stmt.setInt(2, selectedEnrollment.getEnrollmentId());

            int rowsUpdated = stmt.executeUpdate();

            if (rowsUpdated > 0) {
                showInfoAlert("Success", "Grade updated successfully!");
                loadStudentsForCourse(); // Refresh table
                gradeComboBox.setValue(null); // Clear selection
            }

        } catch (SQLException e) {
            System.err.println("Error updating grade");
            e.printStackTrace();
            showAlert("Error", "Error updating grade");
        } finally {
            try {
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void updateStatistics(ObservableList<Enrollment> students) {
        int totalStudents = students.size();
        int gradedStudents = 0;
        double totalGradePoints = 0;

        for (Enrollment enrollment : students) {
            if (enrollment.getGrade() != null) {
                gradedStudents++;
                totalGradePoints += GradeCalculator.getGradePoints(enrollment.getGrade());
            }
        }

        totalStudentsLabel.setText("Total Students: " + totalStudents);
        gradedStudentsLabel.setText("Graded: " + gradedStudents);

        if (gradedStudents > 0) {
            double avgGrade = totalGradePoints / gradedStudents;
            avgGradeLabel.setText("Average Grade Points: " + String.format("%.2f", avgGrade));
        } else {
            avgGradeLabel.setText("Average Grade: N/A");
        }
    }

    @FXML
    private void exportCourseReport() {
        Course selectedCourse = courseComboBox.getValue();

        if (selectedCourse == null) {
            showAlert("Error", "Please select a course first");
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT u.FULL_NAME, e.GRADE " +
                          "FROM ENROLLMENTS e " +
                          "JOIN USERS u ON e.STUDENT_ID = u.USER_ID " +
                          "WHERE e.COURSE_ID = ?";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, selectedCourse.getCourseId());
            rs = stmt.executeQuery();

            List<String> students = new ArrayList<>();
            List<String> grades = new ArrayList<>();

            while (rs.next()) {
                students.add(rs.getString("FULL_NAME"));
                grades.add(rs.getString("GRADE"));
            }

            String report = FileHandler.generateCourseReport(
                selectedCourse.getCourseCode(),
                selectedCourse.getCourseName(),
                students,
                grades
            );

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Course Report");
            fileChooser.setInitialFileName("report_" + selectedCourse.getCourseCode() + ".txt");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
            );

            File file = fileChooser.showSaveDialog(logoutButton.getScene().getWindow());

            if (file != null) {
                boolean success = FileHandler.exportToFile(report, file.getAbsolutePath());
                if (success) {
                    showInfoAlert("Success", "Report exported successfully!");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error exporting report");
            e.printStackTrace();
            showAlert("Error", "Error exporting report");
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/resources/fxml/login.fxml"));
            Parent root = loader.load();

            Stage stage = (Stage) logoutButton.getScene().getWindow();
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Academic Management System - Login");
            stage.show();

        } catch (Exception e) {
            System.err.println("Error during logout");
            e.printStackTrace();
        }
    }

    @FXML
    private void importGrades() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select CSV File");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        File file = fileChooser.showOpenDialog(logoutButton.getScene().getWindow());

        if (file != null) {
            List<String[]> grades = FileHandler.importGradesFromCSV(file.getAbsolutePath());
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmtUser = null;
            PreparedStatement stmtCourse = null;
            PreparedStatement stmtUpdate = null;
            ResultSet rsUser = null;
            ResultSet rsCourse = null;

            int successCount = 0;
            int errorCount = 0;

            for (String[] gradeData : grades) {
                try {
                    String username = gradeData[0].trim();
                    String courseCode = gradeData[1].trim();
                    String grade = gradeData[2].trim().toUpperCase();

                    if (!grade.matches("[ABCDF]")) {
                        System.err.println("Invalid grade '" + grade + "' for user " + username);
                        errorCount++;
                        continue;
                    }

                    String userQuery = "SELECT USER_ID FROM USERS WHERE USERNAME = ? AND ROLE = 'STUDENT'";
                    stmtUser = conn.prepareStatement(userQuery);
                    stmtUser.setString(1, username);
                    rsUser = stmtUser.executeQuery();

                    if (!rsUser.next()) {
                        System.err.println("Student not found: " + username);
                        errorCount++;
                        continue;
                    }
                    int studentId = rsUser.getInt("USER_ID");
                    rsUser.close();
                    stmtUser.close();

                    String courseQuery = "SELECT COURSE_ID FROM COURSES WHERE COURSE_CODE = ?";
                    stmtCourse = conn.prepareStatement(courseQuery);
                    stmtCourse.setString(1, courseCode);
                    rsCourse = stmtCourse.executeQuery();

                    if (!rsCourse.next()) {
                        System.err.println("Course not found: " + courseCode);
                        errorCount++;
                        continue;
                    }
                    int courseId = rsCourse.getInt("COURSE_ID");
                    rsCourse.close();
                    stmtCourse.close();

                    String updateQuery = "UPDATE ENROLLMENTS SET GRADE = ? " +
                                        "WHERE STUDENT_ID = ? AND COURSE_ID = ?";
                    stmtUpdate = conn.prepareStatement(updateQuery);
                    stmtUpdate.setString(1, grade);
                    stmtUpdate.setInt(2, studentId);
                    stmtUpdate.setInt(3, courseId);

                    int rowsUpdated = stmtUpdate.executeUpdate();
                    if (rowsUpdated > 0) {
                        successCount++;
                    } else {
                        System.err.println("Enrollment not found for " + username + " in " + courseCode);
                        errorCount++;
                    }
                    stmtUpdate.close();

                } catch (SQLException e) {
                    System.err.println("Error importing grade: " + e.getMessage());
                    errorCount++;
                }
            }

            try {
                if (rsUser != null) rsUser.close();
                if (rsCourse != null) rsCourse.close();
                if (stmtUser != null) stmtUser.close();
                if (stmtCourse != null) stmtCourse.close();
                if (stmtUpdate != null) stmtUpdate.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }

            String message = "Import Complete!\n" +
                           "Successfully imported: " + successCount + "\n" +
                           "Errors: " + errorCount + "\n" +
                           "Total records: " + grades.size();

            showInfoAlert("Import Complete", message);

            if (courseComboBox.getValue() != null) {
                loadStudentsForCourse();
            }
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfoAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
