package com.diu.portal.controller;

import com.diu.portal.model.AcademicSchedulingRequest;
import com.diu.portal.model.Assignment;
import com.diu.portal.model.Quiz;
import com.diu.portal.model.StudentNotification;
import com.diu.portal.model.SupportTicket;
import com.diu.portal.model.User;
import com.diu.portal.repository.FileManager;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * NotificationDetailHelper — unified persistent Notification Inbox & Click-to-Open
 * detail viewer supporting Student, Faculty, and Admin portals in Light and Dark modes.
 */
public final class NotificationDetailHelper {

    public static final String PROP_REFRESH_CALLBACK = "erpNotificationRefreshCallback";

    private NotificationDetailHelper() {
    }

    public static VBox buildNotificationInboxPanel(FileManager fm,
                                                   User viewer,
                                                   Map<String, Object> restoredState,
                                                   Runnable onBadgeChanged,
                                                   Consumer<String> onOpenTicket) {
        VBox root = new VBox(14);
        root.getStyleClass().add("card");
        VBox.setVgrow(root, Priority.ALWAYS);

        String[] activeFilter = {"ALL"};
        if (restoredState != null && restoredState.get("filter") instanceof String) {
            activeFilter[0] = (String) restoredState.get("filter");
        }

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        VBox titleBox = new VBox(2);
        Label titleLbl = new Label("Notification Inbox");
        titleLbl.getStyleClass().add("section-title");
        Label countLbl = new Label("0 notification(s) • 0 unread");
        countLbl.getStyleClass().add("section-subtitle");
        titleBox.getChildren().addAll(titleLbl, countLbl);

        Button filterAllBtn = new Button("All");
        Button filterUnreadBtn = new Button("Unread");
        Button refreshBtn = new Button("Refresh");
        refreshBtn.getStyleClass().add("btn-secondary");
        Button markAllBtn = new Button("Mark All Read");
        markAllBtn.getStyleClass().add("btn-primary");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        header.getChildren().addAll(titleBox, spacer, filterAllBtn, filterUnreadBtn, refreshBtn, markAllBtn);

        VBox feedBox = new VBox(10);
        feedBox.setPadding(new Insets(4, 2, 10, 2));
        ScrollPane scroll = new ScrollPane(feedBox);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("edge-to-edge");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        root.getChildren().addAll(header, new Separator(), scroll);

        Runnable syncFilterStyles = () -> {
            filterAllBtn.getStyleClass().setAll("filter-pill");
            filterUnreadBtn.getStyleClass().setAll("filter-pill");
            if ("UNREAD".equals(activeFilter[0])) {
                filterUnreadBtn.getStyleClass().add("filter-pill-active");
            } else {
                filterAllBtn.getStyleClass().add("filter-pill-active");
            }
        };

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            syncFilterStyles.run();
            feedBox.getChildren().clear();
            if (viewer == null) return;

            List<StudentNotification> all = fm.getNotificationsForUser(viewer.getUserId());
            int unreadCount = 0;
            for (StudentNotification n : all) {
                if (!n.isRead()) unreadCount++;
            }
            countLbl.setText(all.size() + " notification(s)  •  " + unreadCount + " unread");
            markAllBtn.setDisable(unreadCount == 0);

            int shown = 0;
            for (StudentNotification n : all) {
                if ("UNREAD".equals(activeFilter[0]) && n.isRead()) continue;
                VBox card = createNotificationCard(fm, viewer, n, () -> {
                    renderRef[0].run();
                    if (onBadgeChanged != null) onBadgeChanged.run();
                }, onOpenTicket);
                feedBox.getChildren().add(card);
                shown++;
            }

            if (shown == 0) {
                String emptyTitle = "UNREAD".equals(activeFilter[0])
                        ? "All Notifications Read" : "No Notifications Yet";
                String emptyMsg = "UNREAD".equals(activeFilter[0])
                        ? "You have no unread alerts."
                        : ("Admin".equalsIgnoreCase(viewer.getRole())
                        ? "New Support Ticket submissions and user replies will appear here."
                        : "Student".equalsIgnoreCase(viewer.getRole())
                        ? "Published Quizzes, Assignments, and Support Ticket updates appear here."
                        : "Support Ticket replies and status updates appear here.");
                feedBox.getChildren().add(UiComponentHelper.createEmptyPlaceholder(emptyTitle, emptyMsg));
            }
        };

