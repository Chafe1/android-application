
# Attendance Management System (AMS) — Android Application

**Secure Attendance. Accurate Records. Smarter Management.**

A complete, modular Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **MVVM + Repository Pattern**, **CameraX + ML Kit QR Scanning**, **ZXing QR Generation**, **Google Play Services Location**, and **DataStore Preferences**.

All three university roles (**Student**, **Lecturer**, and **Administrator**) run independently using realistic reactive mock data—ready to connect to a **FastAPI + PostgreSQL** backend later without rewriting the UI or business logic.

---

## Demo Accounts (Development Only)

| Role | Email | Password |
|---|---|---|
| Student | `student@ams.test` | `Student123` |
| Lecturer | `lecturer@ams.test` | `Lecturer123` |
| Administrator | `admin@ams.test` | `Admin123` |

Quick-fill buttons are also provided on the Login screen.

---

## Key Features

- **Authentication & Entry**: Animated Splash Screen, 3-slide Onboarding pager, Login (with Remember Me & role quick-fill), Forgot Password, Reset Password, Change Password, and Logout confirmation.
- **Student Module**: Dashboard with attendance ring gauge & active sessions, My Courses with search & details, CameraX + ML Kit QR Scanner (with foreground GPS capture + emulator demo simulation), Attendance History with status/course/search filters, Attendance Statistics charts, and editable Profile.
- **Lecturer Module**: Dashboard with live sessions, Assigned Courses & enrolled rosters, Create Attendance Session, live ZXing QR Code Generator with countdown timer & close-session confirmation, Live Attendance Monitor with traceable correction requests, and Reports with real **PDF & CSV export**.
- **Administrator Module**: Institutional Analytics Dashboard (KPIs, Monthly Trend chart, Department Comparison chart, Course stats), Student Management (CRUD + activate/deactivate), Lecturer Management (CRUD + assign courses + status), Academic Structure (Departments, Courses, Semesters), Attendance Audit & Correction approvals, and Role Permissions matrix.
- **Enterprise & Smart Campus Extension**:
  - **Student Campus Life**: Digital Student ID (rotating verification QR + tenant branding), Academic Timetable (Mon–Fri with DataStore-backed class reminders), Achievement Badges, and NFC Attendance Check-In (`NfcAdapter` status + Demo Tap prototype).
  - **Security Prototypes**: 30-second rotating HMAC-SHA256 signed QR token prototype (backward-compatible with v1 unsigned payloads), platform `BiometricPrompt` App Lock gate (with emulator fallback), and duplicate/anomaly detection.
  - **Attendance Intelligence & AI**: Attendance trend snapshot, Student Attendance Risk Prediction, Suspicious Pattern Detection, AI-generated summaries/recommendations, and AI Campus Assistant.
  - **Multi-Tenant Platform Console**: Multiple universities & branding switcher, Campus & Classroom management (with NFC tag UIDs & status), Academic Calendar, tenant-scoped Audit Logs, Subscription usage meter, and LMS/SIS/SSO/Messaging integration contract cards.
  - **Multilingual UI**: Reactive English / French / Spanish greeting and quick-action labels driven by Settings.
- **Shared Features**: Notification Center (mark read / mark all read), Settings (Light/Dark/System theme, Language, Biometric App Lock, Mock Push Alerts toggle, Privacy disclosures, App Version).
- **Adaptive Layout**: Uses `NavigationBar` on phones and automatically switches to `NavigationRail` on expanded screens (`>= 600dp`).

> **AI Feature Notice**: Live Gemini AI in Android apps built in AI Studio requires Firebase AI Logic. Because Firebase setup is currently disabled, `AiRepository` uses `PlaceholderAiRepository` returning clearly labeled sample summaries and assistant replies computed from demo attendance data.

---

## Running Tests

```bash
./gradlew :app:testDebugUnitTest
```

---

## Architectural Note on Dependency Injection

This project uses explicit **Constructor Injection** via `AppContainer` (`MockAppContainer`) rather than Hilt Gradle plugins to maintain full compatibility with AGP 9.1.1 / Kotlin 2.4.21 while keeping mock vs. remote swapping trivial (`RemoteAppContainer` can replace `MockAppContainer` inside `AMSApplication.kt`).
=======
# android-application
