package com.adam.storageorganizer.utils.importer

import java.io.InputStream

object CsvReader {

    data class Row(
        val name: String,
        val status: String?,     // "in_storage" | "in_use" (defaults later)
    )

    fun parse(stream: InputStream): List<Row> {
        val reader = stream.bufferedReader()
        val lines = reader.readLines()
        if (lines.isEmpty()) return emptyList()

        val headers = splitCsv(lines.first()).map { it.trim().lowercase() }
        fun get(row: List<String>, key: String): String? {
            val idx = headers.indexOf(key)
            if (idx < 0) return null
            return row.getOrNull(idx)?.trim()?.takeIf { it.isNotEmpty() }
        }

        return lines.drop(1).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val row = splitCsv(line)
            val name = get(row, "name") ?: return@mapNotNull null
            Row(
                name = name,
                status = get(row, "status"),
            )
        }
    }

    /** Splits CSV line respecting quotes and escaped quotes ("") */
    private fun splitCsv(s: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < s.length && s[i + 1] == '"') {
                        sb.append('"'); i++
                    } else inQuotes = !inQuotes
                }

                c == ',' && !inQuotes -> {
                    out += sb.toString(); sb.clear()
                }

                else -> sb.append(c)
            }
            i++
        }
        out += sb.toString()
        return out
    }
}