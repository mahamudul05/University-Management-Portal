package com.diu.portal.controller;

import com.diu.portal.model.*;
import com.diu.portal.repository.FileManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * StudentController — strictly read-only Student Portal.
 * Displays enrolled courses, course-wise component results (Quiz 1-3, Quiz Avg,
 * Assignment, Presentation, Midterm, Final -> Total / 93 -> UGC Percentage Grade),
 * attendance with history & progress indicator, and credit-weighted Overall CGPA.
 */
public class StudentController {

    @FXML private Button btnBack;
    @FXML private Button btnNotifications;
    @FXML private Button btnThemeToggle;
    @FXML private Label crStatusHeaderPill;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label welcomeLabel;
    @FXML private StackPane contentArea;

    @FXML private Button btnDashboard;
    @FXML private Button btnProfile;
    @FXML private Button btnCourses;
    @FXML private Button btnRoutine;
    @FXML private Button btnResults;
    @FXML private Button btnAttendance;
    @FXML private Button btnGPA;
    @FXML private Button btnMessages;
    @FXML private Button btnSupportTickets;

    // 7. Personalized Class Routine, 8. Messages, 9. Notifications & 10. Support Tickets
    @FXML private VBox routinePanel;
    @FXML private VBox messagesView;
    @FXML private VBox notificationsPanel;
    @FXML private VBox ticketsPanel;
    @FXML private MessagingController messagesViewController;

    // 1. Dashboard Panel
    @FXML private VBox dashboardPanel;
    @FXML private HBox demoPasswordNoticeBox;
    @FXML private Label dashAvatarLabel;
    @FXML private Label dashNameLabel;
    @FXML private Label dashIdLabel;
    @FXML private Label dashRegLabel;
    @FXML private Label dashSectionLabel;
    @FXML private Label dashEmailLabel;
    @FXML private Label dashEnrolledLabel;
    @FXML private Label dashCGPALabel;
    @FXML private Label dashCgpaSubLabel;
    @FXML private Label dashAttendanceLabel;
    @FXML private Label dashFinalizedLabel;
    @FXML private TableView<Course> overviewTable;
    @FXML private TableColumn<Course, String> ovCodeCol;
    @FXML private TableColumn<Course, String> ovNameCol;
    @FXML private TableColumn<Course, String> ovSecCol;
    @FXML private TableColumn<Course, String> ovFacultyCol;
    @FXML private TableColumn<Course, String> ovQAvgCol;
    @FXML private TableColumn<Course, String> ovAssignCol;
    @FXML private TableColumn<Course, String> ovPresCol;
    @FXML private TableColumn<Course, String> ovMidCol;
    @FXML private TableColumn<Course, String> ovFinalCol;
    @FXML private TableColumn<Course, String> ovTotalCol;
    @FXML private TableColumn<Course, String> ovPctCol;
    @FXML private TableColumn<Course, String> ovGradeCol;

    // 2. My Profile Panel
    @FXML private VBox profilePanel;
    @FXML private Label profileAvatarLabel;
    @FXML private Label profileStudentId;
    @FXML private Label profileRegNumber;
    @FXML private Label profileName;
    @FXML private Label profileSection;
    @FXML private Label profileUsername;
    @FXML private Label profileEmail;
    @FXML private Label profileDept;
    @FXML private Label profileSemester;
    @FXML private Label profileCourseCount;

    // 3. My Courses Panel
    @FXML private VBox coursesPanel;
    @FXML private TableView<Course> coursesTable;
    @FXML private TableColumn<Course, String> scCodeCol;
    @FXML private TableColumn<Course, String> scNameCol;
    @FXML private TableColumn<Course, Number> scCreditCol;
    @FXML private TableColumn<Course, String> scTypeCol;
    @FXML private TableColumn<Course, String> scSectionCol;
    @FXML private TableColumn<Course, String> scFacultyCol;
    @FXML private TableColumn<Course, String> scAttCol;
    @FXML private TableColumn<Course, String> scStatusCol;

    // 4. My Results Panel
    @FXML private VBox resultsPanel;
    @FXML private ComboBox<String> resultCourseCombo;
    @FXML private TableView<BreakdownRow> courseBreakdownTable;
    @FXML private TableColumn<BreakdownRow, String> cbAssessCol;
    @FXML private TableColumn<BreakdownRow, String> cbObtainedCol;
    @FXML private TableColumn<BreakdownRow, String> cbTotalCol;
    @FXML private Label selectedCourseResultBanner;

    @FXML private TableView<Course> resultsTable;
    @FXML private TableColumn<Course, String> srCodeCol;
    @FXML private TableColumn<Course, String> srCourseCol;
    @FXML private TableColumn<Course, String> srQAvgCol;
    @FXML private TableColumn<Course, String> srAssignCol;
    @FXML private TableColumn<Course, String> srPresCol;
    @FXML private TableColumn<Course, String> srMidCol;
    @FXML private TableColumn<Course, String> srFinalCol;
    @FXML private TableColumn<Course, String> srTotalCol;
    @FXML private TableColumn<Course, String> srPctCol;
    @FXML private TableColumn<Course, String> srGradeCol;
    @FXML private TableColumn<Course, String> srGPCol;
    @FXML private Label resultsSummary;

