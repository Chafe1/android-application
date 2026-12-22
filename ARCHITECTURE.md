# AMS Android Architecture & Future FastAPI Integration Guide

## 1. Layered Modular Structure

```text
app/src/main/java/com/ams/attendance/
├── app/            # AMSApplication, AppContainer (Constructor DI)
├── core/
│   ├── common/     # UiState sealed interface & friendly error mappers
│   ├── constants/  # ApiConfig & AppConstants
│   ├── design/     # AMSColors, AMSTypography, AMSTheme, AMSComponents, AMSCharts
│   └── utils/      # QrPayloadCodec, DateTimeUtils, ReportExporter, LocationHelper
├── data/
│   ├── local/      # AMSPreferencesDataStore (non-sensitive UI prefs)
│   ├── mock/       # Reactive in-memory MockDataSource
│   ├── remote/     # Moshi DTOs & Retrofit AMSApiService (FastAPI contracts)
│   └── repositories/ # Mock*Repository implementations
├── domain/
│   ├── models/     # Pure Kotlin domain models & enums
│   ├── repositories/ # Repository interfaces
│   └── usecases/   # Attendance %, QR validation, expiration, proximity, trends
├── navigation/     # Routes, RoleNavigation, adaptive AppNavigation
└── presentation/   # auth, student, lecturer, admin, shared ViewModels & screens
```

## 2. Connecting the Future FastAPI + PostgreSQL Backend

1. Configure `ApiConfig.BASE_URL` in `core/constants/AppConstants.kt` (must be HTTPS).
2. Implement `RemoteAuthRepository`, `RemoteCourseRepository`, `RemoteSessionRepository`, `RemoteAttendanceRepository`, `RemoteReportRepository`, `RemoteNotificationRepository`, and `RemoteAdminRepository` using `AMSApiService` (`data/remote/AMSApiService.kt`) and DTOs (`data/remote/ApiModels.kt`).
3. Store JWT access/refresh tokens in **Android Keystore-backed encrypted storage** (never in plain DataStore preferences).
4. Add an OkHttp `AuthInterceptor` attaching `Authorization: Bearer <token>` and handling `401 Unauthorized` session expiry.
5. Create a `RemoteAppContainer` implementing `AppContainer` and swap it inside `AMSApplication.onCreate()`.
6. **Zero UI changes required** — all ViewModels and Composables depend strictly on `domain/repositories/*` interfaces.

## 3. Proposed Backend Endpoints

- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET  /api/students/me`
- `GET  /api/students/courses`
- `GET  /api/students/attendance`
- `GET  /api/lecturers/me/courses`
- `POST /api/attendance/sessions`
- `POST /api/attendance/submit`
- `GET  /api/attendance/sessions/{id}`
- `GET  /api/admin/dashboard`
- `GET  /api/admin/students`
- `GET  /api/admin/lecturers`
- `GET  /api/admin/courses`
- `GET  /api/admin/departments`
- `GET  /api/reports/attendance`

## 4. Security Boundaries

- Final attendance validation, duplicate prevention, enrollment checks, and signed short-lived QR token issuance **must** be executed on FastAPI + PostgreSQL.
- `SignedQrTokenPrototype` uses a hardcoded local demo secret strictly to illustrate 30-second HMAC-SHA256 rotation in Demo Mode; production signing keys must live exclusively on FastAPI.
- Client-side QR decoding, NFC Demo Tap, Biometric fallback unlock, and Haversine proximity calculations exist purely for immediate UX feedback and Demo Mode simulation.
- Foreground location is requested strictly during attendance check-in workflows and never collected silently in the background.

## 5. Multi-Tenant & AI Swap Plan

- **Multi-Tenancy**: Every enterprise model (`Campus`, `Classroom`, `AcademicCalendarEvent`, `AuditLogEntry`) carries a `tenantId`. The future PostgreSQL schema should enforce Row-Level Security (RLS) keyed by `tenant_id` derived from the verified JWT.
- **AI Integration**: `AiRepository` (`domain/repositories/EnterpriseRepositories.kt`) is currently bound to `PlaceholderAiRepository` inside `MockAppContainer`. To enable live Gemini responses later, provision Firebase AI Logic, implement `FirebaseAiRepository : AiRepository` using `Firebase.ai`, and swap the binding in `AppContainer.kt` without modifying any ViewModels or Composables.
