package com.diu.portal;

import com.diu.portal.config.AppConfig;
import com.diu.portal.controller.AppBranding;
import com.diu.portal.controller.LoginController;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Optional;

/**
 * Coordinates clean desktop startup: displays a branded splash screen while running
 * storage readiness, single-instance lock, and initial seed checks on a background thread
 * before transitioning smoothly to the Login window.
 */
public final class StartupCoordinator {

    private StartupCoordinator() {
    }

    public static void startWithSplash(Stage primaryStage) {
        AppBranding.applyStageIcon(primaryStage);
        primaryStage.setOnCloseRequest(evt -> shutdownGracefully());
        showSplashAndInitialize(primaryStage);
    }

    private static void showSplashAndInitialize(Stage primaryStage) {
        Stage splashStage = new Stage(StageStyle.TRANSPARENT);
        AppBranding.applyStageIcon(splashStage);
        splashStage.setTitle(AppConfig.APP_NAME);

        Label statusLabel = new Label("Starting University Portal...");
        statusLabel.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 12.5px; -fx-font-family: 'Segoe UI';");

        ProgressBar progressBar = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(6);
        progressBar.setStyle("-fx-accent: #38BDF8; -fx-control-inner-background: rgba(255,255,255,0.12);");

        VBox card = buildSplashCard(statusLabel, progressBar);
        VBox wrapper = new VBox(card);
        wrapper.setPadding(new Insets(14));
        wrapper.setStyle("-fx-background-color: transparent;");

        Scene splashScene = new Scene(wrapper);
        splashScene.setFill(Color.TRANSPARENT);
        splashStage.setScene(splashScene);
        splashStage.centerOnScreen();
        splashStage.show();

        Task<AppConfig.ReadinessReport> startupTask = new Task<>() {
            @Override
            protected AppConfig.ReadinessReport call() {
                updateMessage("Checking application lock and configuration...");
                AppConfig.ReadinessReport report = AppConfig.verifyReadiness();
                if (!report.isReady()) {
                    return report;
                }
                updateMessage("Preparing local workspace and academic records...");
                Main.initializeDemoData();
                updateMessage("Ready — loading login portal...");
                return report;
            }
        };

        statusLabel.textProperty().bind(startupTask.messageProperty());

        startupTask.setOnSucceeded(evt -> {
            statusLabel.textProperty().unbind();
            splashStage.close();
            AppConfig.ReadinessReport report = startupTask.getValue();
            if (report != null && report.isReady()) {
                openLoginWindow(primaryStage);
            } else {
                handleReadinessFailure(primaryStage, report);
            }
        });

        startupTask.setOnFailed(evt -> {
            statusLabel.textProperty().unbind();
            splashStage.close();
            Throwable err = startupTask.getException();
            AppConfig.releaseSingleInstanceLock();
            AppConfig.ReadinessReport failed = new AppConfig.ReadinessReport(
                    false,
                    false,
                    "Startup Error",
                    "University Portal failed to initialize.\n\nDetails: "
                            + (err != null ? err.getMessage() : "Unknown startup error"),
                    AppConfig.getDataDirectoryPath(),
                    AppConfig.getApiBaseUrl()
            );
            handleReadinessFailure(primaryStage, failed);
        });

        Thread worker = new Thread(startupTask, "university-portal-startup");
        worker.setDaemon(true);
        worker.start();
    }

    private static VBox buildSplashCard(Label statusLabel, ProgressBar progressBar) {
        VBox card = new VBox(14);
        card.setPrefSize(450, 250);
        card.setPadding(new Insets(26, 28, 24, 28));
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #0F1E36, #172B4D);"
                        + "-fx-background-radius: 16;"
                        + "-fx-border-color: rgba(56, 189, 248, 0.35);"
                        + "-fx-border-width: 1.2;"
                        + "-fx-border-radius: 16;"
        );
        card.setEffect(new DropShadow(22, Color.color(0, 0, 0, 0.42)));

