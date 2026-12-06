# University Portal — Windows Desktop Packaging & Deployment Guide

## 1. Inspected Architecture & Storage Design

- **Frontend / Runtime:** JavaFX desktop application built cleanly with **JDK 26.0.2.1** and **OpenJFX 27** (`javafx.controls`, `javafx.fxml`, `javafx.graphics`, `javafx.base`, `javafx.swing`).
- **Backend / Persistence:** Uses local Java object serialization in [`FileManager.java`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/repository/FileManager.java) (`*.dat` files, `routines_files/`, `profile_images/`, `ticket_attachments/`, `theme_preferences.dat`). No local or remote Spring Boot server is bundled in this codebase.
- **Entry Points:**
  - [`Launcher.java`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/Launcher.java) — non-`Application` bootstrap entrypoint for `jpackage`.
  - [`Main.java`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/Main.java) — JavaFX `Application` lifecycle (`start`, `initializeDemoData`, `stop`).
  - [`StartupCoordinator.java`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/StartupCoordinator.java) — branded splash screen, background readiness validation, and clean transition to the Login screen.

---

## 2. Development vs. Production Configuration

Managed by [`AppConfig.java`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/config/AppConfig.java):

| Mode | Trigger | Data Directory | Notes |
| --- | --- | --- | --- |
| **Development** | Running from project root (`src/` exists) or `-Dportal.env=dev` | `data\` (relative to workspace) | Uses bundled [`portal-dev.properties`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/config/portal-dev.properties). |
| **Production (Installed EXE)** | Packaged app (`-Dportal.env=prod` / `jpackage.app-path` set) | `%LOCALAPPDATA%\UniversityPortal\data` | Never writes into read-only `Program Files`. Uses [`portal-prod.properties`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/config/portal-prod.properties). |

### IT Override File & Safe Defaults
- On first Production launch, the app creates a non-secret configuration file outside the installation directory:
  `%LOCALAPPDATA%\UniversityPortal\config\portal.properties`
- Administrators can edit `portal.data.dir=` (for a shared campus folder) or `portal.api.baseUrl=` (if connecting to a future HTTPS backend health endpoint) without rebuilding the installer.
- **Security:** Bundled `.properties` files and installer configs contain zero hardcoded `localhost` URLs, database passwords, or secrets.
- **Single-Instance Guard:** `AppConfig.acquireSingleInstanceLock()` holds an OS `FileLock` (`portal.lock`) during active runs and releases it cleanly on exit/shutdown to prevent concurrent corruption of serialized `.dat` files.

### Multi-User Centralized Deployment Guidance
Because `.dat` file serialization is local/single-writer, true real-time multi-user access across labs or remote campuses requires migrating persistence from `FileManager` `.dat` files to a central HTTPS Spring Boot REST/WebSocket backend backed by PostgreSQL (and pointing client installations at `portal.api.baseUrl=https://...`).

---

## 3. Application Branding & Icons

- Original **University Portal** geometric crest icons (dark navy, crisp white, cyan portal accent, gold crest detail) were generated at `16`, `24`, `32`, `48`, `64`, `128`, `256`, and `512` px without modifying or imitating the institution's internal UI logo (`diu_logo.png`).
- **Windows Multi-Resolution `.ico`:** [`university_portal.ico`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/packaging/icons/university_portal.ico) (embeds `16, 24, 32, 48, 64, 128, 256` px frames).
- **Master PNGs:** [`packaging/icons/`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/packaging/icons/)
- **Window / Dialog Icons:** [`AppBranding.java`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/controller/AppBranding.java) attaches bundled [`app_icon_*.png`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/src/com/diu/portal/View/) frames to the splash screen, login window, portal dashboards, and dialogs.

---

## 4. Reproducible Packaging Build

### Build Files
- Build pipeline script: [`build-windows-installer.ps1`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/packaging/build-windows-installer.ps1)
- Inno Setup 6 installer script: [`UniversityPortal.iss`](file:///C:/Users/Mahamudul%20Haque/IdeaProjects/University-portal/packaging/UniversityPortal.iss)

### Command to Rebuild from Project Root
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File packaging\build-windows-installer.ps1
```
What this script runs:
1. Compiles all sources into clean staging classes (synchronized to `out/`).
2. Copies runtime FXML, CSS, PNGs, properties, and `students_import.csv` (explicitly excluding `src\com\diu\Portal copy.zip`).
3. Builds `UniversityPortal.jar` with `Main-Class: com.diu.portal.Launcher` and bundles OpenJFX 27 JARs and native DLLs.
4. Builds a self-contained Windows app-image (`dist\app-image\University Portal\University Portal.exe`) using `jpackage` + `jlink` (`java.base,java.desktop,java.logging,java.naming,java.scripting,java.sql,java.xml,jdk.crypto.ec,jdk.jfr,jdk.unsupported,jdk.unsupported.desktop`).
5. Compiles `dist\UniversityPortal-Setup.exe` using Inno Setup 6 (`ISCC.exe`).

---

## 5. Installing and Launching on Windows

- **Generated Installer:** `C:\Users\Mahamudul Haque\IdeaProjects\University-portal\dist\UniversityPortal-Setup.exe`
- **Install Steps:**
  1. Double-click `UniversityPortal-Setup.exe`.
  2. Choose whether to create a Desktop shortcut (enabled by default) and Start Menu entry.
  3. Complete the wizard and select **Launch University Portal**, or open it later from the **Start Menu** (`University Portal`) or **Desktop** shortcut.
- **Uninstall:** Use **Windows Settings → Apps → Installed apps → University Portal → Uninstall** or the Start Menu **Uninstall University Portal** entry (`unins000.exe`).

> [!TIP]
> **Windows 11 Smart App Control & Code Signing Note:** Windows 11 machines with **Smart App Control** turned **On** (`VerifiedAndReputablePolicyState = 1`) block unsigned local `.exe` binaries. With Smart App Control disabled on this workstation (`0`), both `UniversityPortal-Setup.exe` and the installed `University Portal.exe` install, launch, and uninstall cleanly. For public distribution to Smart-App-Control-enabled PCs, Authenticode-sign both `.exe` binaries with a trusted certificate via Windows SDK `signtool.exe`:
> ```powershell
> signtool sign /fd SHA256 /tr http://timestamp.digicert.com /td SHA256 "dist\UniversityPortal-Setup.exe"
> ```
