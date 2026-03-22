package com.shaobingsure.androidstrings.service

import com.shaobingsure.androidstrings.model.ResourceType
import com.shaobingsure.androidstrings.model.StringResourceEntry
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.StringReader
import java.io.StringWriter
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.transform.OutputKeys
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.xml.sax.InputSource

class StringsXmlProcessor {
    fun sortXml(xml: String): String {
        val document = parse(xml)
        val resources = document.documentElement
        val sortedElements = childResourceElements(resources)
            .sortedWith(compareBy<Element> { it.tagName }.thenBy { it.getAttribute("name") })

        val sortedDocument = newDocument()
        val sortedResources = sortedDocument.createElement(resources.tagName)
        copyAttributes(resources, sortedResources)
        sortedDocument.appendChild(sortedResources)

        sortedElements.forEach { element ->
            sortedResources.appendChild(sortedDocument.importNode(element, true))
        }

        return toXml(sortedDocument)
    }

    fun exportToCsv(xml: String): String {
        val entries = parseEntries(xml)
        val rows = buildList {
            add(listOf("type", "name", "key", "value", "translatable"))
            entries.forEach { entry ->
                add(
                    listOf(
                        entry.type.name.lowercase(),
                        entry.name,
                        entry.key.orEmpty(),
                        entry.value,
                        entry.translatable?.toString().orEmpty(),
                    )
                )
            }
        }
        return CsvCodec.encode(rows)
    }

    fun importFromCsv(csv: String): String {
        val rows = CsvCodec.decode(csv)
        require(rows.isNotEmpty()) { "CSV is empty." }
        val header = rows.first().map { it.trim().lowercase() }
        require(header == listOf("type", "name", "key", "value", "translatable")) {
            "CSV header must be: type,name,key,value,translatable"
        }

        val entries = rows.drop(1)
            .filter { row -> row.any { it.isNotBlank() } }
            .map { row ->
                require(row.size >= 5) { "CSV row must contain 5 columns." }
                val type = when (row[0].trim().lowercase()) {
                    "string" -> ResourceType.STRING
                    "plurals" -> ResourceType.PLURALS
                    "string_array", "string-array" -> ResourceType.STRING_ARRAY
                    else -> error("Unsupported resource type: ${row[0]}")
                }
                val name = row[1].trim()
                require(name.isNotEmpty()) { "Resource name cannot be empty." }
                val key = row[2].trim().ifBlank { null }
                StringResourceEntry(
                    type = type,
                    name = name,
                    key = key,
                    value = row[3],
                    translatable = row[4].trim().ifBlank { null }?.toBooleanStrictOrNull(),
                )
            }

        entries.forEach { entry ->
            when (entry.type) {
                ResourceType.STRING -> Unit
                ResourceType.PLURALS -> require(!entry.key.isNullOrBlank()) {
                    "Plural resources require a quantity in the key column."
                }
                ResourceType.STRING_ARRAY -> Unit
            }
        }

        return buildXml(entries)
    }

    fun parseEntries(xml: String): List<StringResourceEntry> {
        return extractEntries(parse(xml))
    }

    fun buildXml(entries: List<StringResourceEntry>): String {
        return buildXmlDocument(entries)
    }

    private fun extractEntries(document: Document): List<StringResourceEntry> {
        val resources = document.documentElement
        return childResourceElements(resources).flatMap { element ->
            when (element.tagName) {
                "string" -> listOf(
                    StringResourceEntry(
                        type = ResourceType.STRING,
                        name = element.getAttribute("name"),
                        value = element.textContent,
                        translatable = element.getAttribute("translatable").ifBlank { null }?.toBooleanStrictOrNull(),
                    )
                )

                "plurals" -> element.getElementsByTagName("item").toElementList().map { item ->
                    StringResourceEntry(
                        type = ResourceType.PLURALS,
                        name = element.getAttribute("name"),
                        key = item.getAttribute("quantity"),
                        value = item.textContent,
                        translatable = element.getAttribute("translatable").ifBlank { null }?.toBooleanStrictOrNull(),
                    )
                }

                "string-array" -> element.getElementsByTagName("item").toElementList().mapIndexed { index, item ->
                    StringResourceEntry(
                        type = ResourceType.STRING_ARRAY,
                        name = element.getAttribute("name"),
                        key = index.toString(),
                        value = item.textContent,
                        translatable = element.getAttribute("translatable").ifBlank { null }?.toBooleanStrictOrNull(),
                    )
                }

                else -> emptyList()
            }
        }
    }

