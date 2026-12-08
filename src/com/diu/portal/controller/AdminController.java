package com.diu.portal.controller;

import com.diu.portal.model.*;
import com.diu.portal.repository.FileManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * AdminController — complete management control over Students, Faculty, Courses,
 * Enrollments, CSV Imports, and Reports using immutable internal relationship IDs.
 */
public class AdminController {

    @FXML private Button btnBack;
    @FXML private Button btnNotifications;
    @FXML private Button btnThemeToggle;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label welcomeLabel;
    @FXML private StackPane contentArea;
    @FXML private VBox detailPanel;

    @FXML private Button btnDashboard;
    @FXML private Button btnStudents;
    @FXML private Button btnFaculty;
    @FXML private Button btnCourses;
    @FXML private Button btnRoutines;
    @FXML private Button btnEnrollments;
    @FXML private Button btnReports;
    @FXML private Button btnSupportTickets;

    @FXML private VBox routinePanel;
    @FXML private VBox ticketsPanel;
    @FXML private VBox notificationsPanel;

    // Dashboard Panel
    @FXML private VBox dashboardPanel;
    @FXML private Label missingEmailBanner;
    @FXML private Label totalStudentsLabel;
    @FXML private Label totalFacultyLabel;
    @FXML private Label totalCoursesLabel;
    @FXML private Label totalEnrollmentsLabel;
    @FXML private Label dashStudentCountLabel;
    @FXML private Pagination dashStudentPagination;
    @FXML private TableView<Student> dashboardStudentTable;
    @FXML private TableColumn<Student, String> dashStudentIdCol;
    @FXML private TableColumn<Student, String> dashStudentRegCol;
    @FXML private TableColumn<Student, String> dashStudentNameCol;
    @FXML private TableColumn<Student, String> dashStudentSectionCol;
    @FXML private TableColumn<Student, String> dashStudentEmailCol;
    @FXML private TableColumn<Student, Number> dashStudentCoursesCol;
    @FXML private TableColumn<Student, String> dashStudentCGPACol;

    // Student Panel
    @FXML private VBox studentPanel;
    @FXML private TextField studentSearchField;
    @FXML private Label studentCountLabel;
    @FXML private Pagination studentPagination;
    @FXML private TableView<Student> studentTable;
    @FXML private TableColumn<Student, String> sIdCol;
    @FXML private TableColumn<Student, String> sRegCol;
    @FXML private TableColumn<Student, String> sNameCol;
    @FXML private TableColumn<Student, String> sEmailCol;
    @FXML private TableColumn<Student, String> sSectionCol;
    @FXML private TableColumn<Student, Number> sCoursesCol;
    @FXML private TableColumn<Student, String> sCGPACol;
    @FXML private TableColumn<Student, Void> sActionsCol;

    // Faculty Panel
    @FXML private VBox facultyPanel;
    @FXML private TextField facultySearchField;
    @FXML private TableView<Faculty> facultyTable;
    @FXML private TableColumn<Faculty, String> fIdCol;
    @FXML private TableColumn<Faculty, String> fNameCol;
    @FXML private TableColumn<Faculty, String> fUsernameCol;
    @FXML private TableColumn<Faculty, String> fEmailCol;
    @FXML private TableColumn<Faculty, String> fPhoneCol;
    @FXML private TableColumn<Faculty, String> fDeptCol;
    @FXML private TableColumn<Faculty, String> fDesigCol;
    @FXML private TableColumn<Faculty, Number> fCoursesCol;
    @FXML private TableColumn<Faculty, Void> fActionsCol;

    // Course Panel
    @FXML private VBox coursePanel;
    @FXML private TextField courseSearchField;
    @FXML private TableView<Course> courseTable;
    @FXML private TableColumn<Course, String> cCodeCol;
    @FXML private TableColumn<Course, String> cNameCol;
    @FXML private TableColumn<Course, Number> cCreditCol;
    @FXML private TableColumn<Course, String> cTypeCol;
    @FXML private TableColumn<Course, String> cSectionCol;
    @FXML private TableColumn<Course, String> cFacultyCol;
    @FXML private TableColumn<Course, Number> cEnrolledCol;
    @FXML private TableColumn<Course, Void> cActionsCol;

    // Enrollment Panel
    @FXML private VBox enrollmentPanel;
    @FXML private ComboBox<StudentComboItem> enrollStudentCombo;
    @FXML private ComboBox<CourseComboItem> enrollCourseCombo;
    @FXML private TextField enrollmentSearchField;
    @FXML private ComboBox<String> enrollmentCourseFilterCombo;
    @FXML private Label enrollmentCountLabel;
    @FXML private Pagination enrollmentPagination;
    @FXML private TableView<EnrollmentRow> enrollmentTable;
    @FXML private TableColumn<EnrollmentRow, String> eStudentIdCol;
    @FXML private TableColumn<EnrollmentRow, String> eRegNoCol;
    @FXML private TableColumn<EnrollmentRow, String> eStudentNameCol;
    @FXML private TableColumn<EnrollmentRow, String> eCourseCodeCol;
    @FXML private TableColumn<EnrollmentRow, String> eCourseNameCol;
    @FXML private TableColumn<EnrollmentRow, String> eCourseSecCol;
    @FXML private TableColumn<EnrollmentRow, String> eTotalMarksCol;
    @FXML private TableColumn<EnrollmentRow, String> eAttendanceCol;
    @FXML private TableColumn<EnrollmentRow, String> eGradeCol;
    @FXML private TableColumn<EnrollmentRow, Void> eActionsCol;

    // Reports Panel
    @FXML private VBox reportsPanel;
    @FXML private TextField reportStudentSearchField;
    @FXML private Label repStudentTotalLabel;
    @FXML private Label repStudentAvgCgpaLabel;
    @FXML private Label repFacultyTotalLabel;
    @FXML private Label repFacultyAssignedLabel;
    @FXML private Label repCourseTotalLabel;
    @FXML private Label repCourseCreditsLabel;
    @FXML private Label repEnrollFinalizedLabel;
    @FXML private Label repEnrollTotalLabel;

    @FXML private TableView<CourseReportRow> reportCourseTable;
    @FXML private TableColumn<CourseReportRow, String> rcCodeCol;
    @FXML private TableColumn<CourseReportRow, String> rcNameCol;
    @FXML private TableColumn<CourseReportRow, String> rcSecCol;
    @FXML private TableColumn<CourseReportRow, String> rcFacultyCol;
    @FXML private TableColumn<CourseReportRow, Number> rcEnrolledCol;
    @FXML private TableColumn<CourseReportRow, Number> rcFinalizedCol;
    @FXML private TableColumn<CourseReportRow, String> rcAvgPctCol;
    @FXML private TableColumn<CourseReportRow, String> rcAvgAttCol;

    @FXML private TableView<GradeDistRow> reportGradeTable;
    @FXML private TableColumn<GradeDistRow, String> rgGradeCol;
    @FXML private TableColumn<GradeDistRow, String> rgPointCol;
    @FXML private TableColumn<GradeDistRow, Number> rgCountCol;
    @FXML private TableColumn<GradeDistRow, String> rgPercentCol;

    @FXML private TableView<StudentReportRow> reportStudentTable;
    @FXML private Label reportStudentCountLabel;
    @FXML private Pagination reportStudentPagination;
    @FXML private TableColumn<StudentReportRow, String> rsIdCol;
    @FXML private TableColumn<StudentReportRow, String> rsNameCol;
    @FXML private TableColumn<StudentReportRow, String> rsSecCol;
    @FXML private TableColumn<StudentReportRow, Number> rsEnrolledCol;
    @FXML private TableColumn<StudentReportRow, Number> rsFinalizedCol;
    @FXML private TableColumn<StudentReportRow, String> rsCgpaCol;
    @FXML private TableColumn<StudentReportRow, String> rsAttCol;

    private final FileManager fileManager = new FileManager();
    private final NavigationManager navManager = NavigationManager.getInstance();
    private User currentUser;
    private String sessionKey;
    private boolean suppressFilterListeners = false;
    private Timeline adminPollingTimeline;

    // Session-scoped cached data snapshots to avoid redundant disk reads on Back navigation
    private List<Student> cachedDashboardStudents;
    private int cachedDashFacultyCount;
    private int cachedDashCourseCount;
    private int cachedDashEnrollmentCount;
    private int cachedDashMissingEmailCount;
    private String cachedDashMissingEmailText = "";
    private List<Student> cachedAllStudents;
    private List<Faculty> cachedAllFaculty;
    private List<Course> cachedAllCourses;
    private List<EnrollmentRow> cachedEnrollmentRows;
    private List<StudentComboItem> cachedEnrollStudentItems;
    private List<CourseComboItem> cachedEnrollCourseItems;
    private List<String> cachedEnrollFilterItems;
    private List<CourseReportRow> cachedReportCourseRows;
    private List<GradeDistRow> cachedReportGradeRows;
    private List<StudentReportRow> cachedReportAllStudentRows;
    private String[] cachedReportKpis;

    public void initData(User user) {
        this.currentUser = user;
        this.sessionKey = NavigationManager.sessionKeyFor(user);
        navManager.resetSession(sessionKey);
        welcomeLabel.setText(user.getName());
        UiComponentHelper.applyTopbarUserAvatar(welcomeLabel, user, false);
        ThemeManager.getInstance().syncToggleButton(btnThemeToggle);
        setupTables();
        setupLiveSearchListeners();
        refreshNotificationAndTicketBadges();
        startAdminBadgePolling();
        navigateTo(NavigationManager.NavigationEntry.of("DASHBOARD", "Dashboard",
                "University overview and institutional metrics", null, FileManager.getDataVersion()), false);
    }

    private void startAdminBadgePolling() {
        stopAdminBadgePolling();
        adminPollingTimeline = new Timeline(new KeyFrame(Duration.seconds(3), e -> refreshNotificationAndTicketBadges()));
        adminPollingTimeline.setCycleCount(Timeline.INDEFINITE);
        adminPollingTimeline.play();
    }

    private void stopAdminBadgePolling() {
        if (adminPollingTimeline != null) {
            adminPollingTimeline.stop();
            adminPollingTimeline = null;
        }
    }

    private void refreshNotificationAndTicketBadges() {
        NotificationDetailHelper.syncNotificationAndTicketBadges(
                fileManager, currentUser, btnNotifications, btnSupportTickets, "Support Tickets");
    }

