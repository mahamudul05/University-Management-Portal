package com.diu.portal.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * FacultyRoutine — semester-wise routine metadata and uploaded file reference
 * managed by Admin for a specific (Department, Semester, Section, Course, Faculty).
 */
public class FacultyRoutine implements Serializable {

    private static final long serialVersionUID = 20L;

    public static final String STATUS_EXTRACTED = "EXTRACTED";
    public static final String STATUS_NEEDS_VERIFICATION = "NEEDS_VERIFICATION";
    public static final String STATUS_VERIFIED = "VERIFIED";

    private String routineId;
    private String department;
    private String semester;
    private String section;
    private String courseId;
    private String courseCode;
    private String courseName;
    private String facultyUserId;
    private String facultyName;
    private String batch;
    private String academicYear;
    private String academicSession;
    private String masterRoutineId;
    private String sectionRoutineId;
    private String publicationStatus;
    private String sourceFileName;
    private String sourceFileType;      // PDF, EXCEL, IMAGE, CSV, MANUAL
    private String storedFilePath;      // Local copy under data/routines_files/
    private String extractionStatus;    // EXTRACTED, NEEDS_VERIFICATION, VERIFIED
    private String uploadedByUserId;
    private String uploadedAt;
    private String updatedAt;
    private String notes;

    public FacultyRoutine() {
        this.extractionStatus = STATUS_NEEDS_VERIFICATION;
        String now = LocalDateTime.now().toString();
        this.uploadedAt = now;
        this.updatedAt = now;
    }

    public FacultyRoutine(String routineId, String department, String semester, String section,
                          String courseId, String courseCode, String courseName,
                          String facultyUserId, String facultyName,
                          String sourceFileName, String sourceFileType, String storedFilePath,
                          String extractionStatus, String uploadedByUserId, String notes) {
        this.routineId = routineId;
        this.department = department;
        this.semester = semester;
        this.section = section;
        this.courseId = courseId;
        this.courseCode = courseCode;
        this.courseName = courseName;
        this.facultyUserId = facultyUserId;
        this.facultyName = facultyName;
        this.sourceFileName = sourceFileName;
        this.sourceFileType = sourceFileType;
        this.storedFilePath = storedFilePath;
        this.extractionStatus = extractionStatus != null ? extractionStatus : STATUS_NEEDS_VERIFICATION;
        this.uploadedByUserId = uploadedByUserId;
        String now = LocalDateTime.now().toString();
        this.uploadedAt = now;
        this.updatedAt = now;
        this.notes = notes;
    }

    public String getRoutineId() { return routineId; }
    public void setRoutineId(String routineId) { this.routineId = routineId; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getSemester() { return semester; }
    public void setSemester(String semester) { this.semester = semester; }

    public String getSection() { return section; }
    public void setSection(String section) { this.section = section; }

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

    public String getSourceFileName() { return sourceFileName; }
    public void setSourceFileName(String sourceFileName) { this.sourceFileName = sourceFileName; }

    public String getSourceFileType() { return sourceFileType; }
    public void setSourceFileType(String sourceFileType) { this.sourceFileType = sourceFileType; }

    public String getStoredFilePath() { return storedFilePath; }
    public void setStoredFilePath(String storedFilePath) { this.storedFilePath = storedFilePath; }

    public String getExtractionStatus() { return extractionStatus; }
    public void setExtractionStatus(String extractionStatus) { this.extractionStatus = extractionStatus; }

    public String getUploadedByUserId() { return uploadedByUserId; }
    public void setUploadedByUserId(String uploadedByUserId) { this.uploadedByUserId = uploadedByUserId; }

    public String getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(String uploadedAt) { this.uploadedAt = uploadedAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getBatch() { return batch != null ? batch.trim() : ""; }
    public void setBatch(String batch) { this.batch = batch; }

    public String getAcademicYear() { return academicYear != null ? academicYear.trim() : ""; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getAcademicSession() { return academicSession != null ? academicSession.trim() : ""; }
    public void setAcademicSession(String academicSession) { this.academicSession = academicSession; }

    public String getMasterRoutineId() { return masterRoutineId; }
    public void setMasterRoutineId(String masterRoutineId) { this.masterRoutineId = masterRoutineId; }

    public String getSectionRoutineId() { return sectionRoutineId; }
    public void setSectionRoutineId(String sectionRoutineId) { this.sectionRoutineId = sectionRoutineId; }

    public String getPublicationStatus() { return publicationStatus; }
    public void setPublicationStatus(String publicationStatus) { this.publicationStatus = publicationStatus; }

    @Override
    public String toString() {
        return semester + " | " + courseCode + " [" + section + "] — " + facultyName;
    }
}
