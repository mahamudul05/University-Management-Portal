package com.diu.portal.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Faculty class — extends User (Inheritance).
 * Demonstrates: Inheritance, Polymorphism, Encapsulation, Association.
 *
 * A Faculty member is associated with Courses they teach (Association).
 */
public class Faculty extends User {

    private static final long serialVersionUID = 3L;

    // ---- Private fields (Encapsulation) ----
    private String facultyId;
    private String department;
    private String designation;
    private List<String> assignedCourseIds;   // Association with Course
    private List<String> assignedSections;    // Admin-assigned sections (e.g. 61_A, 69_N)
    private Map<String, List<String>> courseSectionAssignments; // courseId -> List<section>
    private String officeRoom;

    // ---- Constructors ----

    /** Default constructor */
    public Faculty() {
        super();
        this.assignedCourseIds = new ArrayList<>();
    }

    /** Parameterized constructor */
    public Faculty(String userId, String name, String username, String password,
                   String email, String facultyId, String department, String designation) {
        super(userId, name, username, password, email);
        this.facultyId = facultyId;
        this.department = department;
        this.designation = designation;
        this.assignedCourseIds = new ArrayList<>();
    }

    // ---- Abstract method implementations (Polymorphism) ----

    @Override
    public String getRole() {
        return "Faculty";
    }

    @Override
    public String getDashboardInfo() {
        return "Faculty: " + getName() + " | ID: " + facultyId
                + " | Dept: " + department + " | Designation: " + designation
                + " | Courses: " + assignedCourseIds.size();
    }

    /** Override displayInfo — Polymorphism */
    @Override
    public String displayInfo() {
        return "Faculty: " + getName() + " (" + designation + ", " + department + ")";
    }

    // ---- Course assignment (Association) ----

    public void assignCourse(String courseId) {
        if (!assignedCourseIds.contains(courseId)) {
            assignedCourseIds.add(courseId);
        }
    }

    public void removeCourse(String courseId) {
        assignedCourseIds.remove(courseId);
    }

    public boolean isAssignedTo(String courseId) {
        return assignedCourseIds.contains(courseId);
    }

    public int getAssignedCourseCount() {
        return assignedCourseIds != null ? assignedCourseIds.size() : 0;
    }

    // ---- Method Overloading: search ----

    /** Search by keyword in name, id, department */
    @Override
    public boolean matchesSearch(String keyword) {
        if (super.matchesSearch(keyword)) return true;
        if (keyword == null || keyword.isEmpty()) return true;
        String lower = keyword.toLowerCase();
        return (department != null && department.toLowerCase().contains(lower))
                || (facultyId != null && facultyId.toLowerCase().contains(lower))
                || (designation != null && designation.toLowerCase().contains(lower));
    }

    // ---- Getters and Setters ----

    public String getFacultyId() {
        return facultyId;
    }

    public void setFacultyId(String facultyId) {
        this.facultyId = facultyId;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public List<String> getAssignedCourseIds() {
        if (assignedCourseIds == null) assignedCourseIds = new ArrayList<>();
        return assignedCourseIds;
    }

    public void setAssignedCourseIds(List<String> assignedCourseIds) {
        this.assignedCourseIds = assignedCourseIds != null ? assignedCourseIds : new ArrayList<>();
    }

    public List<String> getAssignedSections() {
        if (assignedSections == null) assignedSections = new ArrayList<>();
        return assignedSections;
    }

    public void setAssignedSections(List<String> assignedSections) {
        this.assignedSections = assignedSections != null ? new ArrayList<>(assignedSections) : new ArrayList<>();
    }

    public Map<String, List<String>> getCourseSectionAssignments() {
        if (courseSectionAssignments == null) courseSectionAssignments = new LinkedHashMap<>();
        return courseSectionAssignments;
    }

    public void setCourseSectionAssignments(Map<String, List<String>> courseSectionAssignments) {
        this.courseSectionAssignments = courseSectionAssignments != null
                ? new LinkedHashMap<>(courseSectionAssignments) : new LinkedHashMap<>();
    }

    public List<String> getSectionsForCourse(String courseId) {
        List<String> list = getCourseSectionAssignments().get(courseId);
        return list != null ? new ArrayList<>(list) : new ArrayList<>();
    }

    public void setSectionsForCourse(String courseId, List<String> sections) {
        if (courseId == null || courseId.trim().isEmpty()) return;
        Set<String> clean = new LinkedHashSet<>();
        if (sections != null) {
            for (String s : sections) {
                if (s != null && !s.trim().isEmpty()) clean.add(s.trim());
            }
        }
        if (clean.isEmpty()) {
            getCourseSectionAssignments().remove(courseId);
        } else {
            getCourseSectionAssignments().put(courseId, new ArrayList<>(clean));
        }
    }

    public Set<String> getAllAssignedSectionTokens() {
        Set<String> all = new LinkedHashSet<>();
        for (String s : getAssignedSections()) {
            if (s != null && !s.trim().isEmpty()) all.add(s.trim());
        }
        for (List<String> secList : getCourseSectionAssignments().values()) {
            if (secList == null) continue;
            for (String s : secList) {
                if (s != null && !s.trim().isEmpty()) all.add(s.trim());
            }
        }
        return all;
    }

    public String getOfficeRoom() {
        return officeRoom != null ? officeRoom.trim() : "";
    }

    public void setOfficeRoom(String officeRoom) {
        this.officeRoom = officeRoom != null ? officeRoom.trim() : "";
    }

    @Override
    public String toString() {
        return "Faculty [ID=" + facultyId + ", Name=" + getName()
                + ", Dept=" + department + ", Designation=" + designation + "]";
    }
}
