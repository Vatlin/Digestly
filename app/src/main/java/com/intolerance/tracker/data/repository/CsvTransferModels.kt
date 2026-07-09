package com.intolerance.tracker.data.repository

import java.io.File

data class CsvExportResult(
    val file: File,
    val mealsExported: Int,
    val outcomesExported: Int,
    val fodmapExported: Boolean
)

data class ImportResult(
    val mealsImported: Int,
    val outcomesImported: Int,
    val fodmapImported: Boolean,
    val warnings: List<String> = emptyList()
)

class ImportException(message: String) : Exception(message)
