package com.roadlogbook.app

import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExportTest {
    @Test
    fun prefixesSpreadsheetFormulaMarkersInUserText() {
        val entries = listOf(
            LogEntry(1, "trips", "=1+1", " +SUM(A1:A2)", 0.0, 10, "2026-12-08"),
            LogEntry(2, "fuel", "@HYPERLINK", "\uFEFF-1+1", 20.0, 20, "2026-12-08")
        )

        val csv = CsvExport.records(entries)

        assertTrue(csv.contains("\"'=1+1\""))
        assertTrue(csv.contains("\"' +SUM(A1:A2)\""))
        assertTrue(csv.contains("\"'@HYPERLINK\""))
        assertTrue(csv.contains("'\uFEFF-1+1"))
    }

    @Test
    fun retainsQuotedCsvEscapingAndNumericValues() {
        val entry = LogEntry(7, "service", "Oil, filter", "Changed \"premium\" filter", 12.5, 123, "2026-12-08")
        val csv = CsvExport.records(listOf(entry))

        assertTrue(csv.contains("\"Oil, filter\""))
        assertTrue(csv.contains("\"Changed \"\"premium\"\" filter\""))
        assertTrue(csv.contains(",\"12.5\",\"123\","))
    }
}