        filterAllBtn.setOnAction(e -> {
            activeFilter[0] = "ALL";
            renderRef[0].run();
        });
        filterUnreadBtn.setOnAction(e -> {
            activeFilter[0] = "UNREAD";
            renderRef[0].run();
        });
        refreshBtn.setOnAction(e -> {
            renderRef[0].run();
            if (onBadgeChanged != null) onBadgeChanged.run();
        });
        markAllBtn.setOnAction(e -> {
            if (viewer == null) return;
            fm.markAllNotificationsRead(viewer.getUserId());
            renderRef[0].run();
            if (onBadgeChanged != null) onBadgeChanged.run();
        });

        renderRef[0].run();

        Supplier<Map<String, Object>> extractor = () -> {
            Map<String, Object> st = new HashMap<>();
            st.put("filter", activeFilter[0]);
            return st;
        };
        root.getProperties().put(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR, extractor);
        root.getProperties().put(PROP_REFRESH_CALLBACK, renderRef[0]);
        return root;
    }

    public static VBox createNotificationCard(FileManager fm,
                                              User viewer,
                                              StudentNotification notif,
                                              Runnable onUpdated,
                                              Consumer<String> onOpenTicket) {
        VBox card = new VBox(8);
        card.getStyleClass().add(notif.isRead() ? "announcement-card" : "announcement-card-unread");
        card.setStyle("-fx-cursor: hand;");

        HBox hdr = new HBox(8);
        hdr.setAlignment(Pos.CENTER_LEFT);

        String purpose = nonEmptyOrDash(notif.getPurpose());
        Label typeBadge = new Label(formatTypeLabel(purpose));
        typeBadge.getStyleClass().add(resolveBadgeStyle(purpose));

        Label titleLbl = new Label(nonEmptyOrDash(notif.getTitle()));
        titleLbl.getStyleClass().add("announcement-title");
        titleLbl.setWrapText(true);
        HBox.setHgrow(titleLbl, Priority.ALWAYS);

        Label statusBadge = new Label(notif.isRead() ? "Read" : "Unread");
        statusBadge.getStyleClass().add(notif.isRead() ? "badge-neutral" : "badge-warning");

        Button openBtn = new Button(notif.getTicketId() != null ? "Open Ticket" : "View Details");
        openBtn.getStyleClass().add("tbl-btn-view");
        openBtn.setOnAction(e -> {
            e.consume();
            openNotificationDetail(fm, viewer, notif, onOpenTicket, onUpdated);
        });

        hdr.getChildren().addAll(typeBadge, titleLbl, statusBadge);
        if (!notif.isRead()) {
            Button markBtn = new Button("Mark Read");
            markBtn.getStyleClass().add("tbl-btn-edit");
            markBtn.setOnAction(e -> {
                e.consume();
                fm.markNotificationRead(viewer.getUserId(), notif.getNotificationId());
                if (onUpdated != null) onUpdated.run();
            });
            hdr.getChildren().add(markBtn);
        }
        hdr.getChildren().add(openBtn);

        GridPane meta = new GridPane();
        meta.setHgap(12);
        meta.setVgap(3);
        boolean isTicket = StudentNotification.CAT_TICKET.equals(notif.getResolvedCategory()) || notif.getTicketId() != null;
        if (isTicket) {
            addRow(meta, 0, "Ticket ID:", nonEmptyOrDash(notif.getTicketId()));
            addRow(meta, 1, "Category / Priority:", nonEmptyOrDash(notif.getCourseName()) + "  •  " + nonEmptyOrDash(notif.getSection()));
            addRow(meta, 2, "Updated By:", nonEmptyOrDash(notif.getResolvedSenderName()));
            addRow(meta, 3, "Status:", nonEmptyOrDash(notif.getRoomInfo()));
        } else {
            addRow(meta, 0, "Course:", nonEmptyOrDash(notif.getCourseCode()) + " — " + nonEmptyOrDash(notif.getCourseName()));
            addRow(meta, 1, "Faculty:", nonEmptyOrDash(notif.getResolvedSenderName()));
            addRow(meta, 2, "Section / Sem:", nonEmptyOrDash(notif.getSection()) + "  •  " + nonEmptyOrDash(notif.getSemester()));
            String timing = nonEmptyOrDash(notif.getScheduledDate()) + " at " + nonEmptyOrDash(notif.getStartTime())
                    + (notif.getDuration() != null && !notif.getDuration().isEmpty() ? " (" + notif.getDuration() + ")" : "");
            addRow(meta, 3, "Date & Time:", timing);
            if (notif.getDeadline() != null && !notif.getDeadline().trim().isEmpty()) {
                addRow(meta, 4, "Deadline:", notif.getDeadline().trim());
                addRow(meta, 5, "Room:", nonEmptyOrDash(notif.getRoomInfo()));
            } else {
                addRow(meta, 4, "Room:", nonEmptyOrDash(notif.getRoomInfo()));
            }
        }

        Label descLbl = new Label(nonEmptyOrDash(notif.getDescription()));
        descLbl.setWrapText(true);
        descLbl.getStyleClass().add("cr-meta-val");

        Label footerLbl = new Label("Received: " + formatDisplayDateTime(notif.getPublishedAt())
                + "   •   Click card to open details");
        footerLbl.getStyleClass().add("muted-label");

        card.getChildren().addAll(hdr, meta, descLbl, footerLbl);

        card.setOnMouseClicked(e -> {
            Node target = e.getTarget() instanceof Node ? (Node) e.getTarget() : null;
            if (target != null && (target instanceof Button || target.getParent() instanceof Button)) {
                return;
            }
            openNotificationDetail(fm, viewer, notif, onOpenTicket, onUpdated);
        });
        return card;
    }

    public static void openNotificationDetail(FileManager fm,
                                              User viewer,
                                              StudentNotification notif,
                                              Consumer<String> onOpenTicket,
                                              Runnable afterMarkRead) {
        if (fm == null || viewer == null || notif == null) return;
        if (!notif.isRead()) {
            fm.markNotificationRead(viewer.getUserId(), notif.getNotificationId());
            notif.setRead(true);
            if (afterMarkRead != null) afterMarkRead.run();
        }

        if (notif.getTicketId() != null && !notif.getTicketId().trim().isEmpty()) {
            if (onOpenTicket != null) {
                onOpenTicket.accept(notif.getTicketId().trim());
                return;
            }
            showTicketSummaryDialog(fm, viewer, notif);
            return;
        }

        Dialog<Void> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        String purpose = nonEmptyOrDash(notif.getPurpose());
        dialog.setTitle(formatTypeLabel(purpose) + " Details");
        dialog.setHeaderText(nonEmptyOrDash(notif.getTitle()));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setPadding(new Insets(16));
        content.setPrefWidth(520);

        HBox pills = new HBox(8);
        pills.setAlignment(Pos.CENTER_LEFT);
        Label badge = new Label(formatTypeLabel(purpose));
        badge.getStyleClass().add(resolveBadgeStyle(purpose));
        Label secPill = new Label("Section: " + nonEmptyOrDash(notif.getSection()));
        secPill.getStyleClass().add("badge-neutral");
        pills.getChildren().addAll(badge, secPill);

        GridPane grid = new GridPane();
        grid.setHgap(14);
        grid.setVgap(8);

        int r = 0;
        addRow(grid, r++, "Course:", nonEmptyOrDash(notif.getCourseCode()) + " — " + nonEmptyOrDash(notif.getCourseName()));
        addRow(grid, r++, "Faculty:", nonEmptyOrDash(notif.getResolvedSenderName()));
        addRow(grid, r++, "Semester:", nonEmptyOrDash(notif.getSemester()));

        Quiz linkedQuiz = findQuizById(fm, notif.getQuizId());
        Assignment linkedAssign = findAssignmentById(fm, notif.getAssignmentId());

        if (linkedQuiz != null) {
            addRow(grid, r++, "Quiz Slot:", "Quiz " + linkedQuiz.getQuizNumber() + " (Max " + linkedQuiz.getMaxMarks() + " marks)");
            addRow(grid, r++, "Quiz Date:", nonEmptyOrDash(linkedQuiz.getQuizDate()));
            addRow(grid, r++, "Time:", nonEmptyOrDash(linkedQuiz.getQuizTime() != null ? linkedQuiz.getQuizTime() : notif.getStartTime()));
            if (linkedQuiz.getDeadline() != null && !linkedQuiz.getDeadline().trim().isEmpty()) {
                addRow(grid, r++, "Deadline:", linkedQuiz.getDeadline().trim());
            }
            addRow(grid, r++, "Room:", nonEmptyOrDash(linkedQuiz.getRoomInfo() != null ? linkedQuiz.getRoomInfo() : notif.getRoomInfo()));
        } else if (linkedAssign != null) {
            addRow(grid, r++, "Max Marks:", String.valueOf(linkedAssign.getMaxMarks()));
            addRow(grid, r++, "Due Date:", nonEmptyOrDash(linkedAssign.getDueDate()));
            addRow(grid, r++, "Submission Time:", nonEmptyOrDash(linkedAssign.getDueTime() != null ? linkedAssign.getDueTime() : notif.getStartTime()));
            addRow(grid, r++, "Submission Mode:", nonEmptyOrDash(linkedAssign.getRoomInfo() != null ? linkedAssign.getRoomInfo() : notif.getRoomInfo()));
        } else {
            addRow(grid, r++, "Scheduled Date:", nonEmptyOrDash(notif.getScheduledDate()));
            addRow(grid, r++, "Time:", nonEmptyOrDash(notif.getStartTime()));
            if (notif.getDeadline() != null && !notif.getDeadline().trim().isEmpty()) {
                addRow(grid, r++, "Deadline:", notif.getDeadline().trim());
            }
            addRow(grid, r++, "Duration:", nonEmptyOrDash(notif.getDuration()));
            addRow(grid, r++, "Room / Location:", nonEmptyOrDash(notif.getRoomInfo()));
        }
        addRow(grid, r, "Published:", formatDisplayDateTime(notif.getPublishedAt()));

        VBox descBox = new VBox(4);
        descBox.getStyleClass().add("info-strip");
        Label descHdr = new Label("Details / Instructions");
        descHdr.getStyleClass().add("field-label");
        String bodyText = linkedAssign != null && linkedAssign.getDescription() != null && !linkedAssign.getDescription().isEmpty()
                ? linkedAssign.getDescription()
                : (linkedQuiz != null && linkedQuiz.getTopic() != null && !linkedQuiz.getTopic().isEmpty()
                ? "Topic: " + linkedQuiz.getTopic()
                : nonEmptyOrDash(notif.getDescription()));
        Label descVal = new Label(bodyText);
        descVal.setWrapText(true);
        descBox.getChildren().addAll(descHdr, descVal);

        content.getChildren().addAll(pills, new Separator(), grid, descBox);
        dialog.getDialogPane().setContent(content);
        dialog.showAndWait();
    }

    private static void showTicketSummaryDialog(FileManager fm, User viewer, StudentNotification notif) {
        Alert info = new Alert(Alert.AlertType.INFORMATION);
        LoginController.applyDialogStyle(info);
        info.setTitle("Support Ticket Notification");
        info.setHeaderText(nonEmptyOrDash(notif.getTitle()));
        String extra = "";
        try {
            SupportTicket t = fm.getTicketAuthorized(viewer.getUserId(), notif.getTicketId());
            extra = "\nTicket ID: " + t.getTicketId()
                    + "\nStatus: " + t.getStatus()
                    + "\nPriority: " + t.getPriority()
                    + "\nCategory: " + t.getCategory() + "\n";
        } catch (Exception ignored) {
        }
        info.setContentText(nonEmptyOrDash(notif.getDescription()) + extra);
        info.showAndWait();
    }

    private static Quiz findQuizById(FileManager fm, String quizId) {
        if (quizId == null || quizId.trim().isEmpty()) return null;
        for (Quiz q : fm.loadQuizzes()) {
            if (Objects.equals(quizId, q.getQuizId())) return q;
        }
        return null;
    }

    private static Assignment findAssignmentById(FileManager fm, String assignmentId) {
        if (assignmentId == null || assignmentId.trim().isEmpty()) return null;
        for (Assignment a : fm.loadAssignments()) {
            if (Objects.equals(assignmentId, a.getAssignmentId())) return a;
        }
        return null;
    }

    private static String formatTypeLabel(String purpose) {
        if (StudentNotification.TYPE_SUPPORT_TICKET.equalsIgnoreCase(purpose)) return "NEW TICKET";
        if (StudentNotification.TYPE_TICKET_REPLY.equalsIgnoreCase(purpose)) return "TICKET REPLY";
        if (StudentNotification.TYPE_TICKET_STATUS.equalsIgnoreCase(purpose)) return "TICKET STATUS";
        if (AcademicSchedulingRequest.PURPOSE_QUIZ.equalsIgnoreCase(purpose)) return "QUIZ";
        if (AcademicSchedulingRequest.PURPOSE_ASSIGNMENT.equalsIgnoreCase(purpose)) return "ASSIGNMENT";
        return purpose;
    }

    private static String resolveBadgeStyle(String purpose) {
        if (StudentNotification.TYPE_SUPPORT_TICKET.equalsIgnoreCase(purpose)) return "badge-warning";
        if (StudentNotification.TYPE_TICKET_REPLY.equalsIgnoreCase(purpose)) return "badge-info";
        if (StudentNotification.TYPE_TICKET_STATUS.equalsIgnoreCase(purpose)) return "badge-success";
        if (AcademicSchedulingRequest.PURPOSE_QUIZ.equalsIgnoreCase(purpose)) return "badge-info";
        return "badge-success";
    }

    private static void addRow(GridPane grid, int row, String key, String value) {
        Label k = new Label(key);
        k.getStyleClass().add("cr-meta-key");
        Label v = new Label(value);
        v.getStyleClass().add("cr-meta-val");
        v.setWrapText(true);
        grid.add(k, 0, row);
        grid.add(v, 1, row);
    }

    public static void syncNotificationAndTicketBadges(FileManager fm,
                                                       User user,
                                                       Button btnNotifications,
                                                       Button btnSupportTickets,
                                                       String baseTicketLabel) {
        if (fm == null || user == null) return;
        int notifUnread = fm.getUnreadNotificationCount(user.getUserId());
        if (btnNotifications != null) {
            btnNotifications.setText(notifUnread > 0 ? "Notifications (" + notifUnread + ")" : "Notifications");
            btnNotifications.getStyleClass().remove("notif-bell-unread");
            if (notifUnread > 0) {
                btnNotifications.getStyleClass().add("notif-bell-unread");
            }
        }
        if (btnSupportTickets != null) {
            int ticketUnread = fm.getUnreadTicketCountForUser(user.getUserId());
            String base = baseTicketLabel != null ? baseTicketLabel : "Support Ticket";
            btnSupportTickets.setText(ticketUnread > 0 ? base + " (" + ticketUnread + ")" : base);
            btnSupportTickets.getStyleClass().remove("nav-btn-unread");
            if (ticketUnread > 0 && !btnSupportTickets.getStyleClass().contains("nav-btn-active")) {
                btnSupportTickets.getStyleClass().add("nav-btn-unread");
            }
        }
    }

    public static String formatDisplayDateTime(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "-";
        try {
            return LocalDateTime.parse(iso.trim())
                    .format(DateTimeFormatter.ofPattern("MMM dd, yyyy  hh:mm a"));
        } catch (Exception e) {
            return iso;
        }
    }

    private static String nonEmptyOrDash(String s) {
        return (s != null && !s.trim().isEmpty()) ? s.trim() : "-";
    }
}
