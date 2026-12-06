# DIU University Management System — Running Guide & Login Credentials

This document describes the verified project configuration, exact terminal commands to compile and run the application, troubleshooting steps, and database-verified login credentials for every portal role.

---

## 1. Project Build & Runtime Configuration

Inspected directly from the project files (`University-portal.iml`, `.idea/misc.xml`, `.idea/modules.xml`, `.idea/libraries/lib.xml`, `.idea/libraries/javafx_fxml.xml`):

- **Build System:** Plain IntelliJ IDEA Java Module (`.iml` + `javac` — **no** `pom.xml` / Maven, **no** `build.gradle` / Gradle, **no** `build.xml` / Ant).
- **Project Root Directory:** `c:\Users\Mahamudul Haque\IdeaProjects\University-portal`
- **Source Root:** `src` (`com.diu.portal.Main`)
- **Compiled Output Directory:** `out`
- **Configured JDK on PATH:** Java 26 (`javac 26.0.2.1` / `java version "26.0.2.1"`, IntelliJ project SDK entry: `openjdk-27`)
- **Configured JavaFX SDK Path:** `D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib`
- **Persistence Directory:** Relative `data/` folder inside the project root (`users.dat`, `faculty.dat`, `students.dat`, `courses.dat`, `enrollments.dat`, `attendance.dat`, `messages.dat`, `students_import.csv`).

> [!IMPORTANT]
> Always open your terminal **inside the project root directory** (`c:\Users\Mahamudul Haque\IdeaProjects\University-portal`). `FileManager` resolves `data/` relative to the current working directory; launching from another folder will miss your existing `.dat` database.

---

## 2. How to Compile and Run the Application

### Required Setup (First Time or After Code/FXML/CSS Changes)

Open **PowerShell** and change directory to the project root:

```powershell
cd "c:\Users\Mahamudul Haque\IdeaProjects\University-portal"
```

Create the output asset folders, copy FXML/CSS/image/CSV resources to `out/`, and compile all Java source files:

```powershell
New-Item -ItemType Directory -Force -Path "out\com\diu\portal\View", "out\com\diu\portal\repository" | Out-Null
Copy-Item -Path "src\com\diu\portal\View\*" -Destination "out\com\diu\portal\View\" -Force
Copy-Item -Path "src\com\diu\portal\repository\students_import.csv" -Destination "out\com\diu\portal\repository\" -Force

javac -d out --module-path "D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml src\com\diu\portal\*.java src\com\diu\portal\model\*.java src\com\diu\portal\repository\*.java src\com\diu\portal\controller\*.java
```

### Exact Command to Start the Application

Once compiled (or whenever you want to **run the app again after closing it**, provided you have not edited `.java`/`.fxml`/`.css` source files):

```powershell
cd "c:\Users\Mahamudul Haque\IdeaProjects\University-portal"
java -cp out --module-path "D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml com.diu.portal.Main
```

