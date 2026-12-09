package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.FamilyDataCodecs
import com.example.data.StorybookStorageAndPdf
import com.example.model.CozyRoomState
import com.example.model.RoomViewMode
import com.example.model.STORYBOOK_PAGE_COUNT_OPTIONS
import com.example.model.StorybookArtStyle
import com.example.model.StorybookPageStatus
import com.example.model.prebuiltPaintedBookSpecs
import com.example.viewmodel.BuddyAiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StorybookAndRoomRobolectricTest {

    @Test
    fun `storybook outline parser offline codecs pdf export and room 2d 3d mode round-trip cleanly`() {
        assertEquals(listOf(12, 15, 20, 24, 30), STORYBOOK_PAGE_COUNT_OPTIONS)
        assertEquals(4, prebuiltPaintedBookSpecs.size)
        assertEquals(StorybookArtStyle.WATERCOLOR, StorybookArtStyle.fromId("UNKNOWN"))
        assertEquals(StorybookPageStatus.PENDING, StorybookPageStatus.fromRaw("UNKNOWN"))

        // Short partial script is safely padded up to 10..20 target pages
        val partialJson = """
            {
              "title": "Marshmallow Moon Picnic",
              "pages": [
                {"pageNumber": 1, "narrationText": "Maya packed a sparkling water bottle.", "illustrationPrompt": "Maya with water bottle"},
                {"pageNumber": 2, "narrationText": "Sprout hopped into the rainbow pillow rocket!", "illustrationPrompt": "Sprout inside rainbow rocket"}
              ]
            }
        """.trimIndent()
        val parsed = BuddyAiViewModel.parseStorybookOutlineJson(
            jsonText = partialJson,
            ideaPrompt = "Marshmallow moon picnic",
            targetPages = 12,
            artStyle = StorybookArtStyle.CLAY_3D,
            childName = "Maya",
            mascotName = "Sprout",
            nowMillis = 123456L
        )
        assertEquals("book_123456", parsed.id)
        assertEquals("Marshmallow Moon Picnic", parsed.title)
        assertEquals(12, parsed.pages.size)
        assertEquals(StorybookArtStyle.CLAY_3D, parsed.artStyle)
        assertEquals(0, parsed.readyIllustrationsCount)
        assertTrue(parsed.hasPendingOrFailedIllustrations)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleBitmap = Bitmap.createBitmap(120, 90, Bitmap.Config.ARGB_8888)
        val savedImagePath = StorybookStorageAndPdf.savePageBitmap(
            context = context,
            bookId = parsed.id,
            pageNumber = 1,
            bitmap = sampleBitmap
        )
        sampleBitmap.recycle()

        val updatedBook = parsed.copy(
            pages = parsed.pages.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(localImagePath = savedImagePath, status = StorybookPageStatus.READY)
                } else p
            }
        )
        assertEquals(1, updatedBook.readyIllustrationsCount)
        assertEquals(savedImagePath, updatedBook.coverImagePath)

        // Storybook offline DataStore codec round-trip
        val encodedBooks = FamilyDataCodecs.encodeStorybooksJson(listOf(updatedBook))
        val decodedBooks = FamilyDataCodecs.decodeStorybooksJson(encodedBooks)
        assertEquals(1, decodedBooks.size)
        assertEquals(updatedBook.title, decodedBooks.first().title)
        assertEquals(12, decodedBooks.first().pages.size)
        assertEquals(StorybookPageStatus.READY, decodedBooks.first().pages.first().status)
        assertEquals(savedImagePath, decodedBooks.first().pages.first().localImagePath)

        val bedtimeBridge = updatedBook.toBedtimeStory()
        assertEquals(12, bedtimeBridge.paragraphs.size)
        assertTrue(bedtimeBridge.paragraphs.first().contains("Maya packed a sparkling water bottle."))

        // PDF storage path, FileProvider share intent, and offline file cleanup
        val targetPdf = StorybookStorageAndPdf.pdfFileForBook(context, updatedBook.id)
        targetPdf.writeText("%PDF-1.4\n")
        val chooserIntent = StorybookStorageAndPdf.buildSharePdfIntent(context, targetPdf, updatedBook.title)
        assertEquals(android.content.Intent.ACTION_CHOOSER, chooserIntent.action)
        assertTrue(targetPdf.exists())
        StorybookStorageAndPdf.deleteBookFiles(context, updatedBook.id)
        assertTrue(!targetPdf.exists())
        assertTrue(!java.io.File(savedImagePath).exists())

        // Cozy Room 2D / 3D toggle persistence round-trip
        assertEquals(RoomViewMode.VIEW_3D, RoomViewMode.fromRaw("UNKNOWN"))
        val room2d = CozyRoomState(viewMode = RoomViewMode.VIEW_2D)
        val encodedRoom = FamilyDataCodecs.encodeCozyRoomStateJson(room2d)
        val decodedRoom = FamilyDataCodecs.decodeCozyRoomStateJson(encodedRoom)
        assertNotNull(decodedRoom)
        assertEquals(RoomViewMode.VIEW_2D, decodedRoom!!.viewMode)
    }

    @Test
    fun `pre-painted offline books seed once and 24-page storybook outlines save cleanly to downloads`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val seeded = StorybookStorageAndPdf.ensurePrebuiltBooksSeeded(
            context = context,
            existingBooks = emptyList(),
            childName = "Leo",
            mascotName = "Pip"
        )
        assertNotNull(seeded)
        assertEquals(4, seeded!!.size)
        assertTrue(seeded.all { it.pages.size >= 12 })
        assertTrue(seeded.first().pages.first().narrationText.contains("Leo"))
        assertTrue(seeded.first().pages.first().narrationText.contains("Pip"))

        // Second call returns null once all prebuilt IDs are present
        val alreadySeeded = StorybookStorageAndPdf.ensurePrebuiltBooksSeeded(
            context = context,
            existingBooks = seeded,
            childName = "Leo",
            mascotName = "Pip"
        )
        assertEquals(null, alreadySeeded)

        // 24-page storybook outline expands cleanly and saves PDF to Downloads folder
        val outline24 = BuddyAiViewModel.parseStorybookOutlineJson(
            jsonText = """{"title": "Rainbow Orchard", "pages": [{"pageNumber": 1, "narrationText": "Leo picked sunny apples.", "illustrationPrompt": "Sunny apple orchard"}]}""",
            ideaPrompt = "Sunny apple orchard adventure",
            targetPages = 24,
            artStyle = StorybookArtStyle.WATERCOLOR,
            childName = "Leo",
            mascotName = "Pip",
            nowMillis = 98765L
        )
        assertEquals(24, outline24.pages.size)

        val pdfResult = StorybookStorageAndPdf.savePdfToDownloads(context, outline24)
        assertTrue("Expected Downloads PDF export to succeed: ${pdfResult.exceptionOrNull()}", pdfResult.isSuccess)
    }
}
