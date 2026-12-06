package com.diu.portal.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Attendance class — tracks course-wise attendance per student (linked via studentUserId & courseId),
 * supporting per-date session tracking, editing, and automatic percentage calculation.
 */
public class Attendance implements Serializable {

    private static final long serialVersionUID = 9L;

    public static class SessionEntry implements Serializable {
        private static final long serialVersionUID = 1L;
        private String date;
        private boolean present;

        public SessionEntry() {}

        public SessionEntry(String date, boolean present) {
            this.date = date;
            this.present = present;
        }

        public String getDate() { return date; }
        public void setDate(String date) { this.date = date; }
        public boolean isPresent() { return present; }
        public void setPresent(boolean present) { this.present = present; }
    }

    private String attendanceId;
    private String studentUserId;
    private String courseId;
    private int totalClasses;
    private int classesAttended;
    private List<SessionEntry> sessions;

    public Attendance() {
        this.sessions = new ArrayList<>();
    }

    public Attendance(String attendanceId, String studentUserId, String courseId) {
        this.attendanceId = attendanceId;
        this.studentUserId = studentUserId;
        this.courseId = courseId;
        this.totalClasses = 0;
        this.classesAttended = 0;
        this.sessions = new ArrayList<>();
    }

    /**
     * Records or updates attendance for a specific date.
     * If the date already exists in history, updates its Present/Absent status cleanly.
     */
    public void recordOrUpdateSession(String date, boolean present) {
        if (sessions == null) sessions = new ArrayList<>();
        if (date != null && !date.trim().isEmpty()) {
            String normalized = date.trim();
            for (SessionEntry entry : sessions) {
                if (normalized.equals(entry.getDate())) {
                    entry.setPresent(present);
                    recalculateFromSessions();
                    return;
                }
            }
            sessions.add(new SessionEntry(normalized, present));
            recalculateFromSessions();
        } else {
            recordSession("", present);
        }
    }

    public void recordSession(String date, boolean present) {
        if (sessions == null) sessions = new ArrayList<>();
        totalClasses++;
        if (present) classesAttended++;
        sessions.add(new SessionEntry(date, present));
    }

    public void recalculateFromSessions() {
        if (sessions == null) return;
        this.totalClasses = sessions.size();
        int attended = 0;
        for (SessionEntry entry : sessions) {
            if (entry.isPresent()) attended++;
        }
        this.classesAttended = attended;
    }

    public void setCounts(int totalClasses, int classesAttended) {
        if (totalClasses < 0) totalClasses = 0;
        if (classesAttended < 0) classesAttended = 0;
        if (classesAttended > totalClasses) classesAttended = totalClasses;
        this.totalClasses = totalClasses;
        this.classesAttended = classesAttended;
    }

    public int getClassesMissed() {
        return Math.max(0, totalClasses - classesAttended);
    }

    /**
     * Attendance % = (Attended Classes / Total Classes) * 100
     */
    public double getAttendancePercentage() {
        if (totalClasses <= 0) return 0.0;
        return (classesAttended * 100.0) / totalClasses;
    }

    public String getAttendanceStatus() {
        if (totalClasses <= 0) return "No Classes";
        double pct = getAttendancePercentage();
        if (pct >= 75.0) return "Regular";
        if (pct >= 60.0) return "Warning";
        return "Short Attendance";
    }

    public String getAttendanceId() { return attendanceId; }
    public void setAttendanceId(String attendanceId) { this.attendanceId = attendanceId; }

    public String getStudentUserId() { return studentUserId; }
    public void setStudentUserId(String studentUserId) { this.studentUserId = studentUserId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public int getTotalClasses() { return totalClasses; }
    public void setTotalClasses(int totalClasses) {
        this.totalClasses = Math.max(0, totalClasses);
        if (this.classesAttended > this.totalClasses) this.classesAttended = this.totalClasses;
    }

    public int getClassesAttended() { return classesAttended; }
    public void setClassesAttended(int classesAttended) {
        this.classesAttended = Math.max(0, Math.min(classesAttended, this.totalClasses));
    }

    public List<SessionEntry> getSessions() {
        if (sessions == null) sessions = new ArrayList<>();
        return sessions;
    }

    public void setSessions(List<SessionEntry> sessions) {
        this.sessions = sessions != null ? sessions : new ArrayList<>();
    }
}
