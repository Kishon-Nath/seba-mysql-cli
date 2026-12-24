package com.seba.mysqlcli.engine.formatter

import java.util.Locale

/**
 * Formats query results identically to the Windows MySQL 5.6 Command Line Client:
 * ```
 * +--------+-------------------+-------+
 * | RollNo | Name              | Class |
 * +--------+-------------------+-------+
 * |      1 | Anita Saxena      |    10 |
 * +--------+-------------------+-------+
 * 1 row in set (0.01 sec)
 * ```
 * Rules:
 * - Numeric values right-aligned; strings and NULL left-aligned.
 * - Exact column width = max(header.length, maxValue.length) + 1 space padding on each side.
 */
object AsciiTableFormatter {

    fun formatTable(
        headers: List<String>,
        rows: List<List<String>>,
        numericColumns: List<Boolean>,
        elapsedSec: Double
    ): String {
        val elapsedStr = formatElapsed(elapsedSec)
        if (rows.isEmpty()) {
            return "Empty set ($elapsedStr)"
        }
        val box = formatBox(headers, rows, numericColumns)
        val label = if (rows.size == 1) "1 row" else "${rows.size} rows"
        return "$box\n$label in set ($elapsedStr)"
    }

    fun formatBox(
        headers: List<String>,
        rows: List<List<String>>,
        numericColumns: List<Boolean>
    ): String {
        val colCount = headers.size
        val widths = IntArray(colCount) { i -> headers[i].length }
        for (row in rows) {
            for (i in 0 until colCount) {
                val cell = row.getOrElse(i) { "NULL" }
                if (cell.length > widths[i]) {
                    widths[i] = cell.length
                }
            }
        }

        val sb = StringBuilder()
        val border = buildBorder(widths)
        sb.append(border).append('\n')

        // Header row (always left-aligned in MySQL 5.6)
        sb.append('|')
        for (i in 0 until colCount) {
            sb.append(' ')
            sb.append(headers[i].padEnd(widths[i]))
            sb.append(" |")
        }
        sb.append('\n')
        sb.append(border).append('\n')

        // Data rows
        for (row in rows) {
            sb.append('|')
            for (i in 0 until colCount) {
                val cell = row.getOrElse(i) { "NULL" }
                val isNumeric = numericColumns.getOrElse(i) { false } && cell != "NULL"
                sb.append(' ')
                if (isNumeric) {
                    sb.append(cell.padStart(widths[i]))
                } else {
                    sb.append(cell.padEnd(widths[i]))
                }
                sb.append(" |")
            }
            sb.append('\n')
        }
        sb.append(border)
        return sb.toString()
    }

    fun formatQueryOk(
        rowsAffected: Int,
        elapsedSec: Double,
        warnings: Int = 0,
        extraLine: String? = null
    ): String {
        val elapsedStr = formatElapsed(elapsedSec)
        val rowWord = if (rowsAffected == 1) "row" else "rows"
        val warnSuffix = when {
            warnings == 1 -> ", 1 warning"
            warnings > 1 -> ", $warnings warnings"
            else -> ""
        }
        val line1 = "Query OK, $rowsAffected $rowWord affected$warnSuffix ($elapsedStr)"
        return if (extraLine != null) "$line1\n$extraLine" else line1
    }

    fun formatElapsed(elapsedSec: Double): String {
        val clamped = elapsedSec.coerceAtLeast(0.0)
        return String.format(Locale.US, "%.2f sec", clamped)
    }

    private fun buildBorder(widths: IntArray): String {
        val sb = StringBuilder("+")
        for (w in widths) {
            repeat(w + 2) { sb.append('-') }
            sb.append('+')
        }
        return sb.toString()
    }
}
