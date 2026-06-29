package academic.controller;

import academic.database.DatabaseConnection;
import academic.model.Course;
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

public class ManageCoursesController {

    @FXML
    private TableView<Course> coursesTable;

    @FXML
    private TableColumn<Course, Integer> courseIdCol;

    @FXML
    private TableColumn<Course, String> courseCodeCol;

    @FXML
    private TableColumn<Course, String> courseNameCol;

    @FXML
    private TableColumn<Course, Integer> creditsCol;

    @FXML
    private TableColumn<Course, String> instructorNameCol;

    private ObservableList<Course> allCourses;

    @FXML
    public void initialize() {
        courseIdCol.setCellValueFactory(new PropertyValueFactory<>("courseId"));
        courseCodeCol.setCellValueFactory(new PropertyValueFactory<>("courseCode"));
        courseNameCol.setCellValueFactory(new PropertyValueFactory<>("courseName"));
        creditsCol.setCellValueFactory(new PropertyValueFactory<>("credits"));
        instructorNameCol.setCellValueFactory(new PropertyValueFactory<>("instructorName"));

        loadCourses();
    }

    @FXML
    private void loadCourses() {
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

            coursesTable.setItems(allCourses);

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

    @FXML
    private void showAddCourseDialog() {
        Dialog<Course> dialog = new Dialog<>();
        dialog.setTitle("Add New Course");
        dialog.setHeaderText("Enter course details");

        ButtonType addButtonType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField courseCode = new TextField();
        courseCode.setPromptText("Course Code");
        TextField courseName = new TextField();
        courseName.setPromptText("Course Name");
        TextField credits = new TextField();
        credits.setPromptText("Credits");

        ComboBox<User> instructorCombo = new ComboBox<>();
        loadInstructorsForComboBox(instructorCombo);

        grid.add(new Label("Course Code:"), 0, 0);
        grid.add(courseCode, 1, 0);
        grid.add(new Label("Course Name:"), 0, 1);
        grid.add(courseName, 1, 1);
        grid.add(new Label("Credits:"), 0, 2);
        grid.add(credits, 1, 2);
        grid.add(new Label("Instructor:"), 0, 3);
        grid.add(instructorCombo, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == addButtonType) {
                try {
                    int creditsValue = Integer.parseInt(credits.getText());
                    int instructorId = instructorCombo.getValue() != null ?
                                      instructorCombo.getValue().getUserId() : 0;
                    return new Course(courseCode.getText(), courseName.getText(),
                                    creditsValue, instructorId);
                } catch (NumberFormatException e) {
                    showAlert("Error", "Credits must be a number");
                    return null;
                }
            }
            return null;
        });

        Optional<Course> result = dialog.showAndWait();

