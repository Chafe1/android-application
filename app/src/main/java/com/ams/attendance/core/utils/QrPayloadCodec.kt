package com.ams.attendance.core.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.ams.attendance.core.constants.AppConstants
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi

/**
 * Structured payload carried inside an AMS session QR code.
 *
 * SECURITY NOTE: In production, the QR payload must carry a cryptographically signed,
 * short-lived token issued by the FastAPI backend. Local decoding only checks structure
 * before submitting to the repository.
 */
@JsonClass(generateAdapter = true)
data class QrSessionPayload(
    @Json(name = "v") val version: Int,
    @Json(name = "sid") val sessionId: String,
    @Json(name = "code") val courseCode: String,
    @Json(name = "tok") val token: String,
    @Json(name = "iat") val issuedAtMillis: Long,
    @Json(name = "exp") val expiresAtMillis: Long,
    @Json(name = "loc") val requiresLocation: Boolean,
    @Json(name = "rot") val rotationWindow: Long? = null,
    @Json(name = "sig") val signature: String? = null
)

object QrPayloadCodec {

    private val moshi: Moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(QrSessionPayload::class.java)

    fun encode(payload: QrSessionPayload): String {
        return adapter.toJson(payload)
    }

    fun decode(raw: String): Result<QrSessionPayload> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("QR code is empty."))
        }

        // SmartAttend backend compact rotating QR format:
        // sa1.<sessionId>.<slot>.<expEpoch>.<hmacBase64Url>
        if (trimmed.startsWith("sa1.")) {
            val parts = trimmed.split('.')
            if (parts.size != 5) {
                return Result.failure(
                    IllegalArgumentException("Malformed SmartAttend QR token. Please scan the latest displayed code.")
                )
            }
            val sessionId = parts[1].trim()
            val slot = parts[2].toLongOrNull()
            val expSec = parts[3].toLongOrNull()
            val signature = parts[4].trim()
            if (sessionId.isBlank() || slot == null || expSec == null || expSec <= 0L || signature.isBlank()) {
                return Result.failure(
                    IllegalArgumentException("Invalid SmartAttend QR token metadata.")
                )
            }
            val expMillis = expSec * 1000L
            val iatMillis = (expMillis - 30_000L).coerceAtLeast(1L)
            return Result.success(
                QrSessionPayload(
                    version = AppConstants.QR_SCHEMA_VERSION,
                    sessionId = sessionId,
                    courseCode = "SMARTATTEND",
                    token = trimmed,
                    issuedAtMillis = iatMillis,
                    expiresAtMillis = expMillis,
                    requiresLocation = false,
                    rotationWindow = slot,
                    signature = signature
                )
            )
        }

        return try {
            val payload = adapter.fromJson(trimmed)
                ?: return Result.failure(IllegalArgumentException("QR code payload could not be parsed."))

            if (payload.version != AppConstants.QR_SCHEMA_VERSION) {
                return Result.failure(IllegalArgumentException("Unsupported QR code format version."))
            }
            if (payload.sessionId.isBlank() || payload.courseCode.isBlank() || payload.token.isBlank()) {
                return Result.failure(IllegalArgumentException("QR code is missing required session fields."))
            }
            if (payload.issuedAtMillis <= 0L || payload.expiresAtMillis <= payload.issuedAtMillis) {
                return Result.failure(IllegalArgumentException("QR code contains an invalid time window."))
            }

            Result.success(
                payload.copy(
                    sessionId = payload.sessionId.trim(),
                    courseCode = payload.courseCode.trim(),
                    token = payload.token.trim()
                )
            )
        } catch (_: Exception) {
            Result.failure(
                IllegalArgumentException("Unrecognized QR code. Please scan an official AMS session QR code.")
            )
        }
    }

    /**
     * Generates a crisp QR code bitmap using ZXing.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        val darkColor = Color.parseColor("#0B1B3B")
        val lightColor = Color.WHITE
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) darkColor else lightColor
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }
}
