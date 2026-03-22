package com.shaobingsure.androidstrings.service

object CsvCodec {
    fun encode(rows: List<List<String>>): String {
        return rows.joinToString(separator = "\n") { row ->
            row.joinToString(separator = ",") { escape(it) }
        } + "\n"
    }

    fun decode(content: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var index = 0

        fun flushCell() {
            row += cell.toString()
            cell.setLength(0)
        }

        fun flushRow() {
            if (row.isEmpty() && cell.isEmpty()) {
                return
            }
            flushCell()
            rows += row.toList()
            row.clear()
        }

        while (index < content.length) {
            val char = content[index]
            when {
                char == '"' -> {
                    if (inQuotes && index + 1 < content.length && content[index + 1] == '"') {
                        cell.append('"')
                        index++
                    } else {
                        inQuotes = !inQuotes
                    }
                }

                char == ',' && !inQuotes -> flushCell()
                char == '\n' && !inQuotes -> flushRow()
                char == '\r' && !inQuotes -> Unit
                else -> cell.append(char)
            }
            index++
        }

        if (row.isNotEmpty() || cell.isNotEmpty()) {
            flushRow()
        }

        return rows
    }

    private fun escape(value: String): String {
        if (value.none { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            return value
        }
        return buildString {
            append('"')
            value.forEach { char ->
                if (char == '"') append("\"\"") else append(char)
            }
            append('"')
        }
    }
}
