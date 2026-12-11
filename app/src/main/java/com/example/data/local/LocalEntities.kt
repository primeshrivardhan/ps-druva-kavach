package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(
    tableName = "operation_records",
    indices = [
        androidx.room.Index(value = ["company_id", "vertical_id", "is_deleted"]),
        androidx.room.Index(value = ["company_id", "syncStatus"])
    ]
)
data class CachedRecordEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "company_id", defaultValue = "") val companyId: String = "",
    val userId: String,
    @ColumnInfo(name = "vertical_id") val verticalId: Long,
    val recordType: String,
    val title: String,
    val subtitle: String,
    val locationName: String,
    val latitude: Double,
    val longitude: Double,
    val amountInr: Double,
    val quantity: Long,
    val status: String,
    val branchName: String,
    val notes: String?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val syncStatus: String // SYNCED, PENDING_CREATE, PENDING_UPDATE
)

@Entity(
    tableName = "ui_overrides",
    indices = [androidx.room.Index(value = ["company_id"])]
)
data class CachedUiOverrideEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "company_id", defaultValue = "") val companyId: String = "",
    val verticalId: Long,
    val fieldKey: String,
    val customLabel: String,
    val updatedByUid: String,
    val updatedAtEpochMs: Long,
    val syncedToCloud: Boolean
)

@Entity(
    tableName = "chat_messages",
    indices = [androidx.room.Index(value = ["company_id", "verticalId", "is_deleted"])]
)
data class CachedChatMessageEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "company_id", defaultValue = "") val companyId: String = "",
    val userId: String,
    val verticalId: Long,
    val threadId: String,
    val senderName: String,
    val senderRole: String,
    val body: String,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    val createdAtEpochMs: Long,
    val syncStatus: String
)

@Entity(tableName = "sync_checkpoint")
data class SyncCheckpointEntity(
    @PrimaryKey val userId: String,
    val lastDeltaSyncEpochMs: Long,
    val lastDeltaCount: Int,
    val lastError: String? = null
)

@Entity(
    tableName = "businesses",
    indices = [androidx.room.Index(value = ["company_id", "is_deleted"])]
)
data class CachedBusinessEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "company_id", defaultValue = "") val companyId: String = "",
    val userId: String,
    @ColumnInfo(name = "vertical_id") val verticalId: Long,
    val name: String,
    val sector: String,
    val branchLocation: String,
    val description: String?,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val syncStatus: String
)

@Entity(
    tableName = "farmers",
    indices = [
        androidx.room.Index(value = ["userId", "vertical_id", "is_deleted"]),
        androidx.room.Index(value = ["userId", "syncStatus"]),
        androidx.room.Index(value = ["company_id", "vertical_id", "is_deleted"]),
        androidx.room.Index(value = ["company_id", "syncStatus"])
    ]
)
data class CachedFarmerEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "company_id", defaultValue = "") val companyId: String = "",
    val userId: String,
    @ColumnInfo(name = "vertical_id") val verticalId: Long,
    val fullName: String,
    val mobileNumber: String,
    val portalPin: String,
    val photoUri: String,
    val country: String,
    val state: String,
    val district: String,
    val taluka: String,
    val village: String,
    val pinCode: String,
    val latitude: Double,
    val longitude: Double,
    val dealerName: String,
    val dealerOwner: String,
    val dealerPhone: String,
    val cropsJson: String,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val syncStatus: String
)

@Entity(
    tableName = "schedules",
    indices = [
        androidx.room.Index(value = ["userId", "vertical_id", "farmerId", "is_deleted"]),
        androidx.room.Index(value = ["userId", "syncStatus"]),
        androidx.room.Index(value = ["company_id", "vertical_id", "farmerId", "is_deleted"]),
        androidx.room.Index(value = ["company_id", "syncStatus"])
    ]
)
data class CachedScheduleEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "company_id", defaultValue = "") val companyId: String = "",
    val userId: String,
    @ColumnInfo(name = "vertical_id") val verticalId: Long,
    val farmerId: String,
    val farmerName: String,
    val cropName: String,
    val season: String,
    val scheduleDateIso: String,
    val dayNumber: Long,
    val stepNumber: Long,
    val method: String,
    val productsJson: String,
    val advisoryTip: String,
    val isDone: Boolean,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val syncStatus: String
)
