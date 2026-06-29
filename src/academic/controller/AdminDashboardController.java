package academic.controller;

import academic.database.DatabaseConnection;
import academic.model.User;
import academic.util.FileHandler;
import academic.util.StatisticsGenerator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;


public class AdminDashboardController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Button logoutButton;

    @FXML
    private Label contentTitle;

    @FXML
    private StackPane contentContainer;

    @FXML
    private VBox usersSection;

    @FXML
    private TableView<User> usersTable;

    @FXML
    private TableColumn<User, Integer> userIdCol;

    @FXML
    private TableColumn<User, String> usernameCol;

    @FXML
    private TableColumn<User, String> fullNameCol;

    @FXML
    private TableColumn<User, String> roleCol;

    @FXML
    private TableColumn<User, String> emailCol;

    @FXML
    private VBox importExportSection;

    private User currentUser;

    @FXML
    public void initialize() {
        currentUser = LoginController.getCurrentUser();

        if (currentUser != null) {
            welcomeLabel.setText("Welcome, " + currentUser.getFullName());
        }

        userIdCol.setCellValueFactory(new PropertyValueFactory<>("userId"));
        usernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));
        fullNameCol.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        roleCol.setCellValueFactory(new PropertyValueFactory<>("role"));
        emailCol.setCellValueFactory(new PropertyValueFactory<>("email"));

        showManageUsers();
    }

    
    @FXML
    private void showManageUsers() {
        contentTitle.setText("Manage Users");
        usersSection.setVisible(true);
        usersSection.setManaged(true);
        importExportSection.setVisible(false);
        importExportSection.setManaged(false);

        loadUsers();
    }

    @FXML
    private void showManageCourses() {
        contentTitle.setText("Manage Courses");
        loadView("/resources/fxml/manage_courses.fxml");
    }

    @FXML
    private void showManageEnrollments() {
        contentTitle.setText("Manage Enrollments");
        loadView("/resources/fxml/manage_enrollments.fxml");
    }

    @FXML
    private void showImportExport() {
        contentTitle.setText("Import / Export");
        usersSection.setVisible(false);
        usersSection.setManaged(false);
        importExportSection.setVisible(true);
        importExportSection.setManaged(true);
    }

    private void loadView(String fxmlPath) {
        try {
            usersSection.setVisible(false);
            usersSection.setManaged(false);
            importExportSection.setVisible(false);
            importExportSection.setManaged(false);

            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();

            contentContainer.getChildren().removeIf(node ->
                node != usersSection && node != importExportSection);
            contentContainer.getChildren().add(view);

        } catch (Exception e) {
            System.err.println("Error loading view: " + fxmlPath);
            e.printStackTrace();
            showAlert("Error", "Error loading view: " + e.getMessage());
        }
    }

    @FXML
    private void loadUsers() {
        ObservableList<User> users = FXCollections.observableArrayList();
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT USER_ID, USERNAME, PASSWORD, FULL_NAME, ROLE, EMAIL FROM USERS";
            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            while (rs.next()) {
                User user = new User(
                    rs.getInt("USER_ID"),
                    rs.getString("USERNAME"),
                    rs.getString("PASSWORD"),
                    rs.getString("FULL_NAME"),
                    rs.getString("ROLE"),
                    rs.getString("EMAIL")
                );
                users.add(user);
            }

            usersTable.setItems(users);

        } catch (SQLException e) {
            System.err.println("Error loading users");
            e.printStackTrace();
            showAlert("Error", "Error loading users");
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
    private void showAddUserDialog() {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Add New User");
        dialog.setHeaderText("Enter user details");

        ButtonType addButtonType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField username = new TextField();
        username.setPromptText("Username");
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        TextField fullName = new TextField();
        fullName.setPromptText("Full Name");
        ComboBox<String> role = new ComboBox<>();
        role.getItems().addAll("STUDENT", "INSTRUCTOR", "ADMIN");
        role.setPromptText("Select Role");
        TextField email = new TextField();
        email.setPromptText("Email");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(username, 1, 0);
        grid.add(new Label("Password:"), 0, 1);
        grid.add(password, 1, 1);
        grid.add(new Label("Full Name:"), 0, 2);
        grid.add(fullName, 1, 2);
        grid.add(new Label("Role:"), 0, 3);
        grid.add(role, 1, 3);
        grid.add(new Label("Email:"), 0, 4);
        grid.add(email, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == addButtonType) {
                return new User(username.getText(), password.getText(), fullName.getText(),
                               role.getValue(), email.getText());
            }
            return null;
        });

        Optional<User> result = dialog.showAndWait();

        result.ifPresent(user -> {
            if (addUser(user)) {
                showInfoAlert("Success", "User added successfully!");
                loadUsers();
            }
        });
    }

    private boolean addUser(User user) {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query = "INSERT INTO USERS (USER_ID, USERNAME, PASSWORD, FULL_NAME, ROLE, EMAIL) " +
                          "VALUES (USER_SEQ.NEXTVAL, ?, ?, ?, ?, ?)";

            stmt = conn.prepareStatement(query);
            stmt.setString(1, user.getUsername());
            stmt.setString(2, user.getPassword());
            stmt.setString(3, user.getFullName());
            stmt.setString(4, user.getRole());
            stmt.setString(5, user.getEmail());

            int rowsInserted = stmt.executeUpdate();
            return rowsInserted > 0;

        } catch (SQLException e) {
            System.err.println("Error adding user");
            e.printStackTrace();
            showAlert("Error", "Error adding user: " + e.getMessage());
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
    private void deleteUser() {
        User selectedUser = usersTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            showAlert("Error", "Please select a user to delete");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete User");
        confirm.setContentText("Are you sure you want to delete user: " + selectedUser.getFullName() + "?");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            Connection conn = DatabaseConnection.getConnection();
            PreparedStatement stmt = null;

            try {
                String query = "DELETE FROM USERS WHERE USER_ID = ?";
                stmt = conn.prepareStatement(query);
                stmt.setInt(1, selectedUser.getUserId());

                int rowsDeleted = stmt.executeUpdate();

                if (rowsDeleted > 0) {
                    showInfoAlert("Success", "User deleted successfully!");
                    loadUsers();
                }

            } catch (SQLException e) {
                System.err.println("Error deleting user");
                e.printStackTrace();
                showAlert("Error", "Error deleting user: " + e.getMessage());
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
    private void showEditUserDialog() {
        User selectedUser = usersTable.getSelectionModel().getSelectedItem();

        if (selectedUser == null) {
            showAlert("Error", "Please select a user to edit");
            return;
        }

        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Edit User");
        dialog.setHeaderText("Edit user details for: " + selectedUser.getUsername());

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        TextField username = new TextField(selectedUser.getUsername());
        username.setPromptText("Username");
        username.setDisable(true); // Username cannot be changed
        TextField fullName = new TextField(selectedUser.getFullName());
        fullName.setPromptText("Full Name");
        ComboBox<String> role = new ComboBox<>();
        role.getItems().addAll("STUDENT", "INSTRUCTOR", "ADMIN");
        role.setValue(selectedUser.getRole());
        TextField email = new TextField(selectedUser.getEmail() != null ? selectedUser.getEmail() : "");
        email.setPromptText("Email");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(username, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(fullName, 1, 1);
        grid.add(new Label("Role:"), 0, 2);
        grid.add(role, 1, 2);
        grid.add(new Label("Email:"), 0, 3);
        grid.add(email, 1, 3);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                User updatedUser = new User();
                updatedUser.setUserId(selectedUser.getUserId());
                updatedUser.setUsername(username.getText());
                updatedUser.setPassword(null); // Password not changed in edit
                updatedUser.setFullName(fullName.getText());
                updatedUser.setRole(role.getValue());
                updatedUser.setEmail(email.getText());
                return updatedUser;
            }
            return null;
        });

        Optional<User> result = dialog.showAndWait();

        result.ifPresent(user -> {
            if (updateUser(user)) {
                showInfoAlert("Success", "User updated successfully!");
                loadUsers();
            }
        });
    }

    private boolean updateUser(User user) {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;

        try {
            String query;
            if (user.getPassword() != null) {
                query = "UPDATE USERS SET FULL_NAME = ?, ROLE = ?, EMAIL = ?, PASSWORD = ? WHERE USER_ID = ?";
                stmt = conn.prepareStatement(query);
                stmt.setString(1, user.getFullName());
                stmt.setString(2, user.getRole());
                stmt.setString(3, user.getEmail());
                stmt.setString(4, user.getPassword());
                stmt.setInt(5, user.getUserId());
            } else {
                query = "UPDATE USERS SET FULL_NAME = ?, ROLE = ?, EMAIL = ? WHERE USER_ID = ?";
                stmt = conn.prepareStatement(query);
                stmt.setString(1, user.getFullName());
                stmt.setString(2, user.getRole());
                stmt.setString(3, user.getEmail());
                stmt.setInt(4, user.getUserId());
            }

            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;

        } catch (SQLException e) {
            System.err.println("Error updating user");
            e.printStackTrace();
            showAlert("Error", "Error updating user: " + e.getMessage());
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
    private void importStudents() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select CSV File");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        File file = fileChooser.showOpenDialog(logoutButton.getScene().getWindow());

        if (file != null) {
            List<String[]> students = FileHandler.importStudentsFromCSV(file.getAbsolutePath());

            int successCount = 0;
            for (String[] studentData : students) {
                // studentData: username, password, fullname, email
                User student = new User(studentData[0].trim(), studentData[1].trim(),
                                       studentData[2].trim(), "STUDENT", studentData[3].trim());
                if (addUser(student)) {
                    successCount++;
                }
            }

            showInfoAlert("Import Complete", "Successfully imported " + successCount +
                         " out of " + students.size() + " students");
            loadUsers();
        }
    }

    @FXML
    private void exportUsers() {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT FULL_NAME, ROLE, EMAIL FROM USERS ORDER BY ROLE, FULL_NAME";
            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            StringBuilder content = new StringBuilder();
            content.append("==========================================\n");
            content.append("         USERS LIST\n");
            content.append("==========================================\n\n");
            content.append(String.format("%-30s %-15s %-30s\n", "Name", "Role", "Email"));
            content.append("------------------------------------------\n");

            while (rs.next()) {
                content.append(String.format("%-30s %-15s %-30s\n",
                    rs.getString("FULL_NAME"),
                    rs.getString("ROLE"),
                    rs.getString("EMAIL")));
            }

            content.append("==========================================\n");

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Users List");
            fileChooser.setInitialFileName("users_list.txt");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
            );

            File file = fileChooser.showSaveDialog(logoutButton.getScene().getWindow());

            if (file != null) {
                boolean success = FileHandler.exportToFile(content.toString(), file.getAbsolutePath());
                if (success) {
                    showInfoAlert("Success", "Users list exported successfully!");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error exporting users");
            e.printStackTrace();
            showAlert("Error", "Error exporting users");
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
    private void exportCourses() {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;

        try {
            String query = "SELECT c.COURSE_CODE, c.COURSE_NAME, c.CREDITS, u.FULL_NAME as INSTRUCTOR " +
                          "FROM COURSES c LEFT JOIN USERS u ON c.INSTRUCTOR_ID = u.USER_ID " +
                          "ORDER BY c.COURSE_CODE";
            stmt = conn.prepareStatement(query);
            rs = stmt.executeQuery();

            StringBuilder content = new StringBuilder();
            content.append("==========================================\n");
            content.append("         COURSES LIST\n");
            content.append("==========================================\n\n");
            content.append(String.format("%-15s %-35s %-10s %-25s\n", "Code", "Name", "Credits", "Instructor"));
            content.append("------------------------------------------\n");

            while (rs.next()) {
                content.append(String.format("%-15s %-35s %-10d %-25s\n",
                    rs.getString("COURSE_CODE"),
                    rs.getString("COURSE_NAME"),
                    rs.getInt("CREDITS"),
                    rs.getString("INSTRUCTOR") != null ? rs.getString("INSTRUCTOR") : "N/A"));
            }

            content.append("==========================================\n");

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Courses List");
            fileChooser.setInitialFileName("courses_list.txt");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
            );

            File file = fileChooser.showSaveDialog(logoutButton.getScene().getWindow());

            if (file != null) {
                boolean success = FileHandler.exportToFile(content.toString(), file.getAbsolutePath());
                if (success) {
                    showInfoAlert("Success", "Courses list exported successfully!");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error exporting courses");
            e.printStackTrace();
            showAlert("Error", "Error exporting courses");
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
    private void exportSystemStatistics() {
        try {
            String statisticsContent = StatisticsGenerator.generateSystemStatistics();

            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save System Statistics Report");
            fileChooser.setInitialFileName("system_statistics_" +
                                           java.time.LocalDate.now() + ".txt");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
            );

            File file = fileChooser.showSaveDialog(logoutButton.getScene().getWindow());

            if (file != null) {
                boolean success = FileHandler.exportToFile(statisticsContent, file.getAbsolutePath());
                if (success) {
                    showInfoAlert("Success", "System statistics report exported successfully!");
                }
            }

        } catch (Exception e) {
            System.err.println("Error exporting system statistics");
            e.printStackTrace();
            showAlert("Error", "Error exporting system statistics: " + e.getMessage());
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
