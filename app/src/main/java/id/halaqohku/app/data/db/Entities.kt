package id.halaqohku.app.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class AttendanceStatus(val code: String, val label: String) {
    H("H", "Hadir"),
    S("S", "Sakit"),
    I("I", "Izin"),
    A("A", "Alpha");

    companion object {
        fun fromCode(code: String?): AttendanceStatus? =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }
}

enum class Marhalah(val label: String) {
    TAMHIDI("Tamhidi"),
    ITQON("Itqon");

    companion object {
        fun fromCode(code: String?): Marhalah =
            entries.firstOrNull { it.name.equals(code, ignoreCase = true) } ?: TAMHIDI
    }
}

class HalaqohConverters {
    @TypeConverter
    fun fromStatus(status: AttendanceStatus?): String? = status?.code

    @TypeConverter
    fun toStatus(code: String?): AttendanceStatus? = AttendanceStatus.fromCode(code)

    @TypeConverter
    fun fromMarhalah(marhalah: Marhalah?): String = (marhalah ?: Marhalah.TAMHIDI).name

    @TypeConverter
    fun toMarhalah(code: String?): Marhalah = Marhalah.fromCode(code)
}

@Entity(tableName = "santri")
data class SantriEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val groupNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true,
    val marhalah: Marhalah = Marhalah.TAMHIDI
)

/**
 * Separate attendance table: unique per (santriId, dateIso, session).
 * Starts empty for every day/session; saving setoran never auto-marks attendance.
 */
@Entity(
    tableName = "attendance",
    primaryKeys = ["santriId", "dateIso", "session"],
    foreignKeys = [
        ForeignKey(
            entity = SantriEntity::class,
            parentColumns = ["id"],
            childColumns = ["santriId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("dateIso"), Index("santriId")]
)
data class AttendanceEntity(
    val santriId: Long,
    val dateIso: String, // yyyy-MM-dd
    val session: Int,    // 1 or 2
    val status: AttendanceStatus,
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Multi-entry event log for setoran (no session tag).
 * One santri may submit more than once per day, and each entry may hold any subset
 * of Ziyadah / Murojaah / Wirid / Catatan.
 */
@Entity(
    tableName = "setoran_entries",
    foreignKeys = [
        ForeignKey(
            entity = SantriEntity::class,
            parentColumns = ["id"],
            childColumns = ["santriId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("dateIso"),
        Index("santriId"),
        Index(value = ["santriId", "dateIso"])
    ]
)
data class SetoranEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val santriId: Long,
    val dateIso: String,      // yyyy-MM-dd
    val timeLabel: String,    // HH:mm
    val createdAt: Long = System.currentTimeMillis(),
    val zStart: Int? = null,
    val zEnd: Int? = null,
    val zCount: Int = 0,
    val zJuzStart: Int? = null,
    val zJuzEnd: Int? = null,
    val zNotation: String = "",
    val mPages: Int? = null,
    val mReps: Int? = null,
    val wiridJuz: String = "",
    val note: String = ""
) {
    val murojaahFormatted: String?
        get() = if (mPages != null && mReps != null && mPages > 0 && mReps > 0) "${mPages}x${mReps}" else null

    val murojaahTotalPages: Int
        get() = if (mPages != null && mReps != null && mPages > 0 && mReps > 0) mPages * mReps else 0
}

/**
 * Overrides a specific halaqoh session (1 or 2) holiday state on a date.
 * - No row: falls back to default (Saturday & Sunday = holiday, Mon–Fri = active).
 * - isHoliday = true: forced holiday override (e.g. weekday holiday).
 * - isHoliday = false: forced active override (e.g. weekend makeup session).
 */
@Entity(
    tableName = "session_holidays",
    primaryKeys = ["dateIso", "session"]
)
data class SessionHolidayEntity(
    val dateIso: String,       // yyyy-MM-dd
    val session: Int,          // 1 or 2
    val isHoliday: Boolean = true
)

data class LastZiyadahInfo(
    val santriId: Long,
    val zEnd: Int
)

data class LastSetoranDateInfo(
    val santriId: Long,
    val lastDateIso: String
)

data class AttendanceSessionCount(
    val dateIso: String,
    val session: Int,
    val markedCount: Int
)

data class SantriIdName(
    val id: Long,
    val name: String,
    val isActive: Boolean,
    val marhalah: Marhalah = Marhalah.TAMHIDI
)

data class AttendanceExportRow(
    val dateIso: String,
    val santriId: Long,
    val santriName: String,
    val session1Status: String?,
    val session2Status: String?
)

data class SetoranExportRow(
    val dateIso: String,
    val timeLabel: String,
    val santriName: String,
    val zStart: Int?,
    val zEnd: Int?,
    val zCount: Int,
    val zJuzStart: Int?,
    val zJuzEnd: Int?,
    val zNotation: String,
    val mPages: Int?,
    val mReps: Int?,
    val wiridJuz: String,
    val note: String
)
