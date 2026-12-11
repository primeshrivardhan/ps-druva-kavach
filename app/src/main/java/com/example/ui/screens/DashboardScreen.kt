package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import com.example.ui.components.DurvaIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CachedBusinessEntity
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedScheduleEntity
import com.example.data.local.CachedUiOverrideEntity
import com.example.model.DurvaHubPresets
import com.example.model.FarmerCropItem
import com.example.model.FarmerPortalSettings
import com.example.model.RecordStatus
import com.example.model.ScheduleProductItem
import com.example.model.UserRole
import com.example.model.VerticalType
import com.example.ui.components.DurvaKavachLogo
import com.example.ui.components.EditableFieldLabel
import com.example.ui.components.FieldLabelEditDialog
import com.example.ui.theme.DurvaGold
import com.example.ui.theme.DurvaNavy
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    activeVertical: VerticalType,
    activeVerticalId: Long,
    activeBusinessName: String,
    activeRole: UserRole,
    activeBranch: String,
    businesses: List<CachedBusinessEntity>,
    manualOverrideEnabled: Boolean,
    overridesMap: Map<String, CachedUiOverrideEntity>,
    records: List<CachedRecordEntity>,
    farmers: List<CachedFarmerEntity>,
    schedules: List<CachedScheduleEntity>,
    selectedScheduleFarmerId: String?,
    onSelectBusiness: (CachedBusinessEntity) -> Unit,
    onSaveOverride: (verticalId: Long, fieldKey: String, newLabel: String) -> Unit,
    onResetOverride: (overrideId: String) -> Unit,
    onSaveRecord: (
        existingId: String?,
        vertical: VerticalType,
        recordType: String,
        title: String,
        subtitle: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        amountInr: Double,
        quantity: Long,
        status: RecordStatus,
        notes: String?
    ) -> Unit,
    onSoftDeleteRecord: (String) -> Unit,
    onExportPdf: (CachedRecordEntity) -> Unit,
    onSharePdf: (CachedRecordEntity) -> Unit,
    onSelectScheduleFarmer: (String?) -> Unit,
    onSaveFarmer: (
        existingId: String?,
        fullName: String,
        mobileNumber: String,
        portalPin: String,
        photoUri: String,
        country: String,
        state: String,
        district: String,
        taluka: String,
        village: String,
        pinCode: String,
        latitude: Double,
        longitude: Double,
        dealerName: String,
        dealerOwner: String,
        dealerPhone: String,
        crops: List<FarmerCropItem>,
        portalSettings: FarmerPortalSettings
    ) -> Unit,
    onDeleteFarmer: (String) -> Unit,
    onExportFarmersPdf: (List<CachedFarmerEntity>) -> Unit,
    onSaveSchedule: (
        existingId: String?,
        farmerId: String,
        farmerName: String,
        cropName: String,
        season: String,
        scheduleDateIso: String,
        dayNumber: Long,
        stepNumber: Long,
        method: String,
        products: List<ScheduleProductItem>,
        advisoryTip: String,
        isDone: Boolean
    ) -> Unit,
    onToggleScheduleDone: (scheduleId: String, done: Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onExportSchedulePdf: (CachedFarmerEntity, List<CachedScheduleEntity>) -> Unit,
    onShareSchedulePdf: (CachedFarmerEntity, List<CachedScheduleEntity>) -> Unit,
    allowedConsultingModules: Set<ConsultingModule> = ConsultingModule.entries.toSet(),
    isCompanyAdmin: Boolean = false,
    isOnline: Boolean = true,
    isSyncing: Boolean = false,
    pendingSyncCount: Int = 0,
    onTriggerSync: () -> Unit = {},
    onToggleManualOverride: (Boolean) -> Unit = {},
    onExportBackupJson: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onSwitchCompany: () -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    var statusFilter by remember { mutableStateOf<RecordStatus?>(null) }
    var editingRecord by remember { mutableStateOf<CachedRecordEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var editingLabelKey by remember { mutableStateOf<Pair<String, String>?>(null) }
    var companyMenuExpanded by remember { mutableStateOf(false) }
    var selectedConsultingModule by remember(activeVerticalId) { mutableStateOf<ConsultingModule?>(null) }
    var createDefaultType by remember(activeVerticalId) { mutableStateOf(activeVertical.defaultRecordType) }

    val isConsultingMinimalMode = activeVerticalId == 1L && activeVertical == VerticalType.CONSULTING

    fun labelFor(key: String, fallback: String): String =
        overridesMap["v${activeVerticalId}_$key"]?.customLabel ?: fallback

    val filteredRecords = remember(records, statusFilter) {
        if (statusFilter == null) records
        else records.filter { it.status == statusFilter?.name }
    }

    val totalValueInr = remember(records) { records.sumOf { it.amountInr } }
    val inrFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            if (!isConsultingMinimalMode) {
                FloatingActionButton(
                    onClick = {
                        editingRecord = null
                        createDefaultType = activeVertical.defaultRecordType
                        showCreateSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("create_record_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add ${activeVertical.defaultRecordType}")
                }
            }
        }
    ) { innerPadding ->
        if (isConsultingMinimalMode) {
            val outerHPad = if (selectedConsultingModule != null) 10.dp else 16.dp
            val outerVPad = if (selectedConsultingModule != null) 6.dp else 16.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = outerHPad, vertical = outerVPad)
            ) {
                CompanyBusinessDropdownBar(
                    expanded = companyMenuExpanded,
                    onToggle = { companyMenuExpanded = !companyMenuExpanded },
                    onDismiss = { companyMenuExpanded = false },
                    businesses = businesses,
                    activeVerticalId = activeVerticalId,
                    onSelectBusiness = { biz ->
                        companyMenuExpanded = false
                        onSelectBusiness(biz)
                    }
                )
                ConsultingDashboardContent(
                    selectedModule = selectedConsultingModule,
                    records = records,
                    farmers = farmers,
                    schedules = schedules,
                    selectedScheduleFarmerId = selectedScheduleFarmerId,
                    inrFormat = inrFormat,
                    onSelectModule = { selectedConsultingModule = it },
                    onSaveStructuredRecord = { existingId, recordType, title, subtitle, locationName, lat, lng, amountInr, notes ->
                        onSaveRecord(
                            existingId,
                            activeVertical,
                            recordType,
                            title,
                            subtitle,
                            locationName,
                            lat,
                            lng,
                            amountInr,
                            1L,
                            RecordStatus.OPEN,
                            notes
                        )
                    },
                    onSoftDeleteRecord = onSoftDeleteRecord,
                    onSelectScheduleFarmer = onSelectScheduleFarmer,
                    onSaveFarmer = onSaveFarmer,
                    onDeleteFarmer = onDeleteFarmer,
                    onExportFarmersPdf = onExportFarmersPdf,
                    onSaveSchedule = onSaveSchedule,
                    onToggleScheduleDone = onToggleScheduleDone,
                    onDeleteSchedule = onDeleteSchedule,
                    onExportSchedulePdf = onExportSchedulePdf,
                    onShareSchedulePdf = onShareSchedulePdf,
                    allowedModules = allowedConsultingModules,
                    isAdmin = isCompanyAdmin || activeRole == UserRole.SUPER_ADMIN,
                    onOpenSettings = { showSettingsDialog = true },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Clickable PS Durva Kavach Pvt Ltd selector revealing business names dropdown
                item {
                    CompanyBusinessDropdownBar(
                        expanded = companyMenuExpanded,
                        onToggle = { companyMenuExpanded = !companyMenuExpanded },
                        onDismiss = { companyMenuExpanded = false },
                        businesses = businesses,
                        activeVerticalId = activeVerticalId,
                        onSelectBusiness = { biz ->
                            companyMenuExpanded = false
                            onSelectBusiness(biz)
                        }
                    )
                }

                // Hero Vertical Identity Card with Transparent Brand Emblem
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.height(176.dp)) {
                        Image(
                            painter = painterResource(id = activeVertical.bannerRes),
                            contentDescription = "${activeVertical.title} banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.28f),
                                            activeVertical.primaryColor.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                DurvaKavachLogo(size = 42.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = Color.White.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "RBAC: ${activeRole.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { showSettingsDialog = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("dashboard_settings_button")
                                    ) {
                                        Icon(
                                            imageVector = DurvaIcons.Settings,
                                            contentDescription = "Settings",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Column {
                                EditableFieldLabel(
                                    text = labelFor("hero_title", activeBusinessName),
                                    fieldKey = "hero_title",
                                    editModeEnabled = manualOverrideEnabled,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    onEditRequested = { k, v -> editingLabelKey = k to v }
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = activeBranch,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // KPI Row (No-Code Editable Headers)
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            EditableFieldLabel(
                                text = labelFor("kpi_primary", activeVertical.defaultKpiPrimaryLabel),
                                fieldKey = "kpi_primary",
                                editModeEnabled = manualOverrideEnabled,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                onEditRequested = { k, v -> editingLabelKey = k to v }
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${records.size}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            EditableFieldLabel(
                                text = labelFor("kpi_secondary", activeVertical.defaultKpiSecondaryLabel),
                                fieldKey = "kpi_secondary",
                                editModeEnabled = manualOverrideEnabled,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                onEditRequested = { k, v -> editingLabelKey = k to v }
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = inrFormat.format(totalValueInr),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Section Header + Filter Chips
            item {
                EditableFieldLabel(
                    text = labelFor("records_header", activeVertical.defaultRecordsHeader),
                    fieldKey = "records_header",
                    editModeEnabled = manualOverrideEnabled,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    onEditRequested = { k, v -> editingLabelKey = k to v }
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All") }
                        )
                    }
                    items(RecordStatus.entries) { status ->
                        FilterChip(
                            selected = statusFilter == status,
                            onClick = { statusFilter = if (statusFilter == status) null else status },
                            label = { Text(status.label) }
                        )
                    }
                }
            }

            if (filteredRecords.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Icon(
                                imageVector = DurvaIcons.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No ${activeVertical.defaultRecordType} entries yet",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap + to log a new ${activeVertical.defaultRecordType}. Works offline via SQLite cache and auto-syncs to Firestore.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredRecords, key = { it.id }) { record ->
                    OperationRecordCard(
                        record = record,
                        inrFormat = inrFormat,
                        onEdit = {
                            editingRecord = record
                            showCreateSheet = true
                        },
                        onSoftDelete = { onSoftDeleteRecord(record.id) },
                        onExportPdf = { onExportPdf(record) },
                        onSharePdf = { onSharePdf(record) }
                    )
                }
            }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false }
        ) {
            RecordEditorSheetContent(
                activeVertical = activeVertical,
                defaultRecordType = createDefaultType,
                initialRecord = editingRecord,
                onDismiss = { showCreateSheet = false },
                onSave = { type, title, subtitle, locationName, lat, lng, amount, qty, status, notes ->
                    onSaveRecord(
                        editingRecord?.id,
                        activeVertical,
                        type,
                        title,
                        subtitle,
                        locationName,
                        lat,
                        lng,
                        amount,
                        qty,
                        status,
                        notes
                    )
                    showCreateSheet = false
                }
            )
        }
    }

    editingLabelKey?.let { (fieldKey, currentLabel) ->
        FieldLabelEditDialog(
            fieldKey = fieldKey,
            initialLabel = currentLabel,
            onDismiss = { editingLabelKey = null },
            onSave = { newLabel ->
                onSaveOverride(activeVerticalId, fieldKey, newLabel)
                editingLabelKey = null
            },
            onReset = {
                onResetOverride("v${activeVerticalId}_$fieldKey")
                editingLabelKey = null
            }
        )
    }

    if (showSettingsDialog) {
        DashboardSettingsDialog(
            activeBusinessName = activeBusinessName,
            activeBranch = activeBranch,
            activeRole = activeRole,
            isAdmin = isCompanyAdmin || activeRole == UserRole.SUPER_ADMIN,
            isOnline = isOnline,
            isSyncing = isSyncing,
            pendingSyncCount = pendingSyncCount,
            manualOverrideEnabled = manualOverrideEnabled,
            onDismiss = { showSettingsDialog = false },
            onTriggerSync = {
                onTriggerSync()
                showSettingsDialog = false
            },
            onToggleManualOverride = onToggleManualOverride,
            onExportBackupJson = {
                showSettingsDialog = false
                onExportBackupJson()
            },
            onOpenAdminPanel = {
                showSettingsDialog = false
                onOpenAdminPanel()
            },
            onSwitchCompany = {
                showSettingsDialog = false
                onSwitchCompany()
            },
            onSignOut = {
                showSettingsDialog = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun DashboardSettingsDialog(
    activeBusinessName: String,
    activeBranch: String,
    activeRole: UserRole,
    isAdmin: Boolean,
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingSyncCount: Int,
    manualOverrideEnabled: Boolean,
    onDismiss: () -> Unit,
    onTriggerSync: () -> Unit,
    onToggleManualOverride: (Boolean) -> Unit,
    onExportBackupJson: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSwitchCompany: () -> Unit,
    onSignOut: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = DurvaIcons.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Settings",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(10.dp)
                    ) {
                        Text(
                            text = activeBusinessName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${activeRole.label} • $activeBranch",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (isOnline) {
                                if (pendingSyncCount > 0) "Cloud Online • $pendingSyncCount pending" else "Cloud Synced"
                            } else {
                                "Offline Mode • $pendingSyncCount queued"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOnline) Color(0xFF15803D) else Color(0xFFD97706),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (isAdmin) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "UI Label Edit Mode",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tap screen labels to customize",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = manualOverrideEnabled,
                            onCheckedChange = onToggleManualOverride,
                            modifier = Modifier.testTag("settings_manual_override_switch")
                        )
                    }
                    HorizontalDivider()
                }

                OutlinedButton(
                    onClick = onTriggerSync,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sync_button")
                ) {
                    Icon(
                        imageVector = DurvaIcons.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSyncing) "Syncing..." else "Sync Cloud Data")
                }

                OutlinedButton(
                    onClick = onExportBackupJson,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_backup_button")
                ) {
                    Icon(
                        imageVector = DurvaIcons.CloudDone,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Backup JSON")
                }

                OutlinedButton(
                    onClick = onOpenAdminPanel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_admin_console_button")
                ) {
                    Icon(
                        imageVector = DurvaIcons.AdminPanelSettings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Account & Admin Panel")
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onSwitchCompany,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_switch_company_button")
                    ) {
                        Text("Switch ID", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_sign_out_button")
                    ) {
                        Text("Sign Out", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun CompanyBusinessDropdownBar(
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    businesses: List<CachedBusinessEntity>,
    activeVerticalId: Long,
    onSelectBusiness: (CachedBusinessEntity) -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = DurvaNavy,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onToggle)
                .testTag("ps_durva_kavach_dropdown_trigger")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                DurvaKavachLogo(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "PS Durva Kavach Private Limited",
                    color = DurvaGold,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Select Business",
                    tint = DurvaGold
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            modifier = Modifier.testTag("dashboard_business_dropdown_menu")
        ) {
            businesses.forEach { biz ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = biz.name,
                            fontWeight = if (biz.verticalId == activeVerticalId) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Medium
                            }
                        )
                    },
                    onClick = { onSelectBusiness(biz) },
                    modifier = Modifier.testTag("dropdown_business_${biz.verticalId}")
                )
            }
        }
    }
}

@Composable
internal fun OperationRecordCard(
    record: CachedRecordEntity,
    inrFormat: NumberFormat,
    onEdit: () -> Unit,
    onSoftDelete: () -> Unit,
    onExportPdf: () -> Unit,
    onSharePdf: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("record_card_${record.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${record.recordType} • ${record.status}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = record.syncStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (record.syncStatus == "SYNCED") Color(0xFF16A34A) else Color(0xFFD97706)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = record.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (record.subtitle.isNotBlank()) {
                Text(
                    text = record.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = record.locationName.ifBlank { record.branchName },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${record.quantity}u • ${inrFormat.format(record.amountInr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = onExportPdf,
                    label = { Text("Save PDF") },
                    leadingIcon = {
                        Icon(
                            DurvaIcons.PictureAsPdf,
                            contentDescription = "Save stamped PDF",
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("export_pdf_${record.id}")
                )
                AssistChip(
                    onClick = onSharePdf,
                    label = { Text("Share") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Share stamped PDF",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit record")
                }
                IconButton(onClick = onSoftDelete) {
                    Icon(
                        DurvaIcons.DeleteOutline,
                        contentDescription = "Soft delete record",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordEditorSheetContent(
    activeVertical: VerticalType,
    defaultRecordType: String,
    initialRecord: CachedRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        title: String,
        subtitle: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        amountInr: Double,
        quantity: Long,
        status: RecordStatus,
        notes: String?
    ) -> Unit
) {
    val defaultHub = remember(activeVertical) {
        DurvaHubPresets.identities.firstOrNull { it.vertical == activeVertical }
            ?: DurvaHubPresets.identities.first()
    }
    var recordType by remember(initialRecord, defaultRecordType) {
        mutableStateOf(initialRecord?.recordType ?: defaultRecordType)
    }
    var title by remember { mutableStateOf(initialRecord?.title ?: "") }
    var subtitle by remember { mutableStateOf(initialRecord?.subtitle ?: "") }
    var locationName by remember { mutableStateOf(initialRecord?.locationName ?: defaultHub.branchName) }
    var latText by remember { mutableStateOf((initialRecord?.latitude ?: defaultHub.latitude).toString()) }
    var lngText by remember { mutableStateOf((initialRecord?.longitude ?: defaultHub.longitude).toString()) }
    var amountText by remember { mutableStateOf(initialRecord?.amountInr?.toString() ?: "0") }
    var qtyText by remember { mutableStateOf(initialRecord?.quantity?.toString() ?: "1") }
    var selectedStatus by remember { mutableStateOf(RecordStatus.fromName(initialRecord?.status)) }
    var notes by remember { mutableStateOf(initialRecord?.notes ?: "") }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = if (initialRecord == null) "New ${activeVertical.shortTitle} Entry" else "Update Entry",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it.take(120) },
            label = { Text("Title (e.g., Kharif Drip Batch / Q4 Target Sheet)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("record_title_input")
        )
        OutlinedTextField(
            value = subtitle,
            onValueChange = { subtitle = it.take(200) },
            label = { Text("Client / Farmer / Fleet Vehicle") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = recordType,
                onValueChange = { recordType = it.take(40) },
                label = { Text("Type") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = locationName,
                onValueChange = { locationName = it.take(120) },
                label = { Text("Hub / Location") },
                singleLine = true,
                modifier = Modifier.weight(1.2f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (INR)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = { Text("Quantity") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.8f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text("Latitude") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lngText,
                onValueChange = { lngText = it },
                label = { Text("Longitude") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(RecordStatus.entries) { status ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = status },
                    label = { Text(status.label) }
                )
            }
        }
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(1000) },
            label = { Text("Notes (Optional)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 20.dp)
        ) {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onSave(
                        recordType,
                        title.ifBlank { activeVertical.defaultRecordType },
                        subtitle,
                        locationName,
                        latText.toDoubleOrNull() ?: defaultHub.latitude,
                        lngText.toDoubleOrNull() ?: defaultHub.longitude,
                        amountText.toDoubleOrNull() ?: 0.0,
                        qtyText.toLongOrNull() ?: 1L,
                        selectedStatus,
                        notes.ifBlank { null }
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_record_button")
            ) {
                Text("Save Entry")
            }
        }
    }
}
