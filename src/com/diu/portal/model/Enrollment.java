package com.diu.portal.model;

import java.io.Serializable;

/**
 * Enrollment class — associates a Student (via stable studentUserId) with a Course (via courseId).
 */
public class Enrollment implements Serializable {

    private static final long serialVersionUID = 5L;

    private String enrollmentId;
    private String studentUserId;
    private String courseId;
    private String enrolledDate;

    public Enrollment() {
    }

    public Enrollment(String enrollmentId, String studentUserId, String courseId, String enrolledDate) {
        this.enrollmentId = enrollmentId;
        this.studentUserId = studentUserId;
        this.courseId = courseId;
        this.enrolledDate = enrolledDate;
    }

    public String getEnrollmentId() {
        return enrollmentId;
    }

    public void setEnrollmentId(String enrollmentId) {
        this.enrollmentId = enrollmentId;
    }

    public String getStudentUserId() {
        return studentUserId;
    }

    public void setStudentUserId(String studentUserId) {
        this.studentUserId = studentUserId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getEnrolledDate() {
        return enrolledDate;
    }

    public void setEnrolledDate(String enrolledDate) {
        this.enrolledDate = enrolledDate;
    }
}
