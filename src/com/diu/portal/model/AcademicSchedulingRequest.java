package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AcademicSchedulingRequest — captures Smart Quiz/Assignment/Announcement scheduling workflows,
 * differentiating regular-class direct publication (PUBLISHED) vs. non-class CR room confirmation
 * (PENDING_ROOM_CONFIRMATION -> ROOM_CONFIRMED / ROOM_UNAVAILABLE / CANCELLED).
 */
public class AcademicSchedulingRequest implements Serializable {

    private static final long serialVersionUID = 23L;

    public static final String STATUS_PENDING_ROOM_CONFIRMATION = "PENDING_ROOM_CONFIRMATION";
    public static final String STATUS_ROOM_CONFIRMED = "ROOM_CONFIRMED";
    public static final String STATUS_ROOM_UNAVAILABLE = "ROOM_UNAVAILABLE";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    public static final String PURPOSE_QUIZ = "QUIZ";
    public static final String PURPOSE_ASSIGNMENT = "ASSIGNMENT";
    public static final String PURPOSE_ANNOUNCEMENT = "ANNOUNCEMENT";

    private String requestId;
    private String purpose;
    private String title;
    private String description;
    private String courseId;
    private String courseCode;
    private String courseName;
    private String facultyUserId;
    private String facultyName;
    private String semester;
    private String section;
    private String requestedDate;       // ISO YYYY-MM-DD
    private String requestedTime;       // e.g. "10:00 AM"
    private String duration;            // e.g. "45 minutes"
    private String roomRequirement;     // Required capacity/room description
    private String roomAllocated;       // Actual regular or CR-confirmed room
    private boolean regularClassDate;
    private String status;
    private String designatedCrUserId;
    private String designatedCrName;
    private String respondedByUserId;
    private String respondedByName;
    private String respondedAt;
    private String crNotes;
    private String createdAt;
    private String publishedAt;
    private String publishedAnnouncementId;
    private List<String> statusHistory;

    public AcademicSchedulingRequest() {
        this.statusHistory = new ArrayList<>();
        this.createdAt = LocalDateTime.now().toString();
    }

    public void addStatusAudit(String event) {
        if (statusHistory == null) statusHistory = new ArrayList<>();
        statusHistory.add("[" + LocalDateTime.now() + "] " + event);
    }

    public boolean isPublished() {
        return publishedAnnouncementId != null && !publishedAnnouncementId.trim().isEmpty()
                && (STATUS_PUBLISHED.equals(status) || STATUS_ROOM_CONFIRMED.equals(status));
    }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getCourseName() { return courseName; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getFacultyUserId() { return facultyUserId; }
    public void setFacultyUserId(String facultyUserId) { this.facultyUserId = facultyUserId; }

    public String getFacultyName() { return facultyName; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getRequestedDate() { return requestedDate; }
    public void setRequestedDate(String requestedDate) { this.requestedDate = requestedDate; }

    public String getRequestedTime() { return requestedTime; }
    public void setRequestedTime(String requestedTime) { this.requestedTime = requestedTime; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getRoomRequirement() { return roomRequirement; }
    public void setRoomRequirement(String roomRequirement) { this.roomRequirement = roomRequirement; }

    public String getRoomAllocated() { return roomAllocated; }
    public void setRoomAllocated(String roomAllocated) { this.roomAllocated = roomAllocated; }

    public boolean isRegularClassDate() { return regularClassDate; }
    public void setRegularClassDate(boolean regularClassDate) { this.regularClassDate = regularClassDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDesignatedCrUserId() { return designatedCrUserId; }
    public void setDesignatedCrUserId(String designatedCrUserId) { this.designatedCrUserId = designatedCrUserId; }

    public String getDesignatedCrName() { return designatedCrName; }
    public void setDesignatedCrName(String designatedCrName) { this.designatedCrName = designatedCrName; }

    public String getRespondedByUserId() { return respondedByUserId; }
    public void setRespondedByUserId(String respondedByUserId) { this.respondedByUserId = respondedByUserId; }

    public String getRespondedByName() { return respondedByName; }
    public void setRespondedByName(String respondedByName) { this.respondedByName = respondedByName; }

    public String getRespondedAt() { return respondedAt; }
    public void setRespondedAt(String respondedAt) { this.respondedAt = respondedAt; }

    public String getCrNotes() { return crNotes; }
    public void setCrNotes(String crNotes) { this.crNotes = crNotes; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }

    public String getPublishedAnnouncementId() { return publishedAnnouncementId; }
    public void setPublishedAnnouncementId(String publishedAnnouncementId) { this.publishedAnnouncementId = publishedAnnouncementId; }

    public List<String> getStatusHistory() {
        if (statusHistory == null) statusHistory = new ArrayList<>();
        return statusHistory;
    }
}
