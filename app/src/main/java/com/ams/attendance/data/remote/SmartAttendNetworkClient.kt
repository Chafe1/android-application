package com.ams.attendance.data.remote

import com.ams.attendance.data.local.SmartAttendTokenStore
import com.ams.attendance.domain.models.UserRole
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Structured exception surfaced when the SmartAttend API returns a JSON error envelope:
 * { "error": { "code": "...", "message": "...", "details": [{ "path": "...", "message": "..." }] } }
 */
class SmartAttendApiException(
    val httpStatus: Int,
    val errorCode: String,
    override val message: String
) : IOException(message)

/**
 * Thread-safe context tracking the active authenticated SmartAttend session and
 * mapping backend profile IDs (student_id / lecturer_id) to domain user IDs (users.id).
 */
class SmartAttendSessionContext {
    @Volatile var currentUserId: String? = null
    @Volatile var currentRole: UserRole? = null
    @Volatile var institution: SmartAttendInstitutionDto? = null
    @Volatile var studentProfileId: String? = null
    @Volatile var lecturerProfileId: String? = null
    @Volatile var employeeProfileId: String? = null
    @Volatile var permissions: List<String> = emptyList()

    val studentIdToUserId = ConcurrentHashMap<String, String>()
    val userIdToStudentId = ConcurrentHashMap<String, String>()
    val studentIdToNumber = ConcurrentHashMap<String, String>()
    val lecturerIdToUserId = ConcurrentHashMap<String, String>()
    val userIdToLecturerId = ConcurrentHashMap<String, String>()
    val userIdToName = ConcurrentHashMap<String, String>()

    fun updateFromProfile(
        user: SmartAttendUserDto,
        institution: SmartAttendInstitutionDto?,
        profile: SmartAttendProfileBundleDto?,
        permissions: List<String>
    ) {
        currentUserId = user.id
        currentRole = mapBackendRole(user.role)
        this.institution = institution
        this.permissions = permissions
        userIdToName[user.id] = user.full_name

        studentProfileId = profile?.student?.id
        profile?.student?.let { stu ->
            studentIdToUserId[stu.id] = user.id
            userIdToStudentId[user.id] = stu.id
            studentIdToNumber[stu.id] = stu.student_number
        }

        lecturerProfileId = profile?.lecturer?.id
        profile?.lecturer?.let { lec ->
            lecturerIdToUserId[lec.id] = user.id
            userIdToLecturerId[user.id] = lec.id
        }

        employeeProfileId = profile?.employee?.id
    }

    fun clear() {
        currentUserId = null
        currentRole = null
        institution = null
        studentProfileId = null
        lecturerProfileId = null
        employeeProfileId = null
        permissions = emptyList()
        studentIdToUserId.clear()
        userIdToStudentId.clear()
        studentIdToNumber.clear()
        lecturerIdToUserId.clear()
        userIdToLecturerId.clear()
        userIdToName.clear()
    }

    companion object {
        fun mapBackendRole(raw: String): UserRole = when (raw.trim().lowercase(Locale.US)) {
            "admin", "administrator" -> UserRole.ADMIN
            "lecturer", "teacher" -> UserRole.LECTURER
            "hr_manager", "hr", "manager" -> UserRole.HR_MANAGER
            else -> UserRole.STUDENT
        }
    }
}

/**
 * API 24+ safe ISO-8601 UTC timestamp parser for SmartAttend backend date strings.
 */
object SmartAttendDateParser {
    private val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd"
    )

    fun parseUtcMillis(iso: String?, fallback: Long = System.currentTimeMillis()): Long {
        if (iso.isNullOrBlank()) return fallback
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = fmt.parse(iso.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // try next format
            }
        }
        return fallback
    }
}

/**
 * SmartAttend Network Client builder featuring:
 * - Moshi with KotlinJsonAdapterFactory + KSP adapters
 * - Encrypted persistent token store (Android Keystore AES-GCM)
 * - Bearer Authorization header interceptor
 * - Synchronized OkHttp Authenticator for rotating refresh tokens (prevents race/double-revoke)
 * - Safe debug logging (BASIC only, never leaks credentials or tokens)
 */
object SmartAttendNetworkClient {

    const val DEFAULT_EMULATOR_BASE_URL = "https://android-application-backend.onrender.com/api/v1/"
    const val DEFAULT_USB_DEVICE_BASE_URL = "https://android-application-backend.onrender.com/api/v1/"

    /**
     * Automatically selects the right local dev URL:
     * - Android Emulator -> http://10.0.2.2:3000/api/v1/
     * - Physical phone (USB cable + `adb reverse tcp:3000 tcp:3000`) -> http://127.0.0.1:3000/api/v1/
     */
    fun resolveDefaultBaseUrl(): String {
        val isEmulator = (
            android.os.Build.FINGERPRINT.startsWith("generic") ||
                android.os.Build.FINGERPRINT.startsWith("unknown") ||
                android.os.Build.MODEL.contains("google_sdk") ||
                android.os.Build.MODEL.contains("Emulator") ||
                android.os.Build.MODEL.contains("Android SDK built for x86") ||
                android.os.Build.MANUFACTURER.contains("Genymotion") ||
                android.os.Build.HARDWARE.contains("goldfish") ||
                android.os.Build.HARDWARE.contains("ranchu") ||
                android.os.Build.PRODUCT.contains("sdk_gphone") ||
                android.os.Build.PRODUCT.contains("emulator")
            )
        return if (isEmulator) DEFAULT_EMULATOR_BASE_URL else DEFAULT_USB_DEVICE_BASE_URL
    }

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(SmartAttendApiErrorResponse::class.java)
    private val refreshLock = Any()

