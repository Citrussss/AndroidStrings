package com.shaobingsure.androidstrings.actions

import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.shaobingsure.androidstrings.service.StringsXmlProcessor

class ExportStringsCsvAction : AnAction() {
    private val processor = StringsXmlProcessor()

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val file = ActionSupport.currentXmlFile(event) ?: run {
            ActionSupport.notify(project, "Please open a strings.xml file first.", NotificationType.WARNING)
            return
        }

        runCatching {
            val csv = processor.exportToCsv(ActionSupport.readCurrentFileContent(file))
            val outputPath = ActionSupport.chooseSaveFile(file.nameWithoutExtension + ".csv", "csv") ?: return
            ActionSupport.writeFile(outputPath, csv)
            ActionSupport.notify(project, "CSV exported to ${outputPath.fileName}.")
        }.onFailure { error ->
            ActionSupport.notify(project, "Export failed: ${error.message}", NotificationType.ERROR)
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = ActionSupport.currentXmlFile(event) != null
    }
}
