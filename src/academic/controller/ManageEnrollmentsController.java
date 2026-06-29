package academic.controller;

import academic.database.DatabaseConnection;
import academic.model.Course;
import academic.model.Enrollment;
import academic.model.User;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class ManageEnrollmentsController {

    @FXML
    private ComboBox<User> studentComboBox;

    @FXML
    private ComboBox<Course> courseComboBox;

    @FXML
    private TableView<Enrollment> enrollmentsTable;

    @FXML
    private TableColumn<Enrollment, Integer> enrollIdCol;

    @FXML
    private TableColumn<Enrollment, String> enrollStudentCol;

    @FXML
    private TableColumn<Enrollment, String> enrollCourseCol;

    @FXML
    private TableColumn<Enrollment, String> enrollGradeCol;

    private ObservableList<User> allStudents;
    private ObservableList<Course> allCourses;

    @FXML
    public void initialize() {
        enrollIdCol.setCellValueFactory(new PropertyValueFactory<>("enrollmentId"));
        enrollStudentCol.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        enrollCourseCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        enrollGradeCol.setCellValueFactory(new PropertyValueFactory<>("grade"));

        loadStudentsForComboBox();
        loadCoursesForComboBox();
        loadEnrollments();
    }

    private void loadStudentsForComboBox() {
        allStudents = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT USER_ID, USERNAME, FULL_NAME FROM USERS WHERE ROLE = 'STUDENT'";
            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            while (rs.next()) {
                User student = new User();
                student.setUserId(rs.getInt("USER_ID"));
                student.setUsername(rs.getString("USERNAME"));
                student.setFullName(rs.getString("FULL_NAME"));
                allStudents.add(student);
            }

            studentComboBox.setItems(allStudents);

            studentComboBox.setCellFactory(param -> new ListCell<User>() {
                @Override
                protected void updateItem(User user, boolean empty) {
                    super.updateItem(user, empty);
                    if (empty || user == null) {
                        setText(null);
                    } else {
                        setText(user.getFullName());
                    }
                }
            });

            studentComboBox.setButtonCell(new ListCell<User>() {
                @Override
                protected void updateItem(User user, boolean empty) {
                    super.updateItem(user, empty);
                    if (empty || user == null) {
                        setText(null);
                    } else {
                        setText(user.getFullName());
                    }
                }
            });

        } catch (SQLException e) {
            System.err.println("Error loading students");
            e.printStackTrace();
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
        allCourses = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT c.COURSE_ID, c.COURSE_CODE, c.COURSE_NAME, c.CREDITS, " +
                          "c.INSTRUCTOR_ID, u.FULL_NAME as INSTRUCTOR_NAME " +
                          "FROM COURSES c " +
                          "LEFT JOIN USERS u ON c.INSTRUCTOR_ID = u.USER_ID";

            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            while (rs.next()) {
                Course course = new Course();
                course.setCourseId(rs.getInt("COURSE_ID"));
                course.setCourseCode(rs.getString("COURSE_CODE"));
                course.setCourseName(rs.getString("COURSE_NAME"));
                course.setCredits(rs.getInt("CREDITS"));
                course.setInstructorId(rs.getInt("INSTRUCTOR_ID"));
                course.setInstructorName(rs.getString("INSTRUCTOR_NAME"));
                allCourses.add(course);
            }

            courseComboBox.setItems(allCourses);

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

        } catch (SQLException e) {
            System.err.println("Error loading courses");
            e.printStackTrace();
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
    private void loadEnrollments() {
        ObservableList<Enrollment> enrollments = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT e.ENROLLMENT_ID, e.STUDENT_ID, e.COURSE_ID, e.GRADE, " +
                          "u.FULL_NAME as STUDENT_NAME, c.COURSE_NAME " +
                          "FROM ENROLLMENTS e " +
                          "JOIN USERS u ON e.STUDENT_ID = u.USER_ID " +
                          "JOIN COURSES c ON e.COURSE_ID = c.COURSE_ID";

            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            while (rs.next()) {
                Enrollment enrollment = new Enrollment();
                enrollment.setEnrollmentId(rs.getInt("ENROLLMENT_ID"));
                enrollment.setStudentId(rs.getInt("STUDENT_ID"));
                enrollment.setCourseId(rs.getInt("COURSE_ID"));
                enrollment.setGrade(rs.getString("GRADE"));
                enrollment.setStudentName(rs.getString("STUDENT_NAME"));
                enrollment.setCourseName(rs.getString("COURSE_NAME"));
                enrollments.add(enrollment);
            }

            enrollmentsTable.setItems(enrollments);

        } catch (SQLException e) {
            System.err.println("Error loading enrollments");
            e.printStackTrace();
            showAlert("Error", "Error loading enrollments");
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
    private void enrollStudent() {
        User selectedStudent = studentComboBox.getValue();
        Course selectedCourse = courseComboBox.getValue();

        if (selectedStudent == null || selectedCourse == null) {
            showAlert("Error", "Please select both student and course");
            return;
        }

        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query = "INSERT INTO ENROLLMENTS (ENROLLMENT_ID, STUDENT_ID, COURSE_ID, GRADE) " +
                          "VALUES (ENROLLMENT_SEQ.NEXTVAL, ?, ?, NULL)";

            stmt = conn.prepareStatement(query);
            stmt.setInt(1, selectedStudent.getUserId());
            stmt.setInt(2, selectedCourse.getCourseId());

            int rowsInserted = stmt.executeUpdate();

            if (rowsInserted > 0) {
                showInfoAlert("Success", "Student enrolled successfully!");
                loadEnrollments();
            }

        } catch (SQLException e) {
            System.err.println("Error enrolling student");
            e.printStackTrace();
            showAlert("Error", "Error enrolling student: " + e.getMessage());
        } finally {
            try {
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void dropStudent() {
        Enrollment selectedEnrollment = enrollmentsTable.getSelectionModel().getSelectedItem();

        if (selectedEnrollment == null) {
            showAlert("Error", "Please select an enrollment to drop");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Drop");
        confirm.setHeaderText("Drop Student");
        confirm.setContentText("Are you sure you want to drop this enrollment?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = null;

            try {
                String query = "DELETE FROM ENROLLMENTS WHERE ENROLLMENT_ID = ?";
                stmt = conn.prepareStatement(query);
                stmt.setInt(1, selectedEnrollment.getEnrollmentId());

                int rowsDeleted = stmt.executeUpdate();

                if (rowsDeleted > 0) {
                    showInfoAlert("Success", "Enrollment dropped successfully!");
                    loadEnrollments();
                }

            } catch (SQLException e) {
                System.err.println("Error dropping enrollment");
                e.printStackTrace();
                showAlert("Error", "Error dropping enrollment: " + e.getMessage());
            } finally {
                try {
                    if (stmt != null) stmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    @FXML
    private void showUpdateGradeDialog() {
        Enrollment selectedEnrollment = enrollmentsTable.getSelectionModel().getSelectedItem();

        if (selectedEnrollment == null) {
            showAlert("Error", "Please select an enrollment to update grade");
            return;
        }

        Dialog<String> dialog = new Dialog<>();
        dialog.setTitle("Update Grade");
        dialog.setHeaderText("Update grade for: " + selectedEnrollment.getStudentName() +
                           " in " + selectedEnrollment.getCourseName());

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        ComboBox<String> gradeComboBox = new ComboBox<>();
        gradeComboBox.getItems().addAll("A", "B", "C", "D", "F");
        if (selectedEnrollment.getGrade() != null) {
            gradeComboBox.setValue(selectedEnrollment.getGrade());
        }

        grid.add(new Label("Grade:"), 0, 0);
        grid.add(gradeComboBox, 1, 0);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                return gradeComboBox.getValue();
            }
            return null;
        });

        Optional<String> result = dialog.showAndWait();

        result.ifPresent(grade -> {
            if (updateEnrollmentGrade(selectedEnrollment.getEnrollmentId(), grade)) {
                showInfoAlert("Success", "Grade updated successfully!");
                loadEnrollments();
            }
        });
    }

    private boolean updateEnrollmentGrade(int enrollmentId, String grade) {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query = "UPDATE ENROLLMENTS SET GRADE = ? WHERE ENROLLMENT_ID = ?";
            stmt = conn.prepareStatement(query);
            stmt.setString(1, grade);
            stmt.setInt(2, enrollmentId);

            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            System.err.println("Error updating grade");
            e.printStackTrace();
            showAlert("Error", "Error updating grade: " + e.getMessage());
            return false;
        } finally {
            try {
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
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
