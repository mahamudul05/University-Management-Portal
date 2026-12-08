package com.diu.portal.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Presentation class — represents the course presentation assessment (max 8 marks)
 * and stores per-student obtained marks keyed by immutable studentUserId.
 */
public class Presentation implements Serializable {

    private static final long serialVersionUID = 10L;
    public static final double DEFAULT_MAX_MARKS = 8.0;

    private String presentationId;
    private String courseId;
    private String title;
    private String topic;
    private double maxMarks;
    private String presentationDate;
    private String createdByFacultyUserId;
    private Map<String, Double> studentMarks; // studentUserId -> marks (0-8)

    public Presentation() {
        this.maxMarks = DEFAULT_MAX_MARKS;
        this.studentMarks = new HashMap<>();
    }

    public Presentation(String presentationId, String courseId, String title, String topic,
                        double maxMarks, String presentationDate, String createdByFacultyUserId) {
        this.presentationId = presentationId;
        this.courseId = courseId;
        this.title = title;
        this.topic = topic;
        this.maxMarks = maxMarks;
        this.presentationDate = presentationDate;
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

    public String getPresentationId() { return presentationId; }
    public void setPresentationId(String presentationId) { this.presentationId = presentationId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public double getMaxMarks() { return maxMarks; }
    public void setMaxMarks(double maxMarks) { this.maxMarks = maxMarks; }

    public String getPresentationDate() { return presentationDate; }
    public void setPresentationDate(String presentationDate) { this.presentationDate = presentationDate; }

    public String getCreatedByFacultyUserId() { return createdByFacultyUserId; }
    public void setCreatedByFacultyUserId(String createdByFacultyUserId) { this.createdByFacultyUserId = createdByFacultyUserId; }

    public Map<String, Double> getStudentMarks() {
        if (studentMarks == null) studentMarks = new HashMap<>();
        return studentMarks;
    }

    public void setStudentMarks(Map<String, Double> studentMarks) {
        this.studentMarks = studentMarks != null ? studentMarks : new HashMap<>();
    }

    @Override
    public String toString() {
        return title + " (Max: " + maxMarks + ")";
    }
}
