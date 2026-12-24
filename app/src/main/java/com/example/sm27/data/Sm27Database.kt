package com.example.sm27.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.sm27.model.CareerState
import com.example.sm27.model.SaveSlotMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Lightweight Room metadata row ONLY (< 250 bytes).
 * Full career JSON is stored GZIP-compressed on internal disk storage to prevent
 * Android SQLite CursorWindow's hard 2 MB row crash (SQLiteBlobTooBigException).
 */
@Entity(tableName = "career_saves")
data class CareerSaveEntity(
    @PrimaryKey val id: Int = 0, // 0 = auto-save, 1..3 = manual save slots
    val fileName: String = "slot_0.json.gz",
    val updatedAt: Long,
    val slotName: String = "الحفظ التلقائي",
    val managerName: String = "",
    val clubNameAr: String = "",
    val seasonLabel: String = "2026/27",
    val matchday: Int = 1,
    val dayNumber: Int = 1
)

@Dao
interface Sm27Dao {
    @Query("SELECT * FROM career_saves WHERE id = :slotId LIMIT 1")
    suspend fun getSaveBySlot(slotId: Int): CareerSaveEntity?

    @Query("SELECT * FROM career_saves ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestSave(): CareerSaveEntity?

    @Query("SELECT * FROM career_saves ORDER BY id ASC")
    fun observeAllSaves(): Flow<List<CareerSaveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(save: CareerSaveEntity)

    @Query("DELETE FROM career_saves WHERE id = :slotId")
    suspend fun deleteSlot(slotId: Int)

    @Query("DELETE FROM career_saves")
    suspend fun clearAll()
}

@Database(entities = [CareerSaveEntity::class], version = 3, exportSchema = false)
abstract class Sm27Database : RoomDatabase() {
    abstract fun dao(): Sm27Dao

    companion object {
        private val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                recreateSlimTable(db)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                recreateSlimTable(db)
            }
        }

        private fun recreateSlimTable(db: SupportSQLiteDatabase) {
            // Recreates career_saves without the oversized jsonPayload blob column
            // that exceeded Android's 2 MB CursorWindow limit.
            db.execSQL("DROP TABLE IF EXISTS career_saves")
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `career_saves` (
                    `id` INTEGER NOT NULL,
                    `fileName` TEXT NOT NULL,
                    `updatedAt` INTEGER NOT NULL,
                    `slotName` TEXT NOT NULL,
                    `managerName` TEXT NOT NULL,
                    `clubNameAr` TEXT NOT NULL,
                    `seasonLabel` TEXT NOT NULL,
                    `matchday` INTEGER NOT NULL,
                    `dayNumber` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
        }

        @Volatile
        private var INSTANCE: Sm27Database? = null

        fun getInstance(context: Context): Sm27Database {
            val appCtx = context.applicationContext
            val existing = INSTANCE
            if (existing != null && existing.isOpen) return existing
            return synchronized(this) {
                val rechecked = INSTANCE
                if (rechecked != null && rechecked.isOpen) {
                    rechecked
                } else {
                    buildDatabase(appCtx).also { INSTANCE = it }
                }
            }
        }

        private fun buildDatabase(appCtx: Context): Sm27Database {
            return Room.databaseBuilder(appCtx, Sm27Database::class.java, "sm27_career.db")
                .addMigrations(MIGRATION_1_3, MIGRATION_2_3)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
        }
    }
}

