package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.components.DurvaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CachedBusinessEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedUiOverrideEntity
import com.example.data.local.DurvaDatabase
import com.example.data.local.SyncCheckpointEntity
import com.example.model.ActiveCompanySession
import com.example.model.CompanyProfile
import com.example.model.CompanyStaffAccount
import com.example.model.UserRole
import com.example.model.VerticalType
import com.example.ui.components.ActiveCompanyProfileCard
import com.example.ui.components.CompanyTeamPermissionsCard
import com.example.ui.components.MasterAdminCompaniesCard
import com.example.ui.theme.DurvaError
import com.example.ui.theme.DurvaGold
import com.example.ui.theme.DurvaSuccess
import com.example.ui.theme.DurvaWarning
import com.example.util.LocalStorageStats
import com.example.util.StorageOptimizer
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminControlScreen(
    companySession: ActiveCompanySession,
    staffAccounts: List<CompanyStaffAccount>,
    displayName: String,
    userEmail: String?,
    activeVertical: VerticalType,
    activeVerticalId: Long,
    activeBusinessName: String,
    activeRole: UserRole,
    activeBranch: String,
    businesses: List<CachedBusinessEntity>,
    isOnline: Boolean,
    isReadOnlyFailover: Boolean,
    pendingSyncCount: Int,
    syncCheckpoint: SyncCheckpointEntity?,
    manualOverrideEnabled: Boolean,
    overrides: List<CachedUiOverrideEntity>,
    deletedRecords: List<CachedRecordEntity>,
    totalRecordsCount: Int,
    onSelectBusiness: (CachedBusinessEntity) -> Unit,
    onToggleManualOverride: (Boolean) -> Unit,
    onResetOverride: (String) -> Unit,
    onForceDeltaSync: () -> Unit,
    onRestoreRecord: (String) -> Unit,
    onExportBackupJson: () -> Unit,
    onCreateStaffAccount: (String, String, String, UserRole, List<String>) -> Unit,
    onUpdateStaffAccount: (CompanyStaffAccount, Boolean, UserRole, List<String>) -> Unit,
    onSwitchCompany: () -> Unit,
    onSignOut: () -> Unit,
    isLoginEnabled: Boolean = false,
    isMasterAdmin: Boolean = false,
    allCompaniesForMonitor: List<CompanyProfile> = emptyList(),
    onMonitorCompany: (CompanyProfile) -> Unit = {},
    onExitMonitorToOwnCompany: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var storageStats by remember { mutableStateOf<LocalStorageStats?>(null) }
    LaunchedEffect(Unit) {
        storageStats = StorageOptimizer.measureStats(context)
    }

    val formatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US) }
    val runtime = remember { Runtime.getRuntime() }
    val usedMb = ((runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)).coerceAtLeast(1L)
    val maxMb = (runtime.maxMemory() / (1024 * 1024)).coerceAtLeast(1L)
    val heapRatio = (usedMb.toFloat() / maxMb.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Advanced Admin Control",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = if (isLoginEnabled) {
                            "$displayName (${userEmail ?: "Google Authenticated"})"
                        } else {
                            "$displayName • Local Development Mode"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isLoginEnabled) {
                    OutlinedButton(
                        onClick = onSignOut,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DurvaError),
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            DurvaIcons.Logout,
                            contentDescription = "Sign out",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        // Company Profile & Multi-Device Sync Card (Login Mode Only)
        if (isLoginEnabled) {
            item {
                ActiveCompanyProfileCard(
                    session = companySession,
                    isOnline = isOnline,
                    onSwitchCompany = onSwitchCompany
                )
            }

            if (isMasterAdmin) {
                item {
                    MasterAdminCompaniesCard(
                        allCompanies = allCompaniesForMonitor,
                        currentCompanyId = companySession.companyId,
                        isMonitorOnly = companySession.isMonitorOnly,
                        onMonitorCompany = onMonitorCompany,
                        onExitMonitorToOwnCompany = onExitMonitorToOwnCompany
                    )
                }
            }

            // Team & User Permissions Management (Company Admin Only, non-Monitor)
            if (companySession.isCompanyAdmin && !companySession.isMonitorOnly) {
                item {
                    CompanyTeamPermissionsCard(
                        staffAccounts = staffAccounts,
                        onCreateStaffAccount = onCreateStaffAccount,
                        onUpdateStaffAccount = onUpdateStaffAccount
                    )
                }
            }
        }

        // Section 1: Active Business Structure & RBAC Switcher
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "ACTIVE BUSINESS STRUCTURE (RBAC)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$activeBusinessName • $activeBranch (${activeRole.label})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    businesses.forEach { biz ->
                        val selected = biz.verticalId == activeVerticalId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectBusiness(biz) }
                                .testTag("switch_identity_${biz.verticalId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = biz.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Vertical ${biz.verticalId}: ${biz.sector} • ${biz.branchLocation}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Master Settings Toggle - Manual UI Override (Company Admin only, non-Monitor)
        if (companySession.isCompanyAdmin && !companySession.isMonitorOnly) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = if (manualOverrideEnabled) BorderStroke(1.5.dp, DurvaGold) else null
                ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            DurvaIcons.AdminPanelSettings,
                            contentDescription = null,
                            tint = DurvaGold,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Manual UI Override",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "No-code editing: tap dashboard headers & KPI labels on the frontend to rename and sync globally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = manualOverrideEnabled,
                            onCheckedChange = onToggleManualOverride,
                            modifier = Modifier.testTag("manual_override_switch")
                        )
                    }

                    if (overrides.isNotEmpty()) {
                        Text(
                            text = "ACTIVE GLOBAL OVERRIDES (${overrides.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        overrides.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "V${item.verticalId}.${item.fieldKey} → \"${item.customLabel}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onResetOverride(item.id) }) {
                                    Text("Reset")
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        // Section 3: App Stability, Redundancy & Health Check Monitor
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            DurvaIcons.HealthAndSafety,
                            contentDescription = null,
                            tint = if (!isLoginEnabled || (isOnline && !isReadOnlyFailover)) DurvaSuccess else DurvaWarning
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isLoginEnabled) {
                                "Redundancy, Failover & Health Checks"
                            } else {
                                "Local Storage & Health Monitor"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (isLoginEnabled) {
                        val lastSyncText = syncCheckpoint?.lastDeltaSyncEpochMs?.takeIf { it > 0L }?.let {
                            formatter.format(Date(it))
                        } ?: "Initial sync pending"

                        Text(
                            text = "• Primary Cloud DB: ${if (isOnline && !isReadOnlyFailover) "HEALTHY (Connected)" else "FAILOVER (Local Read-Only Cache Active)"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "• Delta Sync Checkpoint: $lastSyncText (${syncCheckpoint?.lastDeltaCount ?: 0} deltas)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "• Offline Write Queue: $pendingSyncCount pending • Cached Rows: $totalRecordsCount",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = "• Storage Mode: Local Room Database (Active)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "• Total Saved Records: $totalRecordsCount",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    storageStats?.let { stats ->
                        Text(
                            text = "• Compact Storage: ${stats.totalKb} KB (DB ${stats.dbKb} KB • Thumbs ${stats.thumbsKb} KB • Cache ${stats.exportCacheKb} KB)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "• JVM Heap: $usedMb MB / $maxMb MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { heapRatio },
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    ) {
                        if (isLoginEnabled) {
                            Button(
                                onClick = onForceDeltaSync,
                                enabled = isOnline,
                                modifier = Modifier.weight(1f).testTag("force_delta_sync_button")
                            ) {
                                Icon(DurvaIcons.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sync")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    StorageOptimizer.runStartupMaintenance(
                                        context = context,
                                        db = DurvaDatabase.getInstance(context)
                                    )
                                    storageStats = StorageOptimizer.measureStats(context)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("optimize_storage_button")
                        ) {
                            Text("Clean Cache")
                        }
                        OutlinedButton(
                            onClick = onExportBackupJson,
                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                        ) {
                            Icon(DurvaIcons.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Backup")
                        }
                    }
                }
            }
        }

        // Section 4: Soft Delete Policy Vault (Recoverable Rows)
        item {
            Text(
                text = "SOFT-DELETE RECOVERY VAULT (${deletedRecords.size})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (deletedRecords.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No soft-deleted rows. Zero-deletion policy protects every operational record with instant rollback.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(deletedRecords, key = { it.id }) { rec ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Vertical ${rec.verticalId} • ${rec.recordType} • is_deleted = true",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFDC2626)
                            )
                        }
                        FilledRestoreButton(onClick = { onRestoreRecord(rec.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FilledRestoreButton(onClick: () -> Unit) {
    Button(onClick = onClick) {
        Icon(DurvaIcons.RestoreFromTrash, contentDescription = "Restore record", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Restore")
    }
}
