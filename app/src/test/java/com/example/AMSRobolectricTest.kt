package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ams.attendance.core.utils.QrPayloadCodec
import com.ams.attendance.core.utils.QrSessionPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AMSRobolectricTest {

    @Test
    fun appNameMatchesAmsAttendance() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AMS Attendance", context.getString(R.string.app_name))
    }

    @Test
    fun qrCodecGeneratesBitmapAndRoundTrips() {
        val payload = QrSessionPayload(
            version = 1,
            sessionId = "ses_demo",
            courseCode = "CSC 301",
            token = "AMS-TOK-DEMO",
            issuedAtMillis = 1_700_000_000_000L,
            expiresAtMillis = 1_700_003_600_000L,
            requiresLocation = true
        )
        val encoded = QrPayloadCodec.encode(payload)
        val bitmap = QrPayloadCodec.generateQrBitmap(encoded, 256)
        assertEquals(256, bitmap.width)
        assertEquals(256, bitmap.height)
        assertTrue(QrPayloadCodec.decode(encoded).isSuccess)
    }
}
