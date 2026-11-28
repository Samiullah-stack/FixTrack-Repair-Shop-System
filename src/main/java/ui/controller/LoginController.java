package ui.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;
import ui.FixTrackApp;
import ui.context.AppContext;
import ui.util.SvgIcons;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisible;
    @FXML private Button btnShowPassword;
    @FXML private Label errorLabel;
    @FXML private Button btnLogin;

    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASS = "1234";

    private boolean passwordShowing = false;

    @FXML
    public void initialize() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        // Start with the visible TextField hidden
        if (passwordVisible != null) {
            passwordVisible.setVisible(false);
            passwordVisible.setManaged(false);
            // Keep both fields in sync
            passwordVisible.textProperty().bindBidirectional(passwordField.textProperty());
        }
    }

    @FXML
    private void handleShowHidePassword() {
        passwordShowing = !passwordShowing;

        passwordField.setVisible(!passwordShowing);
        passwordField.setManaged(!passwordShowing);

        if (passwordVisible != null) {
            passwordVisible.setVisible(passwordShowing);
            passwordVisible.setManaged(passwordShowing);
        }

        if (btnShowPassword != null) {
            SVGPath icon = new SVGPath();
            if (passwordShowing) {
                // Eye-off icon
                icon.setContent("M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19m-6.72-1.07a3 3 0 1 1-4.24-4.24 M1 1l22 22");
            } else {
                // Eye icon
                icon.setContent("M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z");
            }
            icon.getStyleClass().add("icon-svg");
            btnShowPassword.setGraphic(icon);
        }
    }

    @FXML
    private void handleLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordShowing && passwordVisible != null
                ? (passwordVisible.getText() == null ? "" : passwordVisible.getText().trim())
                : (passwordField.getText() == null ? "" : passwordField.getText().trim());

        if (ADMIN_USER.equalsIgnoreCase(username) && ADMIN_PASS.equals(password)) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
            AppContext.getInstance().setCurrentUser("Admin");
            try {
                Stage stage = (Stage) btnLogin.getScene().getWindow();
                if (stage == null) {
                    stage = AppContext.getInstance().getPrimaryStage();
                }
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainLayout.fxml"));
                Parent root = loader.load();

                Scene scene = new Scene(root, 1280, 800);
                FixTrackApp.applyTheme(scene, root);

                stage.setScene(scene);
                stage.centerOnScreen();
            } catch (Exception e) {
                e.printStackTrace();
                errorLabel.setText("Login transition failed: " + e.getMessage());
                errorLabel.setVisible(true);
                errorLabel.setManaged(true);
            }
        } else {
            errorLabel.setText("Invalid username or password");
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    @FXML
    private void handleQuickDemoFill() {
        usernameField.setText(ADMIN_USER);
        passwordField.setText(ADMIN_PASS);
        handleLogin();
    }
}
