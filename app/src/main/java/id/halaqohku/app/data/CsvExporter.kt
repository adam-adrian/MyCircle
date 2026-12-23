package id.halaqohku.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import id.halaqohku.app.data.db.AttendanceExportRow
import id.halaqohku.app.data.db.SetoranExportRow
import id.halaqohku.app.util.QuranPages
import java.io.File

object CsvExporter {

    private val FORMULA_PREFIXES = charArrayOf('=', '+', '-', '@', '\t', '\r')

    fun buildAbsensiCsv(
        rows: List<AttendanceExportRow>,
        session1Name: String,
        session2Name: String
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(
            listOf("Tanggal", "Nama Santri", session1Name, session2Name)
                .joinToString(",") { escapeCsv(it) }
        )
        sb.append("\r\n")
        for (row in rows) {
            val cols = listOf(
                row.dateIso,
                row.santriName,
                row.session1Status.orEmpty(),
                row.session2Status.orEmpty()
            )
            sb.append(cols.joinToString(",") { escapeCsv(it) })
            sb.append("\r\n")
        }
        return sb.toString()
    }

    fun buildSetoranCsv(rows: List<SetoranExportRow>): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append(
            listOf(
                "Tanggal",
                "Jam",
                "Nama Santri",
                "Z Mulai",
                "Z Akhir",
                "Jml Hal",
                "Juz Awal",
                "Juz Akhir",
                "Notasi",
                "Murojaah",
                "Hal Murojaah",
                "Ulang Murojaah",
                "Total Murojaah",
                "Wirid",
                "Catatan"
            ).joinToString(",") { escapeCsv(it) }
        )
        sb.append("\r\n")
        for (row in rows) {
            val j1 = row.zJuzStart ?: row.zStart?.let { QuranPages.juzForPage(it) }
            val j2 = row.zJuzEnd ?: row.zEnd?.let { QuranPages.juzForPage(it) }
            val hasMurojaah = row.mPages != null && row.mReps != null && row.mPages > 0 && row.mReps > 0
            val mText = if (hasMurojaah) "${row.mPages}x${row.mReps}" else ""
            val mTotal = if (hasMurojaah) (row.mPages!! * row.mReps!!).toString() else ""
            val cols = listOf(
                row.dateIso,
                row.timeLabel,
                row.santriName,
                row.zStart?.toString().orEmpty(),
                row.zEnd?.toString().orEmpty(),
                if (row.zCount > 0) row.zCount.toString() else "",
                j1?.toString().orEmpty(),
                j2?.toString().orEmpty(),
                row.zNotation,
                mText,
                if (hasMurojaah) row.mPages.toString() else "",
                if (hasMurojaah) row.mReps.toString() else "",
                mTotal,
                row.wiridJuz,
                row.note
            )
            sb.append(cols.joinToString(",") { escapeCsv(it) })
            sb.append("\r\n")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val neutralized = if (value.isNotEmpty() && value[0] in FORMULA_PREFIXES) {
            "'$value"
        } else {
            value
        }
        val needsQuoting = neutralized.contains(',') ||
            neutralized.contains('"') ||
            neutralized.contains('\n') ||
            neutralized.contains('\r')
        return if (needsQuoting) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun writeTempCsvFile(context: Context, fileName: String, content: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean up older temporary CSV files (> 1 day) to keep cache tidy
        val cutoff = System.currentTimeMillis() - 86_400_000L
        dir.listFiles()?.forEach { old ->
            if (old.isFile && old.lastModified() < cutoff) old.delete()
        }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun createShareIntent(context: Context, file: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun writeToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri, "wt")?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
        } ?: error("Tidak dapat membuka lokasi penyimpanan.")
    }
}
