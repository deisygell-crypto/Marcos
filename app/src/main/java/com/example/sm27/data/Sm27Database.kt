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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Entity(tableName = "career_saves")
data class CareerSaveEntity(
    @PrimaryKey val id: Int = 1, // 0 = auto-save, 1..3 = manual save slots
    val jsonPayload: String,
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

@Database(entities = [CareerSaveEntity::class], version = 2, exportSchema = false)
abstract class Sm27Database : RoomDatabase() {
    abstract fun dao(): Sm27Dao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE career_saves ADD COLUMN slotName TEXT NOT NULL DEFAULT 'حفظ رئيسي'")
                db.execSQL("ALTER TABLE career_saves ADD COLUMN managerName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE career_saves ADD COLUMN clubNameAr TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE career_saves ADD COLUMN seasonLabel TEXT NOT NULL DEFAULT '2026/27'")
                db.execSQL("ALTER TABLE career_saves ADD COLUMN matchday INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE career_saves ADD COLUMN dayNumber INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var INSTANCE: Sm27Database? = null

        fun getInstance(context: Context): Sm27Database {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    Sm27Database::class.java,
                    "sm27_career.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }
    }
}

class CareerRepository(private val dao: Sm27Dao) {
    val slotSummaries: Flow<List<SaveSlotMeta>> = dao.observeAllSaves().map { list ->
        val byId = list.associateBy { it.id }
        listOf(
            0 to "الحفظ التلقائي",
            1 to "خانة حفظ 1",
            2 to "خانة حفظ 2",
            3 to "خانة حفظ 3"
        ).map { (id, defaultTitle) ->
            val entity = byId[id]
            if (entity == null) {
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

    suspend fun loadCareer(): CareerState? = withContext(Dispatchers.IO) {
        val entity = dao.getLatestSave() ?: return@withContext null
        CareerSerializer.decode(entity.jsonPayload)
    }

    suspend fun loadFromSlot(slotId: Int): CareerState? = withContext(Dispatchers.IO) {
        val entity = dao.getSaveBySlot(slotId) ?: return@withContext null
        CareerSerializer.decode(entity.jsonPayload)
    }

    suspend fun saveCareer(state: CareerState, slotId: Int = 0, customName: String? = null) = withContext(Dispatchers.IO) {
        val name = customName ?: if (slotId == 0) "الحفظ التلقائي" else "خانة حفظ $slotId"
        dao.upsertSave(
            CareerSaveEntity(
                id = slotId,
                jsonPayload = CareerSerializer.encode(state.copy(activeSaveSlot = slotId)),
                updatedAt = System.currentTimeMillis(),
                slotName = name,
                managerName = state.managerName,
                clubNameAr = state.userClub.nameAr,
                seasonLabel = state.seasonLabel,
                matchday = state.currentMatchday,
                dayNumber = state.dayNumber
            )
        )
    }

    suspend fun deleteSlot(slotId: Int) = withContext(Dispatchers.IO) {
        dao.deleteSlot(slotId)
    }

    suspend fun deleteCareer() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }
}
