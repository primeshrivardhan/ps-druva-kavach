package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {
    @Query("SELECT * FROM operation_records WHERE company_id = :companyId AND vertical_id = :verticalId AND is_deleted = 0 ORDER BY updatedAtEpochMs DESC")
    fun observeActiveByVertical(companyId: String, verticalId: Long): Flow<List<CachedRecordEntity>>

    @Query("SELECT * FROM operation_records WHERE company_id = :companyId AND is_deleted = 1 ORDER BY updatedAtEpochMs DESC")
    fun observeDeletedByCompany(companyId: String): Flow<List<CachedRecordEntity>>

    @Query("SELECT * FROM operation_records WHERE company_id = :companyId ORDER BY updatedAtEpochMs DESC")
    fun observeAllByCompany(companyId: String): Flow<List<CachedRecordEntity>>

    @Query("SELECT * FROM operation_records WHERE company_id = :companyId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(companyId: String): List<CachedRecordEntity>

    @Query("SELECT COUNT(*) FROM operation_records WHERE company_id = :companyId AND syncStatus != 'SYNCED'")
    fun observePendingCount(companyId: String): Flow<Int>

    @Query("SELECT * FROM operation_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<CachedRecordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: CachedRecordEntity)

    @Query("SELECT * FROM operation_records WHERE company_id = :companyId")
    suspend fun getAllSnapshot(companyId: String): List<CachedRecordEntity>

    @Query("SELECT * FROM operation_records WHERE company_id = '' OR company_id = 'local_default'")
    suspend fun getUnlinkedRecords(): List<CachedRecordEntity>

    @Query("UPDATE operation_records SET company_id = :targetCompanyId, userId = :targetUserId WHERE company_id != :targetCompanyId")
    suspend fun adoptAllToWorkspace(targetCompanyId: String, targetUserId: String)
}

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses WHERE company_id = :companyId AND is_deleted = 0 ORDER BY vertical_id ASC")
    fun observeActiveBusinesses(companyId: String): Flow<List<CachedBusinessEntity>>

    @Query("SELECT * FROM businesses WHERE company_id = :companyId")
    suspend fun getAllForCompany(companyId: String): List<CachedBusinessEntity>

    @Query("SELECT * FROM businesses WHERE company_id = :companyId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(companyId: String): List<CachedBusinessEntity>

    @Query("SELECT COALESCE(MAX(vertical_id), 3) FROM businesses WHERE company_id = :companyId")
    suspend fun getMaxVerticalId(companyId: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(business: CachedBusinessEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(businesses: List<CachedBusinessEntity>)

    @Query("SELECT * FROM businesses WHERE company_id = '' OR company_id = 'local_default'")
    suspend fun getUnlinkedBusinesses(): List<CachedBusinessEntity>

    @Query("SELECT * FROM businesses WHERE company_id != :targetCompanyId ORDER BY updatedAtEpochMs DESC")
    suspend fun getBusinessesFromOtherCompanies(targetCompanyId: String): List<CachedBusinessEntity>
}

@Dao
interface UiOverrideDao {
    @Query("SELECT * FROM ui_overrides WHERE company_id = :companyId")
    fun observeByCompany(companyId: String): Flow<List<CachedUiOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedUiOverrideEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CachedUiOverrideEntity)

    @Query("DELETE FROM ui_overrides WHERE id = :id")
    suspend fun removeById(id: String)

    @Query("UPDATE ui_overrides SET company_id = :targetCompanyId WHERE company_id != :targetCompanyId")
    suspend fun adoptAllToWorkspace(targetCompanyId: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages WHERE company_id = :companyId AND verticalId = :verticalId AND is_deleted = 0 ORDER BY createdAtEpochMs ASC")
    fun observeByVertical(companyId: String, verticalId: Long): Flow<List<CachedChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE company_id = :companyId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(companyId: String): List<CachedChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(messages: List<CachedChatMessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: CachedChatMessageEntity)

    @Query("UPDATE chat_messages SET company_id = :targetCompanyId, userId = :targetUserId WHERE company_id != :targetCompanyId")
    suspend fun adoptAllToWorkspace(targetCompanyId: String, targetUserId: String)
}

@Dao
interface SyncCheckpointDao {
    @Query("SELECT * FROM sync_checkpoint WHERE userId = :checkpointKey LIMIT 1")
    fun observeCheckpoint(checkpointKey: String): Flow<SyncCheckpointEntity?>

    @Query("SELECT * FROM sync_checkpoint WHERE userId = :checkpointKey LIMIT 1")
    suspend fun getCheckpoint(checkpointKey: String): SyncCheckpointEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(checkpoint: SyncCheckpointEntity)
}

@Dao
interface FarmerDao {
    @Query("SELECT * FROM farmers WHERE company_id = :companyId AND vertical_id = :verticalId AND is_deleted = 0 ORDER BY updatedAtEpochMs DESC")
    fun observeActiveByVertical(companyId: String, verticalId: Long): Flow<List<CachedFarmerEntity>>

    @Query("SELECT * FROM farmers WHERE company_id = :companyId AND is_deleted = 0 ORDER BY fullName ASC")
    fun observeAllActive(companyId: String): Flow<List<CachedFarmerEntity>>

    @Query("SELECT * FROM farmers WHERE company_id = :companyId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(companyId: String): List<CachedFarmerEntity>

    @Query("SELECT * FROM farmers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedFarmerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(farmer: CachedFarmerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(farmers: List<CachedFarmerEntity>)

    @Query("SELECT * FROM farmers WHERE company_id = :companyId")
    suspend fun getAllSnapshot(companyId: String): List<CachedFarmerEntity>

    @Query("SELECT * FROM farmers WHERE company_id = '' OR company_id = 'local_default'")
    suspend fun getUnlinkedFarmers(): List<CachedFarmerEntity>

    @Query("SELECT photoUri FROM farmers WHERE photoUri LIKE 'file:%'")
    suspend fun getAllLocalPhotoUris(): List<String>

    @Query("UPDATE farmers SET company_id = :targetCompanyId, userId = :targetUserId WHERE company_id != :targetCompanyId")
    suspend fun adoptAllToWorkspace(targetCompanyId: String, targetUserId: String)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules WHERE company_id = :companyId AND vertical_id = :verticalId AND is_deleted = 0 ORDER BY scheduleDateIso ASC, stepNumber ASC")
    fun observeActiveByVertical(companyId: String, verticalId: Long): Flow<List<CachedScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE company_id = :companyId AND farmerId = :farmerId AND is_deleted = 0 ORDER BY scheduleDateIso ASC, stepNumber ASC")
    fun observeByFarmer(companyId: String, farmerId: String): Flow<List<CachedScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE company_id = :companyId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSync(companyId: String): List<CachedScheduleEntity>

    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: CachedScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(schedules: List<CachedScheduleEntity>)

    @Query("SELECT * FROM schedules WHERE company_id = :companyId")
    suspend fun getAllSnapshot(companyId: String): List<CachedScheduleEntity>

    @Query("SELECT * FROM schedules WHERE company_id = '' OR company_id = 'local_default'")
    suspend fun getUnlinkedSchedules(): List<CachedScheduleEntity>

    @Query("UPDATE schedules SET company_id = :targetCompanyId, userId = :targetUserId WHERE company_id != :targetCompanyId")
    suspend fun adoptAllToWorkspace(targetCompanyId: String, targetUserId: String)
}

@Database(
    entities = [
        CachedRecordEntity::class,
        CachedBusinessEntity::class,
        CachedUiOverrideEntity::class,
        CachedChatMessageEntity::class,
        SyncCheckpointEntity::class,
        CachedFarmerEntity::class,
        CachedScheduleEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class DurvaDatabase : RoomDatabase() {
    abstract fun recordDao(): RecordDao
    abstract fun businessDao(): BusinessDao
    abstract fun uiOverrideDao(): UiOverrideDao
    abstract fun chatDao(): ChatDao
    abstract fun syncCheckpointDao(): SyncCheckpointDao
    abstract fun farmerDao(): FarmerDao
    abstract fun scheduleDao(): ScheduleDao

    companion object {
        @Volatile
        private var instance: DurvaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS businesses (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        vertical_id INTEGER NOT NULL,
                        name TEXT NOT NULL,
                        sector TEXT NOT NULL,
                        branchLocation TEXT NOT NULL,
                        description TEXT,
                        is_deleted INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        syncStatus TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS farmers (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        vertical_id INTEGER NOT NULL,
                        fullName TEXT NOT NULL,
                        mobileNumber TEXT NOT NULL,
                        portalPin TEXT NOT NULL,
                        photoUri TEXT NOT NULL,
                        country TEXT NOT NULL,
                        state TEXT NOT NULL,
                        district TEXT NOT NULL,
                        taluka TEXT NOT NULL,
                        village TEXT NOT NULL,
                        pinCode TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        dealerName TEXT NOT NULL,
                        dealerOwner TEXT NOT NULL,
                        dealerPhone TEXT NOT NULL,
                        cropsJson TEXT NOT NULL,
                        is_deleted INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        syncStatus TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_farmers_userId_vertical_id_is_deleted ON farmers (userId, vertical_id, is_deleted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_farmers_userId_syncStatus ON farmers (userId, syncStatus)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS schedules (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        vertical_id INTEGER NOT NULL,
                        farmerId TEXT NOT NULL,
                        farmerName TEXT NOT NULL,
                        cropName TEXT NOT NULL,
                        season TEXT NOT NULL,
                        scheduleDateIso TEXT NOT NULL,
                        dayNumber INTEGER NOT NULL,
                        stepNumber INTEGER NOT NULL,
                        method TEXT NOT NULL,
                        productsJson TEXT NOT NULL,
                        advisoryTip TEXT NOT NULL,
                        isDone INTEGER NOT NULL,
                        is_deleted INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        syncStatus TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_schedules_userId_vertical_id_farmerId_is_deleted ON schedules (userId, vertical_id, farmerId, is_deleted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_schedules_userId_syncStatus ON schedules (userId, syncStatus)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE operation_records ADD COLUMN company_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_operation_records_company_id_vertical_id_is_deleted ON operation_records (company_id, vertical_id, is_deleted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_operation_records_company_id_syncStatus ON operation_records (company_id, syncStatus)")

                db.execSQL("ALTER TABLE ui_overrides ADD COLUMN company_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_ui_overrides_company_id ON ui_overrides (company_id)")

                db.execSQL("ALTER TABLE chat_messages ADD COLUMN company_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_chat_messages_company_id_verticalId_is_deleted ON chat_messages (company_id, verticalId, is_deleted)")

                db.execSQL("ALTER TABLE businesses ADD COLUMN company_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_businesses_company_id_is_deleted ON businesses (company_id, is_deleted)")

                db.execSQL("ALTER TABLE farmers ADD COLUMN company_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_farmers_company_id_vertical_id_is_deleted ON farmers (company_id, vertical_id, is_deleted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_farmers_company_id_syncStatus ON farmers (company_id, syncStatus)")

                db.execSQL("ALTER TABLE schedules ADD COLUMN company_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_schedules_company_id_vertical_id_farmerId_is_deleted ON schedules (company_id, vertical_id, farmerId, is_deleted)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_schedules_company_id_syncStatus ON schedules (company_id, syncStatus)")
            }
        }

        fun getInstance(context: Context): DurvaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DurvaDatabase::class.java,
                    "ps_durva_kavach_offline.db"
                ).setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigrationOnDowngrade(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
