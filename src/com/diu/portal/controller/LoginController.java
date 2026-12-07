package com.diu.portal.controller;

import com.diu.portal.model.Faculty;
import com.diu.portal.model.Student;
import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.Optional;

/**
 * LoginController — handles role-scoped portal authentication:
 * - Student Portal: Student Email + Student ID (initial password, SHA-256 hashed, first-login password change enforced)
 * - Faculty Portal: Faculty Username + Password (unchanged)
 * - Admin Portal: Admin Username + Password (unchanged)
 */
public class LoginController {

    private static final String STYLESHEET_PATH = "/com/diu/portal/View/styles.css";

    private enum PortalMode {
        STUDENT, FACULTY, ADMIN
    }

    @FXML private ImageView loginLogoView;
    @FXML private Label welcomeSubtitleLabel;
    @FXML private Button btnStudentPortal;
    @FXML private Button btnFacultyPortal;
    @FXML private Button btnAdminPortal;
    @FXML private Label identifierLabel;
    @FXML private Label passwordLabel;
    @FXML private Label studentHintLabel;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private TextField passwordVisibleField;
    @FXML private CheckBox showPasswordCheckBox;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;
    @FXML private Button btnThemeToggle;

    private final FileManager fileManager = new FileManager();
    private PortalMode currentMode = PortalMode.STUDENT;

    @FXML
    public void initialize() {
        hideError();
        passwordVisibleField.textProperty().bindBidirectional(passwordField.textProperty());
        usernameField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        passwordField.textProperty().addListener((obs, oldVal, newVal) -> hideError());
        applyPortalMode(PortalMode.STUDENT);
        if (btnThemeToggle != null) {
            ThemeManager.getInstance().syncToggleButton(btnThemeToggle);
        }
    }

    @FXML
    void handleThemeToggle(ActionEvent event) {
        Scene sc = loginButton != null ? loginButton.getScene() : null;
        ThemeManager.getInstance().toggleTheme(sc, sc != null ? sc.getRoot() : null, btnThemeToggle);
    }

    @FXML
    void selectStudentPortal(ActionEvent event) {
        applyPortalMode(PortalMode.STUDENT);
    }

    @FXML
    void selectFacultyPortal(ActionEvent event) {
        applyPortalMode(PortalMode.FACULTY);
    }

    @FXML
    void selectAdminPortal(ActionEvent event) {
        applyPortalMode(PortalMode.ADMIN);
    }

    private void applyPortalMode(PortalMode mode) {
        this.currentMode = mode;
        hideError();

        Button[] tabs = {btnStudentPortal, btnFacultyPortal, btnAdminPortal};
        for (Button b : tabs) {
            if (b != null) {
                b.getStyleClass().removeAll("portal-tab", "portal-tab-active");
                b.getStyleClass().add("portal-tab");
            }
        }

        if (mode == PortalMode.STUDENT) {
            setActiveTab(btnStudentPortal);
            identifierLabel.setText("Student Email");
            usernameField.setPromptText("Enter your registered email (e.g. 252-15-006@diu.edu.bd)");
            passwordLabel.setText("Student ID");
            passwordField.setPromptText("Enter your Student ID (or personal password)");
            passwordVisibleField.setPromptText("Enter your Student ID (or personal password)");
            loginButton.setText("Sign In to Student Portal");
            welcomeSubtitleLabel.setText("Sign in with your registered Student Email and Student ID.");
            studentHintLabel.setVisible(true);
            studentHintLabel.setManaged(true);
        } else if (mode == PortalMode.FACULTY) {
            setActiveTab(btnFacultyPortal);
            identifierLabel.setText("Username");
            usernameField.setPromptText("Enter your faculty username");
            passwordLabel.setText("Password");
            passwordField.setPromptText("Enter your password");
            passwordVisibleField.setPromptText("Enter your password");
            loginButton.setText("Sign In to Faculty Portal");
            welcomeSubtitleLabel.setText("Faculty Portal — sign in with your institutional username and password.");
            studentHintLabel.setVisible(false);
            studentHintLabel.setManaged(false);
        } else {
            setActiveTab(btnAdminPortal);
            identifierLabel.setText("Username");
            usernameField.setPromptText("Enter your administrator username");
            passwordLabel.setText("Password");
            passwordField.setPromptText("Enter your password");
            passwordVisibleField.setPromptText("Enter your password");
            loginButton.setText("Sign In to Admin Portal");
            welcomeSubtitleLabel.setText("Administrator Portal — sign in with your admin username and password.");
            studentHintLabel.setVisible(false);
            studentHintLabel.setManaged(false);
        }
    }

