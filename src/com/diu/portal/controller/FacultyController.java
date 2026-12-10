package com.diu.portal.controller;

import com.diu.portal.model.*;
import com.diu.portal.repository.FileManager;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * FacultyController — manages assigned courses, enrolled students,
 * 3 Quizzes (15 each, averaged), Assignment (5), Presentation (8), Midterm (25), Final (40),
 * UGC percentage grading, and dated Attendance recording/history.
 */
public class FacultyController {

    @FXML private Button btnBack;
    @FXML private Button btnNotifications;
    @FXML private Label pageTitle;
    @FXML private Label pageSubtitle;
    @FXML private Label welcomeLabel;
    @FXML private StackPane contentArea;
    @FXML private VBox detailPanel;

    @FXML private Button btnDashboard;
    @FXML private Button btnProfile;
    @FXML private Button btnMyCourses;
    @FXML private Button btnStudents;
    @FXML private Button btnAssessments;
    @FXML private Button btnMarks;
    @FXML private Button btnAttendance;
    @FXML private Button btnResults;
    @FXML private Button btnMessages;
    @FXML private Button btnRoutine;
    @FXML private Button btnScheduling;
    @FXML private Button btnSupportTickets;
    @FXML private Button btnThemeToggle;

    // 8. Messages, Class Routine, Smart Scheduling, Notifications & Support Tickets
    @FXML private VBox messagesView;
    @FXML private VBox routinePanel;
    @FXML private VBox schedulingPanel;
    @FXML private VBox notificationsPanel;
    @FXML private VBox ticketsPanel;
    @FXML private MessagingController messagesViewController;

    // 1. Dashboard
    @FXML private VBox dashboardPanel;
    @FXML private Label statCoursesLabel;
    @FXML private Label statStudentsLabel;
    @FXML private Label statAssessmentsLabel;
    @FXML private Label statGradedLabel;
    @FXML private Label profileFacultyId;
    @FXML private Label facAvatarLabel;
    @FXML private Label profileName;
    @FXML private Label profileUsername;
    @FXML private Label profileEmail;
    @FXML private Label profileDept;
    @FXML private Label profilePhone;
    @FXML private Label profileDesig;
    @FXML private Label profileCourseCount;
    @FXML private VBox profilePanel;
    @FXML private TableView<Course> dashCoursesTable;
    @FXML private TableColumn<Course, String> dcCodeCol;
    @FXML private TableColumn<Course, String> dcNameCol;
    @FXML private TableColumn<Course, String> dcSecCol;
    @FXML private TableColumn<Course, Number> dcCreditCol;
    @FXML private TableColumn<Course, Number> dcEnrolledCol;
    @FXML private TableColumn<Course, Number> dcFinalizedCol;

    // 2. My Courses
    @FXML private VBox coursesPanel;
    @FXML private TableView<Course> myCoursesTable;
    @FXML private TableColumn<Course, String> mcCodeCol;
    @FXML private TableColumn<Course, String> mcNameCol;
    @FXML private TableColumn<Course, String> mcSecCol;
    @FXML private TableColumn<Course, String> mcTypeCol;
    @FXML private TableColumn<Course, Number> mcCreditCol;
    @FXML private TableColumn<Course, String> mcStudentsCol;
    @FXML private TableColumn<Course, Number> mcFinalizedCol;
    @FXML private TableColumn<Course, Void> mcActionsCol;

    // 3. Enrolled Students
    @FXML private VBox studentsPanel;
    @FXML private ComboBox<String> studentsCourseCombo;
    @FXML private ComboBox<String> studentsDeptCombo;
    @FXML private TextField studentsSearchField;
    @FXML private Label studentsCountLabel;
    @FXML private Label sectionLeadershipLabel;
    @FXML private Pagination studentsPagination;
    @FXML private TableView<FacultyStudentRow> facultyStudentsTable;
    @FXML private TableColumn<FacultyStudentRow, String> fsIdCol;
    @FXML private TableColumn<FacultyStudentRow, FacultyStudentRow> fsNameCol;
    @FXML private TableColumn<FacultyStudentRow, String> fsEmailCol;
    @FXML private TableColumn<FacultyStudentRow, String> fsDeptCol;
    @FXML private TableColumn<FacultyStudentRow, String> fsCourseCol;
    @FXML private TableColumn<FacultyStudentRow, FacultyStudentRow> fsTotalCol;
    @FXML private TableColumn<FacultyStudentRow, FacultyStudentRow> fsAttCol;
    @FXML private TableColumn<FacultyStudentRow, Void> fsActionsCol;

    // 4. Assignments, Quizzes & Presentation
    @FXML private VBox assessmentsPanel;
    @FXML private ComboBox<String> assessCourseCombo;
    @FXML private TableView<Quiz> quizListTable;
    @FXML private TableColumn<Quiz, Number> qSlotCol;
    @FXML private TableColumn<Quiz, String> qTitleCol;
    @FXML private TableColumn<Quiz, Number> qMaxCol;
    @FXML private TableColumn<Quiz, String> qDateCol;
    @FXML private TableColumn<Quiz, Void> qActionsCol;

    @FXML private TableView<Assignment> assignmentListTable;
    @FXML private TableColumn<Assignment, String> aTitleCol;
    @FXML private TableColumn<Assignment, Number> aMaxCol;
    @FXML private TableColumn<Assignment, String> aDueCol;
    @FXML private TableColumn<Assignment, Void> aActionsCol;

    @FXML private TableView<Presentation> presentationListTable;
    @FXML private TableColumn<Presentation, String> pTitleCol;
    @FXML private TableColumn<Presentation, Number> pMaxCol;
    @FXML private TableColumn<Presentation, String> pDateCol;
    @FXML private TableColumn<Presentation, Void> pActionsCol;

    @FXML private Label selectedAssessmentLabel;
    @FXML private TableView<AssessStudentRow> assessStudentMarksTable;
    @FXML private TableColumn<AssessStudentRow, String> amStudentIdCol;
    @FXML private TableColumn<AssessStudentRow, String> amRegCol;
    @FXML private TableColumn<AssessStudentRow, String> amNameCol;
    @FXML private TableColumn<AssessStudentRow, String> amObtainedCol;
    @FXML private TableColumn<AssessStudentRow, String> amMaxCol;
    @FXML private TableColumn<AssessStudentRow, Void> amActionCol;

    // 5. Enter Marks
    @FXML private VBox marksPanel;
    @FXML private ComboBox<String> marksCourseCombo;
    @FXML private TextField marksSearchField;
    @FXML private Label marksCountLabel;
    @FXML private Pagination marksPagination;
    @FXML private TableView<Student> marksTable;
    @FXML private TableColumn<Student, String> mStudentIdCol;
    @FXML private TableColumn<Student, Student> mStudentNameCol;
    @FXML private TableColumn<Student, String> mQ1Col;
    @FXML private TableColumn<Student, String> mQ2Col;
    @FXML private TableColumn<Student, String> mQ3Col;
    @FXML private TableColumn<Student, String> mQAvgCol;
    @FXML private TableColumn<Student, String> mAssignCol;
    @FXML private TableColumn<Student, String> mPresCol;
    @FXML private TableColumn<Student, String> mMidCol;
    @FXML private TableColumn<Student, String> mFinalCol;
    @FXML private TableColumn<Student, String> mTotalCol;
    @FXML private TableColumn<Student, String> mPctCol;
    @FXML private TableColumn<Student, String> mGradeCol;
    @FXML private TableColumn<Student, Void> mActionsCol;

    // 6. Attendance
    @FXML private VBox attendancePanel;
    @FXML private ComboBox<String> attCourseCombo;
    @FXML private DatePicker attDatePicker;
    @FXML private TextField attSearchField;
    @FXML private Label attCountLabel;
    @FXML private Pagination attPagination;
    @FXML private TableView<Student> attendanceTable;
    @FXML private TableColumn<Student, String> atStudentIdCol;
    @FXML private TableColumn<Student, Student> atNameCol;
    @FXML private TableColumn<Student, String> atDeptCol;
    @FXML private TableColumn<Student, Number> atTotalCol;
    @FXML private TableColumn<Student, Number> atAttendedCol;
    @FXML private TableColumn<Student, Number> atAbsentCol;
    @FXML private TableColumn<Student, String> atPercentCol;
    @FXML private TableColumn<Student, Void> atActionsCol;

    // 7. Results
    @FXML private VBox resultsPanel;
    @FXML private ComboBox<String> resultsCourseCombo;
    @FXML private TextField resultsSearchField;
    @FXML private Label resultsCourseStatsLabel;
    @FXML private Label resultsCountLabel;
    @FXML private Pagination resultsPagination;
    @FXML private TableView<Student> resultsTable;
    @FXML private TableColumn<Student, String> rStudentIdCol;
    @FXML private TableColumn<Student, Student> rStudentNameCol;
    @FXML private TableColumn<Student, String> rQAvgCol;
    @FXML private TableColumn<Student, String> rAssignCol;
    @FXML private TableColumn<Student, String> rPresCol;
    @FXML private TableColumn<Student, String> rMidCol;
    @FXML private TableColumn<Student, String> rFinalCol;
    @FXML private TableColumn<Student, String> rTotalCol;
    @FXML private TableColumn<Student, String> rPctCol;
    @FXML private TableColumn<Student, String> rAttCol;
    @FXML private TableColumn<Student, String> rGradeCol;
    @FXML private TableColumn<Student, String> rGPCol;
    @FXML private TableColumn<Student, String> rOverallCGPACol;

    private final FileManager fileManager = new FileManager();
    private final NavigationManager navManager = NavigationManager.getInstance();
    private Faculty currentFaculty;
    private String sessionKey;
    private boolean suppressFilterListeners = false;
    private String selectedAssessCourseId;
    private String selectedMarksCourseId;
    private String selectedAttCourseId;
    private String selectedResultsCourseId;
    private Quiz selectedQuiz;
    private Assignment selectedAssignment;
    private Presentation selectedPresentation;
    private int latestUnreadMessages = 0;

    // Session-scoped cached snapshots keyed by FileManager dataVersion
    private long cachedDashVersion = -1L;
    private List<Course> cachedDashCourses;
    private int cachedDashEnrolled;
    private int cachedDashAssessments;
    private int cachedDashFinalized;

    private long cachedCoursesVersion = -1L;
    private List<Course> cachedAssignedCourses;

    private long cachedStudentsVersion = -1L;
    private List<FacultyStudentEntry> cachedAllStudentEntries;
    private List<String> cachedStudentCourseFilterItems;
    private List<String> cachedStudentDeptFilterItems;

    private long cachedMarksVersion = -1L;
    private String cachedMarksCourseId;
    private List<Student> cachedMarksEnrolled;

    private long cachedAttVersion = -1L;
    private String cachedAttCourseId;
    private List<Student> cachedAttEnrolled;

    private long cachedResultsVersion = -1L;
    private String cachedResultsCourseId;
    private List<Student> cachedResultsEnrolled;
    private String cachedResultsStatsText = "";

    public void initData(User user) {
        this.currentFaculty = fileManager.findFacultyById(user.getUserId());
        if (this.currentFaculty == null) this.currentFaculty = fileManager.findFacultyByUsername(user.getUsername());
        if (this.currentFaculty == null && user instanceof Faculty) this.currentFaculty = (Faculty) user;

        this.sessionKey = NavigationManager.sessionKeyFor(this.currentFaculty);
        navManager.resetSession(sessionKey);

        welcomeLabel.setText(currentFaculty.getName());
        UiComponentHelper.applyTopbarUserAvatar(welcomeLabel, currentFaculty, true);
        attDatePicker.setValue(LocalDate.now());
        ThemeManager.getInstance().syncToggleButton(btnThemeToggle);
        setupTables();
        setupLiveSearch();
        if (messagesViewController != null) {
            messagesViewController.initMessaging(currentFaculty, this::updateMessagesBadge);
            messagesViewController.setNotificationCallbacks(
                    this::refreshNotificationAndTicketBadges,
                    this::openSupportTicketById);
        }
        refreshNotificationAndTicketBadges();
        navigateTo(NavigationManager.NavigationEntry.of("DASHBOARD", "Dashboard",
                "Assigned courses, assessments, and grading overview", null, FileManager.getDataVersion()), false);
    }

    // ============================================================
    //  NAVIGATION & GLOBAL BACK HISTORY
    // ============================================================

