package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.ActiveCompanySession
import com.example.model.AppModulePermission
import com.example.model.CompanyProfile
import com.example.model.CompanyStaffAccount
import com.example.model.UserRole
import com.example.ui.theme.DurvaGold
import com.example.ui.theme.DurvaSuccess

@Composable
fun ActiveCompanyProfileCard(
    session: ActiveCompanySession,
    isOnline: Boolean,
    onSwitchCompany: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COMPANY PROFILE & CLOUD SYNC",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = session.companyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DurvaSuccess.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (isOnline) "LIVE SYNC" else "OFFLINE CACHE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = DurvaSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "• Login ID: ${session.loginId}  •  Branch: ${session.branchLocation}",
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                text = "• Company ID: ${session.companyId}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "• Account: ${session.displayName} (${if (session.isCompanyAdmin) "Company Admin" else UserRole.fromName(session.role).label})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )

            OutlinedButton(
                onClick = onSwitchCompany,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("switch_company_button")
            ) {
                Icon(DurvaIcons.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Switch Company / Add Subsidiary")
            }
        }
    }
}

@Composable
fun MasterAdminCompaniesCard(
    allCompanies: List<CompanyProfile>,
    currentCompanyId: String,
    isMonitorOnly: Boolean,
    onMonitorCompany: (CompanyProfile) -> Unit,
    onExitMonitorToOwnCompany: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, DurvaGold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MASTER ADMIN • ALL COMPANIES MONITOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "सर्व कंपन्यांचा डेटा स्वतंत्र राहतो; येथून तुम्ही सर्व कंपन्या मॉनिटर करू शकता (${allCompanies.size}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isMonitorOnly) {
                    TextButton(onClick = onExitMonitorToOwnCompany) {
                        Text("माझी कंपनी", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (allCompanies.isEmpty()) {
                Text(
                    text = "अद्याप कोणत्याही नोंदणीकृत कंपन्या सापडल्या नाहीत.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                allCompanies.forEachIndexed { idx, company ->
                    val cid = company.companyId.ifBlank { company.id }
                    val isActive = cid == currentCompanyId
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = company.name.ifBlank { "Unnamed Company" },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "ID: ${company.loginId.ifBlank { cid }} • ${company.branchLocation.ifBlank { "Maharashtra" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isActive) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DurvaSuccess.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isMonitorOnly) "MONITORING" else "ACTIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DurvaSuccess,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onMonitorCompany(company) },
                                modifier = Modifier.testTag("monitor_company_$cid")
                            ) {
                                Text("Monitor")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanyTeamPermissionsCard(
    staffAccounts: List<CompanyStaffAccount>,
    onCreateStaffAccount: (
        displayName: String,
        loginId: String,
        password: String,
        role: UserRole,
        allowedModules: List<String>
    ) -> Unit,
    onUpdateStaffAccount: (
        staff: CompanyStaffAccount,
        active: Boolean,
        role: UserRole,
        allowedModules: List<String>
    ) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<CompanyStaffAccount?>(null) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "USER PERMISSIONS & TEAM ACCESS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "या कंपनीसाठी वेगळे Staff ID, Password व Module परवानगी सेट करा.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("add_staff_user_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add User")
                }
            }

            if (staffAccounts.isEmpty()) {
                Text(
                    text = "अद्याप कोणताही Staff युजर जोडलेला नाही.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                staffAccounts.forEachIndexed { idx, staff ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${staff.displayName} (${staff.loginId})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${UserRole.fromName(staff.role).label} • ${staff.allowedModules.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingStaff = staff }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit permissions")
                        }
                        Switch(
                            checked = staff.active,
                            onCheckedChange = { checked ->
                                onUpdateStaffAccount(
                                    staff,
                                    checked,
                                    UserRole.fromName(staff.role),
                                    staff.allowedModules
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        StaffUserEditorDialog(
            initialStaff = null,
            onDismiss = { showCreateDialog = false },
            onSaveNew = { name, loginId, pass, role, modules ->
                onCreateStaffAccount(name, loginId, pass, role, modules)
                showCreateDialog = false
            },
            onSaveEdit = { _, _, _, _ -> }
        )
    }

    editingStaff?.let { target ->
        StaffUserEditorDialog(
            initialStaff = target,
            onDismiss = { editingStaff = null },
            onSaveNew = { _, _, _, _, _ -> },
            onSaveEdit = { active, role, modules, _ ->
                onUpdateStaffAccount(target, active, role, modules)
                editingStaff = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffUserEditorDialog(
    initialStaff: CompanyStaffAccount?,
    onDismiss: () -> Unit,
    onSaveNew: (
        displayName: String,
        loginId: String,
        password: String,
        role: UserRole,
        allowedModules: List<String>
    ) -> Unit,
    onSaveEdit: (
        active: Boolean,
        role: UserRole,
        allowedModules: List<String>,
        staff: CompanyStaffAccount
    ) -> Unit
) {
    val isEdit = initialStaff != null
    var displayName by remember { mutableStateOf(initialStaff?.displayName ?: "") }
    var loginId by remember { mutableStateOf(initialStaff?.loginId ?: "") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(initialStaff?.active ?: true) }
    var selectedRole by remember {
        mutableStateOf(
            if (initialStaff != null) UserRole.fromName(initialStaff.role)
            else UserRole.FIELD_OPERATOR
        )
    }
    var selectedModules by remember {
        mutableStateOf(
            initialStaff?.allowedModules?.toSet()
                ?: AppModulePermission.DEFAULT_STAFF_KEYS.toSet()
        )
    }

    val staffRoles = remember {
        listOf(
            UserRole.FIELD_OPERATOR,
            UserRole.CONSULTANT,
            UserRole.AGRI_MANAGER,
            UserRole.LOGISTICS_DISPATCHER,
            UserRole.CLIENT
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEdit) "Edit Permissions: ${initialStaff?.loginId}" else "नवीन Staff युजर तयार करा",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (!isEdit) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(80) },
                        label = { Text("Staff Full Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = loginId,
                        onValueChange = { loginId = it.replace(" ", "").take(50) },
                        label = { Text("User Login ID (किमान 3 अक्षरे)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(64) },
                        label = { Text("Password (किमान 6 अक्षरे)") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) DurvaIcons.VisibilityOff else DurvaIcons.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "Role (भूमिका)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    staffRoles.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.label) }
                        )
                    }
                }

                Text(
                    text = "Module Permissions (कोणते विभाग दिसतील/एडिट करता येतील)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AppModulePermission.entries
                        .filter { it != AppModulePermission.ADMIN }
                        .forEach { mod ->
                            val checked = mod.key in selectedModules
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    selectedModules = if (checked && selectedModules.size > 1) {
                                        selectedModules - mod.key
                                    } else {
                                        selectedModules + mod.key
                                    }
                                },
                                label = { Text("${mod.label} (${mod.marathiLabel})") }
                            )
                        }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val modules = AppModulePermission.sanitizeList(selectedModules.toList())
                    if (isEdit && initialStaff != null) {
                        onSaveEdit(active, selectedRole, modules, initialStaff)
                    } else {
                        onSaveNew(displayName, loginId, password, selectedRole, modules)
                    }
                },
                enabled = isEdit || (displayName.isNotBlank() && loginId.length >= 3 && password.length >= 6)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
