package com.shaobingsure.androidstrings.actions

import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.shaobingsure.androidstrings.service.TranslationTableService

class ExportTranslationsCsvAction : AnAction() {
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
            val csv = translationService.exportTranslations(resDirectory, resourceFileName)
            val outputPath = ActionSupport.chooseSaveFile(resourceFileName.removeSuffix(".xml") + "-translations.csv", "csv") ?: return
            ActionSupport.writeFile(outputPath, csv)
            ActionSupport.notify(project, "Translations exported to ${outputPath.fileName}.")
        }.onFailure { error ->
            ActionSupport.notify(project, "Export failed: ${error.message}", NotificationType.ERROR)
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = true
    }
}
