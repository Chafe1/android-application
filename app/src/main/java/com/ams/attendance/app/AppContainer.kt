package com.ams.attendance.app

import android.content.Context
import com.ams.attendance.data.local.AMSPreferencesDataStore
import com.ams.attendance.data.local.SmartAttendTokenStore
import com.ams.attendance.data.mock.MockDataSource
import com.ams.attendance.data.remote.SmartAttendNetworkClient
import com.ams.attendance.data.remote.SmartAttendSessionContext
import com.ams.attendance.data.repositories.MockAdminRepository
import com.ams.attendance.data.repositories.MockAttendanceRepository
import com.ams.attendance.data.repositories.MockAuthRepository
import com.ams.attendance.data.repositories.MockCourseRepository
import com.ams.attendance.data.repositories.MockEnterpriseRepository
import com.ams.attendance.data.repositories.MockNotificationRepository
import com.ams.attendance.data.repositories.MockReportRepository
import com.ams.attendance.data.repositories.MockSessionRepository
import com.ams.attendance.data.repositories.PlaceholderAiRepository
import com.ams.attendance.data.repositories.RemoteAdminRepository
import com.ams.attendance.data.repositories.RemoteAttendanceRepository
import com.ams.attendance.data.repositories.RemoteCourseRepository
import com.ams.attendance.data.repositories.RemoteEnterpriseRepository
import com.ams.attendance.data.repositories.RemoteNotificationRepository
import com.ams.attendance.data.repositories.RemoteReportRepository
import com.ams.attendance.data.repositories.RemoteSessionRepository
import com.ams.attendance.data.repositories.SmartAttendAuthRepository
import com.ams.attendance.data.repositories.SmartAttendDataSync
import com.ams.attendance.domain.repositories.AdminRepository
import com.ams.attendance.domain.repositories.AiRepository
import com.ams.attendance.domain.repositories.AttendanceRepository
import com.ams.attendance.domain.repositories.AuthRepository
import com.ams.attendance.domain.repositories.CourseRepository
import com.ams.attendance.domain.repositories.EnterpriseRepository
import com.ams.attendance.domain.repositories.NotificationRepository
import com.ams.attendance.domain.repositories.PreferencesRepository
import com.ams.attendance.domain.repositories.ReportRepository
import com.ams.attendance.domain.repositories.SessionRepository

/**
 * Dependency Injection container decoupling the entire app from concrete data sources.
 * Use [RemoteAppContainer] for live SmartAttend REST API connectivity (all 4 roles)
 * or [MockAppContainer] for isolated offline demo / UI tests.
 */
interface AppContainer {
    val authRepository: AuthRepository
    val courseRepository: CourseRepository
    val sessionRepository: SessionRepository
    val attendanceRepository: AttendanceRepository
    val reportRepository: ReportRepository
    val notificationRepository: NotificationRepository
    val adminRepository: AdminRepository
    val preferencesRepository: PreferencesRepository
    val aiRepository: AiRepository
    val enterpriseRepository: EnterpriseRepository
}

class MockAppContainer(context: Context) : AppContainer {
    private val mockDataSource = MockDataSource()

    override val authRepository: AuthRepository = MockAuthRepository(mockDataSource)
    override val courseRepository: CourseRepository = MockCourseRepository(mockDataSource)
    override val sessionRepository: SessionRepository = MockSessionRepository(mockDataSource)
    override val attendanceRepository: AttendanceRepository = MockAttendanceRepository(mockDataSource)
    override val reportRepository: ReportRepository = MockReportRepository(mockDataSource)
    override val notificationRepository: NotificationRepository = MockNotificationRepository(mockDataSource)
    override val adminRepository: AdminRepository = MockAdminRepository(mockDataSource)
    override val preferencesRepository: PreferencesRepository = AMSPreferencesDataStore(context.applicationContext)
    override val aiRepository: AiRepository = PlaceholderAiRepository()
    override val enterpriseRepository: EnterpriseRepository = MockEnterpriseRepository()
}

/**
 * Full SmartAttend Remote Container wired to http://10.0.2.2:3000/api/v1/ (or custom LAN/HTTPS URL)
 * supporting Student, Lecturer, Administrator, and HR Manager roles end-to-end.
 */
class RemoteAppContainer(
    context: Context,
    baseUrl: String = SmartAttendNetworkClient.resolveDefaultBaseUrl()
) : AppContainer {
    private val appContext = context.applicationContext
    val tokenStore = SmartAttendTokenStore(appContext)
    val sessionContext = SmartAttendSessionContext()

    private var authRepoRef: SmartAttendAuthRepository? = null

    val api = SmartAttendNetworkClient.create(
        baseUrl = baseUrl,
        tokenStore = tokenStore,
        onSessionExpired = {
            authRepoRef?.forceLocalLogout()
        }
    )

    private val remoteCourseRepo = RemoteCourseRepository(api, sessionContext)
    private val remoteSessionRepo = RemoteSessionRepository(api, sessionContext)
    private val remoteAttendanceRepo = RemoteAttendanceRepository(api, sessionContext)
    private val remoteNotificationRepo = RemoteNotificationRepository(api)
    private val remoteAdminRepo = RemoteAdminRepository(
        api = api,
        sessionContext = sessionContext,
        courseRepo = remoteCourseRepo,
        sessionRepo = remoteSessionRepo,
        attendanceRepo = remoteAttendanceRepo
    )
    private val remoteEnterpriseRepo = RemoteEnterpriseRepository(api, sessionContext)
    private val remoteReportRepo = RemoteReportRepository(api, remoteAttendanceRepo)

    val dataSync = SmartAttendDataSync(
        api = api,
        sessionContext = sessionContext,
        courseRepo = remoteCourseRepo,
        sessionRepo = remoteSessionRepo,
        attendanceRepo = remoteAttendanceRepo,
        notificationRepo = remoteNotificationRepo,
        adminRepo = remoteAdminRepo,
        enterpriseRepo = remoteEnterpriseRepo
    )

    private val smartAuthRepo = SmartAttendAuthRepository(
        api = api,
        sessionContext = sessionContext,
        onAuthenticated = { user -> dataSync.refreshFor(user) },
        onCleared = { dataSync.clearAll() }
    ).also { authRepoRef = it }

    override val authRepository: AuthRepository = smartAuthRepo
    override val courseRepository: CourseRepository = remoteCourseRepo
    override val sessionRepository: SessionRepository = remoteSessionRepo
    override val attendanceRepository: AttendanceRepository = remoteAttendanceRepo
    override val reportRepository: ReportRepository = remoteReportRepo
    override val notificationRepository: NotificationRepository = remoteNotificationRepo
    override val adminRepository: AdminRepository = remoteAdminRepo
    override val preferencesRepository: PreferencesRepository = AMSPreferencesDataStore(appContext)
    override val aiRepository: AiRepository = PlaceholderAiRepository()
    override val enterpriseRepository: EnterpriseRepository = remoteEnterpriseRepo

    suspend fun restoreSessionIfAvailable() {
        smartAuthRepo.restoreSession()
    }
}
