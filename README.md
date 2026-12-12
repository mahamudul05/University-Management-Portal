<div align="center">

<a href="#overview">
  <img src="docs/assets/university-portal-banner.png" alt="University Portal — Daffodil International University" width="100%" />
</a>

<br />

<h3>Smart Academic Management System &bull; Object-Oriented Programming ERP</h3>

<p>
  A role-based <strong>JavaFX</strong> desktop portal unifying <strong>Administrator</strong>, <strong>Faculty</strong>, and <strong>Student</strong> workflows at <strong>Daffodil International University (DIU)</strong> &mdash; engineered around clean OOP design, automated semester routine distribution, CR-verified extra-class scheduling, Light/Dark theming, and standalone Windows installation.
</p>

<p>
  <a href="https://openjdk.org/"><img src="https://img.shields.io/badge/Java-JDK%2026%20%2F%20SDK%2027-007396?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java" /></a>
  <a href="https://openjfx.io/"><img src="https://img.shields.io/badge/JavaFX-27%20%2B%20FXML-4285F4?style=for-the-badge&logo=java&logoColor=white" alt="JavaFX 27" /></a>
  <a href="#architecture"><img src="https://img.shields.io/badge/Architecture-MVC%20Desktop-1E3A8A?style=for-the-badge" alt="MVC Desktop" /></a>
  <a href="#database"><img src="https://img.shields.io/badge/Persistence-Java%20Serialization%20%28.dat%29-0F766E?style=for-the-badge" alt="Serialization" /></a>
  <a href="BUILD_AND_INSTALL_GUIDE.md"><img src="https://img.shields.io/badge/Installer-jpackage%20%2B%20Inno%20Setup%206-15803D?style=for-the-badge" alt="Windows Installer" /></a>
  <a href="#license"><img src="https://img.shields.io/badge/License-Unspecified-64748B?style=for-the-badge" alt="License" /></a>
</p>

<p>
  <a href="#overview">Overview</a> &nbsp;&bull;&nbsp;
  <a href="#features">Portals &amp; Features</a> &nbsp;&bull;&nbsp;
  <a href="#tech-stack">Tech Stack</a> &nbsp;&bull;&nbsp;
  <a href="#oop">OOP Design</a> &nbsp;&bull;&nbsp;
  <a href="#architecture">Architecture</a> &nbsp;&bull;&nbsp;
  <a href="#database">Persistence</a> &nbsp;&bull;&nbsp;
  <a href="#gallery">Gallery</a> &nbsp;&bull;&nbsp;
  <a href="#setup">Setup</a> &nbsp;&bull;&nbsp;
  <a href="#team">Team</a>
</p>

</div>

<details>
<summary><strong>Table of Contents</strong> &mdash; Click to expand full navigation</summary>

