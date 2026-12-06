package com.diu.portal.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Assignment class — represents a course assignment created by faculty and stores student marks.
 */
public class Assignment implements Serializable {

    private static final long serialVersionUID = 6L;
    public static final double DEFAULT_MAX_MARKS = 5.0;

    private String assignmentId;
    private String courseId;
    private String title;
    private String description;
    private double maxMarks;
    private String dueDate;
    private String createdByFacultyUserId;
    private String section;
    private String dueTime;
    private String semester;
    private String roomInfo;
    private String schedulingRequestId;
    private String publicationStatus;
    private Map<String, Double> studentMarks; // studentUserId -> obtained marks

    public Assignment() {
        this.maxMarks = DEFAULT_MAX_MARKS;
        this.studentMarks = new HashMap<>();
    }

    public Assignment(String assignmentId, String courseId, String title, String description,
                      double maxMarks, String dueDate, String createdByFacultyUserId) {
        this.assignmentId = assignmentId;
        this.courseId = courseId;
        this.title = title;
        this.description = description;
        this.maxMarks = maxMarks;
        this.dueDate = dueDate;
        this.createdByFacultyUserId = createdByFacultyUserId;
        this.studentMarks = new HashMap<>();
    }

    public void setStudentMark(String studentUserId, double marks) {
        if (studentMarks == null) studentMarks = new HashMap<>();
        if (marks < 0) marks = 0;
        if (marks > maxMarks) marks = maxMarks;
        studentMarks.put(studentUserId, marks);
    }

    public Double getStudentMark(String studentUserId) {
        return studentMarks != null ? studentMarks.get(studentUserId) : null;
    }

    public void removeStudentMark(String studentUserId) {
        if (studentMarks != null) studentMarks.remove(studentUserId);
    }

    public String getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(String assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getMaxMarks() {
        return maxMarks;
    }

    public void setMaxMarks(double maxMarks) {
        this.maxMarks = maxMarks;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getCreatedByFacultyUserId() {
        return createdByFacultyUserId;
    }

    public void setCreatedByFacultyUserId(String createdByFacultyUserId) {
        this.createdByFacultyUserId = createdByFacultyUserId;
    }

    public Map<String, Double> getStudentMarks() {
        if (studentMarks == null) studentMarks = new HashMap<>();
        return studentMarks;
    }

    public void setStudentMarks(Map<String, Double> studentMarks) {
        this.studentMarks = studentMarks != null ? studentMarks : new HashMap<>();
    }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getDueTime() { return dueTime; }
    public void setDueTime(String dueTime) { this.dueTime = dueTime; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getRoomInfo() { return roomInfo; }
    public void setRoomInfo(String roomInfo) { this.roomInfo = roomInfo; }

    public String getSchedulingRequestId() { return schedulingRequestId; }
    public void setSchedulingRequestId(String schedulingRequestId) { this.schedulingRequestId = schedulingRequestId; }

    public String getPublicationStatus() { return publicationStatus; }
    public void setPublicationStatus(String publicationStatus) { this.publicationStatus = publicationStatus; }

    public String getResolvedPublicationStatus() {
        return (publicationStatus != null && !publicationStatus.trim().isEmpty())
                ? publicationStatus.trim()
                : "PUBLISHED";
    }

    @Override
    public String toString() {
        return title + " (Max: " + maxMarks + ")";
    }
}
