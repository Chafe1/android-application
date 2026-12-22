package com.ams.attendance.core.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.ams.attendance.domain.models.AttendanceRecord
import java.io.File
import java.io.FileOutputStream

/**
 * Generates real CSV and PDF attendance reports saved to cacheDir/exports
 * and exposed safely via FileProvider.
 */
object ReportExporter {

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportCsv(
        context: Context,
        fileName: String,
        records: List<AttendanceRecord>
    ): Result<Uri> {
        return try {
            val file = File(ensureExportDir(context), "$fileName.csv")
            file.bufferedWriter().use { writer ->
                writer.write("Date,Course Code,Course Title,Student ID,Student Name,Lecturer,Time,Status,Verification,Note\n")
                records.forEach { r ->
                    val cols = listOf(
                        DateTimeUtils.formatIsoDate(r.markedAtMillis),
                        r.courseCode,
                        r.courseTitle,
                        r.studentNumber,
                        r.studentName,
                        r.lecturerName,
                        DateTimeUtils.formatTime(r.markedAtMillis),
                        r.status.label,
                        r.verificationStatus.label,
                        r.note.orEmpty()
                    ).joinToString(",") { value ->
                        "\"${value.replace("\"", "\"\"")}\""
                    }
                    writer.write("$cols\n")
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportPdf(
        context: Context,
        fileName: String,
        reportTitle: String,
        subtitle: String,
        records: List<AttendanceRecord>
    ): Result<Uri> {
        return try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            var page = doc.startPage(pageInfo)
            var canvas: Canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.parseColor("#0B1B3B")
                textSize = 18f
                isFakeBoldText = true
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#475569")
                textSize = 11f
            }
            val headerPaint = Paint().apply {
                color = Color.parseColor("#155EEF")
                textSize = 10f
                isFakeBoldText = true
            }
            val rowPaint = Paint().apply {
                color = Color.parseColor("#1E293B")
                textSize = 9.5f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }

            var y = 48f
            canvas.drawText(reportTitle, 36f, y, titlePaint)
            y += 18f
            canvas.drawText(subtitle, 36f, y, subPaint)
            y += 14f
            canvas.drawText("Generated from Demo Mode (Simulated Local Data)", 36f, y, subPaint)
            y += 22f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 18f

            canvas.drawText("DATE", 36f, y, headerPaint)
            canvas.drawText("COURSE", 108f, y, headerPaint)
            canvas.drawText("STUDENT", 180f, y, headerPaint)
            canvas.drawText("STATUS", 370f, y, headerPaint)
            canvas.drawText("VERIFICATION", 450f, y, headerPaint)
            y += 10f
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 16f

            var pageNumber = 1
            for (record in records) {
                if (y > 790f) {
                    doc.finishPage(page)
                    pageNumber += 1
                    page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                    canvas = page.canvas
                    y = 48f
                }
                canvas.drawText(DateTimeUtils.formatIsoDate(record.markedAtMillis), 36f, y, rowPaint)
                canvas.drawText(record.courseCode.take(10), 108f, y, rowPaint)
                canvas.drawText("${record.studentName.take(24)} (${record.studentNumber})", 180f, y, rowPaint)
                canvas.drawText(record.status.label, 370f, y, rowPaint)
                canvas.drawText(record.verificationStatus.label.take(18), 450f, y, rowPaint)
                y += 18f
            }

            doc.finishPage(page)

            val file = File(ensureExportDir(context), "$fileName.pdf")
            FileOutputStream(file).use { out ->
                doc.writeTo(out)
            }
            doc.close()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareFile(context: Context, uri: Uri, mimeType: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
