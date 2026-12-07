package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * StudentNotification — detailed persistent Inbox notification delivered to a portal user
 * (Student for Quiz/Assignment/Ticket updates, Faculty/Admin for Support Ticket alerts)
 * while remaining backwards-compatible with existing student notification queries.
 */
public class StudentNotification implements Serializable {

    private static final long serialVersionUID = 25L;

    public static final String CAT_ACADEMIC = "ACADEMIC";
    public static final String CAT_TICKET = "SUPPORT_TICKET";

    public static final String TYPE_QUIZ = "QUIZ";
    public static final String TYPE_ASSIGNMENT = "ASSIGNMENT";
    public static final String TYPE_ANNOUNCEMENT = "ANNOUNCEMENT";
    public static final String TYPE_SUPPORT_TICKET = "SUPPORT_TICKET";
    public static final String TYPE_TICKET_REPLY = "TICKET_REPLY";
    public static final String TYPE_TICKET_STATUS = "TICKET_STATUS";

    private String notificationId;
    private String announcementId;
    private String requestId;
    private String studentUserId;
    private String facultyUserId;
    private String facultyName;
    private String courseId;
    private String courseCode;
    private String courseName;
    private String section;
    private String semester;
    private String purpose;
    private String title;
    private String description;
    private String scheduledDate;
    private String startTime;
    private String duration;
    private String roomInfo;
    private String publishedAt;
    private boolean read;
    private String createdAt;

    // Generalized persistent notification fields (nullable for legacy compatibility)
    private String recipientUserId;
    private String recipientRole;
    private String notificationCategory;
    private String quizId;
    private String assignmentId;
    private String ticketId;
    private String deadline;
    private String senderName;

    public StudentNotification() {
        this.createdAt = LocalDateTime.now().toString();
    }

    public String getNotificationId() { return notificationId; }
    public void setNotificationId(String notificationId) { this.notificationId = notificationId; }

    public String getAnnouncementId() { return announcementId; }
    public void setAnnouncementId(String announcementId) { this.announcementId = announcementId; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getStudentUserId() { return studentUserId; }
    public void setStudentUserId(String studentUserId) { this.studentUserId = studentUserId; }

    public String getFacultyUserId() { return facultyUserId; }
    public void setFacultyUserId(String facultyUserId) { this.facultyUserId = facultyUserId; }

    public String getFacultyName() { return facultyName; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }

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

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getRecipientUserId() { return recipientUserId; }
    public void setRecipientUserId(String recipientUserId) { this.recipientUserId = recipientUserId; }

    public String getResolvedRecipientUserId() {
        return (recipientUserId != null && !recipientUserId.trim().isEmpty())
                ? recipientUserId.trim()
                : studentUserId;
    }

    public String getRecipientRole() { return recipientRole; }
    public void setRecipientRole(String recipientRole) { this.recipientRole = recipientRole; }

    public String getResolvedRecipientRole() {
        return (recipientRole != null && !recipientRole.trim().isEmpty())
                ? recipientRole.trim()
                : "Student";
    }

    public String getNotificationCategory() { return notificationCategory; }
    public void setNotificationCategory(String notificationCategory) { this.notificationCategory = notificationCategory; }

    public String getResolvedCategory() {
        if (notificationCategory != null && !notificationCategory.trim().isEmpty()) {
            return notificationCategory.trim();
        }
        return (ticketId != null && !ticketId.trim().isEmpty()) ? CAT_TICKET : CAT_ACADEMIC;
    }

    public String getQuizId() { return quizId; }
    public void setQuizId(String quizId) { this.quizId = quizId; }

    public String getAssignmentId() { return assignmentId; }
    public void setAssignmentId(String assignmentId) { this.assignmentId = assignmentId; }

    public String getTicketId() { return ticketId; }
    public void setTicketId(String ticketId) { this.ticketId = ticketId; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getResolvedSenderName() {
        if (senderName != null && !senderName.trim().isEmpty()) return senderName.trim();
        return facultyName != null ? facultyName.trim() : "";
    }

    public boolean isOwnedBy(String userId) {
        return userId != null && Objects.equals(userId, getResolvedRecipientUserId());
    }
}
