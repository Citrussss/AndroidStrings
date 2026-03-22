package com.shaobingsure.androidstrings.actions

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VirtualFile
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

internal object ActionSupport {
    fun notify(project: Project?, content: String, type: NotificationType = NotificationType.INFORMATION) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup("Android Strings Tools")
            .createNotification(content, type)
            .notify(project)
    }

    fun currentXmlFile(event: AnActionEvent): VirtualFile? {
        val file = event.getData(CommonDataKeys.VIRTUAL_FILE)
        return file?.takeIf { it.extension == "xml" }
    }

    fun selectedVirtualFile(event: AnActionEvent): VirtualFile? {
        return event.getData(CommonDataKeys.VIRTUAL_FILE)
    }

    fun readCurrentFileContent(file: VirtualFile): String {
        val document = FileDocumentManager.getInstance().getDocument(file)
        return document?.text ?: String(file.contentsToByteArray(), file.charset)
    }

    fun replaceCurrentFile(project: Project, file: VirtualFile, content: String) {
        val document = FileDocumentManager.getInstance().getDocument(file) ?: return
        WriteCommandAction.runWriteCommandAction(project) {
            document.setText(content)
            FileDocumentManager.getInstance().saveDocument(document)
        }
    }

    fun chooseSaveFile(defaultName: String, extension: String): Path? {
        val chooser = JFileChooser().apply {
            dialogTitle = "Choose output file"
            selectedFile = java.io.File(defaultName)
            fileFilter = FileNameExtensionFilter(extension.uppercase(), extension)
        }
        return if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile.toPath()
        } else {
            null
        }
    }

    fun chooseOpenFile(extension: String): Path? {
        val chooser = JFileChooser().apply {
            dialogTitle = "Choose input file"
            fileFilter = FileNameExtensionFilter(extension.uppercase(), extension)
        }
        return if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            chooser.selectedFile.toPath()
        } else {
            null
        }
    }

    fun writeFile(path: Path, content: String) {
        path.parent?.let { Files.createDirectories(it) }
        Files.writeString(path, content, StandardCharsets.UTF_8)
        LocalFileSystem.getInstance().refreshAndFindFileByNioFile(path)
    }

    fun findResDirectory(file: VirtualFile): Path {
        val valuesDirectory = file.parent ?: error("Selected file has no parent directory.")
        val resDirectory = valuesDirectory.parent ?: error("Selected file is not inside an Android res directory.")
        return Path.of(resDirectory.path)
    }

    fun resolveResDirectory(selection: VirtualFile): Path {
        return when {
            selection.isDirectory && selection.name == "res" -> Path.of(selection.path)
            selection.extension == "xml" -> findResDirectory(selection)
            else -> error("Please select the Android res directory or a strings XML file inside it.")
        }
    }

    fun chooseResourceFileName(project: Project?, defaultName: String = "strings.xml"): String? {
        val value = Messages.showInputDialog(
            project,
            "Enter the resource file name inside the res/values* folders:",
            "Resource File Name",
            null,
            defaultName,
            null,
        )
        return value?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun refreshPath(path: Path) {
        LocalFileSystem.getInstance().refreshAndFindFileByNioFile(path)
    }
}
