package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AcademicAnnouncement — published Quiz, Assignment, or Academic announcement
 * linked uniquely to an AcademicSchedulingRequest to prevent duplicate publication.
 */
public class AcademicAnnouncement implements Serializable {

    private static final long serialVersionUID = 24L;

    private String announcementId;
    private String requestId;
    private String courseId;
    private String courseCode;
    private String courseName;
    private String section;
    private String semester;
    private String facultyUserId;
    private String facultyName;
    private String purpose;
    private String title;
    private String description;
    private String scheduledDate;
    private String startTime;
    private String duration;
    private String roomInfo;
    private String publishedAt;
    private String quizId;
    private String assignmentId;
    private String deadline;

    public AcademicAnnouncement() {
        this.publishedAt = LocalDateTime.now().toString();
    }

    public String getAnnouncementId() { return announcementId; }
    public void setAnnouncementId(String announcementId) { this.announcementId = announcementId; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getFacultyUserId() { return facultyUserId; }
    public void setFacultyUserId(String facultyUserId) { this.facultyUserId = facultyUserId; }

    public String getFacultyName() { return facultyName; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getScheduledDate() { return scheduledDate; }
    public void setScheduledDate(String scheduledDate) { this.scheduledDate = scheduledDate; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getRoomInfo() { return roomInfo; }
    public void setRoomInfo(String roomInfo) { this.roomInfo = roomInfo; }

    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }

    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }

    public String getAssignmentId() { return assignmentId; }
    public void setAssignmentId(String assignmentId) { this.assignmentId = assignmentId; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
}