    // 5. Attendance Panel
    @FXML private VBox attendancePanel;
    @FXML private Label attDetailTitleLabel;
    @FXML private Label attStatusBadge;
    @FXML private Label attTotalClassesLabel;
    @FXML private Label attAttendedLabel;
    @FXML private Label attMissedLabel;
    @FXML private Label attPercentLabel;
    @FXML private ProgressBar attProgressBar;
    @FXML private TableView<Course> attendanceTable;
    @FXML private TableColumn<Course, String> atCodeCol;
    @FXML private TableColumn<Course, String> atNameCol;
    @FXML private TableColumn<Course, String> atFacultyCol;
    @FXML private TableColumn<Course, Number> atTotalCol;
    @FXML private TableColumn<Course, Number> atAttendedCol;
    @FXML private TableColumn<Course, Number> atAbsentCol;
    @FXML private TableColumn<Course, String> atPercentCol;
    @FXML private TableColumn<Course, String> atStatusCol;
    @FXML private TableView<Attendance.SessionEntry> attHistoryTable;
    @FXML private TableColumn<Attendance.SessionEntry, String> ahDateCol;
    @FXML private TableColumn<Attendance.SessionEntry, String> ahStatusCol;

    // 6. GPA Panel
    @FXML private VBox gpaPanel;
    @FXML private Label gpaScoreLabel;
    @FXML private Label gpaTotalCreditsLabel;
    @FXML private Label gpaGradedCreditsLabel;
    @FXML private Label gpaStatusLabel;
    @FXML private TableView<Course> gpaBreakdownTable;
    @FXML private TableColumn<Course, String> gbCodeCol;
    @FXML private TableColumn<Course, String> gbNameCol;
    @FXML private TableColumn<Course, Number> gbCreditCol;
    @FXML private TableColumn<Course, String> gbMarksCol;
    @FXML private TableColumn<Course, String> gbPctCol;
    @FXML private TableColumn<Course, String> gbGradeCol;
    @FXML private TableColumn<Course, String> gbGPCol;

    @FXML private TableView<ScaleRow> gradingScaleTable;
    @FXML private TableColumn<ScaleRow, String> gsRangeCol;
    @FXML private TableColumn<ScaleRow, String> gsGradeCol;
    @FXML private TableColumn<ScaleRow, String> gsPointCol;
    @FXML private TableColumn<ScaleRow, String> gsRemarksCol;

    private final FileManager fileManager = new FileManager();
    private final NavigationManager navManager = NavigationManager.getInstance();
    private Student currentStudent;
    private String sessionKey;
    private boolean suppressFilterListeners = false;
    private int latestUnreadMessages = 0;

    private long cachedCoursesVersion = -1L;
    private List<Course> cachedCourses;

