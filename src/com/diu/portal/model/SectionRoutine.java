package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * SectionRoutine — automatically generated per-batch/section routine dataset
 * traceable to its originating MasterRoutine and semester, gated by publicationStatus
 * so draft routines are never exposed to Students or Faculty.
 */
public class SectionRoutine implements Serializable {

    private static final long serialVersionUID = 28L;

    public static final String PUB_DRAFT = "DRAFT";
    public static final String PUB_PUBLISHED = "PUBLISHED";
    public static final String PUB_ARCHIVED = "ARCHIVED";

    private String sectionRoutineId;
    private String masterRoutineId;
    private String department;
    private String semester;
    private String academicYear;
    private String semesterLabel;
    private String batch;
    private String section;
    private String publicationStatus;    // DRAFT, PUBLISHED, ARCHIVED
    private int entryCount;
    private int verifiedCount;
    private int warningCount;
    private String generatedAt;
    private String publishedAt;

    public SectionRoutine() {
        this.publicationStatus = PUB_DRAFT;
        this.generatedAt = LocalDateTime.now().toString();
    }

    public String getCanonicalSectionKey() {
        return MasterRoutineEntry.canonicalBatchSectionKey(batch, section);
    }

    public String getDisplayTitle() {
        String b = MasterRoutineEntry.normalizeBatch(batch);
        String s = MasterRoutineEntry.normalizeSection(section);
        if (!b.isEmpty() && !s.isEmpty()) return "Batch " + b + " – Section " + s;
        if (!s.isEmpty()) return "Section " + s;
        return "Unassigned Section";
    }

    public String getSectionRoutineId() { return sectionRoutineId; }
    public void setSectionRoutineId(String sectionRoutineId) { this.sectionRoutineId = sectionRoutineId; }

    public String getMasterRoutineId() { return masterRoutineId; }
    public void setMasterRoutineId(String masterRoutineId) { this.masterRoutineId = masterRoutineId; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getSemesterLabel() {
        if (semesterLabel != null && !semesterLabel.trim().isEmpty()) return semesterLabel.trim();
        return MasterRoutine.composeSemesterLabel(semester, academicYear);
    }

    public void setSemesterLabel(String semesterLabel) { this.semesterLabel = semesterLabel; }

    public String getBatch() { return batch != null ? batch.trim() : ""; }
    public void setBatch(String batch) { this.batch = batch; }

    public String getSection() { return section != null ? section.trim() : ""; }
    public void setSection(String section) { this.section = section; }

    public String getPublicationStatus() { return publicationStatus; }
    public void setPublicationStatus(String publicationStatus) { this.publicationStatus = publicationStatus; }

    public int getEntryCount() { return entryCount; }
    public void setEntryCount(int entryCount) { this.entryCount = entryCount; }

    public int getVerifiedCount() { return verifiedCount; }
    public void setVerifiedCount(int verifiedCount) { this.verifiedCount = verifiedCount; }

    public int getWarningCount() { return warningCount; }
    public void setWarningCount(int warningCount) { this.warningCount = warningCount; }

    public String getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(String generatedAt) { this.generatedAt = generatedAt; }

    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }

    @Override
    public String toString() {
        return getDisplayTitle() + " (" + getSemesterLabel() + ") [" + publicationStatus + "]";
    }
}
