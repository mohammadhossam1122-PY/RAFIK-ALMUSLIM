package com.example.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.zip.ZipFile

enum class QpcV2PackagePart(val title: String) {
    LAYOUT("مخطط الصفحات"),
    SCRIPT("نص كلمات المصحف"),
    FONTS("خطوط الصفحات")
}

data class QpcV2InstallStatus(
    val hasLayout: Boolean,
    val hasScript: Boolean,
    val pageFontCount: Int
) {
    val isReady: Boolean get() = hasLayout && hasScript && pageFontCount == 604
}

/** Installs the three matching Madinah Mushaf V2 resources in private app storage. */
object QpcV2PackageInstaller {
    private const val MAX_DATABASE_BYTES = 16L * 1024 * 1024
    private const val MAX_DATABASE_ARCHIVE_BYTES = 32L * 1024 * 1024
    private const val MAX_FONT_BYTES = 8L * 1024 * 1024
    private const val MAX_FONT_ARCHIVE_BYTES = 180L * 1024 * 1024
    private const val MAX_TOTAL_FONT_BYTES = 220L * 1024 * 1024
    private val PAGE_FONT_NAME = Regex("p([1-9]|[1-9]\\d|[1-5]\\d\\d|60[0-4])\\.ttf")
    private val mutableInstallRevision = MutableStateFlow(0)
    val installRevision: StateFlow<Int> = mutableInstallRevision

    private fun root(context: Context) = File(context.filesDir, "qul/qpc-v2")

    fun status(context: Context): QpcV2InstallStatus {
        val base = root(context)
        val layout = File(base, "layout/qpc-v2-15-lines.db")
        val script = File(base, "script/qpc-v2-word-script.db")
        val fonts = File(base, "fonts")
        val fontCount = fonts.listFiles()
            ?.count { it.isFile && PAGE_FONT_NAME.matches(it.name) }
            ?: 0
        return QpcV2InstallStatus(layout.isFile, script.isFile, fontCount)
    }

    /** Installs a package archive downloaded by the app after validating it. */
    fun installDownloadedArchive(context: Context, archive: File, part: QpcV2PackagePart) {
        val base = root(context)
        check(base.mkdirs() || base.isDirectory) { "تعذّر تجهيز مساحة مصحف المدينة V2." }
        require(archive.isFile && archive.canRead()) { "ملف التنزيل غير متاح." }
        val maxBytes = if (part == QpcV2PackagePart.FONTS) {
            MAX_FONT_ARCHIVE_BYTES
        } else MAX_DATABASE_ARCHIVE_BYTES
        require(archive.length() in 1..maxBytes) { "حجم ملف ${part.title} خارج النطاق المتوقع." }

        when (part) {
                QpcV2PackagePart.LAYOUT -> installDatabase(
                    archive,
                    base,
                    directoryName = "layout",
                    sourceEntryName = "qpc-v2-15-lines.db",
                    installedFileName = "qpc-v2-15-lines.db",
                    requiredTable = "pages",
                    requiredColumns = setOf(
                        "page_number", "line_number", "line_type", "is_centered",
                        "first_word_id", "last_word_id", "surah_number"
                    ),
                    part = part
                )
                QpcV2PackagePart.SCRIPT -> installDatabase(
                    archive,
                    base,
                    directoryName = "script",
                    sourceEntryName = "qpc-v2.db",
                    installedFileName = "qpc-v2-word-script.db",
                    requiredTable = "words",
                    requiredColumns = setOf("word_index", "word_key", "surah", "ayah", "text"),
                    part = part
                )
                QpcV2PackagePart.FONTS -> installFonts(archive, base)
        }
        mutableInstallRevision.value += 1
    }

    fun installedFile(context: Context, part: QpcV2PackagePart): File? {
        val base = root(context)
        return when (part) {
            QpcV2PackagePart.LAYOUT -> File(base, "layout/qpc-v2-15-lines.db")
            QpcV2PackagePart.SCRIPT -> File(base, "script/qpc-v2-word-script.db")
            QpcV2PackagePart.FONTS -> File(base, "fonts")
        }.takeIf { it.exists() }
    }

    fun pageFontFile(context: Context, pageNumber: Int): File? {
        if (pageNumber !in 1..604) return null
        return File(root(context), "fonts/p$pageNumber.ttf").takeIf(File::isFile)
    }

