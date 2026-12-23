package id.halaqohku.app.data

import androidx.room.withTransaction
import id.halaqohku.app.data.db.AttendanceEntity
import id.halaqohku.app.data.db.AttendanceExportRow
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.data.db.HalaqohDatabase
import id.halaqohku.app.data.db.LastZiyadahInfo
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.data.db.SetoranEntryEntity
import id.halaqohku.app.data.db.SetoranExportRow
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import kotlinx.coroutines.flow.Flow

class HalaqohRepository(private val database: HalaqohDatabase) {
    private val dao = database.dao()

    fun observeSantri(): Flow<List<SantriEntity>> = dao.observeActiveSantri()

    fun observeAttendanceForDate(dateIso: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForDate(dateIso)

    fun observeSetoranForDate(dateIso: String): Flow<List<SetoranEntryEntity>> =
        dao.observeSetoranForDate(dateIso)

    fun observeLatestZiyadah(): Flow<List<LastZiyadahInfo>> =
        dao.observeLatestZiyadahPerSantri()

    fun observeAttendanceExportCount(dateIso: String?, monthPrefix: String?): Flow<Int> =
        dao.observeAttendanceExportCount(dateIso, monthPrefix)

    fun observeSetoranExportCount(dateIso: String?, monthPrefix: String?): Flow<Int> =
        dao.observeSetoranExportCount(dateIso, monthPrefix)

    suspend fun addSantri(name: String, groupNote: String) {
        dao.insertSantri(SantriEntity(name = name.trim(), groupNote = groupNote.trim()))
    }

    suspend fun updateSantri(santri: SantriEntity, name: String, groupNote: String) {
        dao.updateSantri(santri.copy(name = name.trim(), groupNote = groupNote.trim()))
    }

    /**
     * Soft-deletes (archives) a santri so historical attendance & setoran exports remain intact.
     */
    suspend fun archiveSantri(santri: SantriEntity) {
        dao.archiveSantri(santri.id)
    }

    suspend fun deleteSantriPermanently(santri: SantriEntity) {
        dao.deleteSantri(santri)
    }

    suspend fun toggleAttendanceAtomic(
        santriId: Long,
        dateIso: String,
        session: Int,
        tappedStatus: AttendanceStatus
    ) {
        database.withTransaction {
            val current = dao.getAttendance(santriId, dateIso, session)
            if (current?.status == tappedStatus) {
                dao.deleteAttendance(santriId, dateIso, session)
            } else {
                dao.upsertAttendance(
                    AttendanceEntity(
                        santriId = santriId,
                        dateIso = dateIso,
                        session = session,
                        status = tappedStatus,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun getLatestZiyadahEnd(santriId: Long): Int? =
        dao.getLatestZiyadahEndForSantri(santriId)

    /**
     * Returns true if an existing entry was updated or a new entry was inserted.
     */
    suspend fun saveSetoranEntry(
        entryId: Long?,
        santriId: Long,
        dateIso: String,
        zRange: QuranPages.ZiyadahRange?,
        mPages: Int?,
        mReps: Int?,
        wiridJuzList: List<Int>,
        note: String
    ): Boolean {
        val validMPages = mPages?.takeIf { it > 0 && (mReps ?: 0) > 0 }
        val validMReps = mReps?.takeIf { it > 0 && (mPages ?: 0) > 0 }
        val wiridStr = QuranPages.formatWiridJuz(wiridJuzList)
        val cleanNote = note.trim()

        return database.withTransaction {
            if (entryId != null && entryId > 0L) {
                val existing = dao.getSetoranById(entryId) ?: return@withTransaction false
                val updated = SetoranEntryEntity(
                    id = entryId,
                    santriId = santriId,
                    dateIso = existing.dateIso,
                    timeLabel = existing.timeLabel,
                    createdAt = existing.createdAt,
                    zStart = zRange?.start,
                    zEnd = zRange?.end,
                    zCount = zRange?.count ?: 0,
                    zJuzStart = zRange?.juzStart,
                    zJuzEnd = zRange?.juzEnd,
                    zNotation = zRange?.notation.orEmpty(),
                    mPages = validMPages,
                    mReps = validMReps,
                    wiridJuz = wiridStr,
                    note = cleanNote
                )
                dao.updateSetoran(updated) > 0
            } else {
                val inserted = SetoranEntryEntity(
                    santriId = santriId,
                    dateIso = dateIso,
                    timeLabel = DateUtils.nowTimeLabel(),
                    createdAt = System.currentTimeMillis(),
                    zStart = zRange?.start,
                    zEnd = zRange?.end,
                    zCount = zRange?.count ?: 0,
                    zJuzStart = zRange?.juzStart,
                    zJuzEnd = zRange?.juzEnd,
                    zNotation = zRange?.notation.orEmpty(),
                    mPages = validMPages,
                    mReps = validMReps,
                    wiridJuz = wiridStr,
                    note = cleanNote
                )
                dao.insertSetoran(inserted) > 0L
            }
        }
    }

    suspend fun deleteSetoranEntry(entryId: Long) {
        dao.deleteSetoranById(entryId)
    }

    suspend fun getAttendanceExportRows(dateIso: String?, monthPrefix: String?): List<AttendanceExportRow> =
        dao.getAttendanceExportRows(dateIso, monthPrefix)

    suspend fun getSetoranExportRows(dateIso: String?, monthPrefix: String?): List<SetoranExportRow> =
        dao.getSetoranExportRows(dateIso, monthPrefix)

    suspend fun clearAllRecords() {
        database.withTransaction {
            dao.deleteAllAttendance()
            dao.deleteAllSetoran()
        }
    }
}
