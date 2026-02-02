package Pages.Main;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import controller.SessionManager;
import controller.AuthController;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * MainController - Controls the main application layout
 * Handles navigation between pages and logout functionality
 */
public class MainController implements Initializable {

    @FXML
    private BorderPane mainBorderPane;

    @FXML
    private AnchorPane homePane;

    @FXML
    private AnchorPane dashboardPane;

    @FXML
    private AnchorPane managementPane;

    @FXML
    private AnchorPane generatePane;

    @FXML
    private AnchorPane settingsPane;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label usernameLabel;

    @FXML
    private Button logoutBtn;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Update user info from session
        updateUserInfo();

        // Load Home page by default
        loadPage("../Home/Home.fxml");
        homePane.getStyleClass().add("active");

        // Setup navigation click events
        setupNavigation();
    }

    /**
     * Setup click events for menu navigation
     */
    private void setupNavigation() {
        homePane.setOnMouseClicked(event -> {
            removeActiveClass();
            homePane.getStyleClass().add("active");
            loadPage("../Home/Home.fxml");
        });

        dashboardPane.setOnMouseClicked(event -> {
            removeActiveClass();
            dashboardPane.getStyleClass().add("active");
            loadPage("../Dashboard/Dashboard.fxml");
        });

        managementPane.setOnMouseClicked(event -> {
            removeActiveClass();
            managementPane.getStyleClass().add("active");
            loadPage("../in-manegar/in-manegar.fxml");
        });

        generatePane.setOnMouseClicked(event -> {
            removeActiveClass();
            generatePane.getStyleClass().add("active");
            loadPage("../in-generate/in-generate.fxml");
        });

        settingsPane.setOnMouseClicked(event -> {
            removeActiveClass();
            settingsPane.getStyleClass().add("active");
            loadPage("../settings/settings.fxml");
        });
    }

    /**
     * Update user info labels from session
     */
    private void updateUserInfo() {
        SessionManager session = SessionManager.getInstance();
        if (session.isLoggedIn() && session.getUser() != null) {
            AuthController.User user = session.getUser();
            if (welcomeLabel != null) {
                welcomeLabel.setText("Welcome, " + user.name + "!");
            }
            if (usernameLabel != null) {
                usernameLabel.setText(user.name);
            }
        }
    }

    /**
     * Handle logout button click
     * Clears session and navigates to login screen
     */
    @FXML
    private void handleLogout() {
        // Show confirmation dialog
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Logout");
        alert.setHeaderText("Are you sure you want to logout?");
        alert.setContentText("You will be redirected to the login screen.");

        if (alert.showAndWait().get() == ButtonType.OK) {
            // Clear session data
            SessionManager.getInstance().logout();

            // Navigate to login screen
            try {
                Parent loginRoot = FXMLLoader.load(getClass().getResource("/Pages/Login/Login.fxml"));
                Stage stage = (Stage) logoutBtn.getScene().getWindow();
                stage.setScene(new Scene(loginRoot));
                stage.setTitle("Invoicer - Login");
            } catch (IOException e) {
                e.printStackTrace();
                showError("Error navigating to login screen");
            }
        }
    }

    /**
     * Load a page into the center of the BorderPane
     * @param fxmlFile Path to the FXML file
     */
    private void loadPage(String fxmlFile) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            Parent page = loader.load();
            mainBorderPane.setCenter(page);
        } catch (IOException e) {
            System.err.println("Error loading page: " + fxmlFile);
            e.printStackTrace();
        }
    }

    /**
     * Remove active class from all menu items
     */
    private void removeActiveClass() {
        homePane.getStyleClass().remove("active");
        dashboardPane.getStyleClass().remove("active");
        managementPane.getStyleClass().remove("active");
        generatePane.getStyleClass().remove("active");
        settingsPane.getStyleClass().remove("active");
    }

    /**
     * Show error alert
     */
    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
