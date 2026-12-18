package com.example.export

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.model.Diary
import com.example.model.DiaryEntry
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DiaryPdfExporter {
    private const val PAGE_WIDTH = 595 // A4 ~72dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 48f

    suspend fun exportDiaryToUri(
        context: Context,
        diary: Diary,
        entries: List<DiaryEntry>,
        outputUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.applicationContext.contentResolver
            resolver.openOutputStream(outputUri)?.use { stream ->
                writePdf(diary, entries, stream)
            } ?: error("Could not open destination file for PDF export.")
        }
    }

    suspend fun exportDiaryToShareFile(
        context: Context,
        diary: Diary,
        entries: List<DiaryEntry>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.applicationContext.filesDir, "exports").apply { mkdirs() }
            val safeName = diary.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "Folio_Diary" }
            val outFile = File(dir, "${safeName}_${LocalDate.now()}.pdf")
            outFile.outputStream().use { stream ->
                writePdf(diary, entries, stream)
            }
            outFile
        }
    }

    private fun writePdf(diary: Diary, entries: List<DiaryEntry>, stream: OutputStream): Int {
        val doc = PdfDocument()
        val bgPaint = Paint().apply { color = Color.parseColor("#FBF7EE") }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#231A16")
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textSize = 26f
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6B5B52")
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textSize = 14f
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B85D43")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 11f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#231A16")
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            textSize = 12.5f
        }
        val rulePaint = Paint().apply {
            color = Color.parseColor("#DDD1BE")
            strokeWidth = 1f
        }

        // Cover Page
        val coverInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val coverPage = doc.startPage(coverInfo)
        val cCanvas = coverPage.canvas
        cCanvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
        val framePaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.parseColor("#C89B4B")
        }
        cCanvas.drawRect(36f, 36f, PAGE_WIDTH - 36f, PAGE_HEIGHT - 36f, framePaint)
        cCanvas.drawText("FOLIO ARCHIVE", MARGIN + 16f, 220f, datePaint)
        cCanvas.drawText(diary.title, MARGIN + 16f, 265f, titlePaint)
        if (diary.subtitle.isNotBlank()) {
            cCanvas.drawText(diary.subtitle, MARGIN + 16f, 295f, subtitlePaint)
        }
        val nonEmptyEntries = entries.filter { it.hasMeaningfulContent }.sortedBy { it.dateKey }
        cCanvas.drawText(
            "Exported ${nonEmptyEntries.size} daily pages on ${LocalDate.now()}",
            MARGIN + 16f,
            PAGE_HEIGHT - 84f,
            subtitlePaint
        )
        doc.finishPage(coverPage)

        var pageNum = 2
        val dateFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy")

        for (entry in nonEmptyEntries) {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

            var y = MARGIN + 12f
            val prettyDate = runCatching { LocalDate.parse(entry.dateKey).format(dateFmt) }.getOrDefault(entry.dateKey)
            val header = buildString {
                append(prettyDate.uppercase())
                if (entry.moodEmoji.isNotBlank()) append("  •  ${entry.moodEmoji} ${entry.moodLabel}")
            }
            canvas.drawText(header, MARGIN, y, datePaint)
            y += 22f

            if (entry.title.isNotBlank()) {
                canvas.drawText(entry.title, MARGIN, y, titlePaint.apply { textSize = 18f })
                y += 22f
            }
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)
            y += 22f

            val contentText = if (entry.capsuleLocked) {
                "Sealed Time Capsule (unlocks ${entry.capsuleUnlockDate ?: "future date"})"
            } else {
                entry.bodyText.ifBlank { "(Visual / audio memory page)" }
            }

            val maxWidth = PAGE_WIDTH - MARGIN * 2
            val lines = wrapText(contentText, bodyPaint, maxWidth)
            for (line in lines) {
                if (y > PAGE_HEIGHT - 180f) break
                canvas.drawText(line, MARGIN, y, bodyPaint)
                y += 18f
            }

            // Render doodle strokes preview if present and space permits
            if (!entry.capsuleLocked && entry.doodleStrokes.isNotEmpty() && y < PAGE_HEIGHT - 160f) {
                y += 12f
                val boxTop = y
                val boxSize = 120f
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                for (stroke in entry.doodleStrokes) {
                    if (stroke.points.size < 2) continue
                    strokePaint.color = stroke.colorArgb.toInt()
                    strokePaint.alpha = if (stroke.isHighlighter) 90 else 255
                    strokePaint.strokeWidth = (stroke.strokeWidth * 0.45f).coerceAtLeast(1.5f)
                    val path = Path()
                    val first = stroke.points.first()
                    path.moveTo(MARGIN + first.x * boxSize, boxTop + first.y * boxSize)
                    stroke.points.drop(1).forEach { pt ->
                        path.lineTo(MARGIN + pt.x * boxSize, boxTop + pt.y * boxSize)
                    }
                    canvas.drawPath(path, strokePaint)
                }
                y += boxSize + 12f
            }

            // Render first photo thumbnail if present and space permits
            if (!entry.capsuleLocked && entry.photoPaths.isNotEmpty() && y < PAGE_HEIGHT - 120f) {
                val photoFile = File(entry.photoPaths.first())
                if (photoFile.exists()) {
                    val bmp = runCatching { BitmapFactory.decodeFile(photoFile.absolutePath) }.getOrNull()
                    if (bmp != null) {
                        val thumbW = 140f
                        val ratio = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
                        val thumbH = (thumbW * ratio).coerceAtMost(110f)
                        canvas.drawBitmap(bmp, null, RectF(MARGIN, y, MARGIN + thumbW, y + thumbH), null)
                        bmp.recycle()
                    }
                }
            }

            doc.finishPage(page)
        }

        doc.writeTo(stream)
        doc.close()
        return nonEmptyEntries.size
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        for (paragraph in text.split("\n")) {
            if (paragraph.isBlank()) {
                result.add("")
                continue
            }
            var currentLine = ""
            for (word in paragraph.split(" ")) {
                val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    currentLine = candidate
                } else {
                    if (currentLine.isNotEmpty()) result.add(currentLine)
                    currentLine = word
                }
            }
            if (currentLine.isNotEmpty()) result.add(currentLine)
        }
        return result
    }
}