    @FXML
    void handleThemeToggle(ActionEvent event) {
        ThemeManager.getInstance().toggleTheme(pageTitle.getScene(), contentArea, btnThemeToggle);
    }

    // ============================================================
    //  NAVIGATION & GLOBAL BACK HISTORY
    // ============================================================

    private void showPanel(VBox panel, String title, String subtitle, Button activeBtn) {
        VBox[] panels = {
                dashboardPanel, studentPanel, facultyPanel, coursePanel,
                routinePanel, enrollmentPanel, reportsPanel, ticketsPanel, notificationsPanel, detailPanel
        };
        for (VBox p : panels) {
            if (p == null) continue;
            boolean show = (p == panel);
            p.setVisible(show);
            p.setManaged(show);
        }
        if (panel != detailPanel && detailPanel != null) {
            detailPanel.getChildren().clear();
        }
        pageTitle.setText(title);
        pageSubtitle.setText(subtitle);

        Button[] navButtons = {btnDashboard, btnStudents, btnFaculty, btnCourses, btnRoutines, btnEnrollments, btnReports, btnSupportTickets};
        for (Button btn : navButtons) {
            if (btn == null) continue;
            btn.getStyleClass().removeAll("nav-btn", "nav-btn-active", "nav-btn-unread");
            btn.getStyleClass().add(btn == activeBtn ? "nav-btn-active" : "nav-btn");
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

        if ("DASHBOARD".equals(route)) {
            state.put("pageIndex", dashStudentPagination.getCurrentPageIndex());
            if (cachedDashboardStudents != null) {
                state.put("cachedStudents", cachedDashboardStudents);
                state.put("facultyCount", cachedDashFacultyCount);
                state.put("courseCount", cachedDashCourseCount);
                state.put("enrollCount", cachedDashEnrollmentCount);
                state.put("missingCount", cachedDashMissingEmailCount);
                state.put("missingText", cachedDashMissingEmailText);
            }
        } else if ("STUDENTS".equals(route)) {
            state.put("search", studentSearchField.getText());
            state.put("pageIndex", studentPagination.getCurrentPageIndex());
            if (cachedAllStudents != null) {
                state.put("cachedStudents", cachedAllStudents);
            }
        } else if ("FACULTY".equals(route)) {
            state.put("search", facultySearchField.getText());
            if (cachedAllFaculty != null) {
                state.put("cachedFaculty", cachedAllFaculty);
            }
        } else if ("COURSES".equals(route)) {
            state.put("search", courseSearchField.getText());
            if (cachedAllCourses != null) {
                state.put("cachedCourses", cachedAllCourses);
            }
        } else if ("ENROLLMENTS".equals(route)) {
            state.put("search", enrollmentSearchField.getText());
            state.put("courseFilter", enrollmentCourseFilterCombo.getValue());
            state.put("pageIndex", enrollmentPagination.getCurrentPageIndex());
            if (cachedEnrollmentRows != null) {
                state.put("cachedRows", cachedEnrollmentRows);
                state.put("cachedStudentItems", cachedEnrollStudentItems);
                state.put("cachedCourseItems", cachedEnrollCourseItems);
                state.put("cachedFilterItems", cachedEnrollFilterItems);
            }
        } else if ("REPORTS".equals(route)) {
            state.put("search", reportStudentSearchField.getText());
            state.put("pageIndex", reportStudentPagination.getCurrentPageIndex());
            if (cachedReportAllStudentRows != null && cachedReportKpis != null) {
                state.put("cachedKpis", cachedReportKpis);
                state.put("cachedCourseRows", cachedReportCourseRows);
                state.put("cachedGradeRows", cachedReportGradeRows);
                state.put("cachedAllStudentRows", cachedReportAllStudentRows);
            }
        } else if ("ROUTINES".equals(route) && routinePanel != null && !routinePanel.getChildren().isEmpty()) {
            Object extractor = routinePanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> routineState = ((Supplier<Map<String, Object>>) extractor).get();
                if (routineState != null) {
                    state.putAll(routineState);
                }
            }
        } else if (("TICKETS".equals(route) || route.startsWith("TICKETS:"))
                && ticketsPanel != null && !ticketsPanel.getChildren().isEmpty()) {
            Object extractor = ticketsPanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> tState = ((Supplier<Map<String, Object>>) extractor).get();
                if (tState != null) state.putAll(tState);
            }
        } else if ("NOTIFICATIONS".equals(route) && notificationsPanel != null && !notificationsPanel.getChildren().isEmpty()) {
            Object extractor = notificationsPanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> nState = ((Supplier<Map<String, Object>>) extractor).get();
                if (nState != null) state.putAll(nState);
            }
        } else if ((route.startsWith("STUDENT_PROFILE:") || route.startsWith("FACULTY_PROFILE:")
                || route.startsWith("COURSE_ROSTER:"))
                && detailPanel != null && !detailPanel.getChildren().isEmpty()) {
            Object extractor = detailPanel.getChildren().get(0).getProperties()
                    .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
            if (extractor instanceof Supplier<?>) {
                @SuppressWarnings("unchecked")
                Map<String, Object> detailState = ((Supplier<Map<String, Object>>) extractor).get();
                if (detailState != null) {
                    state.putAll(detailState);
                }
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
        boolean cacheValid = restoring && entry.getDataVersion() == currentVersion;

        if ("DASHBOARD".equals(route)) {
            showPanel(dashboardPanel, "Dashboard", "University overview and institutional metrics", btnDashboard);
            if (cacheValid && state.get("cachedStudents") instanceof List<?>) {
                applyCachedDashboardStats(state);
            } else {
                refreshDashboardStats();
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(dashStudentPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("STUDENTS".equals(route)) {
            showPanel(studentPanel, "Student Management", "Add, edit, search, import, and inspect student records", btnStudents);
            if (restoring && state.get("search") instanceof String) {
                setFieldSafely(studentSearchField, (String) state.get("search"));
            }
            if (cacheValid && state.get("cachedStudents") instanceof List<?>) {
                cachedAllStudents = (List<Student>) state.get("cachedStudents");
                applyStudentFilter(studentSearchField.getText(), cachedAllStudents);
            } else {
                refreshStudentTable(studentSearchField.getText());
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(studentPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("FACULTY".equals(route)) {
            showPanel(facultyPanel, "Faculty Management", "Manage faculty profiles, IDs, credentials, and course assignments", btnFaculty);
            if (restoring && state.get("search") instanceof String) {
                setFieldSafely(facultySearchField, (String) state.get("search"));
            }
            if (cacheValid && state.get("cachedFaculty") instanceof List<?>) {
                cachedAllFaculty = (List<Faculty>) state.get("cachedFaculty");
                applyFacultyFilter(facultySearchField.getText(), cachedAllFaculty);
            } else {
                refreshFacultyTable(facultySearchField.getText());
            }
        } else if ("COURSES".equals(route)) {
            showPanel(coursePanel, "Course Management", "Manage courses, credits, course sections, and faculty assignments", btnCourses);
            if (restoring && state.get("search") instanceof String) {
                setFieldSafely(courseSearchField, (String) state.get("search"));
            }
            if (cacheValid && state.get("cachedCourses") instanceof List<?>) {
                cachedAllCourses = (List<Course>) state.get("cachedCourses");
                applyCourseFilter(courseSearchField.getText(), cachedAllCourses);
            } else {
                refreshCourseTable(courseSearchField.getText());
            }
        } else if ("ENROLLMENTS".equals(route)) {
            showPanel(enrollmentPanel, "Enrollment Management", "Enroll students in courses and manage registrations", btnEnrollments);
            if (cacheValid && state.get("cachedRows") instanceof List<?>) {
                applyCachedEnrollmentView(state);
            } else {
                refreshEnrollmentView();
                if (restoring) {
                    if (state.get("search") instanceof String) {
                        setFieldSafely(enrollmentSearchField, (String) state.get("search"));
                    }
                    if (state.get("courseFilter") instanceof String) {
                        setComboSafely(enrollmentCourseFilterCombo, (String) state.get("courseFilter"));
                    }
                    refreshEnrollmentTable();
                }
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(enrollmentPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("REPORTS".equals(route)) {
            showPanel(reportsPanel, "Academic Reports", "Course-wise results, student CGPA, grade distribution, and attendance", btnReports);
            if (restoring && state.get("search") instanceof String) {
                setFieldSafely(reportStudentSearchField, (String) state.get("search"));
            }
            if (cacheValid && state.get("cachedAllStudentRows") instanceof List<?>) {
                applyCachedReports(state);
            } else {
                refreshReports();
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(reportStudentPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("ROUTINES".equals(route)) {
            if (routinePanel != null) {
                routinePanel.getChildren().setAll(RoutinePanelHelper.buildAdminRoutineView(
                        fileManager, currentUser, restoring ? state : null));
            }
            showPanel(routinePanel, "Master Routine Management",
                    "Upload single CSE semester routine, review section previews, and publish verified schedules", btnRoutines);
        } else if (route.startsWith("STUDENT_PROFILE:")) {
            String userId = route.substring("STUDENT_PROFILE:".length());
            Student s = (entry.getPayload() instanceof Student) ? (Student) entry.getPayload() : fileManager.findStudentById(userId);
            if (s == null) {
                handleBack(null);
                return;
            }
            detailPanel.getChildren().setAll(UiComponentHelper.buildStudentProfilePane(s, fileManager, restoring ? state : null));
            showPanel(detailPanel, "Student Profile — " + s.getStudentId(),
                    s.getName() + " • Academic profile, course grades, and attendance", btnStudents);
        } else if (route.startsWith("FACULTY_PROFILE:")) {
            String userId = route.substring("FACULTY_PROFILE:".length());
            Faculty f = (entry.getPayload() instanceof Faculty) ? (Faculty) entry.getPayload() : fileManager.findFacultyById(userId);
            if (f == null) {
                handleBack(null);
                return;
            }
            detailPanel.getChildren().setAll(ProfileManagementHelper.buildAdminFacultyProfileWorkspace(
                    fileManager, currentUser, f, restoring ? state : null, () -> {
                        refreshFacultyTable(facultySearchField.getText());
                        refreshCourseTable(courseSearchField.getText());
                        refreshDashboardStats();
                    }));
            showPanel(detailPanel, "Faculty Profile — " + f.getFacultyId(),
                    f.getName() + " • Contact info, course/section assignments & centralized routine", btnFaculty);
        } else if (route.startsWith("COURSE_ROSTER:")) {
            String courseId = route.substring("COURSE_ROSTER:".length());
            Course c = (entry.getPayload() instanceof Course) ? (Course) entry.getPayload() : fileManager.findCourseById(courseId);
            if (c == null) {
                handleBack(null);
                return;
            }
            detailPanel.getChildren().setAll(UiComponentHelper.buildCourseRosterPane(
                    c, fileManager, null, this::viewStudentDetails, restoring ? state : null));
            showPanel(detailPanel, "Course Roster — " + c.getCourseCode(),
                    c.getCourseName() + " [" + c.getCourseSection() + "] • Enrolled student performance", btnCourses);
        } else if ("TICKETS".equals(route) || route.startsWith("TICKETS:")) {
            String targetId = route.startsWith("TICKETS:") ? route.substring("TICKETS:".length()) : null;
            if (ticketsPanel != null) {
                ticketsPanel.getChildren().setAll(SupportTicketPanelHelper.buildAdminTicketPanel(
                        fileManager, currentUser, restoring ? state : null,
                        targetId, this::refreshNotificationAndTicketBadges));
            }
            showPanel(ticketsPanel, "Support Tickets Dashboard",
                    "Review Student and Faculty helpdesk tickets, reply, and manage ticket statuses", btnSupportTickets);
        } else if ("NOTIFICATIONS".equals(route)) {
            if (notificationsPanel != null) {
                notificationsPanel.getChildren().setAll(NotificationDetailHelper.buildNotificationInboxPanel(
                        fileManager, currentUser, restoring ? state : null,
                        this::refreshNotificationAndTicketBadges, this::openSupportTicketById));
            }
            showPanel(notificationsPanel, "Notifications Inbox",
                    "New Support Ticket alerts and user reply notifications", null);
        }
        navManager.updateBackButton(btnBack, sessionKey);
    }

    private void setFieldSafely(TextField field, String value) {
        suppressFilterListeners = true;
        try {
            field.setText(value != null ? value : "");
        } finally {
            suppressFilterListeners = false;
        }
    }

    private void setComboSafely(ComboBox<String> combo, String value) {
        suppressFilterListeners = true;
        try {
            if (value != null && combo.getItems().contains(value)) {
                combo.setValue(value);
            }
        } finally {
            suppressFilterListeners = false;
        }
    }

    private void restorePageIndex(Pagination pagination, int targetPage) {
        int clamped = Math.max(0, Math.min(targetPage, Math.max(0, pagination.getPageCount() - 1)));
        pagination.setCurrentPageIndex(clamped);
    }

    @FXML
    void showDashboard(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("DASHBOARD", "Dashboard",
                "University overview and institutional metrics", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showStudentManagement(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("STUDENTS", "Student Management",
                "Add, edit, search, import, and inspect student records", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showFacultyManagement(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("FACULTY", "Faculty Management",
                "Manage faculty profiles, IDs, credentials, and course assignments", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showCourseManagement(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("COURSES", "Course Management",
                "Manage courses, credits, course sections, and faculty assignments", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showRoutines(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ROUTINES", "Master Routine Management",
                "Upload single CSE semester routine, review section previews, and publish verified schedules", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showEnrollmentManagement(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ENROLLMENTS", "Enrollment Management",
                "Enroll students in courses and manage registrations", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showReports(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("REPORTS", "Academic Reports",
                "Course-wise results, student CGPA, grade distribution, and attendance", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showSupportTickets(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("TICKETS", "Support Tickets Dashboard",
                "Review Student and Faculty helpdesk tickets, reply, and manage ticket statuses", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showNotifications(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("NOTIFICATIONS", "Notifications Inbox",
                "New Support Ticket alerts and user reply notifications", null, FileManager.getDataVersion()), false);
    }

    public void openSupportTicketById(String ticketId) {
        String r = (ticketId != null && !ticketId.trim().isEmpty()) ? "TICKETS:" + ticketId.trim() : "TICKETS";
        navigateTo(NavigationManager.NavigationEntry.of(r, "Support Tickets Dashboard",
                "Review Student and Faculty helpdesk tickets, reply, and manage ticket statuses", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void handleLogout(ActionEvent event) {
        stopAdminBadgePolling();
        navManager.clearSession(sessionKey);
        Stage stage = (Stage) pageTitle.getScene().getWindow();
        LoginController.logout(stage);
    }

    // ============================================================
    //  TABLE & SEARCH INITIALIZATION
    // ============================================================

    private void setupLiveSearchListeners() {
        studentSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshStudentTable(n);
        });
        facultySearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshFacultyTable(n);
        });
        courseSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshCourseTable(n);
        });
        enrollmentSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshEnrollmentTable();
        });
        reportStudentSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshStudentReportTable();
        });
    }

    private void setupTables() {
        TableView<?>[] tables = {
                dashboardStudentTable, studentTable, facultyTable, courseTable,
                enrollmentTable, reportCourseTable, reportGradeTable, reportStudentTable
        };
        for (TableView<?> t : tables) {
            t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            t.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                    "No Records Found",
                    "Try adjusting your search criteria or add new records."));
        }

        // Dashboard Student Table
        dashStudentIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        dashStudentRegCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getRegistrationNumber())));
        dashStudentNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        dashStudentSectionCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSection()));
        dashStudentEmailCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getEmail())));
        dashStudentCoursesCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCoursesForStudent(c.getValue().getUserId()).size()));
        dashStudentCGPACol.setCellValueFactory(c -> {
            Double cgpa = fileManager.calculateStudentCGPA(c.getValue().getUserId());
            return new SimpleStringProperty(cgpa != null ? String.format("%.2f", cgpa) : "Pending");
        });

        // Student Management Table
        sIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        sRegCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getRegistrationNumber())));
        sNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        sEmailCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getEmail())));
        sSectionCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSection()));
        sCoursesCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCoursesForStudent(c.getValue().getUserId()).size()));
        sCGPACol.setCellValueFactory(c -> {
            Double cgpa = fileManager.calculateStudentCGPA(c.getValue().getUserId());
            return new SimpleStringProperty(cgpa != null ? String.format("%.2f", cgpa) : "Pending");
        });
        setupStudentActions();

        // Faculty Management Table
        fIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFacultyId()));
        fNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        fUsernameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUsername()));
        fEmailCol.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getEmail() != null && !c.getValue().getEmail().isEmpty()
                        ? c.getValue().getEmail() : "Not Configured"));
        if (fPhoneCol != null) {
            fPhoneCol.setCellValueFactory(c -> new SimpleStringProperty(
                    !c.getValue().getPhoneNumber().isEmpty() ? c.getValue().getPhoneNumber() : "Not Set"));
        }
        fDeptCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDepartment()));
        fDesigCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDesignation()));
        fCoursesCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCoursesForFaculty(c.getValue().getUserId()).size()));
        setupFacultyActions();

        // Course Management Table
        cCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        cNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        cCreditCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        cTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseType()));
        cSectionCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseSection()));
        cFacultyCol.setCellValueFactory(c -> {
            Faculty f = fileManager.findFacultyForCourse(c.getValue());
            return new SimpleStringProperty(f != null ? f.getName() + " (" + f.getFacultyId() + ")" : "Not Assigned");
        });
        cEnrolledCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCourseEnrolledCount(c.getValue().getCourseId())));
        setupCourseActions();

        // Enrollment Table
        eStudentIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().studentId));
        eRegNoCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().registrationNumber));
        eStudentNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().studentName));
        eCourseCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseCode));
        eCourseNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseName));
        eCourseSecCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseSection));
        eTotalMarksCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().marksDisplay));
        eAttendanceCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().attendanceDisplay));
        eGradeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().gradeDisplay));
        setupEnrollmentActions();

        // Reports Tables
        rcCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseCode));
        rcNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseName));
        rcSecCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseSection));
        rcFacultyCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().facultyName));
        rcEnrolledCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().enrolled));
        rcFinalizedCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().finalized));
        rcAvgPctCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().avgPct));
        rcAvgAttCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().avgAtt));

        rgGradeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().grade));
        rgPointCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().point));
        rgCountCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().count));
        rgPercentCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().percent));

        rsIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().studentId));
        rsNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().studentName));
        rsSecCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().section));
        rsEnrolledCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().enrolled));
        rsFinalizedCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().finalized));
        rsCgpaCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().cgpa));
        rsAttCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().attendance));
    }

    // ============================================================
    //  1. DASHBOARD STATS
    // ============================================================

    private static final int ADMIN_STUDENT_PAGE_SIZE = 15;
    private static final int ADMIN_ENROLLMENT_PAGE_SIZE = 20;

    private long cachedDashVersion = -1L;

    private void refreshDashboardStats() {
        List<Student> students = fileManager.loadStudents();
        List<Faculty> faculty = fileManager.loadFaculty();
        List<Course> courses = fileManager.loadCourses();
        cachedDashboardStudents = students;
        cachedDashFacultyCount = faculty.size();
        cachedDashCourseCount = courses.size();
        cachedDashEnrollmentCount = fileManager.getTotalEnrollments();

        List<Student> missingEmail = fileManager.identifyStudentsWithMissingEmail();
        cachedDashMissingEmailCount = missingEmail.size();
        if (missingEmail.isEmpty()) {
            cachedDashMissingEmailText = "";
        } else {
            StringBuilder ids = new StringBuilder();
            for (int i = 0; i < Math.min(5, missingEmail.size()); i++) {
                if (i > 0) ids.append(", ");
                ids.append(missingEmail.get(i).getStudentId());
            }
            if (missingEmail.size() > 5) ids.append(" +").append(missingEmail.size() - 5).append(" more");
            cachedDashMissingEmailText = "Data Notice: " + missingEmail.size()
                    + " student record(s) are missing a registered email (" + ids
                    + "). Please edit those records in Students to enable Student Portal login.";
        }
        cachedDashVersion = FileManager.getDataVersion();
        applyDashboardUi(students, cachedDashFacultyCount, cachedDashCourseCount,
                cachedDashEnrollmentCount, cachedDashMissingEmailCount, cachedDashMissingEmailText);
    }

    @SuppressWarnings("unchecked")
    private void applyCachedDashboardStats(Map<String, Object> state) {
        List<Student> students = (List<Student>) state.get("cachedStudents");
        int facCount = ((Number) state.getOrDefault("facultyCount", cachedDashFacultyCount)).intValue();
        int crsCount = ((Number) state.getOrDefault("courseCount", cachedDashCourseCount)).intValue();
        int enrCount = ((Number) state.getOrDefault("enrollCount", cachedDashEnrollmentCount)).intValue();
        int misCount = ((Number) state.getOrDefault("missingCount", cachedDashMissingEmailCount)).intValue();
        String misText = (String) state.getOrDefault("missingText", "");
        cachedDashboardStudents = students;
        cachedDashFacultyCount = facCount;
        cachedDashCourseCount = crsCount;
        cachedDashEnrollmentCount = enrCount;
        cachedDashMissingEmailCount = misCount;
        cachedDashMissingEmailText = misText;
        applyDashboardUi(students, facCount, crsCount, enrCount, misCount, misText);
    }

    private void applyDashboardUi(List<Student> students, int facCount, int courseCount,
                                  int enrollCount, int missingCount, String missingText) {
        totalStudentsLabel.setText(String.valueOf(students.size()));
        totalFacultyLabel.setText(String.valueOf(facCount));
        totalCoursesLabel.setText(String.valueOf(courseCount));
        totalEnrollmentsLabel.setText(String.valueOf(enrollCount));

        if (missingEmailBanner != null) {
            boolean hasMissing = missingCount > 0 && missingText != null && !missingText.isEmpty();
            missingEmailBanner.setText(hasMissing ? missingText : "");
            missingEmailBanner.setVisible(hasMissing);
            missingEmailBanner.setManaged(hasMissing);
        }

        UiComponentHelper.configureTablePagination(dashStudentPagination, dashStudentCountLabel,
                dashboardStudentTable, students, ADMIN_STUDENT_PAGE_SIZE);
    }

    // ============================================================
    //  2. STUDENT CRUD & CSV IMPORT
    // ============================================================

    private long cachedStudentVersion = -1L;

    private void refreshStudentTable(String keyword) {
        long ver = FileManager.getDataVersion();
        if (cachedAllStudents == null || cachedStudentVersion != ver) {
            cachedAllStudents = fileManager.loadStudents();
            cachedStudentVersion = ver;
        }
        applyStudentFilter(keyword, cachedAllStudents);
    }

    private void applyStudentFilter(String keyword, List<Student> source) {
        List<Student> all = new ArrayList<>(source != null ? source : List.of());
        if (keyword != null && !keyword.trim().isEmpty()) {
            all.removeIf(s -> !s.matchesSearch(keyword.trim()));
        }
        UiComponentHelper.configureTablePagination(studentPagination, studentCountLabel,
                studentTable, all, ADMIN_STUDENT_PAGE_SIZE);
    }

    @FXML
    void searchStudents(ActionEvent event) {
        refreshStudentTable(studentSearchField.getText());
    }

    @FXML
    void clearStudentSearch(ActionEvent event) {
        studentSearchField.clear();
        refreshStudentTable(null);
    }

    @FXML
    void addStudent(ActionEvent event) {
        showStudentDialog(null);
    }

    @FXML
    void importStudentsCsv(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Students from CSV (Student ID, Student Name, Registration Number, Email, Section)");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File initialDir = FileManager.getDataDirectory();
        if (initialDir.exists()) chooser.setInitialDirectory(initialDir);

        Stage stage = (Stage) pageTitle.getScene().getWindow();
        File selected = chooser.showOpenDialog(stage);
        if (selected == null) return;

        FileManager.ImportResult res = fileManager.importStudentsFromCsvFile(selected);
        refreshStudentTable(studentSearchField.getText());
        refreshDashboardStats();

        Dialog<Void> summaryDialog = new Dialog<>();
        LoginController.applyDialogStyle(summaryDialog);
        summaryDialog.setTitle("CSV Import Summary");
        summaryDialog.setHeaderText("Student CSV Import Completed");
        summaryDialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        summaryDialog.getDialogPane().setPrefWidth(540);

        VBox box = new VBox(10);
        box.setPadding(new Insets(16));
        Label importedLbl = new Label("Imported: " + res.importedCount + " new student(s)");
        importedLbl.getStyleClass().add("badge-success");
        Label skippedLbl = new Label("Skipped (duplicates / invalid): " + res.skippedCount);
        skippedLbl.getStyleClass().add(res.skippedCount > 0 ? "badge-warning" : "badge-neutral");
        HBox stats = new HBox(10, importedLbl, skippedLbl);
        box.getChildren().add(stats);

        if (!res.skippedMessages.isEmpty()) {
            ListView<String> skippedList = new ListView<>(FXCollections.observableArrayList(res.skippedMessages));
            skippedList.setPrefHeight(180);
            box.getChildren().addAll(new Label("Skipped Row Reasons:"), skippedList);
        }
        summaryDialog.getDialogPane().setContent(box);
        summaryDialog.showAndWait();
    }

    private void showStudentDialog(Student existing) {
        Dialog<Student> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing == null ? "Add New Student" : "Edit Student");
        dialog.setHeaderText(existing == null
                ? "Enter student details (or auto-generate next 252-15-XXX ID)"
                : "Edit student information — changes reflect everywhere immediately");

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = createFormGrid();

        TextField studentIdField = new TextField(existing != null ? existing.getStudentId() : "");
        studentIdField.setPromptText("e.g. 252-15-001");

        Button autoIdBtn = new Button("Auto ID");
        autoIdBtn.getStyleClass().add("btn-secondary");

        HBox idBox = new HBox(8, studentIdField, autoIdBtn);
        HBox.setHgrow(studentIdField, Priority.ALWAYS);

        TextField regNoField = new TextField(existing != null ? existing.getRegistrationNumber() : "");
        regNoField.setPromptText("e.g. 02425205101001");

        TextField nameField = new TextField(existing != null ? existing.getName() : "");
        nameField.setPromptText("Full Name");

        TextField emailField = new TextField(existing != null ? existing.getEmail() : "");
        emailField.setPromptText("StudentID@diu.edu.bd");

        TextField sectionField = new TextField(existing != null ? existing.getSection() : "69_N");
        sectionField.setPromptText("e.g. A, B, or 69_N");

        TextField batchField = new TextField(existing != null ? existing.getBatch() : "");
        batchField.setPromptText("e.g. 252 (auto-derived if blank)");

        TextField usernameField = new TextField(existing != null ? existing.getUsername() : "");
        usernameField.setPromptText("Login Username (Student ID)");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText(existing != null
                ? "Leave blank to keep current password"
                : "Leave blank to use Student ID as initial password");

        TextField deptField = new TextField(existing != null ? existing.getDepartment() : "CSE");
        TextField programField = new TextField(existing != null ? existing.getResolvedProgram() : "B.Sc. in CSE");
        TextField semField = new TextField(existing != null ? String.valueOf(existing.getSemester()) : "3");
        TextField activeSemLabelField = new TextField(existing != null ? existing.getCurrentSemesterLabel() : "");
        activeSemLabelField.setPromptText("Optional e.g. Spring 2026");
        TextField sessionField = new TextField(existing != null ? existing.getResolvedAcademicSession() : "Spring 2026");
        TextField phoneField = new TextField(existing != null ? existing.getPhoneNumber() : "");
        phoneField.setPromptText("Optional e.g. +8801712345678");

        final boolean[] emailManuallyEdited = {existing != null};
        final boolean[] usernameManuallyEdited = {existing != null};

        emailField.setOnKeyTyped(e -> emailManuallyEdited[0] = true);
        usernameField.setOnKeyTyped(e -> usernameManuallyEdited[0] = true);
        studentIdField.textProperty().addListener((obs, o, newVal) -> {
            String trimmed = newVal != null ? newVal.trim() : "";
            if (!emailManuallyEdited[0] && !trimmed.isEmpty()) {
                emailField.setText(Student.buildInstitutionalEmail(trimmed));
            }
            if (!usernameManuallyEdited[0] && !trimmed.isEmpty()) {
                usernameField.setText(trimmed);
            }
        });

        autoIdBtn.setOnAction(e -> {
            String nextId = fileManager.generateNextStudentId();
            studentIdField.setText(nextId);
            if (!emailManuallyEdited[0]) emailField.setText(Student.buildInstitutionalEmail(nextId));
            if (!usernameManuallyEdited[0]) usernameField.setText(nextId);
        });
        if (existing != null) {
            autoIdBtn.setVisible(false);
            autoIdBtn.setManaged(false);
        }

        grid.add(new Label("Student ID *:"), 0, 0);          grid.add(idBox, 1, 0);
        grid.add(new Label("Registration No. *:"), 0, 1);    grid.add(regNoField, 1, 1);
        grid.add(new Label("Student Name *:"), 0, 2);        grid.add(nameField, 1, 2);
        grid.add(new Label("Email *:"), 0, 3);               grid.add(emailField, 1, 3);
        grid.add(new Label("Batch:"), 0, 4);                 grid.add(batchField, 1, 4);
        grid.add(new Label("Section *:"), 0, 5);             grid.add(sectionField, 1, 5);
        grid.add(new Label("Username *:"), 0, 6);            grid.add(usernameField, 1, 6);
        grid.add(new Label(existing == null ? "Password *:" : "New Password:"), 0, 7);
        grid.add(passwordField, 1, 7);
        grid.add(new Label("Department *:"), 0, 8);          grid.add(deptField, 1, 8);
        grid.add(new Label("Program:"), 0, 9);               grid.add(programField, 1, 9);
        grid.add(new Label("Semester *:"), 0, 10);           grid.add(semField, 1, 10);
        grid.add(new Label("Active Term Label:"), 0, 11);    grid.add(activeSemLabelField, 1, 11);
        grid.add(new Label("Academic Session:"), 0, 12);     grid.add(sessionField, 1, 12);
        grid.add(new Label("Phone Number:"), 0, 13);         grid.add(phoneField, 1, 13);

        dialog.getDialogPane().setContent(grid);

        Button saveBtnNode = (Button) dialog.getDialogPane().lookupButton(saveButton);
        saveBtnNode.getStyleClass().add("btn-primary");
        saveBtnNode.addEventFilter(ActionEvent.ACTION, ev -> {
            String sid = studentIdField.getText().trim();
            String reg = regNoField.getText().trim();
            String name = nameField.getText();
            String email = emailField.getText().trim();
            String sec = sectionField.getText().trim();
            String uname = usernameField.getText().trim();
            String pass = passwordField.getText().trim();
            String dept = deptField.getText().trim();
            String semStr = semField.getText().trim();

            if (sid.isEmpty() || reg.isEmpty() || name.trim().isEmpty() || email.isEmpty()
                    || sec.isEmpty() || uname.isEmpty() || dept.isEmpty() || semStr.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please fill in all required fields (*).");
                ev.consume();
                return;
            }
            if (!User.isValidEmail(email)) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please enter a valid email address.");
                ev.consume();
                return;
            }
            if (!User.isValidPhoneNumber(phoneField.getText())) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please enter a valid phone number.");
                ev.consume();
                return;
            }
            int semester;
            try {
                semester = Integer.parseInt(semStr);
                if (!Student.isValidSemester(semester)) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Semester must be an integer between 1 and 12.");
                ev.consume();
                return;
            }

            String excludeUserId = existing != null ? existing.getUserId() : null;
            if (fileManager.isStudentIdTaken(sid, excludeUserId)) {
                showAlert(Alert.AlertType.ERROR, "Duplicate Error", "Student ID '" + sid + "' already exists.");
                ev.consume();
                return;
            }
            if (fileManager.isRegistrationNumberTaken(reg, excludeUserId)) {
                showAlert(Alert.AlertType.ERROR, "Duplicate Error", "Registration Number '" + reg + "' already exists.");
                ev.consume();
                return;
            }
            if (fileManager.isUsernameTaken(uname, excludeUserId)) {
                showAlert(Alert.AlertType.ERROR, "Duplicate Error", "Username '" + uname + "' is already taken.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveButton) return null;
            String sid = studentIdField.getText().trim();
            String reg = regNoField.getText().trim();
            String name = nameField.getText();
            String email = emailField.getText().trim();
            String sec = sectionField.getText().trim();
            String uname = usernameField.getText().trim();
            String pass = passwordField.getText().trim();
            String dept = deptField.getText().trim();
            int semester = Integer.parseInt(semField.getText().trim());

            if (existing == null) {
                String immutableUserId = "USTU-" + System.currentTimeMillis();
                boolean useInitialId = pass.isEmpty();
                String effectivePass = useInitialId ? sid : pass;
                Student created = new Student(immutableUserId, name, uname, effectivePass, email, sid, reg, sec, dept, semester);
                created.setBatch(batchField.getText().trim());
                created.setProgram(programField.getText().trim());
                created.setCurrentSemesterLabel(activeSemLabelField.getText().trim());
                created.setAcademicSession(sessionField.getText().trim());
                created.setPhoneNumber(phoneField.getText().trim());
                created.setMustChangePassword(useInitialId);
                return created;
            } else {
                existing.setStudentId(sid);
                existing.setRegistrationNumber(reg);
                existing.setName(name);
                existing.setEmail(email);
                existing.setBatch(batchField.getText().trim());
                existing.setSection(sec);
                existing.setUsername(uname);
                if (!pass.isEmpty()) {
                    existing.setPassword(pass);
                    existing.setMustChangePassword(false);
                }
                existing.setDepartment(dept);
                existing.setProgram(programField.getText().trim());
                existing.setSemester(semester);
                existing.setCurrentSemesterLabel(activeSemLabelField.getText().trim());
                existing.setAcademicSession(sessionField.getText().trim());
                existing.setPhoneNumber(phoneField.getText().trim());
                return existing;
            }
        });

        Optional<Student> result = dialog.showAndWait();
        result.ifPresent(student -> {
            if (existing == null) {
                fileManager.addStudent(student);
                showAlert(Alert.AlertType.INFORMATION, "Student Added",
                        "Student '" + student.getName() + "' (" + student.getStudentId() + ") saved.");
            } else {
                fileManager.updateStudent(student);
                showAlert(Alert.AlertType.INFORMATION, "Student Updated",
                        "Updated '" + student.getName() + "' (" + student.getStudentId() + ").");
            }
            refreshStudentTable(studentSearchField.getText());
            refreshDashboardStats();
        });
    }

    private void deleteStudent(Student student) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete student " + student.getName() + " (" + student.getStudentId() + ")?\n"
                        + "This permanently removes their account, enrollments, marks, and attendance.",
                ButtonType.YES, ButtonType.NO);
        LoginController.applyDialogStyle(confirm);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete Student Record");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                fileManager.deleteStudentSafely(student.getUserId());
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Student record deleted.");
                refreshStudentTable(studentSearchField.getText());
                refreshDashboardStats();
            }
        });
    }

    private void viewStudentDetails(Student student) {
        if (student == null) return;
        navigateTo(NavigationManager.NavigationEntry.of(
                "STUDENT_PROFILE:" + student.getUserId(),
                "Student Profile — " + student.getStudentId(),
                student.getName() + " • Academic profile, course grades, and attendance",
                student,
                FileManager.getDataVersion()), false);
    }

    private void setupStudentActions() {
        sActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = UiComponentHelper.withTooltip(new Button("View"), "View full student profile and course results");
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit student details or reset password");
            private final Button deleteBtn = UiComponentHelper.withTooltip(new Button("Delete"), "Permanently delete student record");
            private final HBox pane = new HBox(6, viewBtn, editBtn, deleteBtn);

            {
                viewBtn.getStyleClass().add("tbl-btn-view");
                editBtn.getStyleClass().add("tbl-btn-edit");
                deleteBtn.getStyleClass().add("tbl-btn-delete");

                viewBtn.setOnAction(e -> viewStudentDetails(getTableView().getItems().get(getIndex())));
                editBtn.setOnAction(e -> showStudentDialog(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> deleteStudent(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    // ============================================================
    //  3. FACULTY CRUD
    // ============================================================

    private long cachedFacultyVersion = -1L;

    private void refreshFacultyTable(String keyword) {
        long ver = FileManager.getDataVersion();
        if (cachedAllFaculty == null || cachedFacultyVersion != ver) {
            cachedAllFaculty = fileManager.loadFaculty();
            cachedFacultyVersion = ver;
        }
        applyFacultyFilter(keyword, cachedAllFaculty);
    }

    private void applyFacultyFilter(String keyword, List<Faculty> source) {
        List<Faculty> all = new ArrayList<>(source != null ? source : List.of());
        if (keyword != null && !keyword.trim().isEmpty()) {
            all.removeIf(f -> !f.matchesSearch(keyword.trim()));
        }
        facultyTable.setItems(FXCollections.observableArrayList(all));
    }

    @FXML
    void searchFaculty(ActionEvent event) {
        refreshFacultyTable(facultySearchField.getText());
    }

    @FXML
    void clearFacultySearch(ActionEvent event) {
        facultySearchField.clear();
        refreshFacultyTable(null);
    }

    @FXML
    void addFaculty(ActionEvent event) {
        showFacultyDialog(null);
    }

    private void showFacultyDialog(Faculty existing) {
        Dialog<Faculty> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing == null ? "Add New Faculty" : "Edit Faculty");
        dialog.setHeaderText(existing == null
                ? "Enter faculty details and login credentials"
                : "Edit faculty details — assigned courses remain linked");

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = createFormGrid();

        TextField facIdField = new TextField(existing != null ? existing.getFacultyId() : "");
        facIdField.setPromptText("e.g. FAC005");

        TextField nameField = new TextField(existing != null ? existing.getName() : "");
        nameField.setPromptText("Full Name");

        TextField usernameField = new TextField(existing != null ? existing.getUsername() : "");
        usernameField.setPromptText("Login Username");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText(existing != null
                ? "Leave blank to keep current password"
                : "Leave blank to use Student ID as initial password");

        TextField emailField = new TextField(existing != null ? nonEmpty(existing.getEmail()) : "");
        emailField.setPromptText("Optional institutional email");

        TextField phoneField = new TextField(existing != null ? existing.getPhoneNumber() : "");
        phoneField.setPromptText("Optional e.g. +8801712345678");

        TextField deptField = new TextField(existing != null ? existing.getDepartment() : "CSE");
        TextField desigField = new TextField(existing != null ? existing.getDesignation() : "Lecturer");

        grid.add(new Label("Faculty ID *:"), 0, 0);   grid.add(facIdField, 1, 0);
        grid.add(new Label("Faculty Name *:"), 0, 1); grid.add(nameField, 1, 1);
        grid.add(new Label("Username *:"), 0, 2);     grid.add(usernameField, 1, 2);
        grid.add(new Label(existing == null ? "Password *:" : "New Password:"), 0, 3);
        grid.add(passwordField, 1, 3);
        grid.add(new Label("Email:"), 0, 4);          grid.add(emailField, 1, 4);
        grid.add(new Label("Phone Number:"), 0, 5);   grid.add(phoneField, 1, 5);
        grid.add(new Label("Department *:"), 0, 6);   grid.add(deptField, 1, 6);
        grid.add(new Label("Designation *:"), 0, 7);  grid.add(desigField, 1, 7);

        dialog.getDialogPane().setContent(grid);

        Button saveBtnNode = (Button) dialog.getDialogPane().lookupButton(saveButton);
        saveBtnNode.getStyleClass().add("btn-primary");
        saveBtnNode.addEventFilter(ActionEvent.ACTION, ev -> {
            String fid = facIdField.getText().trim();
            String name = nameField.getText().trim();
            String uname = usernameField.getText().trim();
            String pass = passwordField.getText().trim();
            String email = emailField.getText().trim();
            String dept = deptField.getText().trim();
            String desig = desigField.getText().trim();

            if (fid.isEmpty() || name.isEmpty() || uname.isEmpty() || dept.isEmpty() || desig.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please fill in all required fields (*).");
                ev.consume();
                return;
            }
            if (!User.isValidEmail(email)) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please enter a valid email address.");
                ev.consume();
                return;
            }
            if (!User.isValidPhoneNumber(phoneField.getText())) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please enter a valid phone number.");
                ev.consume();
                return;
            }
            String excludeUserId = existing != null ? existing.getUserId() : null;
            if (fileManager.isFacultyIdTaken(fid, excludeUserId)) {
                showAlert(Alert.AlertType.ERROR, "Duplicate Error", "Faculty ID '" + fid + "' already exists.");
                ev.consume();
                return;
            }
            if (fileManager.isUsernameTaken(uname, excludeUserId)) {
                showAlert(Alert.AlertType.ERROR, "Duplicate Error", "Username '" + uname + "' is already taken.");
                ev.consume();
                return;
            }
            if (existing == null && pass.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Password is required for new faculty.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveButton) return null;
            String fid = facIdField.getText().trim();
            String name = nameField.getText().trim();
            String uname = usernameField.getText().trim();
            String pass = passwordField.getText().trim();
            String email = emailField.getText().trim();
            String dept = deptField.getText().trim();
            String desig = desigField.getText().trim();

            if (existing == null) {
                String immutableUserId = "UFAC-" + System.currentTimeMillis();
                Faculty created = new Faculty(immutableUserId, name, uname, pass, email, fid, dept, desig);
                created.setPhoneNumber(phoneField.getText().trim());
                return created;
            } else {
                existing.setFacultyId(fid);
                existing.setName(name);
                existing.setUsername(uname);
                if (!pass.isEmpty()) existing.setPassword(pass);
                existing.setEmail(email);
                existing.setPhoneNumber(phoneField.getText().trim());
                existing.setDepartment(dept);
                existing.setDesignation(desig);
                return existing;
            }
        });

        Optional<Faculty> result = dialog.showAndWait();
        result.ifPresent(faculty -> {
            if (existing == null) {
                fileManager.addFaculty(faculty);
                showAlert(Alert.AlertType.INFORMATION, "Faculty Added", "Faculty '" + faculty.getName() + "' saved.");
            } else {
                fileManager.updateFaculty(faculty);
                showAlert(Alert.AlertType.INFORMATION, "Faculty Updated", "Updated '" + faculty.getName() + "'.");
            }
            refreshFacultyTable(facultySearchField.getText());
            refreshCourseTable(courseSearchField.getText());
            refreshDashboardStats();
        });
    }

    private void viewFacultyDetails(Faculty faculty) {
        if (faculty == null) return;
        navigateTo(NavigationManager.NavigationEntry.of(
                "FACULTY_PROFILE:" + faculty.getUserId(),
                "Faculty Profile — " + faculty.getFacultyId(),
                faculty.getName() + " • Assigned teaching courses and department load",
                faculty,
                FileManager.getDataVersion()), false);
    }

    private void deleteFaculty(Faculty faculty) {
        List<Course> assigned = fileManager.getCoursesForFaculty(faculty.getUserId());
        String warn = assigned.isEmpty()
                ? ""
                : "\nWarning: " + assigned.size() + " assigned course(s) will become unassigned.";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete faculty " + faculty.getName() + " (" + faculty.getFacultyId() + ")?" + warn,
                ButtonType.YES, ButtonType.NO);
        LoginController.applyDialogStyle(confirm);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete Faculty Record");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                fileManager.deleteFacultySafely(faculty.getUserId());
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Faculty deleted successfully.");
                refreshFacultyTable(facultySearchField.getText());
                refreshCourseTable(courseSearchField.getText());
                refreshDashboardStats();
            }
        });
    }

    private void setupFacultyActions() {
        fActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = UiComponentHelper.withTooltip(new Button("View"), "View faculty profile and assigned courses");
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit faculty details");
            private final Button deleteBtn = UiComponentHelper.withTooltip(new Button("Delete"), "Remove faculty account");
            private final HBox pane = new HBox(6, viewBtn, editBtn, deleteBtn);

            {
                viewBtn.getStyleClass().add("tbl-btn-view");
                editBtn.getStyleClass().add("tbl-btn-edit");
                deleteBtn.getStyleClass().add("tbl-btn-delete");

                viewBtn.setOnAction(e -> viewFacultyDetails(getTableView().getItems().get(getIndex())));
                editBtn.setOnAction(e -> showFacultyDialog(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> deleteFaculty(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    // ============================================================
    //  4. COURSE CRUD & FACULTY ASSIGNMENT
    // ============================================================

    private long cachedCourseVersion = -1L;

    private void refreshCourseTable(String keyword) {
        long ver = FileManager.getDataVersion();
        if (cachedAllCourses == null || cachedCourseVersion != ver) {
            cachedAllCourses = fileManager.loadCourses();
            cachedCourseVersion = ver;
        }
        applyCourseFilter(keyword, cachedAllCourses);
    }

    private void applyCourseFilter(String keyword, List<Course> source) {
        List<Course> all = new ArrayList<>(source != null ? source : List.of());
        if (keyword != null && !keyword.trim().isEmpty()) {
            all.removeIf(c -> !c.matchesSearch(keyword.trim()));
        }
        courseTable.setItems(FXCollections.observableArrayList(all));
    }

    @FXML
    void searchCourses(ActionEvent event) {
        refreshCourseTable(courseSearchField.getText());
    }

    @FXML
    void clearCourseSearch(ActionEvent event) {
        courseSearchField.clear();
        refreshCourseTable(null);
    }

    @FXML
    void addCourse(ActionEvent event) {
        showCourseDialog(null);
    }

    private void showCourseDialog(Course existing) {
        Dialog<Course> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing == null ? "Add New Course" : "Update Course");
        dialog.setHeaderText(existing == null
                ? "Enter course details, type, section, and faculty"
                : "Update course " + existing.getCourseCode());

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = createFormGrid();

        TextField codeField = new TextField(existing != null ? existing.getCourseCode() : "");
        codeField.setPromptText("e.g. CSE321");

        TextField nameField = new TextField(existing != null ? existing.getCourseName() : "");
        nameField.setPromptText("Course Title");

        TextField creditField = new TextField(existing != null ? String.valueOf(existing.getCredit()) : "3.0");
        creditField.setPromptText("e.g. 3.0 or 1.5");

        TextField typeField = new TextField(existing != null ? existing.getCourseType() : "REGULAR");
        TextField sectionField = new TextField(existing != null ? existing.getCourseSection() : "69_N");
        sectionField.setPromptText("e.g. 69_N or 69_N1");

        ComboBox<FacultyComboItem> facultyCombo = new ComboBox<>();
        facultyCombo.setMaxWidth(Double.MAX_VALUE);
        FacultyComboItem unassignedItem = new FacultyComboItem(null, "Not Assigned");
        facultyCombo.getItems().add(unassignedItem);

        Faculty currentAssigned = existing != null ? fileManager.findFacultyForCourse(existing) : null;
        FacultyComboItem selectedItem = unassignedItem;
        for (Faculty f : fileManager.loadFaculty()) {
            FacultyComboItem item = new FacultyComboItem(f.getUserId(), f.getFacultyId() + " - " + f.getName());
            facultyCombo.getItems().add(item);
            if (currentAssigned != null && currentAssigned.getUserId().equals(f.getUserId())) {
                selectedItem = item;
            }
        }
        facultyCombo.setValue(selectedItem);

        grid.add(new Label("Course Code *:"), 0, 0);      grid.add(codeField, 1, 0);
        grid.add(new Label("Course Title *:"), 0, 1);     grid.add(nameField, 1, 1);
        grid.add(new Label("Credits *:"), 0, 2);          grid.add(creditField, 1, 2);
        grid.add(new Label("Type *:"), 0, 3);             grid.add(typeField, 1, 3);
        grid.add(new Label("Course Section *:"), 0, 4);   grid.add(sectionField, 1, 4);
        grid.add(new Label("Assigned Faculty:"), 0, 5);   grid.add(facultyCombo, 1, 5);

        dialog.getDialogPane().setContent(grid);

        Button saveBtnNode = (Button) dialog.getDialogPane().lookupButton(saveButton);
        saveBtnNode.getStyleClass().add("btn-primary");
        saveBtnNode.addEventFilter(ActionEvent.ACTION, ev -> {
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            String creditStr = creditField.getText().trim();
            String type = typeField.getText().trim();
            String sec = sectionField.getText().trim();

            if (code.isEmpty() || name.isEmpty() || creditStr.isEmpty() || type.isEmpty() || sec.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please fill in all required fields (*).");
                ev.consume();
                return;
            }
            try {
                double credit = Double.parseDouble(creditStr);
                if (!Course.isValidCredit(credit)) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Credit must be between 0 and 6.0.");
                ev.consume();
                return;
            }
            String excludeId = existing != null ? existing.getCourseId() : null;
            if (fileManager.isCourseCodeTaken(code, excludeId)) {
                showAlert(Alert.AlertType.ERROR, "Duplicate Error", "Course Code '" + code + "' already exists.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveButton) return null;
            String code = codeField.getText().trim();
            String name = nameField.getText().trim();
            double credit = Double.parseDouble(creditField.getText().trim());
            String type = typeField.getText().trim();
            String sec = sectionField.getText().trim();
            FacultyComboItem chosen = facultyCombo.getValue();
            String facultyUserId = chosen != null ? chosen.facultyUserId : null;

            Course course = existing != null ? existing : new Course(code, name, code, credit);
            course.setCourseCode(code);
            course.setCourseName(name);
            course.setCredit(credit);
            course.setCourseType(type);
            course.setCourseSection(sec);
            fileManager.assignFacultyToCourseByUserId(course, facultyUserId);
            return course;
        });

        Optional<Course> result = dialog.showAndWait();
        result.ifPresent(course -> {
            if (existing == null) {
                fileManager.addCourse(course);
                showAlert(Alert.AlertType.INFORMATION, "Course Added", "Course '" + course.getCourseCode() + "' created.");
            } else {
                fileManager.updateCourse(course);
                showAlert(Alert.AlertType.INFORMATION, "Course Updated", "Course '" + course.getCourseCode() + "' updated.");
            }
            refreshCourseTable(courseSearchField.getText());
            refreshDashboardStats();
        });
    }

    private void viewCourseStudents(Course course) {
        if (course == null) return;
        navigateTo(NavigationManager.NavigationEntry.of(
                "COURSE_ROSTER:" + course.getCourseId(),
                "Course Roster — " + course.getCourseCode(),
                course.getCourseName() + " [" + course.getCourseSection() + "] • Enrolled student performance",
                course,
                FileManager.getDataVersion()), false);
    }

    private void unassignFacultyFromCourse(Course course) {
        if (!course.hasFacultyAssigned()) return;
        Faculty f = fileManager.findFacultyForCourse(course);
        String fname = f != null ? f.getName() : "assigned faculty";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove faculty assignment of " + fname + " from " + course.getCourseCode() + "?",
                ButtonType.YES, ButtonType.NO);
        LoginController.applyDialogStyle(confirm);
        confirm.setTitle("Unassign Faculty");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                fileManager.assignFacultyToCourseByUserId(course, null);
                fileManager.updateCourse(course);
                refreshCourseTable(courseSearchField.getText());
            }
        });
    }

    private void deleteCourse(Course course) {
        int count = fileManager.getCourseEnrolledCount(course.getCourseId());
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete course " + course.getCourseCode() + " — " + course.getCourseName() + "?\n"
                        + "Currently enrolled students: " + count + ". All course records will be removed.",
                ButtonType.YES, ButtonType.NO);
        LoginController.applyDialogStyle(confirm);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete Course");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                fileManager.deleteCourseSafely(course.getCourseId());
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Course deleted successfully.");
                refreshCourseTable(courseSearchField.getText());
                refreshDashboardStats();
            }
        });
    }

    private void setupCourseActions() {
        cActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button studentsBtn = UiComponentHelper.withTooltip(new Button("Students"), "View enrolled student roster for this course");
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit course details or change assigned faculty");
            private final Button unassignBtn = UiComponentHelper.withTooltip(new Button("Unassign"), "Remove faculty assignment from this course");
            private final Button deleteBtn = UiComponentHelper.withTooltip(new Button("Delete"), "Delete this course and its enrollments");
            private final HBox pane = new HBox(4, studentsBtn, editBtn, unassignBtn, deleteBtn);

            {
                studentsBtn.getStyleClass().add("tbl-btn-view");
                editBtn.getStyleClass().add("tbl-btn-edit");
                unassignBtn.getStyleClass().add("tbl-btn-assign");
                deleteBtn.getStyleClass().add("tbl-btn-delete");

                studentsBtn.setOnAction(e -> viewCourseStudents(getTableView().getItems().get(getIndex())));
                editBtn.setOnAction(e -> showCourseDialog(getTableView().getItems().get(getIndex())));
                unassignBtn.setOnAction(e -> unassignFacultyFromCourse(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> deleteCourse(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Course c = getTableView().getItems().get(getIndex());
                    unassignBtn.setDisable(!c.hasFacultyAssigned());
                    setGraphic(pane);
                }
            }
        });
    }

    // ============================================================
    //  5. ENROLLMENT MANAGEMENT
    // ============================================================

    private long cachedEnrollmentVersion = -1L;

    private void refreshEnrollmentView() {
        long ver = FileManager.getDataVersion();
        if (cachedEnrollStudentItems == null || cachedEnrollmentVersion != ver) {
            List<StudentComboItem> studentItems = new ArrayList<>();
            for (Student s : fileManager.loadStudents()) {
                studentItems.add(new StudentComboItem(
                        s.getUserId(), s.getStudentId() + " — " + s.getName() + " [" + s.getSection() + "]"));
            }
            List<CourseComboItem> courseItems = new ArrayList<>();
            List<String> filterItems = new ArrayList<>();
            filterItems.add("All Courses");
            for (Course c : fileManager.loadCourses()) {
                courseItems.add(new CourseComboItem(
                        c.getCourseId(), c.getCourseCode() + " [" + c.getCourseSection() + "] — " + c.getCourseName()));
                filterItems.add(c.getCourseId() + " - " + c.getCourseCode() + ": " + c.getCourseName());
            }
            cachedEnrollStudentItems = studentItems;
            cachedEnrollCourseItems = courseItems;
            cachedEnrollFilterItems = filterItems;
            cachedEnrollmentRows = loadAllEnrollmentRows();
            cachedEnrollmentVersion = ver;
        }
        applyEnrollmentCombosAndTable(cachedEnrollStudentItems, cachedEnrollCourseItems,
                cachedEnrollFilterItems, cachedEnrollmentRows);
    }

    @SuppressWarnings("unchecked")
    private void applyCachedEnrollmentView(Map<String, Object> state) {
        cachedEnrollmentRows = (List<EnrollmentRow>) state.get("cachedRows");
        cachedEnrollStudentItems = (List<StudentComboItem>) state.get("cachedStudentItems");
        cachedEnrollCourseItems = (List<CourseComboItem>) state.get("cachedCourseItems");
        cachedEnrollFilterItems = (List<String>) state.get("cachedFilterItems");
        cachedEnrollmentVersion = FileManager.getDataVersion();

        if (state.get("search") instanceof String) {
            setFieldSafely(enrollmentSearchField, (String) state.get("search"));
        }
        applyEnrollmentCombosAndTable(cachedEnrollStudentItems, cachedEnrollCourseItems,
                cachedEnrollFilterItems, cachedEnrollmentRows);
        if (state.get("courseFilter") instanceof String) {
            setComboSafely(enrollmentCourseFilterCombo, (String) state.get("courseFilter"));
            applyEnrollmentFilter(cachedEnrollmentRows);
        }
    }

    private void applyEnrollmentCombosAndTable(List<StudentComboItem> studentItems,
                                               List<CourseComboItem> courseItems,
                                               List<String> filterItems,
                                               List<EnrollmentRow> allRows) {
        suppressFilterListeners = true;
        try {
            enrollStudentCombo.getItems().setAll(studentItems != null ? studentItems : List.of());
            enrollCourseCombo.getItems().setAll(courseItems != null ? courseItems : List.of());
            String prevFilter = enrollmentCourseFilterCombo.getValue();
            enrollmentCourseFilterCombo.getItems().setAll(filterItems != null ? filterItems : List.of("All Courses"));
            enrollmentCourseFilterCombo.setValue(
                    prevFilter != null && enrollmentCourseFilterCombo.getItems().contains(prevFilter)
                            ? prevFilter : "All Courses");
        } finally {
            suppressFilterListeners = false;
        }
        applyEnrollmentFilter(allRows);
    }

    private List<EnrollmentRow> loadAllEnrollmentRows() {
        List<EnrollmentRow> rows = new ArrayList<>();
        for (Student s : fileManager.loadStudents()) {
            for (Course c : fileManager.getCoursesForStudent(s.getUserId())) {
                String cid = c.getCourseId();
                ExamResult er = fileManager.getExamResult(s.getUserId(), cid);
                String marksStr = (er != null && er.isFinalized())
                        ? String.format("%.2f (%.2f%%)", er.getTotalMarks(), er.getPercentage()) : "Pending";
                String gradeStr = (er != null && er.isFinalized()) ? er.getLetterGrade() : "Pending";
                Attendance att = fileManager.getAttendance(s.getUserId(), cid);
                String attStr = (att != null && att.getTotalClasses() > 0)
                        ? String.format("%.1f%%", att.getAttendancePercentage()) : "N/A";

                rows.add(new EnrollmentRow(s.getUserId(), s.getStudentId(),
                        nonEmptyOrDash(s.getRegistrationNumber()), s.getName(),
                        cid, c.getCourseCode(), c.getCourseName(), c.getCourseSection(),
                        marksStr, attStr, gradeStr));
            }
        }
        return rows;
    }

    private void refreshEnrollmentTable() {
        long ver = FileManager.getDataVersion();
        if (cachedEnrollmentRows == null || cachedEnrollmentVersion != ver) {
            cachedEnrollmentRows = loadAllEnrollmentRows();
            cachedEnrollmentVersion = ver;
        }
        applyEnrollmentFilter(cachedEnrollmentRows);
    }

    private void applyEnrollmentFilter(List<EnrollmentRow> source) {
        String keyword = enrollmentSearchField.getText() != null
                ? enrollmentSearchField.getText().trim().toLowerCase() : "";
        String courseFilter = enrollmentCourseFilterCombo.getValue();
        String filterCourseId = (courseFilter != null && !courseFilter.equals("All Courses"))
                ? courseFilter.split(" - ")[0].trim() : null;

        List<EnrollmentRow> rows = new ArrayList<>();
        if (source != null) {
            for (EnrollmentRow r : source) {
                if (filterCourseId != null && !filterCourseId.equals(r.courseId)) continue;
                if (!keyword.isEmpty()) {
                    boolean match = (r.studentId != null && r.studentId.toLowerCase().contains(keyword))
                            || (r.registrationNumber != null && r.registrationNumber.toLowerCase().contains(keyword))
                            || (r.studentName != null && r.studentName.toLowerCase().contains(keyword))
                            || (r.courseCode != null && r.courseCode.toLowerCase().contains(keyword))
                            || (r.courseName != null && r.courseName.toLowerCase().contains(keyword));
                    if (!match) continue;
                }
                rows.add(r);
            }
        }

        UiComponentHelper.configureTablePagination(enrollmentPagination, enrollmentCountLabel,
                enrollmentTable, rows, ADMIN_ENROLLMENT_PAGE_SIZE);
    }

    @FXML
    void handleEnrollStudent(ActionEvent event) {
        StudentComboItem selectedStudent = enrollStudentCombo.getValue();
        CourseComboItem selectedCourse = enrollCourseCombo.getValue();
        if (selectedStudent == null || selectedCourse == null) {
            showAlert(Alert.AlertType.ERROR, "Selection Required", "Please select both a student and a course.");
            return;
        }
        String error = fileManager.enrollStudentInCourse(selectedStudent.studentUserId, selectedCourse.courseId);
        if (error != null) {
            showAlert(Alert.AlertType.WARNING, "Enrollment Blocked", error);
            return;
        }
        showAlert(Alert.AlertType.INFORMATION, "Enrollment Saved", "Student enrolled successfully.");
        refreshEnrollmentTable();
        refreshDashboardStats();
    }

    @FXML
    void filterEnrollments(ActionEvent event) {
        if (!suppressFilterListeners) refreshEnrollmentTable();
    }

    @FXML
    void clearEnrollmentFilter(ActionEvent event) {
        suppressFilterListeners = true;
        try {
            enrollmentSearchField.clear();
            enrollmentCourseFilterCombo.setValue("All Courses");
        } finally {
            suppressFilterListeners = false;
        }
        refreshEnrollmentTable();
    }

    private void removeEnrollment(EnrollmentRow row) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Remove enrollment of " + row.studentName + " (" + row.studentId + ") from " + row.courseCode + "?",
                ButtonType.YES, ButtonType.NO);
        LoginController.applyDialogStyle(confirm);
        confirm.setTitle("Confirm Removal");
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                if (fileManager.removeStudentEnrollment(row.studentUserId, row.courseId)) {
                    refreshEnrollmentTable();
                    refreshDashboardStats();
                }
            }
        });
    }

    private void setupEnrollmentActions() {
        eActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button removeBtn = new Button("Remove");
            {
                removeBtn.getStyleClass().add("tbl-btn-delete");
                removeBtn.setOnAction(e -> removeEnrollment(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });
    }

    // ============================================================
    //  6. REPORTS
    // ============================================================

    @FXML
    void refreshReportsAction(ActionEvent event) {
        refreshReports();
    }

    private long cachedReportVersion = -1L;

    private void refreshReports() {
        List<Student> students = fileManager.loadStudents();
        List<Faculty> faculties = fileManager.loadFaculty();
        List<Course> courses = fileManager.loadCourses();

        double avgCgpa = fileManager.getAverageStudentCGPA();
        int activeFaculty = 0;
        for (Faculty f : faculties) {
            if (!fileManager.getCoursesForFaculty(f.getUserId()).isEmpty()) activeFaculty++;
        }
        int totalEnroll = fileManager.getTotalEnrollments();
        int finalized = fileManager.getTotalFinalizedResults();

        String[] kpis = {
                String.valueOf(students.size()),
                avgCgpa > 0 ? String.format("Avg CGPA: %.2f", avgCgpa) : "Avg CGPA: Pending",
                String.valueOf(faculties.size()),
                "Active Teaching: " + activeFaculty,
                String.valueOf(courses.size()),
                String.format("Total Credits: %.1f", fileManager.getTotalCourseCredits()),
                String.valueOf(finalized),
                "Out of " + totalEnroll + " enrollments"
        };

        List<CourseReportRow> courseRows = new ArrayList<>();
        for (Course c : courses) {
            Faculty f = fileManager.findFacultyForCourse(c);
            String fname = f != null ? f.getName() : "Unassigned";
            int enrolled = fileManager.getCourseEnrolledCount(c.getCourseId());
            int finCount = fileManager.getCourseFinalizedCount(c.getCourseId());
            Double avgPct = fileManager.getCourseAveragePercentage(c.getCourseId());
            Double avgAtt = fileManager.getCourseAverageAttendance(c.getCourseId());
            courseRows.add(new CourseReportRow(
                    c.getCourseCode(), c.getCourseName(), c.getCourseSection(), fname,
                    enrolled, finCount,
                    avgPct != null ? String.format("%.2f%%", avgPct) : "Pending",
                    avgAtt != null ? String.format("%.1f%%", avgAtt) : "N/A"));
        }

        Map<String, Integer> dist = fileManager.getGradeDistribution();
        String[] gradeOrder = {"A+", "A", "A-", "B+", "B", "B-", "C+", "C", "D", "F"};
        String[] gpOrder = {"4.00", "3.75", "3.50", "3.25", "3.00", "2.75", "2.50", "2.25", "2.00", "0.00"};
        List<GradeDistRow> gradeRows = new ArrayList<>();
        for (int i = 0; i < gradeOrder.length; i++) {
            int count = dist.getOrDefault(gradeOrder[i], 0);
            String share = finalized > 0 ? String.format("%.1f%%", count * 100.0 / finalized) : "0.0%";
            gradeRows.add(new GradeDistRow(gradeOrder[i], gpOrder[i], count, share));
        }

        List<StudentReportRow> allStudentRows = new ArrayList<>();
        for (Student s : students) {
            List<Course> enrolled = fileManager.getCoursesForStudent(s.getUserId());
            int fin = 0;
            for (Course c : enrolled) {
                ExamResult er = fileManager.getExamResult(s.getUserId(), c.getCourseId());
                if (er != null && er.isFinalized()) fin++;
            }
            Double cgpa = fileManager.calculateStudentCGPA(s.getUserId());
            double att = fileManager.getOverallAttendancePercentage(s.getUserId());
            allStudentRows.add(new StudentReportRow(
                    s, s.getStudentId(), s.getName(), s.getSection(),
                    enrolled.size(), fin,
                    cgpa != null ? String.format("%.2f", cgpa) : "Pending",
                    String.format("%.1f%%", att)));
        }

        cachedReportKpis = kpis;
        cachedReportCourseRows = courseRows;
        cachedReportGradeRows = gradeRows;
        cachedReportAllStudentRows = allStudentRows;
        cachedReportVersion = FileManager.getDataVersion();

        applyReportUi(kpis, courseRows, gradeRows, allStudentRows);
    }

    @SuppressWarnings("unchecked")
    private void applyCachedReports(Map<String, Object> state) {
        cachedReportKpis = (String[]) state.get("cachedKpis");
        cachedReportCourseRows = (List<CourseReportRow>) state.get("cachedCourseRows");
        cachedReportGradeRows = (List<GradeDistRow>) state.get("cachedGradeRows");
        cachedReportAllStudentRows = (List<StudentReportRow>) state.get("cachedAllStudentRows");
        cachedReportVersion = FileManager.getDataVersion();
        applyReportUi(cachedReportKpis, cachedReportCourseRows, cachedReportGradeRows, cachedReportAllStudentRows);
    }

    private void applyReportUi(String[] kpis, List<CourseReportRow> courseRows,
                               List<GradeDistRow> gradeRows, List<StudentReportRow> allStudentRows) {
        if (kpis != null && kpis.length == 8) {
            repStudentTotalLabel.setText(kpis[0]);
            repStudentAvgCgpaLabel.setText(kpis[1]);
            repFacultyTotalLabel.setText(kpis[2]);
            repFacultyAssignedLabel.setText(kpis[3]);
            repCourseTotalLabel.setText(kpis[4]);
            repCourseCreditsLabel.setText(kpis[5]);
            repEnrollFinalizedLabel.setText(kpis[6]);
            repEnrollTotalLabel.setText(kpis[7]);
        }
        reportCourseTable.setItems(FXCollections.observableArrayList(courseRows != null ? courseRows : List.of()));
        reportGradeTable.setItems(FXCollections.observableArrayList(gradeRows != null ? gradeRows : List.of()));
        filterStudentReportRows(allStudentRows);
    }

    private void refreshStudentReportTable() {
        long ver = FileManager.getDataVersion();
        if (cachedReportAllStudentRows == null || cachedReportVersion != ver) {
            refreshReports();
            return;
        }
        filterStudentReportRows(cachedReportAllStudentRows);
    }

    private void filterStudentReportRows(List<StudentReportRow> source) {
        String kw = reportStudentSearchField.getText() != null ? reportStudentSearchField.getText().trim() : "";
        List<StudentReportRow> rows = new ArrayList<>();
        if (source != null) {
            for (StudentReportRow r : source) {
                if (!kw.isEmpty() && r.sourceStudent != null && !r.sourceStudent.matchesSearch(kw)) continue;
                rows.add(r);
            }
        }
        UiComponentHelper.configureTablePagination(reportStudentPagination, reportStudentCountLabel,
                reportStudentTable, rows, ADMIN_STUDENT_PAGE_SIZE);
    }

    // ============================================================
    //  UTILITIES & ROW MODELS
    // ============================================================

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(18));
        ColumnConstraints c1 = new ColumnConstraints(140);
        ColumnConstraints c2 = new ColumnConstraints(300);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);
        return grid;
    }

    private String nonEmpty(String s) { return s != null ? s : ""; }
    private String nonEmptyOrDash(String s) { return (s != null && !s.trim().isEmpty()) ? s : "-"; }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        LoginController.applyDialogStyle(alert);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    public static class StudentComboItem {
        final String studentUserId;
        final String label;
        StudentComboItem(String id, String label) { this.studentUserId = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    public static class CourseComboItem {
        final String courseId;
        final String label;
        CourseComboItem(String id, String label) { this.courseId = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    public static class FacultyComboItem {
        final String facultyUserId;
        final String label;
        FacultyComboItem(String id, String label) { this.facultyUserId = id; this.label = label; }
        @Override public String toString() { return label; }
    }

    public static class EnrollmentRow {
        final String studentUserId, studentId, registrationNumber, studentName, courseId, courseCode, courseName, courseSection, marksDisplay, attendanceDisplay, gradeDisplay;
        EnrollmentRow(String studentUserId, String studentId, String registrationNumber, String studentName,
                      String courseId, String courseCode, String courseName, String courseSection,
                      String marksDisplay, String attendanceDisplay, String gradeDisplay) {
            this.studentUserId = studentUserId; this.studentId = studentId;
            this.registrationNumber = registrationNumber; this.studentName = studentName;
            this.courseId = courseId; this.courseCode = courseCode;
            this.courseName = courseName; this.courseSection = courseSection;
            this.marksDisplay = marksDisplay; this.attendanceDisplay = attendanceDisplay;
            this.gradeDisplay = gradeDisplay;
        }
    }

    public static class CourseReportRow {
        final String courseCode, courseName, courseSection, facultyName, avgPct, avgAtt;
        final int enrolled, finalized;
        CourseReportRow(String courseCode, String courseName, String courseSection, String facultyName,
                        int enrolled, int finalized, String avgPct, String avgAtt) {
            this.courseCode = courseCode; this.courseName = courseName;
            this.courseSection = courseSection; this.facultyName = facultyName;
            this.enrolled = enrolled; this.finalized = finalized;
            this.avgPct = avgPct; this.avgAtt = avgAtt;
        }
    }

    public static class GradeDistRow {
        final String grade, point, percent;
        final int count;
        GradeDistRow(String grade, String point, int count, String percent) {
            this.grade = grade; this.point = point; this.count = count; this.percent = percent;
        }
    }

    public static class StudentReportRow {
        final Student sourceStudent;
        final String studentId, studentName, section, cgpa, attendance;
        final int enrolled, finalized;
        StudentReportRow(Student sourceStudent, String studentId, String studentName, String section,
                         int enrolled, int finalized, String cgpa, String attendance) {
            this.sourceStudent = sourceStudent;
            this.studentId = studentId; this.studentName = studentName; this.section = section;
            this.enrolled = enrolled; this.finalized = finalized;
            this.cgpa = cgpa; this.attendance = attendance;
        }
    }
}
