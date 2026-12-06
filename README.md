# University Management System (UMS)
### Java OOP Lab Project — Daffodil International University (DIU)

---

## 📌 Project Overview
The **University Management System (UMS)** is an enterprise-grade academic management desktop application built using **Java**, **JavaFX**, and **FXML** following the **Model-View-Controller (MVC)** architectural pattern. It provides complete role-based management workflows for **Administrators**, **Faculty Members**, and **Students** with local file-based data persistence (Java Object Serialization).

---

## 👥 Team Member Contribution Guide

This project was developed by a team of 5 students, each responsible for specific modular components:

| Member | Module / Role | Assigned Files | Responsibilities |
|---|---|---|---|
| **Member 1** | **Model & Repository Layer** | `User.java`<br>`Student.java`<br>`Faculty.java`<br>`Course.java`<br>`FileManager.java` | Core OOP hierarchy, encapsulation, data structures, file I/O serialization, and persistence logic. |
| **Member 2** | **Authentication System** | `login.fxml`<br>`LoginController.java` | Login UI design, credential validation, show/hide password toggle, and role-based stage routing. |
| **Member 3** | **Administrator Module** | `admin_dashboard.fxml`<br>`AdminController.java` | System statistics, full CRUD for Students, Faculty, and Courses, confirmation dialogs, and search filters. |
| **Member 4** | **Faculty Module** | `faculty_dashboard.fxml`<br>`FacultyController.java` | Faculty profile, assigned course rosters, student mark entry & update, grade calculations, and results view. |
| **Member 5** | **Student Module & Integration** | `student_dashboard.fxml`<br>`StudentController.java`<br>`Main.java` | Student profile, enrolled course details, academic results & GPA report, application entry point & demo seeding. |

### Recommended Git Branch Strategy:
- `feature/member-1-model`
- `feature/member-2-login`
- `feature/member-3-admin`
- `feature/member-4-faculty`
- `feature/member-5-student`

---

## 🏛️ OOP Concepts Demonstrated

This project serves as a comprehensive demonstration of core Object-Oriented Programming principles:

### 1. Encapsulation
- All entity attributes (e.g., `userId`, `password`, `studentId`, `courseMarks`) are declared `private`.
- Access is strictly controlled via `public` getters and setters with internal validation (e.g., ensuring marks are clamped between 0 and 100, checking valid semesters).

### 2. Inheritance
- `User` is an `abstract` base class containing shared identity attributes (`userId`, `name`, `username`, `password`, `email`) and core authentication logic.
- `Student extends User` inherits all base user attributes while adding academic specifics (`studentId`, `department`, `semester`, `enrolledCourseIds`, `courseMarks`).
- `Faculty extends User` inherits user attributes and introduces teaching specifics (`facultyId`, `department`, `designation`, `assignedCourseIds`).

### 3. Abstraction
- The `User` base class defines `abstract` methods that enforce subclass-specific implementation:
  - `public abstract String getRole();`
  - `public abstract String getDashboardInfo();`
- Consumers interact with high-level user abstractions without needing to know concrete details upfront.

### 4. Polymorphism
- **Runtime Polymorphism (Method Overriding):**
  - Subclasses override `getRole()`, `getDashboardInfo()`, `displayInfo()`, and `toString()`.
  - In `LoginController`, the authenticated object is held as a `User` reference (`User user = fileManager.authenticate(...)`) and polymorphic calls (`user.getRole()`) determine the destination dashboard.
- **Compile-Time Polymorphism (Method Overloading):**
  - `User.matchesSearch(String keyword)` vs. `User.matchesSearch(String keyword, String role)`
  - `Student.calculateGPA()` vs. `Student.calculateGPA(List<String> courseIds)`
  - Overloaded constructors across all model classes.

### 5. Association & Aggregation
- **Student ↔ Course:** A Student holds a collection of course IDs representing enrolled courses, along with a mapping of marks for each course.
- **Faculty ↔ Course:** A Faculty member maintains a list of assigned course IDs, while each `Course` references its assigned `facultyId`.

---

## 🎯 Grading System (4.00 Scale)

The application evaluates student marks according to the university standard grading scale:

| Marks Range | Letter Grade | Grade Point (GP) | Remarks |
|:---:|:---:|:---:|:---:|
| 90 – 100 | **A+** | 4.00 | Outstanding |
| 85 – 89 | **A** | 3.75 | Excellent |
| 80 – 84 | **A-** | 3.50 | Very Good |
| 75 – 79 | **B+** | 3.25 | Good |
| 70 – 74 | **B** | 3.00 | Satisfactory |
| 65 – 69 | **B-** | 2.75 | Above Average |
| 60 – 64 | **C+** | 2.50 | Average |
| 55 – 59 | **C** | 2.25 | Below Average |
| 50 – 54 | **D** | 2.00 | Pass |
| 0 – 49 | **F** | 0.00 | Fail |

