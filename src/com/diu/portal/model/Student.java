package com.diu.portal.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Student class — extends User (Inheritance).
 * Stores academic identity (Student ID, Registration Number, Cohort Section),
 * enrollment links, and UGC Uniform Grading System helpers.
 */
public class Student extends User {

    private static final long serialVersionUID = 2L;

    private String studentId;
    private String registrationNumber;
    private String batch;
    private String section;
    private String department;
    private int semester;
    private String currentSemesterLabel;
    private String program;
    private String academicSession;
    private List<String> enrolledCourseIds;
    private Map<String, Double> courseMarks; // stores finalized percentage (0-100)

    public Student() {
        super();
        this.enrolledCourseIds = new ArrayList<>();
        this.courseMarks = new HashMap<>();
    }

    public Student(String userId, String name, String username, String password,
                   String email, String studentId, String department, int semester) {
        this(userId, name, username, password, email, studentId, "", "69_N", department, semester);
    }

    public Student(String userId, String name, String username, String password,
                   String email, String studentId, String registrationNumber,
                   String department, int semester) {
        this(userId, name, username, password, email, studentId, registrationNumber, "69_N", department, semester);
    }

    /** Full parameterized constructor (Constructor Overloading) */
    public Student(String userId, String name, String username, String password,
                   String email, String studentId, String registrationNumber,
                   String section, String department, int semester) {
        super(userId, name, username, password, email);
        this.studentId = studentId;
        this.registrationNumber = registrationNumber;
        this.section = section;
        this.department = department;
        this.semester = semester;
        this.enrolledCourseIds = new ArrayList<>();
        this.courseMarks = new HashMap<>();
    }

    @Override
    public String getRole() {
        return "Student";
    }

    @Override
    public String getDashboardInfo() {
        return "Student: " + getName() + " | ID: " + studentId
                + " | Reg: " + getRegistrationNumber()
                + " | Section: " + getSection();
    }

    @Override
    public String displayInfo() {
        return "Student: " + getName() + " (ID: " + studentId + ", Section: " + getSection() + ")";
    }

    // ---- Course enrollment helpers ----

    public void enrollCourse(String courseId) {
        if (enrolledCourseIds == null) enrolledCourseIds = new ArrayList<>();
        if (!enrolledCourseIds.contains(courseId)) {
            enrolledCourseIds.add(courseId);
        }
    }

    public void dropCourse(String courseId) {
        if (enrolledCourseIds != null) enrolledCourseIds.remove(courseId);
        if (courseMarks != null) courseMarks.remove(courseId);
    }

    public boolean isEnrolledIn(String courseId) {
        return enrolledCourseIds != null && enrolledCourseIds.contains(courseId);
    }

    public void setMarks(String courseId, double percentage) {
        if (courseMarks == null) courseMarks = new HashMap<>();
        if (percentage < 0) percentage = 0;
        if (percentage > 100) percentage = 100;
        courseMarks.put(courseId, percentage);
    }

    public void clearMarks(String courseId) {
        if (courseMarks != null) courseMarks.remove(courseId);
    }

    public Double getMarks(String courseId) {
        return courseMarks != null ? courseMarks.get(courseId) : null;
    }

    // ============================================================
    //  UGC UNIFORM GRADING SYSTEM (Exact Unrounded Percentage Bounds)
    // ============================================================

    public static String getGrade(double percentage) {
        if (percentage >= 80.0) return "A+";
        if (percentage >= 75.0) return "A";
        if (percentage >= 70.0) return "A-";
        if (percentage >= 65.0) return "B+";
        if (percentage >= 60.0) return "B";
        if (percentage >= 55.0) return "B-";
        if (percentage >= 50.0) return "C+";
        if (percentage >= 45.0) return "C";
        if (percentage >= 40.0) return "D";
        return "F";
    }

    public static double getGradePoint(double percentage) {
        if (percentage >= 80.0) return 4.00;
        if (percentage >= 75.0) return 3.75;
        if (percentage >= 70.0) return 3.50;
        if (percentage >= 65.0) return 3.25;
        if (percentage >= 60.0) return 3.00;
        if (percentage >= 55.0) return 2.75;
        if (percentage >= 50.0) return 2.50;
        if (percentage >= 45.0) return 2.25;
        if (percentage >= 40.0) return 2.00;
        return 0.00;
    }

    public static String getRemarks(double percentage) {
        if (percentage >= 80.0) return "Outstanding";
        if (percentage >= 75.0) return "Excellent";
        if (percentage >= 70.0) return "Very Good";
        if (percentage >= 65.0) return "Good";
        if (percentage >= 60.0) return "Satisfactory";
        if (percentage >= 55.0) return "Above Average";
        if (percentage >= 50.0) return "Average";
        if (percentage >= 45.0) return "Below Average";
        if (percentage >= 40.0) return "Pass";
        return "Fail";
    }

    /** Unweighted fallback GPA across finalized courses (prefer FileManager.calculateStudentCGPA for credit-weighted CGPA) */
    public double calculateGPA() {
        if (courseMarks == null || courseMarks.isEmpty()) return 0.0;
        double totalPoints = 0;
        int count = 0;
        for (Double pct : courseMarks.values()) {
            if (pct != null) {
                totalPoints += getGradePoint(pct);
                count++;
            }
        }
        return count > 0 ? totalPoints / count : 0.0;
    }

