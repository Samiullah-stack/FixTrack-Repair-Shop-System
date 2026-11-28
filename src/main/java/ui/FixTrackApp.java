package ui;

import database.DatabaseManager;
import javafx.application.Application;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import ui.context.AppContext;

import java.io.IOException;

/**
 * Main JavaFX Application class for FixTrack Repair Shop System.
 * Initializes the SQLite database inside init() and provides root scene management.
 */
public class FixTrackApp extends Application {

    private static final String APP_TITLE = "FixTrack Repair Shop System";
    private static final String THEME_CSS = "/css/theme.css";

    // Single shared listener – removed before each scene swap to prevent accumulation.
    private static ChangeListener<Boolean> themeListener;

    @Override
    public void init() throws Exception {
        DatabaseManager.initializeDatabase();
        AppContext.getInstance().seedDemoDataIfEmpty();
    }

    @Override
    public void start(Stage primaryStage) {
        AppContext.getInstance().setPrimaryStage(primaryStage);

        primaryStage.setTitle(APP_TITLE);
        primaryStage.setMinWidth(1120);
        primaryStage.setMinHeight(720);

        try (var iconStream = FixTrackApp.class.getResourceAsStream("/images/logo.png")) {
            if (iconStream != null) {
                primaryStage.getIcons().add(new Image(iconStream));
            }
        } catch (Exception ignored) {}

        loadLoginView();
        primaryStage.show();
    }

    /** Loads and displays the Login view. */
    public static void loadLoginView() {
        Stage stage = AppContext.getInstance().getPrimaryStage();
        try {
            FXMLLoader loader = new FXMLLoader(FixTrackApp.class.getResource("/fxml/Login.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 1150, 750);
            applyTheme(scene, root);

            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /** Transitions from login to the main dashboard layout shell. */
    public static void loadMainView() {
        Stage stage = AppContext.getInstance().getPrimaryStage();
        try {
            FXMLLoader loader = new FXMLLoader(FixTrackApp.class.getResource("/fxml/MainLayout.fxml"));
            Parent root = loader.load();

            Scene scene = new Scene(root, 1280, 800);
            applyTheme(scene, root);

            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * Attaches theme stylesheet and binds dark/light mode class toggles.
     * Removes any previously registered listener before adding a new one,
     * so only one listener is ever active at a time.
     */
    public static void applyTheme(Scene scene, Parent root) {
        scene.getStylesheets().clear();
        String css = FixTrackApp.class.getResource(THEME_CSS).toExternalForm();
        scene.getStylesheets().add(css);

        updateThemeClass(root, AppContext.getInstance().isDarkMode());

        // Remove old listener before attaching a new one (prevents listener accumulation).
        if (themeListener != null) {
            AppContext.getInstance().darkModeProperty().removeListener(themeListener);
        }
        themeListener = (obs, oldVal, isDark) -> updateThemeClass(root, isDark);
        AppContext.getInstance().darkModeProperty().addListener(themeListener);
    }

    private static void updateThemeClass(Parent root, boolean isDark) {
        if (root == null) return;
        if (isDark) {
            if (!root.getStyleClass().contains("dark-theme")) {
                root.getStyleClass().add("dark-theme");
            }
        } else {
            root.getStyleClass().remove("dark-theme");
        }
    }

    /** Applies the active theme, owner window, and app icon to any JavaFX Dialog or Alert. */
    public static void styleDialog(Dialog<?> dialog) {
        if (dialog == null) return;
        DialogPane pane = dialog.getDialogPane();
        String css = FixTrackApp.class.getResource(THEME_CSS).toExternalForm();
        if (!pane.getStylesheets().contains(css)) {
            pane.getStylesheets().add(css);
        }
        updateThemeClass(pane, AppContext.getInstance().isDarkMode());

        Stage primaryStage = AppContext.getInstance().getPrimaryStage();
        if (primaryStage != null) {
            dialog.initOwner(primaryStage);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