class CareerRepository(
    private val dao: Sm27Dao,
    private val context: Context
) {
    private val fileMutex = Mutex()

    private val savesDir: File
        get() = File(context.applicationContext.filesDir, "sm27_saves").apply {
            if (!exists()) mkdirs()
        }

    val slotSummaries: Flow<List<SaveSlotMeta>> = dao.observeAllSaves()
        .catch { emit(emptyList()) }
        .map { list ->
            val byId = list.associateBy { it.id }
            listOf(
                0 to "الحفظ التلقائي",
                1 to "خانة حفظ 1",
                2 to "خانة حفظ 2",
                3 to "خانة حفظ 3"
            ).map { (id, defaultTitle) ->
                val entity = byId[id]
                val fileExists = entity != null && File(savesDir, entity.fileName).exists()
                if (entity == null || !fileExists) {
                    SaveSlotMeta(
                        slotId = id,
                        slotName = defaultTitle,
                        managerName = "",
                        clubNameAr = "",
                        seasonLabel = "",
                        matchday = 0,
                        dayNumber = 0,
                        updatedAt = 0L,
                        isEmpty = true
                    )
                } else {
                    SaveSlotMeta(
                        slotId = id,
                        slotName = entity.slotName.ifBlank { defaultTitle },
                        managerName = entity.managerName,
                        clubNameAr = entity.clubNameAr,
                        seasonLabel = entity.seasonLabel,
                        matchday = entity.matchday,
                        dayNumber = entity.dayNumber,
                        updatedAt = entity.updatedAt,
                        isEmpty = false
                    )
                }
            }
        }

    private fun slotFile(slotId: Int): File = File(savesDir, "slot_${slotId}.json.gz")

    private fun writeCompressedJson(file: File, json: String) {
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        try {
            FileOutputStream(tmpFile).use { fos ->
                GZIPOutputStream(fos).use { gzip ->
                    gzip.write(json.toByteArray(Charsets.UTF_8))
                    gzip.finish()
                }
            }
            if (file.exists()) file.delete()
            if (!tmpFile.renameTo(file)) {
                tmpFile.copyTo(file, overwrite = true)
                tmpFile.delete()
            }
        } catch (t: Throwable) {
            runCatching { tmpFile.delete() }
            throw t
        }
    }

    private fun readCompressedJson(file: File): String? {
        if (!file.exists()) return null
        return try {
            FileInputStream(file).use { fis ->
                GZIPInputStream(fis).use { gzip ->
                    gzip.bufferedReader(Charsets.UTF_8).use { it.readText() }
                }
            }
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadCareer(): CareerState? = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            try {
                val entity = dao.getLatestSave() ?: return@withLock null
                val json = readCompressedJson(File(savesDir, entity.fileName)) ?: return@withLock null
                CareerSerializer.decode(json)
            } catch (_: Throwable) {
                null
            }
        }
    }

    suspend fun loadFromSlot(slotId: Int): CareerState? = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            try {
                val entity = dao.getSaveBySlot(slotId)
                val file = if (entity != null) File(savesDir, entity.fileName) else slotFile(slotId)
                val json = readCompressedJson(file) ?: return@withLock null
                CareerSerializer.decode(json)
            } catch (_: Throwable) {
                null
            }
        }
    }

    suspend fun saveCareer(state: CareerState, slotId: Int = 0, customName: String? = null) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            try {
                val name = customName ?: if (slotId == 0) "الحفظ التلقائي" else "خانة حفظ $slotId"
                val file = slotFile(slotId)
                val json = CareerSerializer.encode(state.copy(activeSaveSlot = slotId))
                writeCompressedJson(file, json)
                dao.upsertSave(
                    CareerSaveEntity(
                        id = slotId,
                        fileName = file.name,
                        updatedAt = System.currentTimeMillis(),
                        slotName = name,
                        managerName = state.managerName,
                        clubNameAr = state.userClub.nameAr,
                        seasonLabel = state.seasonLabel,
                        matchday = state.currentMatchday,
                        dayNumber = state.dayNumber
                    )
                )
            } catch (_: Throwable) {
                // Swallow transient disk/OOM write error so gameplay never force-closes
            }
        }
    }

    suspend fun deleteSlot(slotId: Int) = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            try {
                slotFile(slotId).delete()
                dao.deleteSlot(slotId)
            } catch (_: Throwable) {
            }
        }
    }

    suspend fun deleteCareer() = withContext(Dispatchers.IO) {
        fileMutex.withLock {
            try {
                savesDir.listFiles()?.forEach { it.delete() }
                dao.clearAll()
            } catch (_: Throwable) {
            }
        }
    }
}
