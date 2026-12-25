package com.example.doswriter.ui

import com.example.doswriter.UiText

import android.widget.Toast
import com.example.doswriter.MainActivity
import com.example.doswriter.logic.Command

internal fun MainActivity.showRemoteFilePicker(currentPath: String, onCancel: () -> Unit, onFileSelected: (String) -> Unit) {
    syncManager.fetchRemoteFileList(currentPath) { items ->
        if (items.isEmpty() && currentPath == ".") {
            Toast.makeText(this, UiText.t("No files found on server"), Toast.LENGTH_SHORT).show()
            onCancel()
            return@fetchRemoteFileList
        }

        val displayList = mutableListOf<String>()
        if (currentPath != ".") displayList.add(UiText.t(".. [BACK]"))
        
        items.forEach { 
            val prefix = if (it.isDir) UiText.t("[DIR] ") else ""
            displayList.add("$prefix${it.name}")
        }

        selectionOverlay.show(UiText.t("Remote File Picker"), displayList, 0, { index ->
            val adjustedIndex = if (currentPath != ".") index - 1 else index
            if (currentPath != "." && index == 0) {
                val parent = currentPath.substringBeforeLast("/", ".")
                showRemoteFilePicker(parent, onCancel, onFileSelected)
            } else {
                val item = items[adjustedIndex]
                if (item.isDir) {
                    showRemoteFilePicker(item.path, onCancel, onFileSelected)
                } else {
                    onFileSelected(item.path)
                }
            }
        }, onCancel)
    }
}

internal fun MainActivity.showPdfFavoriteAddInput() {
    val current = editorView.getCurrentPdfPage() + 1
    inputOverlay.show(UiText.t("Add Favorite for Page @0:", current), "", { input ->
        if (input.isNotEmpty()) {
            commandDispatcher.dispatch(Command.AddPdfFavoriteNamed(input))
        }
    }, {})
}

internal fun MainActivity.showPatternCollapseInput() {
    inputOverlay.show(UiText.t("Enter Collapse Pattern (up to 80 chars):"), "", { input ->
        if (input.isNotEmpty()) {
            commandDispatcher.dispatch(Command.AddCollapsePattern(input))
        }
    }, {})
}