    private fun buildXmlDocument(entries: List<StringResourceEntry>): String {
        val document = newDocument()
        val resources = document.createElement("resources")
        document.appendChild(resources)

        entries.filter { it.type == ResourceType.STRING }
            .sortedBy { it.name }
            .forEach { entry ->
                resources.appendChild(document.createStringElement(entry))
            }

        entries.filter { it.type == ResourceType.PLURALS }
            .groupBy { it.name }
            .toSortedMap()
            .forEach { (_, pluralEntries) ->
                val plurals = document.createElement("plurals")
                plurals.setAttribute("name", pluralEntries.first().name)
                pluralEntries.first().translatable?.let { plurals.setAttribute("translatable", it.toString()) }
                pluralEntries.sortedBy { it.key.orEmpty() }.forEach { entry ->
                    val item = document.createElement("item")
                    item.setAttribute("quantity", entry.key.orEmpty())
                    item.textContent = entry.value
                    plurals.appendChild(item)
                }
                resources.appendChild(plurals)
            }

        entries.filter { it.type == ResourceType.STRING_ARRAY }
            .groupBy { it.name }
            .toSortedMap()
            .forEach { (_, arrayEntries) ->
                val array = document.createElement("string-array")
                array.setAttribute("name", arrayEntries.first().name)
                arrayEntries.first().translatable?.let { array.setAttribute("translatable", it.toString()) }
                arrayEntries.sortedBy { it.key?.toIntOrNull() ?: Int.MAX_VALUE }.forEach { entry ->
                    val item = document.createElement("item")
                    item.textContent = entry.value
                    array.appendChild(item)
                }
                resources.appendChild(array)
            }

        return toXml(document)
    }

    private fun Document.createStringElement(entry: StringResourceEntry): Element {
        val stringElement = createElement("string")
        stringElement.setAttribute("name", entry.name)
        entry.translatable?.let { stringElement.setAttribute("translatable", it.toString()) }
        stringElement.textContent = entry.value
        return stringElement
    }

    private fun parse(xml: String): Document {
        return documentBuilderFactory().newDocumentBuilder().parse(InputSource(StringReader(xml)))
    }

    private fun newDocument(): Document {
        return documentBuilderFactory().newDocumentBuilder().newDocument()
    }

    private fun documentBuilderFactory(): DocumentBuilderFactory {
        return DocumentBuilderFactory.newInstance().apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
            isNamespaceAware = false
            isIgnoringComments = false
            isCoalescing = true
        }
    }

    private fun childResourceElements(resources: Element): List<Element> {
        val elements = mutableListOf<Element>()
        val nodes = resources.childNodes
        for (index in 0 until nodes.length) {
            val node = nodes.item(index)
            if (node is Element) {
                elements += node
            }
        }
        return elements
    }

    private fun copyAttributes(source: Element, target: Element) {
        val attributes = source.attributes
        for (index in 0 until attributes.length) {
            val attribute = attributes.item(index)
            target.setAttribute(attribute.nodeName, attribute.nodeValue)
        }
    }

    private fun toXml(document: Document): String {
        val transformer = TransformerFactory.newInstance().apply {
            setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        }.newTransformer().apply {
            setOutputProperty(OutputKeys.INDENT, "yes")
            setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "no")
            setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4")
        }

        val writer = StringWriter()
        transformer.transform(DOMSource(document), StreamResult(writer))
        return writer.toString().trimEnd() + "\n"
    }
}

private fun org.w3c.dom.NodeList.toElementList(): List<Element> {
    val elements = mutableListOf<Element>()
    for (index in 0 until length) {
        val node = item(index)
        if (node is Element) {
            elements += node
        }
    }
    return elements
}