        HBox header = new HBox(16);
        header.setAlignment(Pos.CENTER_LEFT);

        Image logoImg = AppBranding.getSplashLogoImage();
        if (logoImg != null) {
            ImageView logoView = new ImageView(logoImg);
            logoView.setFitWidth(64);
            logoView.setFitHeight(64);
            logoView.setPreserveRatio(true);
            logoView.setSmooth(true);
            header.getChildren().add(logoView);
        }

        VBox titles = new VBox(4);
        Label appTitle = new Label(AppConfig.APP_NAME);
        appTitle.setStyle("-fx-text-fill: #FFFFFF; -fx-font-size: 22px; -fx-font-weight: bold; -fx-font-family: 'Segoe UI';");
        Label subtitle = new Label("Academic & Institutional Management Suite");
        subtitle.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 12.5px; -fx-font-family: 'Segoe UI';");
        Label badge = new Label((AppConfig.isProductionMode() ? "DESKTOP EDITION  v" : "DEVELOPMENT  v") + AppConfig.APP_VERSION);
        badge.setStyle("-fx-text-fill: #F59E0B; -fx-font-size: 11px; -fx-font-weight: bold; -fx-font-family: 'Segoe UI';");
        titles.getChildren().addAll(appTitle, subtitle, badge);

        header.getChildren().add(titles);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Region accentBar = new Region();
        accentBar.setPrefHeight(2);
        accentBar.setMaxWidth(Double.MAX_VALUE);
        accentBar.setStyle("-fx-background-color: linear-gradient(to right, #38BDF8, #F59E0B, transparent);");

        VBox footer = new VBox(8, statusLabel, progressBar);
        card.getChildren().addAll(header, accentBar, spacer, footer);
        return card;
    }

    private static void openLoginWindow(Stage primaryStage) {
        try {
            Parent root = FXMLLoader.load(Main.class.getResource("/com/diu/portal/View/login.fxml"));
            Scene scene = new Scene(root, 1000, 660);
            LoginController.applyStylesheet(scene);
            AppBranding.applyStageIcon(primaryStage);
            primaryStage.setTitle("DIU University Management System");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(820);
            primaryStage.setMinHeight(580);
            primaryStage.setResizable(true);
            primaryStage.centerOnScreen();
            primaryStage.show();
        } catch (Exception ex) {
            AppConfig.releaseSingleInstanceLock();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(AppConfig.APP_NAME + " - UI Load Failure");
            alert.setHeaderText("Failed to open Login screen");
            alert.setContentText(ex.getMessage());
            AppBranding.applyDialogIcon(alert);
            alert.showAndWait();
            Platform.exit();
        }
    }

    private static void handleReadinessFailure(Stage primaryStage, AppConfig.ReadinessReport report) {
        if (report != null && report.isLockedByOtherInstance()) {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(report.getErrorTitle());
            alert.setHeaderText(report.getErrorTitle());
            alert.setContentText(report.getMessage());
            AppBranding.applyDialogIcon(alert);
            alert.showAndWait();
            Platform.exit();
            return;
        }

        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(report != null ? report.getErrorTitle() : "Startup Error");
        alert.setHeaderText(report != null ? report.getErrorTitle() : "Startup Verification Failed");
        alert.setContentText(report != null ? report.getMessage() : "Unable to start University Portal.");
        ButtonType retryBtn = new ButtonType("Retry", ButtonBar.ButtonData.OK_DONE);
        ButtonType closeBtn = new ButtonType("Exit", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(retryBtn, closeBtn);
        AppBranding.applyDialogIcon(alert);

        Optional<ButtonType> choice = alert.showAndWait();
        if (choice.isPresent() && choice.get() == retryBtn) {
            showSplashAndInitialize(primaryStage);
        } else {
            shutdownGracefully();
        }
    }

    public static void shutdownGracefully() {
        AppConfig.releaseSingleInstanceLock();
        Platform.exit();
    }
}
