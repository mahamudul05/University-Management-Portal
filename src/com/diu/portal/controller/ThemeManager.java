package com.diu.portal.controller;

import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.animation.FadeTransition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/**
 * ThemeManager — centralized Light / Dark Mode manager with per-user persistence
 * across Admin, Faculty, and Student sessions plus smooth visual transitions.
 */
public final class ThemeManager {

    public static final String THEME_LIGHT = "LIGHT";
    public static final String THEME_DARK = "DARK";
    public static final String DARK_CLASS = "dark-theme";

    private static final String MOON_PATH =
            "M12.5 9.8A5.8 5.8 0 0 1 6.2 3.5c0-.6.1-1.2.3-1.7A6 6 0 1 0 14.2 9.5c-.5.2-1.1.3-1.7.3z";
    private static final String SUN_PATH =
            "M7.5 3.8a3.7 3.7 0 1 0 0 7.4 3.7 3.7 0 0 0 0-7.4z"
                    + "M6.8.8h1.4v2H6.8zm0 11.4h1.4v2H6.8z"
                    + "M.8 6.8h2v1.4h-2zm11.4 0h2v1.4h-2z"
                    + "M2.3 3.3l1-1 1.4 1.4-1 1zm8 8l1-1 1.4 1.4-1 1z"
                    + "M11.7 2.3l1 1-1.4 1.4-1-1zm-8 8l1 1-1.4 1.4-1-1z";

    private static final ThemeManager INSTANCE = new ThemeManager();
    private final FileManager fileManager = new FileManager();

    private boolean darkMode = false;
    private String activeUserId = null;

    private ThemeManager() {
    }

    public static ThemeManager getInstance() {
        return INSTANCE;
    }

    public boolean isDarkMode() {
        return darkMode;
    }

    public String getCurrentThemeName() {
        return darkMode ? THEME_DARK : THEME_LIGHT;
    }

    public void loadUserPreferenceAndApply(User user, Scene scene) {
        this.activeUserId = user != null ? user.getUserId() : null;
        String pref = activeUserId != null ? fileManager.getThemePreference(activeUserId) : THEME_LIGHT;
        this.darkMode = THEME_DARK.equalsIgnoreCase(pref);
        applyToScene(scene, false);
    }

    public void resetOnLogout(Scene loginScene) {
        this.activeUserId = null;
        this.darkMode = false;
        applyToScene(loginScene, false);
    }

    public void toggleTheme(Scene scene, Node transitionTarget, Button toggleButton) {
        this.darkMode = !this.darkMode;
        if (activeUserId != null && !activeUserId.isEmpty()) {
            fileManager.saveThemePreference(activeUserId, getCurrentThemeName());
        }
        applyToScene(scene, true, transitionTarget);
        syncToggleButton(toggleButton);
    }

    public void applyToScene(Scene scene, boolean animate) {
        applyToScene(scene, animate, scene != null ? scene.getRoot() : null);
    }

    public void applyToScene(Scene scene, boolean animate, Node transitionTarget) {
        if (scene == null || scene.getRoot() == null) return;
        LoginController.applyStylesheet(scene);
        Parent root = scene.getRoot();
        applyToParent(root);

        if (animate && transitionTarget != null) {
            transitionTarget.setOpacity(0.88);
            FadeTransition ft = new FadeTransition(Duration.millis(170), transitionTarget);
            ft.setFromValue(0.88);
            ft.setToValue(1.0);
            ft.play();
        }
    }

    public void applyToParent(Parent root) {
        if (root == null) return;
        root.getStyleClass().remove(DARK_CLASS);
        if (darkMode) {
            root.getStyleClass().add(DARK_CLASS);
        }
    }

    public void applyToDialog(Dialog<?> dialog) {
        if (dialog == null || dialog.getDialogPane() == null) return;
        dialog.getDialogPane().getStyleClass().remove(DARK_CLASS);
        if (darkMode) {
            dialog.getDialogPane().getStyleClass().add(DARK_CLASS);
        }
    }

    public void syncToggleButton(Button toggleButton) {
        if (toggleButton == null) return;
        toggleButton.getStyleClass().removeAll("theme-toggle-btn", "theme-toggle-btn-dark");
        toggleButton.getStyleClass().add(darkMode ? "theme-toggle-btn-dark" : "theme-toggle-btn");
        toggleButton.setText(darkMode ? "Light Mode" : "Dark Mode");
        if (toggleButton.getGraphic() instanceof SVGPath) {
            SVGPath icon = (SVGPath) toggleButton.getGraphic();
            icon.setContent(darkMode ? SUN_PATH : MOON_PATH);
        }
        UiComponentHelper.withTooltip(toggleButton,
                darkMode ? "Switch back to Light Mode" : "Switch portal to Dark Mode");
    }
}
