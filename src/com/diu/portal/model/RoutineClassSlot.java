package com.diu.portal.model;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

/**
 * RoutineClassSlot — verified regular class schedule entry linked to a FacultyRoutine.
 * Supports either a recurring weekly DayOfWeek (within optional semester date bounds)
 * or an explicit ISO date override, used to check regular class dates before quiz/assignment publication.
 */
public class RoutineClassSlot implements Serializable {

    private static final long serialVersionUID = 21L;

    private String slotId;
    private String routineId;
    private String courseId;
    private String courseCode;
    private String facultyUserId;
    private String semester;
    private String section;
    private DayOfWeek dayOfWeek;        // Recurring weekly day (nullable if specificDate is set)
    private String specificDate;        // Optional exact ISO date YYYY-MM-DD
    private String effectiveFrom;       // Optional inclusive start ISO date YYYY-MM-DD
    private String effectiveTo;         // Optional inclusive end ISO date YYYY-MM-DD
    private String startTime;           // e.g. "08:30 AM"
    private String endTime;             // e.g. "10:00 AM"
    private String room;                // e.g. "AB4-502"
    private boolean verifiedByAdmin;
    private Set<String> excludedDates;  // Optional ISO holiday/off-day exclusions

    // Master Routine & Section Publication traceability (nullable for backward compatibility)
    private String department;
    private String batch;
    private String courseName;
    private String facultyName;
    private String masterRoutineId;
    private String sectionRoutineId;
    private String masterEntryId;
    private String publicationStatus;   // PUBLISHED or null (legacy verified); DRAFT/ARCHIVED are hidden
    private String academicSession;

    public RoutineClassSlot() {
        this.excludedDates = new HashSet<>();
        this.verifiedByAdmin = true;
    }

    public RoutineClassSlot(String slotId, String routineId, String courseId, String courseCode,
                            String facultyUserId, String semester, String section,
                            DayOfWeek dayOfWeek, String specificDate,
                            String effectiveFrom, String effectiveTo,
                            String startTime, String endTime, String room, boolean verifiedByAdmin) {
        this.slotId = slotId;
        this.routineId = routineId;
        this.courseId = courseId;
        this.courseCode = courseCode;
        this.facultyUserId = facultyUserId;
        this.semester = semester;
        this.section = section;
        this.dayOfWeek = dayOfWeek;
        this.specificDate = specificDate;
        this.effectiveFrom = effectiveFrom;
        this.effectiveTo = effectiveTo;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
        this.verifiedByAdmin = verifiedByAdmin;
        this.excludedDates = new HashSet<>();
    }

    public boolean isPublishedActive() {
        if (!verifiedByAdmin) return false;
        if (publicationStatus == null || publicationStatus.trim().isEmpty()) return true;
        return "PUBLISHED".equalsIgnoreCase(publicationStatus.trim());
    }

    /**
     * Checks strictly against verified and published uploaded routine constraints whether this slot
     * represents an active class on the given LocalDate.
     */
    public boolean matchesDate(LocalDate date) {
        if (date == null || !isPublishedActive()) {
            return false;
        }
        String iso = date.toString();
        if (excludedDates != null && excludedDates.contains(iso)) {
            return false;
        }
        if (effectiveFrom != null && !effectiveFrom.trim().isEmpty()) {
            try {
                if (date.isBefore(LocalDate.parse(effectiveFrom.trim()))) {
                    return false;
                }
            } catch (Exception ignored) {
            }
        }
        if (effectiveTo != null && !effectiveTo.trim().isEmpty()) {
            try {
                if (date.isAfter(LocalDate.parse(effectiveTo.trim()))) {
                    return false;
                }
            } catch (Exception ignored) {
            }
        }
        if (specificDate != null && !specificDate.trim().isEmpty()) {
            return iso.equals(specificDate.trim());
        }
        return dayOfWeek != null && date.getDayOfWeek() == dayOfWeek;
    }

    public String getScheduleDisplayLabel() {
        if (specificDate != null && !specificDate.trim().isEmpty()) {
            return specificDate.trim();
        }
        return dayOfWeek != null ? dayOfWeek.name().substring(0, 1) + dayOfWeek.name().substring(1).toLowerCase() : "Unscheduled";
    }

    public String getTimeRangeDisplay() {
        String s = startTime != null ? startTime.trim() : "";
        String e = endTime != null ? endTime.trim() : "";
        if (!s.isEmpty() && !e.isEmpty()) return s + " - " + e;
        return !s.isEmpty() ? s : "-";
    }

    public String getSlotId() { return slotId; }
    public void setSlotId(String slotId) { this.slotId = slotId; }

    public String getRoutineId() { return routineId; }
    public void setRoutineId(String routineId) { this.routineId = routineId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getCourseCode() { return courseCode; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getFacultyUserId() { return facultyUserId; }
    public void setFacultyUserId(String facultyUserId) { this.facultyUserId = facultyUserId; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getSpecificDate() { return specificDate; }
    public void setSpecificDate(String specificDate) { this.specificDate = specificDate; }

    public String getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(String effectiveFrom) { this.effectiveFrom = effectiveFrom; }

    public String getEffectiveTo() { return effectiveTo; }
    public void setEffectiveTo(String effectiveTo) { this.effectiveTo = effectiveTo; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }

    public boolean isVerifiedByAdmin() { return verifiedByAdmin; }
    public void setVerifiedByAdmin(boolean verifiedByAdmin) { this.verifiedByAdmin = verifiedByAdmin; }

    public Set<String> getExcludedDates() {
        if (excludedDates == null) excludedDates = new HashSet<>();
        return excludedDates;
    }

    public void setExcludedDates(Set<String> excludedDates) { this.excludedDates = excludedDates; }

    public String getDepartment() { return department != null ? department.trim() : ""; }
    public void setDepartment(String department) { this.department = department; }

    public String getBatch() { return batch != null ? batch.trim() : ""; }
    public void setBatch(String batch) { this.batch = batch; }

    public String getCourseName() { return courseName != null ? courseName.trim() : ""; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getFacultyName() { return facultyName != null ? facultyName.trim() : ""; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }

    public String getMasterRoutineId() { return masterRoutineId; }
    public void setMasterRoutineId(String masterRoutineId) { this.masterRoutineId = masterRoutineId; }

    public String getSectionRoutineId() { return sectionRoutineId; }
    public void setSectionRoutineId(String sectionRoutineId) { this.sectionRoutineId = sectionRoutineId; }

    public String getMasterEntryId() { return masterEntryId; }
    public void setMasterEntryId(String masterEntryId) { this.masterEntryId = masterEntryId; }

    public String getPublicationStatus() { return publicationStatus; }
    public void setPublicationStatus(String publicationStatus) { this.publicationStatus = publicationStatus; }

    public String getAcademicSession() { return academicSession != null ? academicSession.trim() : ""; }
    public void setAcademicSession(String academicSession) { this.academicSession = academicSession; }

    public String getCanonicalSectionKey() {
        return MasterRoutineEntry.canonicalBatchSectionKey(batch, section);
    }

    public String getDisplayBatchSection() {
        String b = MasterRoutineEntry.normalizeBatch(batch);
        String s = MasterRoutineEntry.normalizeSection(section);
        if (!b.isEmpty() && !s.isEmpty() && !s.equalsIgnoreCase(b) && !s.startsWith(b + "_") && !s.startsWith(b + "-")) {
            return b + "-" + s;
        }
        return !s.isEmpty() ? s : b;
    }
}
