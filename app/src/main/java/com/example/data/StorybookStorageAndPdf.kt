package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.GeneratedStorybook
import com.example.model.StorybookPage
import com.example.model.StorybookPageStatus
import com.example.model.personalizeStoryText
import com.example.model.prebuiltPaintedBookSpecs
import com.example.performance.BitmapMemoryHelper
import com.example.performance.PerformanceRuntime
import java.io.File
import java.io.FileOutputStream

object StorybookStorageAndPdf {
    private const val TAG = "StorybookStorageAndPdf"
    private const val PAGE_WIDTH_PT = 595
    private const val PAGE_HEIGHT_PT = 842

    fun savePageBitmap(
        context: Context,
        bookId: String,
        pageNumber: Int,
        bitmap: Bitmap
    ): String {
        val safeBook = bookId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = File(context.filesDir, "storybooks/$safeBook").apply { mkdirs() }
        val maxDim = PerformanceRuntime.currentProfile.maxStorybookPageDimPx
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = maxDim)
        val outFile = File(dir, "page_%02d.jpg".format(pageNumber))
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
        }
        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        return outFile.absolutePath
    }

    fun deleteBookFiles(context: Context, bookId: String) {
        val safeBook = bookId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = File(context.filesDir, "storybooks/$safeBook")
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        val pdfFile = pdfFileForBook(context, bookId)
        if (pdfFile.exists()) {
            pdfFile.delete()
        }
    }

    fun pdfFileForBook(context: Context, bookId: String): File {
        val safeBook = bookId.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val dir = File(context.filesDir, "storybook_pdfs").apply { mkdirs() }
        return File(dir, "storybook_$safeBook.pdf")
    }

    fun exportStorybookToPdf(context: Context, book: GeneratedStorybook): Result<File> {
        val outFile = pdfFileForBook(context, book.id)
        val androidPdfResult = runCatching {
            val doc = PdfDocument()
            try {
                val coverInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, 1).create()
                val coverPage = doc.startPage(coverInfo)
                drawCoverPage(coverPage.canvas, book)
                doc.finishPage(coverPage)

                book.pages.forEachIndexed { idx, page ->
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, idx + 2).create()
                    val pdfPage = doc.startPage(pageInfo)
                    drawStoryPage(
                        canvas = pdfPage.canvas,
                        book = book,
                        pageNumber = page.pageNumber,
                        totalPages = book.pages.size,
                        narrationText = page.narrationText,
                        imagePath = page.localImagePath
                    )
                    doc.finishPage(pdfPage)
                }

                FileOutputStream(outFile).use { fos ->
                    doc.writeTo(fos)
                }
            } finally {
                runCatching { doc.close() }
            }
            check(outFile.exists() && outFile.length() > 128L) { "Empty PDF output" }
            outFile
        }
        if (androidPdfResult.isSuccess) {
            return androidPdfResult
        }

        return runCatching {
            writeFallbackPdfFile(outFile, book)
            outFile
        }.onFailure { err ->
            Log.e(TAG, "Failed exporting storybook PDF", err)
        }
    }

    private fun writeFallbackPdfFile(outFile: File, book: GeneratedStorybook) {
        fun escapePdfText(raw: String): String {
            val ascii = buildString(raw.length) {
                for (ch in raw) {
                    if (ch.code in 32..126) append(ch) else if (ch == '\n' || ch == '\r') append(' ')
                }
            }.trim()
            return ascii
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)")
        }

        fun wrapLines(text: String, maxChars: Int = 68): List<String> {
            val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return listOf("")
            val lines = ArrayList<String>()
            var current = StringBuilder()
            for (word in words) {
                if (current.isEmpty()) {
                    current.append(word)
                } else if (current.length + 1 + word.length <= maxChars) {
                    current.append(' ').append(word)
                } else {
                    lines.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return lines
        }

        // Objects:
        // 1: Catalog
        // 2: Pages
        // 3: Helvetica Font
        // For each page i in 0 until totalPages:
        //   pageObjId = 4 + i * 2
        //   contentObjId = 5 + i * 2
        val pageStreams = ArrayList<String>(book.pages.size + 1)
        pageStreams.add(
            buildString {
                append("BT\n/F1 22 Tf\n72 740 Td\n(${escapePdfText(book.title.take(64))}) Tj\n")
                append("/F1 13 Tf\n0 -36 Td\n(LifeBuddy Illustrated Storybook - ${book.pages.size} Pages) Tj\n")
                append("0 -24 Td\n(Starring ${escapePdfText(book.childName)} and ${escapePdfText(book.mascotName)}) Tj\n")
                append("0 -24 Td\n(Art Style: ${escapePdfText(book.artStyle.label)}) Tj\nET\n")
            }
        )
        book.pages.forEach { page ->
            val wrapped = wrapLines(page.narrationText, maxChars = 68).take(16)
            pageStreams.add(
                buildString {
                    append("BT\n/F1 12 Tf\n56 770 Td\n(${escapePdfText(book.title.take(48))} - Page ${page.pageNumber} of ${book.pages.size}) Tj\n")
                    append("/F1 15 Tf\n0 -42 Td\n")
                    wrapped.forEachIndexed { idx, line ->
                        if (idx > 0) append("0 -22 Td\n")
                        append("(${escapePdfText(line)}) Tj\n")
                    }
                    append("ET\n")
                }
            )
        }

        val totalPages = pageStreams.size
        val pageIds = (0 until totalPages).map { 4 + it * 2 }
        val objects = ArrayList<Pair<Int, String>>(3 + totalPages * 2)
        objects.add(1 to "<< /Type /Catalog /Pages 2 0 R >>")
        objects.add(2 to "<< /Type /Pages /Kids [${pageIds.joinToString(" ") { "$it 0 R" }}] /Count $totalPages >>")
        objects.add(3 to "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>")
        pageStreams.forEachIndexed { idx, streamBody ->
            val pageObj = 4 + idx * 2
            val contentObj = pageObj + 1
            val streamBytes = streamBody.toByteArray(Charsets.US_ASCII)
            objects.add(
                pageObj to "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH_PT $PAGE_HEIGHT_PT] /Resources << /Font << /F1 3 0 R >> >> /Contents $contentObj 0 R >>"
            )
            objects.add(
                contentObj to "<< /Length ${streamBytes.size} >>\nstream\n$streamBody\nendstream"
            )
        }

        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = IntArray(objects.size + 1)
        for ((objId, body) in objects) {
            offsets[objId] = sb.length
            sb.append("$objId 0 obj\n$body\nendobj\n")
        }
        val xrefOffset = sb.length
        sb.append("xref\n0 ${objects.size + 1}\n")
        sb.append("0000000000 65535 f \n")
        for (objId in 1..objects.size) {
            sb.append("%010d 00000 n \n".format(offsets[objId]))
        }
        sb.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n")

        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { fos ->
            fos.write(sb.toString().toByteArray(Charsets.US_ASCII))
        }
    }

    fun savePdfToDownloads(context: Context, book: GeneratedStorybook): Result<String> {
        val exported = exportStorybookToPdf(context, book)
        val sourceFile = exported.getOrNull()
            ?: return Result.failure(exported.exceptionOrNull() ?: IllegalStateException("PDF generation failed"))

        val safeTitle = book.title
            .replace(Regex("[^A-Za-z0-9 _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .ifBlank { "LifeBuddy_Storybook" }
            .take(40)
        val displayName = "${safeTitle}_${book.pages.size}p.pdf"

        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val mediaResult = runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                        put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/LifeBuddy")
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                    val resolver = context.contentResolver
                    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        ?: error("MediaStore Downloads insert returned null")
                    try {
                        resolver.openOutputStream(uri)?.use { out ->
                            sourceFile.inputStream().use { input -> input.copyTo(out) }
                        } ?: error("Could not open Downloads output stream")
                        values.clear()
                        values.put(MediaStore.Downloads.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                        "Saved \"$displayName\" to Downloads/LifeBuddy."
                    } catch (e: Exception) {
                        runCatching { resolver.delete(uri, null, null) }
                        throw e
                    }
                }
                if (mediaResult.isSuccess) {
                    return Result.success(mediaResult.getOrThrow())
                }
            }
            val downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?.let { File(it, "LifeBuddy").apply { mkdirs() } }
                ?: File(context.filesDir, "downloads/LifeBuddy").apply { mkdirs() }
            val destFile = File(downloadsDir, displayName)
            sourceFile.copyTo(destFile, overwrite = true)
            Result.success("Saved \"$displayName\" to LifeBuddy Downloads.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving PDF to Downloads", e)
            Result.failure(e)
        }
    }

    fun ensurePrebuiltBooksSeeded(
        context: Context,
        existingBooks: List<GeneratedStorybook>,
        childName: String,
        mascotName: String
    ): List<GeneratedStorybook>? {
        val existingIds = existingBooks.map { it.id }.toSet()
        val missingSpecs = prebuiltPaintedBookSpecs.filter { it.id !in existingIds }
        if (missingSpecs.isEmpty()) return null

        val safeChild = childName.trim().ifBlank { "Buddy" }
        val safeMascot = mascotName.trim().ifBlank { "Sprout" }
        val seededBooks = missingSpecs.mapIndexed { idx, spec ->
            val safeBookDir = spec.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val bookDir = File(context.filesDir, "storybooks/$safeBookDir").apply { mkdirs() }
            val artFile = File(bookDir, "painted_cover.jpg")
            if (!artFile.exists() || artFile.length() == 0L) {
                val profile = PerformanceRuntime.currentProfile
                val bmp = BitmapMemoryHelper.decodeSampledBitmapFromResource(
                    resources = context.resources,
                    resId = spec.drawableResId,
                    maxDimPx = profile.maxStorybookPageDimPx,
                    preferRgb565 = profile.preferRgb565
                )
                if (bmp != null) {
                    val savedPath = savePageBitmap(context, spec.id, 1, bmp)
                    runCatching { File(savedPath).copyTo(artFile, overwrite = true) }
                    if (!bmp.isRecycled) bmp.recycle()
                }
            }
            val resolvedArtPath = if (artFile.exists()) artFile.absolutePath else ""
            val pages = spec.pagesText.mapIndexed { pIdx, (narrationTemplate, scenePrompt) ->
                StorybookPage(
                    pageNumber = pIdx + 1,
                    narrationText = personalizeStoryText(narrationTemplate, safeChild, safeMascot),
                    illustrationPrompt = scenePrompt,
                    localImagePath = resolvedArtPath,
                    status = if (resolvedArtPath.isNotBlank()) StorybookPageStatus.READY else StorybookPageStatus.PENDING
                )
            }
            GeneratedStorybook(
                id = spec.id,
                title = spec.title,
                ideaPrompt = spec.ideaPrompt,
                artStyle = spec.artStyle,
                targetPageCount = pages.size,
                childName = safeChild,
                mascotName = safeMascot,
                createdAtMillis = 1_700_000_000_000L + idx,
                pages = pages
            )
        }
        return existingBooks + seededBooks
    }

    fun buildSharePdfIntent(context: Context, pdfFile: File, bookTitle: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$bookTitle — LifeBuddy Storybook")
            putExtra(Intent.EXTRA_TEXT, "Read \"$bookTitle\", an illustrated LifeBuddy storybook!")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, "Save or Share Storybook PDF")
    }

    private fun drawCoverPage(canvas: Canvas, book: GeneratedStorybook) {
        val bgPaint = Paint().apply { color = Color.rgb(255, 248, 236) }
        canvas.drawRect(0f, 0f, PAGE_WIDTH_PT.toFloat(), PAGE_HEIGHT_PT.toFloat(), bgPaint)

        val borderPaint = Paint().apply {
            color = Color.rgb(198, 224, 206)
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(24f, 24f, PAGE_WIDTH_PT - 24f, PAGE_HEIGHT_PT - 24f), 28f, 28f, borderPaint)

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(47, 111, 78)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "LIFEBUDDY ILLUSTRATED STORYBOOK • ${book.pages.size} PAGES",
            PAGE_WIDTH_PT / 2f,
            78f,
            badgePaint
        )

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 49, 43)
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titleLayout = StaticLayout.Builder.obtain(
            book.title,
            0,
            book.title.length,
            titlePaint,
            PAGE_WIDTH_PT - 96
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(6f, 1.1f)
            .build()
        canvas.save()
        canvas.translate(48f, 108f)
        titleLayout.draw(canvas)
        canvas.restore()

        val coverPath = book.coverImagePath
        val imageTop = 128f + titleLayout.height + 24f
        val imageBox = RectF(72f, imageTop, PAGE_WIDTH_PT - 72f, imageTop + 390f)
        drawRoundedBitmapOrPlaceholder(canvas, coverPath, imageBox)

        val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(79, 98, 89)
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Starring ${book.childName} & ${book.mascotName} • ${book.artStyle.label}",
            PAGE_WIDTH_PT / 2f,
            PAGE_HEIGHT_PT - 84f,
            authorPaint
        )
    }

    private fun drawStoryPage(
        canvas: Canvas,
        book: GeneratedStorybook,
        pageNumber: Int,
        totalPages: Int,
        narrationText: String,
        imagePath: String
    ) {
        val bgPaint = Paint().apply { color = Color.rgb(255, 252, 246) }
        canvas.drawRect(0f, 0f, PAGE_WIDTH_PT.toFloat(), PAGE_HEIGHT_PT.toFloat(), bgPaint)

        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 122, 111)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(book.title.take(48), 44f, 48f, headerPaint)
        headerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Page $pageNumber of $totalPages", PAGE_WIDTH_PT - 44f, 48f, headerPaint)

        val imageBox = RectF(44f, 72f, PAGE_WIDTH_PT - 44f, 482f)
        drawRoundedBitmapOrPlaceholder(canvas, imagePath, imageBox)

        val cardPaint = Paint().apply { color = Color.rgb(246, 241, 231) }
        canvas.drawRoundRect(
            RectF(44f, 508f, PAGE_WIDTH_PT - 44f, PAGE_HEIGHT_PT - 52f),
            20f,
            20f,
            cardPaint
        )

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(34, 49, 43)
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val bodyLayout = StaticLayout.Builder.obtain(
            narrationText,
            0,
            narrationText.length,
            textPaint,
            PAGE_WIDTH_PT - 128
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.15f)
            .build()
        canvas.save()
        canvas.translate(64f, 536f)
        bodyLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawRoundedBitmapOrPlaceholder(canvas: Canvas, imagePath: String, box: RectF) {
        val framePaint = Paint().apply { color = Color.rgb(233, 241, 236) }
        canvas.drawRoundRect(box, 22f, 22f, framePaint)

        if (imagePath.isBlank()) return
        val file = File(imagePath)
        if (!file.exists()) return
        val profile = PerformanceRuntime.currentProfile
        val bmp = BitmapMemoryHelper.decodeSampledBitmapFromFile(
            filePath = file.absolutePath,
            maxDimPx = profile.maxStorybookPageDimPx,
            preferRgb565 = profile.preferRgb565
        ) ?: return
        try {
            val scale = minOf(box.width() / bmp.width.toFloat(), box.height() / bmp.height.toFloat())
            val drawW = bmp.width * scale
            val drawH = bmp.height * scale
            val left = box.left + (box.width() - drawW) / 2f
            val top = box.top + (box.height() - drawH) / 2f
            canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
        } finally {
            if (!bmp.isRecycled) bmp.recycle()
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val scale = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * scale).toInt().coerceAtLeast(1),
            (h * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}
