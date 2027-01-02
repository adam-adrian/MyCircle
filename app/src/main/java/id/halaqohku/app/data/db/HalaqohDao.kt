package id.halaqohku.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HalaqohDao {

    // --- Santri ---
    @Query("SELECT * FROM santri WHERE isActive = 1 ORDER BY name COLLATE NOCASE ASC")
    fun observeActiveSantri(): Flow<List<SantriEntity>>

    @Query("SELECT * FROM santri WHERE isActive = 0 ORDER BY name COLLATE NOCASE ASC")
    fun observeArchivedSantri(): Flow<List<SantriEntity>>

    @Query("SELECT id, name, isActive, marhalah FROM santri ORDER BY name COLLATE NOCASE ASC")
    fun observeAllSantriSummary(): Flow<List<SantriIdName>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSantri(santri: SantriEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAllSantri(santri: List<SantriEntity>): List<Long>

    @Update
    suspend fun updateSantri(santri: SantriEntity)

    @Query("UPDATE santri SET isActive = 0 WHERE id = :santriId")
    suspend fun archiveSantri(santriId: Long)

    @Query("UPDATE santri SET isActive = 1 WHERE id = :santriId")
    suspend fun unarchiveSantri(santriId: Long)

    @Delete
    suspend fun deleteSantri(santri: SantriEntity)

    @Query("SELECT COUNT(*) FROM santri")
    suspend fun countSantri(): Int

    // --- Attendance ---
    @Query("SELECT * FROM attendance WHERE dateIso = :dateIso")
    fun observeAttendanceForDate(dateIso: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE dateIso = :dateIso AND session = :session")
    suspend fun getAttendanceForSession(dateIso: String, session: Int): List<AttendanceEntity>

    @Query(
        """
        SELECT a.dateIso AS dateIso,
               a.session AS session,
               COUNT(DISTINCT a.santriId) AS markedCount
        FROM attendance a
        INNER JOIN santri s ON s.id = a.santriId
        LEFT JOIN session_holidays sh ON sh.dateIso = a.dateIso AND sh.session = a.session
        WHERE s.isActive = 1
          AND COALESCE(sh.isHoliday, CASE WHEN strftime('%w', a.dateIso) IN ('0', '6') THEN 1 ELSE 0 END) = 0
          AND a.dateIso >= :startIso AND a.dateIso <= :endIso
        GROUP BY a.dateIso, a.session
        """
    )
    fun observeAttendanceSessionCountsInRange(startIso: String, endIso: String): Flow<List<AttendanceSessionCount>>

    @Query("SELECT * FROM attendance WHERE santriId = :santriId AND dateIso = :dateIso AND session = :session LIMIT 1")
    suspend fun getAttendance(santriId: Long, dateIso: String, session: Int): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(entity: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllAttendance(entities: List<AttendanceEntity>)

    @Query("DELETE FROM attendance WHERE santriId = :santriId AND dateIso = :dateIso AND session = :session")
    suspend fun deleteAttendance(santriId: Long, dateIso: String, session: Int)

    @Query("DELETE FROM attendance WHERE dateIso = :dateIso AND session = :session")
    suspend fun deleteAttendanceForSession(dateIso: String, session: Int)

    @Query("DELETE FROM attendance")
    suspend fun deleteAllAttendance()

    // --- Session Holidays ---
    @Query("SELECT * FROM session_holidays WHERE dateIso = :dateIso")
    fun observeHolidaysForDate(dateIso: String): Flow<List<SessionHolidayEntity>>

    @Query("SELECT * FROM session_holidays WHERE dateIso >= :startIso AND dateIso <= :endIso")
    fun observeHolidaysInRange(startIso: String, endIso: String): Flow<List<SessionHolidayEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(entity: SessionHolidayEntity)

    @Query("DELETE FROM session_holidays WHERE dateIso = :dateIso AND session = :session")
    suspend fun deleteHoliday(dateIso: String, session: Int)

    @Query("DELETE FROM session_holidays")
    suspend fun deleteAllHolidays()

    // --- Setoran Entries ---
    @Query(
        """
        SELECT * FROM setoran_entries
        WHERE dateIso = :dateIso
        ORDER BY timeLabel DESC, id DESC
        """
    )
    fun observeSetoranForDate(dateIso: String): Flow<List<SetoranEntryEntity>>

    @Query("SELECT * FROM setoran_entries WHERE santriId = :santriId AND dateIso = :dateIso ORDER BY createdAt ASC, id ASC")
    suspend fun getSetoranForSantriOnDate(santriId: Long, dateIso: String): List<SetoranEntryEntity>

    @Query(
        """
        SELECT DISTINCT se.dateIso
        FROM setoran_entries se
        INNER JOIN santri s ON s.id = se.santriId
        WHERE s.isActive = 1 AND se.dateIso >= :startIso AND se.dateIso <= :endIso
        """
    )
    fun observeSetoranDatesInRange(startIso: String, endIso: String): Flow<List<String>>

    @Query("SELECT * FROM setoran_entries WHERE id = :id LIMIT 1")
    suspend fun getSetoranById(id: Long): SetoranEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetoran(entry: SetoranEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSetoran(entries: List<SetoranEntryEntity>)

    @Update
    suspend fun updateSetoran(entry: SetoranEntryEntity): Int

    @Query("DELETE FROM setoran_entries WHERE id = :id")
    suspend fun deleteSetoranById(id: Long)

    @Query("DELETE FROM setoran_entries WHERE santriId = :santriId AND dateIso = :dateIso")
    suspend fun deleteSetoranForSantriOnDate(santriId: Long, dateIso: String)

    @Query("DELETE FROM setoran_entries")
    suspend fun deleteAllSetoran()

    @Query(
        """
        SELECT santriId, MAX(dateIso) AS lastDateIso
        FROM setoran_entries
        WHERE dateIso <= :upToDateIso
        GROUP BY santriId
        """
    )
    fun observeLastSetoranDatePerSantri(upToDateIso: String): Flow<List<LastSetoranDateInfo>>

    /**
     * Latest Ziyadah end page for each santri ordered by dateIso DESC, createdAt DESC, id DESC.
     * Guarantees at most 1 row per santri and handles backdated entries consistently.
     */
    @Query(
        """
        SELECT se.santriId AS santriId, se.zEnd AS zEnd
        FROM setoran_entries se
        WHERE se.zEnd IS NOT NULL
          AND se.id = (
              SELECT inner_se.id
              FROM setoran_entries inner_se
              WHERE inner_se.santriId = se.santriId AND inner_se.zEnd IS NOT NULL
              ORDER BY inner_se.dateIso DESC, inner_se.createdAt DESC, inner_se.id DESC
              LIMIT 1
          )
        """
    )
    fun observeLatestZiyadahPerSantri(): Flow<List<LastZiyadahInfo>>

    @Query(
        """
        SELECT se.santriId AS santriId, se.zEnd AS zEnd
        FROM setoran_entries se
        WHERE se.zEnd IS NOT NULL
          AND se.dateIso <= :upToDateIso
          AND se.id = (
              SELECT inner_se.id
              FROM setoran_entries inner_se
              WHERE inner_se.santriId = se.santriId
                AND inner_se.zEnd IS NOT NULL
                AND inner_se.dateIso <= :upToDateIso
              ORDER BY inner_se.dateIso DESC, inner_se.createdAt DESC, inner_se.id DESC
              LIMIT 1
          )
        """
    )
    fun observeLatestZiyadahUpTo(upToDateIso: String): Flow<List<LastZiyadahInfo>>

    @Query(
        """
        SELECT zEnd FROM setoran_entries
        WHERE santriId = :santriId AND zEnd IS NOT NULL
        ORDER BY dateIso DESC, createdAt DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestZiyadahEndForSantri(santriId: Long): Int?

    @Query(
        """
        SELECT zEnd FROM setoran_entries
        WHERE santriId = :santriId AND zEnd IS NOT NULL AND dateIso < :beforeDateIso
        ORDER BY dateIso DESC, createdAt DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestZiyadahEndBeforeDate(santriId: Long, beforeDateIso: String): Int?

    /**
     * Total Ziyadah pages on the santri's most recent Ziyadah date strictly before [beforeDateIso].
     */
    @Query(
        """
        SELECT SUM(zCount) FROM setoran_entries
        WHERE santriId = :santriId
          AND zCount > 0
          AND dateIso = (
              SELECT MAX(dateIso) FROM setoran_entries
              WHERE santriId = :santriId AND zCount > 0 AND dateIso < :beforeDateIso
          )
        """
    )
    suspend fun getPreviousDayZiyadahPages(santriId: Long, beforeDateIso: String): Int?

    // --- Statistik Queries (active santri only) ---
    @Query(
        """
        SELECT se.*
        FROM setoran_entries se
        INNER JOIN santri s ON s.id = se.santriId
        WHERE s.isActive = 1
          AND (:startIso IS NULL OR se.dateIso >= :startIso)
          AND (:endIso IS NULL OR se.dateIso <= :endIso)
        ORDER BY se.dateIso ASC, se.createdAt ASC, se.id ASC
        """
    )
    fun observeActiveSetoranInRange(startIso: String?, endIso: String?): Flow<List<SetoranEntryEntity>>

    @Query(
        """
        SELECT a.*
        FROM attendance a
        INNER JOIN santri s ON s.id = a.santriId
        LEFT JOIN session_holidays sh ON sh.dateIso = a.dateIso AND sh.session = a.session
        WHERE s.isActive = 1
          AND COALESCE(sh.isHoliday, CASE WHEN strftime('%w', a.dateIso) IN ('0', '6') THEN 1 ELSE 0 END) = 0
          AND (:startIso IS NULL OR a.dateIso >= :startIso)
          AND (:endIso IS NULL OR a.dateIso <= :endIso)
        ORDER BY a.dateIso ASC
        """
    )
    fun observeActiveNonHolidayAttendanceInRange(startIso: String?, endIso: String?): Flow<List<AttendanceEntity>>

    @Query(
        """
        SELECT COALESCE(SUM(se.zCount), 0)
        FROM setoran_entries se
        INNER JOIN santri s ON s.id = se.santriId
        WHERE s.isActive = 1
          AND se.zStart IS NOT NULL
          AND se.zEnd IS NOT NULL
          AND se.zCount > 0
          AND se.dateIso >= :startIso
          AND se.dateIso <= :endIso
        """
    )
    fun observeActiveZiyadahPagesInRange(startIso: String, endIso: String): Flow<Int>

    // --- Export Count Queries (lightweight) ---
    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT a.dateIso, a.santriId
            FROM attendance a
            INNER JOIN santri s ON s.id = a.santriId
            LEFT JOIN session_holidays sh ON sh.dateIso = a.dateIso AND sh.session = a.session
            WHERE COALESCE(sh.isHoliday, CASE WHEN strftime('%w', a.dateIso) IN ('0', '6') THEN 1 ELSE 0 END) = 0
              AND (:dateIso IS NULL OR a.dateIso = :dateIso)
              AND (:monthPrefix IS NULL OR a.dateIso LIKE :monthPrefix || '%')
            GROUP BY a.dateIso, a.santriId
        )
        """
    )
    fun observeAttendanceExportCount(dateIso: String?, monthPrefix: String?): Flow<Int>

    @Query(
        """
        SELECT COUNT(*)
        FROM setoran_entries se
        INNER JOIN santri s ON s.id = se.santriId
        WHERE (:dateIso IS NULL OR se.dateIso = :dateIso)
          AND (:monthPrefix IS NULL OR se.dateIso LIKE :monthPrefix || '%')
        """
    )
    fun observeSetoranExportCount(dateIso: String?, monthPrefix: String?): Flow<Int>

    // --- Export Queries ---
    @Query(
        """
        SELECT a.dateIso AS dateIso,
               a.santriId AS santriId,
               s.name AS santriName,
               MAX(CASE WHEN a.session = 1 THEN a.status END) AS session1Status,
               MAX(CASE WHEN a.session = 2 THEN a.status END) AS session2Status
        FROM attendance a
        INNER JOIN santri s ON s.id = a.santriId
        LEFT JOIN session_holidays sh ON sh.dateIso = a.dateIso AND sh.session = a.session
        WHERE COALESCE(sh.isHoliday, CASE WHEN strftime('%w', a.dateIso) IN ('0', '6') THEN 1 ELSE 0 END) = 0
          AND (:dateIso IS NULL OR a.dateIso = :dateIso)
          AND (:monthPrefix IS NULL OR a.dateIso LIKE :monthPrefix || '%')
        GROUP BY a.dateIso, a.santriId, s.name
        ORDER BY a.dateIso ASC, s.name COLLATE NOCASE ASC
        """
    )
    suspend fun getAttendanceExportRows(dateIso: String?, monthPrefix: String?): List<AttendanceExportRow>

    @Query(
        """
        SELECT se.dateIso AS dateIso,
               se.timeLabel AS timeLabel,
               s.name AS santriName,
               se.zStart AS zStart,
               se.zEnd AS zEnd,
               se.zCount AS zCount,
               se.zJuzStart AS zJuzStart,
               se.zJuzEnd AS zJuzEnd,
               se.zNotation AS zNotation,
               se.mPages AS mPages,
               se.mReps AS mReps,
               se.wiridJuz AS wiridJuz,
               se.note AS note
        FROM setoran_entries se
        INNER JOIN santri s ON s.id = se.santriId
        WHERE (:dateIso IS NULL OR se.dateIso = :dateIso)
          AND (:monthPrefix IS NULL OR se.dateIso LIKE :monthPrefix || '%')
        ORDER BY se.dateIso ASC, se.timeLabel ASC, se.id ASC
        """
    )
    suspend fun getSetoranExportRows(dateIso: String?, monthPrefix: String?): List<SetoranExportRow>
}
