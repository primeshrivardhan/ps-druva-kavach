package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.example.data.local.DurvaDatabase
import com.example.data.repository.CompanyLoginMatch
import com.example.data.repository.CompanyRepository
import com.example.data.repository.MultipleCompanyMatchesException
import com.example.model.ActiveCompanySession
import com.example.model.CompanySessionStore
import com.example.model.SavedCompanyHint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import com.example.ui.components.AnimatedDurvaKavachHeroLogo
import com.example.ui.components.DurvaIcons
import com.example.ui.theme.DurvaGold
import com.example.ui.theme.DurvaNavy
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class CompanyAuthMode {
    COMPANY_LOGIN,
    FARMER_LOGIN,
    CREATE_COMPANY
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanyAuthScreen(
    uid: String,
    userEmail: String?,
    onCompanyAuthenticated: (ActiveCompanySession) -> Unit,
    onSignOutGoogle: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val companyRepo = remember(context) {
        CompanyRepository(
            db = FirebaseFirestore.getInstance(context.getString(com.example.R.string.firestore_database_id)),
            localDb = DurvaDatabase.getInstance(context),
            auth = Firebase.auth
        )
    }

    var authMode by remember { mutableStateOf(CompanyAuthMode.COMPANY_LOGIN) }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var companyName by remember { mutableStateOf("") }
    var branchLocation by remember { mutableStateOf("") }
    var hasUnmigratedLocalData by remember { mutableStateOf(false) }
    var migrateExistingData by remember { mutableStateOf(false) }
    var savedHints by remember { mutableStateOf<List<SavedCompanyHint>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var companyMatchesForSelection by remember { mutableStateOf<List<CompanyLoginMatch>>(emptyList()) }

    LaunchedEffect(uid) {
        hasUnmigratedLocalData = companyRepo.hasUnmigratedLocalData()
        migrateExistingData = hasUnmigratedLocalData
        savedHints = CompanySessionStore.loadHints(context, uid)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = DurvaNavy,
        unfocusedBorderColor = Color(0xFF94A3B8),
        focusedLabelColor = DurvaNavy,
        unfocusedLabelColor = Color(0xFF475569),
        focusedTextColor = Color(0xFF0F172A),
        unfocusedTextColor = Color(0xFF0F172A),
        cursorColor = DurvaNavy
    )

    var revealHero by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        revealHero = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DurvaNavy, Color(0xFF0E3247), Color(0xFF06131F))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
        ) {
            AnimatedVisibility(
                visible = revealHero,
                enter = fadeIn(tween(450)) + scaleIn(
                    initialScale = 0.82f,
                    animationSpec = tween(550, easing = FastOutSlowInEasing)
                )
            ) {
                AnimatedDurvaKavachHeroLogo(
                    logoSize = 72.dp,
                    backdropSize = 124.dp
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "PS Durva Kavach Private Limited",
                style = MaterialTheme.typography.titleLarge,
                fontSize = 19.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.Bold,
                color = DurvaGold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Company Profile Login & Multi-Device Sync",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
            if (!userEmail.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = userEmail,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.65f)
                )
            }

            Spacer(Modifier.height(16.dp))

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = authMode == CompanyAuthMode.COMPANY_LOGIN,
                            onClick = {
                                authMode = CompanyAuthMode.COMPANY_LOGIN
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    text = "Company / Staff",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("company_login_tab")
                        )
                        FilterChip(
                            selected = authMode == CompanyAuthMode.FARMER_LOGIN,
                            onClick = {
                                authMode = CompanyAuthMode.FARMER_LOGIN
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    text = "शेतकरी लॉगिन",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("farmer_login_tab")
                        )
                        FilterChip(
                            selected = authMode == CompanyAuthMode.CREATE_COMPANY,
                            onClick = {
                                authMode = CompanyAuthMode.CREATE_COMPANY
                                migrateExistingData = hasUnmigratedLocalData
                                errorMessage = null
                            },
                            label = {
                                Text(
                                    text = "नवीन कंपनी",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("create_company_tab")
                        )
                    }

                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (authMode) {
                                CompanyAuthMode.CREATE_COMPANY ->
                                    "कंपनी प्रोफाइल व Admin ID फक्त एकदाच तयार करा (उदा. PS Durva Kavach Pvt Ltd किंवा उप-कंपनी). नवीन APK टाकल्यावर पुन्हा नवीन कंपनी बनवू नका."
                                CompanyAuthMode.FARMER_LOGIN ->
                                    "शेतकरी मोबाईल नंबर (Login ID) आणि ऑटो-जनरेट झालेला पासवर्ड / PIN टाकून स्वतःचे शेड्युल व उत्पादनांची माहिती पहा."
                                CompanyAuthMode.COMPANY_LOGIN ->
                                    "आधी तयार केलेला Company Login ID किंवा Staff ID व Password टाकून कोणत्याही मोबाईलवर तुमचा सेंट्रल डेटा सिंक करा."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    if (authMode == CompanyAuthMode.COMPANY_LOGIN && savedHints.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "अलीकडील कंपन्या (Quick Fill ID):",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF475569)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                savedHints.forEach { hint ->
                                    FilterChip(
                                        selected = loginId.equals(hint.loginId, ignoreCase = true),
                                        onClick = {
                                            loginId = hint.loginId
                                            errorMessage = null
                                        },
                                        label = { Text("${hint.companyName} (${hint.loginId})") }
                                    )
                                }
                            }
                        }
                    }

                    if (authMode == CompanyAuthMode.CREATE_COMPANY) {
                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it.take(100) },
                            label = { Text("Company Name (कंपनीचे नाव)") },
                            singleLine = true,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("company_name_input")
                        )
                        OutlinedTextField(
                            value = branchLocation,
                            onValueChange = { branchLocation = it.take(120) },
                            label = { Text("City / Branch (शाखा / शहर)") },
                            singleLine = true,
                            colors = fieldColors,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("company_branch_input")
                        )
                    }

                    OutlinedTextField(
                        value = loginId,
                        onValueChange = { raw ->
                            loginId = if (authMode == CompanyAuthMode.FARMER_LOGIN) {
                                raw.filter { ch -> ch.isDigit() || ch == '+' }.take(15)
                            } else {
                                raw.replace(" ", "").take(50)
                            }
                        },
                        label = {
                            Text(
                                when (authMode) {
                                    CompanyAuthMode.CREATE_COMPANY -> "Company Login ID (उदा. durva_sangli)"
                                    CompanyAuthMode.FARMER_LOGIN -> "शेतकरी मोबाईल नंबर (Login ID)"
                                    CompanyAuthMode.COMPANY_LOGIN -> "Company / User Login ID"
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (authMode == CompanyAuthMode.FARMER_LOGIN) {
                                    Icons.Filled.Phone
                                } else {
                                    DurvaIcons.Business
                                },
                                contentDescription = null,
                                tint = DurvaNavy
                            )
                        },
                        singleLine = true,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (authMode == CompanyAuthMode.FARMER_LOGIN) {
                                KeyboardType.Phone
                            } else {
                                KeyboardType.Ascii
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("company_login_id_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(64) },
                        label = {
                            Text(
                                if (authMode == CompanyAuthMode.FARMER_LOGIN) {
                                    "जनरेट झालेला पासवर्ड / PIN"
                                } else {
                                    "Password (पासवर्ड)"
                                }
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = DurvaNavy)
                        },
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
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("company_password_input")
                    )

                    if (authMode != CompanyAuthMode.FARMER_LOGIN && hasUnmigratedLocalData) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = migrateExistingData,
                                onCheckedChange = { migrateExistingData = it }
                            )
                            Text(
                                text = "या मोबाईलवरील जुना डेटा (शेतकरी, शेड्युल, डीलर) या कंपनीत सुरक्षित जोडा",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = Color(0xFFFEF2F2),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                color = Color(0xFF991B1B),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            scope.launch {
                                val res = when (authMode) {
                                    CompanyAuthMode.CREATE_COMPANY -> companyRepo.createCompanyProfile(
                                        companyName = companyName,
                                        branchLocation = branchLocation,
                                        loginId = loginId,
                                        password = password,
                                        migrateExistingData = migrateExistingData
                                    )
                                    CompanyAuthMode.FARMER_LOGIN -> companyRepo.loginFarmerWithMobile(
                                        mobileNumber = loginId,
                                        password = password
                                    )
                                    CompanyAuthMode.COMPANY_LOGIN -> companyRepo.loginToCompanyProfile(
                                        loginId = loginId,
                                        password = password,
                                        migrateExistingData = migrateExistingData
                                    )
                                }
                                isLoading = false
                                res.onSuccess { session ->
                                    onCompanyAuthenticated(session)
                                }.onFailure { err ->
                                    if (err is MultipleCompanyMatchesException) {
                                        companyMatchesForSelection = err.matches
                                    } else {
                                        errorMessage = err.localizedMessage ?: "लॉगिन किंवा कंपनी सेटअप अयशस्वी."
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DurvaNavy,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("company_auth_submit_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = DurvaGold,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = DurvaIcons.Sync,
                                contentDescription = null,
                                tint = DurvaGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when (authMode) {
                                    CompanyAuthMode.CREATE_COMPANY -> "Create Company Profile"
                                    CompanyAuthMode.FARMER_LOGIN -> "Farmer Login (माझे शेड्युल पहा)"
                                    CompanyAuthMode.COMPANY_LOGIN -> "Login & Sync Company Data"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            TextButton(onClick = onSignOutGoogle) {
                Text(
                    text = "Change Google Account / Sign Out",
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }

    if (companyMatchesForSelection.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { companyMatchesForSelection = emptyList() },
            title = { Text("कंपनी निवडा") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "हा Login ID खालील कंपन्यांमध्ये उपलब्ध आहे:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    companyMatchesForSelection.forEach { match ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val selectedCompanyId = match.companyId
                                    companyMatchesForSelection = emptyList()
                                    isLoading = true
                                    errorMessage = null
                                    scope.launch {
                                        val res = if (authMode == CompanyAuthMode.FARMER_LOGIN) {
                                            companyRepo.loginFarmerWithMobile(
                                                mobileNumber = loginId,
                                                password = password,
                                                preferredCompanyId = selectedCompanyId
                                            )
                                        } else {
                                            companyRepo.loginToCompanyProfile(
                                                loginId = loginId,
                                                password = password,
                                                migrateExistingData = migrateExistingData,
                                                preferredCompanyId = selectedCompanyId
                                            )
                                        }
                                        isLoading = false
                                        res.onSuccess { session ->
                                            onCompanyAuthenticated(session)
                                        }.onFailure { err ->
                                            errorMessage = err.localizedMessage ?: "लॉगिन अयशस्वी."
                                        }
                                    }
                                }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = match.companyName,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "${match.displayName} • ${match.role}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { companyMatchesForSelection = emptyList() }) {
                    Text("बंद करा")
                }
            }
        )
    }
}
