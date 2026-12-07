package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * MasterRoutine — represents ONE centralized department-level semester master routine
 * uploaded by Admin (e.g., CSE Spring 2026) from which batch/section/faculty schedules
 * are automatically extracted, reviewed, and published transactionally.
 */
public class MasterRoutine implements Serializable {

    private static final long serialVersionUID = 26L;

    public static final String STATUS_PROCESSING = "PROCESSING";
    public static final String STATUS_EXTRACTED_DRAFT = "EXTRACTED_DRAFT";
    public static final String STATUS_NEEDS_VERIFICATION = "NEEDS_VERIFICATION";
    public static final String STATUS_PUBLISHED = "PUBLISHED";
    public static final String STATUS_ARCHIVED = "ARCHIVED";

    private String masterRoutineId;
    private String department;           // e.g. CSE
    private String semester;             // Spring / Fall / Summer
    private String academicYear;         // e.g. 2026
    private String semesterLabel;        // e.g. "Spring 2026"
    private String sourceFileName;
    private String sourceFileType;       // EXCEL, PDF, IMAGE, CSV, TXT
    private String storedFilePath;
    private String extractionMethod;
    private String processingStatus;     // PROCESSING, EXTRACTED_DRAFT, NEEDS_VERIFICATION, PUBLISHED, ARCHIVED
    private String uploadedByAdminId;
    private String uploadedAt;
    private String updatedAt;
    private String publishedAt;
    private List<String> detectedBatches;
    private List<String> detectedSectionKeys;
    private String extractionLog;
    private String notes;

    public MasterRoutine() {
        this.detectedBatches = new ArrayList<>();
        this.detectedSectionKeys = new ArrayList<>();
        this.processingStatus = STATUS_PROCESSING;
        String now = LocalDateTime.now().toString();
        this.uploadedAt = now;
        this.updatedAt = now;
    }

    public static String composeSemesterLabel(String semester, String academicYear) {
        String s = semester != null ? semester.trim() : "";
        String y = academicYear != null ? academicYear.trim() : "";
        if (s.isEmpty()) return y;
        if (y.isEmpty() || s.contains(y)) return s;
        return s + " " + y;
    }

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
        return composeSemesterLabel(semester, academicYear);
    }

    public void setSemesterLabel(String semesterLabel) { this.semesterLabel = semesterLabel; }

    public String getSourceFileName() { return sourceFileName; }
    public void setSourceFileName(String sourceFileName) { this.sourceFileName = sourceFileName; }

    public String getSourceFileType() { return sourceFileType; }
    public void setSourceFileType(String sourceFileType) { this.sourceFileType = sourceFileType; }

    public String getStoredFilePath() { return storedFilePath; }
    public void setStoredFilePath(String storedFilePath) { this.storedFilePath = storedFilePath; }

    public String getExtractionMethod() { return extractionMethod; }
    public void setExtractionMethod(String extractionMethod) { this.extractionMethod = extractionMethod; }

    public String getProcessingStatus() { return processingStatus; }
    public void setProcessingStatus(String processingStatus) { this.processingStatus = processingStatus; }

    public String getUploadedByAdminId() { return uploadedByAdminId; }
    public void setUploadedByAdminId(String uploadedByAdminId) { this.uploadedByAdminId = uploadedByAdminId; }

    public String getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(String uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public String getPublishedAt() { return publishedAt; }
    public void setPublishedAt(String publishedAt) { this.publishedAt = publishedAt; }

    public List<String> getDetectedBatches() {
        if (detectedBatches == null) detectedBatches = new ArrayList<>();
        return detectedBatches;
    }

    public void setDetectedBatches(List<String> detectedBatches) {
        this.detectedBatches = detectedBatches != null ? new ArrayList<>(detectedBatches) : new ArrayList<>();
    }

    public List<String> getDetectedSectionKeys() {
        if (detectedSectionKeys == null) detectedSectionKeys = new ArrayList<>();
        return detectedSectionKeys;
    }

    public void setDetectedSectionKeys(List<String> detectedSectionKeys) {
        this.detectedSectionKeys = detectedSectionKeys != null ? new ArrayList<>(detectedSectionKeys) : new ArrayList<>();
    }

    public String getExtractionLog() { return extractionLog; }
    public void setExtractionLog(String extractionLog) { this.extractionLog = extractionLog; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    @Override
    public String toString() {
        return getDepartment() + " — " + getSemesterLabel() + " (" + getProcessingStatus() + ")";
    }
}
