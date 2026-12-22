# SmartAttend — Smart University Attendance Management System

<p align="center">

**Secure Attendance. Accurate Records. Smarter Management.**

An intelligent, modern Android attendance management platform designed to simplify university attendance, academic administration, and campus management.

</p>

---

## About the Project

SmartAttend is a modular Android application built to modernize university attendance management.

The application provides dedicated experiences for three main user roles:

- **Students** — scan attendance QR codes, track attendance records, view courses and monitor academic activity.
- **Lecturers** — create attendance sessions, generate QR codes, monitor attendance and export reports.
- **Administrators** — manage students, lecturers, departments, courses, academic structures and institutional analytics.

The project uses a modular architecture designed to support future integration with a FastAPI and PostgreSQL backend.

**Project status:** Active development. Several modules currently use mock data and prototype implementations.

---

## Key Features

### 1. Authentication and User Management
- Login and logout.
- Remember Me.
- Password reset screens.
- Role-based navigation.
- Student, lecturer and administrator experiences.

### 2. Student Module
- Student dashboard.
- QR code attendance scanning.
- Location-based attendance verification prototype.
- Attendance history.
- Attendance statistics.
- Course management and details.
- Digital student identification.
- Academic timetable.
- Achievement badges.

### 3. Lecturer Module
- Lecturer dashboard.
- Assigned courses.
- Student enrollment lists.
- Attendance session creation.
- Dynamic QR code generation.
- Attendance monitoring.
- Attendance correction requests.
- PDF and CSV report export.

### 4. Administrator Module
- Institutional analytics dashboard.
- Student management.
- Lecturer management.
- Department management.
- Course management.
- Semester management.
- Attendance audit records.
- Attendance correction approvals.
- Role permissions.

### 5. Smart Campus and Enterprise Features
- Multiple university support prototype.
- Campus and classroom management.
- NFC attendance prototype.
- Digital student identification.
- Academic calendar.
- Audit logs.
- Subscription usage interface.
- Integration interface prototypes for LMS, SIS and SSO.

### 6. Attendance Intelligence and AI
- Attendance trend analysis.
- Student attendance risk prediction prototype.
- Suspicious attendance pattern detection.
- AI-generated attendance summaries prototype.
- AI Campus Assistant prototype.

**Note:** AI responses currently use a placeholder repository with sample data. Live Gemini AI integration is not yet enabled.

### 7. Shared Features
- Notifications.
- Light and dark themes.
- System theme support.
- Language settings.
- Biometric app lock.
- Privacy settings.
- Adaptive phone and tablet layouts.

---

## Technology Stack

| Technology | Purpose |
|---|---|
| Kotlin | Android development |
| Jetpack Compose | Modern UI |
| Material 3 | Design system |
| MVVM | Presentation architecture |
| Repository Pattern | Data management |
| CameraX | Camera integration |
| ML Kit | QR scanning |
| ZXing | QR generation |
| DataStore | Local preferences |
| Google Play Services | Location services |
| Kotlin Coroutines | Asynchronous operations |
| Gradle Kotlin DSL | Build configuration |

### Planned Backend Integration

| Technology | Purpose |
|---|---|
| FastAPI | Backend API |
| PostgreSQL | Database |
| Python | Backend development |
| REST API | Client-server communication |

---

## Architecture

The application follows a layered architecture.

```text
app/
└── src/main/java/com/ams/attendance/
    ├── app/
    │   ├── AMSApplication.kt
    │   └── AppContainer.kt
    │
    ├── core/
    │   ├── common/
    │   ├── constants/
    │   ├── design/
    │   └── utils/
    │
    ├── data/
    │   ├── local/
    │   ├── mock/
    │   ├── remote/
    │   └── repositories/
    │
    ├── domain/
    │   ├── models/
    │   ├── repositories/
    │   └── usecases/
    │
    ├── navigation/
    │
    └── presentation/
        ├── admin/
        ├── auth/
        ├── enterprise/
        ├── intelligence/
        ├── lecturer/
        ├── shared/
        └── student/
```

### Architectural Principles

- Separation of concerns.
- MVVM architecture.
- Repository pattern.
- Domain-driven organization.
- Reusable UI components.
- Dependency injection through AppContainer.
- Mock and remote data source separation.

---

## Getting Started

### Prerequisites

- Android Studio.
- Android SDK.
- JDK compatible with the project's Gradle configuration.
- Git.

### 1. Clone the Repository

```bash
git clone https://github.com/Chafe1/android-application.git
```

### 2. Open the Project

Open the cloned project directory in Android Studio.

### 3. Sync Gradle

Allow Android Studio to download the required dependencies and synchronize the project.

### 4. Run the Application

Connect an Android device or start an emulator.

Click **Run** in Android Studio.

### 5. Build APK

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

The generated APK should be located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Running Tests

Run unit tests using PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

---

## Security Notes

SmartAttend includes security-related prototypes such as:

- HMAC-SHA256 signed QR payloads.
- Biometric authentication interface.
- Location verification.
- Duplicate attendance detection.
- Role-based navigation.

These features require appropriate backend validation and security testing before production deployment.

Do not use demonstration accounts or mock authentication as production authentication.

Never commit private credentials, signing keys, passwords or backend secrets to GitHub.

---

## Current Development Status

| Module | Status |
|---|---|
| Student interface | Implemented |
| Lecturer interface | Implemented |
| Administrator interface | Implemented |
| QR attendance | Prototype implemented |
| Location verification | Prototype implemented |
| Reports and exports | Implemented |
| Attendance intelligence | Prototype |
| AI assistant | Placeholder |
| Multi-tenant platform | Prototype |
| Live backend integration | Future integration |

---

## Future Improvements

- Complete FastAPI backend integration.
- PostgreSQL database integration.
- Production authentication and authorization.
- Server-side attendance validation.
- Real-time attendance synchronization.
- Live AI integration.
- Improved automated testing.
- Production deployment.

---

## Project Information

**Project:** SmartAttend

**Platform:** Android

**Category:** University Attendance Management System

**Repository:** [GitHub - SmartAttend](https://github.com/Chafe1/android-application)

**Developer:** Chafe1

---

## License

No license has been specified yet. All rights and permissions remain with the copyright holder unless a license is added.

---

<p align="center">

**SmartAttend**

*Making university attendance smarter, simpler and more reliable.*

</p>