*(Note: Using Windows Command Prompt `cmd.exe`? Replace `Copy-Item` / `New-Item` with `mkdir out\com\diu\portal\View out\com\diu\portal\repository` and `xcopy /Y /I src\com\diu\portal\View\* out\com\diu\portal\View\`; the `javac` and `java` commands are identical once inside `c:\Users\Mahamudul Haque\IdeaProjects\University-portal`.)*

### Alternative: Run from IntelliJ IDEA
1. Ensure Project SDK (`File -> Project Structure -> Project -> SDK`) and Libraries (`lib` pointing to `D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib`) are configured.
2. Add Run Configuration VM options if prompted:
   ```text
   --module-path "D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml
   ```
3. Run `com.diu.portal.Main`.

---

## 3. Resolving Common Startup Errors

| Error / Symptom | Root Cause | Resolution |
|---|---|---|
| `Error: JavaFX runtime components are missing, and are required to run this application` | JavaFX SDK modules were omitted on `java` command line. | Include `--module-path "D:\Chrome Downloads\openjfx-27_windows-x64_bin-sdk\javafx-sdk-27\lib" --add-modules javafx.controls,javafx.fxml`. |
| `NullPointerException: Location is required` or missing stylesheet/logo | FXML, CSS, PNG, or CSV resources were not copied into `out/`. | Run the `Copy-Item` commands above before running `java` (or use `Build -> Rebuild Project` in IntelliJ). |
| `Error: Could not find or load main class com.diu.portal.Main` | Wrong working directory, missing `-cp out`, or uncompiled sources. | `cd "c:\Users\Mahamudul Haque\IdeaProjects\University-portal"`, run `javac` above, then run `java -cp out ...`. |
| Missing/empty students, courses, or messages | Started `java` from outside the project root directory. | Always `cd` into `c:\Users\Mahamudul Haque\IdeaProjects\University-portal` so `data/` loads `users.dat`, `faculty.dat`, `students.dat`, etc. |
| `"Invalid Student Email or Student ID/password"` on Student login | Wrong portal tab selected, bare Student ID typed in the Email field, or student already changed their password on first login. | Select the **Student** portal tab, enter the full registered email (`<StudentID>@diu.edu.bd`), and use Student ID (first login) or the updated personal password. |

---

## 4. Database-Verified Login Credentials

All accounts below were verified directly against the persistent serialized database (`data/users.dat`, `data/faculty.dat`, `data/students.dat`, `data/courses.dat`) via `FileManager.authenticateAdminByUsername`, `FileManager.authenticateFacultyByUsername`, and `FileManager.authenticateStudentByEmail`.

### A. Admin Portal Credentials

Sign in using the **Admin** tab on the login window (`Username` + `Password`):

| User ID | Name | Username | Password | Email (Reference) | User Role | Login Portal |
|---|---|---|---|---|---|---|
| `U001` | System Administrator | `admin` | `admin123` | `admin@diu.edu` | Admin | **Admin Portal** |

---

### B. Faculty Portal Credentials (All 4 Database Accounts)

Sign in using the **Faculty** tab on the login window (`Username` + `Password`). Stored passwords use salted SHA-256 hashing (`SHA256$...`):

| User ID | Faculty ID | Name | Department | Username | Password | Assigned Course(s) | User Role | Login Portal |
|---|---|---|---|---|---|---|---|---|
| `UFAC-001` | `FAC001` | Md. Mezbual Islam Zion | CSE | `faculty1` | `faculty123` | `CSE221 [69_N]` | Faculty | **Faculty Portal** |
| `UFAC-002` | `FAC002` | Shahriar Sarkar | CSE | `faculty2` | `faculty123` | `CSE222 [69_N1]` | Faculty | **Faculty Portal** |
| `UFAC-003` | `FAC003` | Mohammad Al Rasel | CSE | `faculty3` | `faculty123` | `CSE216 [69_N1]`, `CSE215 [69_N]` | Faculty | **Faculty Portal** |
| `UFAC-004` | `FAC004` | Nazia Nuzhat | GED | `faculty4` | `faculty123` | `AOL101 [69_N]` | Faculty | **Faculty Portal** |

---

### C. Student Portal Credentials (50/50 Verified Accounts)

Sign in using the **Student** tab on the login window (`Student Email` + `Student ID`).

- **Login Rule:**
  - **Username field (`Student Email`):** Registered institutional email (`<StudentID>@diu.edu.bd`, case-insensitive).
  - **Password field (`Student ID`):** The student's Student ID (`252-15-XXX`), verified against their salted SHA-256 password hash (`SHA256$...`).
- **First-Login Password Setup (`mustChangePassword = true`):** All 50 imported section `69_N` students are currently verified with their initial `Student ID` password. Upon first sign-in, `LoginController` displays **"First-Login Security Setup"** prompting for a new personal password (at least 6 characters and different from the Student ID). After setting a personal password, subsequent logins for that student use their new password.

#### Verified Student Test Accounts

| User ID | Name | Student Email (Username) | Password (Student ID) | Section | User Role | Login Portal |
|---|---|---|---|---|---|---|
| `USTU-252-15-006` | Md. Afridi Hasan | `252-15-006@diu.edu.bd` | `252-15-006` | `69_N` | Student | **Student Portal** |
| `USTU-252-15-024` | Md. Ahanaf Ahamed | `252-15-024@diu.edu.bd` | `252-15-024` | `69_N` | Student | **Student Portal** |
| `USTU-252-15-047` | Md. Shimun Hasan Shawon | `252-15-047@diu.edu.bd` | `252-15-047` | `69_N` | Student | **Student Portal** |
| `USTU-252-15-063` | Sadman Sanjid Mahi | `252-15-063@diu.edu.bd` | `252-15-063` | `69_N` | Student | **Student Portal** |
| `USTU-252-15-106` | Shejan Mahmud Kowshik | `252-15-106@diu.edu.bd` | `252-15-106` | `69_N` | Student | **Student Portal** |
| `USTU-252-15-857` | Mahamudul Haque | `252-15-857@diu.edu.bd` | `252-15-857` | `69_N` | Student | **Student Portal** |
| `USTU-252-15-954` | Mohammad Al- Saba | `252-15-954@diu.edu.bd` | `252-15-954` | `69_N` | Student | **Student Portal** |

> [!NOTE]
> Every one of the **50** students listed in `src/com/diu/portal/repository/students_import.csv` (and persisted in `data/students.dat`) follows the same verified `<StudentID>@diu.edu.bd` / `<StudentID>` initial login convention and is enrolled in all 5 courses (`CSE221`, `CSE222`, `CSE216`, `CSE215`, `AOL101`).
