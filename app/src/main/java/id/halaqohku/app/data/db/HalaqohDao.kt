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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSantri(santri: SantriEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSantri(santri: List<SantriEntity>): List<Long>

    @Update
    suspend fun updateSantri(santri: SantriEntity)

    @Query("UPDATE santri SET isActive = 0 WHERE id = :santriId")
    suspend fun archiveSantri(santriId: Long)

    @Delete
    suspend fun deleteSantri(santri: SantriEntity)

    @Query("SELECT COUNT(*) FROM santri")
    suspend fun countSantri(): Int

    // --- Attendance ---
    @Query("SELECT * FROM attendance WHERE dateIso = :dateIso")
    fun observeAttendanceForDate(dateIso: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE santriId = :santriId AND dateIso = :dateIso AND session = :session LIMIT 1")
    suspend fun getAttendance(santriId: Long, dateIso: String, session: Int): AttendanceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(entity: AttendanceEntity)

    @Query("DELETE FROM attendance WHERE santriId = :santriId AND dateIso = :dateIso AND session = :session")
    suspend fun deleteAttendance(santriId: Long, dateIso: String, session: Int)

    @Query("DELETE FROM attendance")
    suspend fun deleteAllAttendance()

    // --- Setoran Entries ---
    @Query(
        """
        SELECT * FROM setoran_entries
        WHERE dateIso = :dateIso
        ORDER BY timeLabel DESC, id DESC
        """
    )
    fun observeSetoranForDate(dateIso: String): Flow<List<SetoranEntryEntity>>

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

    @Query("DELETE FROM setoran_entries")
    suspend fun deleteAllSetoran()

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
        SELECT zEnd FROM setoran_entries
        WHERE santriId = :santriId AND zEnd IS NOT NULL
        ORDER BY dateIso DESC, createdAt DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestZiyadahEndForSantri(santriId: Long): Int?

    // --- Export Count Queries (lightweight) ---
    @Query(
        """
        SELECT COUNT(*) FROM (
            SELECT a.dateIso, a.santriId
            FROM attendance a
            INNER JOIN santri s ON s.id = a.santriId
            WHERE (:dateIso IS NULL OR a.dateIso = :dateIso)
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
        WHERE (:dateIso IS NULL OR a.dateIso = :dateIso)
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
