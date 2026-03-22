package com.shaobingsure.androidstrings.actions

import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.shaobingsure.androidstrings.service.StringsXmlProcessor
import java.nio.charset.StandardCharsets
import java.nio.file.Files

class ImportStringsCsvAction : AnAction() {
    private val processor = StringsXmlProcessor()

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return

        runCatching {
            val inputPath = ActionSupport.chooseOpenFile("csv") ?: return
            val csv = Files.readString(inputPath, StandardCharsets.UTF_8)
            val xml = processor.importFromCsv(csv)
            val outputPath = ActionSupport.chooseSaveFile("strings.xml", "xml") ?: return
            ActionSupport.writeFile(outputPath, xml)
            ActionSupport.notify(project, "XML imported to ${outputPath.fileName}.")
        }.onFailure { error ->
            ActionSupport.notify(project, "Import failed: ${error.message}", NotificationType.ERROR)
        }
    }
}
