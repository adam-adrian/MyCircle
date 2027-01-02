package id.halaqohku.app.data

import androidx.room.withTransaction
import id.halaqohku.app.data.db.AttendanceEntity
import id.halaqohku.app.data.db.AttendanceExportRow
import id.halaqohku.app.data.db.AttendanceSessionCount
import id.halaqohku.app.data.db.AttendanceStatus
import id.halaqohku.app.data.db.HalaqohDatabase
import id.halaqohku.app.data.db.LastSetoranDateInfo
import id.halaqohku.app.data.db.LastZiyadahInfo
import id.halaqohku.app.data.db.Marhalah
import id.halaqohku.app.data.db.SantriEntity
import id.halaqohku.app.data.db.SantriIdName
import id.halaqohku.app.data.db.SessionHolidayEntity
import id.halaqohku.app.data.db.SetoranEntryEntity
import id.halaqohku.app.data.db.SetoranExportRow
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import kotlinx.coroutines.flow.Flow

data class ZiyadahSessionItem(
    val id: Long? = null,
    val timeLabel: String = "",
    val createdAt: Long = 0L,
    val zStart: Int,
    val zEnd: Int,
    val note: String = ""
) {
    val zCount: Int get() = (zEnd - zStart + 1).coerceAtLeast(1)
    val zJuzStart: Int get() = QuranPages.juzForPage(zStart)
    val zJuzEnd: Int get() = QuranPages.juzForPage(zEnd)
    val zNotation: String get() = if (zCount > 1) "$zStart+${zCount - 1}" else "$zStart"
}

class HalaqohRepository(private val database: HalaqohDatabase) {
    private val dao = database.dao()

    fun observeSantri(): Flow<List<SantriEntity>> = dao.observeActiveSantri()

    fun observeArchivedSantri(): Flow<List<SantriEntity>> = dao.observeArchivedSantri()

    fun observeAllSantriSummary(): Flow<List<SantriIdName>> = dao.observeAllSantriSummary()

    fun observeAttendanceForDate(dateIso: String): Flow<List<AttendanceEntity>> =
        dao.observeAttendanceForDate(dateIso)

    fun observeAttendanceSessionCountsInRange(startIso: String, endIso: String): Flow<List<AttendanceSessionCount>> =
        dao.observeAttendanceSessionCountsInRange(startIso, endIso)

    fun observeSetoranForDate(dateIso: String): Flow<List<SetoranEntryEntity>> =
        dao.observeSetoranForDate(dateIso)

    fun observeSetoranDatesInRange(startIso: String, endIso: String): Flow<List<String>> =
        dao.observeSetoranDatesInRange(startIso, endIso)

    fun observeHolidaysForDate(dateIso: String): Flow<List<SessionHolidayEntity>> =
        dao.observeHolidaysForDate(dateIso)

    fun observeHolidaysInRange(startIso: String, endIso: String): Flow<List<SessionHolidayEntity>> =
        dao.observeHolidaysInRange(startIso, endIso)

    fun observeLastSetoranDatePerSantri(upToDateIso: String): Flow<List<LastSetoranDateInfo>> =
        dao.observeLastSetoranDatePerSantri(upToDateIso)

    fun observeLatestZiyadah(): Flow<List<LastZiyadahInfo>> =
        dao.observeLatestZiyadahPerSantri()

    fun observeLatestZiyadahUpTo(upToDateIso: String): Flow<List<LastZiyadahInfo>> =
        dao.observeLatestZiyadahUpTo(upToDateIso)

    fun observeAttendanceExportCount(dateIso: String?, monthPrefix: String?): Flow<Int> =
        dao.observeAttendanceExportCount(dateIso, monthPrefix)

    fun observeSetoranExportCount(dateIso: String?, monthPrefix: String?): Flow<Int> =
        dao.observeSetoranExportCount(dateIso, monthPrefix)

    suspend fun addSantri(
        name: String,
        groupNote: String,
        marhalah: Marhalah = Marhalah.TAMHIDI
    ) {
        dao.insertSantri(
            SantriEntity(
                name = name.trim(),
                groupNote = groupNote.trim(),
                marhalah = marhalah
            )
        )
    }

    suspend fun updateSantri(
        santri: SantriEntity,
        name: String,
        groupNote: String,
        marhalah: Marhalah = santri.marhalah
    ) {
        dao.updateSantri(
            santri.copy(
                name = name.trim(),
                groupNote = groupNote.trim(),
                marhalah = marhalah
            )
        )
    }

    /**
     * Soft-deletes (archives) a santri so historical attendance & setoran exports remain intact.
     */
    suspend fun archiveSantri(santri: SantriEntity) {
        dao.archiveSantri(santri.id)
    }

