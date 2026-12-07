package com.diu.portal.model;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Quiz class — represents one of the three course quizzes (Quiz 1, Quiz 2, or Quiz 3),
 * each carrying up to 15 marks.
 */
public class Quiz implements Serializable {

    private static final long serialVersionUID = 7L;
    public static final double DEFAULT_MAX_MARKS = 15.0;

    private String quizId;
    private String courseId;
    private int quizNumber; // 1, 2, or 3
    private String title;
    private String topic;
    private double maxMarks;
    private String quizDate;
    private String createdByFacultyUserId;
    private String section;
    private String quizTime;
    private String deadline;
    private String semester;
    private String roomInfo;
    private String schedulingRequestId;
    private String publicationStatus;
    private Map<String, Double> studentMarks; // studentUserId -> obtained marks

    public Quiz() {
        this.maxMarks = DEFAULT_MAX_MARKS;
        this.quizNumber = 1;
        this.studentMarks = new HashMap<>();
    }

    public Quiz(String quizId, String courseId, String title, String topic,
                double maxMarks, String quizDate, String createdByFacultyUserId) {
        this(quizId, courseId, 1, title, topic, maxMarks, quizDate, createdByFacultyUserId);
    }

    public Quiz(String quizId, String courseId, int quizNumber, String title, String topic,
                double maxMarks, String quizDate, String createdByFacultyUserId) {
        this.quizId = quizId;
        this.courseId = courseId;
        this.quizNumber = quizNumber;
        this.title = title;
        this.topic = topic;
        this.maxMarks = maxMarks;
        this.quizDate = quizDate;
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

    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public int getQuizNumber() { return quizNumber > 0 ? quizNumber : 1; }
    public void setQuizNumber(int quizNumber) { this.quizNumber = quizNumber; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public double getMaxMarks() { return maxMarks; }
    public void setMaxMarks(double maxMarks) { this.maxMarks = maxMarks; }

    public String getQuizDate() { return quizDate; }
    public void setQuizDate(String quizDate) { this.quizDate = quizDate; }

    public String getCreatedByFacultyUserId() { return createdByFacultyUserId; }
    public void setCreatedByFacultyUserId(String createdByFacultyUserId) { this.createdByFacultyUserId = createdByFacultyUserId; }

    public Map<String, Double> getStudentMarks() {
        if (studentMarks == null) studentMarks = new HashMap<>();
        return studentMarks;
    }

    public void setStudentMarks(Map<String, Double> studentMarks) {
        this.studentMarks = studentMarks != null ? studentMarks : new HashMap<>();
    }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getQuizTime() { return quizTime; }
    public void setQuizTime(String quizTime) { this.quizTime = quizTime; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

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
        return "Quiz " + getQuizNumber() + ": " + title + " (Max: " + maxMarks + ")";
    }
}