    private void showPanel(VBox panel, String title, String subtitle, Button activeBtn) {
        VBox[] panels = {
                dashboardPanel, profilePanel, coursesPanel, studentsPanel, assessmentsPanel,
                marksPanel, attendancePanel, resultsPanel, messagesView,
                routinePanel, schedulingPanel, notificationsPanel, ticketsPanel, detailPanel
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

        Button[] navButtons = {
                btnDashboard, btnProfile, btnMyCourses, btnStudents, btnAssessments,
                btnMarks, btnAttendance, btnResults, btnMessages, btnRoutine, btnScheduling, btnSupportTickets
        };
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

    @SuppressWarnings("unchecked")
    private void captureCurrentState(NavigationManager.NavigationEntry entry) {
        if (entry == null) return;
        String route = entry.getRouteId();
        Map<String, Object> state = new HashMap<>();
        state.put("dataVersion", FileManager.getDataVersion());

        if ("DASHBOARD".equals(route) && cachedDashCourses != null) {
            state.put("cachedCourses", cachedDashCourses);
            state.put("enrolledCount", cachedDashEnrolled);
            state.put("assessCount", cachedDashAssessments);
            state.put("finCount", cachedDashFinalized);
        } else if ("MY_COURSES".equals(route) && cachedAssignedCourses != null) {
            state.put("cachedCourses", cachedAssignedCourses);
        } else if ("STUDENTS".equals(route)) {
            state.put("courseFilter", studentsCourseCombo.getValue());
            state.put("deptFilter", studentsDeptCombo != null ? studentsDeptCombo.getValue() : null);
            state.put("search", studentsSearchField.getText());
            state.put("pageIndex", studentsPagination.getCurrentPageIndex());
            if (cachedAllStudentEntries != null) {
                state.put("cachedEntries", cachedAllStudentEntries);
                state.put("cachedCourseItems", cachedStudentCourseFilterItems);
                state.put("cachedDeptItems", cachedStudentDeptFilterItems);
            }
        } else if ("ASSESSMENTS".equals(route)) {
            state.put("courseId", selectedAssessCourseId);
        } else if ("MARKS".equals(route)) {
            state.put("courseId", selectedMarksCourseId);
            state.put("search", marksSearchField.getText());
            state.put("pageIndex", marksPagination.getCurrentPageIndex());
            if (cachedMarksEnrolled != null && Objects.equals(cachedMarksCourseId, selectedMarksCourseId)) {
                state.put("cachedEnrolled", cachedMarksEnrolled);
            }
        } else if ("ATTENDANCE".equals(route)) {
            state.put("courseId", selectedAttCourseId);
            state.put("attDate", attDatePicker.getValue());
            state.put("search", attSearchField.getText());
            state.put("pageIndex", attPagination.getCurrentPageIndex());
            if (cachedAttEnrolled != null && Objects.equals(cachedAttCourseId, selectedAttCourseId)) {
                state.put("cachedEnrolled", cachedAttEnrolled);
            }
        } else if ("RESULTS".equals(route)) {
            state.put("courseId", selectedResultsCourseId);
            state.put("search", resultsSearchField != null ? resultsSearchField.getText() : "");
            state.put("pageIndex", resultsPagination.getCurrentPageIndex());
            if (cachedResultsEnrolled != null && Objects.equals(cachedResultsCourseId, selectedResultsCourseId)) {
                state.put("cachedEnrolled", cachedResultsEnrolled);
                state.put("statsText", cachedResultsStatsText);
            }
        } else if ("MESSAGES".equals(route) && messagesViewController != null) {
            state.put("search", messagesViewController.getSearchText());
            state.put("convOnly", messagesViewController.isConversationsOnlyFilter());
            state.put("partnerUserId", messagesViewController.getSelectedPartnerUserId());
        } else if ("ROUTINE".equals(route)) {
            extractPanelState(routinePanel, state);
        } else if ("SCHEDULING".equals(route)) {
            extractPanelState(schedulingPanel, state);
        } else if ("NOTIFICATIONS".equals(route)) {
            extractPanelState(notificationsPanel, state);
        } else if ("TICKETS".equals(route) || route.startsWith("TICKETS:")) {
            extractPanelState(ticketsPanel, state);
        } else if (route.startsWith("COURSE_ROSTER:") || route.startsWith("STUDENT_PROFILE:")
                || route.startsWith("ATTENDANCE_HISTORY:")) {
            extractPanelState(detailPanel, state);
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
            showPanel(dashboardPanel, "Dashboard", "Assigned courses, assessments, and grading overview", btnDashboard);
            if (cacheValid && state.get("cachedCourses") instanceof List<?>) {
                applyCachedDashboard(state);
            } else {
                refreshDashboard();
            }
        } else if ("PROFILE".equals(route)) {
            refreshFacultySelfProfile();
            showPanel(profilePanel, "My Profile", "Personal contact info, profile photo, assigned load & teaching schedule", btnProfile);
        } else if ("MY_COURSES".equals(route)) {
            showPanel(coursesPanel, "My Courses", "Manage rosters, marks, and attendance for assigned courses", btnMyCourses);
            if (cacheValid && state.get("cachedCourses") instanceof List<?>) {
                cachedAssignedCourses = (List<Course>) state.get("cachedCourses");
                myCoursesTable.setItems(FXCollections.observableArrayList(cachedAssignedCourses));
            } else {
                refreshMyCourses();
            }
        } else if ("STUDENTS".equals(route)) {
            showPanel(studentsPanel, "Enrolled Students", "Students registered in your assigned courses", btnStudents);
            if (cacheValid && state.get("cachedEntries") instanceof List<?>) {
                applyCachedFacultyStudents(state);
            } else {
                populateStudentsCourseCombo();
                populateStudentsDeptCombo();
                if (restoring) {
                    restoreStudentsFiltersFromState(state);
                }
                refreshFacultyStudentsTable();
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(studentsPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("ASSESSMENTS".equals(route)) {
            showPanel(assessmentsPanel, "Assignments & Quizzes", "Manage 3 Quizzes (15 each), Assignment (5), and Presentation (8)", btnAssessments);
            if (restoring && state.get("courseId") instanceof String) {
                selectedAssessCourseId = (String) state.get("courseId");
            }
            selectedAssessCourseId = populateAssignedCourseCombo(assessCourseCombo, selectedAssessCourseId);
            refreshAssessmentsPanel();
        } else if ("MARKS".equals(route)) {
            showPanel(marksPanel, "Enter Marks", "Enter Quiz 1-3 (15 each), Assignment (5), Presentation (8), Midterm (25), Final (40)", btnMarks);
            if (restoring && state.get("courseId") instanceof String) {
                selectedMarksCourseId = (String) state.get("courseId");
            }
            if (restoring && state.get("search") instanceof String) {
                setFieldSafely(marksSearchField, (String) state.get("search"));
            }
            selectedMarksCourseId = populateAssignedCourseCombo(marksCourseCombo, selectedMarksCourseId);
            if (cacheValid && state.get("cachedEnrolled") instanceof List<?>
                    && Objects.equals(state.get("courseId"), selectedMarksCourseId)) {
                cachedMarksCourseId = selectedMarksCourseId;
                cachedMarksEnrolled = (List<Student>) state.get("cachedEnrolled");
                applyMarksFilter(marksSearchField.getText(), cachedMarksEnrolled);
            } else {
                refreshMarksTable(marksSearchField.getText());
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(marksPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("ATTENDANCE".equals(route)) {
            showPanel(attendancePanel, "Attendance", "Record class attendance by date, edit counts, and inspect session history", btnAttendance);
            if (restoring) {
                if (state.get("courseId") instanceof String) {
                    selectedAttCourseId = (String) state.get("courseId");
                }
                if (state.get("attDate") instanceof LocalDate) {
                    attDatePicker.setValue((LocalDate) state.get("attDate"));
                }
                if (state.get("search") instanceof String) {
                    setFieldSafely(attSearchField, (String) state.get("search"));
                }
            }
            selectedAttCourseId = populateAssignedCourseCombo(attCourseCombo, selectedAttCourseId);
            if (cacheValid && state.get("cachedEnrolled") instanceof List<?>
                    && Objects.equals(state.get("courseId"), selectedAttCourseId)) {
                cachedAttCourseId = selectedAttCourseId;
                cachedAttEnrolled = (List<Student>) state.get("cachedEnrolled");
                applyAttendanceFilter(cachedAttEnrolled);
            } else {
                refreshAttendanceTable();
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(attPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("RESULTS".equals(route)) {
            showPanel(resultsPanel, "Course Results", "Course-wise marks out of 93, percentages, and UGC grades", btnResults);
            if (restoring) {
                if (state.get("courseId") instanceof String) {
                    selectedResultsCourseId = (String) state.get("courseId");
                }
                if (state.get("search") instanceof String && resultsSearchField != null) {
                    setFieldSafely(resultsSearchField, (String) state.get("search"));
                }
            }
            selectedResultsCourseId = populateAssignedCourseCombo(resultsCourseCombo, selectedResultsCourseId);
            if (cacheValid && state.get("cachedEnrolled") instanceof List<?>
                    && Objects.equals(state.get("courseId"), selectedResultsCourseId)) {
                cachedResultsCourseId = selectedResultsCourseId;
                cachedResultsEnrolled = (List<Student>) state.get("cachedEnrolled");
                cachedResultsStatsText = (String) state.getOrDefault("statsText", "");
                resultsCourseStatsLabel.setText(cachedResultsStatsText);
                applyResultsFilter(cachedResultsEnrolled);
            } else {
                refreshResultsTable();
            }
            if (restoring && state.get("pageIndex") instanceof Number) {
                restorePageIndex(resultsPagination, ((Number) state.get("pageIndex")).intValue());
            }
        } else if ("MESSAGES".equals(route)) {
            showPanel(messagesView, "Messages", "Private 1-on-1 conversations with Students", btnMessages);
            if (messagesViewController != null) {
                if (restoring) {
                    String search = state.get("search") instanceof String ? (String) state.get("search") : "";
                    boolean convOnly = Boolean.TRUE.equals(state.get("convOnly"));
                    String partnerId = state.get("partnerUserId") instanceof String
                            ? (String) state.get("partnerUserId") : null;
                    messagesViewController.restoreState(search, convOnly, partnerId);
                } else if (entry.getPayload() instanceof Student) {
                    messagesViewController.openConversation((Student) entry.getPayload());
                } else {
                    messagesViewController.onPanelActivated();
                }
            }
        } else if ("ROUTINE".equals(route)) {
            if (routinePanel != null) {
                routinePanel.getChildren().setAll(RoutinePanelHelper.buildFacultyRoutineView(
                        fileManager, currentFaculty, restoring ? state : null));
            }
            showPanel(routinePanel, "Class Routine",
                    "Verified semester-wise routine, weekly schedule & monthly calendar", btnRoutine);
        } else if ("SCHEDULING".equals(route)) {
            if (schedulingPanel != null) {
                schedulingPanel.getChildren().setAll(RoutinePanelHelper.buildFacultySchedulingView(
                        fileManager, currentFaculty, restoring ? state : null));
            }
            showPanel(schedulingPanel, "Smart Quiz & Assignment Schedule",
                    "Routine-aware assessment scheduling with CR room verification", btnScheduling);
        } else if ("NOTIFICATIONS".equals(route)) {
            if (notificationsPanel != null) {
                notificationsPanel.getChildren().setAll(NotificationDetailHelper.buildNotificationInboxPanel(
                        fileManager, currentFaculty, restoring ? state : null,
                        this::refreshNotificationAndTicketBadges, this::openSupportTicketById));
            }
            showPanel(notificationsPanel, "Notifications Inbox",
                    "Support Ticket replies, status updates, and faculty system notifications", null);
        } else if ("TICKETS".equals(route) || route.startsWith("TICKETS:")) {
            String targetId = route.startsWith("TICKETS:") ? route.substring("TICKETS:".length()) : null;
            if (ticketsPanel != null) {
                ticketsPanel.getChildren().setAll(SupportTicketPanelHelper.buildUserTicketPanel(
                        fileManager, currentFaculty, restoring ? state : null,
                        targetId, this::refreshNotificationAndTicketBadges));
            }
            showPanel(ticketsPanel, "Support Ticket",
                    "Submit help requests to Administration and track ticket replies & status", btnSupportTickets);
        } else if (route.startsWith("COURSE_ROSTER:")) {
            String courseId = route.substring("COURSE_ROSTER:".length());
            Course c = (entry.getPayload() instanceof Course) ? (Course) entry.getPayload() : fileManager.findCourseById(courseId);
            if (c == null) {
                handleBack(null);
                return;
            }
            detailPanel.getChildren().setAll(UiComponentHelper.buildCourseRosterPane(
                    c, fileManager, this::openMessageToStudent, this::viewStudentProfile, restoring ? state : null));
            showPanel(detailPanel, "Course Roster — " + c.getCourseCode(),
                    c.getCourseName() + " [" + c.getCourseSection() + "] • Enrolled students, grades & attendance", btnMyCourses);
        } else if (route.startsWith("STUDENT_PROFILE:")) {
            String userId = route.substring("STUDENT_PROFILE:".length());
            Student s = (entry.getPayload() instanceof Student) ? (Student) entry.getPayload() : fileManager.findStudentById(userId);
            if (s == null) {
                handleBack(null);
                return;
            }
            detailPanel.getChildren().setAll(UiComponentHelper.buildStudentProfilePane(s, fileManager, restoring ? state : null));
            showPanel(detailPanel, "Student Profile — " + s.getStudentId(),
                    s.getName() + " • Course grades, marks & attendance overview", btnStudents);
        } else if (route.startsWith("ATTENDANCE_HISTORY:")) {
            String rest = route.substring("ATTENDANCE_HISTORY:".length());
            int sep = rest.indexOf(':');
            String courseId = sep > 0 ? rest.substring(0, sep) : "";
            String studentUserId = sep > 0 ? rest.substring(sep + 1) : rest;
            Course course = fileManager.findCourseById(courseId);
            Student student = (entry.getPayload() instanceof Student)
                    ? (Student) entry.getPayload() : fileManager.findStudentById(studentUserId);
            if (student == null) {
                handleBack(null);
                return;
            }
            Attendance att = (!cacheValid || !(state.get("cachedAtt") instanceof Attendance))
                    ? fileManager.getAttendance(student.getUserId(), courseId) : null;
            detailPanel.getChildren().setAll(UiComponentHelper.buildAttendanceHistoryPane(
                    course, student, att, restoring ? state : null));
            showPanel(detailPanel, "Attendance History — " + student.getStudentId(),
                    student.getName() + " • " + (course != null ? course.getCourseCode() + " [" + course.getCourseSection() + "]" : "Course") + " dated sessions",
                    btnAttendance);
        }
        navManager.updateBackButton(btnBack, sessionKey);
    }

    private void restoreStudentsFiltersFromState(Map<String, Object> state) {
        if (state.get("search") instanceof String) {
            setFieldSafely(studentsSearchField, (String) state.get("search"));
        }
        if (state.get("courseFilter") instanceof String) {
            setComboSafely(studentsCourseCombo, (String) state.get("courseFilter"));
        }
        if (studentsDeptCombo != null && state.get("deptFilter") instanceof String) {
            setComboSafely(studentsDeptCombo, (String) state.get("deptFilter"));
        }
    }

    private void setFieldSafely(TextField field, String value) {
        if (field == null) return;
        suppressFilterListeners = true;
        try {
            field.setText(value != null ? value : "");
        } finally {
            suppressFilterListeners = false;
        }
    }

    private void setComboSafely(ComboBox<String> combo, String value) {
        if (combo == null || value == null) return;
        suppressFilterListeners = true;
        try {
            if (combo.getItems().contains(value)) {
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
                "Assigned courses, assessments, and grading overview", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showProfile(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("PROFILE", "My Profile",
                "Personal contact info, profile photo, assigned load & teaching schedule", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showMyCourses(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("MY_COURSES", "My Courses",
                "Manage rosters, marks, and attendance for assigned courses", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showStudents(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("STUDENTS", "Enrolled Students",
                "Students registered in your assigned courses", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showAssessments(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ASSESSMENTS", "Assignments & Quizzes",
                "Manage 3 Quizzes (15 each), Assignment (5), and Presentation (8)", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showMarksManagement(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("MARKS", "Enter Marks",
                "Enter Quiz 1-3 (15 each), Assignment (5), Presentation (8), Midterm (25), Final (40)", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showAttendance(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ATTENDANCE", "Attendance",
                "Record class attendance by date, edit counts, and inspect session history", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showResults(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("RESULTS", "Course Results",
                "Course-wise marks out of 93, percentages, and UGC grades", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showMessages(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("MESSAGES", "Messages",
                "Private 1-on-1 conversations with Students", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showRoutine(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("ROUTINE", "Class Routine",
                "Verified semester-wise routine, weekly schedule & monthly calendar", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showScheduling(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("SCHEDULING", "Smart Quiz & Assignment Schedule",
                "Routine-aware assessment scheduling with CR room verification", null, FileManager.getDataVersion()), false);
    }

    @FXML
    void showNotifications(ActionEvent event) {
        navigateTo(NavigationManager.NavigationEntry.of("NOTIFICATIONS", "Notifications Inbox",
                "Support Ticket replies, status updates, and faculty system notifications", null, FileManager.getDataVersion()), false);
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
                fileManager, currentFaculty, btnNotifications, btnSupportTickets, "Support Ticket");
    }

    @FXML
    void handleThemeToggle(ActionEvent event) {
        if (pageTitle == null || pageTitle.getScene() == null) return;
        ThemeManager.getInstance().toggleTheme(pageTitle.getScene(), contentArea, btnThemeToggle);
    }

    @SuppressWarnings("unchecked")
    private void extractPanelState(VBox host, Map<String, Object> targetState) {
        if (host == null || host.getChildren().isEmpty() || targetState == null) return;
        Object extractor = host.getChildren().get(0).getProperties()
                .get(UiComponentHelper.PROP_DETAIL_STATE_EXTRACTOR);
        if (extractor instanceof Supplier<?>) {
            Map<String, Object> extracted = ((Supplier<Map<String, Object>>) extractor).get();
            if (extracted != null) {
                targetState.putAll(extracted);
            }
        }
    }

    private void updateMessagesBadge(int unreadCount) {
        this.latestUnreadMessages = unreadCount;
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
    //  TABLE & LISTENER SETUP
    // ============================================================

    private static final int STUDENT_PAGE_SIZE = 15;

    private void openMessageToStudent(Student student) {
        if (student == null || messagesViewController == null) return;
        navigateTo(NavigationManager.NavigationEntry.of(
                "MESSAGES",
                "Messages",
                "Private 1-on-1 conversations with Students",
                student,
                FileManager.getDataVersion()), false);
    }

    private void viewStudentProfile(Student student) {
        if (student == null) return;
        navigateTo(NavigationManager.NavigationEntry.of(
                "STUDENT_PROFILE:" + student.getUserId(),
                "Student Profile — " + student.getStudentId(),
                student.getName() + " • Course grades, marks & attendance overview",
                student,
                FileManager.getDataVersion()), false);
    }

    private void setupLiveSearch() {
        studentsSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshFacultyStudentsTable();
        });
        marksSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshMarksTable(n);
        });
        attSearchField.textProperty().addListener((obs, o, n) -> {
            if (!suppressFilterListeners) refreshAttendanceTable();
        });
        if (resultsSearchField != null) {
            resultsSearchField.textProperty().addListener((obs, o, n) -> {
                if (!suppressFilterListeners) refreshResultsTable();
            });
        }

        quizListTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                selectedQuiz = n;
                selectedAssignment = null;
                selectedPresentation = null;
                assignmentListTable.getSelectionModel().clearSelection();
                presentationListTable.getSelectionModel().clearSelection();
                refreshAssessmentMarksTable();
            }
        });
        assignmentListTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                selectedAssignment = n;
                selectedQuiz = null;
                selectedPresentation = null;
                quizListTable.getSelectionModel().clearSelection();
                presentationListTable.getSelectionModel().clearSelection();
                refreshAssessmentMarksTable();
            }
        });
        presentationListTable.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            if (n != null) {
                selectedPresentation = n;
                selectedQuiz = null;
                selectedAssignment = null;
                quizListTable.getSelectionModel().clearSelection();
                assignmentListTable.getSelectionModel().clearSelection();
                refreshAssessmentMarksTable();
            }
        });
    }

    private void setupTables() {
        TableView<?>[] tables = {
                dashCoursesTable, myCoursesTable, facultyStudentsTable,
                quizListTable, assignmentListTable, presentationListTable, assessStudentMarksTable,
                marksTable, attendanceTable, resultsTable
        };
        for (TableView<?> t : tables) {
            t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
            t.setPlaceholder(UiComponentHelper.createEmptyPlaceholder(
                    "No Matching Records",
                    "Adjust your course, department, or search filters to view records."));
        }

        // Dashboard Courses
        dcCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        dcNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        dcSecCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseSection()));
        dcCreditCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        dcEnrolledCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCourseEnrolledCount(c.getValue().getCourseId())));
        dcFinalizedCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCourseFinalizedCount(c.getValue().getCourseId())));

        // My Courses Table
        mcCodeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseCode()));
        mcNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseName()));
        mcSecCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseSection()));
        mcTypeCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCourseType()));
        mcCreditCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getCredit()));
        mcStudentsCol.setCellValueFactory(c -> new SimpleStringProperty(
                fileManager.getCourseEnrolledCount(c.getValue().getCourseId()) + " students"));
        mcFinalizedCol.setCellValueFactory(c -> new SimpleIntegerProperty(
                fileManager.getCourseFinalizedCount(c.getValue().getCourseId())));
        setupMyCourseActions();

        // Enrolled Students Table (Structured Avatars + Email + Dept + Status Badges + Actions)
        fsIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().student.getStudentId()));
        fsNameCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        fsNameCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(FacultyStudentRow row, boolean empty) {
                super.updateItem(row, empty);
                if (empty || row == null) {
                    setGraphic(null);
                    return;
                }
                String[] badge = resolveStudentRoleBadge(row);
                setGraphic(UiComponentHelper.createIdentityCell(
                        row.student.getName(),
                        "Sec " + nonEmptyOrDash(row.student.getSection()) + "  •  Reg " + nonEmptyOrDash(row.student.getRegistrationNumber()),
                        false, badge[0], badge[1]));
            }
        });
        fsEmailCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().student.getEmail())));
        fsDeptCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().student.getDepartment())));
        fsCourseCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().courseDisplay));
        fsTotalCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        fsTotalCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(FacultyStudentRow row, boolean empty) {
                super.updateItem(row, empty);
                setGraphic(empty || row == null ? null : UiComponentHelper.createStatusBadge(row.resultDisplay, row.resultTone));
            }
        });
        fsAttCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        fsAttCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(FacultyStudentRow row, boolean empty) {
                super.updateItem(row, empty);
                setGraphic(empty || row == null ? null : UiComponentHelper.createStatusBadge(row.attDisplay, row.attTone));
            }
        });
        setupFacultyStudentActions();

        // Assessments Lists
        qSlotCol.setCellValueFactory(c -> new SimpleIntegerProperty(c.getValue().getQuizNumber()));
        qTitleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        qMaxCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getMaxMarks()));
        qDateCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getQuizDate())));
        setupQuizListActions();

        aTitleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        aMaxCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getMaxMarks()));
        aDueCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getDueDate())));
        setupAssignmentListActions();

        pTitleCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        pMaxCol.setCellValueFactory(c -> new SimpleDoubleProperty(c.getValue().getMaxMarks()));
        pDateCol.setCellValueFactory(c -> new SimpleStringProperty(nonEmptyOrDash(c.getValue().getPresentationDate())));
        setupPresentationListActions();

        amStudentIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().studentId));
        amRegCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().regNumber));
        amNameCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().studentName));
        amObtainedCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().obtainedDisplay));
        amMaxCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().maxDisplay));
        setupAssessmentMarksActions();

        // Enter Marks Table
        mStudentIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        mStudentNameCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        mStudentNameCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Student s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty || s == null ? null : UiComponentHelper.createIdentityCell(s.getName(), s.getEmail(), false));
            }
        });
        mQ1Col.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "q1")));
        mQ2Col.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "q2")));
        mQ3Col.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "q3")));
        mQAvgCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "qavg")));
        mAssignCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "assign")));
        mPresCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "pres")));
        mMidCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "mid")));
        mFinalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "final")));
        mTotalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "total")));
        mPctCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "pct")));
        mGradeCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedMarksCourseId, "grade")));
        setupMarksActions();

        // Attendance Table
        atStudentIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        atNameCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        atNameCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Student s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty || s == null ? null : UiComponentHelper.createIdentityCell(s.getName(), s.getEmail(), false));
            }
        });
        atDeptCol.setCellValueFactory(c -> new SimpleStringProperty(
                nonEmptyOrDash(c.getValue().getDepartment()) + " • " + nonEmptyOrDash(c.getValue().getSection())));
        atTotalCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(c.getValue().getUserId(), selectedAttCourseId);
            return new SimpleIntegerProperty(a != null ? a.getTotalClasses() : 0);
        });
        atAttendedCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(c.getValue().getUserId(), selectedAttCourseId);
            return new SimpleIntegerProperty(a != null ? a.getClassesAttended() : 0);
        });
        atAbsentCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(c.getValue().getUserId(), selectedAttCourseId);
            return new SimpleIntegerProperty(a != null ? a.getClassesMissed() : 0);
        });
        atPercentCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(c.getValue().getUserId(), selectedAttCourseId);
            return new SimpleStringProperty(a != null && a.getTotalClasses() > 0
                    ? String.format("%.2f%%", a.getAttendancePercentage()) : "N/A");
        });
        setupAttendanceActions();

        // Results Table
        rStudentIdCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        rStudentNameCol.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        rStudentNameCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Student s, boolean empty) {
                super.updateItem(s, empty);
                setGraphic(empty || s == null ? null : UiComponentHelper.createIdentityCell(s.getName(), s.getEmail(), false));
            }
        });
        rQAvgCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "qavg")));
        rAssignCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "assign")));
        rPresCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "pres")));
        rMidCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "mid")));
        rFinalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "final")));
        rTotalCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "total")));
        rPctCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "pct")));
        rAttCol.setCellValueFactory(c -> {
            Attendance a = fileManager.getAttendance(c.getValue().getUserId(), selectedResultsCourseId);
            return new SimpleStringProperty(a != null && a.getTotalClasses() > 0
                    ? String.format("%.1f%%", a.getAttendancePercentage()) : "N/A");
        });
        rGradeCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "grade")));
        rGPCol.setCellValueFactory(c -> new SimpleStringProperty(formatComp(c.getValue(), selectedResultsCourseId, "gp")));
        rOverallCGPACol.setCellValueFactory(c -> {
            Double cgpa = fileManager.calculateStudentCGPA(c.getValue().getUserId());
            return new SimpleStringProperty(cgpa != null ? String.format("%.2f", cgpa) : "Pending");
        });
    }

    // ============================================================
    //  ACCESS SCOPE & RELOAD HELPERS
    // ============================================================

    private void reloadCurrentFaculty() {
        Faculty fresh = fileManager.findFacultyById(currentFaculty.getUserId());
        if (fresh != null) {
            currentFaculty = fresh;
            welcomeLabel.setText(currentFaculty.getName());
        }
    }

    private List<Course> getAssignedCourses() {
        reloadCurrentFaculty();
        return fileManager.getCoursesForFaculty(currentFaculty.getUserId());
    }

    private boolean isCourseAssignedToCurrentFaculty(String courseId) {
        if (courseId == null) return false;
        for (Course c : getAssignedCourses()) {
            if (c.getCourseId().equals(courseId)) return true;
        }
        return false;
    }

    private String populateAssignedCourseCombo(ComboBox<String> combo, String preferredCourseId) {
        List<Course> assigned = getAssignedCourses();
        boolean prevSuppress = suppressFilterListeners;
        suppressFilterListeners = true;
        try {
            combo.getItems().clear();
            String matched = null;
            for (Course c : assigned) {
                String item = c.getCourseId() + " - " + c.getCourseCode() + " [" + c.getCourseSection() + "]: " + c.getCourseName();
                combo.getItems().add(item);
                if (preferredCourseId != null && preferredCourseId.equals(c.getCourseId())) matched = item;
            }
            if (matched != null) {
                combo.setValue(matched);
                return preferredCourseId;
            } else if (!combo.getItems().isEmpty()) {
                String first = combo.getItems().get(0);
                combo.setValue(first);
                return first.split(" - ")[0].trim();
            }
            return null;
        } finally {
            suppressFilterListeners = prevSuppress;
        }
    }

    // ============================================================
    //  1. DASHBOARD & PROFILE
    // ============================================================

    private void refreshDashboard() {
        List<Course> assigned = getAssignedCourses();

        int totalEnrolled = 0;
        int totalAssessments = 0;
        int totalFinalized = 0;
        for (Course c : assigned) {
            totalEnrolled += fileManager.getCourseEnrolledCount(c.getCourseId());
            totalFinalized += fileManager.getCourseFinalizedCount(c.getCourseId());
            totalAssessments += fileManager.getQuizzesForCourse(c.getCourseId()).size()
                    + fileManager.getAssignmentsForCourse(c.getCourseId()).size()
                    + fileManager.getPresentationsForCourse(c.getCourseId()).size();
        }
        cachedDashCourses = assigned;
        cachedDashEnrolled = totalEnrolled;
        cachedDashAssessments = totalAssessments;
        cachedDashFinalized = totalFinalized;
        cachedDashVersion = FileManager.getDataVersion();
        applyDashboardUi(assigned, totalEnrolled, totalAssessments, totalFinalized);
    }

    @SuppressWarnings("unchecked")
    private void applyCachedDashboard(Map<String, Object> state) {
        List<Course> assigned = (List<Course>) state.get("cachedCourses");
        int enrolled = ((Number) state.getOrDefault("enrolledCount", cachedDashEnrolled)).intValue();
        int assess = ((Number) state.getOrDefault("assessCount", cachedDashAssessments)).intValue();
        int fin = ((Number) state.getOrDefault("finCount", cachedDashFinalized)).intValue();
        cachedDashCourses = assigned;
        cachedDashEnrolled = enrolled;
        cachedDashAssessments = assess;
        cachedDashFinalized = fin;
        applyDashboardUi(assigned != null ? assigned : List.of(), enrolled, assess, fin);
    }

    private void applyDashboardUi(List<Course> assigned, int totalEnrolled, int totalAssessments, int totalFinalized) {
        statCoursesLabel.setText(String.valueOf(assigned.size()));
        statStudentsLabel.setText(String.valueOf(totalEnrolled));
        statAssessmentsLabel.setText(String.valueOf(totalAssessments));
        statGradedLabel.setText(String.valueOf(totalFinalized));

        if (facAvatarLabel != null) {
            UiComponentHelper.applyUserAvatarToLabel(facAvatarLabel, currentFaculty, true, 38);
        }
        UiComponentHelper.applyTopbarUserAvatar(welcomeLabel, currentFaculty, true);
        profileFacultyId.setText(currentFaculty.getFacultyId());
        profileName.setText(currentFaculty.getName());
        profileUsername.setText(currentFaculty.getUsername());
        profileEmail.setText(nonEmpty(currentFaculty.getEmail()).isEmpty() ? "Not Configured" : currentFaculty.getEmail());
        if (profilePhone != null) {
            profilePhone.setText(!currentFaculty.getPhoneNumber().isEmpty() ? currentFaculty.getPhoneNumber() : "Not Configured");
        }
        profileDept.setText(currentFaculty.getDepartment());
        profileDesig.setText(currentFaculty.getDesignation());
        profileCourseCount.setText(assigned.size() + (assigned.size() == 1 ? " course" : " courses"));

        dashCoursesTable.setItems(FXCollections.observableArrayList(assigned));
    }

    private void refreshFacultySelfProfile() {
        reloadCurrentFaculty();
        if (profilePanel != null) {
            profilePanel.getChildren().setAll(ProfileManagementHelper.buildFacultySelfProfilePane(
                    fileManager,
                    currentFaculty,
                    () -> {
                        refreshDashboard();
                        refreshFacultySelfProfile();
                        if (messagesViewController != null) messagesViewController.refreshAll(false);
                    },
                    this::openFacultyChangePasswordDialog
            ));
        }
    }

    private void openFacultyChangePasswordDialog() {
        Dialog<String> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Change Account Password");
        dialog.setHeaderText("Update your faculty portal login password");

        ButtonType saveBtn = new ButtonType("Save Password", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = createFormGrid();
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
            if (!User.verifyPassword(currentField.getText(), currentFaculty.getPassword())) {
                showAlert(Alert.AlertType.ERROR, "Authentication Error", "Current password is incorrect.");
                ev.consume();
                return;
            }
            if (newField.getText() == null || newField.getText().trim().length() < 6) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "New password must be at least 6 characters.");
                ev.consume();
                return;
            }
            if (!newField.getText().equals(confirmField.getText())) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Passwords do not match.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn ? newField.getText().trim() : null);
        dialog.showAndWait().ifPresent(newPass -> {
            currentFaculty.setPassword(newPass);
            currentFaculty.setMustChangePassword(false);
            fileManager.updateFaculty(currentFaculty);
            showAlert(Alert.AlertType.INFORMATION, "Password Updated", "Password updated securely.");
        });
    }

    // ============================================================
    //  2. MY COURSES
    // ============================================================

    private void refreshMyCourses() {
        cachedAssignedCourses = getAssignedCourses();
        cachedCoursesVersion = FileManager.getDataVersion();
        myCoursesTable.setItems(FXCollections.observableArrayList(cachedAssignedCourses));
    }

    private void viewEnrolledStudents(Course course) {
        if (course == null) return;
        navigateTo(NavigationManager.NavigationEntry.of(
                "COURSE_ROSTER:" + course.getCourseId(),
                "Course Roster — " + course.getCourseCode(),
                course.getCourseName() + " [" + course.getCourseSection() + "] • Enrolled students, grades & attendance",
                course,
                FileManager.getDataVersion()), false);
    }

    private void setupMyCourseActions() {
        mcActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = UiComponentHelper.withTooltip(new Button("View Students"), "Open paginated student roster for this course");
            private final Button marksBtn = UiComponentHelper.withTooltip(new Button("Marks"), "Open marks entry sheet for this course");
            private final Button attBtn = UiComponentHelper.withTooltip(new Button("Attendance"), "Record or inspect attendance for this course");
            private final HBox pane = new HBox(5, viewBtn, marksBtn, attBtn);

            {
                viewBtn.getStyleClass().add("tbl-btn-view");
                marksBtn.getStyleClass().add("tbl-btn-edit");
                attBtn.getStyleClass().add("tbl-btn-assign");

                viewBtn.setOnAction(e -> viewEnrolledStudents(getTableView().getItems().get(getIndex())));
                marksBtn.setOnAction(e -> {
                    selectedMarksCourseId = getTableView().getItems().get(getIndex()).getCourseId();
                    showMarksManagement(null);
                });
                attBtn.setOnAction(e -> {
                    selectedAttCourseId = getTableView().getItems().get(getIndex()).getCourseId();
                    showAttendance(null);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    // ============================================================
    //  3. ENROLLED STUDENTS PANEL
    // ============================================================

    private void populateStudentsCourseCombo() {
        boolean prevSuppress = suppressFilterListeners;
        suppressFilterListeners = true;
        try {
            String prev = studentsCourseCombo.getValue();
            List<String> items = new ArrayList<>();
            items.add("All Assigned Courses");
            for (Course c : getAssignedCourses()) {
                items.add(c.getCourseId() + " - " + c.getCourseCode() + " [" + c.getCourseSection() + "]: " + c.getCourseName());
            }
            cachedStudentCourseFilterItems = items;
            studentsCourseCombo.getItems().setAll(items);
            studentsCourseCombo.setValue(prev != null && items.contains(prev)
                    ? prev : "All Assigned Courses");
        } finally {
            suppressFilterListeners = prevSuppress;
        }
    }

    private void populateStudentsDeptCombo() {
        if (studentsDeptCombo == null) return;
        boolean prevSuppress = suppressFilterListeners;
        suppressFilterListeners = true;
        try {
            String prev = studentsDeptCombo.getValue();
            java.util.Set<String> depts = new java.util.TreeSet<>();
            for (Course c : getAssignedCourses()) {
                for (Student s : fileManager.getStudentsForCourse(c.getCourseId())) {
                    if (s.getDepartment() != null && !s.getDepartment().trim().isEmpty()) {
                        depts.add(s.getDepartment().trim());
                    }
                }
            }
            List<String> items = new ArrayList<>();
            items.add("All Departments");
            items.addAll(depts);
            cachedStudentDeptFilterItems = items;
            studentsDeptCombo.getItems().setAll(items);
            studentsDeptCombo.setValue(prev != null && items.contains(prev)
                    ? prev : "All Departments");
        } finally {
            suppressFilterListeners = prevSuppress;
        }
    }

    @FXML void onStudentsFilterChanged(ActionEvent event) {
        if (!suppressFilterListeners) refreshFacultyStudentsTable();
    }

    @FXML void searchFacultyStudents(ActionEvent event) {
        refreshFacultyStudentsTable();
    }

    @FXML
    void clearFacultyStudentSearch(ActionEvent event) {
        suppressFilterListeners = true;
        try {
            studentsSearchField.clear();
            studentsCourseCombo.setValue("All Assigned Courses");
            if (studentsDeptCombo != null) studentsDeptCombo.setValue("All Departments");
        } finally {
            suppressFilterListeners = false;
        }
        refreshFacultyStudentsTable();
    }

    private void setupFacultyStudentActions() {
        fsActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button viewBtn = UiComponentHelper.withTooltip(new Button("Profile"), "View student academic profile");
            private final Button msgBtn = UiComponentHelper.withTooltip(new Button("Message"), "Send private message to student");
            private final Button roleBtn = UiComponentHelper.withTooltip(new Button("Role"), "Designate CR, Co-CR, or Normal Student for section");
            private final HBox pane = new HBox(4, viewBtn, msgBtn, roleBtn);
            {
                viewBtn.getStyleClass().add("tbl-btn-view");
                msgBtn.getStyleClass().add("tbl-btn-edit");
                roleBtn.getStyleClass().add("tbl-btn-assign");
                viewBtn.setOnAction(e -> {
                    FacultyStudentRow row = getTableView().getItems().get(getIndex());
                    viewStudentProfile(row.student);
                });
                msgBtn.setOnAction(e -> {
                    FacultyStudentRow row = getTableView().getItems().get(getIndex());
                    openMessageToStudent(row.student);
                });
                roleBtn.setOnAction(e -> {
                    FacultyStudentRow row = getTableView().getItems().get(getIndex());
                    showDesignationDialog(row);
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    private void refreshFacultyStudentsTable() {
        long ver = FileManager.getDataVersion();
        if (cachedAllStudentEntries == null || cachedStudentsVersion != ver) {
            List<FacultyStudentEntry> entries = new ArrayList<>();
            for (Course c : getAssignedCourses()) {
                for (Student s : fileManager.getStudentsForCourse(c.getCourseId())) {
                    ExamResult er = fileManager.getExamResult(s.getUserId(), c.getCourseId());
                    boolean fin = er != null && er.isFinalized();
                    String resDisplay = fin
                            ? String.format("%.1f/93 (%s)", er.getTotalMarks(), er.getLetterGrade())
                            : "Pending";
                    String resTone = fin ? UiComponentHelper.gradeBadgeClass(er.getLetterGrade()) : "badge-neutral";

                    Attendance att = fileManager.getAttendance(s.getUserId(), c.getCourseId());
                    String attStr = (att != null && att.getTotalClasses() > 0)
                            ? String.format("%.1f%%", att.getAttendancePercentage()) : "N/A";
                    String attTone = (att != null && att.getTotalClasses() > 0)
                            ? UiComponentHelper.attendanceBadgeClass(att.getAttendancePercentage(), att.getTotalClasses())
                            : "badge-neutral";

                    FacultyStudentRow row = new FacultyStudentRow(
                            s, c.getCourseSection(), c.getCourseCode() + " [" + c.getCourseSection() + "]",
                            resDisplay, resTone, attStr, attTone);
                    entries.add(new FacultyStudentEntry(c.getCourseId(), s, row));
                }
            }
            cachedAllStudentEntries = entries;
            cachedStudentsVersion = ver;
        }
        applyFacultyStudentFilter(cachedAllStudentEntries);
    }

    @SuppressWarnings("unchecked")
    private void applyCachedFacultyStudents(Map<String, Object> state) {
        cachedAllStudentEntries = (List<FacultyStudentEntry>) state.get("cachedEntries");
        cachedStudentCourseFilterItems = (List<String>) state.get("cachedCourseItems");
        cachedStudentDeptFilterItems = (List<String>) state.get("cachedDeptItems");
        cachedStudentsVersion = FileManager.getDataVersion();

        suppressFilterListeners = true;
        try {
            if (cachedStudentCourseFilterItems != null) {
                studentsCourseCombo.getItems().setAll(cachedStudentCourseFilterItems);
            }
            if (studentsDeptCombo != null && cachedStudentDeptFilterItems != null) {
                studentsDeptCombo.getItems().setAll(cachedStudentDeptFilterItems);
            }
            restoreStudentsFiltersFromState(state);
        } finally {
            suppressFilterListeners = false;
        }
        applyFacultyStudentFilter(cachedAllStudentEntries);
    }

    private void applyFacultyStudentFilter(List<FacultyStudentEntry> entries) {
        String courseFilter = studentsCourseCombo.getValue();
        String filterCourseId = (courseFilter != null && !courseFilter.equals("All Assigned Courses"))
                ? courseFilter.split(" - ")[0].trim() : null;
        String deptFilter = studentsDeptCombo != null ? studentsDeptCombo.getValue() : null;
        String keyword = studentsSearchField.getText() != null ? studentsSearchField.getText().trim() : "";

        List<FacultyStudentRow> rows = new ArrayList<>();
        if (entries != null) {
            for (FacultyStudentEntry e : entries) {
                if (filterCourseId != null && !filterCourseId.equals(e.courseId)) continue;
                if (deptFilter != null && !"All Departments".equals(deptFilter)
                        && !deptFilter.equalsIgnoreCase(nonEmpty(e.student.getDepartment()))) {
                    continue;
                }
                if (!keyword.isEmpty() && !e.student.matchesSearch(keyword)) continue;
                rows.add(e.row);
            }
        }
        updateSectionLeadershipBanner(filterCourseId);
        UiComponentHelper.configureTablePagination(studentsPagination, studentsCountLabel,
                facultyStudentsTable, rows, STUDENT_PAGE_SIZE);
    }

    private String[] resolveStudentRoleBadge(FacultyStudentRow row) {
        if (row == null || row.student == null) return new String[] { null, null };
        String courseSec = nonEmpty(row.courseSection).trim();
        String studentSec = nonEmpty(row.student.getSection()).trim();

        String courseRole = !courseSec.isEmpty()
                ? fileManager.getStudentRoleInSection(courseSec, row.student.getUserId())
                : SectionDesignation.ROLE_NORMAL;
        if (SectionDesignation.ROLE_CR.equals(courseRole)) {
            return new String[] { "CR", "badge-cr" };
        }
        if (SectionDesignation.ROLE_CO_CR.equals(courseRole)) {
            return new String[] { "CO-CR", "badge-cocr" };
        }
        if (!studentSec.isEmpty() && !studentSec.equalsIgnoreCase(courseSec)) {
            String cohortRole = fileManager.getStudentRoleInSection(studentSec, row.student.getUserId());
            if (SectionDesignation.ROLE_CR.equals(cohortRole)) {
                return new String[] { "CR (" + studentSec + ")", "badge-cr" };
            }
            if (SectionDesignation.ROLE_CO_CR.equals(cohortRole)) {
                return new String[] { "CO-CR (" + studentSec + ")", "badge-cocr" };
            }
        }
        return new String[] { null, null };
    }

    private void updateSectionLeadershipBanner(String filterCourseId) {
        if (sectionLeadershipLabel == null) return;
        Set<String> sections = new LinkedHashSet<>();
        for (Course c : getAssignedCourses()) {
            if (filterCourseId != null && !filterCourseId.equals(c.getCourseId())) continue;
            if (c.getCourseSection() != null && !c.getCourseSection().trim().isEmpty()) {
                sections.add(c.getCourseSection().trim());
            }
            for (Student st : fileManager.getStudentsForCourse(c.getCourseId())) {
                if (st.getSection() != null && !st.getSection().trim().isEmpty()) {
                    sections.add(st.getSection().trim());
                }
            }
        }
        List<String> parts = new ArrayList<>();
        for (String sec : sections) {
            SectionDesignation des = fileManager.getSectionDesignation(sec);
            if (des == null) continue;
            Student cr = des.getCrStudentUserId() != null ? fileManager.findStudentById(des.getCrStudentUserId()) : null;
            Student coCr = des.getCoCrStudentUserId() != null ? fileManager.findStudentById(des.getCoCrStudentUserId()) : null;
            if (cr != null || coCr != null) {
                String crTxt = cr != null ? cr.getName() + " (" + cr.getStudentId() + ")" : "Unassigned";
                String coTxt = coCr != null ? coCr.getName() + " (" + coCr.getStudentId() + ")" : "Unassigned";
                parts.add(sec + " -> CR: " + crTxt + " | Co-CR: " + coTxt);
            }
        }
        if (parts.isEmpty()) {
            sectionLeadershipLabel.setText("Section CR / Co-CR: None assigned (click Role on any student row)");
        } else {
            sectionLeadershipLabel.setText("Section Leadership — " + String.join("   •   ", parts));
        }
    }

    private void showDesignationDialog(FacultyStudentRow row) {
        if (row == null || row.student == null || currentFaculty == null) return;
        Student target = row.student;

        Set<String> availableSections = new LinkedHashSet<>();
        if (target.getSection() != null && !target.getSection().trim().isEmpty()) {
            availableSections.add(target.getSection().trim());
        }
        if (row.courseSection != null && !row.courseSection.trim().isEmpty()) {
            availableSections.add(row.courseSection.trim());
        }
        if (availableSections.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Section Missing",
                    "This student has no section assigned. Update student profile first.");
            return;
        }

        Dialog<String[]> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Section CR / Co-CR Designation");
        dialog.setHeaderText("Manage section role for " + target.getName() + " (" + target.getStudentId() + ")");

        ButtonType saveBtn = new ButtonType("Save Designation", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        ComboBox<String> secCombo = new ComboBox<>(FXCollections.observableArrayList(availableSections));
        String defaultSec = (row.courseSection != null && availableSections.contains(row.courseSection.trim()))
                ? row.courseSection.trim() : availableSections.iterator().next();
        secCombo.setValue(defaultSec);
        secCombo.setPrefWidth(220);

        ComboBox<String> roleCombo = new ComboBox<>(FXCollections.observableArrayList(
                SectionDesignation.ROLE_NORMAL,
                SectionDesignation.ROLE_CR,
                SectionDesignation.ROLE_CO_CR));
        roleCombo.setPrefWidth(220);

        Label currentSummaryLbl = new Label();
        currentSummaryLbl.setWrapText(true);
        currentSummaryLbl.setPrefWidth(360);
        currentSummaryLbl.getStyleClass().add("muted-label");

        TextArea historyArea = new TextArea();
        historyArea.setEditable(false);
        historyArea.setPrefRowCount(4);
        historyArea.setPrefWidth(360);
        historyArea.setWrapText(true);

        Runnable syncSectionInfo = () -> {
            String sec = secCombo.getValue();
            if (sec == null) return;
            roleCombo.setValue(fileManager.getStudentRoleInSection(sec, target.getUserId()));
            SectionDesignation des = fileManager.getSectionDesignation(sec);
            Student curCr = des != null && des.getCrStudentUserId() != null ? fileManager.findStudentById(des.getCrStudentUserId()) : null;
            Student curCoCr = des != null && des.getCoCrStudentUserId() != null ? fileManager.findStudentById(des.getCoCrStudentUserId()) : null;
            currentSummaryLbl.setText(
                    "Section " + sec + " current holders:\n"
                            + "  CR: " + (curCr != null ? curCr.getName() + " (" + curCr.getStudentId() + ")" : "None") + "\n"
                            + "  Co-CR: " + (curCoCr != null ? curCoCr.getName() + " (" + curCoCr.getStudentId() + ")" : "None"));
            StringBuilder hb = new StringBuilder();
            if (des != null && !des.getHistory().isEmpty()) {
                for (SectionDesignation.HistoryEntry h : des.getHistory()) {
                    hb.append(h.getTimestamp()).append(" • ").append(h.getRole())
                            .append(": ").append(h.getStudentName()).append(" (").append(h.getStudentId()).append(")")
                            .append(" — ").append(h.getNote()).append(" by ").append(h.getAssignedByFacultyName()).append("\n");
                }
            } else {
                hb.append("No designation history recorded for section ").append(sec).append(".");
            }
            historyArea.setText(hb.toString().trim());
        };
        secCombo.setOnAction(e -> syncSectionInfo.run());
        syncSectionInfo.run();

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));
        grid.addRow(0, new Label("Target Section:"), secCombo);
        grid.addRow(1, new Label("Assign Role:"), roleCombo);
        grid.add(currentSummaryLbl, 0, 2, 2, 1);
        grid.add(new Label("Designation Audit History:"), 0, 3, 2, 1);
        grid.add(historyArea, 0, 4, 2, 1);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> btn == saveBtn ? new String[] { secCombo.getValue(), roleCombo.getValue() } : null);
        dialog.showAndWait().ifPresent(choice -> {
            String sec = choice[0];
            String newRole = choice[1];
            SectionDesignation existing = fileManager.getSectionDesignation(sec);
            String existingHolderId = null;
            if (existing != null) {
                if (SectionDesignation.ROLE_CR.equals(newRole)) {
                    existingHolderId = existing.getCrStudentUserId();
                } else if (SectionDesignation.ROLE_CO_CR.equals(newRole)) {
                    existingHolderId = existing.getCoCrStudentUserId();
                }
            }
            if (existingHolderId != null && !existingHolderId.equals(target.getUserId())) {
                Student prevHolder = fileManager.findStudentById(existingHolderId);
                String prevName = prevHolder != null ? prevHolder.getName() + " (" + prevHolder.getStudentId() + ")" : existingHolderId;
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                LoginController.applyDialogStyle(confirm);
                confirm.setTitle("Replace Existing " + newRole);
                confirm.setHeaderText("Section " + sec + " already has a " + newRole);
                confirm.setContentText("Replace " + prevName + " with " + target.getName()
                        + " (" + target.getStudentId() + ") as " + newRole + " for section " + sec + "?");
                Optional<ButtonType> ans = confirm.showAndWait();
                if (ans.isEmpty() || ans.get() != ButtonType.OK) {
                    return;
                }
            }
            try {
                assignStudentDesignationDirect(sec, target, newRole);
                showAlert(Alert.AlertType.INFORMATION, "Designation Saved",
                        target.getName() + " is now set to " + newRole + " for section " + sec + ".");
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Designation Failed", ex.getMessage());
            }
        });
    }

    public SectionDesignation assignStudentDesignationDirect(String section, Student student, String targetRole) {
        if (currentFaculty == null) {
            throw new SecurityException("Faculty session not initialized.");
        }
        SectionDesignation updated = fileManager.assignSectionRole(
                currentFaculty.getUserId(), section, student.getUserId(), targetRole);
        cachedStudentsVersion = -1L;
        refreshFacultyStudentsTable();
        if (messagesViewController != null) {
            messagesViewController.refreshAll(false);
        }
        return updated;
    }

    // ============================================================
    //  4. QUIZZES (3 x 15), ASSIGNMENT (5), PRESENTATION (8)
    // ============================================================

    @FXML
    void onAssessCourseSelected(ActionEvent event) {
        if (suppressFilterListeners) return;
        String selected = assessCourseCombo.getValue();
        if (selected == null) return;
        selectedAssessCourseId = selected.split(" - ")[0].trim();
        selectedQuiz = null;
        selectedAssignment = null;
        selectedPresentation = null;
        refreshAssessmentsPanel();
    }

    private void refreshAssessmentsPanel() {
        if (selectedAssessCourseId == null || !isCourseAssignedToCurrentFaculty(selectedAssessCourseId)) {
            quizListTable.getItems().clear();
            assignmentListTable.getItems().clear();
            presentationListTable.getItems().clear();
            assessStudentMarksTable.getItems().clear();
            selectedAssessmentLabel.setText("No assigned course selected");
            return;
        }
        List<Quiz> quizzes = fileManager.getQuizzesForCourse(selectedAssessCourseId);
        List<Assignment> assignments = fileManager.getAssignmentsForCourse(selectedAssessCourseId);
        List<Presentation> presentations = fileManager.getPresentationsForCourse(selectedAssessCourseId);

        quizListTable.setItems(FXCollections.observableArrayList(quizzes));
        assignmentListTable.setItems(FXCollections.observableArrayList(assignments));
        presentationListTable.setItems(FXCollections.observableArrayList(presentations));

        if (selectedQuiz != null) {
            selectedQuiz = quizzes.stream().filter(q -> q.getQuizId().equals(selectedQuiz.getQuizId())).findFirst().orElse(null);
        }
        if (selectedAssignment != null) {
            selectedAssignment = assignments.stream().filter(a -> a.getAssignmentId().equals(selectedAssignment.getAssignmentId())).findFirst().orElse(null);
        }
        if (selectedPresentation != null) {
            selectedPresentation = presentations.stream().filter(p -> p.getPresentationId().equals(selectedPresentation.getPresentationId())).findFirst().orElse(null);
        }

        if (selectedQuiz == null && selectedAssignment == null && selectedPresentation == null) {
            if (!quizzes.isEmpty()) {
                selectedQuiz = quizzes.get(0);
                quizListTable.getSelectionModel().select(0);
            } else if (!assignments.isEmpty()) {
                selectedAssignment = assignments.get(0);
                assignmentListTable.getSelectionModel().select(0);
            } else if (!presentations.isEmpty()) {
                selectedPresentation = presentations.get(0);
                presentationListTable.getSelectionModel().select(0);
            }
        }
        refreshAssessmentMarksTable();
    }

    private void refreshAssessmentMarksTable() {
        if (selectedAssessCourseId == null) {
            assessStudentMarksTable.getItems().clear();
            return;
        }
        List<Student> enrolled = fileManager.getStudentsForCourse(selectedAssessCourseId);
        List<AssessStudentRow> rows = new ArrayList<>();

        if (selectedQuiz != null) {
            selectedAssessmentLabel.setText("Grading Quiz " + selectedQuiz.getQuizNumber() + ": "
                    + selectedQuiz.getTitle() + " (Max: " + selectedQuiz.getMaxMarks() + ")");
            for (Student s : enrolled) {
                Double m = selectedQuiz.getStudentMark(s.getUserId());
                rows.add(new AssessStudentRow(s.getUserId(), s.getStudentId(),
                        nonEmptyOrDash(s.getRegistrationNumber()), s.getName(),
                        m != null ? String.format("%.1f", m) : "Pending",
                        String.format("%.1f", selectedQuiz.getMaxMarks())));
            }
        } else if (selectedAssignment != null) {
            selectedAssessmentLabel.setText("Grading Assignment: " + selectedAssignment.getTitle()
                    + " (Max: " + selectedAssignment.getMaxMarks() + ")");
            for (Student s : enrolled) {
                Double m = selectedAssignment.getStudentMark(s.getUserId());
                rows.add(new AssessStudentRow(s.getUserId(), s.getStudentId(),
                        nonEmptyOrDash(s.getRegistrationNumber()), s.getName(),
                        m != null ? String.format("%.1f", m) : "Pending",
                        String.format("%.1f", selectedAssignment.getMaxMarks())));
            }
        } else if (selectedPresentation != null) {
            selectedAssessmentLabel.setText("Grading Presentation: " + selectedPresentation.getTitle()
                    + " (Max: " + selectedPresentation.getMaxMarks() + ")");
            for (Student s : enrolled) {
                Double m = selectedPresentation.getStudentMark(s.getUserId());
                rows.add(new AssessStudentRow(s.getUserId(), s.getStudentId(),
                        nonEmptyOrDash(s.getRegistrationNumber()), s.getName(),
                        m != null ? String.format("%.1f", m) : "Pending",
                        String.format("%.1f", selectedPresentation.getMaxMarks())));
            }
        } else {
            selectedAssessmentLabel.setText("Create or select a Quiz, Assignment, or Presentation on the left");
        }
        assessStudentMarksTable.setItems(FXCollections.observableArrayList(rows));
    }

    @FXML
    void addQuizAction(ActionEvent event) {
        if (selectedAssessCourseId == null || !isCourseAssignedToCurrentFaculty(selectedAssessCourseId)) return;
        showQuizDialog(null);
    }

    private void showQuizDialog(Quiz existing) {
        Dialog<Quiz> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing == null ? "Create & Publish Course Quiz" : "Edit Course Quiz");
        dialog.setHeaderText("Each course has 3 Quizzes (Quiz 1, Quiz 2, Quiz 3), max 15 marks each");

        ButtonType saveBtn = new ButtonType(existing == null ? "Save & Publish" : "Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        Course selectedCourse = fileManager.findCourseById(selectedAssessCourseId);
        Set<String> sections = fileManager.getAssignedSectionsForFacultyCourse(currentFaculty.getUserId(), selectedCourse);
        if (sections.isEmpty() && selectedCourse != null && selectedCourse.getCourseSection() != null) {
            sections.add(selectedCourse.getCourseSection());
        }

        GridPane grid = createFormGrid();
        ComboBox<Integer> slotCombo = new ComboBox<>(FXCollections.observableArrayList(1, 2, 3));
        slotCombo.setValue(existing != null ? existing.getQuizNumber() : 1);

        ComboBox<String> sectionCombo = new ComboBox<>(FXCollections.observableArrayList(sections));
        if (existing != null && existing.getSection() != null && !existing.getSection().trim().isEmpty()) {
            if (!sectionCombo.getItems().contains(existing.getSection())) {
                sectionCombo.getItems().add(existing.getSection());
            }
            sectionCombo.setValue(existing.getSection());
        } else if (!sections.isEmpty()) {
            sectionCombo.setValue(sections.iterator().next());
        }

        TextField semField = new TextField(existing != null && existing.getSemester() != null
                ? existing.getSemester() : "Current Semester");
        TextField titleField = new TextField(existing != null ? existing.getTitle() : "");
        titleField.setPromptText("e.g. Quiz 1 — OOP Fundamentals");
        TextField topicField = new TextField(existing != null ? nonEmpty(existing.getTopic()) : "");
        TextField maxField = new TextField(existing != null ? String.valueOf(existing.getMaxMarks()) : "15");

        LocalDate initialDate = LocalDate.now();
        if (existing != null && existing.getQuizDate() != null && !existing.getQuizDate().trim().isEmpty()) {
            try {
                initialDate = LocalDate.parse(existing.getQuizDate().trim());
            } catch (Exception ignored) {
            }
        }
        DatePicker datePicker = new DatePicker(initialDate);
        TextField timeField = new TextField(existing != null && existing.getQuizTime() != null
                ? existing.getQuizTime() : "10:00 AM");
        timeField.setPromptText("e.g. 10:00 AM");
        TextField deadlineField = new TextField(existing != null && existing.getDeadline() != null
                ? existing.getDeadline() : "");
        deadlineField.setPromptText("Optional deadline (e.g. 2026-12-15 11:59 PM)");
        CheckBox notifyCheck = new CheckBox("Publish & notify students in selected section");
        notifyCheck.setSelected(existing == null);

        grid.add(new Label("Quiz Slot (1-3) *:"), 0, 0); grid.add(slotCombo, 1, 0);
        grid.add(new Label("Target Section *:"), 0, 1);  grid.add(sectionCombo, 1, 1);
        grid.add(new Label("Semester:"), 0, 2);          grid.add(semField, 1, 2);
        grid.add(new Label("Title *:"), 0, 3);           grid.add(titleField, 1, 3);
        grid.add(new Label("Topic:"), 0, 4);             grid.add(topicField, 1, 4);
        grid.add(new Label("Max Marks (15) *:"), 0, 5);  grid.add(maxField, 1, 5);
        grid.add(new Label("Quiz Date *:"), 0, 6);       grid.add(datePicker, 1, 6);
        grid.add(new Label("Quiz Time *:"), 0, 7);       grid.add(timeField, 1, 7);
        grid.add(new Label("Deadline (Opt):"), 0, 8);    grid.add(deadlineField, 1, 8);
        grid.add(notifyCheck, 1, 9);
        dialog.getDialogPane().setContent(grid);

        final Quiz[] savedResult = {null};
        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            if (titleField.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Quiz title is required.");
                ev.consume();
                return;
            }
            double max;
            try {
                max = Double.parseDouble(maxField.getText().trim());
                if (max <= 0 || max > ExamResult.MAX_QUIZ) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Quiz max marks must be between 1 and 15.");
                ev.consume();
                return;
            }
            try {
                savedResult[0] = fileManager.submitQuizWithNotification(
                        currentFaculty.getUserId(),
                        selectedAssessCourseId,
                        sectionCombo.getValue(),
                        semField.getText(),
                        slotCombo.getValue(),
                        titleField.getText(),
                        topicField.getText(),
                        max,
                        datePicker.getValue(),
                        timeField.getText(),
                        deadlineField.getText(),
                        "",
                        notifyCheck.isSelected(),
                        existing
                );
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Quiz Publish Error", ex.getMessage());
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn ? savedResult[0] : null);
        dialog.showAndWait().ifPresent(q -> {
            selectedQuiz = q;
            selectedAssignment = null;
            selectedPresentation = null;
            refreshAssessmentsPanel();
            refreshNotificationAndTicketBadges();
            if (messagesViewController != null) messagesViewController.refreshAll(false);

            if (notifyCheck.isSelected()) {
                if (AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION.equals(q.getPublicationStatus())) {
                    showAlert(Alert.AlertType.INFORMATION, "CR Room Confirmation Required",
                            "Selected date is not a regular class slot in the uploaded routine.\n"
                                    + "Room verification request (" + q.getSchedulingRequestId() + ") sent privately to the Section CR.\n"
                                    + "Students will receive Inbox notifications once CR confirms a classroom.");
                } else {
                    int notifiedCount = fileManager.getStudentsForCourseAndSection(selectedAssessCourseId, q.getSection()).size();
                    showAlert(Alert.AlertType.INFORMATION, "Quiz Published & Notified",
                            "\"" + q.getTitle() + "\" saved cleanly.\n"
                                    + notifiedCount + " student(s) in section " + nonEmpty(q.getSection())
                                    + " received Quiz notifications in their Inbox.");
                }
            }
        });
    }

    @FXML
    void addAssignmentAction(ActionEvent event) {
        if (selectedAssessCourseId == null || !isCourseAssignedToCurrentFaculty(selectedAssessCourseId)) return;
        showAssignmentDialog(null);
    }

    private void showAssignmentDialog(Assignment existing) {
        Dialog<Assignment> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing == null ? "Create & Publish Assignment" : "Edit Assignment");
        dialog.setHeaderText("Course Assignment (Max 5 Marks)");

        ButtonType saveBtn = new ButtonType(existing == null ? "Save & Publish" : "Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        Course selectedCourse = fileManager.findCourseById(selectedAssessCourseId);
        Set<String> sections = fileManager.getAssignedSectionsForFacultyCourse(currentFaculty.getUserId(), selectedCourse);
        if (sections.isEmpty() && selectedCourse != null && selectedCourse.getCourseSection() != null) {
            sections.add(selectedCourse.getCourseSection());
        }

        GridPane grid = createFormGrid();
        ComboBox<String> sectionCombo = new ComboBox<>(FXCollections.observableArrayList(sections));
        if (existing != null && existing.getSection() != null && !existing.getSection().trim().isEmpty()) {
            if (!sectionCombo.getItems().contains(existing.getSection())) {
                sectionCombo.getItems().add(existing.getSection());
            }
            sectionCombo.setValue(existing.getSection());
        } else if (!sections.isEmpty()) {
            sectionCombo.setValue(sections.iterator().next());
        }

        TextField semField = new TextField(existing != null && existing.getSemester() != null
                ? existing.getSemester() : "Current Semester");
        TextField titleField = new TextField(existing != null ? existing.getTitle() : "");
        titleField.setPromptText("e.g. Assignment 1 — Design Patterns");
        TextArea descField = new TextArea(existing != null ? nonEmpty(existing.getDescription()) : "");
        descField.setPromptText("Instructions / guidelines for students...");
        descField.setPrefRowCount(3);
        descField.setWrapText(true);
        TextField maxField = new TextField(existing != null ? String.valueOf(existing.getMaxMarks()) : "5");

        LocalDate initialDue = LocalDate.now().plusDays(7);
        if (existing != null && existing.getDueDate() != null && !existing.getDueDate().trim().isEmpty()) {
            try {
                initialDue = LocalDate.parse(existing.getDueDate().trim());
            } catch (Exception ignored) {
            }
        }
        DatePicker duePicker = new DatePicker(initialDue);
        TextField dueTimeField = new TextField(existing != null && existing.getDueTime() != null
                ? existing.getDueTime() : "11:59 PM");
        dueTimeField.setPromptText("e.g. 11:59 PM");
        CheckBox notifyCheck = new CheckBox("Publish & notify students in selected section");
        notifyCheck.setSelected(existing == null);

        grid.add(new Label("Target Section *:"), 0, 0);   grid.add(sectionCombo, 1, 0);
        grid.add(new Label("Semester:"), 0, 1);           grid.add(semField, 1, 1);
        grid.add(new Label("Title *:"), 0, 2);            grid.add(titleField, 1, 2);
        grid.add(new Label("Instructions:"), 0, 3);       grid.add(descField, 1, 3);
        grid.add(new Label("Max Marks (5) *:"), 0, 4);    grid.add(maxField, 1, 4);
        grid.add(new Label("Due Date *:"), 0, 5);         grid.add(duePicker, 1, 5);
        grid.add(new Label("Submission Time *:"), 0, 6);  grid.add(dueTimeField, 1, 6);
        grid.add(notifyCheck, 1, 7);
        dialog.getDialogPane().setContent(grid);

        final Assignment[] savedResult = {null};
        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            if (titleField.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Assignment title is required.");
                ev.consume();
                return;
            }
            double max;
            try {
                max = Double.parseDouble(maxField.getText().trim());
                if (max <= 0 || max > ExamResult.MAX_ASSIGNMENT) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Assignment max marks must be between 1 and 5.");
                ev.consume();
                return;
            }
            try {
                savedResult[0] = fileManager.submitAssignmentWithNotification(
                        currentFaculty.getUserId(),
                        selectedAssessCourseId,
                        sectionCombo.getValue(),
                        semField.getText(),
                        titleField.getText(),
                        descField.getText(),
                        max,
                        duePicker.getValue(),
                        dueTimeField.getText(),
                        notifyCheck.isSelected(),
                        existing
                );
            } catch (Exception ex) {
                showAlert(Alert.AlertType.ERROR, "Assignment Publish Error", ex.getMessage());
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn ? savedResult[0] : null);
        dialog.showAndWait().ifPresent(a -> {
            selectedAssignment = a;
            selectedQuiz = null;
            selectedPresentation = null;
            refreshAssessmentsPanel();
            refreshNotificationAndTicketBadges();
            if (messagesViewController != null) messagesViewController.refreshAll(false);

            if (notifyCheck.isSelected()) {
                int notifiedCount = fileManager.getStudentsForCourseAndSection(selectedAssessCourseId, a.getSection()).size();
                showAlert(Alert.AlertType.INFORMATION, "Assignment Published & Notified",
                        "\"" + a.getTitle() + "\" saved cleanly.\n"
                                + notifiedCount + " student(s) in section " + nonEmpty(a.getSection())
                                + " received Assignment notifications in their Inbox.");
            }
        });
    }

    @FXML
    void addPresentationAction(ActionEvent event) {
        if (selectedAssessCourseId == null || !isCourseAssignedToCurrentFaculty(selectedAssessCourseId)) return;
        showPresentationDialog(null);
    }

    private void showPresentationDialog(Presentation existing) {
        Dialog<Presentation> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle(existing == null ? "Create Presentation" : "Edit Presentation");
        dialog.setHeaderText("Course Presentation Assessment (Max 8 Marks)");

        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = createFormGrid();
        TextField titleField = new TextField(existing != null ? existing.getTitle() : "");
        titleField.setPromptText("e.g. Project Presentation");
        TextField topicField = new TextField(existing != null ? nonEmpty(existing.getTopic()) : "");
        TextField maxField = new TextField(existing != null ? String.valueOf(existing.getMaxMarks()) : "8");
        TextField dateField = new TextField(existing != null ? nonEmpty(existing.getPresentationDate()) : LocalDate.now().plusDays(10).toString());

        grid.add(new Label("Title *:"), 0, 0);          grid.add(titleField, 1, 0);
        grid.add(new Label("Topic:"), 0, 1);            grid.add(topicField, 1, 1);
        grid.add(new Label("Max Marks (8) *:"), 0, 2);  grid.add(maxField, 1, 2);
        grid.add(new Label("Date:"), 0, 3);             grid.add(dateField, 1, 3);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            if (titleField.getText().trim().isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Presentation title is required.");
                ev.consume();
                return;
            }
            try {
                double max = Double.parseDouble(maxField.getText().trim());
                if (max <= 0 || max > ExamResult.MAX_PRESENTATION) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Presentation max marks must be between 1 and 8.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveBtn) return null;
            double max = Double.parseDouble(maxField.getText().trim());
            if (existing == null) {
                return new Presentation("PRS-" + System.currentTimeMillis(), selectedAssessCourseId,
                        titleField.getText().trim(), topicField.getText().trim(), max,
                        dateField.getText().trim(), currentFaculty.getUserId());
            } else {
                existing.setTitle(titleField.getText().trim());
                existing.setTopic(topicField.getText().trim());
                existing.setMaxMarks(max);
                existing.setPresentationDate(dateField.getText().trim());
                return existing;
            }
        });

        dialog.showAndWait().ifPresent(p -> {
            if (existing == null) fileManager.addPresentation(p); else fileManager.updatePresentation(p);
            selectedPresentation = p;
            selectedQuiz = null;
            selectedAssignment = null;
            refreshAssessmentsPanel();
        });
    }

    private void setupQuizListActions() {
        qActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit quiz settings");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Del"), "Delete quiz");
            private final HBox pane = new HBox(4, editBtn, delBtn);
            {
                editBtn.getStyleClass().add("tbl-btn-edit");
                delBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.setOnAction(e -> showQuizDialog(getTableView().getItems().get(getIndex())));
                delBtn.setOnAction(e -> {
                    Quiz q = getTableView().getItems().get(getIndex());
                    Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Delete quiz '" + q.getTitle() + "'?", ButtonType.YES, ButtonType.NO);
                    LoginController.applyDialogStyle(c);
                    c.showAndWait().ifPresent(b -> {
                        if (b == ButtonType.YES) {
                            fileManager.deleteQuiz(q.getQuizId());
                            if (selectedQuiz != null && selectedQuiz.getQuizId().equals(q.getQuizId())) selectedQuiz = null;
                            refreshAssessmentsPanel();
                        }
                    });
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    private void setupAssignmentListActions() {
        aActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit quiz settings");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Del"), "Delete quiz");
            private final HBox pane = new HBox(4, editBtn, delBtn);
            {
                editBtn.getStyleClass().add("tbl-btn-edit");
                delBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.setOnAction(e -> showAssignmentDialog(getTableView().getItems().get(getIndex())));
                delBtn.setOnAction(e -> {
                    Assignment a = getTableView().getItems().get(getIndex());
                    Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Delete assignment '" + a.getTitle() + "'?", ButtonType.YES, ButtonType.NO);
                    LoginController.applyDialogStyle(c);
                    c.showAndWait().ifPresent(b -> {
                        if (b == ButtonType.YES) {
                            fileManager.deleteAssignment(a.getAssignmentId());
                            if (selectedAssignment != null && selectedAssignment.getAssignmentId().equals(a.getAssignmentId())) selectedAssignment = null;
                            refreshAssessmentsPanel();
                        }
                    });
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    private void setupPresentationListActions() {
        pActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit quiz settings");
            private final Button delBtn = UiComponentHelper.withTooltip(new Button("Del"), "Delete quiz");
            private final HBox pane = new HBox(4, editBtn, delBtn);
            {
                editBtn.getStyleClass().add("tbl-btn-edit");
                delBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.setOnAction(e -> showPresentationDialog(getTableView().getItems().get(getIndex())));
                delBtn.setOnAction(e -> {
                    Presentation p = getTableView().getItems().get(getIndex());
                    Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Delete presentation '" + p.getTitle() + "'?", ButtonType.YES, ButtonType.NO);
                    LoginController.applyDialogStyle(c);
                    c.showAndWait().ifPresent(b -> {
                        if (b == ButtonType.YES) {
                            fileManager.deletePresentation(p.getPresentationId());
                            if (selectedPresentation != null && selectedPresentation.getPresentationId().equals(p.getPresentationId())) selectedPresentation = null;
                            refreshAssessmentsPanel();
                        }
                    });
                });
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    private void setupAssessmentMarksActions() {
        amActionCol.setCellFactory(col -> new TableCell<>() {
            private final Button gradeBtn = new Button("Enter Mark");
            {
                gradeBtn.getStyleClass().add("tbl-btn-view");
                UiComponentHelper.withTooltip(gradeBtn, "Enter or update assessment mark for this student");
                gradeBtn.setOnAction(e -> enterIndividualAssessmentMark(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) setGraphic(null);
                else {
                    AssessStudentRow row = getTableView().getItems().get(getIndex());
                    gradeBtn.setText("Pending".equals(row.obtainedDisplay) ? "Enter Mark" : "Update");
                    setGraphic(gradeBtn);
                }
            }
        });
    }

    private void enterIndividualAssessmentMark(AssessStudentRow row) {
        if (!isCourseAssignedToCurrentFaculty(selectedAssessCourseId)) return;
        double max = selectedQuiz != null ? selectedQuiz.getMaxMarks()
                : (selectedAssignment != null ? selectedAssignment.getMaxMarks() : selectedPresentation.getMaxMarks());
        String title = selectedQuiz != null ? selectedQuiz.getTitle()
                : (selectedAssignment != null ? selectedAssignment.getTitle() : selectedPresentation.getTitle());

        TextInputDialog dialog = new TextInputDialog("Pending".equals(row.obtainedDisplay) ? "" : row.obtainedDisplay);
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Grade " + title);
        dialog.setHeaderText(row.studentName + " (" + row.studentId + ")");
        dialog.setContentText(String.format("Marks (0 - %.1f):", max));

        dialog.showAndWait().ifPresent(val -> {
            try {
                double m = Double.parseDouble(val.trim());
                if (m < 0 || m > max) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", "Marks must be between 0 and " + max + ".");
                    return;
                }
                if (selectedQuiz != null) fileManager.saveQuizMark(selectedQuiz.getQuizId(), row.studentUserId, m);
                else if (selectedAssignment != null) fileManager.saveAssignmentMark(selectedAssignment.getAssignmentId(), row.studentUserId, m);
                else if (selectedPresentation != null) fileManager.savePresentationMark(selectedPresentation.getPresentationId(), row.studentUserId, m);
                refreshAssessmentsPanel();
            } catch (NumberFormatException ex) {
                showAlert(Alert.AlertType.ERROR, "Invalid Input", "Please enter a valid number.");
            }
        });
    }

    // ============================================================
    //  5. ENTER MARKS (ALL 7 COMPONENTS -> TOTAL / 93 -> UGC GRADE)
    // ============================================================

    @FXML
    void onMarksCourseSelected(ActionEvent event) {
        if (suppressFilterListeners) return;
        String selected = marksCourseCombo.getValue();
        if (selected == null) return;
        selectedMarksCourseId = selected.split(" - ")[0].trim();
        refreshMarksTable(marksSearchField.getText());
    }

    @FXML void searchMarksStudents(ActionEvent event) { refreshMarksTable(marksSearchField.getText()); }
    @FXML void clearMarksSearch(ActionEvent event) {
        setFieldSafely(marksSearchField, "");
        refreshMarksTable(null);
    }

    private void refreshMarksTable(String keyword) {
        if (selectedMarksCourseId == null || !isCourseAssignedToCurrentFaculty(selectedMarksCourseId)) {
            UiComponentHelper.configureTablePagination(marksPagination, marksCountLabel, marksTable, List.of(), STUDENT_PAGE_SIZE);
            return;
        }
        long ver = FileManager.getDataVersion();
        if (cachedMarksEnrolled == null || cachedMarksVersion != ver
                || !Objects.equals(cachedMarksCourseId, selectedMarksCourseId)) {
            cachedMarksEnrolled = fileManager.getStudentsForCourse(selectedMarksCourseId);
            cachedMarksCourseId = selectedMarksCourseId;
            cachedMarksVersion = ver;
        }
        applyMarksFilter(keyword, cachedMarksEnrolled);
    }

    private void applyMarksFilter(String keyword, List<Student> source) {
        List<Student> enrolled = new ArrayList<>(source != null ? source : List.of());
        if (keyword != null && !keyword.trim().isEmpty()) {
            enrolled.removeIf(s -> !s.matchesSearch(keyword.trim()));
        }
        UiComponentHelper.configureTablePagination(marksPagination, marksCountLabel, marksTable, enrolled, STUDENT_PAGE_SIZE);
    }

    private void enterComponentMarksDialog(Student student) {
        if (!isCourseAssignedToCurrentFaculty(selectedMarksCourseId)) {
            showAlert(Alert.AlertType.ERROR, "Access Denied", "You can only enter marks for your assigned courses.");
            return;
        }
        Course course = fileManager.findCourseById(selectedMarksCourseId);
        ExamResult er = fileManager.getOrCreateExamResult(student.getUserId(), selectedMarksCourseId);

        Dialog<ExamResult> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Enter Course Assessment Marks");
        dialog.setHeaderText(student.getName() + " (" + student.getStudentId() + ")\n"
                + "Course: " + (course != null ? course.getCourseCode() + " [" + course.getCourseSection() + "] — " + course.getCourseName() : selectedMarksCourseId));

        ButtonType saveBtn = new ButtonType("Save Marks", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = createFormGrid();
        TextField q1Field = new TextField(fmtField(er.getQuiz1Marks())); q1Field.setPromptText("0 - 15 (blank = Pending)");
        TextField q2Field = new TextField(fmtField(er.getQuiz2Marks())); q2Field.setPromptText("0 - 15 (blank = Pending)");
        TextField q3Field = new TextField(fmtField(er.getQuiz3Marks())); q3Field.setPromptText("0 - 15 (blank = Pending)");
        TextField assignField = new TextField(fmtField(er.getAssignmentMarks())); assignField.setPromptText("0 - 5 (blank = Pending)");
        TextField presField = new TextField(fmtField(er.getPresentationMarks())); presField.setPromptText("0 - 8 (blank = Pending)");
        TextField midField = new TextField(fmtField(er.getMidtermMarks())); midField.setPromptText("0 - 25 (blank = Pending)");
        TextField finalField = new TextField(fmtField(er.getFinalExamMarks())); finalField.setPromptText("0 - 40 (blank = Pending)");

        grid.add(new Label("Quiz 1 (Max 15):"), 0, 0);       grid.add(q1Field, 1, 0);
        grid.add(new Label("Quiz 2 (Max 15):"), 0, 1);       grid.add(q2Field, 1, 1);
        grid.add(new Label("Quiz 3 (Max 15):"), 0, 2);       grid.add(q3Field, 1, 2);
        grid.add(new Label("Assignment (Max 5):"), 0, 3);    grid.add(assignField, 1, 3);
        grid.add(new Label("Presentation (Max 8):"), 0, 4);  grid.add(presField, 1, 4);
        grid.add(new Label("Midterm (Max 25):"), 0, 5);      grid.add(midField, 1, 5);
        grid.add(new Label("Final Exam (Max 40):"), 0, 6);   grid.add(finalField, 1, 6);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                validateNullableMark(q1Field.getText(), ExamResult.MAX_QUIZ, "Quiz 1");
                validateNullableMark(q2Field.getText(), ExamResult.MAX_QUIZ, "Quiz 2");
                validateNullableMark(q3Field.getText(), ExamResult.MAX_QUIZ, "Quiz 3");
                validateNullableMark(assignField.getText(), ExamResult.MAX_ASSIGNMENT, "Assignment");
                validateNullableMark(presField.getText(), ExamResult.MAX_PRESENTATION, "Presentation");
                validateNullableMark(midField.getText(), ExamResult.MAX_MIDTERM, "Midterm");
                validateNullableMark(finalField.getText(), ExamResult.MAX_FINAL, "Final Exam");
            } catch (IllegalArgumentException ex) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", ex.getMessage());
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn != saveBtn) return null;
            er.setQuiz1Marks(parseNullableMark(q1Field.getText()));
            er.setQuiz2Marks(parseNullableMark(q2Field.getText()));
            er.setQuiz3Marks(parseNullableMark(q3Field.getText()));
            er.setAssignmentMarks(parseNullableMark(assignField.getText()));
            er.setPresentationMarks(parseNullableMark(presField.getText()));
            er.setMidtermMarks(parseNullableMark(midField.getText()));
            er.setFinalExamMarks(parseNullableMark(finalField.getText()));
            return er;
        });

        dialog.showAndWait().ifPresent(updated -> {
            fileManager.saveExamResult(updated);
            String msg;
            if (updated.isFinalized()) {
                msg = String.format("Finalized marks for %s:\nQuiz Avg: %.2f/15 | Total: %.2f/93 | Percentage: %.2f%% | Grade: %s (GP %.2f)",
                        student.getName(), updated.getQuizAverage(), updated.getTotalMarks(),
                        updated.getPercentage(), updated.getLetterGrade(), updated.getGradePoint());
            } else {
                msg = "Saved partial marks for " + student.getName() + ". Remaining unentered assessments remain Pending.";
            }
            showAlert(Alert.AlertType.INFORMATION, "Marks Saved", msg);
            refreshMarksTable(marksSearchField.getText());
        });
    }

    private String fmtField(Double v) { return v != null ? String.format("%.2f", v).replaceAll("\\.?0+$", "") : ""; }

    private void validateNullableMark(String text, double max, String label) {
        String trimmed = text != null ? text.trim() : "";
        if (trimmed.isEmpty()) return;
        double val;
        try {
            val = Double.parseDouble(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " marks must be a valid number.");
        }
        if (!ExamResult.isValidComponentMark(val, max)) {
            throw new IllegalArgumentException(label + " marks must be between 0 and " + (int) max + ".");
        }
    }

    private Double parseNullableMark(String text) {
        String trimmed = text != null ? text.trim() : "";
        return trimmed.isEmpty() ? null : Double.parseDouble(trimmed);
    }

    private void setupMarksActions() {
        mActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button btn = UiComponentHelper.withTooltip(new Button("Enter / Edit"), "Enter or update assessment marks for this student");
            {
                btn.getStyleClass().add("tbl-btn-edit");
                btn.setOnAction(e -> enterComponentMarksDialog(getTableView().getItems().get(getIndex())));
            }
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : btn);
            }
        });
    }

    // ============================================================
    //  6. ATTENDANCE MANAGEMENT (DATED SESSIONS + HISTORY)
    // ============================================================

    @FXML
    void onAttCourseSelected(ActionEvent event) {
        if (suppressFilterListeners) return;
        String selected = attCourseCombo.getValue();
        if (selected == null) return;
        selectedAttCourseId = selected.split(" - ")[0].trim();
        refreshAttendanceTable();
    }

    private String getSelectedAttDate() {
        LocalDate d = attDatePicker.getValue();
        return d != null ? d.toString() : LocalDate.now().toString();
    }

    @FXML
    void markAllPresentAction(ActionEvent event) {
        batchMarkAttendance(true);
    }

    @FXML
    void markAllAbsentAction(ActionEvent event) {
        batchMarkAttendance(false);
    }

    private void batchMarkAttendance(boolean present) {
        if (selectedAttCourseId == null || !isCourseAssignedToCurrentFaculty(selectedAttCourseId)) return;
        String date = getSelectedAttDate();
        List<Student> enrolled = fileManager.getStudentsForCourse(selectedAttCourseId);
        if (enrolled.isEmpty()) return;

        String label = present ? "Present" : "Absent";
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Mark all " + enrolled.size() + " enrolled student(s) as " + label + " on " + date + "?",
                ButtonType.YES, ButtonType.NO);
        LoginController.applyDialogStyle(confirm);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                for (Student s : enrolled) {
                    fileManager.recordAttendanceSession(s.getUserId(), selectedAttCourseId, date, present);
                }
                refreshAttendanceTable();
                showAlert(Alert.AlertType.INFORMATION, "Attendance Saved",
                        "Recorded " + label + " on " + date + " for " + enrolled.size() + " student(s).");
            }
        });
    }

    private void refreshAttendanceTable() {
        if (selectedAttCourseId == null || !isCourseAssignedToCurrentFaculty(selectedAttCourseId)) {
            UiComponentHelper.configureTablePagination(attPagination, attCountLabel, attendanceTable, List.of(), STUDENT_PAGE_SIZE);
            return;
        }
        long ver = FileManager.getDataVersion();
        if (cachedAttEnrolled == null || cachedAttVersion != ver
                || !Objects.equals(cachedAttCourseId, selectedAttCourseId)) {
            cachedAttEnrolled = fileManager.getStudentsForCourse(selectedAttCourseId);
            cachedAttCourseId = selectedAttCourseId;
            cachedAttVersion = ver;
        }
        applyAttendanceFilter(cachedAttEnrolled);
    }

    private void applyAttendanceFilter(List<Student> source) {
        String keyword = attSearchField.getText() != null ? attSearchField.getText().trim() : "";
        List<Student> enrolled = new ArrayList<>(source != null ? source : List.of());
        if (!keyword.isEmpty()) enrolled.removeIf(s -> !s.matchesSearch(keyword));
        UiComponentHelper.configureTablePagination(attPagination, attCountLabel, attendanceTable, enrolled, STUDENT_PAGE_SIZE);
    }

    private void editAttendanceDialog(Student student) {
        if (!isCourseAssignedToCurrentFaculty(selectedAttCourseId)) return;
        Attendance att = fileManager.getOrCreateAttendance(student.getUserId(), selectedAttCourseId);

        Dialog<int[]> dialog = new Dialog<>();
        LoginController.applyDialogStyle(dialog);
        dialog.setTitle("Edit Attendance Counts");
        dialog.setHeaderText(student.getName() + " (" + student.getStudentId() + ")");

        ButtonType saveBtn = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = createFormGrid();
        TextField totalField = new TextField(String.valueOf(att.getTotalClasses()));
        TextField attendedField = new TextField(String.valueOf(att.getClassesAttended()));
        grid.add(new Label("Total Classes *:"), 0, 0);     grid.add(totalField, 1, 0);
        grid.add(new Label("Attended Classes *:"), 0, 1);  grid.add(attendedField, 1, 1);
        dialog.getDialogPane().setContent(grid);

        Button saveNode = (Button) dialog.getDialogPane().lookupButton(saveBtn);
        saveNode.getStyleClass().add("btn-primary");
        saveNode.addEventFilter(ActionEvent.ACTION, ev -> {
            try {
                int tot = Integer.parseInt(totalField.getText().trim());
                int attCnt = Integer.parseInt(attendedField.getText().trim());
                if (tot < 0 || attCnt < 0 || attCnt > tot) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", "Attended Classes must be between 0 and Total Classes.");
                    ev.consume();
                }
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Please enter valid whole numbers.");
                ev.consume();
            }
        });

        dialog.setResultConverter(btn -> btn == saveBtn
                ? new int[]{Integer.parseInt(totalField.getText().trim()), Integer.parseInt(attendedField.getText().trim())}
                : null);

        dialog.showAndWait().ifPresent(counts -> {
            fileManager.updateAttendanceCounts(student.getUserId(), selectedAttCourseId, counts[0], counts[1]);
            refreshAttendanceTable();
        });
    }

    private void viewAttendanceHistory(Student student) {
        if (student == null || selectedAttCourseId == null) return;
        Course course = fileManager.findCourseById(selectedAttCourseId);
        navigateTo(NavigationManager.NavigationEntry.of(
                "ATTENDANCE_HISTORY:" + selectedAttCourseId + ":" + student.getUserId(),
                "Attendance History — " + student.getStudentId(),
                student.getName() + " • " + (course != null ? course.getCourseCode() + " [" + course.getCourseSection() + "]" : "Course") + " dated sessions",
                student,
                FileManager.getDataVersion()), false);
    }

    private void setupAttendanceActions() {
        atActionsCol.setCellFactory(col -> new TableCell<>() {
            private final Button presentBtn = UiComponentHelper.withTooltip(new Button("Present"), "Mark student Present for selected date");
            private final Button absentBtn = UiComponentHelper.withTooltip(new Button("Absent"), "Mark student Absent for selected date");
            private final Button editBtn = UiComponentHelper.withTooltip(new Button("Edit"), "Edit total and attended class counts");
            private final Button histBtn = UiComponentHelper.withTooltip(new Button("History"), "Inspect dated attendance history table");
            private final HBox pane = new HBox(4, presentBtn, absentBtn, editBtn, histBtn);

            {
                presentBtn.getStyleClass().add("tbl-btn-view");
                absentBtn.getStyleClass().add("tbl-btn-delete");
                editBtn.getStyleClass().add("tbl-btn-edit");
                histBtn.getStyleClass().add("tbl-btn-assign");

                presentBtn.setOnAction(e -> {
                    Student s = getTableView().getItems().get(getIndex());
                    fileManager.recordAttendanceSession(s.getUserId(), selectedAttCourseId, getSelectedAttDate(), true);
                    refreshAttendanceTable();
                });
                absentBtn.setOnAction(e -> {
                    Student s = getTableView().getItems().get(getIndex());
                    fileManager.recordAttendanceSession(s.getUserId(), selectedAttCourseId, getSelectedAttDate(), false);
                    refreshAttendanceTable();
                });
                editBtn.setOnAction(e -> editAttendanceDialog(getTableView().getItems().get(getIndex())));
                histBtn.setOnAction(e -> viewAttendanceHistory(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    // ============================================================
    //  7. RESULTS VIEW
    // ============================================================

    @FXML
    void onResultsCourseSelected(ActionEvent event) {
        if (suppressFilterListeners) return;
        String selected = resultsCourseCombo.getValue();
        if (selected == null) return;
        selectedResultsCourseId = selected.split(" - ")[0].trim();
        refreshResultsTable();
    }

    private void refreshResultsTable() {
        if (selectedResultsCourseId == null || !isCourseAssignedToCurrentFaculty(selectedResultsCourseId)) {
            UiComponentHelper.configureTablePagination(resultsPagination, resultsCountLabel, resultsTable, List.of(), STUDENT_PAGE_SIZE);
            resultsCourseStatsLabel.setText("No assigned course selected");
            return;
        }
        long ver = FileManager.getDataVersion();
        if (cachedResultsEnrolled == null || cachedResultsVersion != ver
                || !Objects.equals(cachedResultsCourseId, selectedResultsCourseId)) {
            List<Student> enrolled = fileManager.getStudentsForCourse(selectedResultsCourseId);

            int finalized = 0;
            int passed = 0;
            double pctSum = 0.0;
            for (Student s : enrolled) {
                ExamResult er = fileManager.getExamResult(s.getUserId(), selectedResultsCourseId);
                if (er != null && er.isFinalized()) {
                    finalized++;
                    double pct = er.getPercentage();
                    pctSum += pct;
                    if (pct >= 40.0) passed++;
                }
            }
            String avgStr = finalized > 0 ? String.format("%.2f%%", pctSum / finalized) : "N/A";
            cachedResultsStatsText = String.format("Enrolled: %d  •  Finalized: %d  •  Passed (>=40%%): %d  •  Class Avg: %s",
                    enrolled.size(), finalized, passed, avgStr);
            cachedResultsEnrolled = enrolled;
            cachedResultsCourseId = selectedResultsCourseId;
            cachedResultsVersion = ver;
        }
        resultsCourseStatsLabel.setText(cachedResultsStatsText);
        applyResultsFilter(cachedResultsEnrolled);
    }

    private void applyResultsFilter(List<Student> source) {
        List<Student> enrolled = new ArrayList<>(source != null ? source : List.of());
        String kw = (resultsSearchField != null && resultsSearchField.getText() != null)
                ? resultsSearchField.getText().trim() : "";
        if (!kw.isEmpty()) {
            enrolled.removeIf(s -> !s.matchesSearch(kw));
        }
        UiComponentHelper.configureTablePagination(resultsPagination, resultsCountLabel, resultsTable, enrolled, STUDENT_PAGE_SIZE);
    }

    // ============================================================
    //  FORMATTING HELPERS & ROW MODELS
    // ============================================================

    private String formatComp(Student student, String courseId, String key) {
        if (courseId == null) return "-";
        ExamResult er = fileManager.getExamResult(student.getUserId(), courseId);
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

    private GridPane createFormGrid() {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(18));
        ColumnConstraints c1 = new ColumnConstraints(145);
        ColumnConstraints c2 = new ColumnConstraints(260);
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

    private static class FacultyStudentEntry {
        final String courseId;
        final Student student;
        final FacultyStudentRow row;
        FacultyStudentEntry(String courseId, Student student, FacultyStudentRow row) {
            this.courseId = courseId;
            this.student = student;
            this.row = row;
        }
    }

    public static class FacultyStudentRow {
        final Student student;
        final String courseSection, courseDisplay, resultDisplay, resultTone, attDisplay, attTone;
        FacultyStudentRow(Student student, String courseSection, String courseDisplay, String resultDisplay,
                          String resultTone, String attDisplay, String attTone) {
            this.student = student;
            this.courseSection = courseSection;
            this.courseDisplay = courseDisplay;
            this.resultDisplay = resultDisplay;
            this.resultTone = resultTone;
            this.attDisplay = attDisplay;
            this.attTone = attTone;
        }
    }

    public static class AssessStudentRow {
        final String studentUserId, studentId, regNumber, studentName, obtainedDisplay, maxDisplay;
        AssessStudentRow(String studentUserId, String studentId, String regNumber,
                         String studentName, String obtainedDisplay, String maxDisplay) {
            this.studentUserId = studentUserId; this.studentId = studentId;
            this.regNumber = regNumber; this.studentName = studentName;
            this.obtainedDisplay = obtainedDisplay; this.maxDisplay = maxDisplay;
        }
    }
}
