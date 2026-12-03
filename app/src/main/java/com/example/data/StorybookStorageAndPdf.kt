package com.example.data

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
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import androidx.core.content.FileProvider
import com.example.model.GeneratedStorybook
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
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim = 900)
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
        val doc = PdfDocument()
        return try {
            val outFile = pdfFileForBook(context, book.id)

            // Cover page
            val coverInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, 1).create()
            val coverPage = doc.startPage(coverInfo)
            drawCoverPage(coverPage.canvas, book)
            doc.finishPage(coverPage)

            // Story pages 1..N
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
            Result.success(outFile)
        } catch (e: Exception) {
            Log.e(TAG, "Failed exporting storybook PDF", e)
            Result.failure(e)
        } finally {
            runCatching { doc.close() }
        }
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
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return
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