    suspend fun unarchiveSantri(santri: SantriEntity) {
        dao.unarchiveSantri(santri.id)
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

    suspend fun markUnmarkedPresent(
        santriIds: List<Long>,
        dateIso: String,
        session: Int
    ): Int {
        return database.withTransaction {
            val existing = dao.getAttendanceForSession(dateIso, session).map { it.santriId }.toSet()
            val now = System.currentTimeMillis()
            val toInsert = santriIds
                .filter { it !in existing }
                .map { id ->
                    AttendanceEntity(
                        santriId = id,
                        dateIso = dateIso,
                        session = session,
                        status = AttendanceStatus.H,
                        updatedAt = now
                    )
                }
            if (toInsert.isNotEmpty()) {
                dao.upsertAllAttendance(toInsert)
            }
            toInsert.size
        }
    }

    suspend fun clearSessionAttendance(dateIso: String, session: Int): List<AttendanceEntity> {
        return database.withTransaction {
            val previous = dao.getAttendanceForSession(dateIso, session)
            if (previous.isNotEmpty()) {
                dao.deleteAttendanceForSession(dateIso, session)
            }
            previous
        }
    }

    suspend fun restoreSessionAttendance(entities: List<AttendanceEntity>) {
        if (entities.isEmpty()) return
        dao.upsertAllAttendance(entities)
    }

    suspend fun setSessionHoliday(dateIso: String, session: Int, isHoliday: Boolean) {
        if (isHoliday == DateUtils.isWeekend(dateIso)) {
            dao.deleteHoliday(dateIso = dateIso, session = session)
        } else {
            dao.insertHoliday(
                SessionHolidayEntity(
                    dateIso = dateIso,
                    session = session,
                    isHoliday = isHoliday
                )
            )
        }
    }

    suspend fun setFullDayHoliday(dateIso: String, isHoliday: Boolean) {
        database.withTransaction {
            setSessionHoliday(dateIso, 1, isHoliday)
            setSessionHoliday(dateIso, 2, isHoliday)
        }
    }

    suspend fun getSetoranForSantriOnDate(santriId: Long, dateIso: String): List<SetoranEntryEntity> =
        dao.getSetoranForSantriOnDate(santriId, dateIso)

    /**
     * Atomically replaces all daily setoran rows for (santriId, dateIso):
     * - Multiple Ziyadah sessions are stored as separate rows preserving their timestamps and per-session notes.
     * - Murojaah and Wirid are stored strictly 1x/day (attached to the first row, or a standalone row if no Ziyadah).
     */
    suspend fun saveSantriDailyRecord(
        santriId: Long,
        dateIso: String,
        ziyadahSessions: List<ZiyadahSessionItem>,
        mPages: Int?,
        mReps: Int?,
        wiridJuzList: List<Int>,
        note: String = ""
    ) {
        val validMPages = mPages?.takeIf { it > 0 && (mReps ?: 0) > 0 }
        val validMReps = mReps?.takeIf { it > 0 && (mPages ?: 0) > 0 }
        val wiridStr = QuranPages.formatWiridJuz(wiridJuzList)
        val cleanNote = note.trim()
        val hasDailyExtras = validMPages != null || wiridStr.isNotEmpty() || cleanNote.isNotEmpty()
        val nowMs = System.currentTimeMillis()
        val nowLabel = DateUtils.nowTimeLabel()

        database.withTransaction {
            dao.deleteSetoranForSantriOnDate(santriId, dateIso)
            val rowsToInsert = when {
                ziyadahSessions.isNotEmpty() -> {
                    ziyadahSessions.mapIndexed { idx, session ->
                        val isFirst = idx == 0
                        SetoranEntryEntity(
                            santriId = santriId,
                            dateIso = dateIso,
                            timeLabel = session.timeLabel.ifBlank { nowLabel },
                            createdAt = if (session.createdAt > 0L) session.createdAt else nowMs + idx,
                            zStart = session.zStart,
                            zEnd = session.zEnd,
                            zCount = session.zCount,
                            zJuzStart = session.zJuzStart,
                            zJuzEnd = session.zJuzEnd,
                            zNotation = session.zNotation,
                            mPages = if (isFirst) validMPages else null,
                            mReps = if (isFirst) validMReps else null,
                            wiridJuz = if (isFirst) wiridStr else "",
                            note = session.note.trim()
                        )
                    }
                }
                hasDailyExtras -> {
                    listOf(
                        SetoranEntryEntity(
                            santriId = santriId,
                            dateIso = dateIso,
                            timeLabel = nowLabel,
                            createdAt = nowMs,
                            zStart = null,
                            zEnd = null,
                            zCount = 0,
                            zJuzStart = null,
                            zJuzEnd = null,
                            zNotation = "",
                            mPages = validMPages,
                            mReps = validMReps,
                            wiridJuz = wiridStr,
                            note = cleanNote
                        )
                    )
                }
                else -> emptyList()
            }
            if (rowsToInsert.isNotEmpty()) {
                dao.insertAllSetoran(rowsToInsert)
            }
        }
    }

    suspend fun deleteSantriDailyRecord(santriId: Long, dateIso: String) {
        dao.deleteSetoranForSantriOnDate(santriId, dateIso)
    }

    suspend fun getLatestZiyadahEnd(santriId: Long): Int? =
        dao.getLatestZiyadahEndForSantri(santriId)

    suspend fun getLatestZiyadahEndBeforeDate(santriId: Long, beforeDateIso: String): Int? =
        dao.getLatestZiyadahEndBeforeDate(santriId, beforeDateIso)

    suspend fun getPreviousDayZiyadahPages(santriId: Long, beforeDateIso: String): Int? =
        dao.getPreviousDayZiyadahPages(santriId, beforeDateIso)

    fun observeActiveSetoranInRange(startIso: String?, endIso: String?): Flow<List<SetoranEntryEntity>> =
        dao.observeActiveSetoranInRange(startIso, endIso)

    fun observeActiveNonHolidayAttendanceInRange(startIso: String?, endIso: String?): Flow<List<AttendanceEntity>> =
        dao.observeActiveNonHolidayAttendanceInRange(startIso, endIso)

    fun observeActiveZiyadahPagesInRange(startIso: String, endIso: String): Flow<Int> =
        dao.observeActiveZiyadahPagesInRange(startIso, endIso)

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
            dao.deleteAllHolidays()
        }
    }
}
