package com.roadlogbook.app

/**
 * Produces spreadsheet-friendly CSV without allowing user text to become formulas.
 * Formula protection changes only the exported representation, never stored records.
 */
internal object CsvExport {
    fun records(entries: List<LogEntry>): String = buildString {
        append("id,type,title,details,amount,odometer,date\n")
        entries.asReversed().forEach { entry ->
            val fields = listOf(
                cell(entry.id.toString()),
                cell(entry.kind, protectFormula = true),
                cell(entry.title, protectFormula = true),
                cell(entry.detail, protectFormula = true),
                cell(entry.amount.toString()),
                cell(entry.odometer.toString()),
                cell(entry.date, protectFormula = true)
            )
            append(fields.joinToString(",")).append('\n')
        }
    }

    private fun cell(value: String, protectFormula: Boolean = false): String {
        val firstMeaningful = value.dropWhile { it.isWhitespace() || it == '\uFEFF' }.firstOrNull()
        val safeValue = if (protectFormula && firstMeaningful in FORMULA_PREFIXES) "'$value" else value
        return "\"" + safeValue.replace("\"", "\"\"") + "\""
    }

    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@')
}
