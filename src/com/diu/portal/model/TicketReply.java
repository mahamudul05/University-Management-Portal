package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * TicketReply — permanent chronological response posted to a SupportTicket conversation.
 */
public class TicketReply implements Serializable {

    private static final long serialVersionUID = 30L;

    private String replyId;
    private String ticketId;
    private String senderUserId;
    private String senderName;
    private String senderRole;
    private String message;
    private String attachmentName;
    private String attachmentPath;
    private String createdAt;

    public TicketReply() {
        this.createdAt = LocalDateTime.now().toString();
    }

    public TicketReply(String replyId, String ticketId, String senderUserId,
                       String senderName, String senderRole, String message) {
        this();
        this.replyId = replyId;
        this.ticketId = ticketId;
        this.senderUserId = senderUserId;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.message = message;
    }

    public String getReplyId() { return replyId; }
    public void setReplyId(String replyId) { this.replyId = replyId; }

    public String getTicketId() { return ticketId; }
    public void setTicketId(String ticketId) { this.ticketId = ticketId; }

    public String getSenderUserId() { return senderUserId; }
    public void setSenderUserId(String senderUserId) { this.senderUserId = senderUserId; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getAttachmentName() { return attachmentName; }
    public void setAttachmentName(String attachmentName) { this.attachmentName = attachmentName; }

    public String getAttachmentPath() { return attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
