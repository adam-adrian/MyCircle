package id.halaqohku.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import id.halaqohku.app.util.DateUtils
import id.halaqohku.app.util.QuranPages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [
        SantriEntity::class,
        AttendanceEntity::class,
        SetoranEntryEntity::class,
        SessionHolidayEntity::class
    ],
    version = 5,
    exportSchema = true
)
@TypeConverters(HalaqohConverters::class)
abstract class HalaqohDatabase : RoomDatabase() {
    abstract fun dao(): HalaqohDao

    companion object {
        @Volatile
        private var INSTANCE: HalaqohDatabase? = null

        private val seedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `attendance` (
                        `santriId` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `session` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`santriId`, `dateIso`, `session`),
                        FOREIGN KEY(`santriId`) REFERENCES `santri`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_dateIso` ON `attendance` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_santriId` ON `attendance` (`santriId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `setoran_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `santriId` INTEGER NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `zStart` INTEGER,
                        `zEnd` INTEGER,
                        `zCount` INTEGER NOT NULL,
                        `zJuzStart` INTEGER,
                        `zJuzEnd` INTEGER,
                        `zNotation` TEXT NOT NULL,
                        `mPages` INTEGER,
                        `mReps` INTEGER,
                        `wiridJuz` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        FOREIGN KEY(`santriId`) REFERENCES `santri`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_setoran_entries_dateIso` ON `setoran_entries` (`dateIso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_setoran_entries_santriId` ON `setoran_entries` (`santriId`)")

                // Only migrate legacy data if daily_records exists in this v1 database
                val hasLegacyTable = db.query(
                    "SELECT name FROM sqlite_master WHERE type='table' AND name='daily_records'"
                ).use { cursor -> cursor.moveToFirst() }

                if (hasLegacyTable) {
                    db.execSQL(
                        """
                        INSERT OR REPLACE INTO `attendance` (`santriId`, `dateIso`, `session`, `status`, `updatedAt`)
                        SELECT `santriId`, `dateIso`, 1, `session1Status`, `updatedAt`
                        FROM `daily_records`
                        WHERE `session1Status` IN ('H', 'S', 'I', 'A')
                          AND EXISTS (SELECT 1 FROM `santri` WHERE `id` = `daily_records`.`santriId`)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT OR REPLACE INTO `attendance` (`santriId`, `dateIso`, `session`, `status`, `updatedAt`)
                        SELECT `santriId`, `dateIso`, 2, `session2Status`, `updatedAt`
                        FROM `daily_records`
                        WHERE `session2Status` IN ('H', 'S', 'I', 'A')
                          AND EXISTS (SELECT 1 FROM `santri` WHERE `id` = `daily_records`.`santriId`)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `setoran_entries` (
                            `santriId`, `dateIso`, `timeLabel`, `createdAt`,
                            `zStart`, `zEnd`, `zCount`, `zJuzStart`, `zJuzEnd`, `zNotation`,
                            `mPages`, `mReps`, `wiridJuz`, `note`
                        )
                        SELECT
                            `santriId`, `dateIso`, '06:00', `updatedAt`,
                            `ziyadahPage`, `ziyadahPage`,
                            CASE WHEN `ziyadahPage` IS NOT NULL THEN 1 ELSE 0 END,
                            NULL, NULL,
                            CASE WHEN `ziyadahPage` IS NOT NULL THEN CAST(`ziyadahPage` AS TEXT) ELSE '' END,
                            CASE WHEN `murojaahPages` > 0 AND `murojaahReps` > 0 THEN `murojaahPages` ELSE NULL END,
                            CASE WHEN `murojaahPages` > 0 AND `murojaahReps` > 0 THEN `murojaahReps` ELSE NULL END,
                            COALESCE(`wiridJuz`, ''), COALESCE(`note`, '')
                        FROM `daily_records`
                        WHERE EXISTS (SELECT 1 FROM `santri` WHERE `id` = `daily_records`.`santriId`)
                          AND (`ziyadahPage` IS NOT NULL
                           OR (`murojaahPages` > 0 AND `murojaahReps` > 0)
                           OR (`wiridJuz` IS NOT NULL AND `wiridJuz` != '')
                           OR (`note` IS NOT NULL AND `note` != ''))
                        """.trimIndent()
                    )
                    db.execSQL("DROP TABLE IF EXISTS `daily_records`")
                }
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `session_holidays` (
                        `dateIso` TEXT NOT NULL,
                        `session` INTEGER NOT NULL,
                        PRIMARY KEY(`dateIso`, `session`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_setoran_entries_santriId_dateIso` ON `setoran_entries` (`santriId`, `dateIso`)"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `session_holidays` ADD COLUMN `isHoliday` INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `santri` ADD COLUMN `marhalah` TEXT NOT NULL DEFAULT 'TAMHIDI'"
                )
            }
        }

        fun getInstance(context: Context): HalaqohDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): HalaqohDatabase {
            var createdDb: HalaqohDatabase? = null
            val db = Room.databaseBuilder(
                context,
                HalaqohDatabase::class.java,
                "halaqohku.db"
            )
                .setJournalMode(JournalMode.TRUNCATE)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        seedScope.launch {
                            val target = createdDb ?: INSTANCE ?: return@launch
                            seedInitialData(target)
                        }
                    }
                })
                .build()
            createdDb = db
            return db
        }

        /**
         * Seeds realistic sample santri and multi-entry setoran logs atomically so the teacher
         * can immediately try the workflow. Attendance intentionally starts EMPTY.
         */
        suspend fun seedInitialData(database: HalaqohDatabase) {
            database.withTransaction {
                val dao = database.dao()
                if (dao.countSantri() > 0) return@withTransaction

                val sampleSantri = listOf(
                    SantriEntity(name = "Ahmad Fauzan"),
                    SantriEntity(name = "Bilal Pratama"),
                    SantriEntity(name = "Farhan Hakim"),
                    SantriEntity(name = "Hafiz Ramadhan"),
                    SantriEntity(name = "Rayyan Malik"),
                    SantriEntity(name = "Zaid Al-Ghifari")
                )
                val ids = dao.insertAllSantri(sampleSantri)
                val today = DateUtils.todayIso()
                val now = System.currentTimeMillis()

                dao.insertAllSetoran(
                    listOf(
                        SetoranEntryEntity(
                            santriId = ids[0],
                            dateIso = today,
                            timeLabel = "05:18",
                            createdAt = now - 3_600_000L,
                            zStart = 588,
                            zEnd = 590,
                            zCount = 3,
                            zJuzStart = QuranPages.juzForPage(588),
                            zJuzEnd = QuranPages.juzForPage(590),
                            zNotation = "588+2",
                            note = "Lancar"
                        ),
                        SetoranEntryEntity(
                            santriId = ids[0],
                            dateIso = today,
                            timeLabel = "05:45",
                            createdAt = now - 1_800_000L,
                            mPages = 2,
                            mReps = 3,
                            wiridJuz = "30"
                        ),
                        SetoranEntryEntity(
                            santriId = ids[1],
                            dateIso = today,
                            timeLabel = "05:31",
                            createdAt = now - 2_700_000L,
                            zStart = 29,
                            zEnd = 29,
                            zCount = 1,
                            zJuzStart = QuranPages.juzForPage(29),
                            zJuzEnd = QuranPages.juzForPage(29),
                            zNotation = "29",
                            mPages = 3,
                            mReps = 2,
                            wiridJuz = "2"
                        )
                    )
                )
            }
        }
    }
}
