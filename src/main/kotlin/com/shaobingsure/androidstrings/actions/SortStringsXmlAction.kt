package com.shaobingsure.androidstrings.actions

import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.shaobingsure.androidstrings.service.StringsXmlProcessor

class SortStringsXmlAction : AnAction() {
    private val processor = StringsXmlProcessor()

    override fun actionPerformed(event: AnActionEvent) {
        val project = event.project ?: return
        val file = ActionSupport.currentXmlFile(event) ?: run {
            ActionSupport.notify(project, "Please open a strings.xml file first.", NotificationType.WARNING)
            return
        }

        runCatching {
            val sorted = processor.sortXml(ActionSupport.readCurrentFileContent(file))
            ActionSupport.replaceCurrentFile(project, file, sorted)
        }.onSuccess {
            ActionSupport.notify(project, "strings.xml sorted successfully.")
        }.onFailure { error ->
            ActionSupport.notify(project, "Sort failed: ${error.message}", NotificationType.ERROR)
        }
    }

    override fun update(event: AnActionEvent) {
        event.presentation.isEnabledAndVisible = true
    }
}