        result.ifPresent(course -> {
            if (addCourse(course)) {
                showInfoAlert("Success", "Course added successfully!");
                loadCourses();
            }
        });
    }

    private void loadInstructorsForComboBox(ComboBox<User> comboBox) {
        ObservableList<User> instructors = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT USER_ID, USERNAME, FULL_NAME FROM USERS WHERE ROLE = 'INSTRUCTOR'";
            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            while (rs.next()) {
                User instructor = new User();
                instructor.setUserId(rs.getInt("USER_ID"));
                instructor.setUsername(rs.getString("USERNAME"));
                instructor.setFullName(rs.getString("FULL_NAME"));
                instructors.add(instructor);
            }

            comboBox.setItems(instructors);

            comboBox.setCellFactory(param -> new ListCell<User>() {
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

            comboBox.setButtonCell(new ListCell<User>() {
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
            System.err.println("Error loading instructors");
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

    private boolean addCourse(Course course) {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query = "INSERT INTO COURSES (COURSE_ID, COURSE_CODE, COURSE_NAME, CREDITS, INSTRUCTOR_ID) " +
                          "VALUES (COURSE_SEQ.NEXTVAL, ?, ?, ?, ?)";

            stmt = conn.prepareStatement(query);
            stmt.setString(1, course.getCourseCode());
            stmt.setString(2, course.getCourseName());
            stmt.setInt(3, course.getCredits());
            if (course.getInstructorId() > 0) {
                stmt.setInt(4, course.getInstructorId());
            } else {
                stmt.setNull(4, java.sql.Types.INTEGER);
            }

            int rowsInserted = stmt.executeUpdate();
            return rowsInserted > 0;

        } catch (SQLException e) {
            System.err.println("Error adding course");
            e.printStackTrace();
            showAlert("Error", "Error adding course: " + e.getMessage());
            return false;
        } finally {
            try {
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void deleteCourse() {
        Course selectedCourse = coursesTable.getSelectionModel().getSelectedItem();

        if (selectedCourse == null) {
            showAlert("Error", "Please select a course to delete");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete Course");
        confirm.setContentText("Are you sure you want to delete course: " + selectedCourse.getCourseName() + "?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = null;

            try {
                String query = "DELETE FROM COURSES WHERE COURSE_ID = ?";
                stmt = conn.prepareStatement(query);
                stmt.setInt(1, selectedCourse.getCourseId());

                int rowsDeleted = stmt.executeUpdate();

                if (rowsDeleted > 0) {
                    showInfoAlert("Success", "Course deleted successfully!");
                    loadCourses();
                }

            } catch (SQLException e) {
                System.err.println("Error deleting course");
                e.printStackTrace();
                showAlert("Error", "Error deleting course: " + e.getMessage());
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
    private void showEditCourseDialog() {
        Course selectedCourse = coursesTable.getSelectionModel().getSelectedItem();

        if (selectedCourse == null) {
            showAlert("Error", "Please select a course to edit");
            return;
        }

        Dialog<Course> dialog = new Dialog<>();
        dialog.setTitle("Edit Course");
        dialog.setHeaderText("Edit course details for: " + selectedCourse.getCourseCode());

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField courseCode = new TextField(selectedCourse.getCourseCode());
        courseCode.setPromptText("Course Code");
        TextField courseName = new TextField(selectedCourse.getCourseName());
        courseName.setPromptText("Course Name");
        TextField credits = new TextField(String.valueOf(selectedCourse.getCredits()));
        credits.setPromptText("Credits");

        ComboBox<User> instructorComboBox = new ComboBox<>();
        loadInstructorsForComboBox(instructorComboBox);

        for (User instructor : instructorComboBox.getItems()) {
            if (instructor.getUserId() == selectedCourse.getInstructorId()) {
                instructorComboBox.setValue(instructor);
                break;
            }
        }

        grid.add(new Label("Course Code:"), 0, 0);
        grid.add(courseCode, 1, 0);
        grid.add(new Label("Course Name:"), 0, 1);
        grid.add(courseName, 1, 1);
        grid.add(new Label("Credits:"), 0, 2);
        grid.add(credits, 1, 2);
        grid.add(new Label("Instructor:"), 0, 3);
        grid.add(instructorComboBox, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                Course updatedCourse = new Course();
                updatedCourse.setCourseId(selectedCourse.getCourseId());
                updatedCourse.setCourseCode(courseCode.getText());
                updatedCourse.setCourseName(courseName.getText());
                updatedCourse.setCredits(Integer.parseInt(credits.getText()));
                updatedCourse.setInstructorId(instructorComboBox.getValue() != null ?
                        instructorComboBox.getValue().getUserId() : 0);
                return updatedCourse;
            }
            return null;
        });

        Optional<Course> result = dialog.showAndWait();

        result.ifPresent(course -> {
            if (updateCourse(course)) {
                showInfoAlert("Success", "Course updated successfully!");
                loadCourses();
            }
        });
    }

    private boolean updateCourse(Course course) {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query = "UPDATE COURSES SET COURSE_CODE = ?, COURSE_NAME = ?, CREDITS = ?, INSTRUCTOR_ID = ? WHERE COURSE_ID = ?";
            stmt = conn.prepareStatement(query);
            stmt.setString(1, course.getCourseCode());
            stmt.setString(2, course.getCourseName());
            stmt.setInt(3, course.getCredits());
            stmt.setInt(4, course.getInstructorId());
            stmt.setInt(5, course.getCourseId());

            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            System.err.println("Error updating course");
            e.printStackTrace();
            showAlert("Error", "Error updating course: " + e.getMessage());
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
