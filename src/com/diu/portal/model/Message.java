package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Message class — represents a one-to-one message between users (Student ↔ Faculty).
 * Demonstrates: Encapsulation, Serializable persistence, immutable sender/receiver keys.
 *
 * Messages are keyed by immutable userId references so renaming a user never breaks
 * conversation history.
 */
public class Message implements Serializable {

    private static final long serialVersionUID = 11L;

    public static final String TYPE_TEXT = "TEXT";
    public static final String TYPE_ROOM_REQUEST = "ROOM_AVAILABILITY_REQUEST";
    public static final String TYPE_ROOM_RESPONSE = "ROOM_AVAILABILITY_RESPONSE";
    public static final String TYPE_ACADEMIC_ANNOUNCEMENT = "ACADEMIC_ANNOUNCEMENT";

    private static final DateTimeFormatter DISPLAY_FMT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy  hh:mm a");
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter DATE_DIVIDER_FMT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy");

    private String messageId;
    private String senderUserId;
    private String receiverUserId;
    private String content;
    private String timestamp;   // ISO-8601 string for reliable serialization
    private boolean read;
    private boolean edited;
    private String editedTimestamp;
    private List<String> editHistory;   // Audit history preserving original content before edits
    private String messageType;         // TEXT (or null), ROOM_AVAILABILITY_REQUEST, ROOM_AVAILABILITY_RESPONSE, ACADEMIC_ANNOUNCEMENT
    private String referenceId;         // Associated requestId or announcementId for structured cards

    public Message() {
    }

    public Message(String messageId, String senderUserId, String receiverUserId,
                   String content) {
        this.messageId = messageId;
        this.senderUserId = senderUserId;
        this.receiverUserId = receiverUserId;
        this.content = content;
        this.timestamp = LocalDateTime.now().toString();
        this.read = false;
    }

    // ---- Conversation key (order-independent pair) ----

    /**
     * Returns a canonical conversation key for two users, independent of who sent first.
     * This ensures both directions of a conversation map to the same key.
     */
    public static String conversationKey(String userId1, String userId2) {
        if (userId1 == null || userId2 == null) {
            throw new IllegalArgumentException("Participant user IDs must not be null.");
        }
        if (userId1.compareTo(userId2) <= 0) {
            return userId1 + "||" + userId2;
        }
        return userId2 + "||" + userId1;
    }

    public String getConversationKey() {
        return conversationKey(senderUserId, receiverUserId);
    }

    /**
     * Returns true if this message belongs to a conversation between the two given users.
     */
    public boolean isInConversation(String userA, String userB) {
        if (userA == null || userB == null) return false;
        return (Objects.equals(senderUserId, userA) && Objects.equals(receiverUserId, userB))
                || (Objects.equals(senderUserId, userB) && Objects.equals(receiverUserId, userA));
    }

    /**
     * Returns the userId of the other participant (not the given user).
     */
    public String otherParticipant(String myUserId) {
        if (myUserId == null) return null;
        return Objects.equals(senderUserId, myUserId) ? receiverUserId : senderUserId;
    }

    /** Parses the stored ISO-8601 timestamp or returns null if unparseable. */
    public LocalDateTime getParsedTimestamp() {
        if (timestamp == null || timestamp.isEmpty()) return null;
        try {
            return LocalDateTime.parse(timestamp);
        } catch (Exception e) {
            return null;
        }
    }

    /** Chronological comparator resilient to ISO string variations. */
    public static int compareChronological(Message a, Message b) {
        LocalDateTime ta = a != null ? a.getParsedTimestamp() : null;
        LocalDateTime tb = b != null ? b.getParsedTimestamp() : null;
        if (ta != null && tb != null) {
            return ta.compareTo(tb);
        }
        String sa = (a != null && a.getTimestamp() != null) ? a.getTimestamp() : "";
        String sb = (b != null && b.getTimestamp() != null) ? b.getTimestamp() : "";
        return sa.compareTo(sb);
    }

    /** Formatted display timestamp */
    public String getDisplayTimestamp() {
        LocalDateTime ldt = getParsedTimestamp();
        if (ldt != null) {
            return ldt.format(DISPLAY_FMT);
        }
        return timestamp != null ? timestamp : "";
    }

    /** Short time-only display (for chat bubbles) */
    public String getShortTime() {
        LocalDateTime ldt = getParsedTimestamp();
        return ldt != null ? ldt.format(TIME_FMT) : "";
    }

    /** Human-readable date label ("Today", "Yesterday", or formatted date) */
    public String getDateGroupLabel() {
        LocalDateTime ldt = getParsedTimestamp();
        if (ldt == null) return "";
        LocalDate msgDate = ldt.toLocalDate();
        LocalDate today = LocalDate.now();
        if (msgDate.equals(today)) return "Today";
        if (msgDate.equals(today.minusDays(1))) return "Yesterday";
        return msgDate.format(DATE_DIVIDER_FMT);
    }

    // ---- Getters and Setters ----

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getSenderUserId() { return senderUserId; }
    public void setSenderUserId(String senderUserId) { this.senderUserId = senderUserId; }

    public String getReceiverUserId() { return receiverUserId; }
    public void setReceiverUserId(String receiverUserId) { this.receiverUserId = receiverUserId; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public boolean isEdited() { return edited; }
    public void setEdited(boolean edited) { this.edited = edited; }

    public String getEditedTimestamp() { return editedTimestamp; }
    public void setEditedTimestamp(String editedTimestamp) { this.editedTimestamp = editedTimestamp; }

    public List<String> getEditHistory() {
        if (editHistory == null) editHistory = new ArrayList<>();
        return editHistory;
    }

    public String getMessageType() {
        return (messageType != null && !messageType.isEmpty()) ? messageType : TYPE_TEXT;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public String getReferenceId() {
        return referenceId;
    }

    public void setReferenceId(String referenceId) {
        this.referenceId = referenceId;
    }

    public boolean isStructuredSystemMessage() {
        String t = getMessageType();
        return !TYPE_TEXT.equals(t);
    }

    /**
     * Records an inline edit while preserving messageId, participants, original timestamp,
     * and storing the previous version in audit history.
     */
    public void applyEdit(String newContent) {
        if (this.content != null) {
            String prevTime = (this.editedTimestamp != null && !this.editedTimestamp.isEmpty())
                    ? this.editedTimestamp : this.timestamp;
            getEditHistory().add("[" + prevTime + "] " + this.content);
        }
        this.content = newContent;
        this.edited = true;
        this.editedTimestamp = LocalDateTime.now().toString();
    }

    public String getFormattedEditedTimestamp() {
        if (editedTimestamp == null || editedTimestamp.isEmpty()) return "";
        try {
            return LocalDateTime.parse(editedTimestamp).format(DISPLAY_FMT);
        } catch (Exception e) {
            return editedTimestamp;
        }
    }

    @Override
    public String toString() {
        return "Message [" + messageId + "] " + senderUserId + " → " + receiverUserId
                + " at " + getDisplayTimestamp() + (edited ? " (Edited)" : "");
    }
}