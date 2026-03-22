package com.shaobingsure.androidstrings.service

import com.shaobingsure.androidstrings.model.LocaleStringsFile
import com.shaobingsure.androidstrings.model.ResourceType
import com.shaobingsure.androidstrings.model.StringResourceEntry
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.exists
import kotlin.io.path.isDirectory
import kotlin.io.path.name

class TranslationTableService(
    private val processor: StringsXmlProcessor = StringsXmlProcessor(),
) {
    fun exportTranslations(resDirectory: Path, fileName: String): String {
        val localeFiles = collectLocaleFiles(resDirectory, fileName)
        require(localeFiles.isNotEmpty()) { "No matching resource files found for $fileName." }

        val locales = localeFiles.map { it.locale }
        val rowMap = linkedMapOf<TranslationKey, MutableTranslationRow>()

        localeFiles.forEach { localeFile ->
            localeFile.entries.forEach { entry ->
                val key = TranslationKey(entry.type, entry.name, entry.key)
                val row = rowMap.getOrPut(key) {
                    MutableTranslationRow(
                        type = entry.type,
                        name = entry.name,
                        key = entry.key,
                        translatable = entry.translatable,
                    )
                }
                if (row.translatable == null) {
                    row.translatable = entry.translatable
                }
                row.valuesByLocale[localeFile.locale] = entry.value
            }
        }

        val rows = buildList {
            add(listOf("type", "name", "key", "translatable") + locales)
            rowMap.values
                .sortedWith(compareBy<MutableTranslationRow> { it.type.name }.thenBy { it.name }.thenBy { it.key.orEmpty() })
                .forEach { row ->
                    add(
                        listOf(
                            row.type.name.lowercase(),
                            row.name,
                            row.key.orEmpty(),
                            row.translatable?.toString().orEmpty(),
                        ) + locales.map { locale -> row.valuesByLocale[locale].orEmpty() }
                    )
                }
        }

        return CsvCodec.encode(rows)
    }

    fun importTranslations(csv: String): List<LocaleStringsFile> {
        val rows = CsvCodec.decode(csv)
        require(rows.isNotEmpty()) { "CSV is empty." }

        val header = rows.first()
        require(header.size >= 5) { "CSV header must include at least one locale column." }
        val fixedHeader = header.take(4).map { it.trim().lowercase() }
        require(fixedHeader == listOf("type", "name", "key", "translatable")) {
            "CSV header must start with: type,name,key,translatable"
        }

        val locales = header.drop(4).map { it.trim() }
        require(locales.isNotEmpty()) { "CSV must include at least one locale column." }
        require(locales.distinct().size == locales.size) { "Locale columns must be unique." }

        val entriesByLocale = linkedMapOf<String, MutableList<StringResourceEntry>>()
        locales.forEach { locale ->
            require(locale.isNotEmpty()) { "Locale column name cannot be empty." }
            entriesByLocale[locale] = mutableListOf()
        }

        rows.drop(1)
            .filter { row -> row.any { it.isNotBlank() } }
            .forEach { row ->
                require(row.size >= 4 + locales.size) {
                    "CSV row must contain ${4 + locales.size} columns."
                }

                val type = parseType(row[0])
                val name = row[1].trim()
                require(name.isNotEmpty()) { "Resource name cannot be empty." }
                val key = row[2].trim().ifBlank { null }
                val translatable = row[3].trim().ifBlank { null }?.toBooleanStrictOrNull()

                if (type == ResourceType.PLURALS) {
                    require(!key.isNullOrBlank()) { "Plural resources require a quantity in the key column." }
                }

                locales.forEachIndexed { index, locale ->
                    val value = row[index + 4]
                    if (value.isBlank()) return@forEachIndexed
                    entriesByLocale.getValue(locale) += StringResourceEntry(
                        type = type,
                        name = name,
                        key = key,
                        value = value,
                        translatable = translatable,
                    )
                }
            }

        return locales.map { locale ->
            LocaleStringsFile(locale = locale, entries = entriesByLocale.getValue(locale))
        }
    }

    fun writeImportedTranslations(resDirectory: Path, fileName: String, localeFiles: List<LocaleStringsFile>) {
        localeFiles.forEach { localeFile ->
            val qualifier = if (localeFile.locale == DEFAULT_LOCALE) "values" else "values-${localeFile.locale}"
            val target = resDirectory.resolve(qualifier).resolve(fileName)
            val xml = processor.buildXml(localeFile.entries)
            Files.createDirectories(target.parent)
            Files.writeString(target, xml, StandardCharsets.UTF_8)
        }
    }

    private fun collectLocaleFiles(resDirectory: Path, fileName: String): List<LocaleStringsFile> {
        require(resDirectory.exists() && resDirectory.isDirectory()) { "Resource directory does not exist: $resDirectory" }

        val localeFiles = mutableListOf<LocaleStringsFile>()
        Files.newDirectoryStream(resDirectory).use { children ->
            children.forEach { valuesDir ->
                if (!valuesDir.isDirectory() || !valuesDir.name.startsWith("values")) {
                    return@forEach
                }

                val targetFile = valuesDir.resolve(fileName)
                if (!targetFile.exists()) {
                    return@forEach
                }

                val locale = qualifierToLocale(valuesDir.name)
                val content = Files.readString(targetFile, StandardCharsets.UTF_8)
                localeFiles += LocaleStringsFile(locale = locale, entries = processor.parseEntries(content))
            }
        }
        return localeFiles.sortedBy { localeFile ->
            if (localeFile.locale == DEFAULT_LOCALE) "" else localeFile.locale
        }
    }

    private fun qualifierToLocale(directoryName: String): String {
        return if (directoryName == "values") DEFAULT_LOCALE else directoryName.removePrefix("values-")
    }

    private fun parseType(raw: String): ResourceType {
        return when (raw.trim().lowercase()) {
            "string" -> ResourceType.STRING
            "plurals" -> ResourceType.PLURALS
            "string_array", "string-array" -> ResourceType.STRING_ARRAY
            else -> error("Unsupported resource type: $raw")
        }
    }

    private data class TranslationKey(
        val type: ResourceType,
        val name: String,
        val key: String?,
    )

    private data class MutableTranslationRow(
        val type: ResourceType,
        val name: String,
        val key: String?,
        var translatable: Boolean?,
        val valuesByLocale: MutableMap<String, String> = linkedMapOf(),
    )

    companion object {
        const val DEFAULT_LOCALE = "default"
    }
}
