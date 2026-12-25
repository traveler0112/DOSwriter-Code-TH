package com.example.doswriter.ui

import com.example.doswriter.UiText

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import com.example.doswriter.MainActivity
import com.example.doswriter.logic.*
import com.example.doswriter.editor.*
import java.util.*

internal fun MainActivity.showEditorContextMenu(x: Float, y: Float) {
    val buffer = bufferManager.getCurrentBuffer()
    val hasSel = buffer.hasSelection()
    val options = listOf(
        if (hasSel) UiText.t("Copy (Ctrl-C)") else UiText.t("Copy [No Selection]"),
        if (hasSel) UiText.t("Cut (Ctrl-X)") else UiText.t("Cut [No Selection]"),
        UiText.t("Paste (Ctrl-V)"),
        UiText.t("Select All (Ctrl-A)"),
        UiText.t("Trackball & Mouse Options"),
        UiText.t("Cancel")
    )
    selectionOverlay.show(UiText.t("Text & Trackball Actions"), options, 0, { index ->
        when(index) {
            0 -> if (hasSel) commandDispatcher.dispatch(Command.Copy)
            1 -> if (hasSel) commandDispatcher.dispatch(Command.Cut)
            2 -> commandDispatcher.dispatch(Command.Paste)
            3 -> commandDispatcher.dispatch(Command.SelectAll)
            4 -> showTrackballSettingsMenu()
        }
    }, {})
}

