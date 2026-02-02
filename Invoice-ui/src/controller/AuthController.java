package controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class AuthController {

    // Login fields
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginButton;

    // Signup fields
    @FXML private TextField signupNameField;
    @FXML private TextField signupEmailField;
    @FXML private PasswordField signupPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Label signupErrorLabel;
    @FXML private Button signupButton;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final Gson gson = new Gson();
    private static final String BASE_URL = "http://localhost:8080/api/auth";

    private Stage getCurrentStage() {
        if (loginButton != null && loginButton.getScene() != null) {
            return (Stage) loginButton.getScene().getWindow();
        }
        if (signupButton != null && signupButton.getScene() != null) {
            return (Stage) signupButton.getScene().getWindow();
        }
        if (emailField != null && emailField.getScene() != null) {
            return (Stage) emailField.getScene().getWindow();
        }
        return null;
    }

    private AuthResponse parseAuthApiResponse(HttpResponse<String> httpResponse) {
        AuthResponse out = new AuthResponse();
        try {
            JsonObject root = gson.fromJson(httpResponse.body(), JsonObject.class);
            if (root != null) {
                if (root.has("message") && !root.get("message").isJsonNull()) {
                    out.message = root.get("message").getAsString();
                }

                if (root.has("data") && root.get("data").isJsonObject()) {
                    JsonObject data = root.getAsJsonObject("data");
                    if (data.has("token") && !data.get("token").isJsonNull()) {
                        out.token = data.get("token").getAsString();

                        User user = new User();
                        user.userId = data.has("userId") && !data.get("userId").isJsonNull() ? data.get("userId").getAsInt() : 0;
                        user.email = data.has("email") && !data.get("email").isJsonNull() ? data.get("email").getAsString() : "";
                        user.name = data.has("fullName") && !data.get("fullName").isJsonNull() ? data.get("fullName").getAsString() : "";
                        out.user = user;
                    } else {
                        // validation errors map comes back under `data`
                        out.errors = data;
                    }
                }
            }
        } catch (Exception e) {
            out.message = "Unexpected response from server";
        }
        return out;
    }

    private String getBestErrorMessage(AuthResponse response) {
        if (response == null) return null;

        if (response.errors != null && response.errors.size() > 0) {
            for (Map.Entry<String, JsonElement> entry : response.errors.entrySet()) {
                if (entry.getValue() != null && !entry.getValue().isJsonNull()) {
                    return entry.getValue().getAsString();
                }
            }
        }

        return response.message;
    }
    @FXML
    public void initialize() {
        if (errorLabel != null) errorLabel.setText("");
        if (signupErrorLabel != null) signupErrorLabel.setText("");
    }

    // ==================== LOGIN ====================
    @FXML
    private void handleLogin() {
        String email = emailField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            showError("Please fill in all fields");
            return;
        }

        if (!isValidEmail(email)) {
            showError("Please enter a valid email");
            return;
        }

        loginButton.setDisable(true);
        loginButton.setText("Signing in...");
        errorLabel.setText("");

        new Thread(() -> {
            try {
                AuthResponse response = performLogin(email, password);

                Platform.runLater(() -> {
                    if (response != null && response.token != null) {
                        handleSuccessfulLogin(response);
                    } else {
                        String msg = getBestErrorMessage(response);
                        showError(msg != null ? msg : "Invalid email or password");
                    }
                    resetLoginButton();
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    showError("Connection error: " + e.getMessage());
                    resetLoginButton();
                });
            }
        }).start();
    }

    private AuthResponse performLogin(String email, String password) throws Exception {
        JsonObject body = new JsonObject();
        body.addProperty("email", email);
        body.addProperty("password", password);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return parseAuthApiResponse(response);
    }

    private void handleSuccessfulLogin(AuthResponse response) {
        SessionManager.getInstance().setToken(response.token);
        SessionManager.getInstance().setUser(response.user);

        showNotification("Login Successful", "Welcome back, " + response.user.name + "!");
        navigateToMain();
    }

    // ==================== SIGNUP ====================
    @FXML
    private void handleSignup() {
        String name = signupNameField.getText().trim();
        String email = signupEmailField.getText().trim();
        String password = signupPasswordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (name.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            showSignupError("Please fill in all fields");
            return;
        }

        if (!isValidEmail(email)) {
            showSignupError("Please enter a valid email");
            return;
        }

        if (password.length() < 6) {
            showSignupError("Password must be at least 6 characters");
            return;
        }

        if (!password.equals(confirmPassword)) {
            showSignupError("Passwords do not match");
            return;
        }

        signupButton.setDisable(true);
        signupButton.setText("Creating account...");
        signupErrorLabel.setText("");

        new Thread(() -> {
            try {
                AuthResponse response = performSignup(name, email, password);

                Platform.runLater(() -> {
                    if (response != null && response.token != null) {
                        handleSuccessfulLogin(response);
                    } else {
                        String msg = getBestErrorMessage(response);
                        showSignupError(msg != null ? msg : "Signup failed. Please try again.");
                    }
                    resetSignupButton();
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    showSignupError("Connection error: " + e.getMessage());
                    resetSignupButton();
                });
            }
        }).start();
    }

    private AuthResponse performSignup(String fullName, String email, String password) throws Exception {
        JsonObject body = new JsonObject();
        // Spring Boot expects `fullName` (not `name`)
        body.addProperty("fullName", fullName);
        body.addProperty("email", email);
        body.addProperty("password", password);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/register"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return parseAuthApiResponse(response);
    }

    // ==================== LOGOUT ====================
    public static void handleLogout(Button anyButton) {
        SessionManager.getInstance().logout();

        try {
            Parent loginRoot = FXMLLoader.load(AuthController.class.getResource("/Pages/Login/Login.fxml"));
            Stage stage = (Stage) anyButton.getScene().getWindow();
            stage.setScene(new Scene(loginRoot));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLogoutClick() {
        handleLogout(loginButton);
    }

    // ==================== NAVIGATION ====================
    private void navigateToMain() {
        try {
            Parent mainRoot = FXMLLoader.load(getClass().getResource("/Pages/Main/Main.fxml"));
            Stage stage = getCurrentStage();
            if (stage != null) {
                stage.setScene(new Scene(mainRoot));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void navigateToSignup() {
        try {
            Parent signupRoot = FXMLLoader.load(getClass().getResource("/Pages/SignUp/SignUp.fxml"));
            Stage stage = getCurrentStage();
            if (stage != null) {
                stage.setScene(new Scene(signupRoot));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void navigateToLogin() {
        try {
            Parent loginRoot = FXMLLoader.load(getClass().getResource("/Pages/Login/Login.fxml"));
            Stage stage = getCurrentStage();
            if (stage != null) {
                stage.setScene(new Scene(loginRoot));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ==================== HELPERS ====================
    private void showError(String message) {
        errorLabel.setStyle("-fx-text-fill: #e74c3c;");
        errorLabel.setText(message);
    }

    private void showSignupError(String message) {
        signupErrorLabel.setStyle("-fx-text-fill: #e74c3c;");
        signupErrorLabel.setText(message);
    }

    private void showNotification(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void resetLoginButton() {
        loginButton.setDisable(false);
        loginButton.setText("Sign In");
    }

    private void resetSignupButton() {
        signupButton.setDisable(false);
        signupButton.setText("Create Account");
    }

    private boolean isValidEmail(String email) {
        return email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    // ==================== INNER CLASSES ====================
    public static class AuthResponse {
        public String message;
        public User user;
        public String token;
        public JsonObject errors; // validation errors map when status=400
    }

    public static class User {
        public int userId;
        public String email;
        public String name;
    }
}