1. [Project Overview](#overview)
2. [Key Features Across Three Portals](#features)
3. [Technology Stack](#tech-stack)
4. [Object-Oriented Programming Architecture](#oop)
5. [System Architecture & Workflows](#architecture)
6. [Project Directory Structure](#structure)
7. [Database & Persistence Design](#database)
8. [Screenshot Gallery & Visual Assets](#gallery)
9. [Installation & Setup Guide](#setup)
10. [User Guide](#user-guide)
11. [Team Members](#team)
12. [Future Improvements & Learning Outcomes](#future)
13. [License](#license)

</details>

---

<a id="overview"></a>

## 🎯 Project Overview

Academic administration across spreadsheets, manual class announcements, and disconnected messaging channels easily causes timetable overlaps, unconfirmed quiz rooms, and fragmented grading records. The **DIU University Portal** consolidates core university operations into a single modular JavaFX application backed by role-isolated authentication and persistent local serialization.

<table>
  <tr>
    <th align="left">Core Challenge Addressed</th>
    <th align="left">Implemented Solution</th>
  </tr>
  <tr>
    <td><strong>Role Isolation &amp; Credential Security</strong></td>
    <td>Separate Student, Faculty, and Admin portals secured by salted <code>SHA256$</code> password hashing (<code>SecureRandom</code> + <code>MessageDigest.isEqual</code>) and first-login student password setup.</td>
  </tr>
  <tr>
    <td><strong>Centralized Routine Management</strong></td>
    <td>One uploaded CSE semester master routine (<code>.xlsx</code>, <code>.xls</code>, <code>.pdf</code>, images, <code>.csv</code>) automatically generates draft batch, section, and faculty timetables for transactional review and publishing.</td>
  </tr>
  <tr>
    <td><strong>Smart Class vs. Extra Room Scheduling</strong></td>
    <td>Checks published routine slots before publishing Quizzes or Assignments; non-class dates automatically route private approval cards to the section's designated Class Representative (CR).</td>
  </tr>
  <tr>
    <td><strong>Consistent Assessment &amp; Support</strong></td>
    <td>Enforces the 93-mark assessment model and UGC grading scale alongside 1-on-1 Student&ndash;Faculty messaging, chronological notification inboxes, and Admin helpdesk tickets.</td>
  </tr>
</table>

---

<a id="features"></a>

## ✨ Key Features Across Three Portals

<table>
  <tr>
    <td width="33%" valign="top">
      <h4 align="center">🛡️ Admin Portal</h4>
      <ul>
        <li>System KPI dashboard &amp; directory overview</li>
        <li>Student, Faculty, Course &amp; Enrollment CRUD</li>
        <li>Bulk CSV student import (<code>students_import.csv</code>)</li>
        <li>Faculty course/section assignment &amp; phone edits</li>
        <li>Centralized Master Routine upload, review &amp; transactional publish</li>
        <li>Helpdesk Support Tickets dashboard &amp; replies</li>
      </ul>
    </td>
    <td width="33%" valign="top">
      <h4 align="center">👨‍🏫 Faculty Portal</h4>
      <ul>
        <li>Teaching KPIs &amp; assigned course rosters</li>
        <li>Profile photo upload/preview &amp; contact editor</li>
        <li>Per-section <strong>CR &amp; Co-CR designation</strong> with history log</li>
        <li>Weekly/monthly teaching timetable</li>
        <li><strong>Smart Schedule</strong> for Quizzes, Assignments &amp; notices</li>
        <li>Attendance marking, 93-mark grading &amp; 1-on-1 chat</li>
      </ul>
    </td>
    <td width="33%" valign="top">
      <h4 align="center">🎓 Student Portal</h4>
      <ul>
        <li>Credit-weighted CGPA &amp; course breakdown</li>
        <li>Profile picture upload &amp; protected academic fields</li>
        <li>Personalized section-locked Class Routine</li>
        <li>Course results &amp; attendance history tracking</li>
        <li>Detailed Notification Inbox &amp; private Faculty chat</li>
        <li>Interactive <strong>CR FOUND / NOT FOUND</strong> confirmation cards</li>
      </ul>
    </td>
  </tr>
</table>

### Platform-Wide Desktop Capabilities
- **Global Back Navigation ([`NavigationManager.java`](src/com/diu/portal/controller/NavigationManager.java)):** Browser-like top-left back arrow across all three portals using session-isolated `ArrayDeque` stacks (`Role:userId`), deduplicated reload guards, loop protection, and filter/search/pagination state restoration.
- **Light & Dark Themes ([`ThemeManager.java`](src/com/diu/portal/controller/ThemeManager.java), [`styles.css`](src/com/diu/portal/View/styles.css)):** Animated theme toggle styling dashboards, tables, forms, alerts, profiles, calendars, and messaging across portals, persisted per user in `theme_preferences.dat`.
- **Startup Readiness & Single-Instance Lock ([`StartupCoordinator.java`](src/com/diu/portal/StartupCoordinator.java), [`AppConfig.java`](src/com/diu/portal/config/AppConfig.java)):** Splash screen executing storage validation, optional API health probing, `FileLock` duplicate-instance prevention, and Dev vs. Production path routing before opening Login.

<details>
<summary><strong>Detailed Breakdown by Portal (Admin, Faculty, Student &amp; Grading Scale)</strong></summary>

#### Admin Portal ([`AdminController.java`](src/com/diu/portal/controller/AdminController.java))
| Module | Verified Functionality | Helpers / Views |
| --- | --- | --- |
| **Dashboard & Directory** | Live KPI counts (`Students`, `Faculty`, `Courses`, `Enrollments`), paginated overview, missing-email alert banner | `admin_dashboard.fxml` |
| **Student & Course CRUD** | Add/edit/delete students & courses, duplicate validation, cascade removal across enrollments/marks, CSV import | `FileManager.java` |
| **Faculty Profiles** | Update phone/office room, assign courses & per-course sections (`courseSectionAssignments`), upload faculty routines | `ProfileManagementHelper.java` |
| **Master Routine Engine** | Upload `.xlsx`, `.xls`, `.xml`, `.pdf`, images, `.csv`/`.txt`; batch/section/faculty grouping; conflict detection; draft vs. atomic publish | `MasterRoutinePanelHelper.java`, `MasterRoutineExtractor.java` |
| **Reports & Support** | Institutional reports, Notification center, Admin ticket triage (`Open`, `In Progress`, `Waiting for Response`, `Resolved`, `Closed`) | `SupportTicketPanelHelper.java` |

#### Faculty Portal ([`FacultyController.java`](src/com/diu/portal/controller/FacultyController.java))
| Module | Verified Functionality | Helpers / Views |
| --- | --- | --- |
| **Teaching & Profiles** | Assigned course rosters, student profile modal/panel, photo upload (`.jpg`/`.jpeg`/`.png`, max 5 MB), editable phone & notes | `faculty_dashboard.fxml`, `ProfileManagementHelper.java` |
| **CR & Co-CR Designation** | Designate 1 CR and 1 Co-CR per section with confirmation dialogs, UI badges, and audit history | `SectionDesignation.java` |
| **Smart Scheduling** | Regular class date -> instant `PUBLISHED` + student alerts; Non-class date -> `PENDING_ROOM_CONFIRMATION` sent privately to CR | `RoutinePanelHelper.java`, `AcademicSchedulingRequest.java` |
| **Grading & Attendance** | Quiz 1–3 (`15` avg), Assignment (`5`), Presentation (`8`), Midterm (`25`), Final (`40`); date-wise `SessionEntry` attendance | `ExamResult.java`, `Attendance.java` |
| **Messaging & Tickets** | Private 1-on-1 chat with edit audit history & unread badges, Notification Inbox, Support Ticket portal | `MessagingController.java`, `SupportTicketPanelHelper.java` |

#### Student Portal ([`StudentController.java`](src/com/diu/portal/controller/StudentController.java))
| Module | Verified Functionality | Helpers / Views |
| --- | --- | --- |
| **Personalized Routine** | Strictly displays active published slots matching the student's DB section/semester (`SecurityException` on cross-section access) | `RoutinePanelHelper.java`, `SectionRoutine.java` |
| **Results & Attendance** | Per-course component marks (`Total / 93`), credit-weighted CGPA, attendance rate (`Regular >= 75%`, `Warning >= 60%`, `Short Attendance`) | `student_dashboard.fxml`, `Student.java` |
| **Inbox & CR Workflow** | Notification modal viewer; CR-exclusive **FOUND / NOT FOUND** buttons on room requests; 1-on-1 Faculty messaging & Support Tickets | `NotificationDetailHelper.java`, `MessagingController.java` |

#### DIU / UGC Uniform Grading Scale (`ExamResult.java` & `Student.java`)
- **Total Evaluation Base:** `Quiz Average (15) + Assignment (5) + Presentation (8) + Midterm (25) + Final Exam (40) = 93.0 Marks` (finalized only once all 7 component scores exist).

| Percentage | Grade | Point | Remarks | Percentage | Grade | Point | Remarks |
| :---: | :---: | :---: | --- | :---: | :---: | :---: | --- |
| `>= 80.0` | `A+` | `4.00` | Outstanding | `55.0 – 59.99` | `B-` | `2.75` | Above Average |
| `75.0 – 79.99` | `A` | `3.75` | Excellent | `50.0 – 54.99` | `C+` | `2.50` | Average |
| `70.0 – 74.99` | `A-` | `3.50` | Very Good | `45.0 – 49.99` | `C` | `2.25` | Below Average |
| `65.0 – 69.99` | `B+` | `3.25` | Good | `40.0 – 44.99` | `D` | `2.00` | Pass |
| `60.0 – 64.99` | `B` | `3.00` | Satisfactory | `< 40.0` | `F` | `0.00` | Fail |

</details>

---

<a id="tech-stack"></a>

## 🛠️ Technology Stack

| Category | Technology | Verified Version / Asset | Purpose in Application |
| --- | --- | --- | --- |
| **Core Language** | Java | JDK `26.0.2.1` (IDE `.idea/misc.xml` SDK: `openjdk-27`) | OOP domain models, controllers, file persistence, validation, and build/icon tooling. |
| **UI & Styling** | JavaFX + FXML + CSS | OpenJFX `27` (`controls`, `fxml`, `graphics`, `base`, `swing`), [`styles.css`](src/com/diu/portal/View/styles.css) | Multi-portal desktop layouts, vector `SVGPath` icons, responsive tables, and Light/Dark themes. |
| **Persistence** | Java Serialization & CSV | `Serializable`, `data/*.dat`, `students_import.csv` | Synchronous local `.dat` object storage in `data/` (Dev) or `%LOCALAPPDATA%\UniversityPortal\data\` (Prod). |
| **Routine Extraction** | JDK XML/ZIP + Windows WinRT OCR | `javax.xml.parsers`, `Inflater`, PowerShell WinRT (`OcrEngine`, `PdfDocument`) | Parses `.xlsx`, `.xls`/XML, native `.pdf`, `.csv`/`.txt`, plus OS OCR fallback for images & scans. |
| **Security & Locking** | JCA Crypto & NIO `FileLock` | `SHA-256` + `SecureRandom`, `FileChannel.tryLock()` | Salted password verification and single-instance desktop locking (`portal.lock`). |
| **Build & Packaging** | IntelliJ Module + `jpackage` + Inno Setup | `University-portal.iml`, JDK `26` `jpackage`, Inno Setup `6.7.3` | Compiles sources, creates custom `jlink` image, and packages `UniversityPortal-Setup.exe`. |

> [!NOTE]
> No Maven/Gradle build file, Spring Boot server, or SQL RDBMS is present in this repository. All persistence and business validation run directly inside the JavaFX application and [`FileManager.java`](src/com/diu/portal/repository/FileManager.java).

---

<a id="oop"></a>

## 🧩 Object-Oriented Programming Architecture

Every fundamental OOP pillar is modeled and enforced directly in the project source code:

<table>
  <tr>
    <th align="left">OOP Concept</th>
    <th align="left">Verified Classes</th>
    <th align="left">How It Works in Code</th>
  </tr>
  <tr>
    <td><strong>Abstraction</strong></td>
    <td><a href="src/com/diu/portal/model/User.java"><code>User.java</code></a></td>
    <td><code>abstract class User</code> defines <code>getRole()</code> and <code>getDashboardInfo()</code>, decoupling login routing and history from concrete user subclasses.</td>
  </tr>
  <tr>
    <td><strong>Inheritance</strong></td>
    <td><a href="src/com/diu/portal/model/Student.java"><code>Student</code></a>, <a href="src/com/diu/portal/model/Faculty.java"><code>Faculty</code></a>, <a href="src/com/diu/portal/Main.java"><code>Main</code></a></td>
    <td><code>Student</code> and <code>Faculty</code> extend <code>User</code>; Admin is an anonymous <code>User</code> subclass (<code>Main$1</code>); <code>Main extends Application</code>.</td>
  </tr>
  <tr>
    <td><strong>Encapsulation</strong></td>
    <td>All 22 Models, <a href="src/com/diu/portal/model/ExamResult.java"><code>ExamResult</code></a>, <a href="src/com/diu/portal/controller/ThemeManager.java"><code>ThemeManager</code></a></td>
    <td>Private fields guarded by setters: <code>User.setPassword()</code> auto-hashes, <code>ExamResult.clamp()</code> bounds marks, singletons restrict direct instantiation.</td>
  </tr>
  <tr>
    <td><strong>Polymorphism (Override)</strong></td>
    <td><a href="src/com/diu/portal/controller/LoginController.java"><code>LoginController</code></a>, <code>Student</code>, <code>Faculty</code></td>
    <td>Login holds a <code>User</code> reference and dispatches overridden <code>getRole()</code>, <code>displayInfo()</code>, <code>matchesSearch()</code>, and <code>toString()</code> at runtime.</td>
  </tr>
  <tr>
    <td><strong>Method &amp; Constructor Overloading</strong></td>
    <td><a href="src/com/diu/portal/model/User.java"><code>User</code></a>, <a href="src/com/diu/portal/model/Student.java"><code>Student</code></a>, <a href="src/com/diu/portal/model/Course.java"><code>Course</code></a></td>
    <td>Overloaded <code>matchesSearch(...)</code>, <code>Student.calculateGPA(...)</code>, <code>ThemeManager.applyToScene(...)</code>, plus 3&ndash;5 chained constructors per model.</td>
  </tr>
  <tr>
    <td><strong>Interfaces &amp; Generics</strong></td>
    <td><a href="src/com/diu/portal/repository/FileManager.java"><code>FileManager</code></a>, <a href="src/com/diu/portal/controller/NavigationManager.java"><code>NavigationManager</code></a>, <a href="src/com/diu/portal/controller/UiComponentHelper.java"><code>UiComponentHelper</code></a></td>
    <td>22 models implement <code>Serializable</code>; generic methods enforce <code>&lt;T extends Serializable&gt;</code> &amp; <code>&lt;T extends Control&gt;</code>; callbacks use <code>Consumer</code> &amp; <code>Function</code>.</td>
  </tr>
  <tr>
    <td><strong>Composition &amp; Nested Classes</strong></td>
    <td><a href="src/com/diu/portal/model/Attendance.java"><code>Attendance</code></a>, <a href="src/com/diu/portal/model/SectionDesignation.java"><code>SectionDesignation</code></a></td>
    <td><code>Attendance.SessionEntry</code> and <code>SectionDesignation.HistoryEntry</code> encapsulate nested per-date and audit-log records inside parent entities.</td>
  </tr>
  <tr>
    <td><strong>Exception Handling</strong></td>
    <td><a href="src/com/diu/portal/repository/FileManager.java"><code>FileManager</code></a>, <a href="src/com/diu/portal/config/AppConfig.java"><code>AppConfig</code></a>, Controllers</td>
    <td>Handles checked <code>IOException</code>/<code>ClassNotFoundException</code>, throws <code>SecurityException</code>/<code>IllegalArgumentException</code> for RBAC &amp; conflicts, catches <code>OverlappingFileLockException</code>.</td>
  </tr>
  <tr>
    <td><strong>Collections Framework</strong></td>
    <td><code>NavigationManager</code>, Models, <code>FileManager</code></td>
    <td>Uses <code>ArrayList</code> for entity lists, <code>HashMap</code>/<code>LinkedHashMap</code> for marks &amp; preferences, <code>HashSet</code>/<code>LinkedHashSet</code> for sections, and <code>ArrayDeque</code> for Back stacks.</td>
  </tr>
</table>

<details>
<summary><strong>Inspect Verified OOP Code Snippets (Inheritance, Generic Persistence &amp; ArrayDeque Back Stack)</strong></summary>

```java
// 1. Abstract Base Class & Inheritance (src/com/diu/portal/model/User.java & Student.java)
public abstract class User implements Serializable {
    public abstract String getRole();
    public abstract String getDashboardInfo();

    public void setPassword(String password) {
        this.password = hashPassword(password); // Encapsulated salted SHA-256 hashing
    }
}

public class Student extends User {
    @Override public String getRole() { return "Student"; }
    public double calculateGPA() { ... }
    public double calculateGPA(List<String> courseIds) { ... } // Compile-time overloading
}

// 2. Bounded Generic Persistence (src/com/diu/portal/repository/FileManager.java)
private <T extends Serializable> void saveListStrict(List<T> list, String filePath) throws IOException {
    createDataDirectory();
    try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(dataPath(filePath)))) {
        oos.writeObject(list != null ? new ArrayList<>(list) : new ArrayList<>());
        DATA_VERSION.incrementAndGet();
    }
}

// 3. Isolated Per-Session Browser History Stack (src/com/diu/portal/controller/NavigationManager.java)
private static final class SessionHistory {
    final Deque<NavigationEntry> backStack = new ArrayDeque<>();
    NavigationEntry currentEntry;
    boolean restoring = false; // Re-entry guard prevents Back loops
}
```

</details>

---

<a id="architecture"></a>

## 🏗️ System Architecture & Workflows

### Layered MVC & Helper Interaction

```mermaid
flowchart TD
    Startup["Launcher -> Main -> StartupCoordinator"] --> Config["AppConfig (Dev/Prod Paths & FileLock)"]
    Startup --> LoginView["login.fxml + LoginController"]

    LoginView -->|Role Dispatch| AdminUI["AdminController (admin_dashboard.fxml)"]
    LoginView -->|Role Dispatch| FacultyUI["FacultyController (faculty_dashboard.fxml)"]
    LoginView -->|Role Dispatch| StudentUI["StudentController (student_dashboard.fxml)"]

    AdminUI --> SharedCtrl["NavigationManager + ThemeManager + AppBranding"]
    FacultyUI --> SharedCtrl
    StudentUI --> SharedCtrl

    AdminUI --> AdminHelpers["MasterRoutinePanelHelper + ProfileManagementHelper + SupportTicketPanelHelper"]
    FacultyUI --> FacHelpers["RoutinePanelHelper + MessagingController + ProfileManagementHelper + SupportTicketPanelHelper"]
    StudentUI --> StuHelpers["RoutinePanelHelper + MessagingController + NotificationDetailHelper + SupportTicketPanelHelper"]

    AdminHelpers --> Repo["FileManager (Synchronized Persistence & RBAC)"]
    FacHelpers --> Repo
    StuHelpers --> Repo
    AdminHelpers --> Extractors["MasterRoutineExtractor + RoutineFileParser"]
    Repo --> Models["22 Serializable Domain Models"]
    Repo --> Storage["Local .dat Storage + Uploaded Assets"]
```

### Smart Quiz & Assignment Scheduling Workflow (User Role Interaction)

```mermaid
sequenceDiagram
    actor Faculty
    participant FacUI as RoutinePanelHelper
    participant Repo as FileManager
    actor CR as Section CR
    actor Students as Enrolled Section Students

    Faculty->>FacUI: Schedule Quiz / Assignment (Course, Section, Date, Time)
    FacUI->>Repo: Check published RoutineClassSlot entries for date
    alt Selected date matches regular published class
        Repo-->>FacUI: Regular Class Confirmed (Room allocated)
        Repo->>Repo: Save AcademicAnnouncement + Quiz/Assignment (PUBLISHED)
        Repo-->>Students: Deliver detailed notifications to section Inbox
    else Not a regular class date
        Repo->>Repo: Hold item as PENDING_ROOM_CONFIRMATION
        Repo-->>CR: Send private interactive room request card (no student alert)
        CR->>Repo: Click FOUND or NOT FOUND
        alt CR confirms FOUND
            Repo->>Repo: Update status to ROOM_CONFIRMED -> PUBLISHED
            Repo-->>Faculty: Notify room confirmed & item published
            Repo-->>Students: Deliver complete notification to section Inbox
        else CR selects NOT FOUND
            Repo->>Repo: Update status to ROOM_UNAVAILABLE (keep unpublished)
            Repo-->>Faculty: Notify room unavailable to pick new date/time
        end
    end
```

---

<a id="structure"></a>

## 📁 Project Directory Structure

<table>
  <tr>
    <th align="left">Directory / File</th>
    <th align="left">Responsibility</th>
  </tr>
  <tr>
    <td><code>src/com/diu/portal/config/</code></td>
    <td>Environment resolution (<code>AppConfig</code>), external AppData overrides, OS <code>FileLock</code>, and Dev/Prod <code>.properties</code>.</td>
  </tr>
  <tr>
    <td><code>src/com/diu/portal/controller/</code></td>
    <td>Portal controllers, FXML handlers, <code>NavigationManager</code>, <code>ThemeManager</code>, <code>AppBranding</code>, and modular panel helpers.</td>
  </tr>
  <tr>
    <td><code>src/com/diu/portal/model/</code></td>
    <td>22 serializable domain entities covering users, assessments, centralized routines, messaging, notifications, and tickets.</td>
  </tr>
  <tr>
    <td><code>src/com/diu/portal/repository/</code></td>
    <td><code>FileManager</code> repository, <code>MasterRoutineExtractor</code>, <code>RoutineFileParser</code>, and seed CSV (<code>students_import.csv</code>).</td>
  </tr>
  <tr>
    <td><code>src/com/diu/portal/View/</code></td>
    <td>5 FXML layouts (<code>login</code>, <code>admin_dashboard</code>, <code>faculty_dashboard</code>, <code>student_dashboard</code>, <code>messaging_panel</code>), <code>styles.css</code>, and icons.</td>
  </tr>
  <tr>
    <td><code>packaging/</code> &amp; <code>dist/</code></td>
    <td>Multi-res icon assets, <code>build-windows-installer.ps1</code>, Inno Setup script (<code>UniversityPortal.iss</code>), and <code>UniversityPortal-Setup.exe</code>.</td>
  </tr>
  <tr>
    <td><code>docs/assets/</code></td>
    <td>Documentation hero banner visual asset referenced cleanly by this README.</td>
  </tr>
</table>

<details>
<summary><strong>Expand Full Source Tree</strong></summary>

```text
University-portal/
├── .idea/                                     # IntelliJ IDEA JDK (openjdk-27) & OpenJFX 27 library config
├── data/                                      # Dev-mode serialized persistence (.dat) & uploads
│   ├── routines_files/                        # Stored uploaded routine documents
│   └── *.dat / students_import.csv
├── dist/
│   ├── app-image/                             # Self-contained jpackage Windows image
│   └── UniversityPortal-Setup.exe             # Generated Inno Setup 6 Windows installer
├── docs/
│   └── assets/
│       └── university-portal-banner.png       # Custom hero banner for README
├── GitHub_Structure/                          # Clean structure-only copy (no source bodies)
├── out/                                       # Compiled classes & copied runtime resources
├── packaging/
│   ├── icons/                                 # university_portal.ico + 16..512px PNG assets
│   ├── build-windows-installer.ps1            # Reproducible Windows packaging pipeline
│   └── UniversityPortal.iss                   # Inno Setup 6 installer script
├── src/com/diu/portal/
│   ├── Launcher.java                          # Packaged non-Application desktop bootstrap
│   ├── Main.java                              # JavaFX Application lifecycle & seed initializer
│   ├── StartupCoordinator.java                # Splash UI & readiness orchestration
│   ├── config/                                # AppConfig, portal-dev.properties, portal-prod.properties
│   ├── controller/                            # 14 controllers, state managers & UI panel helpers
│   ├── model/                                 # 22 Serializable domain entity classes
│   ├── repository/                            # FileManager, MasterRoutineExtractor, RoutineFileParser
│   └── View/                                  # 5 FXML files, styles.css, diu_logo.png, app_icon_*.png
├── BUILD_AND_INSTALL_GUIDE.md
├── LOGIN_CREDENTIALS.md
├── README.md
└── University-portal.iml
```

</details>

---

<a id="database"></a>

## 🗄️ Database & Persistence Design

Persistence uses synchronized **Java Object Serialization** inside [`FileManager.java`](src/com/diu/portal/repository/FileManager.java), storing `.dat` files inside workspace `data/` during development or `%LOCALAPPDATA%\UniversityPortal\data\` when installed on Windows. Atomic `DATA_VERSION` counters preserve UI cache consistency, while transactional master routine publishing creates defensive byte snapshots before writing.

```mermaid
erDiagram
    USER ||--o| STUDENT : "extends"
    USER ||--o| FACULTY : "extends"
    USER ||--o{ MESSAGE : "sends_or_receives"
    USER ||--o{ STUDENT_NOTIFICATION : "receives"
    USER ||--o{ SUPPORT_TICKET : "submits"

    FACULTY ||--o{ COURSE : "teaches"
    STUDENT ||--o{ ENROLLMENT : "registers"
    COURSE ||--o{ ENROLLMENT : "has"
    STUDENT ||--o{ ATTENDANCE : "records"
    COURSE ||--o{ ATTENDANCE : "tracks"
    STUDENT ||--o{ EXAM_RESULT : "earns"
    COURSE ||--o{ EXAM_RESULT : "evaluates"
    COURSE ||--o{ QUIZ : "contains"
    COURSE ||--o{ ASSIGNMENT : "contains"
    COURSE ||--o{ PRESENTATION : "contains"

    MASTER_ROUTINE ||--o{ MASTER_ROUTINE_ENTRY : "extracts"
    MASTER_ROUTINE ||--o{ SECTION_ROUTINE : "generates"
    SECTION_ROUTINE ||--o{ ROUTINE_CLASS_SLOT : "publishes"
    FACULTY_ROUTINE ||--o{ ROUTINE_CLASS_SLOT : "contains"
    COURSE ||--o{ ROUTINE_CLASS_SLOT : "scheduled_in"

    FACULTY ||--o{ ACADEMIC_SCHEDULING_REQUEST : "creates"
    STUDENT ||--o{ SECTION_DESIGNATION : "designated_role"
    ACADEMIC_SCHEDULING_REQUEST ||--o| ACADEMIC_ANNOUNCEMENT : "publishes"
    ACADEMIC_ANNOUNCEMENT ||--o{ STUDENT_NOTIFICATION : "dispatches"

    SUPPORT_TICKET ||--o{ TICKET_REPLY : "contains"
```

<details>
<summary><strong>Serialized Entity Stores (23 .dat files &amp; Upload Subfolders)</strong></summary>

| Store / Directory | Stored Model / Purpose | Key Linkage Fields |
| --- | --- | --- |
| `users.dat`, `faculty.dat`, `students.dat` | `User` / `Faculty` / `Student` | `userId`, `facultyId`, `studentId`, `section`, `courseMarks` |
| `courses.dat`, `enrollments.dat` | `Course` &amp; `Enrollment` | `courseId`, `facultyUserId`, `studentUserId`, `courseSection` |
| `quizzes.dat`, `assignments.dat`, `presentations.dat`, `results.dat`, `attendance.dat` | Academic assessments, final results &amp; `SessionEntry` attendance | `studentUserId`, `courseId`, `schedulingRequestId`, component scores |
| `master_routines.dat`, `master_routine_entries.dat`, `section_routines.dat`, `routines.dat`, `routine_slots.dat` | Master timetable extraction, section drafts &amp; published class slots | `masterRoutineId`, `sectionRoutineId`, `routineId`, `courseId`, `dayOfWeek` |
| `section_designations.dat`, `scheduling_requests.dat`, `announcements.dat` | Section CR/Co-CR state, room confirmation lifecycle &amp; published events | `section`, `crStudentUserId`, `requestId`, `announcementId` |
| `messages.dat`, `notifications.dat` | Private chat, CR interactive cards &amp; user inbox alerts | `senderUserId`, `receiverUserId`, `recipientUserId`, `referenceId` |
| `support_tickets.dat`, `ticket_replies.dat`, `theme_preferences.dat` | Helpdesk conversations &amp; Light/Dark preferences | `ticketId`, `senderUserId`, `userId -> themeMode` |
| `routines_files/`, `profile_images/`, `ticket_attachments/` | Uploaded schedules, profile photos (`<= 5 MB`) &amp; attachments | Stored with prefixed IDs resolved dynamically via `AppConfig` |

</details>

---

<a id="gallery"></a>

## 🖼️ Screenshot Gallery & Visual Assets

### Verified Repository Visual Assets

<table>
  <tr>
    <td width="50%" align="center" valign="middle">
      <img src="src/com/diu/portal/View/diu_logo.png" alt="DIU Institutional Logo" width="170" />
      <br /><br />
      <strong>Institutional UI Logo</strong><br />
      <code>src/com/diu/portal/View/diu_logo.png</code>
    </td>
    <td width="50%" align="center" valign="middle">
      <img src="packaging/icons/university_portal_256.png" alt="University Portal App Crest" width="120" />
      <br /><br />
      <strong>Packaged Desktop Application Icon</strong><br />
      <code>packaging/icons/university_portal_256.png</code>
    </td>
  </tr>
</table>

### Runtime Interface Gallery (Ready for Screen Captures)
No captured UI screenshots currently exist inside the repository. Save captured PNGs under `docs/screenshots/` matching the target filenames below to populate the gallery automatically without modifying code:

<table>
  <tr>
    <td width="33%" align="center" valign="top">
      <strong>1. Login Interface</strong><br />
      <sub><code>login.fxml</code></sub><br /><br />
      <em>[Pending Capture: <code>docs/screenshots/login.png</code>]</em><br />
      <sub>Student/Faculty/Admin selector, salted password login &amp; theme toggle.</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>2. Admin Dashboard &amp; Master Routine</strong><br />
      <sub><code>admin_dashboard.fxml</code></sub><br /><br />
      <em>[Pending Capture: <code>docs/screenshots/admin-dashboard.png</code>]</em><br />
      <sub>Institutional KPIs, Student/Faculty CRUD &amp; section draft verification.</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>3. Faculty Dashboard &amp; Smart Schedule</strong><br />
      <sub><code>faculty_dashboard.fxml</code></sub><br /><br />
      <em>[Pending Capture: <code>docs/screenshots/faculty-dashboard.png</code>]</em><br />
      <sub>CR designation badges, routine check &amp; 93-mark assessment entry.</sub>
    </td>
  </tr>
  <tr>
    <td width="33%" align="center" valign="top">
      <strong>4. Student Dashboard &amp; Routine</strong><br />
      <sub><code>student_dashboard.fxml</code></sub><br /><br />
      <em>[Pending Capture: <code>docs/screenshots/student-dashboard.png</code>]</em><br />
      <sub>Section-locked timetable, CGPA card &amp; UGC breakdown table.</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>5. Messaging &amp; CR Verification Card</strong><br />
      <sub><code>messaging_panel.fxml</code></sub><br /><br />
      <em>[Pending Capture: <code>docs/screenshots/messaging-cr.png</code>]</em><br />
      <sub>1-on-1 Student&ndash;Faculty chat &amp; CR <code>FOUND / NOT FOUND</code> actions.</sub>
    </td>
    <td width="33%" align="center" valign="top">
      <strong>6. Dark Mode &amp; Support Tickets</strong><br />
      <sub><code>styles.css</code> &bull; <code>SupportTicketPanelHelper</code></sub><br /><br />
      <em>[Pending Capture: <code>docs/screenshots/dark-mode-tickets.png</code>]</em><br />
      <sub>Application-wide dark theme &amp; Student/Faculty/Admin ticket workflow.</sub>
    </td>
  </tr>
</table>

---

<a id="setup"></a>

## 🚀 Installation & Setup Guide

### Prerequisites
- **JDK:** Java 26 (`26.0.2.1` verified on PATH) or JDK matching `.idea/misc.xml` (`openjdk-27`).
- **JavaFX SDK:** OpenJFX `27` (`D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib` configured in `.idea/libraries/lib.xml`).
- **Database:** None &mdash; first run from project root automatically seeds `data/` (`1` Admin, `4` Faculty, `5` Courses, and `50` students imported from `students_import.csv`).

### 1. Run in IntelliJ IDEA
1. Open `c:\Users\Mahamudul Haque\IdeaProjects\University-portal`.
2. Confirm **File &rarr; Project Structure &rarr; Project** has a compatible JDK selected and **Libraries** (`lib` / `javafx.fxml`) point to your OpenJFX `lib` folder.
3. Add VM options to the `com.diu.portal.Main` run configuration and keep the working directory at the project root:
   ```text
   --module-path "D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml
   ```

### 2. Compile & Run from PowerShell (Project Root)
> [!IMPORTANT]
> Run from the project root directory so `FileManager` resolves the workspace `data/` folder.

```powershell
cd "c:\Users\Mahamudul Haque\IdeaProjects\University-portal"

# 1. Stage runtime FXML, CSS, icons, properties & seed CSV into out/
New-Item -ItemType Directory -Force -Path "out\com\diu\portal\View", "out\com\diu\portal\config", "out\com\diu\portal\repository" | Out-Null
Copy-Item -Path "src\com\diu\portal\View\*" -Destination "out\com\diu\portal\View\" -Force
Copy-Item -Path "src\com\diu\portal\config\*.properties" -Destination "out\com\diu\portal\config\" -Force
Copy-Item -Path "src\com\diu\portal\repository\students_import.csv" -Destination "out\com\diu\portal\repository\" -Force

# 2. Compile all Java sources cleanly
$fx = "D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib"
Get-ChildItem -Path src -Filter "*.java" -Recurse | ForEach-Object { '"' + $_.FullName.Replace('\', '/') + '"' } | Set-Content -Path sources.txt -Encoding ASCII
javac -encoding UTF-8 --module-path $fx --add-modules javafx.controls,javafx.fxml -d out "@sources.txt"
Remove-Item sources.txt -Force

# 3. Launch application
java -cp out --module-path $fx --add-modules javafx.controls,javafx.fxml com.diu.portal.Main
```

### 3. Build & Install Standalone Windows App (`UniversityPortal-Setup.exe`)
With Inno Setup 6 (`ISCC.exe`), JDK 26 (`jpackage`), and OpenJFX 27 installed:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File packaging\build-windows-installer.ps1
```
Run [`dist/UniversityPortal-Setup.exe`](dist/UniversityPortal-Setup.exe) to install with desktop/Start Menu shortcuts and clean `%LOCALAPPDATA%\UniversityPortal\` isolation. See [`BUILD_AND_INSTALL_GUIDE.md`](BUILD_AND_INSTALL_GUIDE.md) for packaging and code-signing notes.

### Demo Login Quick Reference
Full verified accounts are listed in [`LOGIN_CREDENTIALS.md`](LOGIN_CREDENTIALS.md):

| Portal | Identifier | Initial Password | First-Login Behavior |
| --- | --- | --- | --- |
| **Admin** | `admin` | `admin123` | Direct entry to Admin Portal |
| **Faculty** | `faculty1` .. `faculty4` | `faculty123` | Direct entry to assigned course portal |
| **Student** | `<StudentID>@diu.edu.bd` *(e.g. `252-15-857@diu.edu.bd`)* | `<StudentID>` *(e.g. `252-15-857`)* | Prompts for personal password (`>= 6` chars) |

---

<a id="user-guide"></a>

## 📖 User Guide

<table>
  <tr>
    <td width="33%" valign="top">
      <h4>🛡️ Administrator Guide</h4>
      <ol>
        <li>Sign in under the <strong>Admin</strong> tab.</li>
        <li>Manage records under <strong>Students</strong>, <strong>Faculty</strong>, <strong>Courses</strong>, and <strong>Enrollments</strong>.</li>
        <li>Open a faculty profile to assign courses/sections and upload routines.</li>
        <li>Use <strong>Master Routine</strong> to parse a department file, resolve warnings, and click <strong>Publish All Verified Routines</strong>.</li>
        <li>Reply and change status inside <strong>Support Tickets</strong>.</li>
      </ol>
    </td>
    <td width="33%" valign="top">
      <h4>👨‍🏫 Faculty Guide</h4>
      <ol>
        <li>Sign in under the <strong>Faculty</strong> tab.</li>
        <li>Update photo/phone in <strong>My Profile</strong> and assign <strong>CR / Co-CR</strong> in <strong>Enrolled Students</strong>.</li>
        <li>Schedule events in <strong>Smart Schedule</strong> (regular classes publish directly; off-dates alert the CR).</li>
        <li>Track <strong>Attendance</strong> and submit marks in <strong>Enter Marks</strong>.</li>
        <li>Chat via <strong>Messages</strong> or log help issues via <strong>Support Ticket</strong>.</li>
      </ol>
    </td>
    <td width="33%" valign="top">
      <h4>🎓 Student &amp; CR Guide</h4>
      <ol>
        <li>Sign in under the <strong>Student</strong> tab using email + Student ID and set a personal password.</li>
        <li>Check your section-specific <strong>Class Routine</strong>, <strong>My Results</strong>, <strong>GPA</strong>, and <strong>Attendance</strong>.</li>
        <li>Click top-bar <strong>Notifications</strong> to inspect Quiz/Assignment details.</li>
        <li><em>CRs only:</em> Confirm or reject extra room requests in <strong>Messages</strong> (<strong>FOUND / NOT FOUND</strong>).</li>
        <li>Submit inquiries in <strong>Support Ticket</strong>.</li>
      </ol>
    </td>
  </tr>
</table>

---

<a id="team"></a>

## 👥 Team Members & Individual Contributions

<table>
  <thead>
    <tr>
      <th align="left">Team Member</th>
      <th align="left">Role</th>
      <th align="left">Assigned Module</th>
      <th align="center">Java Files</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Mahamudul Haque</strong></td>
      <td><img src="https://img.shields.io/badge/%E2%98%85%20Team%20Leader-D97706?style=flat-square" alt="Team Leader" /></td>
      <td>Authentication &amp; Profile Management</td>
      <td align="center"><img src="https://img.shields.io/badge/7%20Java%20Files-1E3A8A?style=flat-square" alt="7 Java Files" /></td>
    </tr>
    <tr>
      <td><strong>Shohanur Rahman Shourav</strong></td>
      <td><img src="https://img.shields.io/badge/Team%20Member-475569?style=flat-square" alt="Team Member" /></td>
      <td>Academic Management</td>
      <td align="center"><img src="https://img.shields.io/badge/8%20Java%20Files-0F766E?style=flat-square" alt="8 Java Files" /></td>
    </tr>
    <tr>
      <td><strong>Jakirul Islam</strong></td>
      <td><img src="https://img.shields.io/badge/Team%20Member-475569?style=flat-square" alt="Team Member" /></td>
      <td>Routine Management</td>
      <td align="center"><img src="https://img.shields.io/badge/7%20Java%20Files-1E3A8A?style=flat-square" alt="7 Java Files" /></td>
    </tr>
    <tr>
      <td><strong>Fatima Ishrat Orony</strong></td>
      <td><img src="https://img.shields.io/badge/Team%20Member-475569?style=flat-square" alt="Team Member" /></td>
      <td>Messaging, Notification &amp; Support</td>
      <td align="center"><img src="https://img.shields.io/badge/7%20Java%20Files-1E3A8A?style=flat-square" alt="7 Java Files" /></td>
    </tr>
    <tr>
      <td><strong>Anika Tahsen Urbe</strong></td>
      <td><img src="https://img.shields.io/badge/Team%20Member-475569?style=flat-square" alt="Team Member" /></td>
      <td>Admin &amp; Common UI Helpers</td>
      <td align="center"><img src="https://img.shields.io/badge/7%20Java%20Files-1E3A8A?style=flat-square" alt="7 Java Files" /></td>
    </tr>
  </tbody>
</table>

<details>
<summary><strong>Mahamudul Haque &mdash; Authentication &amp; Profile Management (7 Java Files)</strong></summary>

| # | Java File | Package | Source Path |
| :---: | --- | --- | --- |
| 1 | `User.java` | `model` | [`src/com/diu/portal/model/User.java`](src/com/diu/portal/model/User.java) |
| 2 | `Student.java` | `model` | [`src/com/diu/portal/model/Student.java`](src/com/diu/portal/model/Student.java) |
| 3 | `Faculty.java` | `model` | [`src/com/diu/portal/model/Faculty.java`](src/com/diu/portal/model/Faculty.java) |
| 4 | `LoginController.java` | `controller` | [`src/com/diu/portal/controller/LoginController.java`](src/com/diu/portal/controller/LoginController.java) |
| 5 | `StudentController.java` | `controller` | [`src/com/diu/portal/controller/StudentController.java`](src/com/diu/portal/controller/StudentController.java) |
| 6 | `FacultyController.java` | `controller` | [`src/com/diu/portal/controller/FacultyController.java`](src/com/diu/portal/controller/FacultyController.java) |
| 7 | `ProfileManagementHelper.java` | `controller` | [`src/com/diu/portal/controller/ProfileManagementHelper.java`](src/com/diu/portal/controller/ProfileManagementHelper.java) |

</details>

<details>
<summary><strong>Shohanur Rahman Shourav &mdash; Academic Management (8 Java Files)</strong></summary>

| # | Java File | Package | Source Path |
| :---: | --- | --- | --- |
| 1 | `AcademicAnnouncement.java` | `model` | [`src/com/diu/portal/model/AcademicAnnouncement.java`](src/com/diu/portal/model/AcademicAnnouncement.java) |
| 2 | `Assignment.java` | `model` | [`src/com/diu/portal/model/Assignment.java`](src/com/diu/portal/model/Assignment.java) |
| 3 | `Attendance.java` | `model` | [`src/com/diu/portal/model/Attendance.java`](src/com/diu/portal/model/Attendance.java) |
| 4 | `Course.java` | `model` | [`src/com/diu/portal/model/Course.java`](src/com/diu/portal/model/Course.java) |
| 5 | `Enrollment.java` | `model` | [`src/com/diu/portal/model/Enrollment.java`](src/com/diu/portal/model/Enrollment.java) |
| 6 | `ExamResult.java` | `model` | [`src/com/diu/portal/model/ExamResult.java`](src/com/diu/portal/model/ExamResult.java) |
| 7 | `Presentation.java` | `model` | [`src/com/diu/portal/model/Presentation.java`](src/com/diu/portal/model/Presentation.java) |
| 8 | `Quiz.java` | `model` | [`src/com/diu/portal/model/Quiz.java`](src/com/diu/portal/model/Quiz.java) |

</details>

<details>
<summary><strong>Jakirul Islam &mdash; Routine Management (7 Java Files)</strong></summary>

| # | Java File | Package | Source Path |
| :---: | --- | --- | --- |
| 1 | `AcademicSchedulingRequest.java` | `model` | [`src/com/diu/portal/model/AcademicSchedulingRequest.java`](src/com/diu/portal/model/AcademicSchedulingRequest.java) |
| 2 | `FacultyRoutine.java` | `model` | [`src/com/diu/portal/model/FacultyRoutine.java`](src/com/diu/portal/model/FacultyRoutine.java) |
| 3 | `MasterRoutine.java` | `model` | [`src/com/diu/portal/model/MasterRoutine.java`](src/com/diu/portal/model/MasterRoutine.java) |
| 4 | `MasterRoutineEntry.java` | `model` | [`src/com/diu/portal/model/MasterRoutineEntry.java`](src/com/diu/portal/model/MasterRoutineEntry.java) |
| 5 | `RoutineClassSlot.java` | `model` | [`src/com/diu/portal/model/RoutineClassSlot.java`](src/com/diu/portal/model/RoutineClassSlot.java) |
| 6 | `SectionDesignation.java` | `model` | [`src/com/diu/portal/model/SectionDesignation.java`](src/com/diu/portal/model/SectionDesignation.java) |
| 7 | `SectionRoutine.java` | `model` | [`src/com/diu/portal/model/SectionRoutine.java`](src/com/diu/portal/model/SectionRoutine.java) |

</details>

<details>
<summary><strong>Fatima Ishrat Orony &mdash; Messaging, Notification &amp; Support (7 Java Files)</strong></summary>

| # | Java File | Package | Source Path |
| :---: | --- | --- | --- |
| 1 | `Message.java` | `model` | [`src/com/diu/portal/model/Message.java`](src/com/diu/portal/model/Message.java) |
| 2 | `StudentNotification.java` | `model` | [`src/com/diu/portal/model/StudentNotification.java`](src/com/diu/portal/model/StudentNotification.java) |
| 3 | `SupportTicket.java` | `model` | [`src/com/diu/portal/model/SupportTicket.java`](src/com/diu/portal/model/SupportTicket.java) |
| 4 | `TicketReply.java` | `model` | [`src/com/diu/portal/model/TicketReply.java`](src/com/diu/portal/model/TicketReply.java) |
| 5 | `MessagingController.java` | `controller` | [`src/com/diu/portal/controller/MessagingController.java`](src/com/diu/portal/controller/MessagingController.java) |
| 6 | `NotificationDetailHelper.java` | `controller` | [`src/com/diu/portal/controller/NotificationDetailHelper.java`](src/com/diu/portal/controller/NotificationDetailHelper.java) |
| 7 | `SupportTicketPanelHelper.java` | `controller` | [`src/com/diu/portal/controller/SupportTicketPanelHelper.java`](src/com/diu/portal/controller/SupportTicketPanelHelper.java) |

</details>

<details>
<summary><strong>Anika Tahsen Urbe &mdash; Admin &amp; Common UI Helpers (7 Java Files)</strong></summary>

| # | Java File | Package | Source Path |
| :---: | --- | --- | --- |
| 1 | `AdminController.java` | `controller` | [`src/com/diu/portal/controller/AdminController.java`](src/com/diu/portal/controller/AdminController.java) |
| 2 | `AppBranding.java` | `controller` | [`src/com/diu/portal/controller/AppBranding.java`](src/com/diu/portal/controller/AppBranding.java) |
| 3 | `NavigationManager.java` | `controller` | [`src/com/diu/portal/controller/NavigationManager.java`](src/com/diu/portal/controller/NavigationManager.java) |
| 4 | `ThemeManager.java` | `controller` | [`src/com/diu/portal/controller/ThemeManager.java`](src/com/diu/portal/controller/ThemeManager.java) |
| 5 | `UiComponentHelper.java` | `controller` | [`src/com/diu/portal/controller/UiComponentHelper.java`](src/com/diu/portal/controller/UiComponentHelper.java) |
| 6 | `MasterRoutinePanelHelper.java` | `controller` | [`src/com/diu/portal/controller/MasterRoutinePanelHelper.java`](src/com/diu/portal/controller/MasterRoutinePanelHelper.java) |
| 7 | `RoutinePanelHelper.java` | `controller` | [`src/com/diu/portal/controller/RoutinePanelHelper.java`](src/com/diu/portal/controller/RoutinePanelHelper.java) |

</details>

> **Total Team Members:** 5 &nbsp;&bull;&nbsp; **Total Assigned Java Files:** 36
>
> The University Portal project was divided into five functional modules to support structured module ownership and collaborative software development.

---

<a id="future"></a>

## 🔮 Future Improvements & Academic Outcomes

<table>
  <tr>
    <th width="50%" align="left">🚀 Planned Future Enhancements</th>
    <th width="50%" align="left">📚 Learning Outcomes Demonstrated</th>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li>Migrate local <code>.dat</code> serialization to a Spring Boot REST/WebSocket + PostgreSQL backend using the existing <code>portal.api.baseUrl</code> hook in <code>AppConfig</code>.</li>
        <li>Bundle Apache POI &amp; PDFBox for cross-platform Excel/PDF parsing beyond Windows WinRT OCR.</li>
        <li>Sign <code>University Portal.exe</code> and <code>UniversityPortal-Setup.exe</code> with an Authenticode certificate for Windows 11 Smart App Control.</li>
        <li>Integrate JUnit 5 test automation under Maven or Gradle.</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li>Applied abstraction, inheritance, method overriding/overloading, bounded generics, and interface serialization across a multi-package Java application.</li>
        <li>Engineered stateful JavaFX desktop UIs featuring CSS Dark/Light themes, <code>ArrayDeque</code> history navigation, and background task readiness checks.</li>
        <li>Implemented salted SHA-256 verification, snapshot transactional rollbacks, OS <code>FileLock</code> guards, and native <code>jpackage</code>/Inno Setup distribution.</li>
      </ul>
    </td>
  </tr>
</table>

---

<a id="license"></a>

## 📄 License

No `LICENSE` file exists in this repository, and **no license has been specified**. All project rights remain with the authors unless a license is added explicitly.
