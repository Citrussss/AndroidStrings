package com.shaobingsure.androidstrings.actions

import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.shaobingsure.androidstrings.service.TranslationTableService
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class ImportTranslationsCsvAction : AnAction() {
    private val translationService = TranslationTableService()

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val selection = ActionSupport.selectedVirtualFile(event) ?: run {
            ActionSupport.notify(project, "Please select the Android res directory or a strings XML file first.", NotificationType.WARNING)
            return
        }

        runCatching {
            val resDirectory = ActionSupport.resolveResDirectory(selection)
            val defaultFileName = selection.takeIf { !it.isDirectory && it.extension == "xml" }?.name ?: "strings.xml"
            val resourceFileName = ActionSupport.chooseResourceFileName(project, defaultFileName) ?: return
            val inputPath = ActionSupport.chooseOpenFile("csv") ?: return
            val csv = Files.readString(inputPath, StandardCharsets.UTF_8)
            val localeFiles = translationService.importTranslations(csv)
            translationService.writeImportedTranslations(resDirectory, resourceFileName, localeFiles)
            ActionSupport.refreshPath(resDirectory)
            ActionSupport.notify(project, "Translations imported into ${localeFiles.size} locale files.")
        }.onFailure { error ->
            ActionSupport.notify(project, "Import failed: ${error.message}", NotificationType.ERROR)
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = true
    }
}
