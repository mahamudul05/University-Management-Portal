package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * SectionDesignation — maintains the exclusive CR (Class Representative) and Co-CR
 * assignments for a specific academic section along with a persistent audit history.
 */
public class SectionDesignation implements Serializable {

    private static final long serialVersionUID = 22L;

    public static final String ROLE_NORMAL = "NORMAL";
    public static final String ROLE_CR = "CR";
    public static final String ROLE_CO_CR = "CO-CR";

    public static final class HistoryEntry implements Serializable {
        private static final long serialVersionUID = 1L;

        private String role;
        private String studentUserId;
        private String studentId;
        private String studentName;
        private String assignedByFacultyUserId;
        private String assignedByFacultyName;
        private String timestamp;
        private String note;

        public HistoryEntry() {
        }

        public HistoryEntry(String role, String studentUserId, String studentId, String studentName,
                            String assignedByFacultyUserId, String assignedByFacultyName, String note) {
            this.role = role;
            this.studentUserId = studentUserId;
            this.studentId = studentId;
            this.studentName = studentName;
            this.assignedByFacultyUserId = assignedByFacultyUserId;
            this.assignedByFacultyName = assignedByFacultyName;
            this.timestamp = LocalDateTime.now().toString();
            this.note = note;
        }

        public String getRole() { return role; }
        public String getStudentUserId() { return studentUserId; }
        public String getStudentId() { return studentId; }
        public String getStudentName() { return studentName; }
        public String getAssignedByFacultyUserId() { return assignedByFacultyUserId; }
        public String getAssignedByFacultyName() { return assignedByFacultyName; }
        public String getTimestamp() { return timestamp; }
        public String getNote() { return note; }
    }

    private String section;
    private String crStudentUserId;
    private String coCrStudentUserId;
    private String updatedAt;
    private List<HistoryEntry> history;

    public SectionDesignation() {
        this.history = new ArrayList<>();
    }

    public SectionDesignation(String section) {
        this.section = section;
        this.history = new ArrayList<>();
        this.updatedAt = LocalDateTime.now().toString();
    }

    public String getRoleForStudent(String studentUserId) {
        if (studentUserId == null) return ROLE_NORMAL;
        if (Objects.equals(studentUserId, crStudentUserId)) return ROLE_CR;
        if (Objects.equals(studentUserId, coCrStudentUserId)) return ROLE_CO_CR;
        return ROLE_NORMAL;
    }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public String getCrStudentUserId() { return crStudentUserId; }
    public void setCrStudentUserId(String crStudentUserId) { this.crStudentUserId = crStudentUserId; }

    public String getCoCrStudentUserId() { return coCrStudentUserId; }
    public void setCoCrStudentUserId(String coCrStudentUserId) { this.coCrStudentUserId = coCrStudentUserId; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public List<HistoryEntry> getHistory() {
        if (history == null) history = new ArrayList<>();
        return history;
    }

    public void recordHistory(HistoryEntry entry) {
        if (entry != null) {
            getHistory().add(entry);
            this.updatedAt = LocalDateTime.now().toString();
        }
    }
}
