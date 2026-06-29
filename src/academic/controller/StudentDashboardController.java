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
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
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

public class StudentDashboardController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Button logoutButton;

    @FXML
    private VBox myCoursesView;

    @FXML
    private VBox myGradesView;

    @FXML
    private TableView<Course> coursesTable;

    @FXML
    private TableColumn<Course, String> courseCodeCol;

    @FXML
    private TableColumn<Course, String> courseNameCol;

    @FXML
    private TableColumn<Course, Integer> creditsCol;

    @FXML
    private TableColumn<Course, String> instructorCol;

    @FXML
    private TableView<Enrollment> gradesTable;

    @FXML
    private TableColumn<Enrollment, String> gradesCourseCodeCol;

    @FXML
    private TableColumn<Enrollment, String> gradesCourseNameCol;

    @FXML
    private TableColumn<Enrollment, String> gradeCol;

    @FXML
    private TableColumn<Enrollment, Integer> gradesCreditsCol;

    @FXML
    private Label gpaLabel;

    @FXML
    private Label creditsLabel;

    @FXML
    private VBox registerCoursesSection;

    @FXML
    private TableView<Course> allCoursesTable;

    @FXML
    private TableColumn<Course, String> regCourseCodeCol;

    @FXML
    private TableColumn<Course, String> regCourseNameCol;

    @FXML
    private TableColumn<Course, Integer> regCreditsCol;

    @FXML
    private TableColumn<Course, String> regInstructorCol;

    @FXML
    private TableColumn<Course, String> regStatusCol;

    @FXML
    private VBox chartsSection;

    @FXML
    private PieChart gradeDistributionChart;

    @FXML
    private BarChart<String, Number> creditsProgressChart;

    private User currentUser;

    @FXML
    public void initialize() {
        currentUser = LoginController.getCurrentUser();

        if (currentUser != null) {
            welcomeLabel.setText("Welcome, " + currentUser.getFullName());
        }

        courseCodeCol.setCellValueFactory(new PropertyValueFactory<>("courseCode"));
        courseNameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        creditsCol.setCellValueFactory(new PropertyValueFactory<>("credits"));
        instructorCol.setCellValueFactory(new PropertyValueFactory<>("instructorName"));

        gradesCourseCodeCol.setCellValueFactory(new PropertyValueFactory<>("courseCode"));
        gradesCourseNameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        gradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));
        gradesCreditsCol.setCellValueFactory(new PropertyValueFactory<>("credits"));

        regCourseCodeCol.setCellValueFactory(new PropertyValueFactory<>("courseCode"));
        regCourseNameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        regCreditsCol.setCellValueFactory(new PropertyValueFactory<>("credits"));
        regInstructorCol.setCellValueFactory(new PropertyValueFactory<>("instructorName"));
        regStatusCol.setCellValueFactory(new PropertyValueFactory<>("enrollmentStatus"));

        allCoursesTable.setRowFactory(tv -> new javafx.scene.control.TableRow<Course>() {
            @Override
            protected void updateItem(Course course, boolean empty) {
                super.updateItem(course, empty);
                if (empty || course == null) {
                    setStyle("");
                } else if ("Enrolled".equals(course.getEnrollmentStatus())) {
                    setStyle("-fx-background-color: #ffebee;"); // Red for enrolled
                } else {
                    setStyle("-fx-background-color: #e8f5e9;"); // Green for not enrolled
                }
            }
        });

        showMyCourses();
    }

    @FXML
    private void showMyCourses() {
        myCoursesView.setVisible(true);
        myCoursesView.setManaged(true);
        myGradesView.setVisible(false);
        myGradesView.setManaged(false);
        registerCoursesSection.setVisible(false);
        registerCoursesSection.setManaged(false);
        chartsSection.setVisible(false);
        chartsSection.setManaged(false);

        loadMyCourses();
    }

    @FXML
    private void showRegisterCourses() {
        myCoursesView.setVisible(false);
        myCoursesView.setManaged(false);
        myGradesView.setVisible(false);
        myGradesView.setManaged(false);
        registerCoursesSection.setVisible(true);
        registerCoursesSection.setManaged(true);
        chartsSection.setVisible(false);
        chartsSection.setManaged(false);

        loadAllCoursesWithStatus();  // Load all courses with enrollment status
    }

    @FXML
    private void showMyGrades() {
        myCoursesView.setVisible(false);
        myCoursesView.setManaged(false);
        myGradesView.setVisible(true);
        myGradesView.setManaged(true);
        registerCoursesSection.setVisible(false);
        registerCoursesSection.setManaged(false);
        chartsSection.setVisible(false);
        chartsSection.setManaged(false);

        loadMyGrades();
    }

    @FXML
    private void showProgressCharts() {
        myCoursesView.setVisible(false);
        myCoursesView.setManaged(false);
        myGradesView.setVisible(false);
        myGradesView.setManaged(false);
        registerCoursesSection.setVisible(false);
        registerCoursesSection.setManaged(false);
        chartsSection.setVisible(true);
        chartsSection.setManaged(true);

        loadProgressCharts();
    }

    private void loadMyCourses() {
        ObservableList<Course> courses = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT c.COURSE_ID, c.COURSE_CODE, c.COURSE_NAME, c.CREDITS, " +
                          "u.FULL_NAME as INSTRUCTOR_NAME " +
                          "FROM COURSES c " +
                          "JOIN ENROLLMENTS e ON c.COURSE_ID = e.COURSE_ID " +
                          "LEFT JOIN USERS u ON c.INSTRUCTOR_ID = u.USER_ID " +
                          "WHERE e.STUDENT_ID = ?";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            while (rs.next()) {
                Course course = new Course();
                course.setCourseId(rs.getInt("COURSE_ID"));
                course.setCourseCode(rs.getString("COURSE_CODE"));
                course.setCourseName(rs.getString("COURSE_NAME"));
                course.setCredits(rs.getInt("CREDITS"));
                course.setInstructorName(rs.getString("INSTRUCTOR_NAME"));
                courses.add(course);
            }

            coursesTable.setItems(courses);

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

    private void loadMyGrades() {
        ObservableList<Enrollment> enrollments = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT e.ENROLLMENT_ID, e.STUDENT_ID, e.COURSE_ID, e.GRADE, " +
                          "c.COURSE_CODE, c.COURSE_NAME, c.CREDITS " +
                          "FROM ENROLLMENTS e " +
                          "JOIN COURSES c ON e.COURSE_ID = c.COURSE_ID " +
                          "WHERE e.STUDENT_ID = ?";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            List<String> grades = new ArrayList<>();
            List<Integer> credits = new ArrayList<>();
            int totalCredits = 0;

            while (rs.next()) {
                Enrollment enrollment = new Enrollment();
                enrollment.setEnrollmentId(rs.getInt("ENROLLMENT_ID"));
                enrollment.setStudentId(rs.getInt("STUDENT_ID"));
                enrollment.setCourseId(rs.getInt("COURSE_ID"));
                enrollment.setGrade(rs.getString("GRADE"));
                enrollment.setCourseCode(rs.getString("COURSE_CODE"));
                enrollment.setCourseName(rs.getString("COURSE_NAME"));
                enrollment.setCredits(rs.getInt("CREDITS"));

                enrollments.add(enrollment);

                String grade = rs.getString("GRADE");
                int credit = rs.getInt("CREDITS");

                if (grade != null) {
                    grades.add(grade);
                    credits.add(credit);
                    totalCredits += credit;
                }
            }

            gradesTable.setItems(enrollments);

            String[] gradesArray = grades.toArray(new String[0]);
            int[] creditsArray = credits.stream().mapToInt(Integer::intValue).toArray();
            double gpa = GradeCalculator.calculateGPA(gradesArray, creditsArray);

            gpaLabel.setText("GPA: " + GradeCalculator.formatGPA(gpa));
            creditsLabel.setText("Total Credits Earned: " + totalCredits);

        } catch (SQLException e) {
            System.err.println("Error loading grades");
            e.printStackTrace();
            showAlert("Error", "Error loading grades");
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
    private void exportTranscript() {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT c.COURSE_NAME, e.GRADE, c.CREDITS " +
                          "FROM ENROLLMENTS e " +
                          "JOIN COURSES c ON e.COURSE_ID = c.COURSE_ID " +
                          "WHERE e.STUDENT_ID = ?";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            List<String> courses = new ArrayList<>();
            List<String> grades = new ArrayList<>();
            List<Integer> credits = new ArrayList<>();

            while (rs.next()) {
                courses.add(rs.getString("COURSE_NAME"));
                grades.add(rs.getString("GRADE"));
                credits.add(rs.getInt("CREDITS"));
            }

            String[] gradesArray = grades.stream()
                .filter(g -> g != null)
                .toArray(String[]::new);
            int[] creditsArray = new int[gradesArray.length];
            int idx = 0;
            for (int i = 0; i < grades.size(); i++) {
                if (grades.get(i) != null) {
                    creditsArray[idx++] = credits.get(i);
                }
            }

            double gpa = GradeCalculator.calculateGPA(gradesArray, creditsArray);

            String transcript = FileHandler.generateTranscript(
                currentUser.getFullName(), courses, grades, credits, gpa
            );

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Transcript");
            fileChooser.setInitialFileName("transcript_" + currentUser.getUsername() + ".txt");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
            );

            File file = fileChooser.showSaveDialog(logoutButton.getScene().getWindow());

            if (file != null) {
                boolean success = FileHandler.exportToFile(transcript, file.getAbsolutePath());
                if (success) {
                    showInfoAlert("Success", "Transcript exported successfully!");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error exporting transcript");
            e.printStackTrace();
            showAlert("Error", "Error exporting transcript");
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

    private void loadAllCoursesWithStatus() {
        ObservableList<Course> courses = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT c.COURSE_ID, c.COURSE_CODE, c.COURSE_NAME, c.CREDITS, " +
                          "u.FULL_NAME as INSTRUCTOR_NAME, " +
                          "CASE WHEN e.ENROLLMENT_ID IS NOT NULL THEN 'Enrolled' ELSE 'Not Enrolled' END as STATUS " +
                          "FROM COURSES c " +
                          "LEFT JOIN USERS u ON c.INSTRUCTOR_ID = u.USER_ID " +
                          "LEFT JOIN ENROLLMENTS e ON c.COURSE_ID = e.COURSE_ID AND e.STUDENT_ID = ? " +
                          "ORDER BY c.COURSE_CODE";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            while (rs.next()) {
                Course course = new Course();
                course.setCourseId(rs.getInt("COURSE_ID"));
                course.setCourseCode(rs.getString("COURSE_CODE"));
                course.setCourseName(rs.getString("COURSE_NAME"));
                course.setCredits(rs.getInt("CREDITS"));
                course.setInstructorName(rs.getString("INSTRUCTOR_NAME"));
                course.setEnrollmentStatus(rs.getString("STATUS"));
                courses.add(course);
            }

            allCoursesTable.setItems(courses);

        } catch (SQLException e) {
            System.err.println("Error loading courses with enrollment status");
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

    @FXML
    private void enrollInCourse() {
        Course selectedCourse = allCoursesTable.getSelectionModel().getSelectedItem();

        if (selectedCourse == null) {
            showAlert("Error", "Please select a course to enroll in");
            return;
        }

        if ("Enrolled".equals(selectedCourse.getEnrollmentStatus())) {
            showAlert("Error", "You are already enrolled in " + selectedCourse.getCourseCode() +
                     ". Please select a course with 'Not Enrolled' status.");
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String insertQuery = "INSERT INTO ENROLLMENTS (ENROLLMENT_ID, STUDENT_ID, COURSE_ID, GRADE) " +
                               "VALUES (ENROLLMENT_SEQ.NEXTVAL, ?, ?, NULL)";
            stmt = conn.prepareStatement(insertQuery);
            stmt.setInt(1, currentUser.getUserId());
            stmt.setInt(2, selectedCourse.getCourseId());

            int rowsInserted = stmt.executeUpdate();

            if (rowsInserted > 0) {
                showInfoAlert("Success", "Successfully enrolled in " + selectedCourse.getCourseCode() +
                             " - " + selectedCourse.getCourseName());
                loadAllCoursesWithStatus();
            }

        } catch (SQLException e) {
            System.err.println("Error enrolling in course");
            e.printStackTrace();
            showAlert("Error", "Error enrolling in course: " + e.getMessage());
        } finally {
            try {
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void dropFromCourse() {
        Course selectedCourse = allCoursesTable.getSelectionModel().getSelectedItem();

        if (selectedCourse == null) {
            showAlert("Error", "Please select a course to drop");
            return;
        }

        if ("Not Enrolled".equals(selectedCourse.getEnrollmentStatus())) {
            showAlert("Error", "You are not enrolled in " + selectedCourse.getCourseCode() +
                     ". Please select a course with 'Enrolled' status.");
            return;
        }

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Drop");
        confirmAlert.setHeaderText("Drop Course");
        confirmAlert.setContentText("Are you sure you want to drop " + selectedCourse.getCourseCode() +
                                   " - " + selectedCourse.getCourseName() + "?");

        if (confirmAlert.showAndWait().get() != ButtonType.OK) {
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String deleteQuery = "DELETE FROM ENROLLMENTS WHERE STUDENT_ID = ? AND COURSE_ID = ?";
            stmt = conn.prepareStatement(deleteQuery);
            stmt.setInt(1, currentUser.getUserId());
            stmt.setInt(2, selectedCourse.getCourseId());

            int rowsDeleted = stmt.executeUpdate();

            if (rowsDeleted > 0) {
                showInfoAlert("Success", "Successfully dropped from " + selectedCourse.getCourseCode());
                loadAllCoursesWithStatus();
            } else {
                showAlert("Error", "You are not enrolled in this course");
            }

        } catch (SQLException e) {
            System.err.println("Error dropping course");
            e.printStackTrace();
            showAlert("Error", "Error dropping course: " + e.getMessage());
        } finally {
            try {
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    private void loadProgressCharts() {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String gradeQuery = "SELECT GRADE, COUNT(*) as COUNT " +
                               "FROM ENROLLMENTS " +
                               "WHERE STUDENT_ID = ? AND GRADE IS NOT NULL " +
                               "GROUP BY GRADE";

            stmt = conn.prepareStatement(gradeQuery);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            ObservableList<PieChart.Data> pieChartData = FXCollections.observableArrayList();

            while (rs.next()) {
                String grade = rs.getString("GRADE");
                int count = rs.getInt("COUNT");
                pieChartData.add(new PieChart.Data(grade + " (" + count + ")", count));
            }

            gradeDistributionChart.setData(pieChartData);
            gradeDistributionChart.setTitle("Your Grade Distribution");

            rs.close();
            stmt.close();

            String creditsQuery = "SELECT " +
                                 "SUM(CASE WHEN e.GRADE IS NOT NULL THEN c.CREDITS ELSE 0 END) as EARNED, " +
                                 "SUM(CASE WHEN e.GRADE IS NULL THEN c.CREDITS ELSE 0 END) as IN_PROGRESS " +
                                 "FROM ENROLLMENTS e " +
                                 "JOIN COURSES c ON e.COURSE_ID = c.COURSE_ID " +
                                 "WHERE e.STUDENT_ID = ?";

            stmt = conn.prepareStatement(creditsQuery);
            stmt.setInt(1, currentUser.getUserId());
            rs = stmt.executeQuery();

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Credits");

            if (rs.next()) {
                int earned = rs.getInt("EARNED");
                int inProgress = rs.getInt("IN_PROGRESS");

                series.getData().add(new XYChart.Data<>("Earned", earned));
                series.getData().add(new XYChart.Data<>("In Progress", inProgress));

                int remaining = Math.max(0, 120 - (earned + inProgress));
                series.getData().add(new XYChart.Data<>("Remaining", remaining));
            }

            creditsProgressChart.getData().clear();
            creditsProgressChart.getData().add(series);
            creditsProgressChart.setTitle("Your Credits Progress");
            creditsProgressChart.setLegendVisible(false);

        } catch (SQLException e) {
            System.err.println("Error loading charts");
            e.printStackTrace();
            showAlert("Error", "Error loading progress charts: " + e.getMessage());
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }
}
