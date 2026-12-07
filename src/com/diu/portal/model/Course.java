package com.diu.portal.model;

import java.io.Serializable;

/**
 * Course class — represents a university course with credit, type (REGULAR),
 * course section (e.g. 69_N, 69_N1), and stable facultyUserId reference.
 */
public class Course implements Serializable {

    private static final long serialVersionUID = 4L;

    private String courseId;
    private String courseName;
    private String courseCode;
    private double credit;
    private String courseType;      // e.g. REGULAR
    private String courseSection;   // e.g. 69_N or 69_N1
    private String facultyId;       // Display Faculty ID
    private String facultyUserId;   // Immutable internal Faculty User.userId

    public Course() {
    }

    public Course(String courseId, String courseName, String courseCode, double credit) {
        this(courseId, courseName, courseCode, credit, "REGULAR", "69_N", null, null);
    }

    public Course(String courseId, String courseName, String courseCode, double credit, String facultyId) {
        this(courseId, courseName, courseCode, credit, "REGULAR", "69_N", facultyId, null);
    }

    public Course(String courseId, String courseName, String courseCode, double credit,
                  String facultyId, String facultyUserId) {
        this(courseId, courseName, courseCode, credit, "REGULAR", "69_N", facultyId, facultyUserId);
    }

    public Course(String courseId, String courseName, String courseCode, double credit,
                  String courseType, String courseSection, String facultyId, String facultyUserId) {
        this.courseId = courseId;
        this.courseName = courseName;
        this.courseCode = courseCode;
        this.credit = credit;
        this.courseType = courseType;
        this.courseSection = courseSection;
        this.facultyId = facultyId;
        this.facultyUserId = facultyUserId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public double getCredit() {
        return credit;
    }

    public void setCredit(double credit) {
        this.credit = credit;
    }

    public String getCourseType() {
        return (courseType != null && !courseType.isEmpty()) ? courseType : "REGULAR";
    }

    public void setCourseType(String courseType) {
        this.courseType = courseType;
    }

    public String getCourseSection() {
        return (courseSection != null && !courseSection.isEmpty()) ? courseSection : "69_N";
    }

    public void setCourseSection(String courseSection) {
        this.courseSection = courseSection;
    }

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String facultyId) {
        this.facultyId = facultyId;
    }

    public String getFacultyUserId() {
        return facultyUserId;
    }

    public void setFacultyUserId(String facultyUserId) {
        this.facultyUserId = facultyUserId;
    }

    public boolean hasFacultyAssigned() {
        return (facultyUserId != null && !facultyUserId.isEmpty())
                || (facultyId != null && !facultyId.isEmpty());
    }

    public boolean matchesSearch(String keyword) {
        if (keyword == null || keyword.isEmpty()) return true;
        String lower = keyword.toLowerCase();
        return (courseName != null && courseName.toLowerCase().contains(lower))
                || (courseCode != null && courseCode.toLowerCase().contains(lower))
                || (courseId != null && courseId.toLowerCase().contains(lower))
                || (courseSection != null && courseSection.toLowerCase().contains(lower));
    }

    /** Method Overloading — search by keyword and assigned faculty ID */
    public boolean matchesSearch(String keyword, String targetFacultyId) {
        if (!matchesSearch(keyword)) return false;
        if (targetFacultyId == null || targetFacultyId.isEmpty()) return true;
        return (facultyId != null && facultyId.equalsIgnoreCase(targetFacultyId))
                || (facultyUserId != null && facultyUserId.equalsIgnoreCase(targetFacultyId));
    }

    public static boolean isValidCredit(double credit) {
        return credit > 0.0 && credit <= 6.0;
    }

    @Override
    public String toString() {
        return courseCode + " - " + courseName + " [" + getCourseSection() + "] (" + credit + " cr)";
    }
}
