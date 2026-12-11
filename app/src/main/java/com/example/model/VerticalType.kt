package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.R

enum class VerticalType(
    val id: Long,
    val title: String,
    val shortTitle: String,
    val defaultBranch: String,
    val defaultRecordType: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val containerColor: Color,
    val accentColor: Color,
    val bannerRes: Int,
    val defaultKpiPrimaryLabel: String,
    val defaultKpiSecondaryLabel: String,
    val defaultRecordsHeader: String
) {
    CONSULTING(
        id = 1L,
        title = "Consulting & Advisory",
        shortTitle = "Consulting",
        defaultBranch = "PS Durva Kavach Advisory, Pune",
        defaultRecordType = "Target Sheet",
        primaryColor = Color(0xFF1A2B5F),
        secondaryColor = Color(0xFFB8860B),
        containerColor = Color(0xFFE8EEFF),
        accentColor = Color(0xFFD4AF37),
        bannerRes = R.drawable.img_consulting_banner_1796470385719,
        defaultKpiPrimaryLabel = "Active Mandates",
        defaultKpiSecondaryLabel = "Advisory Pipeline",
        defaultRecordsHeader = "Target Sheets & Mandates"
    ),
    AGRI_CENTER(
        id = 2L,
        title = "Agri Center",
        shortTitle = "Agri Center",
        defaultBranch = "PS Durva Kavach Agri Center, Sangli",
        defaultRecordType = "Input Order",
        primaryColor = Color(0xFF0F5132),
        secondaryColor = Color(0xFFC87D14),
        containerColor = Color(0xFFE5F6EC),
        accentColor = Color(0xFF2EA44F),
        bannerRes = R.drawable.img_agri_banner_1796470386637,
        defaultKpiPrimaryLabel = "Sangli Input Orders",
        defaultKpiSecondaryLabel = "Agri Volume",
        defaultRecordsHeader = "Agri Stock & Farmer Orders"
    ),
    LOGISTICS(
        id = 3L,
        title = "Logistics & Fleet",
        shortTitle = "Logistics",
        defaultBranch = "PS Durva Kavach Logistics, Kolhapur Hub",
        defaultRecordType = "Shipment",
        primaryColor = Color(0xFF0F2942),
        secondaryColor = Color(0xFF0284C7),
        containerColor = Color(0xFFE0F4FE),
        accentColor = Color(0xFF06B6D4),
        bannerRes = R.drawable.img_logistics_banner_1796470385277,
        defaultKpiPrimaryLabel = "Active Shipments",
        defaultKpiSecondaryLabel = "Freight Value",
        defaultRecordsHeader = "Fleet Dispatch & Waybills"
    );

    companion object {
        fun fromId(id: Long): VerticalType = entries.firstOrNull { it.id == id } ?: AGRI_CENTER
    }
}

enum class UserRole(val label: String, val canOverrideUi: Boolean) {
    CONSULTANT("Consultant", false),
    AGRI_MANAGER("Agri Center Manager", true),
    LOGISTICS_DISPATCHER("Logistics Dispatcher", true),
    FIELD_OPERATOR("Field Operator", false),
    CLIENT("Client Partner", false),
    SUPER_ADMIN("Super Admin", true);

    companion object {
        fun fromName(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: AGRI_MANAGER
    }
}

enum class RecordStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    IN_TRANSIT("In Transit"),
    COMPLETED("Completed"),
    ARCHIVED("Archived");

    companion object {
        fun fromName(raw: String?): RecordStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

data class BusinessIdentityPreset(
    val id: String,
    val branchName: String,
    val vertical: VerticalType,
    val defaultRole: UserRole,
    val latitude: Double,
    val longitude: Double
)

object DurvaHubPresets {
    val identities = listOf(
        BusinessIdentityPreset(
            id = "agri_sangli",
            branchName = "PS Durva Kavach Agri Center, Sangli",
            vertical = VerticalType.AGRI_CENTER,
            defaultRole = UserRole.AGRI_MANAGER,
            latitude = 16.8524,
            longitude = 74.5815
        ),
        BusinessIdentityPreset(
            id = "consulting_pune",
            branchName = "PS Durva Kavach Advisory, Pune",
            vertical = VerticalType.CONSULTING,
            defaultRole = UserRole.CONSULTANT,
            latitude = 18.5204,
            longitude = 73.8567
        ),
        BusinessIdentityPreset(
            id = "logistics_kolhapur",
            branchName = "PS Durva Kavach Logistics, Kolhapur Hub",
            vertical = VerticalType.LOGISTICS,
            defaultRole = UserRole.LOGISTICS_DISPATCHER,
            latitude = 16.7050,
            longitude = 74.2433
        ),
        BusinessIdentityPreset(
            id = "client_mumbai",
            branchName = "PS Durva Kavach Corporate, Mumbai",
            vertical = VerticalType.CONSULTING,
            defaultRole = UserRole.CLIENT,
            latitude = 19.0760,
            longitude = 72.8777
        )
    )
}