    public void initData(User user) {
        this.currentStudent = fileManager.findStudentById(user.getUserId());
        if (this.currentStudent == null) this.currentStudent = fileManager.findStudentByUsername(user.getUsername());
        if (this.currentStudent == null && user instanceof Student) this.currentStudent = (Student) user;

        this.sessionKey = NavigationManager.sessionKeyFor(this.currentStudent);
        navManager.resetSession(sessionKey);

        welcomeLabel.setText(currentStudent.getName());
        UiComponentHelper.applyTopbarUserAvatar(welcomeLabel, currentStudent, false);
        ThemeManager.getInstance().syncToggleButton(btnThemeToggle);
        refreshCrHeaderPill();
        setupTables();
        populateGradingScaleReference();
        if (messagesViewController != null) {
            messagesViewController.initMessaging(currentStudent, this::updateMessagesBadge);
            messagesViewController.setNotificationCallbacks(
                    this::refreshNotificationAndTicketBadges,
                    this::openSupportTicketById);
        }
        refreshNotificationAndTicketBadges();
        navigateTo(NavigationManager.NavigationEntry.of("DASHBOARD", "Dashboard",
                "Student academic overview, courses, results, and attendance", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void handleThemeToggle(ActionEvent event) {
        ThemeManager.getInstance().toggleTheme(pageTitle.getScene(), contentArea, btnThemeToggle);
    }

    private void refreshCrHeaderPill() {
        if (crStatusHeaderPill == null || currentStudent == null) return;
        List<String> badges = fileManager.getStudentDesignationBadges(currentStudent.getUserId());
        if (badges.isEmpty()) {
            crStatusHeaderPill.setVisible(false);
            crStatusHeaderPill.setManaged(false);
        } else {
            String first = badges.get(0);
            boolean isCr = first.startsWith(SectionDesignation.ROLE_CR + " ");
            crStatusHeaderPill.getStyleClass().setAll(isCr ? "badge-cr" : "badge-cocr");
            crStatusHeaderPill.setText(String.join(" • ", badges));
            crStatusHeaderPill.setVisible(true);
            crStatusHeaderPill.setManaged(true);
        }
    }

    // ============================================================
    //  NAVIGATION & GLOBAL BACK HISTORY
    // ============================================================

    private void showPanel(VBox panel, String title, String subtitle, Button activeBtn) {
        VBox[] panels = {
                dashboardPanel, profilePanel, coursesPanel, routinePanel, resultsPanel,
                attendancePanel, gpaPanel, messagesView, notificationsPanel, ticketsPanel
        };
        for (VBox p : panels) {
            if (p == null) continue;
            boolean show = (p == panel);
            p.setVisible(show);
            p.setManaged(show);
        }
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);

        Button[] navButtons = {btnDashboard, btnProfile, btnCourses, btnRoutine, btnResults, btnAttendance, btnGPA, btnMessages, btnSupportTickets};
        for (Button btn : navButtons) {
            if (btn == null) continue;
            btn.getStyleClass().removeAll("nav-btn", "nav-btn-active", "nav-btn-unread");
            btn.getStyleClass().add(btn == activeBtn ? "nav-btn-active" : "nav-btn");
        }
        if (latestUnreadMessages > 0 && activeBtn != btnMessages) {
            btnMessages.getStyleClass().add("nav-btn-unread");
        }
        refreshNotificationAndTicketBadges();
        navManager.updateBackButton(btnBack, sessionKey);
    }

    @FXML
    void handleBack(ActionEvent event) {
        NavigationManager.NavigationEntry previous = navManager.popBack(sessionKey);
        if (previous == null) {
            navManager.updateBackButton(btnBack, sessionKey);
            return;
        }
        navManager.runRestoring(sessionKey, () -> renderEntry(previous, true));
    }

    private void navigateTo(NavigationManager.NavigationEntry target, boolean restoring) {
        if (!restoring) {
            navManager.navigate(sessionKey, target, this::captureCurrentState);
        }
        renderEntry(target, restoring);
    }

    private void captureCurrentState(NavigationManager.NavigationEntry entry) {
        if (entry == null) return;
        String route = entry.getRouteId();
        Map<String, Object> state = new HashMap<>();
        state.put("dataVersion", FileManager.getDataVersion());

        if (cachedCourses != null) {
            state.put("cachedCourses", cachedCourses);
        }
        if ("RESULTS".equals(route)) {
            state.put("selectedCourseItem", resultCourseCombo.getValue());
        } else if ("ATTENDANCE".equals(route)) {
            Course selected = attendanceTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                state.put("selectedCourseId", selected.getCourseId());
            }
        } else if ("ROUTINE".equals(route) && routinePanel != null && !routinePanel.getChildren().isEmpty()) {
            Object extractor = routinePanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof java.util.function.Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> rState = ((java.util.function.Supplier<Map<String, Object>>) extractor).get();
                if (rState != null) state.putAll(rState);
            }
        } else if ("MESSAGES".equals(route) && messagesViewController != null) {
            state.put("search", messagesViewController.getSearchText());
            state.put("convOnly", messagesViewController.isConversationsOnlyFilter());
            state.put("partnerUserId", messagesViewController.getSelectedPartnerUserId());
        } else if ("NOTIFICATIONS".equals(route) && notificationsPanel != null && !notificationsPanel.getChildren().isEmpty()) {
            Object extractor = notificationsPanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof java.util.function.Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> nState = ((java.util.function.Supplier<Map<String, Object>>) extractor).get();
                if (nState != null) state.putAll(nState);
            }
        } else if (("TICKETS".equals(route) || route.startsWith("TICKETS:"))
                && ticketsPanel != null && !ticketsPanel.getChildren().isEmpty()) {
            Object extractor = ticketsPanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof java.util.function.Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> tState = ((java.util.function.Supplier<Map<String, Object>>) extractor).get();
                if (tState != null) state.putAll(tState);
            }
        }

        entry.setState(state);
        entry.setDataVersion(FileManager.getDataVersion());
    }

    @SuppressWarnings("unchecked")
    private void renderEntry(NavigationManager.NavigationEntry entry, boolean restoring) {
        String route = entry.getRouteId();
        Map<String, Object> state = restoring ? entry.getState() : Map.of();
        long currentVersion = FileManager.getDataVersion();
        if (restoring && entry.getDataVersion() == currentVersion
                && state.get("cachedCourses") instanceof List<?>) {
            cachedCourses = (List<Course>) state.get("cachedCourses");
            cachedCoursesVersion = currentVersion;
        }

        if ("DASHBOARD".equals(route)) {
            showPanel(dashboardPanel, "Dashboard", "Student academic overview, courses, results, and attendance", btnDashboard);
            refreshDashboard();
        } else if ("PROFILE".equals(route)) {
            showPanel(profilePanel, "My Profile", "Personal academic identity and registration details (read-only)", btnProfile);
            refreshProfile();
        } else if ("COURSES".equals(route)) {
            showPanel(coursesPanel, "My Courses", "Enrolled courses, credits, course sections, and faculty", btnCourses);
            refreshCourses();
        } else if ("RESULTS".equals(route)) {
            showPanel(resultsPanel, "My Results", "Course-wise Quiz 1-3, Assignment, Presentation, Midterm, Final, and UGC Grade", btnResults);
            if (restoring && state.get("selectedCourseItem") instanceof String) {
                suppressFilterListeners = true;
                try {
                    resultCourseCombo.setValue((String) state.get("selectedCourseItem"));
                } finally {
                    suppressFilterListeners = false;
                }
            }
            refreshResults();
        } else if ("ATTENDANCE".equals(route)) {
            showPanel(attendancePanel, "Attendance", "Course-wise attendance percentage and class date history", btnAttendance);
            refreshAttendance();
            if (restoring && state.get("selectedCourseId") instanceof String) {
                String targetCid = (String) state.get("selectedCourseId");
                for (Course c : attendanceTable.getItems()) {
                    if (Objects.equals(c.getCourseId(), targetCid)) {
                        attendanceTable.getSelectionModel().select(c);
                        updateAttendanceDetailCard(c);
                        break;
                    }
                }
            }
        } else if ("GPA".equals(route)) {
            showPanel(gpaPanel, "GPA & CGPA", "Course GPA, credit-weighted Overall CGPA, and UGC grading scale", btnGPA);
            refreshGPAPanel();
        } else if ("ROUTINE".equals(route) || route.startsWith("ROUTINE:")) {
            // Strict server/DB authorization: ignore any client-supplied suffix and enforce DB identity!
            if (route.startsWith("ROUTINE:") && currentStudent != null) {
                String requestedSec = route.substring("ROUTINE:".length()).trim();
                String ownCanon = MasterRoutineEntry.canonicalBatchSectionKey(
                        currentStudent.getResolvedBatch(), currentStudent.getSection());
                if (!requestedSec.isEmpty()
                        && !requestedSec.equalsIgnoreCase(ownCanon)
                        && !requestedSec.equalsIgnoreCase(currentStudent.getSection())) {
                    // Explicitly hit backend authorization barrier
                    fileManager.getPublishedSlotsForSectionAuthorized(currentStudent.getUserId(), "", requestedSec, null);
                }
            }
            if (routinePanel != null) {
                routinePanel.getChildren().setAll(MasterRoutinePanelHelper.buildStudentRoutineView(
                        fileManager, currentStudent, restoring ? state : null));
            }
            showPanel(routinePanel, "My Class Routine",
                    "Personalized weekly timetable, ongoing & upcoming classes for your assigned section", btnRoutine);
        } else if ("MESSAGES".equals(route)) {
            showPanel(messagesView, "Messages", "Private 1-on-1 conversations with University Faculty", btnMessages);
            if (messagesViewController != null) {
                if (restoring) {
                    String search = state.get("search") instanceof String ? (String) state.get("search") : "";
                    boolean convOnly = Boolean.TRUE.equals(state.get("convOnly"));
                    String partnerId = state.get("partnerUserId") instanceof String
                            ? (String) state.get("partnerUserId") : null;
                    messagesViewController.restoreState(search, convOnly, partnerId);
                } else {
                    messagesViewController.onPanelActivated();
                }
            }
        } else if ("NOTIFICATIONS".equals(route)) {
            if (notificationsPanel != null) {
                notificationsPanel.getChildren().setAll(NotificationDetailHelper.buildNotificationInboxPanel(
                        fileManager, currentStudent, restoring ? state : null,
                        this::refreshNotificationAndTicketBadges, this::openSupportTicketById));
            }
            showPanel(notificationsPanel, "Notifications Inbox",
                    "Quiz alerts, Assignment deadlines, Announcements, and Support Ticket updates", null);
        } else if ("TICKETS".equals(route) || route.startsWith("TICKETS:")) {
            String targetTicketId = route.startsWith("TICKETS:") ? route.substring("TICKETS:".length()) : null;
            if (ticketsPanel != null) {
                ticketsPanel.getChildren().setAll(SupportTicketPanelHelper.buildUserTicketPanel(
                        fileManager, currentStudent, restoring ? state : null,
                        targetTicketId, this::refreshNotificationAndTicketBadges));
            }
            showPanel(ticketsPanel, "Support Ticket",
                    "Submit help requests to Administration and track ticket replies & status", btnSupportTickets);
        }
        navManager.updateBackButton(btnBack, sessionKey);
    }

    @FXML
    void showDashboard(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("DASHBOARD", "Dashboard",
                "Student academic overview, courses, results, and attendance", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showProfile(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("PROFILE", "My Profile",
                "Personal academic identity and registration details (read-only)", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showCourses(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("COURSES", "My Courses",
                "Enrolled courses, credits, course sections, and faculty", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showRoutine(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ROUTINE", "My Class Routine",
                "Personalized weekly timetable, ongoing & upcoming classes for your assigned section", null, FileManager.getDataVersion()), false);
    }

    /**
     * Guarded direct-navigation helper enforcing backend DB authorization even if someone attempts
     * to navigate to another section route programmatically.
     */
    public void navigateToRoutineSectionDirect(String requestedSection) {
        String r = (requestedSection != null && !requestedSection.trim().isEmpty())
                ? "ROUTINE:" + requestedSection.trim() : "ROUTINE";
        navigateTo(NavigationManager.NavigationEntry.of(r, "My Class Routine",
                "Personalized weekly timetable", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showResults(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("RESULTS", "My Results",
                "Course-wise Quiz 1-3, Assignment, Presentation, Midterm, Final, and UGC Grade", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showAttendance(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ATTENDANCE", "Attendance",
                "Course-wise attendance percentage and class date history", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showGPA(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("GPA", "GPA & CGPA",
                "Course GPA, credit-weighted Overall CGPA, and UGC grading scale", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showMessages(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("MESSAGES", "Messages",
                "Private 1-on-1 conversations with University Faculty", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showNotifications(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("NOTIFICATIONS", "Notifications Inbox",
                "Quiz alerts, Assignment deadlines, Announcements, and Support Ticket updates", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showSupportTickets(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("TICKETS", "Support Ticket",
                "Submit help requests to Administration and track ticket replies & status", null, FileManager.getDataVersion()), false);
    }

    public void openSupportTicketById(String ticketId) {
        String r = (ticketId != null && !ticketId.trim().isEmpty()) ? "TICKETS:" + ticketId.trim() : "TICKETS";
        navigateTo(NavigationManager.NavigationEntry.of(r, "Support Ticket",
                "Submit help requests to Administration and track ticket replies & status", null, FileManager.getDataVersion()), false);
    }

    private void refreshNotificationAndTicketBadges() {
        NotificationDetailHelper.syncNotificationAndTicketBadges(
                fileManager, currentStudent, btnNotifications, btnSupportTickets, "Support Ticket");
    }

    private void updateMessagesBadge(int unreadCount) {
        this.latestUnreadMessages = unreadCount;
        refreshCrHeaderPill();
        btnMessages.setText(unreadCount > 0 ? "Messages (" + unreadCount + ")" : "Messages");
        btnMessages.getStyleClass().remove("nav-btn-unread");
        if (unreadCount > 0 && !btnMessages.getStyleClass().contains("nav-btn-active")) {
            btnMessages.getStyleClass().add("nav-btn-unread");
        }
        refreshNotificationAndTicketBadges();
    }

    @FXML
    void handleLogout(ActionEvent event) {
        if (messagesViewController != null) {
            messagesViewController.stopAutoRefresh();
        }
        navManager.clearSession(sessionKey);
        Stage stage = (Stage) pageTitle.getScene().getWindow();
        LoginController.logout(stage);
    }

    // ============================================================
    //  TABLE SETUP
    // ============================================================

    private void setupTables() {
        TableView<?>[] tables = {
                overviewTable, coursesTable, courseBreakdownTable, resultsTable,
                attendanceTable, attHistoryTable, gpaBreakdownTable, gradingScaleTable
        };
        for (TableView<?> t : tables) {
            t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            t.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                    "No Records Available",
                    "Academic data will appear here automatically once updated by your faculty or administration."));
        }
        attHistoryTable.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                "No Class Sessions Yet",
                "Select an enrolled course on the left to inspect recorded attendance dates."));

        // 1. Dashboard Overview Table
        ovCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        ovNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        ovSecCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseSection()));
        ovFacultyCol.setCellValueFactory(c -> new SimpleStringProperty(resolveFacultyName(c.getValue())));
        ovQAvgCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "qavg")));
        ovAssignCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "assign")));
        ovPresCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "pres")));
        ovMidCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "mid")));
        ovFinalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "final")));
        ovTotalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "total")));
        ovPctCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "pct")));
        ovGradeCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "grade")));

        // 3. My Courses Table
        scCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        scNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        scCreditCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        scTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseType()));
        scSectionCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseSection()));
        scFacultyCol.setCellValueFactory(c -> new SimpleStringProperty(resolveFacultyName(c.getValue())));
        scAttCol.setCellValueFactory(c -> new SimpleStringProperty(formatAttendancePct(c.getValue().getCourseId())));
        scStatusCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "grade")));

        // 4. My Results Breakdown & Summary
        cbAssessCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().assessment));
        cbObtainedCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().obtained));
        cbTotalCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().maximum));

        srCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        srCourseCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        srQAvgCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "qavg")));
        srAssignCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "assign")));
        srPresCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "pres")));
        srMidCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "mid")));
        srFinalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "final")));
        srTotalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "total")));
        srPctCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "pct")));
        srGradeCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "grade")));
        srGPCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "gp")));

        // 5. Attendance Table & History
        atCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        atNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        atFacultyCol.setCellValueFactory(c -> new SimpleStringProperty(resolveFacultyName(c.getValue())));
        atTotalCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(currentStudent.getUserId(), c.getValue().getCourseId());
            return new SimpleIntegerProperty(a != null ? a.getTotalClasses() : 0);
        });
        atAttendedCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(currentStudent.getUserId(), c.getValue().getCourseId());
            return new SimpleIntegerProperty(a != null ? a.getClassesAttended() : 0);
        });
        atAbsentCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(currentStudent.getUserId(), c.getValue().getCourseId());
            return new SimpleIntegerProperty(a != null ? a.getClassesMissed() : 0);
        });
        atPercentCol.setCellValueFactory(c -> new SimpleStringProperty(formatAttendancePct(c.getValue().getCourseId())));
        atStatusCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(currentStudent.getUserId(), c.getValue().getCourseId());
            return new SimpleStringProperty(a != null ? a.getAttendanceStatus() : "No Classes");
        });

        ahDateCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getDate())));
        ahStatusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isPresent() ? "Present" : "Absent"));

        attendanceTable.getSelectionModel().selectedItemProperty().addListener((obs, o, selected) -> {
            if (selected != null) updateAttendanceDetailCard(selected);
        });

        // 6. GPA Breakdown Table & UGC Scale
        gbCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        gbNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        gbCreditCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        gbMarksCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "total")));
        gbPctCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "pct")));
        gbGradeCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "grade")));
        gbGPCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue().getCourseId(), "gp")));

        gsRangeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().range));
        gsGradeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().grade));
        gsPointCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().point));
        gsRemarksCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().remarks));
    }

    private void populateGradingScaleReference() {
        List<ScaleRow> rows = List.of(
                new ScaleRow("80 - 100%", "A+", "4.00", "Outstanding"),
                new ScaleRow("75 - 79%",  "A",  "3.75", "Excellent"),
                new ScaleRow("70 - 74%",  "A-", "3.50", "Very Good"),
                new ScaleRow("65 - 69%",  "B+", "3.25", "Good"),
                new ScaleRow("60 - 64%",  "B",  "3.00", "Satisfactory"),
                new ScaleRow("55 - 59%",  "B-", "2.75", "Above Average"),
                new ScaleRow("50 - 54%",  "C+", "2.50", "Average"),
                new ScaleRow("45 - 49%",  "C",  "2.25", "Below Average"),
                new ScaleRow("40 - 44%",  "D",  "2.00", "Pass"),
                new ScaleRow("00 - 39%",  "F",  "0.00", "Fail")
        );
        gradingScaleTable.setItems(FXCollections.observableArrayList(rows));
    }

    // ============================================================
    //  DATA REFRESHERS
    // ============================================================

    private List<Course> reloadStudentAndCourses() {
        long ver = FileManager.getDataVersion();
        if (cachedCourses == null || cachedCoursesVersion != ver) {
            Student fresh = fileManager.findStudentById(currentStudent.getUserId());
            if (fresh != null) {
                currentStudent = fresh;
                welcomeLabel.setText(currentStudent.getName());
            }
            cachedCourses = fileManager.getCoursesForStudent(currentStudent.getUserId());
            cachedCoursesVersion = ver;
        }
        return cachedCourses;
    }

    private String resolveFacultyName(Course c) {
        Faculty f = fileManager.findFacultyForCourse(c);
        return f != null ? f.getName() : "Not Assigned";
    }

    private void refreshDashboard() {
        List<Course> myCourses = reloadStudentAndCourses();
        int finalized = 0;
        boolean hasAnyClasses = false;
        for (Course c : myCourses) {
            ExamResult er = fileManager.getExamResult(currentStudent.getUserId(), c.getCourseId());
            if (er != null && er.isFinalized()) finalized++;
            Attendance att = fileManager.getAttendance(currentStudent.getUserId(), c.getCourseId());
            if (att != null && att.getTotalClasses() > 0) hasAnyClasses = true;
        }

        boolean showDemoWarn = currentStudent.isMustChangePassword();
        demoPasswordNoticeBox.setVisible(showDemoWarn);
        demoPasswordNoticeBox.setManaged(showDemoWarn);

        if (dashAvatarLabel != null) {
            UiComponentHelper.applyUserAvatarToLabel(dashAvatarLabel, currentStudent, false, 44);
        }
        UiComponentHelper.applyTopbarUserAvatar(welcomeLabel, currentStudent, false);
        dashNameLabel.setText(currentStudent.getName());
        dashIdLabel.setText(currentStudent.getStudentId());
        dashRegLabel.setText(nonEmptyOrDash(currentStudent.getRegistrationNumber()));
        dashSectionLabel.setText(currentStudent.getSection());
        dashEmailLabel.setText(nonEmptyOrDash(currentStudent.getEmail()));

        Double cgpa = fileManager.calculateStudentCGPA(currentStudent.getUserId());
        dashEnrolledLabel.setText(String.valueOf(myCourses.size()));
        dashCGPALabel.setText(cgpa != null ? String.format("%.2f", cgpa) : "Pending");
        dashCgpaSubLabel.setText(cgpa != null ? "Credit-weighted across " + finalized + " course(s)" : "Awaiting finalized grades");
        dashAttendanceLabel.setText(hasAnyClasses
                ? String.format("%.2f%%", fileManager.getOverallAttendancePercentage(currentStudent.getUserId()))
                : "N/A");
        dashFinalizedLabel.setText(finalized + " / " + myCourses.size());

        overviewTable.setItems(FXCollections.observableArrayList(myCourses));
    }

    private void refreshProfile() {
        List<Course> myCourses = reloadStudentAndCourses();
        if (profilePanel != null) {
            profilePanel.getChildren().setAll(ProfileManagementHelper.buildStudentSelfProfilePane(
                    fileManager,
                    currentStudent,
                    () -> {
                        refreshDashboard();
                        refreshProfile();
                        if (messagesViewController != null) messagesViewController.refreshAll(false);
                    },
                    () -> openChangePasswordDialog(null)
            ));
        }
        if (profileAvatarLabel != null) {
            UiComponentHelper.applyUserAvatarToLabel(profileAvatarLabel, currentStudent, false, 48);
        }
        if (profileStudentId != null) profileStudentId.setText(currentStudent.getStudentId());
        if (profileRegNumber != null) profileRegNumber.setText(nonEmptyOrDash(currentStudent.getRegistrationNumber()));
        if (profileName != null) profileName.setText(currentStudent.getName());
        if (profileSection != null) profileSection.setText(currentStudent.getSection());
        if (profileUsername != null) profileUsername.setText(currentStudent.getUsername());
        if (profileEmail != null) profileEmail.setText(nonEmptyOrDash(currentStudent.getEmail()));
        if (profileDept != null) profileDept.setText(currentStudent.getDepartment());
        if (profileSemester != null) profileSemester.setText("Semester " + currentStudent.getSemester());
        if (profileCourseCount != null) profileCourseCount.setText(myCourses.size() + " courses");
    }

    private void refreshCourses() {
        coursesTable.setItems(FXCollections.observableArrayList(reloadStudentAndCourses()));
    }

    private void refreshResults() {
        List<Course> myCourses = reloadStudentAndCourses();
        resultsTable.setItems(FXCollections.observableArrayList(myCourses));

        suppressFilterListeners = true;
        try {
            String prev = resultCourseCombo.getValue();
            resultCourseCombo.getItems().clear();
            for (Course c : myCourses) {
                resultCourseCombo.getItems().add(c.getCourseId() + " - " + c.getCourseCode() + " [" + c.getCourseSection() + "]: " + c.getCourseName());
            }
            if (prev != null && resultCourseCombo.getItems().contains(prev)) {
                resultCourseCombo.setValue(prev);
            } else if (!resultCourseCombo.getItems().isEmpty()) {
                resultCourseCombo.setValue(resultCourseCombo.getItems().get(0));
            }
        } finally {
            suppressFilterListeners = false;
        }
        updateSelectedCourseBreakdown();

        int finalized = 0;
        for (Course c : myCourses) {
            ExamResult er = fileManager.getExamResult(currentStudent.getUserId(), c.getCourseId());
            if (er != null && er.isFinalized()) finalized++;
        }
        Double cgpa = fileManager.calculateStudentCGPA(currentStudent.getUserId());
        resultsSummary.setText(String.format("Overall CGPA: %s   |   Finalized Courses: %d / %d   |   Pending: %d",
                cgpa != null ? String.format("%.2f / 4.00", cgpa) : "Pending",
                finalized, myCourses.size(), (myCourses.size() - finalized)));
    }

    @FXML
    void onResultCourseSelected(ActionEvent event) {
        if (!suppressFilterListeners) {
            updateSelectedCourseBreakdown();
        }
    }

    private void updateSelectedCourseBreakdown() {
        String selected = resultCourseCombo.getValue();
        if (selected == null) {
            courseBreakdownTable.getItems().clear();
            selectedCourseResultBanner.setText("No enrolled course selected");
            return;
        }
        String courseId = selected.split(" - ")[0].trim();
        ExamResult er = fileManager.getExamResult(currentStudent.getUserId(), courseId);

        String q1 = (er != null && er.getQuiz1Marks() != null) ? fmtNum(er.getQuiz1Marks()) : "Pending";
        String q2 = (er != null && er.getQuiz2Marks() != null) ? fmtNum(er.getQuiz2Marks()) : "Pending";
        String q3 = (er != null && er.getQuiz3Marks() != null) ? fmtNum(er.getQuiz3Marks()) : "Pending";
        String qAvg = (er != null && er.getQuizAverage() != null) ? String.format("%.2f", er.getQuizAverage()) : "Pending";
        String assign = (er != null && er.getAssignmentMarks() != null) ? fmtNum(er.getAssignmentMarks()) : "Pending";
        String pres = (er != null && er.getPresentationMarks() != null) ? fmtNum(er.getPresentationMarks()) : "Pending";
        String mid = (er != null && er.getMidtermMarks() != null) ? fmtNum(er.getMidtermMarks()) : "Pending";
        String fin = (er != null && er.getFinalExamMarks() != null) ? fmtNum(er.getFinalExamMarks()) : "Pending";

        boolean finalized = er != null && er.isFinalized();
        String tot = finalized ? String.format("%.2f", er.getTotalMarks()) : "Pending";
        String pct = finalized ? String.format("%.2f%%", er.getPercentage()) : "Pending";

        List<BreakdownRow> rows = List.of(
                new BreakdownRow("Quiz 1", q1, "15"),
                new BreakdownRow("Quiz 2", q2, "15"),
                new BreakdownRow("Quiz 3", q3, "15"),
                new BreakdownRow("Quiz Average (Q1 + Q2 + Q3) / 3", qAvg, "15"),
                new BreakdownRow("Assignment", assign, "5"),
                new BreakdownRow("Presentation", pres, "8"),
                new BreakdownRow("Midterm", mid, "25"),
                new BreakdownRow("Final", fin, "40"),
                new BreakdownRow("Total", tot, "93"),
                new BreakdownRow("Percentage", pct, "100.00%")
        );
        courseBreakdownTable.setItems(FXCollections.observableArrayList(rows));

        if (finalized) {
            selectedCourseResultBanner.setText(String.format(
                    "Letter Grade: %s   |   Grade Point: %.2f   |   Remarks: %s   |   Attendance: %s",
                    er.getLetterGrade(), er.getGradePoint(), er.getRemarks(), formatAttendancePct(courseId)));
        } else {
            selectedCourseResultBanner.setText("Letter Grade: Pending   |   Grade Point: -   |   Remarks: Incomplete   |   Attendance: "
                    + formatAttendancePct(courseId));
        }
    }

    private void refreshAttendance() {
        List<Course> myCourses = reloadStudentAndCourses();
        attendanceTable.setItems(FXCollections.observableArrayList(myCourses));
        if (!myCourses.isEmpty()) {
            attendanceTable.getSelectionModel().select(0);
            updateAttendanceDetailCard(myCourses.get(0));
        } else {
            attDetailTitleLabel.setText("Course Attendance Summary");
            attTotalClassesLabel.setText("0");
            attAttendedLabel.setText("0");
            attMissedLabel.setText("0");
            attPercentLabel.setText("0.00%");
            attStatusBadge.setText("No Courses");
            attProgressBar.setProgress(0.0);
            attHistoryTable.getItems().clear();
        }
    }

    private void updateAttendanceDetailCard(Course course) {
        Attendance att = fileManager.getAttendance(currentStudent.getUserId(), course.getCourseId());
        int total = att != null ? att.getTotalClasses() : 0;
        int attended = att != null ? att.getClassesAttended() : 0;
        int absent = att != null ? att.getClassesMissed() : 0;
        double pct = att != null ? att.getAttendancePercentage() : 0.0;
        String status = att != null ? att.getAttendanceStatus() : "No Classes";

        attDetailTitleLabel.setText(course.getCourseCode() + " [" + course.getCourseSection() + "] — " + course.getCourseName());
        attTotalClassesLabel.setText(String.valueOf(total));
        attAttendedLabel.setText(String.valueOf(attended));
        attMissedLabel.setText(String.valueOf(absent));
        attPercentLabel.setText(total > 0 ? String.format("%.2f%%", pct) : "0.00%");
        attStatusBadge.setText(status);

        attProgressBar.setProgress(total > 0 ? Math.min(1.0, pct / 100.0) : 0.0);
        attProgressBar.getStyleClass().removeAll("attendance-good", "attendance-warn", "attendance-low");
        if (total > 0) {
            if (pct >= 75.0) attProgressBar.getStyleClass().add("attendance-good");
            else if (pct >= 60.0) attProgressBar.getStyleClass().add("attendance-warn");
            else attProgressBar.getStyleClass().add("attendance-low");
        }
        attHistoryTable.setItems(FXCollections.observableArrayList(
                att != null ? att.getSessions() : List.of()));
    }

    private void refreshGPAPanel() {
        List<Course> myCourses = reloadStudentAndCourses();
        double totalCredits = 0.0;
        double finalizedCredits = 0.0;
        int finalizedCount = 0;

        for (Course c : myCourses) {
            totalCredits += c.getCredit();
            ExamResult er = fileManager.getExamResult(currentStudent.getUserId(), c.getCourseId());
            if (er != null && er.isFinalized()) {
                finalizedCredits += c.getCredit();
                finalizedCount++;
            }
        }
        int pendingCount = myCourses.size() - finalizedCount;
        Double cgpa = fileManager.calculateStudentCGPA(currentStudent.getUserId());

        gpaScoreLabel.setText(cgpa != null ? String.format("%.2f", cgpa) : "Pending");
        gpaTotalCreditsLabel.setText(String.format("%.1f", totalCredits));
        gpaGradedCreditsLabel.setText(String.format("%.1f", finalizedCredits));
        gpaStatusLabel.setText(finalizedCount + " Finalized / " + pendingCount + " Pending");

        gpaBreakdownTable.setItems(FXCollections.observableArrayList(myCourses));
    }

    @FXML
    void openChangePasswordDialog(ActionEvent event) {
        Dialog<String> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Change Account Password");
        dialog.setHeaderText("Update login password for " + currentStudent.getStudentId());

        ButtonType saveBtn = new ButtonType("Update Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(18));
        PasswordField currentField = new PasswordField();
        PasswordField newField = new PasswordField();
        PasswordField confirmField = new PasswordField();

        grid.add(new Label("Current Password *:"), 0, 0); grid.add(currentField, 1, 0);
        grid.add(new Label("New Password *:"), 0, 1);     grid.add(newField, 1, 1);
        grid.add(new Label("Confirm Password *:"), 0, 2); grid.add(confirmField, 1, 2);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            String cur = currentField.getText();
            String nw = newField.getText();
            String cf = confirmField.getText();
            if (!User.verifyPassword(cur, currentStudent.getPassword())) {
                showAlert(Alert.AlertType.ERROR, "Authentication Error", "Current password is incorrect.");
                ev.consume();
                return;
            }
            if (nw == null || nw.trim().length() < 6) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "New password must be at least 6 characters.");
                ev.consume();
                return;
            }
            if (!nw.equals(cf)) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Passwords do not match.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn ? newField.getText().trim() : null);
        dialog.showAndWait().ifPresent(newPass -> {
            currentStudent.setPassword(newPass);
            currentStudent.setMustChangePassword(false);
            fileManager.updateStudent(currentStudent);
            showAlert(Alert.AlertType.INFORMATION, "Password Updated", "Password updated securely.");
            refreshDashboard();
        });
    }

    // ============================================================
    //  FORMATTING HELPERS & ROW MODELS
    // ============================================================

    private String formatComp(String courseId, String key) {
        ExamResult er = fileManager.getExamResult(currentStudent.getUserId(), courseId);
        if (er == null) return "Pending";
        switch (key) {
            case "q1": return er.getQuiz1Marks() != null ? fmtNum(er.getQuiz1Marks()) : "Pending";
            case "q2": return er.getQuiz2Marks() != null ? fmtNum(er.getQuiz2Marks()) : "Pending";
            case "q3": return er.getQuiz3Marks() != null ? fmtNum(er.getQuiz3Marks()) : "Pending";
            case "qavg": return er.getQuizAverage() != null ? String.format("%.2f", er.getQuizAverage()) : "Pending";
            case "assign": return er.getAssignmentMarks() != null ? fmtNum(er.getAssignmentMarks()) : "Pending";
            case "pres": return er.getPresentationMarks() != null ? fmtNum(er.getPresentationMarks()) : "Pending";
            case "mid": return er.getMidtermMarks() != null ? fmtNum(er.getMidtermMarks()) : "Pending";
            case "final": return er.getFinalExamMarks() != null ? fmtNum(er.getFinalExamMarks()) : "Pending";
            case "total": return er.isFinalized() ? String.format("%.2f", er.getTotalMarks()) : "Pending";
            case "pct": return er.isFinalized() ? String.format("%.2f%%", er.getPercentage()) : "Pending";
            case "grade": return er.getLetterGrade();
            case "gp": return er.getGradePoint() != null ? String.format("%.2f", er.getGradePoint()) : "-";
            default: return "-";
        }
    }

    private String fmtNum(Double v) {
        return v % 1 == 0 ? String.format("%.0f", v) : String.format("%.2f", v);
    }

    private String formatAttendancePct(String courseId) {
        Attendance a = fileManager.getAttendance(currentStudent.getUserId(), courseId);
        return (a != null && a.getTotalClasses() > 0)
                ? String.format("%.2f%%", a.getAttendancePercentage()) : "N/A";
    }

    private String nonEmptyOrDash(String s) {
        return (s != null && !s.trim().isEmpty()) ? s : "-";
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        LoginController.applyDialogStyle(alert);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public static class BreakdownRow {
        final String assessment, obtained, maximum;
        BreakdownRow(String assessment, String obtained, String maximum) {
            this.assessment = assessment; this.obtained = obtained; this.maximum = maximum;
        }
    }

    public static class ScaleRow {
        final String range, grade, point, remarks;
        ScaleRow(String range, String grade, String point, String remarks) {
            this.range = range; this.grade = grade; this.point = point; this.remarks = remarks;
        }
    }
}
