package com.example.doswriter

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.doswriter.logic.ManuscriptEngine
import com.example.doswriter.model.EditorBuffer
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThaiPdfDeviceTest {
    @Test fun writeAndReopenThaiManuscript() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File.createTempFile("thai-test", ".pdf", context.cacheDir)
        try {
            val buffer = EditorBuffer(1)
            buffer.insert("น้ำผึ้ง ผู้ใหญ่ กุ้ง ปี่ ภาษาไทย ๑๒๓ ".repeat(120))
            val engine = ManuscriptEngine(context)
            val pages = engine.fullPages(buffer)
            val dims = engine.getDimensions(buffer)
            assertTrue(pages.size > 1)
            val pdf = PdfDocument()
            try {
                pages.forEachIndexed { i, slice ->
                    val page = pdf.startPage(PdfDocument.PageInfo.Builder(dims.width.toInt(), dims.height.toInt(), i + 1).create())
                    slice.draw(page.canvas, dims.margin, dims.margin)
                    pdf.finishPage(page)
                }
                file.outputStream().use { pdf.writeTo(it) }
            } finally { pdf.close() }
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { pdf ->
                assertEquals(pages.size, pdf.pageCount)
                for (i in pages.indices) pdf.openPage(i).use { page ->
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    assertTrue((0 until page.height).any { y ->
                        (0 until page.width).any { x -> Color.red(bitmap.getPixel(x, y)) < 128 }
                    })
                    bitmap.recycle()
                }
            }
        } finally {
            file.delete()
        }
    }
}