internal fun MainActivity.showStartupHelpMessage() {
    if (!isStartupHelpEnabled) return
    if (isRunningWizard || deviceType == -1) return

    val splashView = TextView(this).apply {
        text = UiText.t("DOSwriter\nMenus : ALT-F\nHelp  : ALT-H")
        setTextColor(android.graphics.Color.YELLOW)
        setBackgroundColor(android.graphics.Color.argb(220, 0, 0, 0))
        textSize = 28f
        setPadding(60, 60, 60, 60)
        gravity = Gravity.CENTER
        typeface = android.graphics.Typeface.MONOSPACE
    }
    editorStack.addView(splashView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
    Handler(Looper.getMainLooper()).postDelayed({
        if (splashView.parent != null) editorStack.removeView(splashView)
        if (deviceType != -1 && isStartupOverviewEnabled && isOverviewPending) {
            isOverviewPending = false
            selectionOverlay.show(UiText.t("VIEW QUICK TUTORIAL?"), listOf(UiText.t("Start"), UiText.t("Skip"), UiText.t("Don't show this again")), 0, { index ->
                if (index == 0) showQuickOverview()
                else if (index == 2) { isStartupHelpEnabled = false; saveGlobalSettings(); Toast.makeText(this, UiText.t("Startup messages disabled"), Toast.LENGTH_SHORT).show() }
            }, {})
        }
    }, 3000)
}

internal fun MainActivity.showBufferSelectionMenu() {
    val options = (0 until 8).map { i ->
        val b = bufferManager.getBufferAt(i)
        val indicator = if (b.isDirty) "*" else ""
        "B${i + 1}: ${b.fileName ?: UiText.t("Empty")}$indicator"
    }
    selectionOverlay.show(UiText.t("Select Buffer"), options, bufferManager.currentBufferIndex, { index ->
        commandDispatcher.dispatch(Command.SwitchBuffer(index))
    }, {})
}

internal fun MainActivity.showRecentFilesMenu() {
    val recents = recentFileManager.getRecentFiles()
    if (recents.isEmpty()) { showStatusToast(UiText.t("No recent files")); return }
    selectionOverlay.show(UiText.t("Recent Files"), recents.map { it.name }, 0, { index ->
        val entry = recents[index]
        if (entry.isRemote) syncManager.openRemoteFile(entry.path)
        else handleDocumentOpened(Uri.parse(entry.path))
    }, {})
}

internal fun MainActivity.showImageFolderPicker() {
    val folders = imageFolderManager.getFolders()
    if (folders.isEmpty()) { Toast.makeText(this, UiText.t("No image folders linked"), Toast.LENGTH_SHORT).show(); showImageSettingsMenu(); return }
    selectionOverlay.show(UiText.t("Select Image Folder"), folders.map { it.name }, 0, { index ->
        imageFolderManager.currentFolder = folders[index]
        showStatusToast(UiText.t("Current Image Folder: @0", folders[index].name))
        viewerFiles.clear(); viewerIndex = -1; handleOverlayCommand(Command.OverlayCancel)
    }, {})
}

internal fun MainActivity.showPdfFavoritePicker() {
    val buffer = bufferManager.getCurrentBuffer()
    if (buffer.pdfFavorites.isEmpty()) { Toast.makeText(this, UiText.t("No favorites defined"), Toast.LENGTH_SHORT).show(); return }
    val options = buffer.pdfFavorites.map { UiText.t("Page @0: @1", it.pageIndex + 1, it.identifier) }
    selectionOverlay.show(UiText.t("PDF Favorites"), options, 0, { index -> commandDispatcher.dispatch(Command.SelectPdfFavorite(index)) }, {})
}

internal fun MainActivity.showPatternCollapsePicker() {
    val buffer = bufferManager.getCurrentBuffer()
    val text = buffer.getText()
    val options = buffer.collapsePatterns.map { pattern ->
        var count = 0; var pos = text.indexOf(pattern, buffer.prefix.length, ignoreCase = true)
        while (pos != -1) { count++; pos = text.indexOf(pattern, pos + 1, ignoreCase = true) }
        val display = if (pattern.length > 25) pattern.take(25) + "..." else pattern
        "[$count] $display"
    } + listOf("---", UiText.t("Fold List"), UiText.t("Collapse All Paragraphs"), UiText.t("Expand All Paragraphs"), UiText.t("Back"))

    selectionOverlay.show(UiText.t("Pattern Collapse Manager"), options, 0, { index ->
        if (index < buffer.collapsePatterns.size) {
            val pattern = buffer.collapsePatterns[index]
            val actions = listOf(UiText.t("Collapse: @0", pattern), UiText.t("Expand this pattern"), UiText.t("[C] Copy Pattern"), UiText.t("[R] Rename Pattern"), UiText.t("[D] Delete Pattern"), UiText.t("Back"))
            selectionOverlay.show(UiText.t("Pattern Details"), actions, 0, { actionIdx ->
                when (actionIdx) {
                    0 -> { if (buffer.getLength() > bufferManager.patternCollapseLimit) Toast.makeText(this, UiText.t("Buffer too large"), Toast.LENGTH_SHORT).show() else applyCollapseToBuffer(pattern); showPatternCollapsePicker() }
                    1 -> { val other = buffer.collapsePatterns.filter { it != pattern }; buffer.clearFolds(); editorView.invalidate(); other.forEach { applyCollapseToBuffer(it) }; showPatternCollapsePicker() }
                    2 -> { (getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText(UiText.t("Pattern"), pattern)); showPatternCollapsePicker() }
                    3 -> { inputOverlay.show(UiText.t("Rename Pattern:"), pattern, { if (it.isNotEmpty()) commandDispatcher.dispatch(Command.RenameCollapsePattern(index, it)) }, { showPatternCollapsePicker() }) }
                    4 -> commandDispatcher.dispatch(Command.DeleteCollapsePattern(index))
                    else -> showPatternCollapsePicker()
                }
            }, { showPatternCollapsePicker() })
        } else if (options[index] == UiText.t("Fold List")) commandDispatcher.dispatch(Command.OpenFoldMenu)
        else if (options[index] == UiText.t("Collapse All Paragraphs")) commandDispatcher.dispatch(Command.CollapseAllParagraphs)
        else if (options[index] == UiText.t("Expand All Paragraphs")) commandDispatcher.dispatch(Command.UncollapseAll)
    }, {})
}

internal fun MainActivity.showExamplesMenu() {
    try {
        val raw = assets.open("INSTRUCTIONS.md").bufferedReader().use { it.readText() }
        val profiler = com.example.doswriter.logic.DeviceProfiler(this)
        val parser = com.example.doswriter.logic.HelpParser(deviceType, profiler.getDeviceInfo(), resources.configuration.smallestScreenWidthDp >= 600)
        
        val categorized = parser.getCategorizedExamples(raw)
        
        if (categorized.isEmpty()) {
            Toast.makeText(this, UiText.t("No examples found in Instructions"), Toast.LENGTH_LONG).show()
            return
        }

        val categories = categorized.keys.filter { it != "THUMBNAIL" }.toList()
        val options = categories.map { it.lowercase().replaceFirstChar { c -> c.uppercase() } + UiText.t(" Examples") } + UiText.t("Back")
        
        selectionOverlay.show(UiText.t("Example Categories"), options, 0, { index ->
            if (index < categories.size) {
                val cat = categories[index]
                val files = categorized[cat] ?: emptyList()
                // Use the full path for the label if it's nested, or just the name?
                // The user complained about missing files. Let's show the full relative path to be sure they are distinct.
                val fileOptions = files.map { it } + UiText.t("Back")
                
                selectionOverlay.show("${options[index]}", fileOptions, 0, { fileIdx ->
                    if (fileIdx < files.size) {
                        loadExampleFile(files[fileIdx])
                    } else {
                        showExamplesMenu()
                    }
                }, { showExamplesMenu() })
            }
        }, {})
    } catch (e: Exception) { 
        e.printStackTrace()
        Toast.makeText(this, UiText.t("Failed to load examples from Instructions"), Toast.LENGTH_LONG).show()
    }
}

internal fun MainActivity.showAppMenu(index: Int) {
    isRedirectedFromFileMenu = false
    currentAppMenuIndex = index
    val titles = listOf(UiText.t("FILE"), UiText.t("EDIT"), UiText.t("VIEW"), UiText.t("WORKSPACE"), UiText.t("TOOLS"), UiText.t("TYPEWRITER"), UiText.t("PUBLISH"), "SETTINGS", UiText.t("HELP"))
    val options = when(index) {
        0 -> listOf(UiText.t("File Browser (CTRL-ALT-F)"), UiText.t("Save (Ctrl-S)"), UiText.t("Save As (Ctrl-Shift-S)"), UiText.t("Open (Ctrl-O)"), UiText.t("Recent (Ctrl-Shift-O)"), UiText.t("Close (Ctrl-W)"), UiText.t("Close All (Ctrl-Alt-W)"), UiText.t("Exit (Ctrl-Alt-X)"))
        1 -> listOf(UiText.t("Undo (Ctrl-Z)"), UiText.t("Redo (Ctrl-Alt-Z)"), UiText.t("Cut (Ctrl-X)"), UiText.t("Copy (Ctrl-C)"), UiText.t("Paste (Ctrl-V)"), UiText.t("Select All (Ctrl-A)"), UiText.t("Find (Ctrl-F)"), UiText.t("Replace (Ctrl-R)"), UiText.t("Bookmarks (Alt-K)"), UiText.t("Macros (Ctrl-Alt-M)"), UiText.t("Unwrap Paragraphs"))
        2 -> listOf(UiText.t("Buffers (Alt-B)"), UiText.t("Workspace Layout"), UiText.t("Manuscript Viewer (Ctrl-Q)"), UiText.t("Scratchpad (Alt-9)"), UiText.t("Image Viewer (Alt-Shift-I)"), UiText.t("Margins (Ctrl-Shift-M)"), UiText.t("Markdown Render (Alt-R)"), UiText.t("Status Bar (Ctrl-H)"), UiText.t("Split Screen (Ctrl-Arrow)"))
        3 -> listOf(if (bufferManager.isTodoWorkspace) UiText.t("Main Mode") else UiText.t("ToDo Mode"))
        4 -> listOf(UiText.t("Simple Collapse (Ctrl-J)"), UiText.t("Pattern Manager (Alt-J)"), UiText.t("Recollapse (Ctrl-Shift-J)"), UiText.t("Outline Manager (Alt-O)"), UiText.t("Desktop Sync (Ctrl-D)"))
        5 -> listOf(
            UiText.t("Typewriter Active: @0", if (bufferManager.getCurrentBuffer().cursorSettings.typewriter.isEnabled) UiText.t("ON") else UiText.t("OFF")),
            UiText.t("Stationary Cursor: @0", if (bufferManager.getCurrentBuffer().cursorSettings.typewriter.isFixed) UiText.t("ON") else UiText.t("OFF")),
            UiText.t("Position: @0", UiText.t(bufferManager.getCurrentBuffer().cursorSettings.typewriter.anchor.name)),
            UiText.t("Type Guide Graphic: @0", if (bufferManager.getCurrentBuffer().cursorSettings.typewriter.showGuide) UiText.t("ON") else UiText.t("OFF")),
            UiText.t("Terminal Mode: @0", if (bufferManager.getCurrentBuffer().cursorSettings.typewriter.isTerminalMode) UiText.t("ON") else UiText.t("OFF")),
            UiText.t("Char Delay: @0ms", bufferManager.getCurrentBuffer().cursorSettings.typewriter.charDelayMs),
            UiText.t("CRLF Delay: @0ms", bufferManager.getCurrentBuffer().cursorSettings.typewriter.crlfDelayMs)
        )
        6 -> listOf(UiText.t("Standard PDF Compile"), UiText.t("Manuscript Format PDF (WYSWYG)"), UiText.t("8-in-1 Minibook (Landscape)"), UiText.t("Manuscript View Settings"))
        7 -> listOf(UiText.t("Cursor"), UiText.t("Font"), UiText.t("Margins"), UiText.t("Theme"), UiText.t("File Manager"), UiText.t("Images"), UiText.t("Advanced Features"), UiText.t("Global Settings: @0", if (isSettingsGlobal) UiText.t("ON") else UiText.t("OFF")), UiText.t("Language / ภาษา"))
        8 -> listOf(UiText.t("Quick Keyboard Shortcuts Reference"), UiText.t("Quick Tutorial"), UiText.t("Menus and Keyboard Shortcuts"), UiText.t("Virtual Keyboard Map"), UiText.t("Typewriter Demo"), UiText.t("How to Use To-Do List (PDA)"), UiText.t("About"))
        else -> emptyList()
    }
    selectionOverlay.show(titles[index], options, 0, { handleAppMenuItemClick(index, it) }, { currentAppMenuIndex = -1 })
    selectionOverlay.onMenuSwipe = { direction ->
        showAppMenu((index + direction + titles.size) % titles.size)
    }
}

internal fun MainActivity.handleAppMenuItemClick(menuIdx: Int, itemIdx: Int) {
    currentAppMenuIndex = -1
    when(menuIdx) {
        0 -> when(itemIdx) {
            0 -> commandDispatcher.dispatch(Command.OpenFileBrowser); 1 -> commandDispatcher.dispatch(Command.SaveToFile); 2 -> commandDispatcher.dispatch(Command.SaveAs); 3 -> commandDispatcher.dispatch(Command.OpenFile); 4 -> commandDispatcher.dispatch(Command.OpenRecentFiles); 5 -> commandDispatcher.dispatch(Command.CloseFile); 6 -> commandDispatcher.dispatch(Command.CloseAll); 7 -> commandDispatcher.dispatch(Command.RequestExit)
        }
        1 -> when(itemIdx) {
            0 -> commandDispatcher.dispatch(Command.Undo); 1 -> commandDispatcher.dispatch(Command.Redo); 2 -> commandDispatcher.dispatch(Command.Cut); 3 -> commandDispatcher.dispatch(Command.Copy); 4 -> commandDispatcher.dispatch(Command.Paste); 5 -> commandDispatcher.dispatch(Command.SelectAll); 6 -> commandDispatcher.dispatch(Command.OpenFind); 7 -> commandDispatcher.dispatch(Command.OpenReplace); 8 -> commandDispatcher.dispatch(Command.OpenBookmarkMenu); 9 -> commandDispatcher.dispatch(Command.OpenMacroMenu); 10 -> commandDispatcher.dispatch(Command.UnwrapParagraphs)
        }
        2 -> when(itemIdx) {
            0 -> showBufferSelectionMenu(); 1 -> commandDispatcher.dispatch(Command.OpenWorkspaceLayout); 2 -> commandDispatcher.dispatch(Command.OpenManuscriptMenu); 3 -> commandDispatcher.dispatch(Command.OpenScratchpad); 4 -> showImageFolderPicker(); 5 -> commandDispatcher.dispatch(Command.ToggleShowMargins); 6 -> commandDispatcher.dispatch(Command.ToggleMarkdownRender); 7 -> commandDispatcher.dispatch(Command.ToggleStatus); 8 -> commandDispatcher.dispatch(Command.OpenSplitMenu)
        }
        3 -> when(itemIdx) { 0 -> commandDispatcher.dispatch(Command.ToggleTodoWorkspace) }
        4 -> when(itemIdx) {
            0 -> commandDispatcher.dispatch(Command.CollapseSelection); 1 -> commandDispatcher.dispatch(Command.OpenPatternCollapsePicker); 2 -> commandDispatcher.dispatch(Command.RecollapseLastExpansion); 3 -> commandDispatcher.dispatch(Command.OpenOutlineSelection); 4 -> showSyncMenu()
        }
        5 -> {
            val settings = bufferManager.getCurrentBuffer().cursorSettings.typewriter
            when(itemIdx) {
                0 -> {
                    settings.isEnabled = !settings.isEnabled
                    bufferManager.saveBuffers()
                    if (settings.isEnabled) editorView.recenterTypewriter()
                    editorView.invalidate()
                    showAppMenu(5)
                }
                1 -> {
                    val newState = !settings.isFixed
                    for (b in bufferManager.getAllBuffers()) {
                        b.cursorSettings.typewriter.isFixed = newState
                    }
                    bufferManager.saveBuffers()
                    if (settings.isEnabled) editorView.recenterTypewriter()
                    editorView.invalidate()
                    showAppMenu(5)
                }
                2 -> showTypewriterPositionMenu()
                3 -> {
                    val newState = !settings.showGuide
                    for (b in bufferManager.getAllBuffers()) {
                        b.cursorSettings.typewriter.showGuide = newState
                    }
                    bufferManager.saveBuffers()
                    editorView.invalidate()
                    showAppMenu(5)
                }
                4 -> {
                    val newState = !settings.isTerminalMode
                    for (b in bufferManager.getAllBuffers()) {
                        b.cursorSettings.typewriter.isTerminalMode = newState
                    }
                    bufferManager.saveBuffers()
                    if (settings.isEnabled) editorView.recenterTypewriter()
                    showAppMenu(5)
                }
                5 -> showTypewriterDelayMenu()
                6 -> showTypewriterCrlfDelayMenu()
            }
        }
        6 -> when(itemIdx) {
            0 -> { currentPdfFormat = 0; commandDispatcher.dispatch(Command.InstantPdf) }; 1 -> { currentPdfFormat = 1; commandDispatcher.dispatch(Command.InstantPdf) }; 2 -> { currentPdfFormat = 2; commandDispatcher.dispatch(Command.InstantPdf) }; 3 -> showManuscriptSettingsMenu()
        }
        7 -> when(itemIdx) {
            0 -> showCursorMenu(); 1 -> showFontSettingsMenu(); 2 -> showMarginSettingsMenu(); 3 -> showThemeSettingsMenu(); 4 -> showFileManagerSettingsMenu(); 5 -> showImageSettingsMenu(); 6 -> showAdvancedFeaturesMenu(); 7 -> { isSettingsGlobal = !isSettingsGlobal; if (isSettingsGlobal) { bufferManager.applyCurrentSettingsToAll(); refreshActiveViews() }; saveGlobalSettings(); showAppMenu(7) }; 8 -> showLanguageMenu()
        }
        8 -> when(itemIdx) { 0 -> showHelpPopup(); 1 -> showQuickOverview(); 2 -> showTopicNavigationMenu(); 3 -> showVirtualKeyboardAssignmentsMenu(); 4 -> runTypewriterDemo(); 5 -> showHelpFile("PDA/DOSwriter-PDA.md"); 6 -> commandDispatcher.dispatch(Command.ShowAbout) }
    }
}

internal fun MainActivity.showScriptingMenu() {
    selectionOverlay.show(UiText.t("SCRIPTING"), listOf(UiText.t("Run Script (Ctrl-F8)"), UiText.t("Stop Script (Ctrl-Alt-F8)"), UiText.t("Script Syntax"), UiText.t("Scripting Settings")), 0, {
        when(it) {
            0 -> commandDispatcher.dispatch(Command.RunScript); 1 -> commandDispatcher.dispatch(Command.StopScript); 2 -> showHelpFile("new-features/DOSwriter-Command-Syntax.md"); 3 -> showScriptingEngineSettingsMenu()
        }
    }, { showAppMenu(4) })
}

internal fun MainActivity.showLanguageMenu() {
    selectionOverlay.show(UiText.t("Language / ภาษา"), listOf("ไทย", "English"),
        if (UiText.thai) 0 else 1, { index ->
            UiText.select(this, index == 0)
            updateStatusImmediate()
            leftEditorView.invalidate()
            rightEditorView.invalidate()
            internalKeyboardView.invalidate()
            showAppMenu(7)
        }, { showAppMenu(7) })
}
