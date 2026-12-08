package com.diu.portal.model;

import java.io.Serializable;

/**
 * ExamResult class — stores course assessment marks per student:
 * - Quiz 1 (0-15), Quiz 2 (0-15), Quiz 3 (0-15) -> Quiz Average (max 15)
 * - Assignment (0-5)
 * - Presentation (0-8)
 * - Midterm (0-25)
 * - Final Exam (0-40)
 * Total = Quiz Average (15) + Assignment (5) + Presentation (8) + Midterm (25) + Final (40) = 93 marks max.
 * Percentage = (Total / 93) * 100, evaluated strictly against the UGC Uniform Grading Table once finalized.
 */
public class ExamResult implements Serializable {

    private static final long serialVersionUID = 8L;

    public static final double MAX_QUIZ = 15.0;
    public static final double MAX_ASSIGNMENT = 5.0;
    public static final double MAX_PRESENTATION = 8.0;
    public static final double MAX_MIDTERM = 25.0;
    public static final double MAX_FINAL = 40.0;
    public static final double MAX_TOTAL = 93.0;

    private String resultId;
    private String studentUserId;
    private String courseId;
    private Double quiz1Marks;        // 0-15
    private Double quiz2Marks;        // 0-15
    private Double quiz3Marks;        // 0-15
    private Double assignmentMarks;   // 0-5
    private Double presentationMarks; // 0-8
    private Double midtermMarks;      // 0-25
    private Double finalExamMarks;    // 0-40

    public ExamResult() {
    }

    public ExamResult(String resultId, String studentUserId, String courseId) {
        this.resultId = resultId;
        this.studentUserId = studentUserId;
        this.courseId = courseId;
    }

    /**
     * Quiz Average = (Quiz 1 + Quiz 2 + Quiz 3) / 3.0.
     * Returns null (Pending) if any of the 3 quizzes has not been entered yet.
     */
    public Double getQuizAverage() {
        if (quiz1Marks == null || quiz2Marks == null || quiz3Marks == null) {
            return null;
        }
        return (quiz1Marks + quiz2Marks + quiz3Marks) / 3.0;
    }

    public boolean hasAnyMarks() {
        return quiz1Marks != null || quiz2Marks != null || quiz3Marks != null
                || assignmentMarks != null || presentationMarks != null
                || midtermMarks != null || finalExamMarks != null;
    }

    /**
     * True only when ALL required assessments (Quiz 1, Quiz 2, Quiz 3, Assignment, Presentation, Midterm, Final)
     * have been entered. Missing marks are never treated as 0.
     */
    public boolean isFinalized() {
        return quiz1Marks != null && quiz2Marks != null && quiz3Marks != null
                && assignmentMarks != null && presentationMarks != null
                && midtermMarks != null && finalExamMarks != null;
    }

    /**
     * Finalized course total out of 93 (returns null if any required assessment is still pending).
     */
    public Double getTotalMarks() {
        if (!isFinalized()) return null;
        return getQuizAverage() + assignmentMarks + presentationMarks + midtermMarks + finalExamMarks;
    }

    /**
     * Unrounded percentage = (Total Obtained Marks / 93.0) * 100.0 (only when finalized, else null).
     */
    public Double getPercentage() {
        Double total = getTotalMarks();
        if (total == null) return null;
        return (total / MAX_TOTAL) * 100.0;
    }

    public String getLetterGrade() {
        Double pct = getPercentage();
        return pct != null ? Student.getGrade(pct) : "Pending";
    }

    public Double getGradePoint() {
        Double pct = getPercentage();
        return pct != null ? Student.getGradePoint(pct) : null;
    }

    public String getRemarks() {
        Double pct = getPercentage();
        return pct != null ? Student.getRemarks(pct) : "Incomplete";
    }

    public static boolean isValidComponentMark(double mark, double max) {
        return mark >= 0.0 && mark <= max;
    }

    public String getResultId() { return resultId; }
    public void setResultId(String resultId) { this.resultId = resultId; }

    public String getStudentUserId() { return studentUserId; }
    public void setStudentUserId(String studentUserId) { this.studentUserId = studentUserId; }

    public String getCourseId() { return courseId; }
    public void setCourseId(String courseId) { this.courseId = courseId; }

    public Double getQuiz1Marks() { return quiz1Marks; }
    public void setQuiz1Marks(Double quiz1Marks) { this.quiz1Marks = clamp(quiz1Marks, MAX_QUIZ); }

    public Double getQuiz2Marks() { return quiz2Marks; }
    public void setQuiz2Marks(Double quiz2Marks) { this.quiz2Marks = clamp(quiz2Marks, MAX_QUIZ); }

    public Double getQuiz3Marks() { return quiz3Marks; }
    public void setQuiz3Marks(Double quiz3Marks) { this.quiz3Marks = clamp(quiz3Marks, MAX_QUIZ); }

    public Double getAssignmentMarks() { return assignmentMarks; }
    public void setAssignmentMarks(Double assignmentMarks) { this.assignmentMarks = clamp(assignmentMarks, MAX_ASSIGNMENT); }

    public Double getPresentationMarks() { return presentationMarks; }
    public void setPresentationMarks(Double presentationMarks) { this.presentationMarks = clamp(presentationMarks, MAX_PRESENTATION); }

    public Double getMidtermMarks() { return midtermMarks; }
    public void setMidtermMarks(Double midtermMarks) { this.midtermMarks = clamp(midtermMarks, MAX_MIDTERM); }

    public Double getFinalExamMarks() { return finalExamMarks; }
    public void setFinalExamMarks(Double finalExamMarks) { this.finalExamMarks = clamp(finalExamMarks, MAX_FINAL); }

    private static Double clamp(Double val, double max) {
        if (val == null) return null;
        if (val < 0.0) return 0.0;
        if (val > max) return max;
        return val;
    }
}