    private void setActiveTab(Button btn) {
        if (btn == null) return;
        btn.getStyleClass().removeAll("portal-tab", "portal-tab-active");
        btn.getStyleClass().add("portal-tab-active");
    }

    /**
     * Handles Sign In button click or Enter key press.
     */
    @FXML
    private void handleLogin(ActionEvent event) {
        String identifier = usernameField.getText() != null ? usernameField.getText().trim() : "";
        String secret = getPassword();

        if (identifier.isEmpty()) {
            showError(currentMode == PortalMode.STUDENT
                    ? "Please enter your registered Student Email."
                    : "Please enter your username.");
            usernameField.requestFocus();
            return;
        }
        if (secret.isEmpty()) {
            showError(currentMode == PortalMode.STUDENT
                    ? "Please enter your Student ID / password."
                    : "Please enter your password.");
            if (showPasswordCheckBox.isSelected()) {
                passwordVisibleField.requestFocus();
            } else {
                passwordField.requestFocus();
            }
            return;
        }

        try {
            if (currentMode == PortalMode.STUDENT) {
                handleStudentLogin(identifier, secret);
            } else if (currentMode == PortalMode.FACULTY) {
                Faculty faculty = fileManager.authenticateFacultyByUsername(identifier, secret);
                if (faculty == null) {
                    showError("Invalid faculty username or password. Please try again.");
                    return;
                }
                navigateTo("View/faculty_dashboard.fxml", "Faculty Dashboard", faculty);
            } else {
                User admin = fileManager.authenticateAdminByUsername(identifier, secret);
                if (admin == null) {
                    showError("Invalid administrator username or password. Please try again.");
                    return;
                }
                navigateTo("View/admin_dashboard.fxml", "Admin Dashboard", admin);
            }
        } catch (IOException e) {
            showError("Failed to load dashboard: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleStudentLogin(String email, String secret) throws IOException {
        Student student = fileManager.authenticateStudentByEmail(email, secret);
        if (student == null) {
            showError("Invalid Student Email or Student ID/password. Both credentials must belong to the same student record.");
            return;
        }

        // Enforce first-login password change when authenticating with initial Student ID demo password
        if (student.isMustChangePassword() && User.verifyPassword(student.getStudentId(), student.getPassword())) {
            boolean updated = promptRequiredInitialPasswordChange(student);
            if (!updated) {
                showError("Password change is required on your first login to continue to the Student Portal.");
                return;
            }
        }

        navigateTo("View/student_dashboard.fxml", "Student Dashboard", student);
    }

    /**
     * Prompts a first-time student to replace their initial Student ID demo password with a personal password.
     */
    private boolean promptRequiredInitialPasswordChange(Student student) {
        Dialog<String> dialog = new Dialog<>();
        applyDialogStyle(dialog);
        dialog.setTitle("First-Login Security Setup");
        dialog.setHeaderText("Welcome, " + student.getName() + " (" + student.getStudentId() + ")\n"
                + "Please create a personal password to replace your initial Student ID password.");

        ButtonType saveBtn = new ButtonType("Save Password & Continue", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        VBox content = new VBox(10);
        content.setPadding(new Insets(18));

        Label infoLbl = new Label("Registered Email: " + student.getEmail()
                + "\nPassword rules: at least 6 characters and different from your Student ID.");
        infoLbl.getStyleClass().add("muted-label");
        infoLbl.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        ColumnConstraints c1 = new ColumnConstraints(145);
        ColumnConstraints c2 = new ColumnConstraints(250);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);

        PasswordField newField = new PasswordField();
        newField.setPromptText("At least 6 characters");
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Re-enter new password");

        Label dialogErr = new Label("");
        dialogErr.getStyleClass().add("error-banner");
        dialogErr.setVisible(false);
        dialogErr.setManaged(false);
        dialogErr.setMaxWidth(Double.MAX_VALUE);
        dialogErr.setWrapText(true);

        grid.add(new Label("New Password *:"), 0, 0);     grid.add(newField, 1, 0);
        grid.add(new Label("Confirm Password *:"), 0, 1); grid.add(confirmField, 1, 1);
        content.getChildren().addAll(infoLbl, grid, dialogErr);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setMinWidth(460);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            String nw = newField.getText() != null ? newField.getText().trim() : "";
            String cf = confirmField.getText() != null ? confirmField.getText().trim() : "";
            if (nw.length() < 6) {
                dialogErr.setText("New password must be at least 6 characters.");
                dialogErr.setVisible(true);
                dialogErr.setManaged(true);
                ev.consume();
                return;
            }
            if (nw.equalsIgnoreCase(student.getStudentId())) {
                dialogErr.setText("New password cannot be identical to your Student ID.");
                dialogErr.setVisible(true);
                dialogErr.setManaged(true);
                ev.consume();
                return;
            }
            if (!nw.equals(cf)) {
                dialogErr.setText("Passwords do not match.");
                dialogErr.setVisible(true);
                dialogErr.setManaged(true);
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn ? newField.getText().trim() : null);
        Optional<String> res = dialog.showAndWait();
        if (res.isPresent()) {
            student.setPassword(res.get());
            student.setMustChangePassword(false);
            fileManager.updateStudent(student);
            return true;
        }
        return false;
    }

    private void navigateTo(String fxmlPath, String title, User user) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/diu/portal/" + fxmlPath));
        Parent root = loader.load();

        Object controller = loader.getController();
        if (controller instanceof AdminController) {
            ((AdminController) controller).initData(user);
        } else if (controller instanceof FacultyController) {
            ((FacultyController) controller).initData(user);
        } else if (controller instanceof StudentController) {
            ((StudentController) controller).initData(user);
        }

        Stage stage = (Stage) loginButton.getScene().getWindow();
        Scene scene = new Scene(root, 1260, 760);
        ThemeManager.getInstance().loadUserPreferenceAndApply(user, scene);

        stage.setScene(scene);
        AppBranding.applyStageIcon(stage);
        stage.setTitle("DIU University ERP — " + title);
        stage.setMinWidth(1040);
        stage.setMinHeight(680);
        stage.setResizable(true);
        stage.setMaximized(true);
        stage.show();
    }

    @FXML
    private void handleShowPassword(ActionEvent event) {
        boolean show = showPasswordCheckBox.isSelected();
        passwordVisibleField.setVisible(show);
        passwordVisibleField.setManaged(show);
        passwordField.setVisible(!show);
        passwordField.setManaged(!show);
    }

    private String getPassword() {
        String raw = showPasswordCheckBox.isSelected()
                ? passwordVisibleField.getText()
                : passwordField.getText();
        return raw != null ? raw.trim() : "";
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    /**
     * Navigates back to the login screen from any dashboard controller.
     */
    public static void logout(Stage stage) {
        try {
            Parent root = FXMLLoader.load(
                    LoginController.class.getResource("/com/diu/portal/View/login.fxml"));
            Scene scene = new Scene(root, 1000, 660);
            ThemeManager.getInstance().resetOnLogout(scene);

            stage.setMaximized(false);
            stage.setScene(scene);
            AppBranding.applyStageIcon(stage);
            stage.setTitle("DIU University Management System");
            stage.setMinWidth(820);
            stage.setMinHeight(580);
            stage.setResizable(true);
            stage.setWidth(1000);
            stage.setHeight(660);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void applyStylesheet(Scene scene) {
        if (scene == null) return;
        URL cssUrl = LoginController.class.getResource(STYLESHEET_PATH);
        if (cssUrl != null) {
            String urlStr = cssUrl.toExternalForm();
            if (!scene.getStylesheets().contains(urlStr)) {
                scene.getStylesheets().add(urlStr);
            }
        }
    }

    public static void applyDialogStyle(Dialog<?> dialog) {
        if (dialog == null) return;
        URL cssUrl = LoginController.class.getResource(STYLESHEET_PATH);
        if (cssUrl != null) {
            String urlStr = cssUrl.toExternalForm();
            if (!dialog.getDialogPane().getStylesheets().contains(urlStr)) {
                dialog.getDialogPane().getStylesheets().add(urlStr);
            }
        }
        ThemeManager.getInstance().applyToDialog(dialog);
        AppBranding.applyDialogIcon(dialog);
    }
}
