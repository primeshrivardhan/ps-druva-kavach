package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = UserRole.AGRI_MANAGER.name,
    val verticalId: Long = VerticalType.AGRI_CENTER.id,
    val branchName: String = VerticalType.AGRI_CENTER.defaultBranch,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(80).ifBlank { "Durva Operator" },
        "role" to role,
        "verticalId" to verticalId.coerceIn(1L, 1000L),
        "branchName" to branchName.take(120).ifBlank { VerticalType.AGRI_CENTER.defaultBranch },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "displayName" to displayName.take(80).ifBlank { "Durva Operator" },
        "role" to role,
        "verticalId" to verticalId.coerceIn(1L, 1000L),
        "branchName" to branchName.take(120).ifBlank { VerticalType.AGRI_CENTER.defaultBranch },
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class OperationRecord(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val userId: String = "",
    val verticalId: Long = VerticalType.AGRI_CENTER.id,
    val recordType: String = "Input Order",
    val title: String = "",
    val subtitle: String = "",
    val locationName: String = "",
    val latitude: Double = 16.8524,
    val longitude: Double = 74.5815,
    val amountInr: Double = 0.0,
    val quantity: Long = 1L,
    val status: String = RecordStatus.OPEN.name,
    val branchName: String = VerticalType.AGRI_CENTER.defaultBranch,
    val notes: String? = null,
    val deleted: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "userId" to userId,
            "verticalId" to verticalId.coerceIn(1L, 1000L),
            "recordType" to recordType.take(40).ifBlank { "Record" },
            "title" to title.take(120).ifBlank { "Untitled Record" },
            "subtitle" to subtitle.take(200),
            "locationName" to locationName.take(120),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "amountInr" to amountInr.coerceIn(0.0, 100_000_000.0),
            "quantity" to quantity.coerceIn(0L, 1_000_000L),
            "status" to RecordStatus.fromName(status).name,
            "branchName" to branchName.take(120).ifBlank { VerticalType.AGRI_CENTER.defaultBranch },
            "deleted" to deleted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (companyId.isNotBlank()) {
            base["companyId"] = companyId
        }
        if (!notes.isNullOrBlank()) {
            base["notes"] = notes.take(4000)
        }
        return base
    }

    fun toUpdateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "verticalId" to verticalId.coerceIn(1L, 1000L),
            "recordType" to recordType.take(40).ifBlank { "Record" },
            "title" to title.take(120).ifBlank { "Untitled Record" },
            "subtitle" to subtitle.take(200),
            "locationName" to locationName.take(120),
            "latitude" to latitude.coerceIn(-90.0, 90.0),
            "longitude" to longitude.coerceIn(-180.0, 180.0),
            "amountInr" to amountInr.coerceIn(0.0, 100_000_000.0),
            "quantity" to quantity.coerceIn(0L, 1_000_000L),
            "status" to RecordStatus.fromName(status).name,
            "branchName" to branchName.take(120).ifBlank { VerticalType.AGRI_CENTER.defaultBranch },
            "deleted" to deleted,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!notes.isNullOrBlank()) {
            base["notes"] = notes.take(4000)
        }
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class UiOverride(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val tenantId: String = "ps_durva_kavach",
    val verticalId: Long = 1L,
    val fieldKey: String = "",
    val customLabel: String = "",
    val updatedByUid: String = "",
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val userId: String = "",
    val memberUids: List<String> = emptyList(),
    val verticalId: Long = 1L,
    val threadId: String = "consulting_main",
    val senderName: String = "",
    val senderRole: String = "CONSULTANT",
    val body: String = "",
    val deleted: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BusinessUnit(
    @DocumentId val id: String = "",
    val companyId: String = "",
    val userId: String = "",
    val verticalId: Long = 1L,
    val name: String = "",
    val sector: String = "GENERAL",
    val branchLocation: String = "",
    val description: String? = null,
    val deleted: Boolean = false,
    @com.google.firebase.firestore.ServerTimestamp val createdAt: Timestamp? = null,
    @com.google.firebase.firestore.ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "userId" to userId,
            "verticalId" to verticalId.coerceIn(1L, 1000L),
            "name" to name.trim().take(80).ifBlank { "New Business" },
            "sector" to sector.takeIf { it in listOf("CONSULTING", "AGRI_CENTER", "LOGISTICS", "GENERAL") }.orEmpty().ifBlank { "GENERAL" },
            "branchLocation" to branchLocation.trim().take(120).ifBlank { "Maharashtra" },
            "deleted" to deleted,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (companyId.isNotBlank()) {
            base["companyId"] = companyId
        }
        if (!description.isNullOrBlank()) {
            base["description"] = description.trim().take(300)
        }
        return base
    }
}
