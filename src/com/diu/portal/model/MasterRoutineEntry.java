package com.diu.portal.model;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MasterRoutineEntry — one extracted and reviewable schedule record inside a MasterRoutine.
 * Supports batch-wise, section-wise, faculty-wise, and course-wise review plus conflict/missing validation
 * before transactional publishing into SectionRoutine and RoutineClassSlot entities.
 */
public class MasterRoutineEntry implements Serializable {

    private static final long serialVersionUID = 27L;

    public static final String CONF_VERIFIED = "VERIFIED";
    public static final String CONF_AUTO_EXTRACTED = "AUTO_EXTRACTED";
    public static final String CONF_NEEDS_VERIFICATION = "NEEDS_VERIFICATION";
    public static final String CONF_ERROR = "ERROR";

    private String entryId;
    private String masterRoutineId;
    private String sectionRoutineId;
    private String linkedSlotId;

    private String department;
    private String semester;
    private String academicYear;
    private String batch;               // e.g. "252", "253"
    private String section;             // e.g. "A", "B", "C", "69_N"

    private String courseId;            // Matched DB Course FK (nullable if external/new)
    private String courseCode;
    private String courseName;

    private String facultyUserId;       // Matched DB Faculty User FK (nullable if unmatched)
    private String facultyId;           // Display Faculty ID / short initial
    private String facultyName;

    private DayOfWeek dayOfWeek;
    private String specificDate;        // ISO YYYY-MM-DD if explicitly specified
    private String effectiveFrom;
    private String effectiveTo;
    private String startTime;
    private String endTime;
    private String room;

    private String confidenceStatus;    // VERIFIED, AUTO_EXTRACTED, NEEDS_VERIFICATION, ERROR
    private List<String> warnings;
    private boolean manuallyEdited;
    private boolean adminConfirmed;
    private String rawSourceSnippet;

    public MasterRoutineEntry() {
        this.warnings = new ArrayList<>();
        this.confidenceStatus = CONF_AUTO_EXTRACTED;
    }

    /**
     * Canonical batch-section key ensuring Batch 252 Section A and Batch 253 Section A
     * never collide while DIU composite sections like "69_N" normalize consistently.
     */
    public static String canonicalBatchSectionKey(String batch, String section) {
        String b = normalizeBatch(batch);
        String s = normalizeSection(section);
        if (s.isEmpty()) return b.isEmpty() ? "" : b + "-UNKNOWN";
        if (b.isEmpty()) return s;
        String sUpper = s.toUpperCase(Locale.ROOT);
        String bUpper = b.toUpperCase(Locale.ROOT);
        if (sUpper.startsWith(bUpper + "-") || sUpper.startsWith(bUpper + "_") || sUpper.equals(bUpper)) {
            return s;
        }
        return b + "-" + s;
    }

    public static String normalizeBatch(String rawBatch) {
        if (rawBatch == null) return "";
        String clean = rawBatch.trim().replaceAll("(?i)^batch\\s*[:#-]?\\s*", "");
        return clean.trim();
    }

    public static String normalizeSection(String rawSection) {
        if (rawSection == null) return "";
        String clean = rawSection.trim().replaceAll("(?i)^(?:sec(?:tion)?\\s*[:#-]?\\s*)", "");
        return clean.trim();
    }

    public String getCanonicalSectionKey() {
        return canonicalBatchSectionKey(batch, section);
    }

    public String getDisplayBatchSection() {
        String b = normalizeBatch(batch);
        String s = normalizeSection(section);
        if (!b.isEmpty() && !s.isEmpty()) return "Batch " + b + " – Section " + s;
        if (!s.isEmpty()) return "Section " + s;
        if (!b.isEmpty()) return "Batch " + b;
        return "Unassigned Section";
    }

    public String getSemesterLabel() {
        return MasterRoutine.composeSemesterLabel(semester, academicYear);
    }

    public String getDayOrDateDisplay() {
        if (specificDate != null && !specificDate.trim().isEmpty()) return specificDate.trim();
        if (dayOfWeek != null) {
            String n = dayOfWeek.name();
            return n.charAt(0) + n.substring(1).toLowerCase(Locale.ROOT);
        }
        return "Missing Day";
    }

    public String getTimeRangeDisplay() {
        String s = startTime != null ? startTime.trim() : "";
        String e = endTime != null ? endTime.trim() : "";
        if (!s.isEmpty() && !e.isEmpty()) return s + " - " + e;
        if (!s.isEmpty()) return s;
        return "Missing Time";
    }