    private fun installDatabase(
        selectedFile: File,
        base: File,
        directoryName: String,
        sourceEntryName: String,
        installedFileName: String,
        requiredTable: String,
        requiredColumns: Set<String>,
        part: QpcV2PackagePart
    ) {
        val stage = File(base, ".$directoryName-stage-${System.nanoTime()}")
        check(stage.mkdirs()) { "تعذّر تجهيز تثبيت ${part.title}." }
        try {
            val databaseFile = File(stage, installedFileName)
            if (isZip(selectedFile)) {
                ZipFile(selectedFile).use { zip ->
                    val entry = zip.entries().asSequence()
                        .firstOrNull { !it.isDirectory && it.name.substringAfterLast('/') == sourceEntryName }
                        ?: error("الملف المحدد لا يحتوي قاعدة ${part.title} المتوقعة.")
                    require(entry.size in 1..MAX_DATABASE_BYTES) { "حجم قاعدة البيانات خارج النطاق المتوقع." }
                    zip.getInputStream(entry).use { input -> databaseFile.outputStream().buffered().use(input::copyTo) }
                }
            } else {
                require(selectedFile.length() in 1..MAX_DATABASE_BYTES) { "حجم قاعدة البيانات خارج النطاق المتوقع." }
                selectedFile.copyTo(databaseFile, overwrite = true)
            }

            validateDatabase(databaseFile, requiredTable, requiredColumns)
            replaceDirectory(stage, File(base, directoryName))
        } finally {
            stage.deleteRecursively()
        }
    }

    private fun installFonts(selectedFile: File, base: File) {
        require(isZip(selectedFile)) { "اختر ملف ZIP الذي يحتوي خطوط الصفحات." }
        val stage = File(base, ".fonts-stage-${System.nanoTime()}")
        check(stage.mkdirs()) { "تعذّر تجهيز تثبيت الخطوط." }
        try {
            var extractedBytes = 0L
            ZipFile(selectedFile).use { zip ->
                val pageNumbers = mutableSetOf<Int>()
                val fontEntries = zip.entries().asSequence().filter { entry ->
                    val filename = entry.name.substringAfterLast('/')
                    val pageNumber = PAGE_FONT_NAME.matchEntire(filename)
                        ?.groupValues?.getOrNull(1)?.toIntOrNull()
                    !entry.isDirectory && pageNumber != null && pageNumbers.add(pageNumber)
                }.toList()
                require(fontEntries.size == 604 && pageNumbers == (1..604).toSet()) {
                    "يجب أن يحتوي الملف على خط مستقل لكل صفحة من الصفحات الـ604."
                }

                for (entry in fontEntries) {
                    val name = entry.name.substringAfterLast('/')
                    require(entry.size in 1..MAX_FONT_BYTES) { "حجم أحد ملفات الخطوط غير متوقع." }
                    extractedBytes += entry.size
                    require(extractedBytes <= MAX_TOTAL_FONT_BYTES) { "حجم حزمة الخطوط أكبر من الحد المتوقع." }
                    zip.getInputStream(entry).use { input ->
                        File(stage, name).outputStream().buffered().use(input::copyTo)
                    }
                }
            }
            replaceDirectory(stage, File(base, "fonts"))
        } finally {
            stage.deleteRecursively()
        }
    }

    private fun validateDatabase(file: File, requiredTable: String, requiredColumns: Set<String>) {
        val database = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            database.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
                arrayOf(requiredTable)
            ).use { cursor -> require(cursor.moveToFirst()) { "قاعدة البيانات لا تحتوي جدول $requiredTable." } }
            val actualColumns = mutableSetOf<String>()
            database.rawQuery("PRAGMA table_info($requiredTable)", null).use { cursor ->
                val nameColumn = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) actualColumns += cursor.getString(nameColumn)
            }
            val missingColumns = requiredColumns - actualColumns
            require(missingColumns.isEmpty()) {
                "قاعدة البيانات لا تحتوي الأعمدة المطلوبة: ${missingColumns.sorted().joinToString()}"
            }
        } finally {
            database.close()
        }
    }

    private fun replaceDirectory(stage: File, target: File) {
        val backup = File(target.parentFile, "${target.name}.previous-${System.nanoTime()}")
        val hadPrevious = target.exists()
        if (hadPrevious) check(target.renameTo(backup)) { "تعذّر تحديث المورد المثبّت." }
        if (!stage.renameTo(target)) {
            if (hadPrevious) backup.renameTo(target)
            error("تعذّر تثبيت المورد المحدد.")
        }
        backup.deleteRecursively()
    }

    private fun isZip(file: File): Boolean = file.inputStream().buffered().use { input ->
        input.read() == 0x50 && input.read() == 0x4B
    }

}
