package com.example.doswriter

import android.content.Context
import com.example.doswriter.logic.DeviceProfiler
import com.example.doswriter.logic.HelpParser
import com.example.doswriter.ui.showAppMenu
import com.example.doswriter.ui.handleInternalKey
import com.example.doswriter.editor.KeyDef
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UiLanguageTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test fun templatesPreserveAllArguments() {
        val tokens = Regex("@[0-9]+")
        fun args(s: String) = tokens.findAll(s).map { it.value }.sorted().toList()
        for ((english, thai) in UiText.translations) {
            assertEquals(english, args(english), args(thai))
            assertTrue(english, thai.isNotBlank())
        }
        UiText.select(app, true)
        assertEquals("บัฟเฟอร์ 3  Save @0.txt", UiText.t("Buffer @0: @1", 3, "Save @0.txt"))
        UiText.select(app, false)
        assertEquals("Buffer 3: Save @0.txt", UiText.t("Buffer @0: @1", 3, "Save @0.txt"))
    }

    @Test fun menusSwitchAndKeepTheDocument() {
        app.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().clear().putInt("device_type", 0).commit()
        val controller = Robolectric.buildActivity(MainActivity::class.java).create()
        val activity = controller.get()
        try {
            val buffer = activity.bufferManager.getCurrentBuffer()
            buffer.insert("Save @0 น้ำ")
            val original = buffer.getCleanText()
            val menu = activity.selectionOverlay
            val titles = listOf("ไฟล์", "แก้ไข", "มุมมอง", "พื้นที่ทำงาน", "เครื่องมือ", "เครื่องพิมพ์ดีด", "เผยแพร่", "ตั้งค่า", "วิธีใช้")
            for (i in titles.indices) {
                activity.showAppMenu(i)
                assertEquals(titles[i], menu.displayedLabels.first())
                assertTrue(menu.displayedLabels.all { it.any { c -> c in 'ก'..'๛' } })
            }
            menu.hide()
            activity.handleInternalKey(KeyDef("⚙", type = "CMD", cmd = "SETTINGS"))
            assertEquals("SETTINGS", menu.getTitle())
            menu.hide()
            activity.statusText.performClick()
            assertEquals("ภาษา / LANGUAGE", menu.displayedLabels.last().uppercase())
            menu.onMenuSwipe?.invoke(-1)
            assertEquals("เผยแพร่", menu.displayedLabels.first())
            menu.onMenuSwipe?.invoke(1)
            assertEquals("ตั้งค่า", menu.displayedLabels.first())
            menu.selectIndex(8)
            menu.selectIndex(1)
            assertEquals("SETTINGS", menu.displayedLabels.first())
            assertEquals("Cursor", menu.displayedLabels[1])
            UiText.load(activity)
            assertFalse(UiText.thai)
            menu.selectIndex(8)
            menu.selectIndex(0)
            UiText.load(activity)
            assertTrue(UiText.thai)
            assertEquals("ตั้งค่า", menu.displayedLabels.first())
            assertEquals(original, buffer.getCleanText())
        } finally {
            activity.leftEditorView.renderThread?.quit()
            activity.rightEditorView.renderThread?.quit()
            controller.destroy()
        }
    }

    @Test fun helpIsAvailableInBothLanguages() {
        val parser = HelpParser(0, DeviceProfiler.DeviceInfo("A","B","C",1080,1920,34),false)
        for (file in listOf("th/PDA/DOSwriter-PDA.md", "examples/PDA/DOSwriter-PDA-001.md",
            "th/new-features/DOSwriter-Command-Syntax.md", "new-features/DOSwriter-Command-Syntax.md")) {
            app.assets.open(file).use { assertTrue(it.read() >= 0) }
        }
        for (prefix in listOf("th/", "")) {
            val raw = app.assets.open(prefix + "INSTRUCTIONS.md").bufferedReader().use { it.readText() }
            assertTrue(parser.getOverviewScreens(raw).isNotEmpty())
            assertTrue(parser.getHelpPopupScreens(raw).isNotEmpty())
            val topics = parser.getTopicList(raw)
            assertTrue(topics.size >= 36)
            if (prefix.isNotEmpty()) for (topic in topics) assertTrue(topic, parser.getSection(raw, topic).isNotBlank())
        }
    }
}
