package com.example.data.local

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.Closeable
import java.io.File
import java.io.IOException

/**
 * A read-only adapter for the two QPC V2 databases published by QUL.
 *
 * Install/extract these files into app-private storage before opening this source:
 * - `qpc-v2-15-lines.db` (the `pages` layout table)
 * - `qpc-v2-word-script.db` (the `words` script table)
 *
 * These are the `.db` files contained in the matching QUL ZIP downloads. The
 * ZIP files themselves are not SQLite databases and must be extracted first.
 * Pass their installed files to [open]. Keep this source open only while it is
 * needed, and call [close] when finished. Database calls are synchronous; call
 * them from an IO thread.
 */
class QpcV2MushafDataSource private constructor(
    private val layoutDatabase: SQLiteDatabase,
    private val scriptDatabase: SQLiteDatabase
) : Closeable {

    @Volatile
    private var closed = false

    /**
     * Returns the ordered QPC V2 lines for a Madinah page (1..604), including
     * the words mapped from each layout row's inclusive word-index range.
     * An empty list is returned when the selected database has no such page.
     */
    @Synchronized
    fun getPageLines(pageNumber: Int): List<QpcV2PageLine> {
        checkOpen()
        require(pageNumber in FIRST_PAGE..LAST_PAGE) {
            "QPC V2 page must be between $FIRST_PAGE and $LAST_PAGE: $pageNumber"
        }

        val layoutRows = layoutDatabase.rawQuery(
            """SELECT page_number, line_number, line_type, is_centered,
                      first_word_id, last_word_id, surah_number
               FROM pages
               WHERE page_number = ?
               ORDER BY line_number""".trimIndent(),
            arrayOf(pageNumber.toString())
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        LayoutRow(
                            pageNumber = cursor.getInt(cursor.getColumnIndexOrThrow("page_number")),
                            lineNumber = cursor.getInt(cursor.getColumnIndexOrThrow("line_number")),
                            lineType = cursor.getString(cursor.getColumnIndexOrThrow("line_type")).orEmpty(),
                            isCentered = cursor.getInt(cursor.getColumnIndexOrThrow("is_centered")) != 0,
                            firstWordId = cursor.getNullableInt("first_word_id"),
                            lastWordId = cursor.getNullableInt("last_word_id"),
                            surahNumber = cursor.getNullableInt("surah_number")
                        )
                    )
                }
            }
        }

        if (layoutRows.isEmpty()) return emptyList()

        val validRanges = layoutRows.mapNotNull { row ->
            val first = row.firstWordId
            val last = row.lastWordId
            if (first != null && last != null && first <= last) first..last else null
        }
        val wordsByIndex = if (validRanges.isEmpty()) {
            emptyMap()
        } else {
            val minWordIndex = validRanges.minOf { it.first }
            val maxWordIndex = validRanges.maxOf { it.last }
            readWords(minWordIndex, maxWordIndex)
        }

        return layoutRows.map { row ->
            val first = row.firstWordId
            val last = row.lastWordId
            val lineWords = if (first != null && last != null && first <= last) {
                wordsByIndex.values.filter { it.wordIndex in first..last }
            } else {
                emptyList()
            }
            QpcV2PageLine(
                pageNumber = row.pageNumber,
                lineNumber = row.lineNumber,
                lineType = row.lineType,
                isCentered = row.isCentered,
                surahNumber = row.surahNumber,
                firstWordId = row.firstWordId,
                lastWordId = row.lastWordId,
                words = lineWords,
                text = lineWords.joinToString(separator = " ") { it.text }
            )
        }
    }

    @Synchronized
    override fun close() {
        if (closed) return
        closed = true
        var closeFailure: Throwable? = null
        try {
            scriptDatabase.close()
        } catch (error: Throwable) {
            closeFailure = error
        }
        try {
            layoutDatabase.close()
        } catch (error: Throwable) {
            if (closeFailure == null) closeFailure = error else closeFailure.addSuppressed(error)
        }
        closeFailure?.let { throw it }
    }

    private fun readWords(firstWordIndex: Int, lastWordIndex: Int): java.util.SortedMap<Int, QpcV2Word> {
        val words = java.util.TreeMap<Int, QpcV2Word>()
        scriptDatabase.rawQuery(
            """SELECT word_index, word_key, surah, ayah, text
               FROM words
               WHERE word_index BETWEEN ? AND ?
               ORDER BY word_index""".trimIndent(),
            arrayOf(firstWordIndex.toString(), lastWordIndex.toString())
        ).use { cursor ->
            val wordIndexColumn = cursor.getColumnIndexOrThrow("word_index")
            val wordKeyColumn = cursor.getColumnIndexOrThrow("word_key")
            val surahColumn = cursor.getColumnIndexOrThrow("surah")
            val ayahColumn = cursor.getColumnIndexOrThrow("ayah")
            val textColumn = cursor.getColumnIndexOrThrow("text")
            while (cursor.moveToNext()) {
                val word = QpcV2Word(
                    wordIndex = cursor.getInt(wordIndexColumn),
                    wordKey = cursor.getString(wordKeyColumn).orEmpty(),
                    surahNumber = cursor.getInt(surahColumn),
                    ayahNumber = cursor.getInt(ayahColumn),
                    text = cursor.getString(textColumn).orEmpty()
                )
                words[word.wordIndex] = word
            }
        }
        return words
    }

    private fun checkOpen() {
        check(!closed && layoutDatabase.isOpen && scriptDatabase.isOpen) {
            "QPC V2 data source is closed"
        }
    }

    private data class LayoutRow(
        val pageNumber: Int,
        val lineNumber: Int,
        val lineType: String,
        val isCentered: Boolean,
        val firstWordId: Int?,
        val lastWordId: Int?,
        val surahNumber: Int?
    )

    companion object {
        private const val FIRST_PAGE = 1
        private const val LAST_PAGE = 604

        private val REQUIRED_LAYOUT_COLUMNS = setOf(
            "page_number", "line_number", "line_type", "is_centered",
            "first_word_id", "last_word_id", "surah_number"
        )
        private val REQUIRED_SCRIPT_COLUMNS = setOf(
            "word_index", "word_key", "surah", "ayah", "text"
        )

        /**
         * Opens the extracted QUL files without write access and verifies their
         * expected tables and columns. If opening or validation fails, every
         * database already opened by this call is closed before the error is
         * rethrown.
         */
        @JvmStatic
        fun open(layoutDatabaseFile: File, scriptDatabaseFile: File): QpcV2MushafDataSource {
            requireReadableFile(layoutDatabaseFile, "layout")
            requireReadableFile(scriptDatabaseFile, "script")

            val layoutDatabase = openReadOnly(layoutDatabaseFile, "layout")
            try {
                val scriptDatabase = openReadOnly(scriptDatabaseFile, "script")
                try {
                    requireColumns(layoutDatabase, "pages", REQUIRED_LAYOUT_COLUMNS, layoutDatabaseFile)
                    requireColumns(scriptDatabase, "words", REQUIRED_SCRIPT_COLUMNS, scriptDatabaseFile)
                    return QpcV2MushafDataSource(layoutDatabase, scriptDatabase)
                } catch (error: Throwable) {
                    closeAfterFailure(scriptDatabase, error)
                    throw error
                }
            } catch (error: Throwable) {
                closeAfterFailure(layoutDatabase, error)
                throw error
            }
        }

        private fun closeAfterFailure(database: SQLiteDatabase, originalError: Throwable) {
            try {
                database.close()
            } catch (closeError: Throwable) {
                originalError.addSuppressed(closeError)
            }
        }

        private fun requireReadableFile(file: File, role: String) {
            if (!file.exists() || !file.isFile || !file.canRead()) {
                throw IOException("QPC V2 $role database is missing or unreadable: ${file.absolutePath}")
            }
        }

        private fun openReadOnly(file: File, role: String): SQLiteDatabase = try {
            SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
        } catch (error: Exception) {
            throw IOException("Could not open QPC V2 $role database: ${file.absolutePath}", error)
        }

        private fun requireColumns(
            database: SQLiteDatabase,
            table: String,
            requiredColumns: Set<String>,
            file: File
        ) {
            val actualColumns = mutableSetOf<String>()
            database.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
                val nameColumn = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) actualColumns += cursor.getString(nameColumn)
            }
            val missing = requiredColumns - actualColumns
            if (missing.isNotEmpty()) {
                throw IOException(
                    "Unsupported QPC V2 $table table in ${file.name}; missing columns: " +
                        missing.sorted().joinToString()
                )
            }
        }
    }
}

/** A single rendered line in a QPC V2 Mushaf page. */
data class QpcV2PageLine(
    val pageNumber: Int,
    val lineNumber: Int,
    val lineType: String,
    val isCentered: Boolean,
    val surahNumber: Int?,
    val firstWordId: Int?,
    val lastWordId: Int?,
    val words: List<QpcV2Word>,
    /** Word texts joined with single spaces; use [words] to retain verse mapping. */
    val text: String
)

/** A QPC V2 script word with its source verse mapping. */
data class QpcV2Word(
    val wordIndex: Int,
    val wordKey: String,
    val surahNumber: Int,
    val ayahNumber: Int,
    val text: String
)

private fun Cursor.getNullableInt(columnName: String): Int? {
    val columnIndex = getColumnIndexOrThrow(columnName)
    return if (isNull(columnIndex)) null else getInt(columnIndex)
}