    public boolean hasBlockingIssues() {
        return CONF_ERROR.equals(confidenceStatus)
                || getBatch().isEmpty()
                || getSection().isEmpty()
                || getCourseCode().isEmpty()
                || (dayOfWeek == null && (specificDate == null || specificDate.trim().isEmpty()))
                || getStartTime().isEmpty();
    }

    public boolean isReadyForPublish() {
        if (hasBlockingIssues()) return false;
        if (adminConfirmed || CONF_VERIFIED.equals(confidenceStatus)) return true;
        return CONF_AUTO_EXTRACTED.equals(confidenceStatus) && getWarnings().isEmpty();
    }

    public String getEntryId() { return entryId; }
    public void setEntryId(String entryId) { this.entryId = entryId; }

    public String getMasterRoutineId() { return masterRoutineId; }
    public void setMasterRoutineId(String masterRoutineId) { this.masterRoutineId = masterRoutineId; }

    public String getSectionRoutineId() { return sectionRoutineId; }
    public void setSectionRoutineId(String sectionRoutineId) { this.sectionRoutineId = sectionRoutineId; }

    public String getLinkedSlotId() { return linkedSlotId; }
    public void setLinkedSlotId(String linkedSlotId) { this.linkedSlotId = linkedSlotId; }

    public String getDepartment() { return department != null ? department.trim() : ""; }
    public void setDepartment(String department) { this.department = department; }

    public String getSemester() { return semester != null ? semester.trim() : ""; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getAcademicYear() { return academicYear != null ? academicYear.trim() : ""; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getBatch() { return batch != null ? batch.trim() : ""; }
    public void setBatch(String batch) { this.batch = batch; }

    public String getSection() { return section != null ? section.trim() : ""; }
    public void setSection(String section) { this.section = section; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public String getCourseCode() { return courseCode != null ? courseCode.trim() : ""; }
    public void setCourseCode(String courseCode) { this.courseCode = courseCode; }

    public String getCourseName() { return courseName != null ? courseName.trim() : ""; }
    public void setCourseName(String courseName) { this.courseName = courseName; }

    public String getFacultyUserId() { return facultyUserId; }
    public void setFacultyUserId(String facultyUserId) { this.facultyUserId = facultyUserId; }

    public String getFacultyId() { return facultyId != null ? facultyId.trim() : ""; }
    public void setFacultyId(String facultyId) { this.facultyId = facultyId; }

    public String getFacultyName() { return facultyName != null ? facultyName.trim() : ""; }
    public void setFacultyName(String facultyName) { this.facultyName = facultyName; }

    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getSpecificDate() { return specificDate != null ? specificDate.trim() : ""; }
    public void setSpecificDate(String specificDate) { this.specificDate = specificDate; }

    public String getEffectiveFrom() { return effectiveFrom != null ? effectiveFrom.trim() : ""; }
    public void setEffectiveFrom(String effectiveFrom) { this.effectiveFrom = effectiveFrom; }

    public String getEffectiveTo() { return effectiveTo != null ? effectiveTo.trim() : ""; }
    public void setEffectiveTo(String effectiveTo) { this.effectiveTo = effectiveTo; }

    public String getStartTime() { return startTime != null ? startTime.trim() : ""; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime != null ? endTime.trim() : ""; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getRoom() { return room != null ? room.trim() : ""; }
    public void setRoom(String room) { this.room = room; }

    public String getConfidenceStatus() { return confidenceStatus; }
    public void setConfidenceStatus(String confidenceStatus) { this.confidenceStatus = confidenceStatus; }

    public List<String> getWarnings() {
        if (warnings == null) warnings = new ArrayList<>();
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings != null ? new ArrayList<>(warnings) : new ArrayList<>();
    }

    public boolean isManuallyEdited() { return manuallyEdited; }
    public void setManuallyEdited(boolean manuallyEdited) { this.manuallyEdited = manuallyEdited; }

    public boolean isAdminConfirmed() { return adminConfirmed; }
    public void setAdminConfirmed(boolean adminConfirmed) { this.adminConfirmed = adminConfirmed; }

    public String getRawSourceSnippet() { return rawSourceSnippet != null ? rawSourceSnippet : ""; }
    public void setRawSourceSnippet(String rawSourceSnippet) { this.rawSourceSnippet = rawSourceSnippet; }
}