    @Volatile
    private var activeTokenStore: SmartAttendTokenStore = SmartAttendTokenStore(null)

    fun attachTokenStore(store: SmartAttendTokenStore) {
        activeTokenStore = store
    }

    fun updateTokens(accessToken: String?, refreshToken: String?) {
        activeTokenStore.saveTokens(accessToken, refreshToken)
    }

    fun getAccessToken(): String? = activeTokenStore.getAccessToken()
    fun getRefreshToken(): String? = activeTokenStore.getRefreshToken()
    fun clearTokens() = activeTokenStore.clear()

    fun parseError(throwable: Throwable): Throwable {
        if (throwable is SmartAttendApiException) return throwable
        if (throwable is HttpException) {
            val code = throwable.code()
            val rawBody = runCatching { throwable.response()?.errorBody()?.string() }.getOrNull()
            if (!rawBody.isNullOrBlank()) {
                val parsed = runCatching { errorAdapter.fromJson(rawBody) }.getOrNull()?.error
                if (parsed != null) {
                    val detailsSuffix = parsed.details
                        ?.mapNotNull { issue ->
                            val msg = issue.message?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            if (!issue.path.isNullOrBlank()) "${issue.path}: $msg" else msg
                        }
                        ?.takeIf { it.isNotEmpty() }
                        ?.joinToString("; ")
                    val message = buildString {
                        append(parsed.message ?: "Request failed ($code).")
                        if (!detailsSuffix.isNullOrBlank()) {
                            append(" (")
                            append(detailsSuffix)
                            append(")")
                        }
                    }
                    return SmartAttendApiException(
                        httpStatus = code,
                        errorCode = parsed.code ?: "HTTP_$code",
                        message = message
                    )
                }
            }
            return SmartAttendApiException(
                httpStatus = code,
                errorCode = "HTTP_$code",
                message = "Server returned HTTP $code."
            )
        }
        return throwable
    }

    fun create(
        baseUrl: String = DEFAULT_EMULATOR_BASE_URL,
        tokenStore: SmartAttendTokenStore = activeTokenStore,
        onSessionExpired: (() -> Unit)? = null
    ): SmartAttendApi {
        activeTokenStore = tokenStore
        val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

        // Separate bare client solely for rotating refresh tokens (avoids recursive 401 loops)
        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()

        val refreshApi = Retrofit.Builder()
            .baseUrl(normalizedBase)
            .client(refreshClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SmartAttendApi::class.java)

        val authInterceptor = Interceptor { chain ->
            val original: Request = chain.request()
            val path = original.url.encodedPath
            val skipAuth = path.endsWith("/auth/login") ||
                path.endsWith("/auth/register") ||
                path.endsWith("/auth/refresh") ||
                path.endsWith("/auth/logout") ||
                path.endsWith("/health") ||
                path.endsWith("/setup/status")

            val builder = original.newBuilder()
                .header("Accept", "application/json")

            if (!skipAuth && original.header("Authorization") == null) {
                tokenStore.getAccessToken()?.takeIf { it.isNotBlank() }?.let { token ->
                    builder.header("Authorization", "Bearer $token")
                }
            }

            chain.proceed(builder.build())
        }

        val tokenAuthenticator = Authenticator { _: Route?, response: Response ->
            val path = response.request.url.encodedPath
            if (
                path.endsWith("/auth/login") ||
                path.endsWith("/auth/register") ||
                path.endsWith("/auth/refresh") ||
                responseCount(response) >= 2
            ) {
                return@Authenticator null
            }

            val failedToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()
            // Don't force-logout if the failed request didn't even carry a Bearer token
            if (failedToken.isNullOrBlank()) {
                return@Authenticator null
            }

            synchronized(refreshLock) {
                val currentAccess = tokenStore.getAccessToken()
                // Another concurrent request already refreshed the token — retry immediately
                if (!currentAccess.isNullOrBlank() && currentAccess != failedToken) {
                    return@Authenticator response.request.newBuilder()
                        .header("Authorization", "Bearer $currentAccess")
                        .build()
                }

                val refreshToken = tokenStore.getRefreshToken()
                if (refreshToken.isNullOrBlank()) {
                    tokenStore.clear()
                    onSessionExpired?.invoke()
                    return@Authenticator null
                }

                val refreshed = runCatching {
                    kotlinx.coroutines.runBlocking {
                        refreshApi.refresh(RefreshRequest(refresh_token = refreshToken))
                    }
                }.getOrNull()

                if (refreshed == null) {
                    tokenStore.clear()
                    onSessionExpired?.invoke()
                    return@Authenticator null
                }

                tokenStore.saveTokens(refreshed.access_token, refreshed.refresh_token)
                response.request.newBuilder()
                    .header("Authorization", "Bearer ${refreshed.access_token}")
                    .build()
            }
        }

        val okHttpBuilder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
            }
            okHttpBuilder.addInterceptor(logging)
        }

        val retrofit = Retrofit.Builder()
            .baseUrl(normalizedBase)
            .client(okHttpBuilder.build())
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        return retrofit.create(SmartAttendApi::class.java)
    }

    private fun responseCount(response: Response): Int {
        var current: Response? = response
        var count = 1
        while (current?.priorResponse != null) {
            count++
            current = current.priorResponse
        }
        return count
    }
}