    /** Method Overloading — calculate GPA for specific courses only */
    public double calculateGPA(List<String> courseIds) {
        if (courseIds == null || courseIds.isEmpty() || courseMarks == null) return 0.0;
        double totalPoints = 0;
        int count = 0;
        for (String courseId : courseIds) {
            Double pct = courseMarks.get(courseId);
            if (pct != null) {
                totalPoints += getGradePoint(pct);
                count++;
            }
        }
        return count > 0 ? totalPoints / count : 0.0;
    }

    @Override
    public boolean matchesSearch(String keyword) {
        if (super.matchesSearch(keyword)) return true;
        if (keyword == null || keyword.isEmpty()) return true;
        String lower = keyword.toLowerCase();
        return (studentId != null && studentId.toLowerCase().contains(lower))
                || (registrationNumber != null && registrationNumber.toLowerCase().contains(lower))
                || (section != null && section.toLowerCase().contains(lower))
                || (department != null && department.toLowerCase().contains(lower));
    }

    public int getGradedCourseCount() {
        if (enrolledCourseIds == null || courseMarks == null) return 0;
        int count = 0;
        for (String cid : enrolledCourseIds) {
            if (courseMarks.get(cid) != null) count++;
        }
        return count;
    }

    public String getAcademicStanding() {
        if (getGradedCourseCount() == 0) return "Pending Grades";
        double gpa = calculateGPA();
        if (gpa >= 3.75) return "Dean's List";
        if (gpa >= 2.50) return "Good Standing";
        if (gpa >= 2.00) return "Satisfactory";
        return "Academic Probation";
    }

    public static String buildInstitutionalEmail(String studentId) {
        if (studentId == null) return "";
        return studentId.trim() + "@diu.edu.bd";
    }

    public static boolean isValidSemester(int semester) {
        return semester >= 1 && semester <= 12;
    }

    public static boolean isValidMarks(double marks) {
        return marks >= 0.0 && marks <= 100.0;
    }

    // ---- Getters and Setters ----

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getRegistrationNumber() {
        return registrationNumber != null ? registrationNumber : "";
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }

    public String getBatch() {
        return batch != null ? batch.trim() : "";
    }

    public void setBatch(String batch) {
        this.batch = batch;
    }

    /**
     * Resolves student batch from explicit batch field first, otherwise derives cleanly
     * from standard institutional ID prefixes (e.g. "252-15-006" -> "252") or section ("69_N" -> "69").
     */
    public String getResolvedBatch() {
        String explicit = MasterRoutineEntry.normalizeBatch(batch);
        if (!explicit.isEmpty()) return explicit;
        if (studentId != null) {
            String sid = studentId.trim();
            int dash = sid.indexOf('-');
            if (dash >= 2 && dash <= 4) {
                String prefix = sid.substring(0, dash);
                if (prefix.matches("\\d{2,4}")) return prefix;
            }
        }
        if (section != null) {
            String sec = section.trim();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{2,4})[_\\-]").matcher(sec);
            if (m.find()) return m.group(1);
        }
        return "";
    }

    public String getCurrentSemesterLabel() {
        return currentSemesterLabel != null ? currentSemesterLabel.trim() : "";
    }

    public void setCurrentSemesterLabel(String currentSemesterLabel) {
        this.currentSemesterLabel = currentSemesterLabel;
    }

    public String getProgram() {
        return program != null ? program.trim() : "";
    }

    public void setProgram(String program) {
        this.program = program;
    }

    public String getResolvedProgram() {
        if (program != null && !program.trim().isEmpty()) return program.trim();
        String dept = (department != null && !department.trim().isEmpty()) ? department.trim() : "CSE";
        return "B.Sc. in " + dept;
    }

    public String getAcademicSession() {
        return academicSession != null ? academicSession.trim() : "";
    }

    public void setAcademicSession(String academicSession) {
        this.academicSession = academicSession;
    }

    public String getResolvedAcademicSession() {
        if (academicSession != null && !academicSession.trim().isEmpty()) return academicSession.trim();
        if (currentSemesterLabel != null && !currentSemesterLabel.trim().isEmpty()) return currentSemesterLabel.trim();
        return "Spring 2026";
    }

    /**
     * Resolves batch associated specifically with the student's section key first (e.g., "61_A" -> "61", "69_N" -> "69")
     * before falling back to explicit batch or ID-prefix batch.
     */
    public String getResolvedSectionBatch() {
        if (batch != null && !batch.trim().isEmpty()) return MasterRoutineEntry.normalizeBatch(batch);
        if (section != null) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(\\d{2,4})[_\\-]").matcher(section.trim());
            if (m.find()) return m.group(1);
        }
        return getResolvedBatch();
    }

    public String getSection() {
        return (section != null && !section.isEmpty()) ? section : "69_N";
    }

    public void setSection(String section) {
        this.section = section;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public List<String> getEnrolledCourseIds() {
        if (enrolledCourseIds == null) enrolledCourseIds = new ArrayList<>();
        return enrolledCourseIds;
    }

    public void setEnrolledCourseIds(List<String> enrolledCourseIds) {
        this.enrolledCourseIds = enrolledCourseIds != null ? enrolledCourseIds : new ArrayList<>();
    }

    public Map<String, Double> getCourseMarks() {
        if (courseMarks == null) courseMarks = new HashMap<>();
        return courseMarks;
    }

    public void setCourseMarks(Map<String, Double> courseMarks) {
        this.courseMarks = courseMarks != null ? courseMarks : new HashMap<>();
    }

    @Override
    public String toString() {
        return "Student [ID=" + studentId + ", Reg=" + getRegistrationNumber()
                + ", Name=" + getName() + ", Section=" + getSection() + "]";
    }
}
