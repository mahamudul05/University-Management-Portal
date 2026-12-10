package com.diu.portal.repository;

import com.diu.portal.config.AppConfig;
import com.diu.portal.model.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * FileManager — central persistence and domain repository using Java Object Serialization.
 * Uses immutable internal IDs (userId, courseId) for all relationships so editing
 * student/faculty names, IDs, or sections never breaks enrollments, marks, or attendance.
 */
public class FileManager {

    private static final String STUDENTS_FILE = "students.dat";
    private static final String FACULTY_FILE = "faculty.dat";
    private static final String COURSES_FILE = "courses.dat";
    private static final String USERS_FILE = "users.dat";
    private static final String ENROLLMENTS_FILE = "enrollments.dat";
    private static final String ASSIGNMENTS_FILE = "assignments.dat";
    private static final String QUIZZES_FILE = "quizzes.dat";
    private static final String PRESENTATIONS_FILE = "presentations.dat";
    private static final String RESULTS_FILE = "results.dat";
    private static final String ATTENDANCE_FILE = "attendance.dat";
    private static final String MESSAGES_FILE = "messages.dat";
    private static final String ROUTINES_FILE = "routines.dat";
    private static final String ROUTINE_SLOTS_FILE = "routine_slots.dat";
    private static final String MASTER_ROUTINES_FILE = "master_routines.dat";
    private static final String MASTER_ENTRIES_FILE = "master_routine_entries.dat";
    private static final String SECTION_ROUTINES_FILE = "section_routines.dat";
    private static final String ROUTINES_UPLOAD_DIR = "routines_files";
    private static final String DESIGNATIONS_FILE = "section_designations.dat";
    private static final String SCHEDULING_REQUESTS_FILE = "scheduling_requests.dat";
    private static final String ANNOUNCEMENTS_FILE = "announcements.dat";
    private static final String NOTIFICATIONS_FILE = "notifications.dat";
    private static final String TICKETS_FILE = "support_tickets.dat";
    private static final String TICKET_REPLIES_FILE = "ticket_replies.dat";
    private static final String TICKET_ATTACHMENTS_DIR = "ticket_attachments";
    private static final String PROFILE_IMAGES_DIR = "profile_images";
    public static final long MAX_PROFILE_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final String THEME_PREFS_FILE = "theme_preferences.dat";
    private static final String DEFAULT_CSV_PATH = "students_import.csv";
    private static final String CLASSPATH_CSV = "/com/diu/portal/repository/students_import.csv";
    private static final AtomicLong DATA_VERSION = new AtomicLong(1);

    public static final String DEFAULT_STUDENT_DEMO_PASSWORD = "student123";
    public static final String DEFAULT_FACULTY_DEMO_PASSWORD = "faculty123";

    public FileManager() {
        createDataDirectory();
    }

    public static String getDataDirectoryPath() {
        return AppConfig.getDataDirectoryPath();
    }

    public static File getDataDirectory() {
        return new File(getDataDirectoryPath());
    }

    private static String dataPath(String relativeName) {
        return getDataDirectoryPath() + File.separator + relativeName;
    }

