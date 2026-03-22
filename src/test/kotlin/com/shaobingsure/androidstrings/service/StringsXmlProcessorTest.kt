package com.shaobingsure.androidstrings.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import java.nio.file.Files

class StringsXmlProcessorTest {
    private val processor = StringsXmlProcessor()
    private val translationService = TranslationTableService(processor)

    @Test
    fun `sorts resources by tag and name`() {
        val input = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources translatable="false">
                <string name="welcome">Welcome</string>
                <string name="app_name">Demo</string>
                <plurals name="cats">
                    <item quantity="other">%d cats</item>
                </plurals>
            </resources>
        """.trimIndent()

        val output = processor.sortXml(input)

        assertTrue(output.contains("""<resources translatable="false">"""))
        assertTrue(output.indexOf("plurals") < output.indexOf("app_name"))
        assertTrue(output.indexOf("app_name") < output.indexOf("welcome"))
        assertFalse(output.contains("<resources>\n        \n"))
    }

    @Test
    fun `exports and imports csv`() {
        val xml = """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <string name="app_name" translatable="false">Demo</string>
                <plurals name="days">
                    <item quantity="one">%d day</item>
                    <item quantity="other">%d days</item>
                </plurals>
                <string-array name="planets">
                    <item>Mercury</item>
                    <item>Venus</item>
                </string-array>
            </resources>
        """.trimIndent()

        val csv = processor.exportToCsv(xml)
        val roundTripXml = processor.importFromCsv(csv)

        assertTrue(csv.contains("string,app_name,,Demo,false"))
        assertTrue(csv.contains("plurals,days,one,%d day,"))
        assertTrue(csv.contains("string_array,planets,1,Venus,"))
        assertTrue(roundTripXml.contains("""<string name="app_name" translatable="false">Demo</string>"""))
        assertTrue(roundTripXml.contains("""<plurals name="days">"""))
        assertTrue(roundTripXml.contains("""<string-array name="planets">"""))
    }

    @Test
    fun `csv codec preserves commas and quotes`() {
        val csv = CsvCodec.encode(
            listOf(
                listOf("type", "name", "key", "value", "translatable"),
                listOf("string", "title", "", """He said "hello", loudly""", ""),
            )
        )

        val rows = CsvCodec.decode(csv)

        assertEquals("""He said "hello", loudly""", rows[1][3])
    }

    @Test
    fun `exports and imports multilingual csv`() {
        val resDir = Files.createTempDirectory("android-strings-test")
        val defaultDir = Files.createDirectories(resDir.resolve("values"))
        val zhDir = Files.createDirectories(resDir.resolve("values-zh-rCN"))
        val enDir = Files.createDirectories(resDir.resolve("values-en"))

        Files.writeString(
            defaultDir.resolve("strings.xml"),
            """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <string name="app_name">演示</string>
                    <string name="welcome">欢迎</string>
                    <plurals name="days">
                        <item quantity="one">%d 天</item>
                        <item quantity="other">%d 天</item>
                    </plurals>
                </resources>
            """.trimIndent()
        )
        Files.writeString(
            zhDir.resolve("strings.xml"),
            """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <string name="app_name">演示 中文</string>
                    <string name="welcome">欢迎你</string>
                </resources>
            """.trimIndent()
        )
        Files.writeString(
            enDir.resolve("strings.xml"),
            """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <string name="app_name">Demo</string>
                    <string name="welcome">Welcome</string>
                    <plurals name="days">
                        <item quantity="one">%d day</item>
                        <item quantity="other">%d days</item>
                    </plurals>
                </resources>
            """.trimIndent()
        )

        val csv = translationService.exportTranslations(resDir, "strings.xml")

        assertTrue(csv.contains("type,name,key,translatable,default,en,zh-rCN"))
        assertTrue(csv.contains("string,app_name,,,演示,Demo,演示 中文"))
        assertTrue(csv.contains("plurals,days,other,,%d 天,%d days,"))

        val imported = translationService.importTranslations(csv)

        assertEquals(3, imported.size)
        assertTrue(imported.first { it.locale == "en" }.entries.any { it.name == "welcome" && it.value == "Welcome" })

        val rewrittenCsv = csv.replace("Welcome", "Welcome back").replace("演示 中文", "简体中文")
        translationService.writeImportedTranslations(resDir, "strings.xml", translationService.importTranslations(rewrittenCsv))

        val enXml = Files.readString(enDir.resolve("strings.xml"))
        val zhXml = Files.readString(zhDir.resolve("strings.xml"))
        assertTrue(enXml.contains("Welcome back"))
        assertTrue(zhXml.contains("简体中文"))
        assertFalse(zhXml.contains("%d days"))
    }
}
