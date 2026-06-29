package academic.controller;

import academic.database.DatabaseConnection;
import academic.model.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label errorLabel;

    private static User currentUser;

    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter username and password");
            return;
        }

        User user = authenticateUser(username, password);

        if (user != null) {
            currentUser = user;
            errorLabel.setText("");

            redirectToDashboard(user.getRole());
        } else {
            errorLabel.setText("Invalid username or password");
        }
    }

    private User authenticateUser(String username, String password) {
        Connection conn = DatabaseConnection.getConnection();
        PreparedStatement stmt = null;
        ResultSet rs = null;
        User user = null;

        try {
            String query = "SELECT USER_ID, USERNAME, PASSWORD, FULL_NAME, ROLE, EMAIL " +
                          "FROM USERS WHERE USERNAME = ? AND PASSWORD = ?";

            stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, password);

            rs = stmt.executeQuery();

            if (rs.next()) {
                user = new User(
                    rs.getInt("USER_ID"),
                    rs.getString("USERNAME"),
                    rs.getString("PASSWORD"),
                    rs.getString("FULL_NAME"),
                    rs.getString("ROLE"),
                    rs.getString("EMAIL")
                );
            }

        } catch (SQLException e) {
            System.err.println("Error authenticating user");
            e.printStackTrace();
            showAlert("Database Error", "Error connecting to database");
        } finally {
            try {
                if (rs != null) rs.close();
                if (stmt != null) stmt.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return user;
    }

   
    private void redirectToDashboard(String role) {
        try {
            String fxmlFile = "";

            switch (role) {
                case "STUDENT":
                    fxmlFile = "/resources/fxml/student_dashboard.fxml";
                    break;
                case "INSTRUCTOR":
                    fxmlFile = "/resources/fxml/instructor_dashboard.fxml";
                    break;
                case "ADMIN":
                    fxmlFile = "/resources/fxml/admin_dashboard.fxml";
                    break;
                default:
                    showAlert("Error", "Invalid user role");
                    return;
            }

            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            Parent root = loader.load();

            Stage stage = (Stage) loginButton.getScene().getWindow();

            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Academic Management System - " + role);
            stage.show();

        } catch (Exception e) {
            System.err.println("Error loading dashboard");
            e.printStackTrace();
            showAlert("Error", "Error loading dashboard: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static User getCurrentUser() {
        return currentUser;
    }
}