    private void createDataDirectory() {
        File dir = getDataDirectory();
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    // ============================================================
    //  GENERIC SERIALIZATION SAVE / LOAD
    // ============================================================

    public static long getDataVersion() {
        return DATA_VERSION.get();
    }

    private <T extends Serializable> void saveListStrict(List<T> list, String filePath) throws IOException {
        createDataDirectory();
        String resolvedPath = dataPath(filePath);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(resolvedPath))) {
            oos.writeObject(list != null ? new ArrayList<>(list) : new ArrayList<>());
            DATA_VERSION.incrementAndGet();
        }
    }

    private <T extends Serializable> void saveList(List<T> list, String filePath) {
        try {
            saveListStrict(list, filePath);
        } catch (IOException e) {
            System.err.println("Error saving to " + filePath + ": " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> loadListStrict(String filePath) throws IOException, ClassNotFoundException {
        File file = new File(dataPath(filePath));
        if (!file.exists() || file.length() == 0) {
            return new ArrayList<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Object obj = ois.readObject();
            if (obj instanceof List) {
                return new ArrayList<>((List<T>) obj);
            }
            throw new IOException("Unexpected object type in " + filePath);
        }
    }

    private <T> List<T> loadList(String filePath) {
        try {
            return loadListStrict(filePath);
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Error loading from " + filePath + ": " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // ============================================================
    //  STUDENT CRUD & LOOKUPS
    // ============================================================

    public void saveStudents(List<Student> students) {
        saveList(students, STUDENTS_FILE);
    }

    public List<Student> loadStudents() {
        return loadList(STUDENTS_FILE);
    }

    public void addStudent(Student student) {
        List<Student> students = loadStudents();
        students.add(student);
        saveStudents(students);
    }

    public void updateStudent(Student updated) {
        List<Student> students = loadStudents();
        for (int i = 0; i < students.size(); i++) {
            if (students.get(i).getUserId().equals(updated.getUserId())) {
                students.set(i, updated);
                break;
            }
        }
        saveStudents(students);
    }

    public void deleteStudent(String userId) {
        List<Student> students = loadStudents();
        students.removeIf(s -> s.getUserId().equals(userId));
        saveStudents(students);
    }

    public void deleteStudentSafely(String studentUserId) {
        if (studentUserId == null) return;
        Student targetStu = findStudentById(studentUserId);
        if (targetStu != null) deleteProfileImageQuietly(targetStu.getProfileImagePath());
        deleteStudent(studentUserId);

        List<Enrollment> enrollments = loadEnrollments();
        if (enrollments.removeIf(e -> studentUserId.equals(e.getStudentUserId()))) {
            saveEnrollments(enrollments);
        }

        List<ExamResult> results = loadExamResults();
        if (results.removeIf(r -> studentUserId.equals(r.getStudentUserId()))) {
            saveExamResults(results);
        }

        List<Attendance> attendance = loadAttendanceRecords();
        if (attendance.removeIf(a -> studentUserId.equals(a.getStudentUserId()))) {
            saveAttendanceRecords(attendance);
        }

        List<Assignment> assignments = loadAssignments();
        boolean assignChanged = false;
        for (Assignment a : assignments) {
            if (a.getStudentMarks().remove(studentUserId) != null) assignChanged = true;
        }
        if (assignChanged) saveAssignments(assignments);

        List<Quiz> quizzes = loadQuizzes();
        boolean quizChanged = false;
        for (Quiz q : quizzes) {
            if (q.getStudentMarks().remove(studentUserId) != null) quizChanged = true;
        }
        if (quizChanged) saveQuizzes(quizzes);

        List<Presentation> presentations = loadPresentations();
        boolean presChanged = false;
        for (Presentation p : presentations) {
            if (p.getStudentMarks().remove(studentUserId) != null) presChanged = true;
        }
        if (presChanged) savePresentations(presentations);

        deleteMessagesForUser(studentUserId);
        removeStudentFromDesignations(studentUserId);
        deleteNotificationsForUser(studentUserId);
        deleteSupportTicketsForUser(studentUserId);
    }

    public Student findStudentById(String userId) {
        if (userId == null) return null;
        for (Student s : loadStudents()) {
            if (userId.equals(s.getUserId())) return s;
        }
        return null;
    }

    public Student findStudentByStudentId(String studentId) {
        if (studentId == null) return null;
        for (Student s : loadStudents()) {
            if (s.getStudentId() != null && s.getStudentId().equals(studentId)) return s;
        }
        return null;
    }

    public Student findStudentByRegistrationNumber(String regNo) {
        if (regNo == null || regNo.isEmpty()) return null;
        for (Student s : loadStudents()) {
            if (regNo.equals(s.getRegistrationNumber())) return s;
        }
        return null;
    }

    public Student findStudentByUsername(String username) {
        if (username == null) return null;
        for (Student s : loadStudents()) {
            if (s.getUsername() != null && s.getUsername().equals(username)) return s;
        }
        return null;
    }

    public String generateNextStudentId() {
        int num = 1;
        while (true) {
            String candidate = String.format("252-15-%03d", num);
            if (!isStudentIdTaken(candidate) && !isUsernameTaken(candidate)) {
                return candidate;
            }
            num++;
        }
    }

    // ============================================================
    //  FACULTY CRUD & LOOKUPS
    // ============================================================

    public void saveFaculty(List<Faculty> faculty) {
        saveList(faculty, FACULTY_FILE);
    }

    public List<Faculty> loadFaculty() {
        return loadList(FACULTY_FILE);
    }

    public void addFaculty(Faculty faculty) {
        List<Faculty> list = loadFaculty();
        list.add(faculty);
        saveFaculty(list);
    }

    public void updateFaculty(Faculty updated) {
        List<Faculty> list = loadFaculty();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getUserId().equals(updated.getUserId())) {
                list.set(i, updated);
                break;
            }
        }
        saveFaculty(list);

        List<Course> courses = loadCourses();
        boolean coursesChanged = false;
        for (Course c : courses) {
            if (updated.getUserId().equals(c.getFacultyUserId())) {
                if (!Objects.equals(c.getFacultyId(), updated.getFacultyId())) {
                    c.setFacultyId(updated.getFacultyId());
                    coursesChanged = true;
                }
            }
        }
        if (coursesChanged) {
            saveCourses(courses);
        }
    }

    public void deleteFaculty(String userId) {
        List<Faculty> list = loadFaculty();
        list.removeIf(f -> f.getUserId().equals(userId));
        saveFaculty(list);
    }

    public void deleteFacultySafely(String facultyUserId) {
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty != null) deleteProfileImageQuietly(faculty.getProfileImagePath());
        List<Course> courses = loadCourses();
        boolean coursesModified = false;
        for (Course c : courses) {
            boolean matchUserId = facultyUserId != null && facultyUserId.equals(c.getFacultyUserId());
            boolean matchFacId = faculty != null && faculty.getFacultyId() != null
                    && faculty.getFacultyId().equals(c.getFacultyId());
            if (matchUserId || matchFacId) {
                c.setFacultyId(null);
                c.setFacultyUserId(null);
                coursesModified = true;
            }
        }
        if (coursesModified) {
            saveCourses(courses);
        }
        deleteMessagesForUser(facultyUserId);
        deleteNotificationsForUser(facultyUserId);
        deleteSupportTicketsForUser(facultyUserId);
        deleteRoutinesForFaculty(facultyUserId);
        deleteFaculty(facultyUserId);
    }

    public Faculty findFacultyById(String userId) {
        if (userId == null) return null;
        for (Faculty f : loadFaculty()) {
            if (userId.equals(f.getUserId())) return f;
        }
        return null;
    }

    public Faculty findFacultyByFacultyId(String facultyId) {
        if (facultyId == null) return null;
        for (Faculty f : loadFaculty()) {
            if (f.getFacultyId() != null && f.getFacultyId().equals(facultyId)) return f;
        }
        return null;
    }

    public Faculty findFacultyByUsername(String username) {
        if (username == null) return null;
        for (Faculty f : loadFaculty()) {
            if (f.getUsername() != null && f.getUsername().equals(username)) return f;
        }
        return null;
    }

    public Faculty findFacultyForCourse(Course course) {
        if (course == null) return null;
        if (course.getFacultyUserId() != null && !course.getFacultyUserId().isEmpty()) {
            Faculty byUserId = findFacultyById(course.getFacultyUserId());
            if (byUserId != null) return byUserId;
        }
        if (course.getFacultyId() != null && !course.getFacultyId().isEmpty()) {
            return findFacultyByFacultyId(course.getFacultyId());
        }
        return null;
    }

    // ============================================================
    //  COURSE CRUD & FACULTY ASSIGNMENTS
    // ============================================================

    public void saveCourses(List<Course> courses) {
        saveList(courses, COURSES_FILE);
    }

    public List<Course> loadCourses() {
        return loadList(COURSES_FILE);
    }

    public void addCourse(Course course) {
        List<Course> courses = loadCourses();
        courses.add(course);
        saveCourses(courses);
    }

    public void updateCourse(Course updated) {
        List<Course> courses = loadCourses();
        for (int i = 0; i < courses.size(); i++) {
            if (courses.get(i).getCourseId().equals(updated.getCourseId())) {
                courses.set(i, updated);
                break;
            }
        }
        saveCourses(courses);
    }

    public void deleteCourse(String courseId) {
        List<Course> courses = loadCourses();
        courses.removeIf(c -> c.getCourseId().equals(courseId));
        saveCourses(courses);
    }

    public Course findCourseById(String courseId) {
        if (courseId == null) return null;
        for (Course c : loadCourses()) {
            if (courseId.equals(c.getCourseId())) return c;
        }
        return null;
    }

    public Course findCourseByCode(String courseCode) {
        if (courseCode == null) return null;
        for (Course c : loadCourses()) {
            if (c.getCourseCode() != null && c.getCourseCode().equalsIgnoreCase(courseCode)) return c;
        }
        return null;
    }

    public void syncCourseFacultyReferences() {
        List<Course> courses = loadCourses();
        boolean changed = false;
        for (Course c : courses) {
            if ((c.getFacultyUserId() == null || c.getFacultyUserId().isEmpty())
                    && c.getFacultyId() != null && !c.getFacultyId().isEmpty()) {
                Faculty f = findFacultyByFacultyId(c.getFacultyId());
                if (f != null) {
                    c.setFacultyUserId(f.getUserId());
                    changed = true;
                }
            } else if (c.getFacultyUserId() != null && !c.getFacultyUserId().isEmpty()) {
                Faculty f = findFacultyById(c.getFacultyUserId());
                if (f != null && !Objects.equals(c.getFacultyId(), f.getFacultyId())) {
                    c.setFacultyId(f.getFacultyId());
                    changed = true;
                }
            }
        }
        if (changed) {
            saveCourses(courses);
        }
    }

    public void assignFacultyToCourseByUserId(Course course, String targetFacultyUserId) {
        if (course == null) return;
        String normalizedUserId = (targetFacultyUserId != null && !targetFacultyUserId.trim().isEmpty())
                ? targetFacultyUserId.trim() : null;

        List<Faculty> faculties = loadFaculty();
        String newDisplayFacultyId = null;
        boolean facultyChanged = false;

        for (Faculty f : faculties) {
            if (normalizedUserId != null && normalizedUserId.equals(f.getUserId())) {
                newDisplayFacultyId = f.getFacultyId();
                if (!f.isAssignedTo(course.getCourseId())) {
                    f.assignCourse(course.getCourseId());
                    facultyChanged = true;
                }
            } else {
                if (f.isAssignedTo(course.getCourseId())) {
                    f.removeCourse(course.getCourseId());
                    facultyChanged = true;
                }
            }
        }
        if (facultyChanged) {
            saveFaculty(faculties);
        }
        course.setFacultyUserId(normalizedUserId);
        course.setFacultyId(newDisplayFacultyId);
    }

    public void assignFacultyToCourse(Course course, String newFacultyId) {
        if (newFacultyId == null || newFacultyId.trim().isEmpty()) {
            assignFacultyToCourseByUserId(course, null);
            return;
        }
        Faculty f = findFacultyByFacultyId(newFacultyId.trim());
        assignFacultyToCourseByUserId(course, f != null ? f.getUserId() : null);
    }

    public void deleteCourseSafely(String courseId) {
        if (courseId == null) return;

        List<Faculty> faculties = loadFaculty();
        boolean facultyModified = false;
        for (Faculty f : faculties) {
            if (f.isAssignedTo(courseId)) {
                f.removeCourse(courseId);
                facultyModified = true;
            }
        }
        if (facultyModified) saveFaculty(faculties);

        List<Student> students = loadStudents();
        boolean studentsModified = false;
        for (Student s : students) {
            if (s.isEnrolledIn(courseId)) {
                s.dropCourse(courseId);
                studentsModified = true;
            }
        }
        if (studentsModified) saveStudents(students);

        List<Enrollment> enrollments = loadEnrollments();
        if (enrollments.removeIf(e -> courseId.equals(e.getCourseId()))) {
            saveEnrollments(enrollments);
        }

        List<Assignment> assignments = loadAssignments();
        if (assignments.removeIf(a -> courseId.equals(a.getCourseId()))) {
            saveAssignments(assignments);
        }

        List<Quiz> quizzes = loadQuizzes();
        if (quizzes.removeIf(q -> courseId.equals(q.getCourseId()))) {
            saveQuizzes(quizzes);
        }

        List<Presentation> presentations = loadPresentations();
        if (presentations.removeIf(p -> courseId.equals(p.getCourseId()))) {
            savePresentations(presentations);
        }

        List<ExamResult> results = loadExamResults();
        if (results.removeIf(r -> courseId.equals(r.getCourseId()))) {
            saveExamResults(results);
        }

        List<Attendance> attendance = loadAttendanceRecords();
        if (attendance.removeIf(a -> courseId.equals(a.getCourseId()))) {
            saveAttendanceRecords(attendance);
        }

        deleteRoutinesForCourse(courseId);
        deleteCourse(courseId);
    }

    // ============================================================
    //  ADMIN USERS & AUTHENTICATION
    // ============================================================

    public void saveUsers(List<User> users) {
        saveList(users, USERS_FILE);
    }

    public List<User> loadUsers() {
        return loadList(USERS_FILE);
    }

    public User authenticate(String identifier, String password) {
        User admin = authenticateAdminByUsername(identifier, password);
        if (admin != null) return admin;
        Faculty faculty = authenticateFacultyByUsername(identifier, password);
        if (faculty != null) return faculty;
        return authenticateStudentByEmail(identifier, password);
    }

    public User authenticateAdminByUsername(String username, String password) {
        if (username == null || password == null) return null;
        for (User u : loadUsers()) {
            if (u.authenticate(username, password)) return u;
        }
        return null;
    }

    public Faculty authenticateFacultyByUsername(String username, String password) {
        if (username == null || password == null) return null;
        for (Faculty f : loadFaculty()) {
            if (f.authenticate(username, password)) return f;
        }
        return null;
    }

    /**
     * Authenticates a Student strictly by matching their registered Email address and verifying
     * the secret (initial Student ID or updated password) against THAT SAME student record.
     */
    public Student authenticateStudentByEmail(String email, String passwordOrStudentId) {
        if (email == null || passwordOrStudentId == null) return null;
        String trimmedEmail = email.trim();
        String trimmedSecret = passwordOrStudentId.trim();
        if (trimmedEmail.isEmpty() || trimmedSecret.isEmpty()) return null;

        for (Student s : loadStudents()) {
            String registeredEmail = s.getEmail() != null ? s.getEmail().trim() : "";
            if (!registeredEmail.isEmpty() && registeredEmail.equalsIgnoreCase(trimmedEmail)) {
                if (User.verifyPassword(trimmedSecret, s.getPassword())) {
                    return s;
                }
                // Do not fall through to another record if email matched a different student
                return null;
            }
        }
        return null;
    }

    /**
     * Identifies existing student records that lack a registered email address
     * without inventing or mutating email fields.
     */
    public List<Student> identifyStudentsWithMissingEmail() {
        List<Student> missing = new ArrayList<>();
        for (Student s : loadStudents()) {
            if (s.getEmail() == null || s.getEmail().trim().isEmpty()) {
                missing.add(s);
            }
        }
        return missing;
    }

    // ============================================================
    //  DUPLICATE CHECKS (WITH OVERLOADING)
    // ============================================================

    public boolean isUsernameTaken(String username) {
        return isUsernameTaken(username, null);
    }

    public boolean isUsernameTaken(String username, String excludeUserId) {
        if (username == null) return false;
        for (User u : loadUsers()) {
            if (u.getUsername() != null && u.getUsername().equalsIgnoreCase(username)
                    && (excludeUserId == null || !u.getUserId().equals(excludeUserId))) return true;
        }
        for (Faculty f : loadFaculty()) {
            if (f.getUsername() != null && f.getUsername().equalsIgnoreCase(username)
                    && (excludeUserId == null || !f.getUserId().equals(excludeUserId))) return true;
        }
        for (Student s : loadStudents()) {
            if (s.getUsername() != null && s.getUsername().equalsIgnoreCase(username)
                    && (excludeUserId == null || !s.getUserId().equals(excludeUserId))) return true;
        }
        return false;
    }

    public boolean isStudentIdTaken(String studentId) {
        return isStudentIdTaken(studentId, null);
    }

    public boolean isStudentIdTaken(String studentId, String excludeUserId) {
        if (studentId == null) return false;
        for (Student s : loadStudents()) {
            if (s.getStudentId() != null && s.getStudentId().equalsIgnoreCase(studentId)
                    && (excludeUserId == null || !s.getUserId().equals(excludeUserId))) return true;
        }
        return false;
    }

    public boolean isRegistrationNumberTaken(String regNo) {
        return isRegistrationNumberTaken(regNo, null);
    }

    public boolean isRegistrationNumberTaken(String regNo, String excludeUserId) {
        if (regNo == null || regNo.trim().isEmpty()) return false;
        for (Student s : loadStudents()) {
            if (!s.getRegistrationNumber().isEmpty()
                    && s.getRegistrationNumber().equalsIgnoreCase(regNo.trim())
                    && (excludeUserId == null || !s.getUserId().equals(excludeUserId))) return true;
        }
        return false;
    }

    public boolean isFacultyIdTaken(String facultyId) {
        return isFacultyIdTaken(facultyId, null);
    }

    public boolean isFacultyIdTaken(String facultyId, String excludeUserId) {
        if (facultyId == null) return false;
        for (Faculty f : loadFaculty()) {
            if (f.getFacultyId() != null && f.getFacultyId().equalsIgnoreCase(facultyId)
                    && (excludeUserId == null || !f.getUserId().equals(excludeUserId))) return true;
        }
        return false;
    }

    public boolean isCourseIdTaken(String courseId) {
        if (courseId == null) return false;
        for (Course c : loadCourses()) {
            if (c.getCourseId() != null && c.getCourseId().equalsIgnoreCase(courseId)) return true;
        }
        return false;
    }

    public boolean isCourseCodeTaken(String courseCode) {
        return isCourseCodeTaken(courseCode, null);
    }

    public boolean isCourseCodeTaken(String courseCode, String excludeCourseId) {
        if (courseCode == null) return false;
        for (Course c : loadCourses()) {
            if (c.getCourseCode() != null && c.getCourseCode().equalsIgnoreCase(courseCode)
                    && (excludeCourseId == null || !c.getCourseId().equals(excludeCourseId))) {
                return true;
            }
        }
        return false;
    }

    // ============================================================
    //  ENROLLMENTS (enrollments.dat + Student sync)
    // ============================================================

    public void saveEnrollments(List<Enrollment> enrollments) {
        saveList(enrollments, ENROLLMENTS_FILE);
    }

    public List<Enrollment> loadEnrollments() {
        return loadList(ENROLLMENTS_FILE);
    }

    public void syncEnrollmentsFromStudents() {
        List<Enrollment> enrollments = loadEnrollments();
        List<Student> students = loadStudents();
        boolean changed = false;
        for (Student s : students) {
            for (String cid : s.getEnrolledCourseIds()) {
                boolean exists = enrollments.stream().anyMatch(e ->
                        s.getUserId().equals(e.getStudentUserId()) && cid.equals(e.getCourseId()));
                if (!exists) {
                    enrollments.add(new Enrollment(
                            "ENR-" + s.getUserId() + "-" + cid,
                            s.getUserId(), cid, LocalDate.now().toString()));
                    changed = true;
                }
            }
        }
        if (changed) saveEnrollments(enrollments);
    }

    public boolean isStudentEnrolled(String studentUserId, String courseId) {
        if (studentUserId == null || courseId == null) return false;
        for (Enrollment e : loadEnrollments()) {
            if (studentUserId.equals(e.getStudentUserId()) && courseId.equals(e.getCourseId())) {
                return true;
            }
        }
        Student s = findStudentById(studentUserId);
        return s != null && s.isEnrolledIn(courseId);
    }

    public String enrollStudentInCourse(String studentIdentifier, String courseId) {
        Student student = findStudentById(studentIdentifier);
        if (student == null) student = findStudentByStudentId(studentIdentifier);
        if (student == null) return "Selected student record was not found.";

        Course course = findCourseById(courseId);
        if (course == null) return "Selected course record was not found.";

        if (isStudentEnrolled(student.getUserId(), courseId)) {
            return "Student " + student.getName() + " (" + student.getStudentId()
                    + ") is already enrolled in " + course.getCourseCode() + ".";
        }

        List<Enrollment> enrollments = loadEnrollments();
        enrollments.add(new Enrollment(
                "ENR-" + System.currentTimeMillis() + "-" + enrollments.size(),
                student.getUserId(), courseId, LocalDate.now().toString()));
        saveEnrollments(enrollments);

        student.enrollCourse(courseId);
        updateStudent(student);
        return null;
    }

    public boolean removeStudentEnrollment(String studentIdentifier, String courseId) {
        Student student = findStudentById(studentIdentifier);
        if (student == null) student = findStudentByStudentId(studentIdentifier);
        if (student == null || !isStudentEnrolled(student.getUserId(), courseId)) {
            return false;
        }
        String suid = student.getUserId();

        List<Enrollment> enrollments = loadEnrollments();
        enrollments.removeIf(e -> suid.equals(e.getStudentUserId()) && courseId.equals(e.getCourseId()));
        saveEnrollments(enrollments);

        List<ExamResult> results = loadExamResults();
        if (results.removeIf(r -> suid.equals(r.getStudentUserId()) && courseId.equals(r.getCourseId()))) {
            saveExamResults(results);
        }

        List<Attendance> attendance = loadAttendanceRecords();
        if (attendance.removeIf(a -> suid.equals(a.getStudentUserId()) && courseId.equals(a.getCourseId()))) {
            saveAttendanceRecords(attendance);
        }

        student.dropCourse(courseId);
        updateStudent(student);
        return true;
    }

    public List<Student> getStudentsForCourse(String courseId) {
        List<Student> result = new ArrayList<>();
        if (courseId == null) return result;

        Set<String> seenUserIds = new LinkedHashSet<>();
        for (Enrollment e : loadEnrollments()) {
            if (courseId.equals(e.getCourseId())) {
                seenUserIds.add(e.getStudentUserId());
            }
        }
        for (Student s : loadStudents()) {
            if (seenUserIds.contains(s.getUserId()) || s.isEnrolledIn(courseId)) {
                result.add(s);
            }
        }
        return result;
    }

    public List<Course> getCoursesForStudent(String studentUserId) {
        List<Course> list = new ArrayList<>();
        if (studentUserId == null) return list;
        Set<String> courseIds = new LinkedHashSet<>();
        for (Enrollment e : loadEnrollments()) {
            if (studentUserId.equals(e.getStudentUserId())) {
                courseIds.add(e.getCourseId());
            }
        }
        Student s = findStudentById(studentUserId);
        if (s != null) courseIds.addAll(s.getEnrolledCourseIds());

        Map<String, Course> courseMap = new HashMap<>();
        for (Course c : loadCourses()) {
            courseMap.put(c.getCourseId(), c);
        }
        for (String cid : courseIds) {
            Course c = courseMap.get(cid);
            if (c != null) list.add(c);
        }
        return list;
    }

    public List<Course> getCoursesForFaculty(String facultyIdentifier) {
        List<Course> assigned = new ArrayList<>();
        if (facultyIdentifier == null) return assigned;

        Faculty faculty = findFacultyById(facultyIdentifier);
        if (faculty == null) faculty = findFacultyByFacultyId(facultyIdentifier);

        String targetUserId = faculty != null ? faculty.getUserId() : facultyIdentifier;
        String targetFacId = faculty != null ? faculty.getFacultyId() : facultyIdentifier;

        for (Course c : loadCourses()) {
            boolean matchUser = targetUserId != null && targetUserId.equals(c.getFacultyUserId());
            boolean matchFacId = (c.getFacultyUserId() == null || c.getFacultyUserId().isEmpty())
                    && targetFacId != null && targetFacId.equals(c.getFacultyId());
            if (matchUser || matchFacId) {
                assigned.add(c);
            }
        }
        return assigned;
    }

    // ============================================================
    //  QUIZZES (3 x 15), ASSIGNMENTS (1 x 5), PRESENTATIONS (1 x 8)
    // ============================================================

    public void saveQuizzes(List<Quiz> quizzes) {
        saveList(quizzes, QUIZZES_FILE);
    }

    public List<Quiz> loadQuizzes() {
        return loadList(QUIZZES_FILE);
    }

    public List<Quiz> getQuizzesForCourse(String courseId) {
        List<Quiz> list = new ArrayList<>();
        if (courseId == null) return list;
        for (Quiz q : loadQuizzes()) {
            if (courseId.equals(q.getCourseId())) list.add(q);
        }
        list.sort(Comparator.comparingInt(Quiz::getQuizNumber));
        return list;
    }

    public void addQuiz(Quiz quiz) {
        List<Quiz> list = loadQuizzes();
        list.add(quiz);
        saveQuizzes(list);
    }

    public synchronized boolean hasPublishedRoutineForCourseAndSection(String courseId, String facultyUserId, String section) {
        if (courseId == null || section == null || section.trim().isEmpty()) return false;
        Course course = findCourseById(courseId);
        Faculty faculty = facultyUserId != null ? findFacultyById(facultyUserId) : null;
        String[] reqPair = parseBatchAndSection(section);
        String reqBatch = reqPair[0];
        String reqSec = reqPair[1];
        for (RoutineClassSlot s : loadRoutineSlots()) {
            if (!s.isPublishedActive()) continue;
            boolean courseMatch = Objects.equals(courseId, s.getCourseId())
                    || (course != null && s.getCourseCode() != null && course.getCourseCode() != null
                    && normalizeCodeToken(course.getCourseCode()).equals(normalizeCodeToken(s.getCourseCode())));
            if (!courseMatch) continue;
            if (facultyUserId != null && !matchesFacultySlot(s.getFacultyUserId(), null, s.getFacultyName(), facultyUserId, faculty)) {
                continue;
            }
            if (matchesSlotToRequestedSection(s, reqBatch, reqSec, section)) return true;
        }
        return false;
    }

    /**
     * Creates or updates a Course Quiz and, when publishAndNotify is true, runs routine checking:
     * - Regular class date (or no routine uploaded yet for section): publishes immediately & notifies section students.
     * - Non-class date when routine exists: triggers CR room confirmation request (0 student notifications until CR approves).
     */
    public synchronized Quiz submitQuizWithNotification(String facultyUserId,
                                                        String courseId,
                                                        String section,
                                                        String semester,
                                                        int quizNumber,
                                                        String title,
                                                        String topic,
                                                        double maxMarks,
                                                        LocalDate quizDate,
                                                        String quizTime,
                                                        String deadline,
                                                        String roomRequirement,
                                                        boolean publishAndNotify,
                                                        Quiz existingToUpdate) {
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new SecurityException("Only authenticated Faculty members may create or publish quizzes.");
        }
        Course course = findCourseById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("Selected course was not found.");
        }
        boolean teachesCourse = (course.getFacultyUserId() != null && !course.getFacultyUserId().isEmpty())
                ? Objects.equals(facultyUserId, course.getFacultyUserId())
                : Objects.equals(faculty.getFacultyId(), course.getFacultyId());
        if (!teachesCourse) {
            throw new SecurityException("Access denied: you can only create quizzes for your own assigned courses.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Quiz title is required.");
        }
        if (maxMarks <= 0 || maxMarks > ExamResult.MAX_QUIZ) {
            throw new IllegalArgumentException("Quiz max marks must be between 1 and " + (int) ExamResult.MAX_QUIZ + ".");
        }

        String cleanSec = (section != null && !section.trim().isEmpty())
                ? section.trim()
                : resolveDefaultSectionForCourse(facultyUserId, course);
        String cleanSem = (semester != null && !semester.trim().isEmpty()) ? semester.trim() : "Current Semester";
        String cleanTitle = title.trim();
        String cleanTopic = topic != null ? topic.trim() : "";
        String cleanTime = (quizTime != null && !quizTime.trim().isEmpty()) ? quizTime.trim() : "Scheduled Class Time";
        String cleanDeadline = deadline != null ? deadline.trim() : "";
        String cleanRoomReq = roomRequirement != null ? roomRequirement.trim() : "";
        LocalDate effectiveDate = quizDate != null ? quizDate : LocalDate.now();

        Quiz target;
        if (existingToUpdate == null) {
            String qid = "QUZ-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
            target = new Quiz(qid, courseId, quizNumber, cleanTitle, cleanTopic, maxMarks, effectiveDate.toString(), facultyUserId);
        } else {
            target = existingToUpdate;
            target.setQuizNumber(quizNumber);
            target.setTitle(cleanTitle);
            target.setTopic(cleanTopic);
            target.setMaxMarks(maxMarks);
            target.setQuizDate(effectiveDate.toString());
        }
        target.setSection(cleanSec);
        target.setQuizTime(cleanTime);
        target.setDeadline(cleanDeadline);
        target.setSemester(cleanSem);

        if (!publishAndNotify) {
            if (target.getPublicationStatus() == null || target.getPublicationStatus().isEmpty()) {
                target.setPublicationStatus("DRAFT");
            }
            if (existingToUpdate == null) addQuiz(target); else updateQuiz(target);
            return target;
        }

        List<RoutineClassSlot> matchingSlots = findRegularClassSlots(courseId, facultyUserId, cleanSec, cleanSem, effectiveDate);
        boolean routineExists = hasPublishedRoutineForCourseAndSection(courseId, facultyUserId, cleanSec);

        if (!matchingSlots.isEmpty() || !routineExists) {
            String room = !matchingSlots.isEmpty() && matchingSlots.get(0).getRoom() != null && !matchingSlots.get(0).getRoom().isEmpty()
                    ? matchingSlots.get(0).getRoom().trim()
                    : (!cleanRoomReq.isEmpty() ? cleanRoomReq : "As per schedule");
            target.setRoomInfo(room);
            target.setPublicationStatus(AcademicSchedulingRequest.STATUS_PUBLISHED);
            if (existingToUpdate == null) addQuiz(target); else updateQuiz(target);

            String desc = !cleanTopic.isEmpty() ? "Topic: " + cleanTopic : "Quiz " + quizNumber + " scheduled";
            publishDirectAssessmentAnnouncement(
                    faculty, course, cleanSec, cleanSem,
                    AcademicSchedulingRequest.PURPOSE_QUIZ,
                    "Quiz " + quizNumber + ": " + cleanTitle,
                    desc,
                    effectiveDate.toString(),
                    cleanTime,
                    "Class Period",
                    room,
                    cleanDeadline,
                    target.getQuizId(),
                    null,
                    null
            );
            return target;
        } else {
            String desc = (!cleanTopic.isEmpty() ? "Topic: " + cleanTopic : "Quiz " + quizNumber)
                    + (!cleanDeadline.isEmpty() ? " | Deadline: " + cleanDeadline : "");
            AcademicSchedulingRequest req = submitAcademicSchedule(
                    facultyUserId, courseId, cleanSec, cleanSem,
                    AcademicSchedulingRequest.PURPOSE_QUIZ,
                    "Quiz " + quizNumber + ": " + cleanTitle,
                    desc, effectiveDate, cleanTime, "Class Period", cleanRoomReq);
            target.setSchedulingRequestId(req.getRequestId());
            target.setPublicationStatus(req.getStatus());
            if (existingToUpdate == null) addQuiz(target); else updateQuiz(target);
            return target;
        }
    }

    private String resolveDefaultSectionForCourse(String facultyUserId, Course course) {
        Set<String> assigned = getAssignedSectionsForFacultyCourse(facultyUserId, course);
        if (!assigned.isEmpty()) return assigned.iterator().next();
        if (course != null && course.getCourseSection() != null && !course.getCourseSection().trim().isEmpty()) {
            return course.getCourseSection().trim();
        }
        return "Default";
    }

    public void updateQuiz(Quiz updated) {
        List<Quiz> list = loadQuizzes();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getQuizId().equals(updated.getQuizId())) {
                list.set(i, updated);
                break;
            }
        }
        saveQuizzes(list);
        recalculateCourseQuizSlot(updated.getCourseId(), updated.getQuizNumber(), list);
    }

    public void deleteQuiz(String quizId) {
        List<Quiz> list = loadQuizzes();
        String courseId = null;
        int quizNum = 1;
        for (Quiz q : list) {
            if (q.getQuizId().equals(quizId)) {
                courseId = q.getCourseId();
                quizNum = q.getQuizNumber();
                break;
            }
        }
        list.removeIf(q -> q.getQuizId().equals(quizId));
        saveQuizzes(list);
        if (courseId != null) {
            recalculateCourseQuizSlot(courseId, quizNum, list);
        }
    }

    public void saveQuizMark(String quizId, String studentUserId, double marks) {
        List<Quiz> list = loadQuizzes();
        String courseId = null;
        int quizNum = 1;
        double scaled = marks;
        for (Quiz q : list) {
            if (q.getQuizId().equals(quizId)) {
                q.setStudentMark(studentUserId, marks);
                courseId = q.getCourseId();
                quizNum = q.getQuizNumber();
                scaled = q.getMaxMarks() > 0 ? (marks / q.getMaxMarks()) * ExamResult.MAX_QUIZ : marks;
                break;
            }
        }
        saveQuizzes(list);
        if (courseId != null) {
            ExamResult er = getOrCreateExamResult(studentUserId, courseId);
            setQuizSlotMark(er, quizNum, scaled);
            saveExamResult(er);
        }
    }

    private void recalculateCourseQuizSlot(String courseId, int quizNum, List<Quiz> allQuizzes) {
        Quiz matching = null;
        for (Quiz q : allQuizzes) {
            if (courseId.equals(q.getCourseId()) && q.getQuizNumber() == quizNum) {
                matching = q;
                break;
            }
        }
        for (Student s : getStudentsForCourse(courseId)) {
            ExamResult er = getOrCreateExamResult(s.getUserId(), courseId);
            if (matching != null) {
                Double m = matching.getStudentMark(s.getUserId());
                Double scaled = (m != null && matching.getMaxMarks() > 0)
                        ? (m / matching.getMaxMarks()) * ExamResult.MAX_QUIZ : null;
                setQuizSlotMark(er, quizNum, scaled);
            } else {
                setQuizSlotMark(er, quizNum, null);
            }
            saveExamResult(er);
        }
    }

    private void setQuizSlotMark(ExamResult er, int quizNum, Double val) {
        if (quizNum == 1) er.setQuiz1Marks(val);
        else if (quizNum == 2) er.setQuiz2Marks(val);
        else if (quizNum == 3) er.setQuiz3Marks(val);
    }

    public void saveAssignments(List<Assignment> assignments) {
        saveList(assignments, ASSIGNMENTS_FILE);
    }

    public List<Assignment> loadAssignments() {
        return loadList(ASSIGNMENTS_FILE);
    }

    public List<Assignment> getAssignmentsForCourse(String courseId) {
        List<Assignment> list = new ArrayList<>();
        if (courseId == null) return list;
        for (Assignment a : loadAssignments()) {
            if (courseId.equals(a.getCourseId())) list.add(a);
        }
        return list;
    }

    public void addAssignment(Assignment assignment) {
        List<Assignment> list = loadAssignments();
        list.add(assignment);
        saveAssignments(list);
    }

    /**
     * Creates or updates a Course Assignment and, when publishAndNotify is true,
     * immediately publishes & notifies all students in the selected section with full details & deadline.
     */
    public synchronized Assignment submitAssignmentWithNotification(String facultyUserId,
                                                                    String courseId,
                                                                    String section,
                                                                    String semester,
                                                                    String title,
                                                                    String description,
                                                                    double maxMarks,
                                                                    LocalDate dueDate,
                                                                    String dueTime,
                                                                    boolean publishAndNotify,
                                                                    Assignment existingToUpdate) {
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new SecurityException("Only authenticated Faculty members may create or publish assignments.");
        }
        Course course = findCourseById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("Selected course was not found.");
        }
        boolean teachesCourse = (course.getFacultyUserId() != null && !course.getFacultyUserId().isEmpty())
                ? Objects.equals(facultyUserId, course.getFacultyUserId())
                : Objects.equals(faculty.getFacultyId(), course.getFacultyId());
        if (!teachesCourse) {
            throw new SecurityException("Access denied: you can only create assignments for your own assigned courses.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Assignment title is required.");
        }
        if (maxMarks <= 0 || maxMarks > ExamResult.MAX_ASSIGNMENT) {
            throw new IllegalArgumentException("Assignment max marks must be between 1 and " + (int) ExamResult.MAX_ASSIGNMENT + ".");
        }

        String cleanSec = (section != null && !section.trim().isEmpty())
                ? section.trim()
                : resolveDefaultSectionForCourse(facultyUserId, course);
        String cleanSem = (semester != null && !semester.trim().isEmpty()) ? semester.trim() : "Current Semester";
        String cleanTitle = title.trim();
        String cleanDesc = (description != null && !description.trim().isEmpty())
                ? description.trim() : "Complete and submit before the deadline.";
        LocalDate effectiveDue = dueDate != null ? dueDate : LocalDate.now().plusDays(7);
        String cleanDueTime = (dueTime != null && !dueTime.trim().isEmpty()) ? dueTime.trim() : "11:59 PM";
        String deadlineStr = effectiveDue.toString() + " " + cleanDueTime;

        Assignment target;
        if (existingToUpdate == null) {
            String aid = "ASN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
            target = new Assignment(aid, courseId, cleanTitle, cleanDesc, maxMarks, effectiveDue.toString(), facultyUserId);
        } else {
            target = existingToUpdate;
            target.setTitle(cleanTitle);
            target.setDescription(cleanDesc);
            target.setMaxMarks(maxMarks);
            target.setDueDate(effectiveDue.toString());
        }
        target.setSection(cleanSec);
        target.setDueTime(cleanDueTime);
        target.setSemester(cleanSem);
        target.setRoomInfo("Online / Portal Submission");
        target.setPublicationStatus(publishAndNotify ? AcademicSchedulingRequest.STATUS_PUBLISHED : "DRAFT");

        if (existingToUpdate == null) addAssignment(target); else updateAssignment(target);

        if (publishAndNotify) {
            publishDirectAssessmentAnnouncement(
                    faculty, course, cleanSec, cleanSem,
                    AcademicSchedulingRequest.PURPOSE_ASSIGNMENT,
                    cleanTitle,
                    cleanDesc,
                    effectiveDue.toString(),
                    cleanDueTime,
                    "Submission Deadline",
                    "Online / Portal Submission",
                    deadlineStr,
                    null,
                    target.getAssignmentId(),
                    null
            );
        }
        return target;
    }

    public void updateAssignment(Assignment updated) {
        List<Assignment> list = loadAssignments();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getAssignmentId().equals(updated.getAssignmentId())) {
                list.set(i, updated);
                break;
            }
        }
        saveAssignments(list);
        recalculateCourseAssignmentAggregates(updated.getCourseId(), list);
    }

    public void deleteAssignment(String assignmentId) {
        List<Assignment> list = loadAssignments();
        String courseId = null;
        for (Assignment a : list) {
            if (a.getAssignmentId().equals(assignmentId)) {
                courseId = a.getCourseId();
                break;
            }
        }
        list.removeIf(a -> a.getAssignmentId().equals(assignmentId));
        saveAssignments(list);
        if (courseId != null) {
            recalculateCourseAssignmentAggregates(courseId, list);
        }
    }

    public void saveAssignmentMark(String assignmentId, String studentUserId, double marks) {
        List<Assignment> list = loadAssignments();
        String courseId = null;
        for (Assignment a : list) {
            if (a.getAssignmentId().equals(assignmentId)) {
                a.setStudentMark(studentUserId, marks);
                courseId = a.getCourseId();
                break;
            }
        }
        saveAssignments(list);
        if (courseId != null) {
            recalculateStudentAssignmentMark(studentUserId, courseId, list);
        }
    }

    private void recalculateCourseAssignmentAggregates(String courseId, List<Assignment> all) {
        for (Student s : getStudentsForCourse(courseId)) {
            recalculateStudentAssignmentMark(s.getUserId(), courseId, all);
        }
    }

    private void recalculateStudentAssignmentMark(String studentUserId, String courseId, List<Assignment> all) {
        double obtained = 0.0;
        double max = 0.0;
        int count = 0;
        for (Assignment a : all) {
            if (courseId.equals(a.getCourseId())) {
                Double m = a.getStudentMark(studentUserId);
                if (m != null && a.getMaxMarks() > 0) {
                    obtained += m;
                    max += a.getMaxMarks();
                    count++;
                }
            }
        }
        ExamResult er = getOrCreateExamResult(studentUserId, courseId);
        er.setAssignmentMarks(count > 0 && max > 0 ? (obtained / max) * ExamResult.MAX_ASSIGNMENT : null);
        saveExamResult(er);
    }

    public void savePresentations(List<Presentation> presentations) {
        saveList(presentations, PRESENTATIONS_FILE);
    }

    public List<Presentation> loadPresentations() {
        return loadList(PRESENTATIONS_FILE);
    }

    public List<Presentation> getPresentationsForCourse(String courseId) {
        List<Presentation> list = new ArrayList<>();
        if (courseId == null) return list;
        for (Presentation p : loadPresentations()) {
            if (courseId.equals(p.getCourseId())) list.add(p);
        }
        return list;
    }

    public void addPresentation(Presentation presentation) {
        List<Presentation> list = loadPresentations();
        list.add(presentation);
        savePresentations(list);
    }

    public void updatePresentation(Presentation updated) {
        List<Presentation> list = loadPresentations();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getPresentationId().equals(updated.getPresentationId())) {
                list.set(i, updated);
                break;
            }
        }
        savePresentations(list);
        recalculateCoursePresentationAggregates(updated.getCourseId(), list);
    }

    public void deletePresentation(String presentationId) {
        List<Presentation> list = loadPresentations();
        String courseId = null;
        for (Presentation p : list) {
            if (p.getPresentationId().equals(presentationId)) {
                courseId = p.getCourseId();
                break;
            }
        }
        list.removeIf(p -> p.getPresentationId().equals(presentationId));
        savePresentations(list);
        if (courseId != null) {
            recalculateCoursePresentationAggregates(courseId, list);
        }
    }

    public void savePresentationMark(String presentationId, String studentUserId, double marks) {
        List<Presentation> list = loadPresentations();
        String courseId = null;
        for (Presentation p : list) {
            if (p.getPresentationId().equals(presentationId)) {
                p.setStudentMark(studentUserId, marks);
                courseId = p.getCourseId();
                break;
            }
        }
        savePresentations(list);
        if (courseId != null) {
            recalculateStudentPresentationMark(studentUserId, courseId, list);
        }
    }

    private void recalculateCoursePresentationAggregates(String courseId, List<Presentation> all) {
        for (Student s : getStudentsForCourse(courseId)) {
            recalculateStudentPresentationMark(s.getUserId(), courseId, all);
        }
    }

    private void recalculateStudentPresentationMark(String studentUserId, String courseId, List<Presentation> all) {
        double obtained = 0.0;
        double max = 0.0;
        int count = 0;
        for (Presentation p : all) {
            if (courseId.equals(p.getCourseId())) {
                Double m = p.getStudentMark(studentUserId);
                if (m != null && p.getMaxMarks() > 0) {
                    obtained += m;
                    max += p.getMaxMarks();
                    count++;
                }
            }
        }
        ExamResult er = getOrCreateExamResult(studentUserId, courseId);
        er.setPresentationMarks(count > 0 && max > 0 ? (obtained / max) * ExamResult.MAX_PRESENTATION : null);
        saveExamResult(er);
    }

    // ============================================================
    //  EXAM RESULTS & CREDIT-WEIGHTED OVERALL CGPA
    // ============================================================

    public void saveExamResults(List<ExamResult> results) {
        saveList(results, RESULTS_FILE);
    }

    public List<ExamResult> loadExamResults() {
        return loadList(RESULTS_FILE);
    }

    public ExamResult getExamResult(String studentUserId, String courseId) {
        if (studentUserId == null || courseId == null) return null;
        for (ExamResult r : loadExamResults()) {
            if (studentUserId.equals(r.getStudentUserId()) && courseId.equals(r.getCourseId())) {
                return r;
            }
        }
        return null;
    }

    public ExamResult getOrCreateExamResult(String studentUserId, String courseId) {
        ExamResult existing = getExamResult(studentUserId, courseId);
        if (existing != null) return existing;
        return new ExamResult("RES-" + studentUserId + "-" + courseId, studentUserId, courseId);
    }

    public void saveExamResult(ExamResult result) {
        if (result == null) return;
        List<ExamResult> results = loadExamResults();
        boolean replaced = false;
        for (int i = 0; i < results.size(); i++) {
            ExamResult cur = results.get(i);
            if (result.getStudentUserId().equals(cur.getStudentUserId())
                    && result.getCourseId().equals(cur.getCourseId())) {
                results.set(i, result);
                replaced = true;
                break;
            }
        }
        if (!replaced) results.add(result);
        saveExamResults(results);

        // Only finalize Student.courseMarks percentage when ALL required assessments are entered
        Student student = findStudentById(result.getStudentUserId());
        if (student != null) {
            Double pct = result.getPercentage();
            if (pct != null) {
                student.setMarks(result.getCourseId(), pct);
            } else {
                student.clearMarks(result.getCourseId());
            }
            updateStudent(student);
        }
    }

    /**
     * Credit-weighted Overall CGPA = Sum(Course Grade Point * Course Credit) / Sum(Finalized Course Credits).
     * Returns null when the student has no finalized course grades yet.
     */
    public Double calculateStudentCGPA(String studentUserId) {
        List<Course> enrolled = getCoursesForStudent(studentUserId);
        Map<String, ExamResult> resultMap = buildStudentResultMap(studentUserId);
        return computeWeightedCGPA(enrolled, resultMap);
    }

    private Double computeWeightedCGPA(List<Course> courses, Map<String, ExamResult> resultMap) {
        double weightedPoints = 0.0;
        double totalCredits = 0.0;
        for (Course c : courses) {
            ExamResult er = resultMap.get(c.getCourseId());
            if (er != null && er.isFinalized()) {
                Double gp = er.getGradePoint();
                if (gp != null && c.getCredit() > 0) {
                    weightedPoints += gp * c.getCredit();
                    totalCredits += c.getCredit();
                }
            }
        }
        return totalCredits > 0.0 ? weightedPoints / totalCredits : null;
    }

    public Map<String, ExamResult> buildStudentResultMap(String studentUserId) {
        Map<String, ExamResult> map = new HashMap<>();
        for (ExamResult r : loadExamResults()) {
            if (studentUserId.equals(r.getStudentUserId())) {
                map.put(r.getCourseId(), r);
            }
        }
        return map;
    }

    public Double getStudentTotalMarksForCourse(String studentUserId, String courseId) {
        ExamResult er = getExamResult(studentUserId, courseId);
        return (er != null && er.isFinalized()) ? er.getTotalMarks() : null;
    }

    public Double getStudentPercentageForCourse(String studentUserId, String courseId) {
        ExamResult er = getExamResult(studentUserId, courseId);
        return (er != null && er.isFinalized()) ? er.getPercentage() : null;
    }

    // ============================================================
    //  ATTENDANCE (attendance.dat)
    // ============================================================

    public void saveAttendanceRecords(List<Attendance> records) {
        saveList(records, ATTENDANCE_FILE);
    }

    public List<Attendance> loadAttendanceRecords() {
        return loadList(ATTENDANCE_FILE);
    }

    public Attendance getAttendance(String studentUserId, String courseId) {
        if (studentUserId == null || courseId == null) return null;
        for (Attendance a : loadAttendanceRecords()) {
            if (studentUserId.equals(a.getStudentUserId()) && courseId.equals(a.getCourseId())) {
                return a;
            }
        }
        return null;
    }

    public Attendance getOrCreateAttendance(String studentUserId, String courseId) {
        Attendance existing = getAttendance(studentUserId, courseId);
        if (existing != null) return existing;
        return new Attendance("ATT-" + studentUserId + "-" + courseId, studentUserId, courseId);
    }

    public void saveAttendance(Attendance record) {
        if (record == null) return;
        List<Attendance> list = loadAttendanceRecords();
        boolean replaced = false;
        for (int i = 0; i < list.size(); i++) {
            Attendance cur = list.get(i);
            if (record.getStudentUserId().equals(cur.getStudentUserId())
                    && record.getCourseId().equals(cur.getCourseId())) {
                list.set(i, record);
                replaced = true;
                break;
            }
        }
        if (!replaced) list.add(record);
        saveAttendanceRecords(list);
    }

    public void recordAttendanceSession(String studentUserId, String courseId, String date, boolean present) {
        Attendance att = getOrCreateAttendance(studentUserId, courseId);
        att.recordOrUpdateSession(date, present);
        saveAttendance(att);
    }

    public void updateAttendanceCounts(String studentUserId, String courseId, int totalClasses, int classesAttended) {
        Attendance att = getOrCreateAttendance(studentUserId, courseId);
        att.setCounts(totalClasses, classesAttended);
        saveAttendance(att);
    }

    public double getOverallAttendancePercentage(String studentUserId) {
        int total = 0;
        int attended = 0;
        for (Course c : getCoursesForStudent(studentUserId)) {
            Attendance att = getAttendance(studentUserId, c.getCourseId());
            if (att != null && att.getTotalClasses() > 0) {
                total += att.getTotalClasses();
                attended += att.getClassesAttended();
            }
        }
        return total > 0 ? (attended * 100.0) / total : 0.0;
    }

    // ============================================================
    //  CSV STUDENT IMPORT (50-STUDENT DATASET & FILE IMPORTS)
    // ============================================================

    public static class ImportResult {
        public final int importedCount;
        public final int skippedCount;
        public final List<String> skippedMessages;

        public ImportResult(int importedCount, int skippedCount, List<String> skippedMessages) {
            this.importedCount = importedCount;
            this.skippedCount = skippedCount;
            this.skippedMessages = skippedMessages;
        }
    }

    public ImportResult importDefaultStudentsCsv() {
        File diskCsv = new File(dataPath(DEFAULT_CSV_PATH));
        if (diskCsv.exists() && diskCsv.isFile()) {
            try (InputStream is = new FileInputStream(diskCsv)) {
                return importStudentsFromStream(is);
            } catch (IOException e) {
                return new ImportResult(0, 0, List.of("Error reading " + diskCsv.getPath() + ": " + e.getMessage()));
            }
        }
        try (InputStream is = FileManager.class.getResourceAsStream(CLASSPATH_CSV)) {
            if (is != null) {
                return importStudentsFromStream(is);
            }
        } catch (IOException e) {
            return new ImportResult(0, 0, List.of("Error reading bundled CSV: " + e.getMessage()));
        }
        return new ImportResult(0, 0, List.of("Student CSV dataset not found."));
    }

    public ImportResult importStudentsFromCsvFile(File csvFile) {
        if (csvFile == null || !csvFile.exists()) {
            return new ImportResult(0, 0, List.of("Selected CSV file does not exist."));
        }
        try (InputStream is = new FileInputStream(csvFile)) {
            return importStudentsFromStream(is);
        } catch (IOException e) {
            return new ImportResult(0, 0, List.of("Failed to read CSV file: " + e.getMessage()));
        }
    }

    public ImportResult importStudentsFromStream(InputStream is) throws IOException {
        List<Student> students = loadStudents();
        Set<String> seenStudentIds = new HashSet<>();
        Set<String> seenRegNos = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();

        for (Student s : students) {
            if (s.getStudentId() != null) seenStudentIds.add(s.getStudentId().toLowerCase());
            if (!s.getRegistrationNumber().isEmpty()) seenRegNos.add(s.getRegistrationNumber().toLowerCase());
            if (s.getUsername() != null) seenUsernames.add(s.getUsername().toLowerCase());
        }
        for (Faculty f : loadFaculty()) {
            if (f.getUsername() != null) seenUsernames.add(f.getUsername().toLowerCase());
        }
        for (User u : loadUsers()) {
            if (u.getUsername() != null) seenUsernames.add(u.getUsername().toLowerCase());
        }

        int imported = 0;
        int skipped = 0;
        List<String> skippedReasons = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            boolean headerProcessed = false;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                List<String> cols = parseCsvLine(line);
                if (cols.size() < 3) continue;

                String firstCol = cols.get(0).replace("\uFEFF", "").trim();
                if (!headerProcessed && firstCol.equalsIgnoreCase("Student ID")) {
                    headerProcessed = true;
                    continue;
                }
                headerProcessed = true;

                // Preserve exact Student ID, Name (capitalization/spacing/punctuation), Registration Number, Email, and Section
                String studentId = firstCol;
                String studentName = cols.get(1);
                String regNumber = cols.get(2).trim();
                String email = (cols.size() >= 4 && !cols.get(3).trim().isEmpty())
                        ? cols.get(3).trim() : Student.buildInstitutionalEmail(studentId);
                String section = (cols.size() >= 5 && !cols.get(4).trim().isEmpty())
                        ? cols.get(4).trim() : "69_N";

                if (studentId.isEmpty() || studentName.isEmpty() || regNumber.isEmpty()) {
                    skipped++;
                    skippedReasons.add("Skipped incomplete row: " + line);
                    continue;
                }
                if (seenStudentIds.contains(studentId.toLowerCase())) {
                    skipped++;
                    skippedReasons.add("Duplicate Student ID skipped: " + studentId);
                    continue;
                }
                if (seenRegNos.contains(regNumber.toLowerCase())) {
                    skipped++;
                    skippedReasons.add("Duplicate Registration Number skipped: " + regNumber);
                    continue;
                }
                if (seenUsernames.contains(studentId.toLowerCase())) {
                    skipped++;
                    skippedReasons.add("Username conflict skipped: " + studentId);
                    continue;
                }

                String immutableUserId = "USTU-" + studentId;
                int suffix = 1;
                while (findStudentById(immutableUserId) != null) {
                    immutableUserId = "USTU-" + studentId + "-" + (suffix++);
                }

                Student st = new Student(
                        immutableUserId,
                        studentName,
                        studentId,
                        studentId,   // Student ID is the initial hashed demo password
                        email,
                        studentId,
                        regNumber,
                        section,
                        "CSE",
                        3
                );
                st.setMustChangePassword(true);
                students.add(st);

                seenStudentIds.add(studentId.toLowerCase());
                seenRegNos.add(regNumber.toLowerCase());
                seenUsernames.add(studentId.toLowerCase());
                imported++;
            }
        }

        if (imported > 0) {
            saveStudents(students);
        }
        return new ImportResult(imported, skipped, skippedReasons);
    }

    private static List<String> parseCsvLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                inQuotes = !inQuotes;
            } else if (ch == ',' && !inQuotes) {
                fields.add(current.toString());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        fields.add(current.toString());
        return fields;
    }

    // ============================================================
    //  REPORTING & ANALYTICS QUERIES
    // ============================================================

    public int getTotalEnrollments() {
        List<Enrollment> enrollments = loadEnrollments();
        if (!enrollments.isEmpty()) return enrollments.size();
        int total = 0;
        for (Student s : loadStudents()) {
            total += s.getEnrolledCourseIds().size();
        }
        return total;
    }

    public int getTotalFinalizedResults() {
        int total = 0;
        for (ExamResult r : loadExamResults()) {
            if (r.isFinalized()) total++;
        }
        return total;
    }

    public double getAverageStudentCGPA() {
        List<Student> students = loadStudents();
        List<Course> courses = loadCourses();
        Map<String, Course> courseMap = new HashMap<>();
        for (Course c : courses) courseMap.put(c.getCourseId(), c);

        Map<String, List<ExamResult>> resultsByStudent = new HashMap<>();
        for (ExamResult r : loadExamResults()) {
            resultsByStudent.computeIfAbsent(r.getStudentUserId(), k -> new ArrayList<>()).add(r);
        }

        double sum = 0.0;
        int count = 0;
        for (Student s : students) {
            List<ExamResult> list = resultsByStudent.getOrDefault(s.getUserId(), List.of());
            double wPts = 0.0;
            double creds = 0.0;
            for (ExamResult er : list) {
                Course c = courseMap.get(er.getCourseId());
                if (c != null && er.isFinalized() && er.getGradePoint() != null) {
                    wPts += er.getGradePoint() * c.getCredit();
                    creds += c.getCredit();
                }
            }
            if (creds > 0.0) {
                sum += (wPts / creds);
                count++;
            }
        }
        return count > 0 ? sum / count : 0.0;
    }

    public double getHighestStudentCGPA() {
        List<Student> students = loadStudents();
        List<Course> courses = loadCourses();
        Map<String, Course> courseMap = new HashMap<>();
        for (Course c : courses) courseMap.put(c.getCourseId(), c);

        Map<String, List<ExamResult>> resultsByStudent = new HashMap<>();
        for (ExamResult r : loadExamResults()) {
            resultsByStudent.computeIfAbsent(r.getStudentUserId(), k -> new ArrayList<>()).add(r);
        }

        double max = 0.0;
        for (Student s : students) {
            List<ExamResult> list = resultsByStudent.getOrDefault(s.getUserId(), List.of());
            double wPts = 0.0;
            double creds = 0.0;
            for (ExamResult er : list) {
                Course c = courseMap.get(er.getCourseId());
                if (c != null && er.isFinalized() && er.getGradePoint() != null) {
                    wPts += er.getGradePoint() * c.getCredit();
                    creds += c.getCredit();
                }
            }
            if (creds > 0.0) {
                double cgpa = wPts / creds;
                if (cgpa > max) max = cgpa;
            }
        }
        return max;
    }

    public double getTotalCourseCredits() {
        double total = 0.0;
        for (Course c : loadCourses()) total += c.getCredit();
        return total;
    }

    public int getAssignedCoursesCount() {
        int count = 0;
        for (Course c : loadCourses()) {
            if (c.hasFacultyAssigned()) count++;
        }
        return count;
    }

    public int getCourseEnrolledCount(String courseId) {
        return getStudentsForCourse(courseId).size();
    }

    public int getCourseFinalizedCount(String courseId) {
        int count = 0;
        for (ExamResult r : loadExamResults()) {
            if (courseId.equals(r.getCourseId()) && r.isFinalized()) count++;
        }
        return count;
    }

    public Double getCourseAveragePercentage(String courseId) {
        double sum = 0.0;
        int count = 0;
        for (ExamResult r : loadExamResults()) {
            if (courseId.equals(r.getCourseId()) && r.isFinalized()) {
                Double pct = r.getPercentage();
                if (pct != null) {
                    sum += pct;
                    count++;
                }
            }
        }
        return count > 0 ? sum / count : null;
    }

    public Double getCourseAverageAttendance(String courseId) {
        double sum = 0.0;
        int count = 0;
        for (Attendance a : loadAttendanceRecords()) {
            if (courseId.equals(a.getCourseId()) && a.getTotalClasses() > 0) {
                sum += a.getAttendancePercentage();
                count++;
            }
        }
        return count > 0 ? sum / count : null;
    }

    public Map<String, Integer> getGradeDistribution() {
        String[] grades = {"A+", "A", "A-", "B+", "B", "B-", "C+", "C", "D", "F"};
        Map<String, Integer> dist = new LinkedHashMap<>();
        for (String g : grades) dist.put(g, 0);

        for (ExamResult r : loadExamResults()) {
            if (r.isFinalized()) {
                String grade = r.getLetterGrade();
                dist.put(grade, dist.getOrDefault(grade, 0) + 1);
            }
        }
        return dist;
    }

    public Map<String, Integer> getStudentCountBySection() {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (Student s : loadStudents()) {
            String sec = s.getSection();
            map.put(sec, map.getOrDefault(sec, 0) + 1);
        }
        return map;
    }

    // ============================================================
    //  STUDENT-FACULTY ONE-TO-ONE MESSAGING (messages.dat)
    // ============================================================

    /**
     * Resolves any user account (Student, Faculty, or Admin) by immutable userId.
     */
    public User findUserAccountById(String userId) {
        if (userId == null || userId.trim().isEmpty()) return null;
        Student student = findStudentById(userId);
        if (student != null) return student;
        Faculty faculty = findFacultyById(userId);
        if (faculty != null) return faculty;
        for (User u : loadUsers()) {
            if (userId.equals(u.getUserId())) return u;
        }
        return null;
    }

    /**
     * Role-based messaging policy: ONLY Student <-> Faculty one-to-one messaging is allowed.
     */
    public boolean canUsersMessage(String userAId, String userBId) {
        if (userAId == null || userBId == null || userAId.equals(userBId)) {
            return false;
        }
        User a = findUserAccountById(userAId);
        User b = findUserAccountById(userBId);
        if (a == null || b == null) {
            return false;
        }
        return (a instanceof Student && b instanceof Faculty)
                || (a instanceof Faculty && b instanceof Student);
    }

    /**
     * Verifies both participant authorization and Student-Faculty role pairing.
     */
    public boolean isAuthorizedToViewConversation(String requesterUserId, String userAId, String userBId) {
        if (requesterUserId == null || userAId == null || userBId == null) {
            return false;
        }
        boolean isParticipant = requesterUserId.equals(userAId) || requesterUserId.equals(userBId);
        return isParticipant && canUsersMessage(userAId, userBId);
    }

    public synchronized void saveMessages(List<Message> messages) {
        try {
            saveListStrict(messages, MESSAGES_FILE);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save messages to storage: " + e.getMessage(), e);
        }
    }

    public synchronized List<Message> loadMessages() {
        try {
            return loadListStrict(MESSAGES_FILE);
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("Failed to read messages from storage: " + e.getMessage(), e);
        }
    }

    /**
     * Sends a persistent private message between an authorized Student and Faculty member.
     */
    public synchronized Message sendMessage(String senderUserId, String receiverUserId, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty.");
        }
        String trimmedContent = content.trim();
        if (trimmedContent.length() > 2000) {
            throw new IllegalArgumentException("Message cannot exceed 2000 characters.");
        }
        if (!canUsersMessage(senderUserId, receiverUserId)) {
            throw new SecurityException("Unauthorized messaging action: only Student <-> Faculty conversations are permitted.");
        }

        List<Message> allMessages = loadMessages();
        String msgId = "MSG-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Message message = new Message(msgId, senderUserId, receiverUserId, trimmedContent);
        allMessages.add(message);
        saveMessages(allMessages);
        return message;
    }

    /**
     * Returns chronologically sorted messages between viewerUserId and partnerUserId,
     * enforcing Student <-> Faculty access rules.
     */
    public synchronized List<Message> getConversation(String viewerUserId, String partnerUserId) {
        if (!canUsersMessage(viewerUserId, partnerUserId)) {
            throw new SecurityException("Access denied: not authorized to view this conversation.");
        }
        List<Message> conversation = new ArrayList<>();
        for (Message m : loadMessages()) {
            if (m.isInConversation(viewerUserId, partnerUserId)) {
                conversation.add(m);
            }
        }
        conversation.sort(Message::compareChronological);
        return conversation;
    }

    /**
     * Returns chronologically sorted messages between userA and userB on behalf of requesterUserId.
     * Prevents non-participants and unauthorized roles from reading private chats.
     */
    public synchronized List<Message> getConversation(String requesterUserId, String userAId, String userBId) {
        if (!isAuthorizedToViewConversation(requesterUserId, userAId, userBId)) {
            throw new SecurityException("Access denied: user " + requesterUserId
                    + " is not authorized to view conversation between " + userAId + " and " + userBId + ".");
        }
        String partnerId = requesterUserId.equals(userAId) ? userBId : userAId;
        return getConversation(requesterUserId, partnerId);
    }

    /**
     * Groups all authorized conversations for userId keyed by partner userId,
     * ordered by latest message timestamp descending.
     */
    public synchronized Map<String, List<Message>> getConversationsForUser(String userId) {
        User me = findUserAccountById(userId);
        if (!(me instanceof Student || me instanceof Faculty)) {
            return Collections.emptyMap();
        }

        Map<String, List<Message>> grouped = new HashMap<>();
        for (Message m : loadMessages()) {
            if (userId.equals(m.getSenderUserId()) || userId.equals(m.getReceiverUserId())) {
                String partnerId = m.otherParticipant(userId);
                if (canUsersMessage(userId, partnerId)) {
                    grouped.computeIfAbsent(partnerId, k -> new ArrayList<>()).add(m);
                }
            }
        }

        List<Map.Entry<String, List<Message>>> entries = new ArrayList<>(grouped.entrySet());
        for (Map.Entry<String, List<Message>> e : entries) {
            e.getValue().sort(Message::compareChronological);
        }
        entries.sort((e1, e2) -> {
            List<Message> l1 = e1.getValue();
            List<Message> l2 = e2.getValue();
            Message last1 = l1.get(l1.size() - 1);
            Message last2 = l2.get(l2.size() - 1);
            return Message.compareChronological(last2, last1);
        });

        Map<String, List<Message>> ordered = new LinkedHashMap<>();
        for (Map.Entry<String, List<Message>> e : entries) {
            ordered.put(e.getKey(), e.getValue());
        }
        return ordered;
    }

    public synchronized Message getLastMessage(String viewerUserId, String partnerUserId) {
        List<Message> msgs = getConversation(viewerUserId, partnerUserId);
        return msgs.isEmpty() ? null : msgs.get(msgs.size() - 1);
    }

    public synchronized int getUnreadCount(String userId) {
        if (userId == null) return 0;
        User me = findUserAccountById(userId);
        if (!(me instanceof Student || me instanceof Faculty)) return 0;

        int unread = 0;
        for (Message m : loadMessages()) {
            if (userId.equals(m.getReceiverUserId()) && !m.isRead()
                    && canUsersMessage(userId, m.getSenderUserId())) {
                unread++;
            }
        }
        return unread;
    }

    public synchronized int getUnreadCountFrom(String myUserId, String otherUserId) {
        if (!canUsersMessage(myUserId, otherUserId)) {
            return 0;
        }
        int unread = 0;
        for (Message m : loadMessages()) {
            if (myUserId.equals(m.getReceiverUserId())
                    && otherUserId.equals(m.getSenderUserId())
                    && !m.isRead()) {
                unread++;
            }
        }
        return unread;
    }

    public synchronized int markConversationRead(String myUserId, String otherUserId) {
        if (!canUsersMessage(myUserId, otherUserId)) {
            throw new SecurityException("Access denied: cannot modify read status for unauthorized conversation.");
        }
        List<Message> allMessages = loadMessages();
        int marked = 0;
        Set<String> readAnnouncementIds = new HashSet<>();
        for (Message m : allMessages) {
            if (myUserId.equals(m.getReceiverUserId())
                    && otherUserId.equals(m.getSenderUserId())
                    && !m.isRead()) {
                m.setRead(true);
                marked++;
                if (Message.TYPE_ACADEMIC_ANNOUNCEMENT.equals(m.getMessageType())
                        && m.getReferenceId() != null) {
                    readAnnouncementIds.add(m.getReferenceId());
                }
            }
        }
        if (marked > 0) {
            saveMessages(allMessages);
            if (!readAnnouncementIds.isEmpty()) {
                markNotificationsReadByAnnouncements(myUserId, readAnnouncementIds);
            }
        }
        return marked;
    }

    /**
     * Returns allowed opposite-role contacts for messaging, filtered by search keyword
     * (name/department/course for Student; name/Student ID/reg/section for Faculty),
     * ordered with unread & most recent conversations first, then alphabetically.
     */
    public synchronized List<User> getAllowedMessagingContacts(User currentUser, String keyword) {
        if (currentUser == null) return Collections.emptyList();
        String kw = keyword != null ? keyword.trim().toLowerCase() : "";

        Map<String, List<Message>> convMap = getConversationsForUser(currentUser.getUserId());
        List<User> contacts = new ArrayList<>();

        if (currentUser instanceof Student) {
            List<Course> allCourses = loadCourses();
            for (Faculty f : loadFaculty()) {
                if (kw.isEmpty() || f.matchesSearch(kw) || facultyCourseMatchesKeyword(f, allCourses, kw)) {
                    contacts.add(f);
                }
            }
        } else if (currentUser instanceof Faculty) {
            for (Student s : loadStudents()) {
                if (kw.isEmpty() || s.matchesSearch(kw)) {
                    contacts.add(s);
                }
            }
        }

        contacts.sort((u1, u2) -> {
            List<Message> c1 = convMap.get(u1.getUserId());
            List<Message> c2 = convMap.get(u2.getUserId());
            boolean has1 = c1 != null && !c1.isEmpty();
            boolean has2 = c2 != null && !c2.isEmpty();
            if (has1 && !has2) return -1;
            if (!has1 && has2) return 1;
            if (has1 && has2) {
                Message m1 = c1.get(c1.size() - 1);
                Message m2 = c2.get(c2.size() - 1);
                int cmp = Message.compareChronological(m2, m1);
                if (cmp != 0) return cmp;
            }
            String n1 = u1.getName() != null ? u1.getName() : "";
            String n2 = u2.getName() != null ? u2.getName() : "";
            return n1.compareToIgnoreCase(n2);
        });
        return contacts;
    }

    private boolean facultyCourseMatchesKeyword(Faculty f, List<Course> courses, String kw) {
        for (Course c : courses) {
            boolean teaches = (c.getFacultyUserId() != null && !c.getFacultyUserId().isEmpty())
                    ? Objects.equals(f.getUserId(), c.getFacultyUserId())
                    : (f.getFacultyId() != null && Objects.equals(f.getFacultyId(), c.getFacultyId()));
            if (teaches && c.matchesSearch(kw)) {
                return true;
            }
        }
        return false;
    }

    public synchronized void deleteMessagesForUser(String userId) {
        if (userId == null) return;
        try {
            List<Message> all = loadMessages();
            if (all.removeIf(m -> userId.equals(m.getSenderUserId()) || userId.equals(m.getReceiverUserId()))) {
                saveMessages(all);
            }
        } catch (IllegalStateException e) {
            System.err.println("Warning: could not clean up messages for " + userId + ": " + e.getMessage());
        }
    }

    /**
     * Edits an existing message in place (preserving messageId, participants, original timestamp,
     * and recording audit history). Only the original sender may edit their own message.
     */
    public synchronized Message editMessage(String requesterUserId, String messageId, String newContent) {
        if (requesterUserId == null || messageId == null) {
            throw new IllegalArgumentException("Requester and message ID are required.");
        }
        if (newContent == null || newContent.trim().isEmpty()) {
            throw new IllegalArgumentException("Edited message cannot be empty.");
        }
        String trimmed = newContent.trim();
        if (trimmed.length() > 2000) {
            throw new IllegalArgumentException("Message cannot exceed 2000 characters.");
        }

        List<Message> all = loadMessages();
        for (Message m : all) {
            if (Objects.equals(messageId, m.getMessageId())) {
                if (!Objects.equals(requesterUserId, m.getSenderUserId())
                        || !canUsersMessage(m.getSenderUserId(), m.getReceiverUserId())) {
                    throw new SecurityException("Permission denied: you can only edit messages you personally sent.");
                }
                if (m.isStructuredSystemMessage()) {
                    throw new SecurityException("Structured academic scheduling notifications cannot be edited.");
                }
                if (!Objects.equals(trimmed, m.getContent())) {
                    m.applyEdit(trimmed);
                    saveMessages(all);
                }
                return m;
            }
        }
        throw new IllegalArgumentException("Message not found (it may have already been deleted).");
    }

    /**
     * Deletes a message persistently from storage. Only the original sender may delete their own message.
     */
    public synchronized void deleteMessage(String requesterUserId, String messageId) {
        if (requesterUserId == null || messageId == null) {
            throw new IllegalArgumentException("Requester and message ID are required.");
        }
        List<Message> all = loadMessages();
        Message target = null;
        for (Message m : all) {
            if (Objects.equals(messageId, m.getMessageId())) {
                target = m;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Message not found (it may have already been deleted).");
        }
        if (!Objects.equals(requesterUserId, target.getSenderUserId())
                || !canUsersMessage(target.getSenderUserId(), target.getReceiverUserId())) {
            throw new SecurityException("Permission denied: you can only delete messages you personally sent.");
        }
        all.remove(target);
        saveMessages(all);
    }

    // ============================================================
    //  THEME PREFERENCES (PER-USER PERSISTENT LIGHT / DARK MODE)
    // ============================================================

    @SuppressWarnings("unchecked")
    public synchronized Map<String, String> loadThemePreferences() {
        File file = new File(dataPath(THEME_PREFS_FILE));
        if (!file.exists() || file.length() == 0) {
            return new HashMap<>();
        }
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            Object obj = ois.readObject();
            if (obj instanceof Map) {
                return new HashMap<>((Map<String, String>) obj);
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Warning: could not load theme preferences: " + e.getMessage());
        }
        return new HashMap<>();
    }

    public synchronized void saveThemePreference(String userId, String themeMode) {
        if (userId == null || userId.trim().isEmpty()) return;
        String normalized = "DARK".equalsIgnoreCase(themeMode) ? "DARK" : "LIGHT";
        createDataDirectory();
        Map<String, String> prefs = loadThemePreferences();
        prefs.put(userId.trim(), normalized);
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(dataPath(THEME_PREFS_FILE)))) {
            oos.writeObject(prefs);
            DATA_VERSION.incrementAndGet();
        } catch (IOException e) {
            System.err.println("Warning: could not save theme preference: " + e.getMessage());
        }
    }

    public synchronized String getThemePreference(String userId) {
        if (userId == null || userId.trim().isEmpty()) return "LIGHT";
        String val = loadThemePreferences().get(userId.trim());
        return "DARK".equalsIgnoreCase(val) ? "DARK" : "LIGHT";
    }

    // ============================================================
    //  MODULE 1: SEMESTER-WISE FACULTY ROUTINE MANAGEMENT
    // ============================================================

    public synchronized List<FacultyRoutine> loadRoutines() {
        return loadList(ROUTINES_FILE);
    }

    public synchronized void saveRoutines(List<FacultyRoutine> routines) {
        saveList(routines, ROUTINES_FILE);
    }

    public synchronized List<RoutineClassSlot> loadRoutineSlots() {
        return loadList(ROUTINE_SLOTS_FILE);
    }

    public synchronized void saveRoutineSlots(List<RoutineClassSlot> slots) {
        saveList(slots, ROUTINE_SLOTS_FILE);
    }

    public synchronized List<FacultyRoutine> getRoutinesForFaculty(String facultyUserId) {
        List<FacultyRoutine> result = new ArrayList<>();
        if (facultyUserId == null) return result;
        Faculty fac = findFacultyById(facultyUserId);
        for (FacultyRoutine r : loadRoutines()) {
            String pub = r.getPublicationStatus();
            if ("DRAFT".equalsIgnoreCase(pub) || "ARCHIVED".equalsIgnoreCase(pub)) continue;
            if (matchesFacultySlot(r.getFacultyUserId(), null, r.getFacultyName(), facultyUserId, fac)) {
                result.add(r);
            }
        }
        return result;
    }

    public synchronized List<RoutineClassSlot> getRoutineSlotsForRoutine(String routineId) {
        List<RoutineClassSlot> result = new ArrayList<>();
        if (routineId == null) return result;
        for (RoutineClassSlot s : loadRoutineSlots()) {
            if (Objects.equals(routineId, s.getRoutineId())) {
                result.add(s);
            }
        }
        return result;
    }

    public synchronized List<RoutineClassSlot> getRoutineSlotsForFaculty(String facultyUserId, String semesterFilter) {
        List<RoutineClassSlot> result = new ArrayList<>();
        if (facultyUserId == null) return result;
        Faculty fac = findFacultyById(facultyUserId);
        String sem = semesterFilter != null ? semesterFilter.trim() : "";
        for (RoutineClassSlot s : loadRoutineSlots()) {
            if (!s.isPublishedActive()) continue;
            if (!matchesFacultySlot(s.getFacultyUserId(), null, s.getFacultyName(), facultyUserId, fac)) continue;
            if (!sem.isEmpty() && !"All Semesters".equalsIgnoreCase(sem)
                    && (s.getSemester() == null || !sem.equalsIgnoreCase(s.getSemester().trim()))) {
                continue;
            }
            result.add(s);
        }
        return result;
    }

    public synchronized FacultyRoutine findRoutineById(String routineId) {
        if (routineId == null) return null;
        for (FacultyRoutine r : loadRoutines()) {
            if (Objects.equals(routineId, r.getRoutineId())) return r;
        }
        return null;
    }

    private String copyRoutineFileToStorage(String routineId, File sourceFile) throws IOException {
        if (sourceFile == null) return "";
        if (!RoutineFileParser.isSupportedRoutineFile(sourceFile)) {
            throw new IllegalArgumentException("Unsupported or missing routine file. Supported formats: PDF, Excel (.xlsx/.xls), Images (.png/.jpg), CSV, TXT.");
        }
        File dir = new File(dataPath(ROUTINES_UPLOAD_DIR));
        if (!dir.exists()) dir.mkdirs();
        String safeName = sourceFile.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dest = dir.toPath().resolve(routineId + "_" + safeName);
        Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
        return dest.toString();
    }

    /**
     * Uploads or creates a semester-wise FacultyRoutine with proper FK resolution.
     * Binary PDF/Excel/Image uploads cleanly enter NEEDS_VERIFICATION until Admin adds/verifies class slots,
     * unless verified initial slots are provided directly.
     */
    public synchronized FacultyRoutine uploadOrCreateRoutine(String adminUserId,
                                                             String department,
                                                             String semester,
                                                             String section,
                                                             String courseId,
                                                             String facultyUserId,
                                                             File sourceFile,
                                                             String notes,
                                                             List<RoutineClassSlot> initialVerifiedSlots) throws IOException {
        if (semester == null || semester.trim().isEmpty()) {
            throw new IllegalArgumentException("Semester is required (e.g. Spring 2026).");
        }
        if (section == null || section.trim().isEmpty()) {
            throw new IllegalArgumentException("Section is required (e.g. 69_N).");
        }
        Course course = findCourseById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("Selected course does not exist.");
        }
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new IllegalArgumentException("Selected faculty member does not exist.");
        }
        if (sourceFile != null && !RoutineFileParser.isSupportedRoutineFile(sourceFile)) {
            throw new IllegalArgumentException("Unsupported routine file format. Supported: PDF, Excel (.xlsx/.xls), Images (.png/.jpg), CSV, TXT.");
        }

        String routineId = "RTN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        String dept = (department != null && !department.trim().isEmpty())
                ? department.trim()
                : (faculty.getDepartment() != null && !faculty.getDepartment().trim().isEmpty() ? faculty.getDepartment() : "CSE");
        String fileType = sourceFile != null ? RoutineFileParser.detectFileType(sourceFile.getName()) : "MANUAL";
        String storedPath = sourceFile != null ? copyRoutineFileToStorage(routineId, sourceFile) : "";
        String fileName = sourceFile != null ? sourceFile.getName() : "Admin Schedule Entry";

        List<RoutineClassSlot> extracted = new ArrayList<>();
        if (sourceFile != null) {
            extracted.addAll(RoutineFileParser.parseTextScheduleFile(
                    sourceFile, routineId, course.getCourseId(), course.getCourseCode(),
                    faculty.getUserId(), semester.trim(), section.trim()));
        }
        if (initialVerifiedSlots != null) {
            for (RoutineClassSlot manual : initialVerifiedSlots) {
                if (manual == null) continue;
                String sid = (manual.getSlotId() != null && !manual.getSlotId().isEmpty())
                        ? manual.getSlotId()
                        : "SLT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
                extracted.add(new RoutineClassSlot(
                        sid, routineId, course.getCourseId(), course.getCourseCode(), faculty.getUserId(),
                        semester.trim(), section.trim(), manual.getDayOfWeek(), manual.getSpecificDate(),
                        manual.getEffectiveFrom(), manual.getEffectiveTo(),
                        manual.getStartTime(), manual.getEndTime(), manual.getRoom(), true));
            }
        }

        String status;
        if (initialVerifiedSlots != null && !initialVerifiedSlots.isEmpty()) {
            status = FacultyRoutine.STATUS_VERIFIED;
        } else if (!extracted.isEmpty()) {
            status = FacultyRoutine.STATUS_EXTRACTED;
        } else {
            status = FacultyRoutine.STATUS_NEEDS_VERIFICATION;
        }

        FacultyRoutine routine = new FacultyRoutine(
                routineId, dept, semester.trim(), section.trim(),
                course.getCourseId(), course.getCourseCode(), course.getCourseName(),
                faculty.getUserId(), faculty.getName(),
                fileName, fileType, storedPath, status, adminUserId, notes != null ? notes.trim() : "");

        List<FacultyRoutine> allRoutines = loadRoutines();
        allRoutines.add(routine);
        saveRoutines(allRoutines);

        if (!extracted.isEmpty()) {
            List<RoutineClassSlot> allSlots = loadRoutineSlots();
            allSlots.addAll(extracted);
            saveRoutineSlots(allSlots);
        }
        return routine;
    }

    /**
     * Replaces routine metadata / uploaded file and updates linked slots consistently.
     */
    public synchronized FacultyRoutine replaceOrUpdateRoutine(String routineId,
                                                              String department,
                                                              String semester,
                                                              String section,
                                                              String courseId,
                                                              String facultyUserId,
                                                              File replacementFile,
                                                              String notes) throws IOException {
        List<FacultyRoutine> allRoutines = loadRoutines();
        FacultyRoutine target = null;
        for (FacultyRoutine r : allRoutines) {
            if (Objects.equals(routineId, r.getRoutineId())) {
                target = r;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Routine not found: " + routineId);
        }
        Course course = findCourseById(courseId);
        Faculty faculty = findFacultyById(facultyUserId);
        if (course == null || faculty == null) {
            throw new IllegalArgumentException("Valid Course and Faculty are required.");
        }

        target.setDepartment(department != null ? department.trim() : target.getDepartment());
        target.setSemester(semester != null && !semester.trim().isEmpty() ? semester.trim() : target.getSemester());
        target.setSection(section != null && !section.trim().isEmpty() ? section.trim() : target.getSection());
        target.setCourseId(course.getCourseId());
        target.setCourseCode(course.getCourseCode());
        target.setCourseName(course.getCourseName());
        target.setFacultyUserId(faculty.getUserId());
        target.setFacultyName(faculty.getName());
        if (notes != null) target.setNotes(notes.trim());
        target.setUpdatedAt(LocalDateTime.now().toString());

        List<RoutineClassSlot> allSlots = loadRoutineSlots();
        if (replacementFile != null) {
            if (!RoutineFileParser.isSupportedRoutineFile(replacementFile)) {
                throw new IllegalArgumentException("Unsupported routine file format.");
            }
            deleteStoredRoutineFileQuietly(target.getStoredFilePath());
            String storedPath = copyRoutineFileToStorage(routineId, replacementFile);
            target.setSourceFileName(replacementFile.getName());
            target.setSourceFileType(RoutineFileParser.detectFileType(replacementFile.getName()));
            target.setStoredFilePath(storedPath);

            allSlots.removeIf(s -> Objects.equals(routineId, s.getRoutineId()));
            List<RoutineClassSlot> parsed = RoutineFileParser.parseTextScheduleFile(
                    replacementFile, routineId, course.getCourseId(), course.getCourseCode(),
                    faculty.getUserId(), target.getSemester(), target.getSection());
            if (!parsed.isEmpty()) {
                allSlots.addAll(parsed);
                target.setExtractionStatus(FacultyRoutine.STATUS_EXTRACTED);
            } else {
                target.setExtractionStatus(FacultyRoutine.STATUS_NEEDS_VERIFICATION);
            }
        } else {
            // Propagate updated routine foreign keys to existing child schedule slots
            for (RoutineClassSlot s : allSlots) {
                if (Objects.equals(routineId, s.getRoutineId())) {
                    s.setCourseId(course.getCourseId());
                    s.setCourseCode(course.getCourseCode());
                    s.setFacultyUserId(faculty.getUserId());
                    s.setSemester(target.getSemester());
                    s.setSection(target.getSection());
                }
            }
        }

        saveRoutineSlots(allSlots);
        saveRoutines(allRoutines);
        return target;
    }

    public synchronized RoutineClassSlot addVerifiedRoutineSlot(String routineId,
                                                                DayOfWeek dayOfWeek,
                                                                String specificDate,
                                                                String effectiveFrom,
                                                                String effectiveTo,
                                                                String startTime,
                                                                String endTime,
                                                                String room) {
        FacultyRoutine routine = findRoutineById(routineId);
        if (routine == null) {
            throw new IllegalArgumentException("Routine not found: " + routineId);
        }
        if (dayOfWeek == null && (specificDate == null || specificDate.trim().isEmpty())) {
            throw new IllegalArgumentException("Select either a recurring Day of Week or a specific class date.");
        }
        if (startTime == null || startTime.trim().isEmpty()) {
            throw new IllegalArgumentException("Class start time is required.");
        }
        String cleanRoom = room != null && !room.trim().isEmpty() ? room.trim() : "TBD";

        String slotId = "SLT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        RoutineClassSlot slot = new RoutineClassSlot(
                slotId, routineId, routine.getCourseId(), routine.getCourseCode(),
                routine.getFacultyUserId(), routine.getSemester(), routine.getSection(),
                dayOfWeek, specificDate != null ? specificDate.trim() : "",
                effectiveFrom != null ? effectiveFrom.trim() : "",
                effectiveTo != null ? effectiveTo.trim() : "",
                startTime.trim(), endTime != null ? endTime.trim() : "", cleanRoom, true);

        List<RoutineClassSlot> slots = loadRoutineSlots();
        slots.add(slot);
        saveRoutineSlots(slots);

        markRoutineVerified(routineId);
        return slot;
    }

    public synchronized void updateRoutineSlot(RoutineClassSlot updated) {
        if (updated == null) return;
        List<RoutineClassSlot> slots = loadRoutineSlots();
        for (int i = 0; i < slots.size(); i++) {
            if (Objects.equals(updated.getSlotId(), slots.get(i).getSlotId())) {
                slots.set(i, updated);
                break;
            }
        }
        saveRoutineSlots(slots);
        markRoutineVerified(updated.getRoutineId());
    }

    public synchronized void deleteRoutineSlot(String slotId) {
        if (slotId == null) return;
        List<RoutineClassSlot> slots = loadRoutineSlots();
        String affectedRoutineId = null;
        for (RoutineClassSlot s : slots) {
            if (Objects.equals(slotId, s.getSlotId())) {
                affectedRoutineId = s.getRoutineId();
                break;
            }
        }
        if (slots.removeIf(s -> Objects.equals(slotId, s.getSlotId()))) {
            saveRoutineSlots(slots);
            if (affectedRoutineId != null && getRoutineSlotsForRoutine(affectedRoutineId).isEmpty()) {
                List<FacultyRoutine> routines = loadRoutines();
                for (FacultyRoutine r : routines) {
                    if (Objects.equals(affectedRoutineId, r.getRoutineId())) {
                        r.setExtractionStatus(FacultyRoutine.STATUS_NEEDS_VERIFICATION);
                        r.setUpdatedAt(LocalDateTime.now().toString());
                        break;
                    }
                }
                saveRoutines(routines);
            }
        }
    }

    private void markRoutineVerified(String routineId) {
        List<FacultyRoutine> routines = loadRoutines();
        for (FacultyRoutine r : routines) {
            if (Objects.equals(routineId, r.getRoutineId())) {
                r.setExtractionStatus(FacultyRoutine.STATUS_VERIFIED);
                r.setUpdatedAt(LocalDateTime.now().toString());
                break;
            }
        }
        saveRoutines(routines);
    }

    public synchronized void deleteRoutineSafely(String routineId) {
        if (routineId == null) return;
        List<FacultyRoutine> routines = loadRoutines();
        FacultyRoutine removed = null;
        for (FacultyRoutine r : routines) {
            if (Objects.equals(routineId, r.getRoutineId())) {
                removed = r;
                break;
            }
        }
        if (removed != null) {
            deleteStoredRoutineFileQuietly(removed.getStoredFilePath());
            routines.remove(removed);
            saveRoutines(routines);
        }
        List<RoutineClassSlot> slots = loadRoutineSlots();
        if (slots.removeIf(s -> Objects.equals(routineId, s.getRoutineId()))) {
            saveRoutineSlots(slots);
        }
    }

    private void deleteRoutinesForCourse(String courseId) {
        if (courseId == null) return;
        List<String> toDelete = new ArrayList<>();
        for (FacultyRoutine r : loadRoutines()) {
            if (courseId.equals(r.getCourseId())) toDelete.add(r.getRoutineId());
        }
        for (String rid : toDelete) deleteRoutineSafely(rid);
    }

    private void deleteRoutinesForFaculty(String facultyUserId) {
        if (facultyUserId == null) return;
        List<String> toDelete = new ArrayList<>();
        for (FacultyRoutine r : loadRoutines()) {
            if (facultyUserId.equals(r.getFacultyUserId())) toDelete.add(r.getRoutineId());
        }
        for (String rid : toDelete) deleteRoutineSafely(rid);
    }

    private void deleteStoredRoutineFileQuietly(String storedPath) {
        if (storedPath == null || storedPath.trim().isEmpty()) return;
        try {
            Files.deleteIfExists(Path.of(storedPath));
        } catch (IOException ignored) {
        }
    }

    /**
     * Checks uploaded and published/verified RoutineClassSlot entries STRICTLY without assuming class days.
     * Acts as the single source of truth shared across Master Routine publications, individual schedules,
     * Student/Faculty timetables, and Smart Quiz/Assignment Scheduling.
     */
    public synchronized List<RoutineClassSlot> findRegularClassSlots(String courseId,
                                                                     String facultyUserId,
                                                                     String section,
                                                                     String semester,
                                                                     LocalDate date) {
        List<RoutineClassSlot> matches = new ArrayList<>();
        if (courseId == null || section == null || date == null) return matches;

        Course course = findCourseById(courseId);
        Faculty faculty = facultyUserId != null ? findFacultyById(facultyUserId) : null;
        String[] reqPair = parseBatchAndSection(section);
        String reqBatch = reqPair[0];
        String reqSec = reqPair[1];
        String cleanSem = semester != null ? semester.trim() : "";

        for (RoutineClassSlot s : loadRoutineSlots()) {
            if (!s.matchesDate(date)) continue;

            boolean courseMatch = Objects.equals(courseId, s.getCourseId())
                    || (course != null && s.getCourseCode() != null && course.getCourseCode() != null
                    && normalizeCodeToken(course.getCourseCode()).equals(normalizeCodeToken(s.getCourseCode())));
            if (!courseMatch) continue;

            if (facultyUserId != null && !matchesFacultySlot(s.getFacultyUserId(), null, s.getFacultyName(), facultyUserId, faculty)) {
                continue;
            }
            if (!matchesSlotToRequestedSection(s, reqBatch, reqSec, section)) continue;
            if (!cleanSem.isEmpty() && s.getSemester() != null && !s.getSemester().trim().isEmpty()
                    && !cleanSem.equalsIgnoreCase(s.getSemester().trim())
                    && !s.getSemester().trim().toLowerCase(Locale.ROOT).startsWith(cleanSem.toLowerCase(Locale.ROOT))) {
                continue;
            }
            matches.add(s);
        }
        return matches;
    }

    public synchronized boolean isRegularClassDate(String courseId, String facultyUserId,
                                                   String section, String semester, LocalDate date) {
        return !findRegularClassSlots(courseId, facultyUserId, section, semester, date).isEmpty();
    }

    // ============================================================
    //  MODULE 4: SECTION CR & CO-CR DESIGNATION MANAGEMENT
    // ============================================================

    public synchronized List<SectionDesignation> loadSectionDesignations() {
        return loadList(DESIGNATIONS_FILE);
    }

    public synchronized void saveSectionDesignations(List<SectionDesignation> list) {
        saveList(list, DESIGNATIONS_FILE);
    }

    public synchronized SectionDesignation getSectionDesignation(String section) {
        if (section == null || section.trim().isEmpty()) return null;
        String clean = normalizeSectionStorageKey(section);
        String rawTrim = section.trim();
        for (SectionDesignation d : loadSectionDesignations()) {
            if (d.getSection() != null && (clean.equalsIgnoreCase(normalizeSectionStorageKey(d.getSection()))
                    || rawTrim.equalsIgnoreCase(d.getSection().trim()))) {
                return d;
            }
        }
        return null;
    }

    public synchronized String getStudentRoleInSection(String section, String studentUserId) {
        SectionDesignation d = getSectionDesignation(section);
        return d != null ? d.getRoleForStudent(studentUserId) : SectionDesignation.ROLE_NORMAL;
    }

    /** Returns formatted section-role badges held by this student (e.g. "CR (69_N)"). */
    public synchronized List<String> getStudentDesignationBadges(String studentUserId) {
        List<String> badges = new ArrayList<>();
        if (studentUserId == null) return badges;
        for (SectionDesignation d : loadSectionDesignations()) {
            String role = d.getRoleForStudent(studentUserId);
            if (!SectionDesignation.ROLE_NORMAL.equals(role)) {
                badges.add(role + " (" + d.getSection() + ")");
            }
        }
        return badges;
    }

    public synchronized boolean isDesignatedCrForSection(String section, String studentUserId) {
        return SectionDesignation.ROLE_CR.equals(getStudentRoleInSection(section, studentUserId));
    }

    public synchronized Student getDesignatedCrStudent(String section, String courseId) {
        SectionDesignation d = getSectionDesignation(section);
        if (d == null || d.getCrStudentUserId() == null) return null;
        Student cr = findStudentById(d.getCrStudentUserId());
        if (cr == null) return null;
        if (courseId != null && !getCoursesForStudent(cr.getUserId()).stream()
                .anyMatch(c -> Objects.equals(courseId, c.getCourseId()))) {
            return null;
        }
        return cr;
    }

    public synchronized Student getDesignatedCoCrStudent(String section) {
        SectionDesignation d = getSectionDesignation(section);
        if (d == null || d.getCoCrStudentUserId() == null) return null;
        return findStudentById(d.getCoCrStudentUserId());
    }

    public synchronized boolean isFacultyAuthorizedForSection(String facultyUserId, String section) {
        if (facultyUserId == null || section == null || section.trim().isEmpty()) return false;
        String[] pair = parseBatchAndSection(section);
        String reqBatch = pair[0];
        String reqSec = pair[1];

        for (Course c : getCoursesForFaculty(facultyUserId)) {
            if (sectionMatchesString(c.getCourseSection(), reqBatch, reqSec, section)) return true;
            for (Student s : getStudentsForCourse(c.getCourseId())) {
                if (matchesStudentToBatchSection(s, reqBatch, reqSec, section)) {
                    return true;
                }
            }
        }
        Faculty fac = findFacultyById(facultyUserId);
        for (RoutineClassSlot sl : loadRoutineSlots()) {
            if (!sl.isPublishedActive()) continue;
            if (!matchesFacultySlot(sl.getFacultyUserId(), null, sl.getFacultyName(), facultyUserId, fac)) continue;
            if (matchesSlotToRequestedSection(sl, reqBatch, reqSec, section)) return true;
        }
        return false;
    }

    public synchronized List<Student> getStudentsForCourseAndSection(String courseId, String section) {
        if (courseId == null || section == null || section.trim().isEmpty()) return List.of();
        Course course = findCourseById(courseId);
        if (course == null) return List.of();
        String[] pair = parseBatchAndSection(section);
        String reqBatch = pair[0];
        String reqSec = pair[1];

        List<Student> enrolled = getStudentsForCourse(courseId);
        List<Student> cohortMatches = new ArrayList<>();
        Set<String> distinctEnrolledCohorts = new HashSet<>();
        for (Student s : enrolled) {
            distinctEnrolledCohorts.add(normalizeSectionStorageKey(s.getSection()).toUpperCase(Locale.ROOT));
            if (matchesStudentToBatchSection(s, reqBatch, reqSec, section)) {
                cohortMatches.add(s);
            }
        }
        if (!cohortMatches.isEmpty()) {
            return cohortMatches;
        }
        // Only fall back to course-level legacy section (e.g., demo CSE222 [69_N1] where all 69_N students form 1 cohort)
        // if enrolled students don't split across multiple distinct sections.
        if (distinctEnrolledCohorts.size() <= 1
                && course.getCourseSection() != null
                && section.trim().equalsIgnoreCase(course.getCourseSection().trim())) {
            return enrolled;
        }
        return List.of();
    }

    /**
     * Designates CR, Co-CR, or NORMAL STUDENT strictly per section with faculty authorization
     * and preserves full audit history when assignments are created or replaced.
     */
    public synchronized SectionDesignation assignSectionRole(String facultyUserId,
                                                             String section,
                                                             String studentUserId,
                                                             String targetRole) {
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new SecurityException("Only authenticated Faculty members may manage section CR/Co-CR designations.");
        }
        if (section == null || section.trim().isEmpty()) {
            throw new IllegalArgumentException("Section is required.");
        }
        String cleanSec = section.trim();
        if (!isFacultyAuthorizedForSection(facultyUserId, cleanSec)) {
            throw new SecurityException("Access denied: you are not assigned to any course in section " + cleanSec + ".");
        }
        Student student = findStudentById(studentUserId);
        if (student == null) {
            throw new IllegalArgumentException("Selected student account was not found.");
        }
        boolean enrolledWithFaculty = false;
        for (Course c : getCoursesForFaculty(facultyUserId)) {
            for (Student s : getStudentsForCourseAndSection(c.getCourseId(), cleanSec)) {
                if (Objects.equals(s.getUserId(), studentUserId)) {
                    enrolledWithFaculty = true;
                    break;
                }
            }
            if (enrolledWithFaculty) break;
        }
        if (!enrolledWithFaculty) {
            throw new IllegalArgumentException("Student " + student.getName() + " is not enrolled in section " + cleanSec + " under your courses.");
        }

        String normalizedRole = targetRole != null ? targetRole.trim().toUpperCase(Locale.ROOT) : SectionDesignation.ROLE_NORMAL;
        if ("CO_CR".equals(normalizedRole) || "CO-CR".equals(normalizedRole)) {
            normalizedRole = SectionDesignation.ROLE_CO_CR;
        } else if (!SectionDesignation.ROLE_CR.equals(normalizedRole)) {
            normalizedRole = SectionDesignation.ROLE_NORMAL;
        }

        String storageSecKey = normalizeSectionStorageKey(cleanSec);
        List<SectionDesignation> all = loadSectionDesignations();
        SectionDesignation designation = null;
        for (SectionDesignation d : all) {
            if (d.getSection() != null && (storageSecKey.equalsIgnoreCase(normalizeSectionStorageKey(d.getSection()))
                    || cleanSec.equalsIgnoreCase(d.getSection().trim()))) {
                designation = d;
                break;
            }
        }
        if (designation == null) {
            designation = new SectionDesignation(storageSecKey);
            all.add(designation);
        }

        if (SectionDesignation.ROLE_CR.equals(normalizedRole)) {
            String prevCrId = designation.getCrStudentUserId();
            if (prevCrId != null && !prevCrId.equals(studentUserId)) {
                Student prev = findStudentById(prevCrId);
                designation.recordHistory(new SectionDesignation.HistoryEntry(
                        SectionDesignation.ROLE_NORMAL, prevCrId,
                        prev != null ? prev.getStudentId() : "-", prev != null ? prev.getName() : prevCrId,
                        facultyUserId, faculty.getName(), "Replaced as CR"));
            }
            if (Objects.equals(designation.getCoCrStudentUserId(), studentUserId)) {
                designation.setCoCrStudentUserId(null);
            }
            designation.setCrStudentUserId(studentUserId);
            designation.recordHistory(new SectionDesignation.HistoryEntry(
                    SectionDesignation.ROLE_CR, studentUserId, student.getStudentId(), student.getName(),
                    facultyUserId, faculty.getName(), "Designated as CR"));
        } else if (SectionDesignation.ROLE_CO_CR.equals(normalizedRole)) {
            String prevCoCrId = designation.getCoCrStudentUserId();
            if (prevCoCrId != null && !prevCoCrId.equals(studentUserId)) {
                Student prev = findStudentById(prevCoCrId);
                designation.recordHistory(new SectionDesignation.HistoryEntry(
                        SectionDesignation.ROLE_NORMAL, prevCoCrId,
                        prev != null ? prev.getStudentId() : "-", prev != null ? prev.getName() : prevCoCrId,
                        facultyUserId, faculty.getName(), "Replaced as Co-CR"));
            }
            if (Objects.equals(designation.getCrStudentUserId(), studentUserId)) {
                designation.setCrStudentUserId(null);
            }
            designation.setCoCrStudentUserId(studentUserId);
            designation.recordHistory(new SectionDesignation.HistoryEntry(
                    SectionDesignation.ROLE_CO_CR, studentUserId, student.getStudentId(), student.getName(),
                    facultyUserId, faculty.getName(), "Designated as Co-CR"));
        } else {
            boolean changed = false;
            if (Objects.equals(designation.getCrStudentUserId(), studentUserId)) {
                designation.setCrStudentUserId(null);
                changed = true;
            }
            if (Objects.equals(designation.getCoCrStudentUserId(), studentUserId)) {
                designation.setCoCrStudentUserId(null);
                changed = true;
            }
            if (changed) {
                designation.recordHistory(new SectionDesignation.HistoryEntry(
                        SectionDesignation.ROLE_NORMAL, studentUserId, student.getStudentId(), student.getName(),
                        facultyUserId, faculty.getName(), "Reset to Normal Student"));
            }
        }

        saveSectionDesignations(all);
        return designation;
    }

    private void removeStudentFromDesignations(String studentUserId) {
        if (studentUserId == null) return;
        List<SectionDesignation> all = loadSectionDesignations();
        boolean changed = false;
        for (SectionDesignation d : all) {
            if (Objects.equals(studentUserId, d.getCrStudentUserId())) {
                d.setCrStudentUserId(null);
                d.recordHistory(new SectionDesignation.HistoryEntry(
                        SectionDesignation.ROLE_NORMAL, studentUserId, "-", "Deleted Student",
                        "SYSTEM", "System", "Cleared CR upon student deletion"));
                changed = true;
            }
            if (Objects.equals(studentUserId, d.getCoCrStudentUserId())) {
                d.setCoCrStudentUserId(null);
                d.recordHistory(new SectionDesignation.HistoryEntry(
                        SectionDesignation.ROLE_NORMAL, studentUserId, "-", "Deleted Student",
                        "SYSTEM", "System", "Cleared Co-CR upon student deletion"));
                changed = true;
            }
        }
        if (changed) saveSectionDesignations(all);
    }

    // ============================================================
    //  MODULES 2, 3, 5, 7: SMART SCHEDULING, CR APPROVAL & NOTIFICATIONS
    // ============================================================

    public synchronized List<AcademicSchedulingRequest> loadSchedulingRequests() {
        return loadList(SCHEDULING_REQUESTS_FILE);
    }

    public synchronized void saveSchedulingRequests(List<AcademicSchedulingRequest> list) {
        saveList(list, SCHEDULING_REQUESTS_FILE);
    }

    public synchronized AcademicSchedulingRequest findSchedulingRequestById(String requestId) {
        if (requestId == null) return null;
        for (AcademicSchedulingRequest r : loadSchedulingRequests()) {
            if (Objects.equals(requestId, r.getRequestId())) return r;
        }
        return null;
    }

    public synchronized List<AcademicSchedulingRequest> getSchedulingRequestsForFaculty(String facultyUserId) {
        List<AcademicSchedulingRequest> out = new ArrayList<>();
        if (facultyUserId == null) return out;
        for (AcademicSchedulingRequest r : loadSchedulingRequests()) {
            if (Objects.equals(facultyUserId, r.getFacultyUserId())) out.add(r);
        }
        out.sort((a, b) -> {
            String ca = a.getCreatedAt() != null ? a.getCreatedAt() : "";
            String cb = b.getCreatedAt() != null ? b.getCreatedAt() : "";
            return cb.compareTo(ca);
        });
        return out;
    }

    public synchronized List<AcademicAnnouncement> loadAnnouncements() {
        return loadList(ANNOUNCEMENTS_FILE);
    }

    public synchronized void saveAnnouncements(List<AcademicAnnouncement> list) {
        saveList(list, ANNOUNCEMENTS_FILE);
    }

    public synchronized AcademicAnnouncement findAnnouncementById(String announcementId) {
        if (announcementId == null) return null;
        for (AcademicAnnouncement a : loadAnnouncements()) {
            if (Objects.equals(announcementId, a.getAnnouncementId())) return a;
        }
        return null;
    }

    public synchronized List<AcademicAnnouncement> getAnnouncementsForFaculty(String facultyUserId) {
        List<AcademicAnnouncement> out = new ArrayList<>();
        if (facultyUserId == null) return out;
        for (AcademicAnnouncement a : loadAnnouncements()) {
            if (Objects.equals(facultyUserId, a.getFacultyUserId())) out.add(a);
        }
        out.sort((a, b) -> {
            String pa = a.getPublishedAt() != null ? a.getPublishedAt() : "";
            String pb = b.getPublishedAt() != null ? b.getPublishedAt() : "";
            return pb.compareTo(pa);
        });
        return out;
    }

    public synchronized List<AcademicAnnouncement> getAnnouncementsForStudent(String studentUserId) {
        List<AcademicAnnouncement> out = new ArrayList<>();
        if (studentUserId == null) return out;
        Student student = findStudentById(studentUserId);
        if (student == null) return out;
        List<Course> myCourses = getCoursesForStudent(studentUserId);
        Set<String> courseIds = new HashSet<>();
        for (Course c : myCourses) courseIds.add(c.getCourseId());

        for (AcademicAnnouncement a : loadAnnouncements()) {
            if (courseIds.contains(a.getCourseId())) {
                List<Student> secStudents = getStudentsForCourseAndSection(a.getCourseId(), a.getSection());
                if (secStudents.stream().anyMatch(s -> Objects.equals(s.getUserId(), studentUserId))) {
                    out.add(a);
                }
            }
        }
        out.sort((a, b) -> {
            String pa = a.getPublishedAt() != null ? a.getPublishedAt() : "";
            String pb = b.getPublishedAt() != null ? b.getPublishedAt() : "";
            return pb.compareTo(pa);
        });
        return out;
    }

    public synchronized List<StudentNotification> loadNotifications() {
        return loadList(NOTIFICATIONS_FILE);
    }

    public synchronized void saveNotifications(List<StudentNotification> list) {
        saveList(list, NOTIFICATIONS_FILE);
    }

    public synchronized List<StudentNotification> getNotificationsForStudent(String studentUserId) {
        return getNotificationsForUser(studentUserId);
    }

    public synchronized List<StudentNotification> getNotificationsForUser(String userId) {
        List<StudentNotification> out = new ArrayList<>();
        if (userId == null) return out;
        for (StudentNotification n : loadNotifications()) {
            if (n.isOwnedBy(userId)) {
                out.add(n);
            }
        }
        out.sort((a, b) -> {
            String pa = a.getPublishedAt() != null ? a.getPublishedAt() : "";
            String pb = b.getPublishedAt() != null ? b.getPublishedAt() : "";
            return pb.compareTo(pa);
        });
        return out;
    }

    public synchronized int getUnreadNotificationCount(String userId) {
        if (userId == null) return 0;
        int count = 0;
        for (StudentNotification n : loadNotifications()) {
            if (n.isOwnedBy(userId) && !n.isRead()) {
                count++;
            }
        }
        return count;
    }

    public synchronized void markNotificationRead(String userId, String notificationId) {
        if (userId == null || notificationId == null) return;
        List<StudentNotification> all = loadNotifications();
        String announcementId = null;
        boolean changed = false;
        for (StudentNotification n : all) {
            if (Objects.equals(notificationId, n.getNotificationId())) {
                if (!n.isOwnedBy(userId)) {
                    throw new SecurityException("Access denied: you cannot update another user's notification.");
                }
                if (!n.isRead()) {
                    n.setRead(true);
                    announcementId = n.getAnnouncementId();
                    changed = true;
                }
                break;
            }
        }
        if (changed) {
            saveNotifications(all);
            if (announcementId != null) {
                markAnnouncementMessageRead(userId, announcementId);
            }
        }
    }

    public synchronized void markAllNotificationsRead(String userId) {
        if (userId == null) return;
        List<StudentNotification> all = loadNotifications();
        Set<String> announcementIds = new HashSet<>();
        boolean changed = false;
        for (StudentNotification n : all) {
            if (n.isOwnedBy(userId) && !n.isRead()) {
                n.setRead(true);
                if (n.getAnnouncementId() != null) announcementIds.add(n.getAnnouncementId());
                changed = true;
            }
        }
        if (changed) {
            saveNotifications(all);
            if (!announcementIds.isEmpty()) {
                markAnnouncementMessagesReadBatch(userId, announcementIds);
            }
        }
    }

    private void markNotificationsReadByAnnouncements(String userId, Set<String> announcementIds) {
        List<StudentNotification> all = loadNotifications();
        boolean changed = false;
        for (StudentNotification n : all) {
            if (n.isOwnedBy(userId)
                    && !n.isRead() && announcementIds.contains(n.getAnnouncementId())) {
                n.setRead(true);
                changed = true;
            }
        }
        if (changed) saveNotifications(all);
    }

    private void markAnnouncementMessageRead(String receiverUserId, String announcementId) {
        markAnnouncementMessagesReadBatch(receiverUserId, Set.of(announcementId));
    }

    private void markAnnouncementMessagesReadBatch(String receiverUserId, Set<String> announcementIds) {
        List<Message> all = loadMessages();
        boolean changed = false;
        for (Message m : all) {
            if (Objects.equals(receiverUserId, m.getReceiverUserId())
                    && !m.isRead()
                    && Message.TYPE_ACADEMIC_ANNOUNCEMENT.equals(m.getMessageType())
                    && announcementIds.contains(m.getReferenceId())) {
                m.setRead(true);
                changed = true;
            }
        }
        if (changed) saveMessages(all);
    }

    private void deleteNotificationsForStudent(String studentUserId) {
        deleteNotificationsForUser(studentUserId);
    }

    private void deleteNotificationsForUser(String userId) {
        if (userId == null) return;
        List<StudentNotification> all = loadNotifications();
        if (all.removeIf(n -> n.isOwnedBy(userId))) {
            saveNotifications(all);
        }
    }

    /**
     * Submits a Quiz, Assignment, or Academic Announcement through Smart Routine Checking:
     * - Scenario A (Regular Class Date in uploaded & verified routine): Publishes immediately and notifies enrolled section students.
     * - Scenario B (Non-Class Date): Saves PENDING_ROOM_CONFIRMATION and sends an interactive room check card ONLY to the section's CR.
     */
    public synchronized AcademicSchedulingRequest submitAcademicSchedule(String facultyUserId,
                                                                         String courseId,
                                                                         String section,
                                                                         String semester,
                                                                         String purpose,
                                                                         String title,
                                                                         String description,
                                                                         LocalDate date,
                                                                         String startTime,
                                                                         String duration,
                                                                         String roomRequirement) {
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new SecurityException("Only authenticated Faculty members may schedule quizzes or assignments.");
        }
        Course course = findCourseById(courseId);
        if (course == null) {
            throw new IllegalArgumentException("Selected course was not found.");
        }
        boolean teachesCourse = (course.getFacultyUserId() != null && !course.getFacultyUserId().isEmpty())
                ? Objects.equals(facultyUserId, course.getFacultyUserId())
                : Objects.equals(faculty.getFacultyId(), course.getFacultyId());
        if (!teachesCourse) {
            throw new SecurityException("Access denied: you may only schedule announcements for your own assigned courses.");
        }
        if (section == null || section.trim().isEmpty()) {
            throw new IllegalArgumentException("Section is required.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title is required.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Description / instructions are required.");
        }
        if (date == null) {
            throw new IllegalArgumentException("Target date is required.");
        }
        if (startTime == null || startTime.trim().isEmpty()) {
            throw new IllegalArgumentException("Start time is required.");
        }
        if (duration == null || duration.trim().isEmpty()) {
            throw new IllegalArgumentException("Duration is required.");
        }

        String cleanSec = section.trim();
        String cleanSem = (semester != null && !semester.trim().isEmpty()) ? semester.trim() : "Current Semester";
        String cleanPurpose = purpose != null && !purpose.trim().isEmpty()
                ? purpose.trim().toUpperCase(Locale.ROOT) : AcademicSchedulingRequest.PURPOSE_QUIZ;
        String cleanTitle = title.trim();
        String cleanDesc = description.trim();
        String cleanTime = startTime.trim();
        String cleanDur = duration.trim();
        String cleanReqRoom = roomRequirement != null ? roomRequirement.trim() : "";

        List<RoutineClassSlot> matchingSlots = findRegularClassSlots(course.getCourseId(), facultyUserId, cleanSec, cleanSem, date);
        boolean isRegularDate = !matchingSlots.isEmpty();

        String requestId = "SCH-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        AcademicSchedulingRequest req = new AcademicSchedulingRequest();
        req.setRequestId(requestId);
        req.setPurpose(cleanPurpose);
        req.setTitle(cleanTitle);
        req.setDescription(cleanDesc);
        req.setCourseId(course.getCourseId());
        req.setCourseCode(course.getCourseCode());
        req.setCourseName(course.getCourseName());
        req.setFacultyUserId(faculty.getUserId());
        req.setFacultyName(faculty.getName());
        req.setSemester(cleanSem);
        req.setSection(cleanSec);
        req.setRequestedDate(date.toString());
        req.setRequestedTime(cleanTime);
        req.setDuration(cleanDur);
        req.setRoomRequirement(cleanReqRoom);
        req.setRegularClassDate(isRegularDate);

        if (isRegularDate) {
            // SCENARIO A: Regular Class Date -> Immediate Publication + Section Notifications
            RoutineClassSlot matched = matchingSlots.get(0);
            String slotRoom = (matched.getRoom() != null && !matched.getRoom().trim().isEmpty())
                    ? matched.getRoom().trim() : cleanReqRoom;
            req.setRoomAllocated(slotRoom);
            req.setStatus(AcademicSchedulingRequest.STATUS_PUBLISHED);
            req.addStatusAudit("Regular class verified via routine slot " + matched.getSlotId()
                    + " (" + matched.getScheduleDisplayLabel() + " " + matched.getTimeRangeDisplay() + "). Direct publish.");

            List<AcademicSchedulingRequest> allReqs = loadSchedulingRequests();
            allReqs.add(req);
            saveSchedulingRequests(allReqs);

            publishAnnouncementAndNotifyStudents(req, allReqs);
        } else {
            // SCENARIO B: Non-Class Date -> Pending Request + Private Message ONLY to Section CR
            Student cr = getDesignatedCrStudent(cleanSec, course.getCourseId());
            if (cr == null) {
                throw new IllegalStateException(
                        date + " is NOT a regular class date in the uploaded routine for " + course.getCourseCode()
                                + " [" + cleanSec + "], and no CR is currently designated for section " + cleanSec
                                + ". Please designate a Section CR in Enrolled Students first.");
            }
            req.setDesignatedCrUserId(cr.getUserId());
            req.setDesignatedCrName(cr.getName() + " (" + cr.getStudentId() + ")");
            req.setStatus(AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION);
            req.addStatusAudit("Non-class date detected; pending CR room availability check assigned to " + req.getDesignatedCrName());

            List<AcademicSchedulingRequest> allReqs = loadSchedulingRequests();
            allReqs.add(req);
            saveSchedulingRequests(allReqs);

            String crBody = buildCrRoomRequestMessageText(req);
            sendSystemStructuredMessage(faculty.getUserId(), cr.getUserId(), crBody,
                    Message.TYPE_ROOM_REQUEST, req.getRequestId());
        }

        return findSchedulingRequestById(requestId);
    }

    /**
     * Handles CR response (FOUND or NOT FOUND) strictly verifying designated CR identity and single-response rule.
     */
    public synchronized AcademicSchedulingRequest respondToRoomRequest(String crUserId,
                                                                       String requestId,
                                                                       boolean roomFound,
                                                                       String crNotes) {
        if (crUserId == null || requestId == null) {
            throw new IllegalArgumentException("Responder user ID and request ID are required.");
        }
        List<AcademicSchedulingRequest> allReqs = loadSchedulingRequests();
        AcademicSchedulingRequest req = null;
        for (AcademicSchedulingRequest r : allReqs) {
            if (Objects.equals(requestId, r.getRequestId())) {
                req = r;
                break;
            }
        }
        if (req == null) {
            throw new IllegalArgumentException("Scheduling request not found: " + requestId);
        }
        Student responder = findStudentById(crUserId);
        if (responder == null
                || !Objects.equals(crUserId, req.getDesignatedCrUserId())
                || !isDesignatedCrForSection(req.getSection(), crUserId)) {
            throw new SecurityException("Access denied: only the designated CR for section "
                    + req.getSection() + " is authorized to respond to this room request.");
        }
        if (!AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION.equals(req.getStatus())) {
            throw new IllegalStateException("This room request (" + requestId + ") has already been processed with status: "
                    + req.getStatus() + ".");
        }

        String nowStr = LocalDateTime.now().toString();
        String noteClean = crNotes != null ? crNotes.trim() : "";
        req.setRespondedByUserId(responder.getUserId());
        req.setRespondedByName(responder.getName() + " (" + responder.getStudentId() + ")");
        req.setRespondedAt(nowStr);
        req.setCrNotes(noteClean);

        if (roomFound) {
            req.setStatus(AcademicSchedulingRequest.STATUS_ROOM_CONFIRMED);
            String allocatedRoom = !noteClean.isEmpty()
                    ? noteClean
                    : (req.getRoomRequirement() != null && !req.getRoomRequirement().isEmpty()
                    ? req.getRoomRequirement() : "Extra Room Confirmed by CR");
            req.setRoomAllocated(allocatedRoom);
            req.addStatusAudit("ROOM_CONFIRMED by " + req.getRespondedByName()
                    + (!noteClean.isEmpty() ? " (Room/Note: " + noteClean + ")" : ""));
            saveSchedulingRequests(allReqs);

            // 1. Notify requesting Faculty that classroom was confirmed
            String facMsg = "[ROOM CONFIRMED] Request " + req.getRequestId() + "\n"
                    + "CR " + req.getRespondedByName() + " selected: FOUND - EXTRA CLASSROOM AVAILABLE\n"
                    + "Course: " + req.getCourseCode() + " - " + req.getCourseName() + " [" + req.getSection() + "]\n"
                    + "Date & Time: " + req.getRequestedDate() + " at " + req.getRequestedTime() + " (" + req.getDuration() + ")\n"
                    + "Confirmed Room: " + allocatedRoom + "\n"
                    + "Status: Announcement automatically published to all enrolled section students.";
            sendSystemStructuredMessage(responder.getUserId(), req.getFacultyUserId(), facMsg,
                    Message.TYPE_ROOM_RESPONSE, req.getRequestId());

            // 2. Sync any linked Quiz/Assignment publication status & automatically publish to enrolled students
            syncLinkedAssessmentOnRoomResponse(req, true);
            publishAnnouncementAndNotifyStudents(req, allReqs);
        } else {
            req.setStatus(AcademicSchedulingRequest.STATUS_ROOM_UNAVAILABLE);
            req.addStatusAudit("ROOM_UNAVAILABLE reported by " + req.getRespondedByName()
                    + (!noteClean.isEmpty() ? " (Note: " + noteClean + ")" : ""));
            saveSchedulingRequests(allReqs);
            syncLinkedAssessmentOnRoomResponse(req, false);

            // Notify Faculty ONLY; keep Quiz/Assignment unpublished and notify 0 students
            String facMsg = "[ROOM UNAVAILABLE] Request " + req.getRequestId() + "\n"
                    + "CR " + req.getRespondedByName() + " selected: NOT FOUND - NO CLASSROOM AVAILABLE\n"
                    + "Course: " + req.getCourseCode() + " - " + req.getCourseName() + " [" + req.getSection() + "]\n"
                    + "Requested Slot: " + req.getRequestedDate() + " at " + req.getRequestedTime() + "\n"
                    + (!noteClean.isEmpty() ? "CR Note: " + noteClean + "\n" : "")
                    + "Action Required: Quiz/Assignment remains unpublished. Please select another date/time and submit a new request.";
            sendSystemStructuredMessage(responder.getUserId(), req.getFacultyUserId(), facMsg,
                    Message.TYPE_ROOM_RESPONSE, req.getRequestId());
        }

        return findSchedulingRequestById(requestId);
    }

    public synchronized void cancelSchedulingRequest(String facultyUserId, String requestId) {
        List<AcademicSchedulingRequest> allReqs = loadSchedulingRequests();
        for (AcademicSchedulingRequest r : allReqs) {
            if (Objects.equals(requestId, r.getRequestId())) {
                if (!Objects.equals(facultyUserId, r.getFacultyUserId())) {
                    throw new SecurityException("Access denied: only the requesting faculty member may cancel this request.");
                }
                if (!AcademicSchedulingRequest.STATUS_PENDING_ROOM_CONFIRMATION.equals(r.getStatus())) {
                    throw new IllegalStateException("Only pending room confirmation requests can be cancelled.");
                }
                r.setStatus(AcademicSchedulingRequest.STATUS_CANCELLED);
                r.addStatusAudit("Cancelled by requesting Faculty");
                saveSchedulingRequests(allReqs);
                return;
            }
        }
        throw new IllegalArgumentException("Request not found: " + requestId);
    }

    private void syncLinkedAssessmentOnRoomResponse(AcademicSchedulingRequest req, boolean roomFound) {
        if (req == null || req.getRequestId() == null) return;
        String targetStatus = roomFound ? AcademicSchedulingRequest.STATUS_PUBLISHED : AcademicSchedulingRequest.STATUS_ROOM_UNAVAILABLE;

        List<Quiz> quizzes = loadQuizzes();
        boolean qChanged = false;
        for (Quiz q : quizzes) {
            if (Objects.equals(req.getRequestId(), q.getSchedulingRequestId())) {
                q.setPublicationStatus(targetStatus);
                if (roomFound && req.getRoomAllocated() != null) q.setRoomInfo(req.getRoomAllocated());
                qChanged = true;
            }
        }
        if (qChanged) saveQuizzes(quizzes);

        List<Assignment> assignments = loadAssignments();
        boolean aChanged = false;
        for (Assignment a : assignments) {
            if (Objects.equals(req.getRequestId(), a.getSchedulingRequestId())) {
                a.setPublicationStatus(targetStatus);
                if (roomFound && req.getRoomAllocated() != null) a.setRoomInfo(req.getRoomAllocated());
                aChanged = true;
            }
        }
        if (aChanged) saveAssignments(assignments);
    }

    private Quiz findLinkedQuizByRequestId(String requestId) {
        if (requestId == null) return null;
        for (Quiz q : loadQuizzes()) {
            if (Objects.equals(requestId, q.getSchedulingRequestId())) return q;
        }
        return null;
    }

    private Assignment findLinkedAssignmentByRequestId(String requestId) {
        if (requestId == null) return null;
        for (Assignment a : loadAssignments()) {
            if (Objects.equals(requestId, a.getSchedulingRequestId())) return a;
        }
        return null;
    }

    private AcademicAnnouncement publishDirectAssessmentAnnouncement(Faculty faculty,
                                                                     Course course,
                                                                     String section,
                                                                     String semester,
                                                                     String purpose,
                                                                     String title,
                                                                     String description,
                                                                     String scheduledDate,
                                                                     String startTime,
                                                                     String duration,
                                                                     String roomInfo,
                                                                     String deadline,
                                                                     String quizId,
                                                                     String assignmentId,
                                                                     String requestId) {
        List<AcademicAnnouncement> announcements = loadAnnouncements();
        AcademicAnnouncement ann = new AcademicAnnouncement();
        ann.setAnnouncementId("ANN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());
        ann.setRequestId(requestId);
        ann.setCourseId(course.getCourseId());
        ann.setCourseCode(course.getCourseCode());
        ann.setCourseName(course.getCourseName());
        ann.setSection(section);
        ann.setSemester(semester);
        ann.setFacultyUserId(faculty.getUserId());
        ann.setFacultyName(faculty.getName());
        ann.setPurpose(purpose);
        ann.setTitle(title);
        ann.setDescription(description);
        ann.setScheduledDate(scheduledDate);
        ann.setStartTime(startTime);
        ann.setDuration(duration);
        ann.setRoomInfo(roomInfo != null && !roomInfo.isEmpty() ? roomInfo : "As per schedule");
        ann.setQuizId(quizId);
        ann.setAssignmentId(assignmentId);
        ann.setDeadline(deadline);
        ann.setPublishedAt(LocalDateTime.now().toString());
        announcements.add(ann);
        saveAnnouncements(announcements);

        deliverAcademicNotificationBatch(ann);
        return ann;
    }

    private void publishAnnouncementAndNotifyStudents(AcademicSchedulingRequest req,
                                                      List<AcademicSchedulingRequest> activeReqsList) {
        List<AcademicAnnouncement> announcements = loadAnnouncements();
        AcademicAnnouncement existing = null;
        for (AcademicAnnouncement a : announcements) {
            if (Objects.equals(req.getRequestId(), a.getRequestId())) {
                existing = a;
                break;
            }
        }

        String nowStr = LocalDateTime.now().toString();
        AcademicAnnouncement ann;
        Quiz linkedQuiz = findLinkedQuizByRequestId(req.getRequestId());
        Assignment linkedAssign = findLinkedAssignmentByRequestId(req.getRequestId());
        if (existing != null) {
            ann = existing; // Already published for this request -> prevent duplicate publication
        } else {
            ann = new AcademicAnnouncement();
            ann.setAnnouncementId("ANN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase());
            ann.setRequestId(req.getRequestId());
            ann.setCourseId(req.getCourseId());
            ann.setCourseCode(req.getCourseCode());
            ann.setCourseName(req.getCourseName());
            ann.setSection(req.getSection());
            ann.setSemester(req.getSemester());
            ann.setFacultyUserId(req.getFacultyUserId());
            ann.setFacultyName(req.getFacultyName());
            ann.setPurpose(req.getPurpose());
            ann.setTitle(req.getTitle());
            ann.setDescription(req.getDescription());
            ann.setScheduledDate(req.getRequestedDate());
            ann.setStartTime(req.getRequestedTime());
            ann.setDuration(req.getDuration());
            ann.setRoomInfo(req.getRoomAllocated() != null && !req.getRoomAllocated().isEmpty()
                    ? req.getRoomAllocated() : "As per schedule");
            ann.setQuizId(linkedQuiz != null ? linkedQuiz.getQuizId() : null);
            ann.setAssignmentId(linkedAssign != null ? linkedAssign.getAssignmentId() : null);
            ann.setDeadline(linkedQuiz != null ? linkedQuiz.getDeadline()
                    : (AcademicSchedulingRequest.PURPOSE_ASSIGNMENT.equalsIgnoreCase(req.getPurpose())
                    ? req.getRequestedDate() + " " + req.getRequestedTime() : null));
            ann.setPublishedAt(nowStr);
            announcements.add(ann);
            saveAnnouncements(announcements);
        }

        req.setPublishedAnnouncementId(ann.getAnnouncementId());
        if (req.getPublishedAt() == null || req.getPublishedAt().isEmpty()) {
            req.setPublishedAt(ann.getPublishedAt());
        }

        int addedNotifications = deliverAcademicNotificationBatch(ann);

        req.addStatusAudit("Published announcement " + ann.getAnnouncementId()
                + " -> delivered to " + addedNotifications + " section student(s)");
        saveSchedulingRequests(activeReqsList);
    }

    /**
     * Unified notification & chat announcement delivery helper for Quiz/Assignment/Announcement events.
     * Enforces strict section matching and zero duplicate notifications per (announcementId, studentUserId).
     */
    private int deliverAcademicNotificationBatch(AcademicAnnouncement ann) {
        List<Student> recipients = getStudentsForCourseAndSection(ann.getCourseId(), ann.getSection());
        List<StudentNotification> notifications = loadNotifications();
        List<Message> messages = loadMessages();

        Set<String> alreadyNotifiedStudentIds = new HashSet<>();
        for (StudentNotification n : notifications) {
            if (Objects.equals(ann.getAnnouncementId(), n.getAnnouncementId())) {
                alreadyNotifiedStudentIds.add(n.getResolvedRecipientUserId());
            }
        }
        Set<String> alreadyMessagedStudentIds = new HashSet<>();
        for (Message m : messages) {
            if (Message.TYPE_ACADEMIC_ANNOUNCEMENT.equals(m.getMessageType())
                    && Objects.equals(ann.getAnnouncementId(), m.getReferenceId())) {
                alreadyMessagedStudentIds.add(m.getReceiverUserId());
            }
        }

        int addedNotifications = 0;
        int addedMessages = 0;
        String messageBody = buildStudentAnnouncementMessageText(ann);

        for (Student s : recipients) {
            if (!alreadyNotifiedStudentIds.contains(s.getUserId())) {
                StudentNotification notif = new StudentNotification();
                notif.setNotificationId("NTF-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
                notif.setAnnouncementId(ann.getAnnouncementId());
                notif.setRequestId(ann.getRequestId());
                notif.setStudentUserId(s.getUserId());
                notif.setRecipientUserId(s.getUserId());
                notif.setRecipientRole("Student");
                notif.setNotificationCategory(StudentNotification.CAT_ACADEMIC);
                notif.setFacultyUserId(ann.getFacultyUserId());
                notif.setFacultyName(ann.getFacultyName());
                notif.setSenderName(ann.getFacultyName());
                notif.setCourseId(ann.getCourseId());
                notif.setCourseCode(ann.getCourseCode());
                notif.setCourseName(ann.getCourseName());
                notif.setSection(ann.getSection());
                notif.setSemester(ann.getSemester());
                notif.setPurpose(ann.getPurpose());
                notif.setTitle(ann.getTitle());
                notif.setDescription(ann.getDescription());
                notif.setScheduledDate(ann.getScheduledDate());
                notif.setStartTime(ann.getStartTime());
                notif.setDuration(ann.getDuration());
                notif.setRoomInfo(ann.getRoomInfo());
                notif.setDeadline(ann.getDeadline());
                notif.setQuizId(ann.getQuizId());
                notif.setAssignmentId(ann.getAssignmentId());
                notif.setPublishedAt(ann.getPublishedAt());
                notif.setRead(false);
                notifications.add(notif);
                alreadyNotifiedStudentIds.add(s.getUserId());
                addedNotifications++;
            }

            if (!alreadyMessagedStudentIds.contains(s.getUserId())
                    && canUsersMessage(ann.getFacultyUserId(), s.getUserId())) {
                String msgId = "MSG-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
                Message msg = new Message(msgId, ann.getFacultyUserId(), s.getUserId(), messageBody);
                msg.setMessageType(Message.TYPE_ACADEMIC_ANNOUNCEMENT);
                msg.setReferenceId(ann.getAnnouncementId());
                messages.add(msg);
                alreadyMessagedStudentIds.add(s.getUserId());
                addedMessages++;
            }
        }

        if (addedNotifications > 0) saveNotifications(notifications);
        if (addedMessages > 0) saveMessages(messages);
        return addedNotifications;
    }

    private synchronized Message sendSystemStructuredMessage(String senderUserId,
                                                             String receiverUserId,
                                                             String content,
                                                             String messageType,
                                                             String referenceId) {
        if (!canUsersMessage(senderUserId, receiverUserId)) {
            throw new SecurityException("Unauthorized structured messaging pair.");
        }
        List<Message> all = loadMessages();
        String msgId = "MSG-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        Message msg = new Message(msgId, senderUserId, receiverUserId, content);
        msg.setMessageType(messageType);
        msg.setReferenceId(referenceId);
        all.add(msg);
        saveMessages(all);
        return msg;
    }

    private String buildCrRoomRequestMessageText(AcademicSchedulingRequest req) {
        return "[EXTRA CLASSROOM AVAILABILITY REQUEST]\n"
                + "Request ID: " + req.getRequestId() + "\n"
                + "Faculty: " + req.getFacultyName() + "\n"
                + "Course: " + req.getCourseCode() + " - " + req.getCourseName() + "\n"
                + "Section: " + req.getSection() + "  |  Semester: " + req.getSemester() + "\n"
                + "Purpose: " + req.getPurpose() + " (" + req.getTitle() + ")\n"
                + "Requested Date: " + req.getRequestedDate() + "\n"
                + "Requested Time: " + req.getRequestedTime() + "  |  Duration: " + req.getDuration() + "\n"
                + "Room Requirement: " + (req.getRoomRequirement() != null && !req.getRoomRequirement().isEmpty()
                ? req.getRoomRequirement() : "Standard classroom for section");
    }

    private String buildStudentAnnouncementMessageText(AcademicAnnouncement ann) {
        String pubDisplay = ann.getPublishedAt();
        try {
            pubDisplay = LocalDateTime.parse(ann.getPublishedAt())
                    .format(DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a"));
        } catch (Exception ignored) {
        }
        return "[" + ann.getPurpose() + " ANNOUNCEMENT] " + ann.getTitle() + "\n"
                + "Course: " + ann.getCourseCode() + " - " + ann.getCourseName() + "\n"
                + "Faculty: " + ann.getFacultyName() + "\n"
                + "Section: " + ann.getSection() + "  |  Semester: " + ann.getSemester() + "\n"
                + "Date: " + ann.getScheduledDate() + "  |  Time: " + ann.getStartTime()
                + "  |  Duration: " + ann.getDuration() + "\n"
                + "Room: " + (ann.getRoomInfo() != null && !ann.getRoomInfo().isEmpty() ? ann.getRoomInfo() : "See routine") + "\n"
                + "Instructions: " + ann.getDescription() + "\n"
                + "Published At: " + pubDisplay;
    }

    // =========================================================================
    //  CENTRALIZED SEMESTER MASTER ROUTINE & AUTOMATIC SECTION GENERATION
    // =========================================================================

    public static final class StudentRoutineResult {
        public final Student student;
        public final String department;
        public final String batch;
        public final String section;
        public final String activeSemester;
        public final SectionRoutine sectionRoutine;
        public final List<RoutineClassSlot> slots;
        public final String statusMessage;

        public StudentRoutineResult(Student student, String department, String batch, String section,
                                    String activeSemester, SectionRoutine sectionRoutine,
                                    List<RoutineClassSlot> slots, String statusMessage) {
            this.student = student;
            this.department = department;
            this.batch = batch;
            this.section = section;
            this.activeSemester = activeSemester;
            this.sectionRoutine = sectionRoutine;
            this.slots = slots != null ? slots : List.of();
            this.statusMessage = statusMessage;
        }
    }

    public synchronized List<MasterRoutine> loadMasterRoutines() {
        return loadList(MASTER_ROUTINES_FILE);
    }

    public synchronized void saveMasterRoutines(List<MasterRoutine> list) {
        saveList(list, MASTER_ROUTINES_FILE);
    }

    public synchronized List<MasterRoutineEntry> loadMasterEntries() {
        return loadList(MASTER_ENTRIES_FILE);
    }

    public synchronized void saveMasterEntries(List<MasterRoutineEntry> list) {
        saveList(list, MASTER_ENTRIES_FILE);
    }

    public synchronized List<SectionRoutine> loadSectionRoutines() {
        return loadList(SECTION_ROUTINES_FILE);
    }

    public synchronized void saveSectionRoutines(List<SectionRoutine> list) {
        saveList(list, SECTION_ROUTINES_FILE);
    }

    private boolean isAdminAccount(String userId) {
        if (userId == null || userId.trim().isEmpty()) return false;
        for (User u : loadUsers()) {
            if (Objects.equals(userId, u.getUserId()) && "Admin".equalsIgnoreCase(u.getRole())) {
                return true;
            }
        }
        return false;
    }

    private void requireAdmin(String adminUserId) {
        if (!isAdminAccount(adminUserId)) {
            throw new SecurityException("Access denied: only authenticated Administrators may manage Master Routines.");
        }
    }

    public synchronized MasterRoutine findMasterRoutineById(String masterRoutineId) {
        if (masterRoutineId == null) return null;
        for (MasterRoutine m : loadMasterRoutines()) {
            if (Objects.equals(masterRoutineId, m.getMasterRoutineId())) return m;
        }
        return null;
    }

    public synchronized List<MasterRoutine> getMasterRoutinesForAdmin(String adminUserId) {
        requireAdmin(adminUserId);
        List<MasterRoutine> all = loadMasterRoutines();
        all.sort((a, b) -> {
            String ua = a.getUpdatedAt() != null ? a.getUpdatedAt() : "";
            String ub = b.getUpdatedAt() != null ? b.getUpdatedAt() : "";
            return ub.compareTo(ua);
        });
        return all;
    }

    public synchronized List<MasterRoutineEntry> getMasterEntriesForAdmin(String adminUserId, String masterRoutineId) {
        requireAdmin(adminUserId);
        List<MasterRoutineEntry> out = new ArrayList<>();
        if (masterRoutineId == null) return out;
        for (MasterRoutineEntry e : loadMasterEntries()) {
            if (Objects.equals(masterRoutineId, e.getMasterRoutineId())) out.add(e);
        }
        out.sort(Comparator.comparing(MasterRoutineEntry::getBatch)
                .thenComparing(MasterRoutineEntry::getSection)
                .thenComparing(MasterRoutineEntry::getDayOrDateDisplay)
                .thenComparing(MasterRoutineEntry::getStartTime));
        return out;
    }

    public synchronized List<SectionRoutine> getSectionRoutinesForMaster(String adminUserId, String masterRoutineId) {
        requireAdmin(adminUserId);
        List<SectionRoutine> out = new ArrayList<>();
        if (masterRoutineId == null) return out;
        for (SectionRoutine s : loadSectionRoutines()) {
            if (Objects.equals(masterRoutineId, s.getMasterRoutineId())) out.add(s);
        }
        out.sort(Comparator.comparing(SectionRoutine::getBatch)
                .thenComparing(SectionRoutine::getSection));
        return out;
    }

    public synchronized List<SectionRoutine> getAllPublishedSectionRoutines() {
        List<SectionRoutine> out = new ArrayList<>();
        for (SectionRoutine s : loadSectionRoutines()) {
            if (SectionRoutine.PUB_PUBLISHED.equalsIgnoreCase(s.getPublicationStatus())) {
                out.add(s);
            }
        }
        out.sort(Comparator.comparing(SectionRoutine::getSemesterLabel)
                .thenComparing(SectionRoutine::getBatch)
                .thenComparing(SectionRoutine::getSection));
        return out;
    }

    /**
     * Uploads one centralized department master routine (PDF / Excel / Image / CSV / TSV / TXT),
     * automatically extracts schedule rows across all batches and sections without guessing,
     * generates draft SectionRoutine previews, and replaces any prior unpublished draft
     * for the same (department, semester, year) cleanly without duplicate pollution.
     */
    public synchronized MasterRoutine uploadOrReplaceMasterRoutine(String adminUserId,
                                                                   String department,
                                                                   String semester,
                                                                   String academicYear,
                                                                   File sourceFile,
                                                                   String notes) throws IOException {
        requireAdmin(adminUserId);
        String cleanDept = (department != null && !department.trim().isEmpty())
                ? department.trim().toUpperCase(Locale.ROOT) : "CSE";
        String cleanSem = semester != null ? semester.trim() : "";
        String cleanYear = academicYear != null ? academicYear.trim() : "";
        if (cleanSem.isEmpty() || cleanYear.isEmpty()) {
            throw new IllegalArgumentException("Academic Semester and Academic Year are required (e.g. Spring + 2026).");
        }
        if (sourceFile == null || !MasterRoutineExtractor.isMasterRoutineSupportedFile(sourceFile)) {
            throw new IllegalArgumentException("Unsupported or empty routine file. Supported formats: XLSX, XLS, PDF, PNG/JPG/WEBP, CSV, TSV, TXT.");
        }

        String masterId = "MRT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        String semLabel = MasterRoutine.composeSemesterLabel(cleanSem, cleanYear);
        String storedPath = copyMasterFileToStorage(masterId, sourceFile);
        String fileType = RoutineFileParser.detectFileType(sourceFile.getName());
        if (fileType.isEmpty()) fileType = "TABULAR";

        MasterRoutineExtractor.ExtractionResult extracted = MasterRoutineExtractor.extractMasterRoutine(
                sourceFile, masterId, cleanDept, cleanSem, cleanYear, loadCourses(), loadFaculty());

        MasterRoutine mr = new MasterRoutine();
        mr.setMasterRoutineId(masterId);
        mr.setDepartment(cleanDept);
        mr.setSemester(cleanSem);
        mr.setAcademicYear(cleanYear);
        mr.setSemesterLabel(semLabel);
        mr.setSourceFileName(sourceFile.getName());
        mr.setSourceFileType(fileType);
        mr.setStoredFilePath(storedPath);
        mr.setExtractionMethod(extracted.extractionMethod);
        mr.setExtractionLog(extracted.logSummary);
        mr.setUploadedByAdminId(adminUserId);
        mr.setNotes(notes != null ? notes.trim() : "");

        // Remove any previously un-published DRAFT MasterRoutine for exact same Dept + Semester + Year
        List<MasterRoutine> allMasters = loadMasterRoutines();
        List<MasterRoutineEntry> allEntries = loadMasterEntries();
        List<SectionRoutine> allSections = loadSectionRoutines();

        List<String> staleDraftIds = new ArrayList<>();
        for (MasterRoutine existing : allMasters) {
            if (cleanDept.equalsIgnoreCase(existing.getDepartment())
                    && semLabel.equalsIgnoreCase(existing.getSemesterLabel())
                    && !MasterRoutine.STATUS_PUBLISHED.equalsIgnoreCase(existing.getProcessingStatus())
                    && !MasterRoutine.STATUS_ARCHIVED.equalsIgnoreCase(existing.getProcessingStatus())) {
                staleDraftIds.add(existing.getMasterRoutineId());
                deleteStoredRoutineFileQuietly(existing.getStoredFilePath());
            }
        }
        if (!staleDraftIds.isEmpty()) {
            allMasters.removeIf(m -> staleDraftIds.contains(m.getMasterRoutineId()));
            allEntries.removeIf(e -> staleDraftIds.contains(e.getMasterRoutineId()));
            allSections.removeIf(s -> staleDraftIds.contains(s.getMasterRoutineId()));
        }

        allMasters.add(mr);
        allEntries.addAll(extracted.entries);

        rebuildSectionDraftsAndStatus(mr, allEntries, allSections);

        saveMasterEntries(allEntries);
        saveSectionRoutines(allSections);
        saveMasterRoutines(allMasters);
        return findMasterRoutineById(masterId);
    }

    private String copyMasterFileToStorage(String masterId, File sourceFile) throws IOException {
        File dir = new File(dataPath(ROUTINES_UPLOAD_DIR));
        if (!dir.exists()) dir.mkdirs();
        String safeName = sourceFile.getName().replaceAll("[^a-zA-Z0-9._-]", "_");
        Path dest = dir.toPath().resolve(masterId + "_" + safeName);
        Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
        return dest.toString();
    }

    public synchronized MasterRoutine addOrUpdateMasterEntry(String adminUserId, MasterRoutineEntry entry) {
        requireAdmin(adminUserId);
        if (entry == null || entry.getMasterRoutineId() == null) {
            throw new IllegalArgumentException("Master routine ID and entry details are required.");
        }
        MasterRoutine mr = findMasterRoutineById(entry.getMasterRoutineId());
        if (mr == null) throw new IllegalArgumentException("Master routine not found: " + entry.getMasterRoutineId());

        List<MasterRoutine> allMasters = loadMasterRoutines();
        List<MasterRoutineEntry> allEntries = loadMasterEntries();
        List<SectionRoutine> allSections = loadSectionRoutines();

        entry.setDepartment(mr.getDepartment());
        entry.setSemester(mr.getSemester());
        entry.setAcademicYear(mr.getAcademicYear());
        entry.setManuallyEdited(true);

        if (entry.getEntryId() == null || entry.getEntryId().trim().isEmpty()) {
            entry.setEntryId("MRE-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT));
            allEntries.add(entry);
        } else {
            boolean replaced = false;
            for (int i = 0; i < allEntries.size(); i++) {
                if (Objects.equals(entry.getEntryId(), allEntries.get(i).getEntryId())) {
                    allEntries.set(i, entry);
                    replaced = true;
                    break;
                }
            }
            if (!replaced) allEntries.add(entry);
        }

        reanalyzeMasterEntriesInMemory(mr, allMasters, allEntries, allSections);
        saveMasterEntries(allEntries);
        saveSectionRoutines(allSections);
        saveMasterRoutines(allMasters);
        return findMasterRoutineById(mr.getMasterRoutineId());
    }

    public synchronized MasterRoutine confirmMasterEntriesVerified(String adminUserId,
                                                                   String masterRoutineId,
                                                                   List<String> entryIds) {
        requireAdmin(adminUserId);
        MasterRoutine mr = findMasterRoutineById(masterRoutineId);
        if (mr == null) throw new IllegalArgumentException("Master routine not found: " + masterRoutineId);

        List<MasterRoutine> allMasters = loadMasterRoutines();
        List<MasterRoutineEntry> allEntries = loadMasterEntries();
        List<SectionRoutine> allSections = loadSectionRoutines();

        Set<String> targetIds = entryIds != null ? new HashSet<>(entryIds) : Set.of();
        for (MasterRoutineEntry e : allEntries) {
            if (Objects.equals(masterRoutineId, e.getMasterRoutineId())
                    && (targetIds.isEmpty() || targetIds.contains(e.getEntryId()))) {
                if (!e.hasBlockingIssues()) {
                    e.setAdminConfirmed(true);
                }
            }
        }
        reanalyzeMasterEntriesInMemory(mr, allMasters, allEntries, allSections);
        saveMasterEntries(allEntries);
        saveSectionRoutines(allSections);
        saveMasterRoutines(allMasters);
        return findMasterRoutineById(masterRoutineId);
    }

    public synchronized MasterRoutine deleteMasterEntry(String adminUserId, String masterRoutineId, String entryId) {
        requireAdmin(adminUserId);
        MasterRoutine mr = findMasterRoutineById(masterRoutineId);
        if (mr == null) throw new IllegalArgumentException("Master routine not found: " + masterRoutineId);

        List<MasterRoutine> allMasters = loadMasterRoutines();
        List<MasterRoutineEntry> allEntries = loadMasterEntries();
        List<SectionRoutine> allSections = loadSectionRoutines();

        allEntries.removeIf(e -> Objects.equals(masterRoutineId, e.getMasterRoutineId())
                && Objects.equals(entryId, e.getEntryId()));

        reanalyzeMasterEntriesInMemory(mr, allMasters, allEntries, allSections);
        saveMasterEntries(allEntries);
        saveSectionRoutines(allSections);
        saveMasterRoutines(allMasters);
        return findMasterRoutineById(masterRoutineId);
    }

    public synchronized MasterRoutine saveMasterRoutineAsDraft(String adminUserId, String masterRoutineId) {
        requireAdmin(adminUserId);
        MasterRoutine mr = findMasterRoutineById(masterRoutineId);
        if (mr == null) throw new IllegalArgumentException("Master routine not found: " + masterRoutineId);

        List<MasterRoutine> allMasters = loadMasterRoutines();
        List<MasterRoutineEntry> allEntries = loadMasterEntries();
        List<SectionRoutine> allSections = loadSectionRoutines();

        reanalyzeMasterEntriesInMemory(mr, allMasters, allEntries, allSections);
        saveMasterEntries(allEntries);
        saveSectionRoutines(allSections);
        saveMasterRoutines(allMasters);
        return findMasterRoutineById(masterRoutineId);
    }

    private void reanalyzeMasterEntriesInMemory(MasterRoutine mrRef,
                                                List<MasterRoutine> allMasters,
                                                List<MasterRoutineEntry> allEntries,
                                                List<SectionRoutine> allSections) {
        MasterRoutine targetMaster = mrRef;
        for (MasterRoutine m : allMasters) {
            if (Objects.equals(mrRef.getMasterRoutineId(), m.getMasterRoutineId())) {
                targetMaster = m;
                break;
            }
        }
        List<MasterRoutineEntry> ownEntries = new ArrayList<>();
        for (MasterRoutineEntry e : allEntries) {
            if (Objects.equals(targetMaster.getMasterRoutineId(), e.getMasterRoutineId())) {
                ownEntries.add(e);
            }
        }
        MasterRoutineExtractor.analyzeAndValidateEntries(ownEntries, loadCourses(), loadFaculty());
        rebuildSectionDraftsAndStatus(targetMaster, allEntries, allSections);
    }

    private void rebuildSectionDraftsAndStatus(MasterRoutine mr,
                                               List<MasterRoutineEntry> allEntries,
                                               List<SectionRoutine> allSections) {
        String mid = mr.getMasterRoutineId();
        List<MasterRoutineEntry> ownEntries = new ArrayList<>();
        for (MasterRoutineEntry e : allEntries) {
            if (Objects.equals(mid, e.getMasterRoutineId())) ownEntries.add(e);
        }

        // Preserve any existing SectionRoutine IDs when rebuilding draft counts
        Map<String, SectionRoutine> existingMap = new LinkedHashMap<>();
        Iterator<SectionRoutine> secIt = allSections.iterator();
        while (secIt.hasNext()) {
            SectionRoutine s = secIt.next();
            if (Objects.equals(mid, s.getMasterRoutineId())) {
                existingMap.put(s.getCanonicalSectionKey().toUpperCase(Locale.ROOT), s);
                secIt.remove();
            }
        }

        Map<String, List<MasterRoutineEntry>> bySecKey = new LinkedHashMap<>();
        Set<String> batches = new TreeSet<>();
        Set<String> secKeys = new TreeSet<>();
        int blockingOrWarnCount = 0;

        for (MasterRoutineEntry e : ownEntries) {
            String key = e.getCanonicalSectionKey();
            if (key.isEmpty()) key = "UNASSIGNED";
            bySecKey.computeIfAbsent(key.toUpperCase(Locale.ROOT), k -> new ArrayList<>()).add(e);
            if (!e.getBatch().isEmpty()) batches.add(MasterRoutineEntry.normalizeBatch(e.getBatch()));
            if (!e.getBatch().isEmpty() && !e.getSection().isEmpty()) secKeys.add(e.getCanonicalSectionKey());
            if (!e.isReadyForPublish()) blockingOrWarnCount++;
        }

        boolean wasPublished = MasterRoutine.STATUS_PUBLISHED.equalsIgnoreCase(mr.getProcessingStatus());
        for (Map.Entry<String, List<MasterRoutineEntry>> group : bySecKey.entrySet()) {
            List<MasterRoutineEntry> groupEntries = group.getValue();
            MasterRoutineEntry sample = groupEntries.get(0);
            SectionRoutine sr = existingMap.get(group.getKey());
            if (sr == null) {
                sr = new SectionRoutine();
                sr.setSectionRoutineId("SRT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT));
                sr.setMasterRoutineId(mid);
                sr.setDepartment(mr.getDepartment());
                sr.setSemester(mr.getSemester());
                sr.setAcademicYear(mr.getAcademicYear());
                sr.setSemesterLabel(mr.getSemesterLabel());
                sr.setBatch(MasterRoutineEntry.normalizeBatch(sample.getBatch()));
                sr.setSection(MasterRoutineEntry.normalizeSection(sample.getSection()));
                sr.setPublicationStatus(SectionRoutine.PUB_DRAFT);
            }
            int verified = 0;
            int warns = 0;
            for (MasterRoutineEntry me : groupEntries) {
                me.setSectionRoutineId(sr.getSectionRoutineId());
                if (me.isReadyForPublish()) verified++;
                if (!me.getWarnings().isEmpty() || me.hasBlockingIssues()) warns++;
            }
            sr.setEntryCount(groupEntries.size());
            sr.setVerifiedCount(verified);
            sr.setWarningCount(warns);
            allSections.add(sr);
        }

        mr.setDetectedBatches(new ArrayList<>(batches));
        mr.setDetectedSectionKeys(new ArrayList<>(secKeys));
        mr.setUpdatedAt(LocalDateTime.now().toString());
        if (!wasPublished) {
            if (ownEntries.isEmpty() || blockingOrWarnCount > 0) {
                mr.setProcessingStatus(MasterRoutine.STATUS_NEEDS_VERIFICATION);
            } else {
                mr.setProcessingStatus(MasterRoutine.STATUS_EXTRACTED_DRAFT);
            }
        }
    }

    /**
     * Publishes all verified section routines generated from a MasterRoutine atomically with full rollback protection:
     * 1. Rejects any incomplete, duplicate, or unverified uncertain entries.
     * 2. Snapshots existing persisted files in memory and archives older master routines for the same Dept + Semester.
     * 3. Materializes SectionRoutine (PUBLISHED), FacultyRoutine links, and RoutineClassSlot (single source of truth).
     * 4. Restores exact snapshots if any persistence failure occurs.
     */
    public synchronized MasterRoutine publishMasterRoutineTransactionally(String adminUserId,
                                                                          String masterRoutineId) throws IOException {
        requireAdmin(adminUserId);

        // Step 1: Deep defensive snapshots of all 5 files before touching disk
        byte[] snapMasters = readFileBytesIfExists(MASTER_ROUTINES_FILE);
        byte[] snapEntries = readFileBytesIfExists(MASTER_ENTRIES_FILE);
        byte[] snapSections = readFileBytesIfExists(SECTION_ROUTINES_FILE);
        byte[] snapRoutines = readFileBytesIfExists(ROUTINES_FILE);
        byte[] snapSlots = readFileBytesIfExists(ROUTINE_SLOTS_FILE);

        List<MasterRoutine> allMasters = loadMasterRoutines();
        List<MasterRoutineEntry> allEntries = loadMasterEntries();
        List<SectionRoutine> allSections = loadSectionRoutines();
        List<FacultyRoutine> allRoutines = loadRoutines();
        List<RoutineClassSlot> allSlots = loadRoutineSlots();

        MasterRoutine targetMaster = null;
        for (MasterRoutine m : allMasters) {
            if (Objects.equals(masterRoutineId, m.getMasterRoutineId())) {
                targetMaster = m;
                break;
            }
        }
        if (targetMaster == null) {
            throw new IllegalArgumentException("Master routine not found: " + masterRoutineId);
        }

        reanalyzeMasterEntriesInMemory(targetMaster, allMasters, allEntries, allSections);

        List<MasterRoutineEntry> targetEntries = new ArrayList<>();
        for (MasterRoutineEntry e : allEntries) {
            if (Objects.equals(masterRoutineId, e.getMasterRoutineId())) {
                targetEntries.add(e);
            }
        }
        if (targetEntries.isEmpty()) {
            throw new IllegalStateException("Cannot publish empty routine. Add or extract at least one verified class slot first.");
        }

        List<String> blockers = new ArrayList<>();
        for (MasterRoutineEntry e : targetEntries) {
            if (e.hasBlockingIssues()) {
                blockers.add(e.getDisplayBatchSection() + " • " + e.getCourseCode()
                        + " (" + String.join(", ", e.getWarnings()) + ")");
            } else if (!e.isReadyForPublish()) {
                blockers.add(e.getDisplayBatchSection() + " • " + e.getCourseCode()
                        + " requires Admin confirmation (" + String.join(", ", e.getWarnings()) + ")");
            }
        }
        if (!blockers.isEmpty()) {
            String summary = String.join("\n", blockers.subList(0, Math.min(6, blockers.size())));
            if (blockers.size() > 6) summary += "\n... and " + (blockers.size() - 6) + " more issue(s).";
            throw new IllegalStateException("Cannot publish until all missing fields, duplicates, or uncertain entries are resolved/confirmed:\n" + summary);
        }

        try {
            String nowStr = LocalDateTime.now().toString();
            String dept = targetMaster.getDepartment();
            String semLabel = targetMaster.getSemesterLabel();

            // Step 2: Archive prior published master routines & purge their old generated slots/routines
            // so re-uploading or re-publishing an updated semester master NEVER produces duplicate routine entries!
            Set<String> supersededMasterIds = new HashSet<>();
            for (MasterRoutine m : allMasters) {
                if (!Objects.equals(m.getMasterRoutineId(), masterRoutineId)
                        && dept.equalsIgnoreCase(m.getDepartment())
                        && semLabel.equalsIgnoreCase(m.getSemesterLabel())
                        && MasterRoutine.STATUS_PUBLISHED.equalsIgnoreCase(m.getProcessingStatus())) {
                    m.setProcessingStatus(MasterRoutine.STATUS_ARCHIVED);
                    m.setUpdatedAt(nowStr);
                    supersededMasterIds.add(m.getMasterRoutineId());
                }
            }
            supersededMasterIds.add(masterRoutineId); // Clean replace any prior generated rows for this same master ID

            for (SectionRoutine sr : allSections) {
                if (supersededMasterIds.contains(sr.getMasterRoutineId())
                        && !Objects.equals(sr.getMasterRoutineId(), masterRoutineId)
                        && SectionRoutine.PUB_PUBLISHED.equalsIgnoreCase(sr.getPublicationStatus())) {
                    sr.setPublicationStatus(SectionRoutine.PUB_ARCHIVED);
                }
            }
            allRoutines.removeIf(fr -> fr.getMasterRoutineId() != null && supersededMasterIds.contains(fr.getMasterRoutineId()));
            allSlots.removeIf(sl -> sl.getMasterRoutineId() != null && supersededMasterIds.contains(sl.getMasterRoutineId()));

            // Step 3: Materialize SectionRoutines (PUBLISHED), FacultyRoutines, and RoutineClassSlots transactionally
            Map<String, FacultyRoutine> createdFacRoutines = new LinkedHashMap<>();
            List<Course> dbCourses = loadCourses();
            List<Faculty> dbFaculty = loadFaculty();

            for (SectionRoutine sr : allSections) {
                if (Objects.equals(masterRoutineId, sr.getMasterRoutineId())) {
                    sr.setPublicationStatus(SectionRoutine.PUB_PUBLISHED);
                    sr.setPublishedAt(nowStr);
                }
            }

            Set<String> seenPublishedKeys = new HashSet<>();
            for (MasterRoutineEntry e : targetEntries) {
                String canonicalSec = e.getCanonicalSectionKey();
                String dedupeKey = (canonicalSec + "|" + normalizeCodeToken(e.getCourseCode()) + "|"
                        + e.getDayOrDateDisplay() + "|" + e.getStartTime() + "|" + e.getEndTime()).toUpperCase(Locale.ROOT);
                if (!seenPublishedKeys.add(dedupeKey)) {
                    throw new IllegalStateException("Duplicate class slot detected during transactional publish: "
                            + canonicalSec + " " + e.getCourseCode() + " " + e.getDayOrDateDisplay());
                }

                Course matchedCourse = resolveCourseRecord(e, dbCourses);
                Faculty matchedFac = resolveFacultyRecord(e, dbFaculty);
                String facKey = (matchedFac != null ? matchedFac.getUserId() : e.getFacultyName())
                        + "|" + (matchedCourse != null ? matchedCourse.getCourseId() : normalizeCodeToken(e.getCourseCode()))
                        + "|" + canonicalSec;

                FacultyRoutine fr = createdFacRoutines.get(facKey);
                if (fr == null) {
                    String frId = "RTN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
                    fr = new FacultyRoutine(
                            frId, dept, semLabel, canonicalSec,
                            matchedCourse != null ? matchedCourse.getCourseId() : normalizeCodeToken(e.getCourseCode()),
                            e.getCourseCode(), e.getCourseName(),
                            matchedFac != null ? matchedFac.getUserId() : "",
                            matchedFac != null ? matchedFac.getName() : e.getFacultyName(),
                            targetMaster.getSourceFileName(), targetMaster.getSourceFileType(),
                            targetMaster.getStoredFilePath(), FacultyRoutine.STATUS_VERIFIED,
                            adminUserId, "Auto-generated from Master Routine " + masterRoutineId);
                    fr.setBatch(MasterRoutineEntry.normalizeBatch(e.getBatch()));
                    fr.setAcademicYear(targetMaster.getAcademicYear());
                    fr.setMasterRoutineId(masterRoutineId);
                    fr.setSectionRoutineId(e.getSectionRoutineId());
                    fr.setPublicationStatus(SectionRoutine.PUB_PUBLISHED);
                    createdFacRoutines.put(facKey, fr);
                    allRoutines.add(fr);
                }

                String slotId = "SLT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
                RoutineClassSlot slot = new RoutineClassSlot(
                        slotId, fr.getRoutineId(),
                        matchedCourse != null ? matchedCourse.getCourseId() : normalizeCodeToken(e.getCourseCode()),
                        e.getCourseCode(),
                        matchedFac != null ? matchedFac.getUserId() : "",
                        semLabel,
                        MasterRoutineEntry.normalizeSection(e.getSection()),
                        e.getDayOfWeek(), e.getSpecificDate(),
                        e.getEffectiveFrom(), e.getEffectiveTo(),
                        e.getStartTime(), e.getEndTime(), e.getRoom(), true);
                slot.setDepartment(dept);
                slot.setBatch(MasterRoutineEntry.normalizeBatch(e.getBatch()));
                slot.setCourseName(e.getCourseName());
                slot.setFacultyName(matchedFac != null ? matchedFac.getName() : e.getFacultyName());
                slot.setMasterRoutineId(masterRoutineId);
                slot.setSectionRoutineId(e.getSectionRoutineId());
                slot.setMasterEntryId(e.getEntryId());
                slot.setPublicationStatus(SectionRoutine.PUB_PUBLISHED);
                allSlots.add(slot);

                e.setLinkedSlotId(slotId);
                e.setConfidenceStatus(MasterRoutineEntry.CONF_VERIFIED);
                e.setAdminConfirmed(true);
            }

            targetMaster.setProcessingStatus(MasterRoutine.STATUS_PUBLISHED);
            targetMaster.setPublishedAt(nowStr);
            targetMaster.setUpdatedAt(nowStr);

            // Step 4: Strict atomic write of all 5 tables
            saveListStrict(allMasters, MASTER_ROUTINES_FILE);
            saveListStrict(allEntries, MASTER_ENTRIES_FILE);
            saveListStrict(allSections, SECTION_ROUTINES_FILE);
            saveListStrict(allRoutines, ROUTINES_FILE);
            saveListStrict(allSlots, ROUTINE_SLOTS_FILE);
            return findMasterRoutineById(masterRoutineId);
        } catch (Exception ex) {
            restoreFileBytes(MASTER_ROUTINES_FILE, snapMasters);
            restoreFileBytes(MASTER_ENTRIES_FILE, snapEntries);
            restoreFileBytes(SECTION_ROUTINES_FILE, snapSections);
            restoreFileBytes(ROUTINES_FILE, snapRoutines);
            restoreFileBytes(ROUTINE_SLOTS_FILE, snapSlots);
            if (ex instanceof IOException) throw (IOException) ex;
            if (ex instanceof RuntimeException) throw (RuntimeException) ex;
            throw new IOException("Transactional publish rolled back cleanly: " + ex.getMessage(), ex);
        }
    }

    public synchronized void deleteMasterRoutineSafely(String adminUserId, String masterRoutineId) {
        requireAdmin(adminUserId);
        if (masterRoutineId == null) return;
        List<MasterRoutine> allMasters = loadMasterRoutines();
        for (MasterRoutine m : allMasters) {
            if (Objects.equals(masterRoutineId, m.getMasterRoutineId())) {
                deleteStoredRoutineFileQuietly(m.getStoredFilePath());
                break;
            }
        }
        allMasters.removeIf(m -> Objects.equals(masterRoutineId, m.getMasterRoutineId()));
        saveMasterRoutines(allMasters);

        List<MasterRoutineEntry> entries = loadMasterEntries();
        if (entries.removeIf(e -> Objects.equals(masterRoutineId, e.getMasterRoutineId()))) {
            saveMasterEntries(entries);
        }
        List<SectionRoutine> secs = loadSectionRoutines();
        if (secs.removeIf(s -> Objects.equals(masterRoutineId, s.getMasterRoutineId()))) {
            saveSectionRoutines(secs);
        }
        List<FacultyRoutine> frs = loadRoutines();
        if (frs.removeIf(r -> Objects.equals(masterRoutineId, r.getMasterRoutineId()))) {
            saveRoutines(frs);
        }
        List<RoutineClassSlot> sls = loadRoutineSlots();
        if (sls.removeIf(s -> Objects.equals(masterRoutineId, s.getMasterRoutineId()))) {
            saveRoutineSlots(sls);
        }
    }

    /**
     * Service/DB-level authorization for Student Routine view:
     * NEVER accepts a client-supplied section or batch; resolves Student identity strictly
     * from students.dat and returns ONLY published routine data belonging to that student's
     * Department + Batch + Section + Active Semester.
     */
    public synchronized StudentRoutineResult getAuthorizedStudentRoutine(String callerUserId, String studentUserId) {
        if (callerUserId == null || studentUserId == null
                || (!Objects.equals(callerUserId, studentUserId) && !isAdminAccount(callerUserId))) {
            throw new SecurityException("Access denied: students may only view their own assigned class routine.");
        }
        Student student = findStudentById(studentUserId);
        if (student == null) {
            throw new IllegalArgumentException("Authenticated student record was not found.");
        }
        String dept = student.getDepartment() != null && !student.getDepartment().trim().isEmpty()
                ? student.getDepartment().trim().toUpperCase(Locale.ROOT) : "CSE";
        String batch = student.getResolvedBatch();
        String section = MasterRoutineEntry.normalizeSection(student.getSection());
        String semPref = student.getCurrentSemesterLabel();

        // Find strictly PUBLISHED SectionRoutine matching this student's department + batch + section
        List<SectionRoutine> matchingPublished = new ArrayList<>();
        for (SectionRoutine sr : loadSectionRoutines()) {
            if (!SectionRoutine.PUB_PUBLISHED.equalsIgnoreCase(sr.getPublicationStatus())) continue;
            if (!sectionRoutineMatchesStudent(sr, dept, batch, section)) continue;
            if (!semPref.isEmpty() && !semPref.equalsIgnoreCase(sr.getSemesterLabel())) continue;
            matchingPublished.add(sr);
        }
        matchingPublished.sort((a, b) -> {
            String pa = a.getPublishedAt() != null ? a.getPublishedAt() : "";
            String pb = b.getPublishedAt() != null ? b.getPublishedAt() : "";
            return pb.compareTo(pa);
        });

        SectionRoutine activeSectionRoutine = matchingPublished.isEmpty() ? null : matchingPublished.get(0);
        String activeSem = activeSectionRoutine != null ? activeSectionRoutine.getSemesterLabel()
                : (!semPref.isEmpty() ? semPref : "Semester " + student.getSemester());

        List<Course> enrolledCourses = getCoursesForStudent(student.getUserId());
        Set<String> enrolledSubSections = new HashSet<>();
        String stuSecUpper = section.toUpperCase(Locale.ROOT);
        for (Course c : enrolledCourses) {
            if (c.getCourseSection() != null && !c.getCourseSection().trim().isEmpty()) {
                String csUpper = MasterRoutineEntry.normalizeSection(c.getCourseSection()).toUpperCase(Locale.ROOT);
                // Only match sub-sections belonging to THIS student's cohort section (e.g. 69_N -> 69_N1, A -> A1)
                if (csUpper.equals(stuSecUpper)
                        || (!stuSecUpper.isEmpty() && csUpper.startsWith(stuSecUpper)
                        && (csUpper.length() == stuSecUpper.length() || Character.isDigit(csUpper.charAt(stuSecUpper.length()))))) {
                    enrolledSubSections.add(csUpper);
                }
            }
        }

        List<RoutineClassSlot> studentSlots = new ArrayList<>();
        Set<String> seenSlotIds = new HashSet<>();
        String resolvedStuSecBatch = student.getResolvedSectionBatch();
        for (RoutineClassSlot sl : loadRoutineSlots()) {
            if (!sl.isPublishedActive()) continue;
            boolean directSecMatch = activeSectionRoutine != null
                    && Objects.equals(activeSectionRoutine.getSectionRoutineId(), sl.getSectionRoutineId());
            boolean fallbackDirectCohort = matchesSlotToStudentDirectly(
                    sl, student, dept, resolvedStuSecBatch, section, semPref);
            String slSecUpper = MasterRoutineEntry.normalizeSection(sl.getSection()).toUpperCase(Locale.ROOT);
            boolean enrolledLabMatch = !batch.isEmpty()
                    && (sl.getBatch().isEmpty() || sl.getBatch().equalsIgnoreCase(batch))
                    && enrolledSubSections.contains(slSecUpper)
                    && sl.getCourseId() != null
                    && enrolledCourses.stream().anyMatch(c -> Objects.equals(c.getCourseId(), sl.getCourseId()));
            if ((directSecMatch || fallbackDirectCohort || enrolledLabMatch) && seenSlotIds.add(sl.getSlotId())) {
                studentSlots.add(sl);
            }
        }

        String msg = activeSectionRoutine != null
                ? "Verified routine published for " + activeSectionRoutine.getDisplayTitle() + " (" + activeSem + ")"
                : (studentSlots.isEmpty()
                ? "No published routine available yet for " + (batch.isEmpty() ? section : "Batch " + batch + " – Section " + section) + "."
                : "Showing published course schedule entries for Section " + section + ".");

        return new StudentRoutineResult(student, dept, batch, section, activeSem, activeSectionRoutine, studentSlots, msg);
    }

    /**
     * Explicit backend authorization barrier preventing cross-section direct queries.
     */
    public synchronized List<RoutineClassSlot> getPublishedSlotsForSectionAuthorized(String requesterUserId,
                                                                                     String requestedBatch,
                                                                                     String requestedSection,
                                                                                     String semesterLabel) {
        User requester = findUserAccountById(requesterUserId);
        if (requester == null) {
            throw new SecurityException("Unauthenticated access rejected.");
        }
        String cleanBatch = MasterRoutineEntry.normalizeBatch(requestedBatch);
        String cleanSec = MasterRoutineEntry.normalizeSection(requestedSection);
        if (cleanBatch.isEmpty()) {
            String[] parsedPair = parseBatchAndSection(requestedSection);
            cleanBatch = parsedPair[0];
            if (!parsedPair[1].isEmpty()) cleanSec = parsedPair[1];
        }

        if (requester instanceof Student) {
            Student stu = (Student) requester;
            String stuBatch = stu.getResolvedBatch();
            String stuSec = MasterRoutineEntry.normalizeSection(stu.getSection());
            if (!stuSec.equalsIgnoreCase(cleanSec)
                    || (!cleanBatch.isEmpty() && !stuBatch.isEmpty() && !stuBatch.equalsIgnoreCase(cleanBatch))) {
                throw new SecurityException("Access denied: Student " + stu.getStudentId()
                        + " (" + stuBatch + "-" + stuSec + ") cannot access routine for "
                        + cleanBatch + "-" + cleanSec + ".");
            }
        } else if (requester instanceof Faculty) {
            String checkSec = !cleanBatch.isEmpty() ? cleanBatch + "-" + cleanSec : cleanSec;
            if (!isFacultyAuthorizedForSection(requester.getUserId(), checkSec)) {
                throw new SecurityException("Access denied: Faculty is not assigned to section " + checkSec + ".");
            }
        } else if (!"Admin".equalsIgnoreCase(requester.getRole())) {
            throw new SecurityException("Access denied.");
        }

        List<RoutineClassSlot> out = new ArrayList<>();
        for (RoutineClassSlot sl : loadRoutineSlots()) {
            if (!sl.isPublishedActive()) continue;
            if (!MasterRoutineEntry.normalizeSection(sl.getSection()).equalsIgnoreCase(cleanSec)) continue;
            if (!cleanBatch.isEmpty() && !sl.getBatch().isEmpty()
                    && !cleanBatch.equalsIgnoreCase(MasterRoutineEntry.normalizeBatch(sl.getBatch()))) {
                continue;
            }
            if (semesterLabel != null && !semesterLabel.trim().isEmpty()
                    && sl.getSemester() != null && !sl.getSemester().trim().isEmpty()
                    && !semesterLabel.trim().equalsIgnoreCase(sl.getSemester().trim())) {
                continue;
            }
            out.add(sl);
        }
        return out;
    }

    public synchronized List<RoutineClassSlot> getPublishedRoutineSlotsForFaculty(String callerUserId,
                                                                                  String targetFacultyUserId,
                                                                                  String semesterFilter) {
        if (callerUserId == null || (!Objects.equals(callerUserId, targetFacultyUserId) && !isAdminAccount(callerUserId))) {
            throw new SecurityException("Access denied: faculty members may only view their own assigned schedule.");
        }
        return getRoutineSlotsForFaculty(targetFacultyUserId, semesterFilter);
    }

    public synchronized Set<String> getAssignedSectionsForFacultyCourse(String facultyUserId, Course course) {
        Set<String> sections = new LinkedHashSet<>();
        if (course == null || facultyUserId == null) return sections;
        Faculty fac = findFacultyById(facultyUserId);
        // Priority 1: Published Master / Routine slots for this course + faculty (single source of truth!)
        for (RoutineClassSlot sl : loadRoutineSlots()) {
            if (!sl.isPublishedActive()) continue;
            boolean sameCourse = Objects.equals(course.getCourseId(), sl.getCourseId())
                    || (sl.getCourseCode() != null && course.getCourseCode() != null
                    && normalizeCodeToken(course.getCourseCode()).equals(normalizeCodeToken(sl.getCourseCode())));
            if (!sameCourse) continue;
            if (!matchesFacultySlot(sl.getFacultyUserId(), null, sl.getFacultyName(), facultyUserId, fac)) continue;
            String key = sl.getDisplayBatchSection();
            if (!key.isEmpty()) sections.add(key);
        }
        if (fac != null) {
            for (String s : fac.getSectionsForCourse(course.getCourseId())) {
                if (s != null && !s.trim().isEmpty()) sections.add(s.trim());
            }
            for (String s : fac.getAssignedSections()) {
                if (s != null && !s.trim().isEmpty()) sections.add(s.trim());
            }
        }
        if (course.getCourseSection() != null && !course.getCourseSection().trim().isEmpty()) {
            sections.add(course.getCourseSection().trim());
        }
        for (Student st : getStudentsForCourse(course.getCourseId())) {
            if (st.getSection() != null && !st.getSection().trim().isEmpty()) {
                String b = st.getResolvedBatch();
                String s = MasterRoutineEntry.normalizeSection(st.getSection());
                if (!s.contains("_") && !b.isEmpty()) {
                    sections.add(MasterRoutineEntry.canonicalBatchSectionKey(b, s));
                } else {
                    sections.add(st.getSection().trim());
                }
            }
        }
        return sections;
    }

    // ---- Shared Normalization, Matching & Snapshot Helpers ----

    private boolean matchesFacultySlot(String slotFacUserId, String slotFacId, String slotFacName,
                                       String targetFacUserId, Faculty targetFac) {
        if (slotFacUserId != null && !slotFacUserId.trim().isEmpty()) {
            return Objects.equals(targetFacUserId, slotFacUserId.trim());
        }
        if (targetFac != null) {
            if (slotFacId != null && !slotFacId.trim().isEmpty() && targetFac.getFacultyId() != null) {
                return targetFac.getFacultyId().trim().equalsIgnoreCase(slotFacId.trim());
            }
            if (slotFacName != null && !slotFacName.trim().isEmpty() && targetFac.getName() != null) {
                return targetFac.getName().trim().equalsIgnoreCase(slotFacName.trim());
            }
        }
        return false;
    }

    private boolean sectionRoutineMatchesStudent(SectionRoutine sr, String dept, String stuBatch, String stuSec) {
        if (sr == null) return false;
        if (sr.getDepartment() != null && !sr.getDepartment().trim().isEmpty()
                && !dept.equalsIgnoreCase(sr.getDepartment().trim())) {
            return false;
        }
        String srBatch = MasterRoutineEntry.normalizeBatch(sr.getBatch());
        String srSec = MasterRoutineEntry.normalizeSection(sr.getSection());
        if (!srSec.equalsIgnoreCase(stuSec)) return false;
        if (!srBatch.isEmpty() && !stuBatch.isEmpty()) {
            return srBatch.equalsIgnoreCase(stuBatch);
        }
        return true;
    }

    private boolean matchesSlotToStudentDirectly(RoutineClassSlot sl, Student student, String dept,
                                                 String stuSecBatch, String stuRawSec, String semPref) {
        if (!sl.getDepartment().isEmpty() && !dept.equalsIgnoreCase(sl.getDepartment())) return false;
        String slSem = sl.getSemester() != null ? sl.getSemester().trim() : "";
        if (!semPref.isEmpty() && !slSem.isEmpty() && !semPref.equalsIgnoreCase(slSem)) {
            String stuSess = student != null ? student.getResolvedAcademicSession() : "";
            String slSess = sl.getAcademicSession();
            boolean semMatch = (!stuSess.isEmpty() && stuSess.equalsIgnoreCase(slSem))
                    || (!slSess.isEmpty() && semPref.equalsIgnoreCase(slSess));
            if (!semMatch) return false;
        }
        String[] slPair = parseBatchAndSection(sl.getSection());
        String slBatch = !sl.getBatch().isEmpty() ? MasterRoutineEntry.normalizeBatch(sl.getBatch()) : slPair[0];
        String slPureSec = !slPair[1].isEmpty() ? slPair[1] : MasterRoutineEntry.normalizeSection(sl.getSection());

        String[] stuPair = parseBatchAndSection(stuRawSec);
        String effStuBatch = !stuPair[0].isEmpty() ? stuPair[0] : stuSecBatch;
        String stuPureSec = !stuPair[1].isEmpty() ? stuPair[1] : MasterRoutineEntry.normalizeSection(stuRawSec);

        if (!slPureSec.equalsIgnoreCase(stuPureSec)
                && !normalizeSectionStorageKey(sl.getCanonicalSectionKey()).equalsIgnoreCase(normalizeSectionStorageKey(stuRawSec))) {
            return false;
        }
        if (!slBatch.isEmpty() && !effStuBatch.isEmpty()) {
            return slBatch.equalsIgnoreCase(effStuBatch);
        }
        return true;
    }

    private boolean matchesSlotToRequestedSection(RoutineClassSlot sl, String reqBatch, String reqSec, String rawRequested) {
        String slSec = MasterRoutineEntry.normalizeSection(sl.getSection());
        String slBatch = MasterRoutineEntry.normalizeBatch(sl.getBatch());
        String cleanRaw = rawRequested != null ? rawRequested.trim() : "";

        if (sl.getCanonicalSectionKey().equalsIgnoreCase(cleanRaw) || slSec.equalsIgnoreCase(cleanRaw)) {
            if (!reqBatch.isEmpty() && !slBatch.isEmpty()) return reqBatch.equalsIgnoreCase(slBatch);
            return true;
        }
        if (!reqSec.isEmpty() && slSec.equalsIgnoreCase(reqSec)) {
            if (!reqBatch.isEmpty() && !slBatch.isEmpty()) return reqBatch.equalsIgnoreCase(slBatch);
            return true;
        }
        return false;
    }

    private boolean matchesStudentToBatchSection(Student s, String reqBatch, String reqSec, String rawRequested) {
        String stuRawSec = s.getSection() != null ? s.getSection().trim() : "";
        String[] stuPair = parseBatchAndSection(stuRawSec);
        String stuBatch = !stuPair[0].isEmpty() ? stuPair[0] : s.getResolvedBatch();
        String stuPureSec = !stuPair[1].isEmpty() ? stuPair[1] : MasterRoutineEntry.normalizeSection(stuRawSec);
        String stuCanon = MasterRoutineEntry.canonicalBatchSectionKey(stuBatch, stuRawSec);
        String cleanRaw = rawRequested != null ? rawRequested.trim() : "";

        if (stuRawSec.equalsIgnoreCase(cleanRaw) || stuCanon.equalsIgnoreCase(cleanRaw)) return true;
        if (!reqSec.isEmpty() && stuPureSec.equalsIgnoreCase(reqSec)) {
            if (!reqBatch.isEmpty() && !stuBatch.isEmpty()) {
                return reqBatch.equalsIgnoreCase(stuBatch);
            }
            return true;
        }
        return false;
    }

    private boolean sectionMatchesString(String candidate, String reqBatch, String reqSec, String rawRequested) {
        if (candidate == null || candidate.trim().isEmpty()) return false;
        String[] candPair = parseBatchAndSection(candidate);
        if (candidate.trim().equalsIgnoreCase(rawRequested.trim())) return true;
        if (!reqSec.isEmpty() && candPair[1].equalsIgnoreCase(reqSec)) {
            if (!reqBatch.isEmpty() && !candPair[0].isEmpty()) return reqBatch.equalsIgnoreCase(candPair[0]);
            return true;
        }
        return false;
    }

    public static String normalizeSectionStorageKey(String section) {
        if (section == null) return "";
        String[] pair = parseBatchAndSection(section);
        if (!pair[0].isEmpty() && !pair[1].isEmpty()) {
            return MasterRoutineEntry.canonicalBatchSectionKey(pair[0], pair[1]);
        }
        return MasterRoutineEntry.normalizeSection(section);
    }

    private static String[] parseBatchAndSection(String raw) {
        if (raw == null) return new String[]{"", ""};
        String s = raw.trim();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?i)^(?:batch\\s*[:#-]?\\s*)?(\\d{2,4})\\s*[-_\\s–—/]+\\s*(?:sec(?:tion)?\\s*[:#-]?\\s*)?([A-Z0-9]{1,6})$")
                .matcher(s);
        if (m.find()) {
            return new String[]{m.group(1).trim(), m.group(2).trim()};
        }
        return new String[]{"", MasterRoutineEntry.normalizeSection(s)};
    }

    private Course resolveCourseRecord(MasterRoutineEntry e, List<Course> courses) {
        if (e.getCourseId() != null) {
            for (Course c : courses) if (Objects.equals(e.getCourseId(), c.getCourseId())) return c;
        }
        String code = normalizeCodeToken(e.getCourseCode());
        for (Course c : courses) {
            if (code.equals(normalizeCodeToken(c.getCourseCode()))
                    || code.equals(normalizeCodeToken(c.getCourseId()))) {
                return c;
            }
        }
        return null;
    }

    private Faculty resolveFacultyRecord(MasterRoutineEntry e, List<Faculty> faculties) {
        if (e.getFacultyUserId() != null) {
            for (Faculty f : faculties) if (Objects.equals(e.getFacultyUserId(), f.getUserId())) return f;
        }
        if (!e.getFacultyId().isEmpty()) {
            for (Faculty f : faculties) {
                if (f.getFacultyId() != null && e.getFacultyId().equalsIgnoreCase(f.getFacultyId().trim())) return f;
            }
        }
        return null;
    }

    private static String normalizeCodeToken(String code) {
        return code == null ? "" : code.replaceAll("[\\s\\-_]+", "").toUpperCase(Locale.ROOT);
    }

    private byte[] readFileBytesIfExists(String path) throws IOException {
        File f = new File(dataPath(path));
        return (f.exists() && f.isFile()) ? Files.readAllBytes(f.toPath()) : null;
    }

    private void restoreFileBytes(String path, byte[] bytes) {
        try {
            File f = new File(dataPath(path));
            if (bytes == null) {
                Files.deleteIfExists(f.toPath());
            } else {
                createDataDirectory();
                Files.write(f.toPath(), bytes);
            }
        } catch (IOException ignored) {
        }
    }

    // =========================================================================
    //  SUPPORT TICKET SYSTEM (Student / Faculty <-> Admin) + NOTIFICATIONS
    // =========================================================================

    public synchronized List<SupportTicket> loadSupportTickets() {
        return loadList(TICKETS_FILE);
    }

    public synchronized void saveSupportTickets(List<SupportTicket> list) {
        saveList(list, TICKETS_FILE);
    }

    public synchronized List<TicketReply> loadTicketReplies() {
        return loadList(TICKET_REPLIES_FILE);
    }

    public synchronized void saveTicketReplies(List<TicketReply> list) {
        saveList(list, TICKET_REPLIES_FILE);
    }

    private List<User> getAdminUsers() {
        List<User> admins = new ArrayList<>();
        for (User u : loadUsers()) {
            if ("Admin".equalsIgnoreCase(u.getRole())) {
                admins.add(u);
            }
        }
        return admins;
    }

    private String storeTicketAttachment(File sourceFile, String prefixId) {
        if (sourceFile == null || !sourceFile.exists() || !sourceFile.isFile()) return null;
        try {
            File dir = new File(dataPath(TICKET_ATTACHMENTS_DIR));
            if (!dir.exists()) dir.mkdirs();
            String safeName = sourceFile.getName().replaceAll("[^A-Za-z0-9._-]", "_");
            String destName = prefixId + "_" + safeName;
            File dest = new File(dir, destName);
            Files.copy(sourceFile.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return dest.getPath();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to save ticket attachment: " + ex.getMessage(), ex);
        }
    }

    public synchronized SupportTicket createSupportTicket(String callerUserId,
                                                          String subject,
                                                          String category,
                                                          String description,
                                                          String priority,
                                                          File attachmentFile) {
        User caller = findUserAccountById(callerUserId);
        if (!(caller instanceof Student || caller instanceof Faculty)) {
            throw new SecurityException("Only authenticated Student or Faculty accounts can submit support tickets.");
        }
        if (subject == null || subject.trim().isEmpty()) {
            throw new IllegalArgumentException("Ticket Subject is required.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new IllegalArgumentException("Issue Category is required.");
        }
        if (description == null || description.trim().isEmpty()) {
            throw new IllegalArgumentException("Issue Description is required.");
        }
        String cleanPriority = (priority != null && SupportTicket.PRIORITIES.contains(priority.trim()))
                ? priority.trim() : SupportTicket.PRIORITY_MEDIUM;

        String dateStamp = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        String ticketId = "TKT-" + dateStamp + "-" + suffix;

        SupportTicket ticket = new SupportTicket();
        ticket.setTicketId(ticketId);
        ticket.setSenderUserId(caller.getUserId());
        ticket.setSenderName(caller.getName());
        ticket.setSenderEmail(caller.getEmail());
        if (caller instanceof Student) {
            Student s = (Student) caller;
            ticket.setSenderDisplayId(s.getStudentId());
            ticket.setSenderRole("Student");
            ticket.setSenderDepartment(s.getDepartment());
        } else {
            Faculty f = (Faculty) caller;
            ticket.setSenderDisplayId(f.getFacultyId());
            ticket.setSenderRole("Faculty");
            ticket.setSenderDepartment(f.getDepartment());
        }
        ticket.setSubject(subject.trim());
        ticket.setCategory(category.trim());
        ticket.setDescription(description.trim());
        ticket.setPriority(cleanPriority);
        ticket.setStatus(SupportTicket.STATUS_OPEN);
        ticket.setUnreadByAdmin(true);
        ticket.setUnreadByOwner(false);

        if (attachmentFile != null) {
            String storedPath = storeTicketAttachment(attachmentFile, ticketId);
            if (storedPath != null) {
                ticket.setAttachmentName(attachmentFile.getName());
                ticket.setAttachmentPath(storedPath);
            }
        }

        List<SupportTicket> tickets = loadSupportTickets();
        tickets.add(ticket);
        saveSupportTickets(tickets);

        String notifTitle = "New Support Ticket [" + ticket.getTicketId() + "]: " + ticket.getSubject();
        String notifBody = "From " + ticket.getSenderName() + " (" + ticket.getSenderRole() + " - "
                + ticket.getSenderDisplayId() + ") | Category: " + ticket.getCategory()
                + " | Priority: " + ticket.getPriority() + "\n" + ticket.getDescription();
        for (User admin : getAdminUsers()) {
            deliverTicketNotification(admin.getUserId(), "Admin", ticket,
                    StudentNotification.TYPE_SUPPORT_TICKET, notifTitle, notifBody,
                    ticket.getSenderName() + " (" + ticket.getSenderRole() + ")");
        }
        return ticket;
    }

    public synchronized List<SupportTicket> getTicketsForUser(String callerUserId) {
        if (callerUserId == null || callerUserId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<SupportTicket> out = new ArrayList<>();
        for (SupportTicket t : loadSupportTickets()) {
            if (Objects.equals(callerUserId, t.getSenderUserId())) {
                out.add(t);
            }
        }
        out.sort((a, b) -> {
            String ua = a.getUpdatedAt() != null ? a.getUpdatedAt() : "";
            String ub = b.getUpdatedAt() != null ? b.getUpdatedAt() : "";
            return ub.compareTo(ua);
        });
        return out;
    }

    public synchronized List<SupportTicket> getAllTicketsForAdmin(String callerUserId,
                                                                  String roleFilter,
                                                                  String statusFilter,
                                                                  String priorityFilter,
                                                                  String searchQuery) {
        requireAdmin(callerUserId);
        String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
        String rFilter = roleFilter != null ? roleFilter.trim() : "All";
        String sFilter = statusFilter != null ? statusFilter.trim() : "All";
        String pFilter = priorityFilter != null ? priorityFilter.trim() : "All";

        List<SupportTicket> out = new ArrayList<>();
        for (SupportTicket t : loadSupportTickets()) {
            if (!"All".equalsIgnoreCase(rFilter) && !"All Roles".equalsIgnoreCase(rFilter)
                    && (t.getSenderRole() == null || !t.getSenderRole().equalsIgnoreCase(rFilter))) {
                continue;
            }
            if (!"All".equalsIgnoreCase(sFilter) && !"All Statuses".equalsIgnoreCase(sFilter)
                    && (t.getStatus() == null || !t.getStatus().equalsIgnoreCase(sFilter))) {
                continue;
            }
            if (!"All".equalsIgnoreCase(pFilter) && !"All Priorities".equalsIgnoreCase(pFilter)
                    && (t.getPriority() == null || !t.getPriority().equalsIgnoreCase(pFilter))) {
                continue;
            }
            if (!q.isEmpty()) {
                String hay = ((t.getTicketId() != null ? t.getTicketId() : "") + " "
                        + (t.getSenderName() != null ? t.getSenderName() : "") + " "
                        + (t.getSenderDisplayId() != null ? t.getSenderDisplayId() : "") + " "
                        + (t.getSubject() != null ? t.getSubject() : "") + " "
                        + (t.getCategory() != null ? t.getCategory() : "")).toLowerCase(Locale.ROOT);
                if (!hay.contains(q)) continue;
            }
            out.add(t);
        }
        out.sort((a, b) -> {
            String ua = a.getUpdatedAt() != null ? a.getUpdatedAt() : "";
            String ub = b.getUpdatedAt() != null ? b.getUpdatedAt() : "";
            return ub.compareTo(ua);
        });
        return out;
    }

    public synchronized SupportTicket getTicketAuthorized(String callerUserId, String ticketId) {
        if (callerUserId == null || ticketId == null) {
            throw new IllegalArgumentException("User ID and Ticket ID are required.");
        }
        SupportTicket found = null;
        for (SupportTicket t : loadSupportTickets()) {
            if (Objects.equals(ticketId, t.getTicketId())) {
                found = t;
                break;
            }
        }
        if (found == null) {
            throw new IllegalArgumentException("Support ticket not found: " + ticketId);
        }
        if (!isAdminAccount(callerUserId) && !Objects.equals(callerUserId, found.getSenderUserId())) {
            throw new SecurityException("Access denied: you are not authorized to access ticket " + ticketId + ".");
        }
        return found;
    }

    public synchronized List<TicketReply> getTicketRepliesAuthorized(String callerUserId, String ticketId) {
        getTicketAuthorized(callerUserId, ticketId);
        List<TicketReply> replies = new ArrayList<>();
        for (TicketReply r : loadTicketReplies()) {
            if (Objects.equals(ticketId, r.getTicketId())) {
                replies.add(r);
            }
        }
        replies.sort((a, b) -> {
            String ca = a.getCreatedAt() != null ? a.getCreatedAt() : "";
            String cb = b.getCreatedAt() != null ? b.getCreatedAt() : "";
            return ca.compareTo(cb);
        });
        return replies;
    }

    public synchronized TicketReply addTicketReply(String callerUserId,
                                                   String ticketId,
                                                   String messageText,
                                                   File attachmentFile) {
        SupportTicket authorized = getTicketAuthorized(callerUserId, ticketId);
        if (messageText == null || messageText.trim().isEmpty()) {
            throw new IllegalArgumentException("Reply message cannot be empty.");
        }
        User caller = findUserAccountById(callerUserId);
        if (caller == null) {
            throw new SecurityException("Authenticated user account required.");
        }
        boolean callerIsAdmin = isAdminAccount(callerUserId);

        String replyId = "RPL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        TicketReply reply = new TicketReply(
                replyId,
                authorized.getTicketId(),
                caller.getUserId(),
                caller.getName(),
                caller.getRole(),
                messageText.trim()
        );
        if (attachmentFile != null) {
            String storedPath = storeTicketAttachment(attachmentFile, replyId);
            if (storedPath != null) {
                reply.setAttachmentName(attachmentFile.getName());
                reply.setAttachmentPath(storedPath);
            }
        }

        List<TicketReply> replies = loadTicketReplies();
        replies.add(reply);
        saveTicketReplies(replies);

        String nowStr = LocalDateTime.now().toString();
        List<SupportTicket> tickets = loadSupportTickets();
        SupportTicket savedTicket = authorized;
        for (SupportTicket t : tickets) {
            if (Objects.equals(ticketId, t.getTicketId())) {
                t.setUpdatedAt(nowStr);
                if (callerIsAdmin) {
                    t.setUnreadByOwner(true);
                    t.setUnreadByAdmin(false);
                } else {
                    t.setUnreadByAdmin(true);
                    t.setUnreadByOwner(false);
                }
                savedTicket = t;
                break;
            }
        }
        saveSupportTickets(tickets);

        String preview = messageText.trim().length() > 160
                ? messageText.trim().substring(0, 157) + "..."
                : messageText.trim();

        if (callerIsAdmin) {
            String title = "Admin Reply on Ticket [" + savedTicket.getTicketId() + "]: " + savedTicket.getSubject();
            String body = caller.getName() + " (Admin) replied:\n\"" + preview + "\"\nCurrent Status: " + savedTicket.getStatus();
            deliverTicketNotification(savedTicket.getSenderUserId(), savedTicket.getSenderRole(), savedTicket,
                    StudentNotification.TYPE_TICKET_REPLY, title, body, caller.getName() + " (Admin)");
        } else {
            String title = "New Reply on Ticket [" + savedTicket.getTicketId() + "] from " + caller.getName();
            String body = caller.getName() + " (" + caller.getRole() + ") replied on \""
                    + savedTicket.getSubject() + "\":\n\"" + preview + "\"";
            for (User admin : getAdminUsers()) {
                deliverTicketNotification(admin.getUserId(), "Admin", savedTicket,
                        StudentNotification.TYPE_TICKET_REPLY, title, body,
                        caller.getName() + " (" + caller.getRole() + ")");
            }
        }
        return reply;
    }

    public synchronized SupportTicket updateTicketStatus(String callerUserId, String ticketId, String newStatus) {
        requireAdmin(callerUserId);
        if (newStatus == null || !SupportTicket.STATUSES.contains(newStatus.trim())) {
            throw new IllegalArgumentException("Invalid support ticket status: " + newStatus);
        }
        User admin = findUserAccountById(callerUserId);
        String adminName = admin != null ? admin.getName() : "Administrator";
        String cleanStatus = newStatus.trim();
        String nowStr = LocalDateTime.now().toString();

        List<SupportTicket> tickets = loadSupportTickets();
        SupportTicket updated = null;
        String previousStatus = "";
        for (SupportTicket t : tickets) {
            if (Objects.equals(ticketId, t.getTicketId())) {
                previousStatus = t.getStatus();
                t.setStatus(cleanStatus);
                t.setUpdatedAt(nowStr);
                t.setUnreadByOwner(true);
                updated = t;
                break;
            }
        }
        if (updated == null) {
            throw new IllegalArgumentException("Support ticket not found: " + ticketId);
        }
        saveSupportTickets(tickets);

        if (!Objects.equals(previousStatus, cleanStatus)) {
            String title = "Ticket [" + updated.getTicketId() + "] Status: " + cleanStatus;
            String body = "Your support ticket \"" + updated.getSubject() + "\" changed status from "
                    + previousStatus + " -> " + cleanStatus + " (updated by " + adminName + ").";
            deliverTicketNotification(updated.getSenderUserId(), updated.getSenderRole(), updated,
                    StudentNotification.TYPE_TICKET_STATUS, title, body, adminName + " (Admin)");
        }
        return updated;
    }

    public synchronized void markTicketViewed(String callerUserId, String ticketId) {
        SupportTicket ticket = getTicketAuthorized(callerUserId, ticketId);
        boolean admin = isAdminAccount(callerUserId);

        List<SupportTicket> tickets = loadSupportTickets();
        boolean ticketChanged = false;
        for (SupportTicket t : tickets) {
            if (Objects.equals(ticket.getTicketId(), t.getTicketId())) {
                if (admin && t.isUnreadByAdmin()) {
                    t.setUnreadByAdmin(false);
                    ticketChanged = true;
                } else if (!admin && t.isUnreadByOwner()) {
                    t.setUnreadByOwner(false);
                    ticketChanged = true;
                }
                break;
            }
        }
        if (ticketChanged) saveSupportTickets(tickets);

        List<StudentNotification> notifications = loadNotifications();
        boolean notifChanged = false;
        for (StudentNotification n : notifications) {
            if (n.isOwnedBy(callerUserId) && !n.isRead() && Objects.equals(ticketId, n.getTicketId())) {
                n.setRead(true);
                notifChanged = true;
            }
        }
        if (notifChanged) saveNotifications(notifications);
    }

    public synchronized int getUnreadTicketCountForUser(String userId) {
        if (userId == null) return 0;
        boolean admin = isAdminAccount(userId);
        int count = 0;
        for (SupportTicket t : loadSupportTickets()) {
            if (admin) {
                if (t.isUnreadByAdmin()) count++;
            } else {
                if (Objects.equals(userId, t.getSenderUserId()) && t.isUnreadByOwner()) count++;
            }
        }
        return count;
    }

    private void deliverTicketNotification(String recipientUserId,
                                           String recipientRole,
                                           SupportTicket ticket,
                                           String purposeType,
                                           String title,
                                           String bodyText,
                                           String senderName) {
        if (recipientUserId == null || ticket == null) return;
        List<StudentNotification> list = loadNotifications();
        StudentNotification notif = new StudentNotification();
        notif.setNotificationId("NTF-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT));
        notif.setRecipientUserId(recipientUserId);
        notif.setRecipientRole(recipientRole);
        if ("Student".equalsIgnoreCase(recipientRole)) {
            notif.setStudentUserId(recipientUserId);
        }
        notif.setNotificationCategory(StudentNotification.CAT_TICKET);
        notif.setPurpose(purposeType);
        notif.setTicketId(ticket.getTicketId());
        notif.setTitle(title);
        notif.setDescription(bodyText);
        notif.setSenderName(senderName);
        notif.setFacultyName(senderName);
        notif.setCourseCode(ticket.getTicketId());
        notif.setCourseName(ticket.getCategory());
        notif.setSection(ticket.getPriority() + " Priority");
        notif.setRoomInfo("Status: " + ticket.getStatus());
        notif.setScheduledDate(LocalDate.now().toString());
        notif.setStartTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("hh:mm a")));
        notif.setPublishedAt(LocalDateTime.now().toString());
        notif.setRead(false);
        list.add(notif);
        saveNotifications(list);
    }

    private void deleteSupportTicketsForUser(String userId) {
        if (userId == null) return;
        List<SupportTicket> tickets = loadSupportTickets();
        Set<String> removedTicketIds = new HashSet<>();
        for (SupportTicket t : tickets) {
            if (Objects.equals(userId, t.getSenderUserId())) {
                removedTicketIds.add(t.getTicketId());
            }
        }
        if (!removedTicketIds.isEmpty()) {
            tickets.removeIf(t -> removedTicketIds.contains(t.getTicketId()));
            saveSupportTickets(tickets);

            List<TicketReply> replies = loadTicketReplies();
            if (replies.removeIf(r -> removedTicketIds.contains(r.getTicketId()))) {
                saveTicketReplies(replies);
            }

            List<StudentNotification> notifs = loadNotifications();
            if (notifs.removeIf(n -> n.getTicketId() != null && removedTicketIds.contains(n.getTicketId()))) {
                saveNotifications(notifs);
            }
        }
    }

    // =========================================================================
    //  PROFILE PICTURE, CONTACT PRIVACY & PERSONAL INFO MANAGEMENT
    // =========================================================================

    private void deleteProfileImageQuietly(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return;
        try {
            File f = new File(imagePath);
            if (f.exists() && f.isFile() && f.getAbsolutePath().contains("profile_images")) {
                Files.deleteIfExists(f.toPath());
            }
        } catch (IOException ignored) {
        }
    }

    public synchronized User uploadProfilePicture(String callerUserId, String targetUserId, File sourceFile) {
        if (callerUserId == null || !Objects.equals(callerUserId, targetUserId)) {
            throw new SecurityException("Access denied: you may only update your own profile picture.");
        }
        User target = findUserAccountById(targetUserId);
        if (target == null) {
            throw new IllegalArgumentException("User account not found.");
        }
        if (sourceFile == null || !sourceFile.exists() || !sourceFile.isFile()) {
            throw new IllegalArgumentException("Selected profile image file does not exist.");
        }
        if (sourceFile.length() <= 0) {
            throw new IllegalArgumentException("Profile image file cannot be empty.");
        }
        if (sourceFile.length() > MAX_PROFILE_IMAGE_BYTES) {
            throw new IllegalArgumentException("Profile image size must not exceed 5 MB.");
        }
        String lowerName = sourceFile.getName().toLowerCase(Locale.ROOT);
        String ext;
        if (lowerName.endsWith(".jpg")) ext = ".jpg";
        else if (lowerName.endsWith(".jpeg")) ext = ".jpeg";
        else if (lowerName.endsWith(".png")) ext = ".png";
        else {
            throw new IllegalArgumentException("Unsupported image format. Only JPG, JPEG, and PNG images are allowed.");
        }

        try {
            File dir = new File(dataPath(PROFILE_IMAGES_DIR));
            if (!dir.exists()) dir.mkdirs();
            String safeUserId = targetUserId.replaceAll("[^A-Za-z0-9_-]", "_");
            String fileName = safeUserId + "_" + System.currentTimeMillis() + ext;
            Path dest = dir.toPath().resolve(fileName);
            Files.copy(sourceFile.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);

            String previousPath = target.getProfileImagePath();
            target.setProfileImagePath(dest.toString());
            persistUpdatedUserRecord(target);
            if (previousPath != null && !previousPath.isEmpty() && !Objects.equals(previousPath, dest.toString())) {
                deleteProfileImageQuietly(previousPath);
            }
            return target;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store profile picture: " + ex.getMessage(), ex);
        }
    }

    public synchronized User removeProfilePicture(String callerUserId, String targetUserId) {
        if (callerUserId == null || !Objects.equals(callerUserId, targetUserId)) {
            throw new SecurityException("Access denied: you may only remove your own profile picture.");
        }
        User target = findUserAccountById(targetUserId);
        if (target == null) {
            throw new IllegalArgumentException("User account not found.");
        }
        String oldPath = target.getProfileImagePath();
        target.setProfileImagePath("");
        persistUpdatedUserRecord(target);
        deleteProfileImageQuietly(oldPath);
        return target;
    }

    public synchronized Student updateStudentOwnProfile(String callerUserId,
                                                        String studentUserId,
                                                        String phoneNumber,
                                                        String personalNotes) {
        if (callerUserId == null || !Objects.equals(callerUserId, studentUserId)) {
            throw new SecurityException("Access denied: students may only update their own personal profile.");
        }
        Student student = findStudentById(studentUserId);
        if (student == null) {
            throw new SecurityException("Access denied: authenticated Student account required.");
        }
        String cleanPhone = phoneNumber != null ? phoneNumber.trim() : "";
        if (!User.isValidPhoneNumber(cleanPhone)) {
            throw new IllegalArgumentException("Invalid phone number. Enter 7 to 15 digits (optional +, -, spaces, parentheses).");
        }
        student.setPhoneNumber(cleanPhone);
        if (personalNotes != null) {
            student.setPersonalNotes(personalNotes.trim());
        }
        // Explicitly preserve Admin-controlled academic fields untouched (studentId, department, batch, section, semester, program, academicSession)
        updateStudent(student);
        return findStudentById(studentUserId);
    }

    public synchronized Faculty updateFacultyOwnProfile(String callerUserId,
                                                        String facultyUserId,
                                                        String phoneNumber,
                                                        String officeRoom,
                                                        String personalNotes) {
        if (callerUserId == null || !Objects.equals(callerUserId, facultyUserId)) {
            throw new SecurityException("Access denied: faculty members may only update their own personal profile.");
        }
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new SecurityException("Access denied: authenticated Faculty account required.");
        }
        String cleanPhone = phoneNumber != null ? phoneNumber.trim() : "";
        if (!User.isValidPhoneNumber(cleanPhone)) {
            throw new IllegalArgumentException("Invalid phone number. Enter 7 to 15 digits (optional +, -, spaces, parentheses).");
        }
        faculty.setPhoneNumber(cleanPhone);
        if (officeRoom != null) faculty.setOfficeRoom(officeRoom.trim());
        if (personalNotes != null) faculty.setPersonalNotes(personalNotes.trim());
        // Explicitly preserve Admin-controlled Faculty ID, Department, Designation, Assigned Courses & Assigned Sections
        updateFaculty(faculty);
        return findFacultyById(facultyUserId);
    }

    public synchronized Student getStudentProfileAuthorized(String callerUserId, String targetStudentUserId) {
        if (callerUserId == null || targetStudentUserId == null) {
            throw new SecurityException("Authentication required.");
        }
        boolean isSelf = Objects.equals(callerUserId, targetStudentUserId);
        boolean isAdmin = isAdminAccount(callerUserId);
        boolean isTeachingFaculty = false;
        if (!isSelf && !isAdmin) {
            Faculty fac = findFacultyById(callerUserId);
            if (fac != null) {
                for (Course c : getCoursesForFaculty(fac.getUserId())) {
                    if (isStudentEnrolled(targetStudentUserId, c.getCourseId())) {
                        isTeachingFaculty = true;
                        break;
                    }
                }
            }
        }
        if (!isSelf && !isAdmin && !isTeachingFaculty) {
            throw new SecurityException("Access denied: you are not authorized to inspect this student's private profile.");
        }
        return findStudentById(targetStudentUserId);
    }

    private void persistUpdatedUserRecord(User user) {
        if (user instanceof Student) {
            updateStudent((Student) user);
        } else if (user instanceof Faculty) {
            updateFaculty((Faculty) user);
        } else if (user != null) {
            List<User> users = loadUsers();
            for (int i = 0; i < users.size(); i++) {
                if (Objects.equals(user.getUserId(), users.get(i).getUserId())) {
                    users.set(i, user);
                    break;
                }
            }
            saveUsers(users);
        }
    }

    // =========================================================================
    //  ADMIN FACULTY PROFILE, COURSE/SECTION ASSIGNMENTS & ROUTINE SYNC
    // =========================================================================

    public synchronized Faculty adminUpdateFacultyProfileAndAssignments(String adminUserId,
                                                                        String facultyUserId,
                                                                        String phoneNumber,
                                                                        String email,
                                                                        String department,
                                                                        String designation,
                                                                        List<String> assignedCourseIds,
                                                                        Map<String, List<String>> courseSectionsMap,
                                                                        List<String> generalSections) {
        requireAdmin(adminUserId);
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) {
            throw new IllegalArgumentException("Faculty account not found: " + facultyUserId);
        }
        String cleanPhone = phoneNumber != null ? phoneNumber.trim() : "";
        if (!User.isValidPhoneNumber(cleanPhone)) {
            throw new IllegalArgumentException("Invalid phone number. Enter 7 to 15 digits (optional +, -, spaces, parentheses).");
        }
        String cleanEmail = email != null ? email.trim() : "";
        if (!User.isValidEmail(cleanEmail)) {
            throw new IllegalArgumentException("Invalid email address.");
        }
        faculty.setPhoneNumber(cleanPhone);
        faculty.setEmail(cleanEmail);
        if (department != null && !department.trim().isEmpty()) {
            faculty.setDepartment(department.trim());
        }
        if (designation != null && !designation.trim().isEmpty()) {
            faculty.setDesignation(designation.trim());
        }

        if (generalSections != null) {
            Set<String> cleanGeneral = new LinkedHashSet<>();
            for (String s : generalSections) {
                if (s != null && !s.trim().isEmpty()) cleanGeneral.add(s.trim());
            }
            faculty.setAssignedSections(new ArrayList<>(cleanGeneral));
        }
        if (courseSectionsMap != null) {
            faculty.setCourseSectionAssignments(courseSectionsMap);
        }

        if (assignedCourseIds != null) {
            Set<String> targetCourseIds = new LinkedHashSet<>(assignedCourseIds);
            List<Course> allCourses = loadCourses();
            List<Faculty> allFaculties = loadFaculty();

            for (Course c : allCourses) {
                boolean shouldBeAssigned = targetCourseIds.contains(c.getCourseId());
                if (shouldBeAssigned) {
                    // Remove from previous owner if reassigned
                    if (c.getFacultyUserId() != null && !Objects.equals(c.getFacultyUserId(), facultyUserId)) {
                        for (Faculty other : allFaculties) {
                            if (Objects.equals(c.getFacultyUserId(), other.getUserId())) {
                                other.removeCourse(c.getCourseId());
                            }
                        }
                    }
                    c.setFacultyUserId(faculty.getUserId());
                    c.setFacultyId(faculty.getFacultyId());
                    List<String> secForCourse = faculty.getSectionsForCourse(c.getCourseId());
                    if (!secForCourse.isEmpty()) {
                        c.setCourseSection(secForCourse.get(0));
                    }
                } else if (Objects.equals(c.getFacultyUserId(), facultyUserId)) {
                    c.setFacultyUserId(null);
                    c.setFacultyId(null);
                }
            }

            faculty.setAssignedCourseIds(new ArrayList<>(targetCourseIds));
            for (int i = 0; i < allFaculties.size(); i++) {
                if (Objects.equals(allFaculties.get(i).getUserId(), faculty.getUserId())) {
                    allFaculties.set(i, faculty);
                    break;
                }
            }
            saveCourses(allCourses);
            saveFaculty(allFaculties);
        } else {
            updateFaculty(faculty);
        }

        // Keep existing routines & slots synced with updated Faculty name/department
        syncRoutineMetadataForFaculty(faculty);
        return findFacultyById(facultyUserId);
    }

    public synchronized Faculty adminAssignCourseAndSectionsToFaculty(String adminUserId,
                                                                      String facultyUserId,
                                                                      String courseId,
                                                                      List<String> sections) {
        requireAdmin(adminUserId);
        Faculty faculty = findFacultyById(facultyUserId);
        Course course = findCourseById(courseId);
        if (faculty == null || course == null) {
            throw new IllegalArgumentException("Valid Faculty and Course records are required.");
        }
        List<String> cleanSections = new ArrayList<>();
        Set<String> seenSec = new LinkedHashSet<>();
        if (sections != null) {
            for (String s : sections) {
                if (s != null && !s.trim().isEmpty() && seenSec.add(s.trim())) {
                    cleanSections.add(s.trim());
                }
            }
        }
        if (cleanSections.isEmpty() && course.getCourseSection() != null && !course.getCourseSection().isEmpty()) {
            cleanSections.add(course.getCourseSection().trim());
        }

        // Preserve any previous course sections map & update this course cleanly
        Map<String, List<String>> csMap = new LinkedHashMap<>(faculty.getCourseSectionAssignments());
        csMap.put(course.getCourseId(), cleanSections);

        Set<String> allSecSet = new LinkedHashSet<>(faculty.getAssignedSections());
        allSecSet.addAll(cleanSections);

        Set<String> assignedIds = new LinkedHashSet<>();
        for (Course c : getCoursesForFaculty(facultyUserId)) assignedIds.add(c.getCourseId());
        assignedIds.add(course.getCourseId());

        return adminUpdateFacultyProfileAndAssignments(
                adminUserId, facultyUserId,
                faculty.getPhoneNumber(), faculty.getEmail(),
                faculty.getDepartment(), faculty.getDesignation(),
                new ArrayList<>(assignedIds), csMap, new ArrayList<>(allSecSet));
    }

    private void syncRoutineMetadataForFaculty(Faculty faculty) {
        if (faculty == null) return;
        List<FacultyRoutine> routines = loadRoutines();
        boolean rChg = false;
        for (FacultyRoutine r : routines) {
            if (Objects.equals(faculty.getUserId(), r.getFacultyUserId())) {
                if (!Objects.equals(faculty.getName(), r.getFacultyName())) {
                    r.setFacultyName(faculty.getName());
                    rChg = true;
                }
                if (faculty.getDepartment() != null && !faculty.getDepartment().isEmpty()
                        && !Objects.equals(faculty.getDepartment(), r.getDepartment())) {
                    r.setDepartment(faculty.getDepartment());
                    rChg = true;
                }
            }
        }
        if (rChg) saveRoutines(routines);

        List<RoutineClassSlot> slots = loadRoutineSlots();
        boolean sChg = false;
        for (RoutineClassSlot sl : slots) {
            if (Objects.equals(faculty.getUserId(), sl.getFacultyUserId())) {
                if (!Objects.equals(faculty.getName(), sl.getFacultyName())) {
                    sl.setFacultyName(faculty.getName());
                    sChg = true;
                }
                if (faculty.getDepartment() != null && !faculty.getDepartment().isEmpty()
                        && !Objects.equals(faculty.getDepartment(), sl.getDepartment())) {
                    sl.setDepartment(faculty.getDepartment());
                    sChg = true;
                }
            }
        }
        if (sChg) saveRoutineSlots(slots);
    }

    public synchronized RoutineClassSlot adminAddFacultyRoutineSlot(String adminUserId,
                                                                    String facultyUserId,
                                                                    String courseId,
                                                                    String section,
                                                                    String semester,
                                                                    String academicSession,
                                                                    DayOfWeek day,
                                                                    String specificDate,
                                                                    String startTime,
                                                                    String endTime,
                                                                    String room,
                                                                    File sourceFile) throws IOException {
        requireAdmin(adminUserId);
        Faculty faculty = findFacultyById(facultyUserId);
        if (faculty == null) throw new IllegalArgumentException("Faculty account not found.");
        Course course = findCourseById(courseId);
        if (course == null) throw new IllegalArgumentException("Course record not found.");

        String cleanSec = section != null ? section.trim() : "";
        String cleanSem = semester != null ? semester.trim() : "";
        String cleanSession = academicSession != null ? academicSession.trim() : "";
        String cleanRoom = room != null && !room.trim().isEmpty() ? room.trim() : "";
        String cleanSpecDate = specificDate != null ? specificDate.trim() : "";

        validateRoutineEntryConstraints(
                faculty, course, cleanSec, cleanSem, day, cleanSpecDate, startTime, endTime, cleanRoom, null);

        // Find or create centralized FacultyRoutine parent container for (faculty, course, section, semester)
        List<FacultyRoutine> routines = loadRoutines();
        FacultyRoutine parent = null;
        for (FacultyRoutine r : routines) {
            if (Objects.equals(faculty.getUserId(), r.getFacultyUserId())
                    && Objects.equals(course.getCourseId(), r.getCourseId())
                    && cleanSem.equalsIgnoreCase(r.getSemester() != null ? r.getSemester().trim() : "")
                    && normalizeSectionStorageKey(cleanSec).equalsIgnoreCase(normalizeSectionStorageKey(r.getSection()))
                    && !"ARCHIVED".equalsIgnoreCase(r.getPublicationStatus())) {
                parent = r;
                break;
            }
        }
        String dept = (faculty.getDepartment() != null && !faculty.getDepartment().trim().isEmpty())
                ? faculty.getDepartment().trim() : "CSE";
        String[] pair = parseBatchAndSection(cleanSec);
        String slotBatch = pair[0];
        String slotPureSec = !pair[1].isEmpty() ? pair[1] : MasterRoutineEntry.normalizeSection(cleanSec);

        if (parent == null) {
            String routineId = "RTN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
            String fileType = sourceFile != null ? RoutineFileParser.detectFileType(sourceFile.getName()) : "MANUAL";
            String storedPath = sourceFile != null ? copyRoutineFileToStorage(routineId, sourceFile) : "";
            String fileName = sourceFile != null ? sourceFile.getName() : "Admin Faculty Routine";
            parent = new FacultyRoutine(
                    routineId, dept, cleanSem, cleanSec,
                    course.getCourseId(), course.getCourseCode(), course.getCourseName(),
                    faculty.getUserId(), faculty.getName(),
                    fileName, fileType, storedPath,
                    FacultyRoutine.STATUS_VERIFIED, adminUserId,
                    "Managed via Admin Faculty Routine System");
            parent.setBatch(slotBatch);
            parent.setAcademicSession(cleanSession);
            parent.setPublicationStatus("PUBLISHED");
            routines.add(parent);
        } else {
            if (sourceFile != null) {
                deleteStoredRoutineFileQuietly(parent.getStoredFilePath());
                parent.setStoredFilePath(copyRoutineFileToStorage(parent.getRoutineId(), sourceFile));
                parent.setSourceFileName(sourceFile.getName());
                parent.setSourceFileType(RoutineFileParser.detectFileType(sourceFile.getName()));
            }
            parent.setAcademicSession(cleanSession);
            parent.setExtractionStatus(FacultyRoutine.STATUS_VERIFIED);
            parent.setPublicationStatus("PUBLISHED");
            parent.setUpdatedAt(LocalDateTime.now().toString());
        }
        saveRoutines(routines);

        String slotId = "SLT-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        RoutineClassSlot slot = new RoutineClassSlot(
                slotId, parent.getRoutineId(), course.getCourseId(), course.getCourseCode(),
                faculty.getUserId(), cleanSem, slotPureSec,
                day, cleanSpecDate, "", "",
                startTime.trim(), endTime.trim(), cleanRoom, true);
        slot.setDepartment(dept);
        slot.setBatch(slotBatch);
        slot.setCourseName(course.getCourseName());
        slot.setFacultyName(faculty.getName());
        slot.setAcademicSession(cleanSession);
        slot.setPublicationStatus("PUBLISHED");

        List<RoutineClassSlot> allSlots = loadRoutineSlots();
        allSlots.add(slot);
        saveRoutineSlots(allSlots);
        return slot;
    }

    public synchronized List<RoutineClassSlot> adminUploadFacultyRoutineFile(String adminUserId,
                                                                             String facultyUserId,
                                                                             String courseId,
                                                                             String section,
                                                                             String semester,
                                                                             String academicSession,
                                                                             File routineFile) throws IOException {
        requireAdmin(adminUserId);
        if (routineFile == null || !RoutineFileParser.isSupportedRoutineFile(routineFile)) {
            throw new IllegalArgumentException("Please select a valid PDF, Excel (.xlsx/.xls), Image (.png/.jpg), CSV, or TXT file.");
        }
        Faculty faculty = findFacultyById(facultyUserId);
        Course course = findCourseById(courseId);
        if (faculty == null || course == null) {
            throw new IllegalArgumentException("Valid Faculty and Course records are required.");
        }
        String cleanSec = section != null ? section.trim() : "";
        String cleanSem = semester != null ? semester.trim() : "";
        String cleanSession = academicSession != null ? academicSession.trim() : "";
        validateFacultyCourseAndSectionAssignment(faculty, course, cleanSec);
        if (cleanSem.isEmpty()) throw new IllegalArgumentException("Semester is required.");

        List<RoutineClassSlot> addedSlots = new ArrayList<>();
        // Attempt text/CSV schedule parsing first, otherwise use MasterRoutineExtractor for Excel/PDF/OCR
        List<RoutineClassSlot> parsedText = RoutineFileParser.parseTextScheduleFile(
                routineFile, "TMP", course.getCourseId(), course.getCourseCode(),
                faculty.getUserId(), cleanSem, cleanSec);

        if (!parsedText.isEmpty()) {
            for (RoutineClassSlot p : parsedText) {
                RoutineClassSlot saved = adminAddFacultyRoutineSlot(
                        adminUserId, facultyUserId, courseId, cleanSec, cleanSem, cleanSession,
                        p.getDayOfWeek(), p.getSpecificDate(), p.getStartTime(), p.getEndTime(), p.getRoom(), routineFile);
                addedSlots.add(saved);
            }
            return addedSlots;
        }

        // Try structured extractor (Excel / PDF / OCR) filtering to matching entries if structured
        try {
            MasterRoutineExtractor.ExtractionResult res = MasterRoutineExtractor.extractMasterRoutine(
                    routineFile, "TMP-FAC", faculty.getDepartment(), cleanSem, cleanSession,
                    loadCourses(), loadFaculty());
            if (res != null && res.entries != null) {
                for (MasterRoutineEntry e : res.entries) {
                    boolean courseMatch = e.getCourseCode().isEmpty()
                            || normalizeCodeToken(e.getCourseCode()).equals(normalizeCodeToken(course.getCourseCode()));
                    boolean facMatch = e.getFacultyName().isEmpty()
                            || faculty.getName().equalsIgnoreCase(e.getFacultyName())
                            || faculty.getFacultyId().equalsIgnoreCase(e.getFacultyId());
                    if (!courseMatch || !facMatch) continue;
                    String entrySec = !e.getSection().isEmpty()
                            ? (!e.getBatch().isEmpty() ? e.getBatch() + "_" + e.getSection() : e.getSection())
                            : cleanSec;
                    if (!sectionMatchesString(cleanSec, parseBatchAndSection(entrySec)[0], parseBatchAndSection(entrySec)[1], entrySec)) {
                        entrySec = cleanSec;
                    }
                    if ((e.getDayOfWeek() != null || !e.getSpecificDate().isEmpty())
                            && !e.getStartTime().isEmpty() && !e.getEndTime().isEmpty()) {
                        RoutineClassSlot saved = adminAddFacultyRoutineSlot(
                                adminUserId, facultyUserId, courseId, entrySec, cleanSem, cleanSession,
                                e.getDayOfWeek(), e.getSpecificDate(), e.getStartTime(), e.getEndTime(),
                                !e.getRoom().isEmpty() ? e.getRoom() : "TBD", routineFile);
                        addedSlots.add(saved);
                    }
                }
            }
        } catch (Exception ignored) {
        }

        if (addedSlots.isEmpty()) {
            // Store uploaded PDF/Image safely under NEEDS_VERIFICATION so Admin can add exact structured database slots alongside it
            uploadOrCreateRoutine(adminUserId, faculty.getDepartment(), cleanSem, cleanSec,
                    course.getCourseId(), faculty.getUserId(), routineFile,
                    "Uploaded for Faculty " + faculty.getName() + " (awaiting manual slot verification)", List.of());
        }
        return addedSlots;
    }

    public synchronized RoutineClassSlot adminUpdateFacultyRoutineSlot(String adminUserId,
                                                                       String slotId,
                                                                       String courseId,
                                                                       String section,
                                                                       String semester,
                                                                       String academicSession,
                                                                       DayOfWeek day,
                                                                       String specificDate,
                                                                       String startTime,
                                                                       String endTime,
                                                                       String room) {
        requireAdmin(adminUserId);
        List<RoutineClassSlot> slots = loadRoutineSlots();
        RoutineClassSlot target = null;
        for (RoutineClassSlot sl : slots) {
            if (Objects.equals(slotId, sl.getSlotId())) {
                target = sl;
                break;
            }
        }
        if (target == null) {
            throw new IllegalArgumentException("Routine slot not found: " + slotId);
        }
        Faculty faculty = findFacultyById(target.getFacultyUserId());
        Course course = findCourseById(courseId != null ? courseId : target.getCourseId());
        if (faculty == null || course == null) {
            throw new IllegalArgumentException("Valid Faculty and Course records are required.");
        }
        String cleanSec = section != null ? section.trim() : "";
        String cleanSem = semester != null ? semester.trim() : "";
        String cleanSession = academicSession != null ? academicSession.trim() : "";
        String cleanRoom = room != null ? room.trim() : "";
        String cleanSpecDate = specificDate != null ? specificDate.trim() : "";

        validateRoutineEntryConstraints(
                faculty, course, cleanSec, cleanSem, day, cleanSpecDate, startTime, endTime, cleanRoom, slotId);

        String[] pair = parseBatchAndSection(cleanSec);
        target.setCourseId(course.getCourseId());
        target.setCourseCode(course.getCourseCode());
        target.setCourseName(course.getCourseName());
        target.setBatch(pair[0]);
        target.setSection(!pair[1].isEmpty() ? pair[1] : MasterRoutineEntry.normalizeSection(cleanSec));
        target.setSemester(cleanSem);
        target.setAcademicSession(cleanSession);
        target.setDayOfWeek(day);
        target.setSpecificDate(cleanSpecDate);
        target.setStartTime(startTime.trim());
        target.setEndTime(endTime.trim());
        target.setRoom(cleanRoom);
        target.setDepartment(faculty.getDepartment() != null && !faculty.getDepartment().isEmpty()
                ? faculty.getDepartment() : target.getDepartment());
        target.setFacultyName(faculty.getName());
        target.setVerifiedByAdmin(true);
        target.setPublicationStatus("PUBLISHED");
        saveRoutineSlots(slots);

        // Keep parent FacultyRoutine synchronized
        List<FacultyRoutine> routines = loadRoutines();
        for (FacultyRoutine r : routines) {
            if (Objects.equals(target.getRoutineId(), r.getRoutineId())) {
                r.setCourseId(course.getCourseId());
                r.setCourseCode(course.getCourseCode());
                r.setCourseName(course.getCourseName());
                r.setSection(cleanSec);
                r.setBatch(pair[0]);
                r.setSemester(cleanSem);
                r.setAcademicSession(cleanSession);
                r.setUpdatedAt(LocalDateTime.now().toString());
                r.setExtractionStatus(FacultyRoutine.STATUS_VERIFIED);
                r.setPublicationStatus("PUBLISHED");
                break;
            }
        }
        saveRoutines(routines);
        return target;
    }

    public synchronized void adminDeleteFacultyRoutineSlot(String adminUserId, String slotId) {
        requireAdmin(adminUserId);
        if (slotId == null) return;
        deleteRoutineSlot(slotId);
    }

    public synchronized void adminDeleteFacultyRoutine(String adminUserId, String routineId) {
        requireAdmin(adminUserId);
        deleteRoutineSafely(routineId);
    }

    public synchronized void adminReplaceFacultyRoutine(String adminUserId,
                                                        String facultyUserId,
                                                        String semesterFilter) {
        requireAdmin(adminUserId);
        if (facultyUserId == null) return;
        String sem = semesterFilter != null ? semesterFilter.trim() : "";
        List<String> toDelete = new ArrayList<>();
        for (FacultyRoutine r : loadRoutines()) {
            if (Objects.equals(facultyUserId, r.getFacultyUserId())
                    && (sem.isEmpty() || "All Semesters".equalsIgnoreCase(sem)
                    || (r.getSemester() != null && sem.equalsIgnoreCase(r.getSemester().trim())))) {
                toDelete.add(r.getRoutineId());
            }
        }
        for (String rid : toDelete) deleteRoutineSafely(rid);
        List<RoutineClassSlot> remaining = loadRoutineSlots();
        if (remaining.removeIf(sl -> Objects.equals(facultyUserId, sl.getFacultyUserId())
                && (sem.isEmpty() || "All Semesters".equalsIgnoreCase(sem)
                || (sl.getSemester() != null && sem.equalsIgnoreCase(sl.getSemester().trim()))))) {
            saveRoutineSlots(remaining);
        }
    }

    private void validateFacultyCourseAndSectionAssignment(Faculty faculty, Course course, String section) {
        boolean assignedCourse = Objects.equals(faculty.getUserId(), course.getFacultyUserId())
                || faculty.isAssignedTo(course.getCourseId());
        if (!assignedCourse) {
            throw new IllegalArgumentException("Course " + course.getCourseCode()
                    + " is not assigned to " + faculty.getName() + ". Assign the course to this faculty first.");
        }
        if (section == null || section.trim().isEmpty()) {
            throw new IllegalArgumentException("Section is required.");
        }
        String[] pair = parseBatchAndSection(section);
        String reqBatch = pair[0];
        String reqSec = pair[1];

        Set<String> validSections = new LinkedHashSet<>();
        if (course.getCourseSection() != null && !course.getCourseSection().isEmpty()) {
            validSections.add(course.getCourseSection());
        }
        validSections.addAll(faculty.getSectionsForCourse(course.getCourseId()));
        validSections.addAll(faculty.getAssignedSections());

        boolean sectionAssigned = false;
        for (String cand : validSections) {
            if (sectionMatchesString(cand, reqBatch, reqSec, section)) {
                sectionAssigned = true;
                break;
            }
        }
        if (!sectionAssigned) {
            throw new IllegalArgumentException("Section \"" + section + "\" is not assigned to " + faculty.getName()
                    + " for course " + course.getCourseCode() + ". Assign the section in Faculty Profile first.");
        }
    }

    private void validateRoutineEntryConstraints(Faculty faculty,
                                                 Course course,
                                                 String section,
                                                 String semester,
                                                 DayOfWeek day,
                                                 String specificDate,
                                                 String startTime,
                                                 String endTime,
                                                 String room,
                                                 String excludeSlotId) {
        validateFacultyCourseAndSectionAssignment(faculty, course, section);
        if (semester == null || semester.trim().isEmpty()) {
            throw new IllegalArgumentException("Semester is required.");
        }
        if (day == null && (specificDate == null || specificDate.trim().isEmpty())) {
            throw new IllegalArgumentException("Select either a weekly Day or an exact Date.");
        }
        if (specificDate != null && !specificDate.trim().isEmpty()) {
            try {
                LocalDate.parse(specificDate.trim());
            } catch (Exception ex) {
                throw new IllegalArgumentException("Invalid specific date format. Use YYYY-MM-DD.");
            }
        }
        Integer startMin = parseTimeToMinutes(startTime);
        Integer endMin = parseTimeToMinutes(endTime);
        if (startMin == null || endMin == null) {
            throw new IllegalArgumentException("Invalid start or end time format (e.g. 10:00 AM and 11:30 AM).");
        }
        if (endMin <= startMin) {
            throw new IllegalArgumentException("Ending time must be strictly after starting time.");
        }
        if (room == null || room.trim().isEmpty()) {
            throw new IllegalArgumentException("Room Number is required.");
        }

        String normTargetSec = normalizeSectionStorageKey(section).toUpperCase(Locale.ROOT);
        String normTargetRoom = room.trim().toUpperCase(Locale.ROOT);
        String cleanSem = semester.trim();

        for (RoutineClassSlot existing : loadRoutineSlots()) {
            if (!existing.isPublishedActive()) continue;
            if (excludeSlotId != null && Objects.equals(excludeSlotId, existing.getSlotId())) continue;
            String exSem = existing.getSemester() != null ? existing.getSemester().trim() : "";
            if (!exSem.isEmpty() && !exSem.equalsIgnoreCase(cleanSem)) continue;

            boolean sameDayOrDate;
            if (specificDate != null && !specificDate.trim().isEmpty()
                    && existing.getSpecificDate() != null && !existing.getSpecificDate().trim().isEmpty()) {
                sameDayOrDate = specificDate.trim().equals(existing.getSpecificDate().trim());
            } else {
                sameDayOrDate = day != null && existing.getDayOfWeek() == day;
            }
            if (!sameDayOrDate) continue;

            Integer exStart = parseTimeToMinutes(existing.getStartTime());
            Integer exEnd = parseTimeToMinutes(existing.getEndTime());
            if (exStart == null || exEnd == null) continue;
            boolean overlaps = startMin < exEnd && exStart < endMin;
            if (!overlaps) continue;

            String exCanonSec = normalizeSectionStorageKey(existing.getDisplayBatchSection()).toUpperCase(Locale.ROOT);
            if (Objects.equals(course.getCourseId(), existing.getCourseId())
                    && exCanonSec.equals(normTargetSec)
                    && Objects.equals(startMin, exStart) && Objects.equals(endMin, exEnd)) {
                throw new IllegalArgumentException("Duplicate routine entry already exists for "
                        + course.getCourseCode() + " [" + section + "] at " + existing.getTimeRangeDisplay() + ".");
            }
            if (Objects.equals(faculty.getUserId(), existing.getFacultyUserId())) {
                throw new IllegalArgumentException("Faculty Time Conflict: " + faculty.getName()
                        + " is already scheduled for " + existing.getCourseCode()
                        + " [" + existing.getDisplayBatchSection() + "] on " + existing.getScheduleDisplayLabel()
                        + " (" + existing.getTimeRangeDisplay() + ").");
            }
            String exRoom = existing.getRoom() != null ? existing.getRoom().trim().toUpperCase(Locale.ROOT) : "";
            if (!"TBD".equals(normTargetRoom) && !normTargetRoom.isEmpty() && normTargetRoom.equals(exRoom)) {
                throw new IllegalArgumentException("Room Conflict: Room " + room + " is already booked by "
                        + existing.getCourseCode() + " (" + existing.getFacultyName() + ") at "
                        + existing.getTimeRangeDisplay() + ".");
            }
            if (!normTargetSec.isEmpty() && normTargetSec.equals(exCanonSec)) {
                throw new IllegalArgumentException("Section Time Conflict: Section " + section
                        + " already has " + existing.getCourseCode() + " at " + existing.getTimeRangeDisplay() + ".");
            }
        }
    }

    public static Integer parseTimeToMinutes(String raw) {
        if (raw == null || raw.trim().isEmpty()) return null;
        String clean = raw.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
        DateTimeFormatter[] formats = {
                DateTimeFormatter.ofPattern("h:mm a", Locale.US),
                DateTimeFormatter.ofPattern("hh:mm a", Locale.US),
                DateTimeFormatter.ofPattern("H:mm", Locale.US),
                DateTimeFormatter.ofPattern("HH:mm", Locale.US)
        };
        for (DateTimeFormatter fmt : formats) {
            try {
                java.time.LocalTime t = java.time.LocalTime.parse(clean, fmt);
                return t.getHour() * 60 + t.getMinute();
            } catch (Exception ignored) {
            }
        }
        return null;
    }
}
