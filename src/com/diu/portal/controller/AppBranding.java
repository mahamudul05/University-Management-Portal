package com.diu.portal.controller;

import javafx.scene.control.Dialog;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shared desktop branding utilities for University Portal windows and dialogs.
 * Supplies multi-resolution custom application icons so taskbar, Alt+Tab,
 * title bars, and modal dialogs render cleanly at every Windows DPI scaling level.
 */
public final class AppBranding {

    public static final String APP_NAME = "University Portal";

    private static final String[] ICON_RESOURCES = {
            "/com/diu/portal/View/app_icon_16.png",
            "/com/diu/portal/View/app_icon_24.png",
            "/com/diu/portal/View/app_icon_32.png",
            "/com/diu/portal/View/app_icon_48.png",
            "/com/diu/portal/View/app_icon_64.png",
            "/com/diu/portal/View/app_icon_128.png",
            "/com/diu/portal/View/app_icon_256.png"
    };

    private static volatile List<Image> cachedIcons;

    private AppBranding() {
    }

    public static List<Image> getApplicationIcons() {
        if (cachedIcons != null) {
            return cachedIcons;
        }
        synchronized (AppBranding.class) {
            if (cachedIcons == null) {
                List<Image> loaded = new ArrayList<>();
                for (String path : ICON_RESOURCES) {
                    try (InputStream is = AppBranding.class.getResourceAsStream(path)) {
                        if (is != null) {
                            Image img = new Image(is);
                            if (!img.isError()) {
                                loaded.add(img);
                            }
                        }
                    } catch (Exception ignored) {
                    }
                }
                cachedIcons = Collections.unmodifiableList(loaded);
            }
        }
        return cachedIcons;
    }

    public static Image getSplashLogoImage() {
        try (InputStream is = AppBranding.class.getResourceAsStream("/com/diu/portal/View/app_icon_128.png")) {
            if (is != null) {
                Image img = new Image(is);
                if (!img.isError()) return img;
            }
        } catch (Exception ignored) {
        }
        List<Image> icons = getApplicationIcons();
        return icons.isEmpty() ? null : icons.get(icons.size() - 1);
    }

    public static void applyStageIcon(Stage stage) {
        if (stage == null) return;
        List<Image> icons = getApplicationIcons();
        if (!icons.isEmpty() && stage.getIcons().isEmpty()) {
            stage.getIcons().addAll(icons);
        }
    }

    public static void applyDialogIcon(Dialog<?> dialog) {
        if (dialog == null || dialog.getDialogPane() == null) return;
        dialog.showingProperty().addListener((obs, wasShowing, isShowing) -> {
            if (isShowing && dialog.getDialogPane().getScene() != null) {
                Window win = dialog.getDialogPane().getScene().getWindow();
                if (win instanceof Stage) {
                    applyStageIcon((Stage) win);
                }
            }
        });
    }
}
