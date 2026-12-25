package com.example.doswriter

import android.graphics.*
import com.example.doswriter.logic.*
import com.example.doswriter.model.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PdfNativeTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val sample = "น้ำผึ้ง ผู้ใหญ่ กุ้ง ปี่ ญี่ปุ่น ภาษาไทย DOSwriter ๑๒๓\n"
    @Test fun paginationPreservesThaiAndWhitespace() {
        val text = "    ตัวอย่าง  2\n\n" + sample.repeat(125) + "จบ"
        val typesetter = PrintLayout(app)
        for (width in listOf(495, 174)) {
            val paint = Paint().apply { textSize = 12f }
            val layout = typesetter.layout(text, paint, width)
            val height = if (width == 495) 742 else 282
            val pages = layout.slices(height, height - 35)
            assertTrue(pages.size > 1)
            assertEquals(text, pages.joinToString("") { text.substring(it.start, it.end) })
            for (page in pages) {
                assertTrue(page.height <= height)
                for (line in page.first until page.limit) {
                    assertFalse(text.continuesThai(layout.getLineStart(line)))
                    assertTrue(layout.getLineMax(line) <= width + 1)
                }
            }
        }
    }

    @Test fun manuscriptDrawsThai() {
        val buffer = EditorBuffer(1)
        buffer.insert("บันทึกการเดินทาง\n\n" +
            "เช้าวันนี้ฉันเดินผ่านตลาดริมแม่น้ำ กลิ่นข้าวเหนียวปิ้งลอยมาตามลม " +
            "แม่ค้ากำลังจัดผลไม้ใส่ตะกร้า ข้าง ๆ กันมีน้ำผึ้งจากป่ากับกุ้งแห้งถุงเล็ก ๆ\n\n" +
            "“เที่ยวนี้ไปไหนกันจ๊ะ” คุณป้าถามพลางยื่นถุงให้ ฉันชี้ไปที่เรือซึ่งจอดรออยู่ใต้ต้นไทร\n\n" +
            "พรุ่งนี้เราจะนั่งรถไฟไปเชียงใหม่\nDOSwriter • ๑๒๓๔๕\n\n" + sample.repeat(90) + "สุดท้าย")
        buffer.manuscriptSettings.isParagraphCollapseEnabled = false
        val engine = ManuscriptEngine(app)
        val pages = engine.fullPages(buffer)
        assertEquals(pages.map { it.start }, engine.paginate(buffer).map { it.startCharIndex })
        assertEquals(buffer.getCleanText().length, pages.last().end)
        val bmp = Bitmap.createBitmap(864, 1296, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        canvas.scale(3f,3f)
        pages.first().draw(canvas,18f,18f)
        assertTrue((54..810).any { x -> (54..220).any { y -> bmp.getPixel(x,y) != Color.WHITE } })
        java.io.File("build/thai-page.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
}
