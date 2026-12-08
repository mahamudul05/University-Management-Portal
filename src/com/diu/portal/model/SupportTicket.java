package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * SupportTicket — persistent Student/Faculty helpdesk ticket tracked with Admin workflow statuses.
 */
public class SupportTicket implements Serializable {

    private static final long serialVersionUID = 29L;

    public static final String PRIORITY_LOW = "Low";
    public static final String PRIORITY_MEDIUM = "Medium";
    public static final String PRIORITY_HIGH = "High";

    public static final String STATUS_OPEN = "Open";
    public static final String STATUS_IN_PROGRESS = "In Progress";
    public static final String STATUS_WAITING = "Waiting for Response";
    public static final String STATUS_RESOLVED = "Resolved";
    public static final String STATUS_CLOSED = "Closed";

    public static final List<String> PRIORITIES = List.of(PRIORITY_LOW, PRIORITY_MEDIUM, PRIORITY_HIGH);

    public static final List<String> STATUSES = List.of(
            STATUS_OPEN,
            STATUS_IN_PROGRESS,
            STATUS_WAITING,
            STATUS_RESOLVED,
            STATUS_CLOSED
    );

    public static final List<String> CATEGORIES = List.of(
            "Login & Account Issues",
            "Notification Problems",
            "Quiz & Assignment Issues",
            "Routine & Schedule Issues",
            "Profile Problems",
            "Academic Information",
            "Technical Problems",
            "Other"
    );

    private String ticketId;
    private String senderUserId;
    private String senderDisplayId;
    private String senderName;
    private String senderRole;
    private String senderDepartment;
    private String senderEmail;
    private String subject;
    private String category;
    private String description;
    private String priority;
    private String status;
    private String attachmentName;
    private String attachmentPath;
    private String createdAt;
    private String updatedAt;
    private boolean unreadByOwner;
    private boolean unreadByAdmin;

    public SupportTicket() {
        String now = LocalDateTime.now().toString();
        this.createdAt = now;
        this.updatedAt = now;
        this.priority = PRIORITY_MEDIUM;
        this.status = STATUS_OPEN;
        this.unreadByAdmin = true;
    }

    public String getTicketId() { return ticketId; }
    public void setTicketId(String ticketId) { this.ticketId = ticketId; }

    public String getSenderUserId() { return senderUserId; }
    public void setSenderUserId(String senderUserId) { this.senderUserId = senderUserId; }

    public String getSenderDisplayId() { return senderDisplayId; }
    public void setSenderDisplayId(String senderDisplayId) { this.senderDisplayId = senderDisplayId; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    public String getSenderDepartment() { return senderDepartment; }
    public void setSenderDepartment(String senderDepartment) { this.senderDepartment = senderDepartment; }

    public String getSenderEmail() { return senderEmail; }
    public void setSenderEmail(String senderEmail) { this.senderEmail = senderEmail; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAttachmentName() { return attachmentName; }
    public void setAttachmentName(String attachmentName) { this.attachmentName = attachmentName; }

    public String getAttachmentPath() { return attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public boolean isUnreadByOwner() { return unreadByOwner; }
    public void setUnreadByOwner(boolean unreadByOwner) { this.unreadByOwner = unreadByOwner; }

    public boolean isUnreadByAdmin() { return unreadByAdmin; }
    public void setUnreadByAdmin(boolean unreadByAdmin) { this.unreadByAdmin = unreadByAdmin; }
}