**GPA Calculation Formula:**
$$\text{GPA} = \frac{\sum (\text{Grade Point of Course})}{\text{Total Graded Courses}}$$

---

## 🔑 Demo Login Credentials

The system automatically seeds sample demonstration data upon first run if data files are empty:

| Role | Username | Password | Notes |
|---|---|---|---|
| **Administrator** | `admin` | `admin123` | Full access to students, faculty, courses, and system statistics. |
| **Faculty Member** | `faculty1` | `faculty123` | Dr. Ahmed Rahman (Assigned to CSE215 & CSE220). |
| **Faculty Member** | `faculty2` | `faculty123` | Dr. Fatima Khan (Assigned to EEE231). |
| **Student** | `student1` | `student123` | Mahamudul Haque (CSE, Semester 3). |
| **Student** | `student2` | `student123` | Rafi Uddin (CSE, Semester 3). |
| **Student** | `student3` | `student123` | Nusrat Jahan (EEE, Semester 2). |

---

## 🚀 How to Run the Application

### Option A: From IntelliJ IDEA (Recommended)
1. Open this project directory in IntelliJ IDEA.
2. Ensure the Project SDK is set to **JDK 17 or higher** (`File -> Project Structure -> Project -> SDK`).
3. Ensure the JavaFX SDK library is added under `File -> Project Structure -> Libraries`.
4. Right-click [Main.java](file:///c:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/Main.java) and select **Run 'Main.main()'**.
   - If required, add VM options:
     ```text
     --module-path "path/to/javafx-sdk/lib" --add-modules javafx.controls,javafx.fxml
     ```

### Option B: From Command Line / Terminal (PowerShell)
```powershell
# 1. Compile all Java sources into out/
javac --module-path "path/to/javafx-sdk/lib" --add-modules javafx.controls,javafx.fxml -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object { $_.FullName })

# 2. Copy FXML view resources
Copy-Item -Path "src\com\diu\portal\View" -Destination "out\com\diu\portal\View" -Recurse -Force

# 3. Launch application
java --module-path "path/to/javafx-sdk/lib" --add-modules javafx.controls,javafx.fxml -cp "out" com.diu.portal.Main
```

---

## 📁 Project Directory Structure
```text
University-portal/
├── .idea/                      # IntelliJ IDEA configuration
├── data/                       # Local serialized files (.dat) created automatically
│   ├── courses.dat
│   ├── faculty.dat
│   ├── students.dat
│   └── users.dat
├── out/                        # Compiled bytecode (.class) and resources
├── src/
│   └── com/
│       └── diu/
│           └── portal/
│               ├── Main.java                        # JavaFX Application entry point
│               ├── controller/
│               │   ├── AdminController.java         # Admin dashboard logic & CRUD
│               │   ├── FacultyController.java       # Faculty dashboard & mark grading
│               │   ├── LoginController.java         # Login authentication & routing
│               │   └── StudentController.java       # Student portal & result views
│               ├── model/
│               │   ├── Course.java                  # Course entity & credit info
│               │   ├── Faculty.java                 # Faculty entity (extends User)
│               │   ├── Student.java                 # Student entity (extends User)
│               │   └── User.java                    # Abstract User base class
│               ├── repository/
│               │   └── FileManager.java             # File I/O persistence manager
│               └── View/
│                   ├── admin_dashboard.fxml         # Admin interface
│                   ├── faculty_dashboard.fxml       # Faculty interface
│                   ├── login.fxml                   # Login interface
│                   └── student_dashboard.fxml       # Student interface
├── .gitignore
├── README.md                   # Project documentation
└── University-portal.iml       # IntelliJ module descriptor
```

---

## 🛡️ Robustness & Validation Features
- **Duplicate Prevention:** Prevents registering existing usernames, student IDs, faculty IDs, or course codes.
- **Input Verification:** Real-time email regex validation, non-empty checks, and boundary validation for semesters ($1 \dots 12$) and marks ($0.0 \dots 100.0$).
- **Destructive Action Safeguards:** Confirmation dialogs before student, faculty, or course deletion.
- **Relational Integrity:** Deleting a course automatically unassigns it from faculty rosters and drops it from enrolled students' records.
- **Data Persistence:** Every CRUD operation synchronously writes back to local serialized data files, ensuring no data loss upon exit.
