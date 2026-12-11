package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedScheduleEntity
import com.example.model.ActiveCompanySession
import com.example.model.AgriBilingualFormatter
import com.example.model.AgriCatalog
import com.example.model.AgroProductCatalogItem
import com.example.model.ConsultingJsonCodec
import com.example.model.DealerMeta
import com.example.model.FarmerScheduleVisibility
import com.example.model.SCHEDULE_ADVISORY_DISCLAIMER_MR
import com.example.model.ScheduleProductItem
import com.example.model.addDaysToIso
import com.example.model.daysBetweenIso
import com.example.model.formatIsoToCompactDateAndShortMarathiDay
import com.example.model.formatIsoToDisplayWithMarathiWeekday
import com.example.model.formatShortLocationHierarchy
import com.example.model.todayIsoDate
import com.example.ui.components.AnimatedAddProductIcon
import com.example.ui.components.AnimatedAddScheduleIcon
import com.example.ui.components.DurvaIcons
import com.example.ui.components.DurvaKavachLogo
import com.example.ui.theme.DurvaGold
import com.example.ui.theme.DurvaNavy
import com.example.util.CompanyCrypto
import com.example.util.ScheduleImageGenerator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun findCatalogProduct(
    rawProductName: String,
    catalog: List<AgroProductCatalogItem>
): AgroProductCatalogItem? {
    val trimmed = rawProductName.trim()
    if (trimmed.isEmpty()) return null
    val (enTarget, _) = AgriBilingualFormatter.splitProductBilingualName(trimmed)
    return catalog.firstOrNull { item ->
        item.name.equals(trimmed, ignoreCase = true) ||
            item.name.equals(enTarget, ignoreCase = true) ||
            (item.nameMarathi.isNotBlank() && item.nameMarathi.equals(trimmed, ignoreCase = true)) ||
            "${item.name} (${item.nameMarathi})".equals(trimmed, ignoreCase = true)
    }
}

private fun resolveProductDefaultUnit(
    productName: String,
    currentUnit: String,
    savedProducts: List<AgroProductCatalogItem>
): String {
    if (currentUnit.isNotBlank()) return currentUnit
    val allCatalog = savedProducts + AgriCatalog.products
    return findCatalogProduct(productName, allCatalog)?.defaultUnit?.takeIf { it.isNotBlank() } ?: "ml/ltr"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedulesSection(
    farmers: List<CachedFarmerEntity>,
    schedules: List<CachedScheduleEntity>,
    savedProducts: List<AgroProductCatalogItem> = emptyList(),
    dealers: List<DealerMeta> = emptyList(),
    selectedFarmerId: String?,
    onSelectFarmer: (String?) -> Unit,
    onQuickAddFarmer: () -> Unit,
    onBack: () -> Unit,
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
    modifier: Modifier = Modifier
) {
    val activeFarmer = remember(farmers, selectedFarmerId) {
        farmers.firstOrNull { it.id == selectedFarmerId } ?: farmers.firstOrNull()
    }
    var showEditor by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<CachedScheduleEntity?>(null) }
    var selectedCropFilter by remember(activeFarmer?.id) { mutableStateOf<String?>(null) }
    var showFarmerSearchDialog by remember { mutableStateOf(false) }
    var deleteConfirmTarget by remember { mutableStateOf<CachedScheduleEntity?>(null) }
    var quickDosageTarget by remember { mutableStateOf<Pair<CachedScheduleEntity, Int>?>(null) }
    var isExportingImages by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    if (showEditor && activeFarmer != null) {
        val farmerSchedules = schedules.filter { it.farmerId == activeFarmer.id }
        val nextStep = (farmerSchedules.maxOfOrNull { it.stepNumber } ?: 0L) + 1L
        BackHandler {
            showEditor = false
            editingSchedule = null
        }
        ScheduleEditorScreen(
            farmers = farmers,
            allSchedules = schedules,
            savedProducts = savedProducts,
            initialFarmer = activeFarmer,
            initialSchedule = editingSchedule,
            initialCropFilter = selectedCropFilter,
            nextStepNumber = nextStep,
            onBack = {
                showEditor = false
                editingSchedule = null
            },
            onSave = { farmerId, farmerName, cropName, season, dateIso, dayNum, stepNum, method, products, tip, isDone ->
                onSelectFarmer(farmerId)
                onSaveSchedule(
                    editingSchedule?.id,
                    farmerId,
                    farmerName,
                    cropName,
                    season,
                    dateIso,
                    dayNum,
                    stepNum,
                    method,
                    products,
                    tip,
                    isDone
                )
                showEditor = false
                editingSchedule = null
            },
            modifier = modifier
        )
        return
    }

    BackHandler { onBack() }

    val farmerSchedules = remember(schedules, activeFarmer?.id, selectedCropFilter) {
        val base = if (activeFarmer == null) emptyList()
        else schedules.filter { it.farmerId == activeFarmer.id }
        val filtered = if (selectedCropFilter == null) base
        else {
            val targetCompact = AgriCatalog.compactCropLabel(selectedCropFilter.orEmpty())
            base.filter {
                it.cropName.equals(selectedCropFilter, ignoreCase = true) ||
                    AgriCatalog.compactCropLabel(it.cropName).equals(targetCompact, ignoreCase = true)
            }
        }
        filtered.sortedWith(
            compareBy<CachedScheduleEntity> { it.scheduleDateIso }
                .thenBy { it.dayNumber }
                .thenBy { it.stepNumber }
        )
    }

    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(4.dp))

            // Compact Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("schedules_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Consulting options")
                }
                Text(
                    text = "Schedules (${farmerSchedules.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (activeFarmer != null) {
                    IconButton(
                        onClick = { onExportSchedulePdf(activeFarmer, farmerSchedules) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("schedule_pdf_button")
                    ) {
                        Icon(
                            DurvaIcons.PictureAsPdf,
                            contentDescription = "Save Schedule PDF",
                            tint = Color(0xFF1D4ED8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { onShareSchedulePdf(activeFarmer, farmerSchedules) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("schedule_share_button")
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = "Share Schedule PDF",
                            tint = Color(0xFF15803D),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

        Spacer(Modifier.height(6.dp))

        // Inline Searchable Farmer Selector with Dropdown Arrow (no + Add Farmer button)
        val focusManager = LocalFocusManager.current
        var farmerDropdownExpanded by remember { mutableStateOf(false) }
        var farmerSearchQuery by remember(activeFarmer?.id) { mutableStateOf("") }
        val filteredDropdownFarmers = remember(farmers, farmerSearchQuery) {
            val q = farmerSearchQuery.trim().lowercase(Locale.getDefault())
            if (q.isEmpty()) farmers
            else farmers.filter { f ->
                f.fullName.lowercase(Locale.getDefault()).contains(q) ||
                    f.village.lowercase(Locale.getDefault()).contains(q) ||
                    f.taluka.lowercase(Locale.getDefault()).contains(q) ||
                    f.district.lowercase(Locale.getDefault()).contains(q) ||
                    f.mobileNumber.contains(q)
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            val selectorDisplayValue = if (farmerDropdownExpanded) {
                farmerSearchQuery
            } else {
                AgriBilingualFormatter.toSmartTitleCase(activeFarmer?.fullName.orEmpty())
            }
            val selectorBorderColor = if (farmerDropdownExpanded) {
                Color(0xFF1D4ED8)
            } else {
                Color(0xFF1D4ED8).copy(alpha = 0.35f)
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (farmerDropdownExpanded) 1.4.dp else 1.dp, selectorBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag("schedule_farmer_selector")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = Color(0xFF1D4ED8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = selectorDisplayValue,
                        onValueChange = { typed ->
                            farmerDropdownExpanded = true
                            farmerSearchQuery = typed
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        textStyle = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(Color(0xFF1D4ED8)),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { focusState ->
                                if (focusState.isFocused && !farmerDropdownExpanded && farmers.isNotEmpty()) {
                                    farmerSearchQuery = ""
                                    farmerDropdownExpanded = true
                                }
                            },
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (selectorDisplayValue.isEmpty()) {
                                    Text(
                                        text = if (farmerDropdownExpanded) {
                                            "Type farmer name, village, or mobile..."
                                        } else {
                                            "Select Farmer"
                                        },
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (farmerDropdownExpanded && farmerSearchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { farmerSearchQuery = "" },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (farmers.isNotEmpty()) {
                                if (farmerDropdownExpanded) {
                                    farmerDropdownExpanded = false
                                    farmerSearchQuery = ""
                                    focusManager.clearFocus()
                                } else {
                                    farmerSearchQuery = ""
                                    farmerDropdownExpanded = true
                                }
                            }
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("schedule_farmer_dropdown_arrow")
                    ) {
                        Icon(
                            imageVector = if (farmerDropdownExpanded) {
                                Icons.Filled.KeyboardArrowUp
                            } else {
                                Icons.Filled.KeyboardArrowDown
                            },
                            contentDescription = "Toggle farmer list",
                            tint = Color(0xFF1D4ED8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(Modifier.height(7.dp))

                if (activeFarmer == null) {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Icon(
                                imageVector = DurvaIcons.EventNote,
                                contentDescription = null,
                                tint = Color(0xFF1D4ED8),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text("Select or Add Farmer first", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Button(onClick = onQuickAddFarmer) {
                                Icon(DurvaIcons.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add New Farmer")
                            }
                        }
                    }
                } else {
        val farmerCrops = remember(activeFarmer.cropsJson) {
            ConsultingJsonCodec.decodeCrops(activeFarmer.cropsJson)
        }
        val hierarchyPlace = remember(
            activeFarmer.district,
            activeFarmer.taluka,
            activeFarmer.village,
            activeFarmer.pinCode
        ) {
            formatShortLocationHierarchy(
                district = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.district),
                taluka = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.taluka),
                village = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.village),
                pinCode = activeFarmer.pinCode
            )
        }

        val matchedDealerRecord = remember(activeFarmer.dealerName, dealers) {
            val dName = activeFarmer.dealerName.trim()
            if (dName.isBlank()) null
            else dealers.firstOrNull { it.shopName.equals(dName, ignoreCase = true) }
        }
        val matchedCatalogDealer = remember(activeFarmer.dealerName) {
            val dName = activeFarmer.dealerName.trim()
            if (dName.isBlank()) null
            else AgriCatalog.dealers.firstOrNull { it.shopName.equals(dName, ignoreCase = true) }
        }
        val effectiveDealerOwner = AgriBilingualFormatter.toSmartTitleCase(
            activeFarmer.dealerOwner
                .ifBlank { matchedDealerRecord?.ownerName.orEmpty() }
                .ifBlank { matchedCatalogDealer?.ownerName.orEmpty() }
        )
        val effectiveDealerPhone = activeFarmer.dealerPhone
            .ifBlank { matchedDealerRecord?.mobile.orEmpty() }
            .ifBlank { matchedCatalogDealer?.phone.orEmpty() }
        val formattedFarmerName = remember(activeFarmer.fullName) {
            AgriBilingualFormatter.toSmartTitleCase(activeFarmer.fullName)
        }

        var cachedSchedulePhotoUris by remember(activeFarmer.id, farmerSchedules) {
            mutableStateOf<List<Uri>>(emptyList())
        }

        fun generateAndShareToFarmerWhatsApp(preferCached: Boolean) {
            if (isExportingImages) return
            val existing = cachedSchedulePhotoUris
            if (preferCached && existing.isNotEmpty()) {
                ScheduleImageGenerator.shareScheduleImagesToWhatsApp(
                    context = context,
                    uris = existing,
                    farmerName = formattedFarmerName,
                    farmerPhone = activeFarmer.mobileNumber
                )
                return
            }
            isExportingImages = true
            coroutineScope.launch {
                runCatching {
                    ScheduleImageGenerator.generateSchedulePngUris(
                        context = context,
                        farmer = activeFarmer,
                        schedules = farmerSchedules,
                        savedProducts = savedProducts,
                        dealerPhone = effectiveDealerPhone,
                        dealerOwner = effectiveDealerOwner
                    )
                }.onSuccess { uris ->
                    isExportingImages = false
                    cachedSchedulePhotoUris = uris
                    ScheduleImageGenerator.shareScheduleImagesToWhatsApp(
                        context = context,
                        uris = uris,
                        farmerName = formattedFarmerName,
                        farmerPhone = activeFarmer.mobileNumber
                    )
                }.onFailure {
                    isExportingImages = false
                    Toast.makeText(
                        context,
                        "Failed to generate schedule image",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        // Compact Selected Farmer Header Card:
        // 1) Farmer Name + Farmer Mobile beside name
        // 2) Address below name
        // 3) 3 Action Icons below Address: Photo, Copy, Share
        // 4) Dealer Name + Clickable Dealer Mobile Number
        Surface(
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF162552), Color(0xFF1E3A8A))
                        )
                    )
            ) {
                Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                    // Row 1: Farmer Name + Farmer Mobile directly in front of name
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = formattedFarmerName,
                            fontSize = 15.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeFarmer.mobileNumber.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${activeFarmer.mobileNumber}"))
                                        runCatching { context.startActivity(dial) }
                                    }
                                    .testTag("schedule_farmer_phone_chip")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Phone,
                                        contentDescription = "Call Farmer",
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = activeFarmer.mobileNumber,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Row 2: Short Address (District -> Taluka -> Village -> PIN Code)
                    if (hierarchyPlace.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = hierarchyPlace,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2
                        )
                    }

                    // Row 3: 3 Compact Action Icons below Address (50% smaller Photo, Copy, Share)
                    Spacer(Modifier.height(5.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // 1. Compact Photo Icon (50% smaller)
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color(0xFF15803D),
                            border = BorderStroke(0.8.dp, Color(0xFF86EFAC).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(enabled = !isExportingImages) {
                                    generateAndShareToFarmerWhatsApp(preferCached = false)
                                }
                                .testTag("schedule_export_photo_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            ) {
                                if (isExportingImages) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 1.5.dp,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Creating",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        imageVector = DurvaIcons.ImageExport,
                                        contentDescription = "Photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Photo",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // 2. Compact Copy Icon (50% smaller)
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable {
                                    ScheduleImageGenerator.copyAndOpenWhatsAppForFarmer(
                                        context = context,
                                        farmer = activeFarmer,
                                        schedules = farmerSchedules,
                                        savedProducts = savedProducts,
                                        dealerPhone = effectiveDealerPhone,
                                        dealerOwner = effectiveDealerOwner
                                    )
                                }
                                .testTag("schedule_copy_whatsapp_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            ) {
                                Icon(
                                    imageVector = DurvaIcons.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Copy",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        // 3. Compact Share Icon (50% smaller)
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = Color(0xFF0284C7),
                            border = BorderStroke(0.8.dp, Color(0xFFBAE6FD).copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(enabled = !isExportingImages) {
                                    generateAndShareToFarmerWhatsApp(preferCached = true)
                                }
                                .testTag("schedule_share_whatsapp_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Share",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Row 4: Dealer Name + Clickable Dealer Mobile Number (direct call)
                    if (activeFarmer.dealerName.isNotBlank() || effectiveDealerPhone.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (effectiveDealerPhone.isNotBlank()) {
                                        Modifier.clickable {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$effectiveDealerPhone"))
                                            runCatching { context.startActivity(dial) }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("schedule_dealer_contact_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    DurvaIcons.Storefront,
                                    contentDescription = null,
                                    tint = Color(0xFF93C5FD),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.dealerName)
                                        .ifBlank { "Assigned" },
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (effectiveDealerPhone.isNotBlank()) {
                                    Icon(
                                        Icons.Filled.Phone,
                                        contentDescription = "Call Dealer",
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = effectiveDealerPhone,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp,
                                        color = Color(0xFFFDE68A),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (farmerCrops.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCropFilter == null,
                                    onClick = { selectedCropFilter = null },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFDE68A),
                                        selectedLabelColor = Color(0xFF0F172A),
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White
                                    ),
                                    border = null,
                                    label = { Text("All Crops", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                            items(farmerCrops) { crop ->
                                val shortCrop = AgriCatalog.compactCropLabel(crop.cropName)
                                val label = buildString {
                                    append(shortCrop)
                                    if (crop.variety.isNotBlank()) append(" (${crop.variety})")
                                    if (crop.areaAcres.isNotBlank()) append(" • ${crop.areaAcres}A")
                                }
                                FilterChip(
                                    selected = selectedCropFilter == crop.cropName ||
                                        selectedCropFilter == shortCrop,
                                    onClick = {
                                        selectedCropFilter = if (selectedCropFilter == crop.cropName) null else crop.cropName
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFDE68A),
                                        selectedLabelColor = Color(0xFF0F172A),
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White
                                    ),
                                    border = null,
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Timeline Schedule List with Automatic Gap Day Connector + Direct Dosage Edit
        if (farmerSchedules.isEmpty()) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "empty_schedule_card") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Icon(DurvaIcons.EventNote, contentDescription = null, tint = Color(0xFF1D4ED8), modifier = Modifier.size(38.dp))
                            Spacer(Modifier.height(6.dp))
                            Text("No schedule steps created yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text("Tap the schedule icon below to add a step.", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item(key = "schedule_disclaimer_empty") {
                    ScheduleAdvisoryDisclaimerFooter()
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(farmerSchedules, key = { _, item -> item.id }) { idx, schedule ->
                    if (idx > 0) {
                        val prev = farmerSchedules[idx - 1]
                        val gapDays = daysBetweenIso(prev.scheduleDateIso, schedule.scheduleDateIso)
                        if (gapDays > 0L) {
                            GapDayConnectorPill(
                                prevDateIso = prev.scheduleDateIso,
                                currDateIso = schedule.scheduleDateIso,
                                gapDays = gapDays
                            )
                        }
                    }

                    ScheduleTimelineCard(
                        displayIndex = idx + 1,
                        schedule = schedule,
                        savedProducts = savedProducts,
                        onToggleDone = { onToggleScheduleDone(schedule.id, !schedule.isDone) },
                        onEditDosageClick = { productIndex ->
                            quickDosageTarget = schedule to productIndex
                        },
                        onEdit = {
                            editingSchedule = schedule
                            showEditor = true
                        },
                        onDelete = { deleteConfirmTarget = schedule }
                    )
                }

                item(key = "schedule_disclaimer") {
                    ScheduleAdvisoryDisclaimerFooter()
                }
            }
        }
                }
            }

            if (farmerDropdownExpanded && farmers.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(19f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            farmerDropdownExpanded = false
                            farmerSearchQuery = ""
                            focusManager.clearFocus()
                        }
                )
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = farmerDropdownExpanded && farmers.isNotEmpty(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(20f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, Color(0xFF1D4ED8).copy(alpha = 0.35f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    if (filteredDropdownFarmers.isEmpty()) {
                        Text(
                            text = "No matching farmers found",
                            fontSize = 12.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                        ) {
                            items(filteredDropdownFarmers, key = { it.id }) { farmerOption ->
                                val isSelected = farmerOption.id == activeFarmer?.id
                                val shortLoc = formatShortLocationHierarchy(
                                    district = AgriBilingualFormatter.toSmartTitleCase(farmerOption.district),
                                    taluka = AgriBilingualFormatter.toSmartTitleCase(farmerOption.taluka),
                                    village = AgriBilingualFormatter.toSmartTitleCase(farmerOption.village),
                                    pinCode = farmerOption.pinCode
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) Color(0xFFDBEAFE).copy(alpha = 0.55f)
                                            else Color.Transparent
                                        )
                                        .clickable {
                                            onSelectFarmer(farmerOption.id)
                                            farmerSearchQuery = ""
                                            farmerDropdownExpanded = false
                                            focusManager.clearFocus()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                        .testTag("schedule_farmer_option_${farmerOption.id}")
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = AgriBilingualFormatter.toSmartTitleCase(farmerOption.fullName),
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) Color(0xFF1D4ED8) else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val metaLine = listOfNotNull(
                                            shortLoc.takeIf { it.isNotBlank() },
                                            farmerOption.mobileNumber.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF1D4ED8),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            }
        }
        }

        // Compact animated Calendar + Plus icon button (no "Add Schedule" text)
        if (activeFarmer != null) {
            Surface(
                onClick = {
                    editingSchedule = null
                    showEditor = true
                },
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(1.2.dp, Color(0xFF1D4ED8).copy(alpha = 0.35f)),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 10.dp)
                    .size(50.dp)
                    .testTag("add_schedule_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedAddScheduleIcon(
                        size = 26.dp,
                        tint = Color(0xFF1D4ED8),
                        plusBadgeColor = Color(0xFF15803D)
                    )
                }
            }
        }
    }

    // Direct Dosage Quick Edit Dialog (auto-binds product's default unit such as ml/ltr or kg/acre)
    quickDosageTarget?.let { (targetSchedule, productIndex) ->
        val products = remember(targetSchedule.id, targetSchedule.productsJson) {
            ConsultingJsonCodec.decodeProducts(targetSchedule.productsJson)
        }
        val targetProduct = products.getOrNull(productIndex)
        if (targetProduct != null) {
            QuickDosageEditDialog(
                product = targetProduct,
                savedProducts = savedProducts,
                onDismiss = { quickDosageTarget = null },
                onSaveDosage = { newDosage, newUnit ->
                    val updatedList = products.mapIndexed { i, item ->
                        if (i == productIndex) {
                            item.copy(
                                dosage = newDosage.trim().ifBlank { item.dosage },
                                unit = newUnit.trim().ifBlank {
                                    resolveProductDefaultUnit(item.productName, item.unit, savedProducts)
                                }
                            )
                        } else {
                            item
                        }
                    }
                    onSaveSchedule(
                        targetSchedule.id,
                        targetSchedule.farmerId,
                        targetSchedule.farmerName,
                        targetSchedule.cropName,
                        targetSchedule.season,
                        targetSchedule.scheduleDateIso,
                        targetSchedule.dayNumber,
                        targetSchedule.stepNumber,
                        targetSchedule.method,
                        updatedList,
                        targetSchedule.advisoryTip,
                        targetSchedule.isDone
                    )
                    quickDosageTarget = null
                }
            )
        }
    }

    if (showFarmerSearchDialog) {
        FarmerSearchPickerDialog(
            farmers = farmers,
            onDismiss = { showFarmerSearchDialog = false },
            onSelect = { chosen ->
                onSelectFarmer(chosen.id)
                showFarmerSearchDialog = false
            }
        )
    }

    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text("Delete Schedule Step?") },
            text = {
                Text(
                    "${formatIsoToDisplayWithMarathiWeekday(target.scheduleDateIso)} (${AgriCatalog.formatScheduleMethodEnglishFirst(target.method)}) will be archived."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSchedule(target.id)
                        deleteConfirmTarget = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun QuickDosageEditDialog(
    product: ScheduleProductItem,
    savedProducts: List<AgroProductCatalogItem>,
    onDismiss: () -> Unit,
    onSaveDosage: (newDosage: String, newUnit: String) -> Unit
) {
    val resolvedDefaultUnit = remember(product.productName, product.unit, savedProducts) {
        resolveProductDefaultUnit(product.productName, product.unit, savedProducts)
    }
    var dosageText by remember(product) { mutableStateOf(product.dosage) }
    var unitText by remember(product) { mutableStateOf(resolvedDefaultUnit) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = product.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                val meta = listOf(product.company, product.moa).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Update dosage (unit auto-matched):",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E3A8A)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CompactFormField(
                        value = dosageText,
                        onValueChange = { raw ->
                            dosageText = raw.take(20)
                            if (unitText.isBlank()) {
                                unitText = resolvedDefaultUnit
                            }
                        },
                        label = "Dosage (e.g. 2 / 3)",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_dosage_input")
                    )
                    SearchableSelectTextField(
                        label = "Unit",
                        value = unitText.ifBlank { resolvedDefaultUnit },
                        options = AgriCatalog.doseUnits,
                        onValueSelected = { unitText = it },
                        onManualChange = { unitText = it.take(20) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_unit_select")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveDosage(
                        dosageText.trim().ifBlank { product.dosage },
                        unitText.trim().ifBlank { resolvedDefaultUnit }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                modifier = Modifier.testTag("quick_dosage_save_button")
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

@Composable
private fun GapDayConnectorPill(
    prevDateIso: String,
    currDateIso: String,
    gapDays: Long
) {
    val startShort = prevDateIso.split("-").let { if (it.size == 3) "${it[2]}/${it[1]}" else prevDateIso }
    val endShort = currDateIso.split("-").let { if (it.size == 3) "${it[2]}/${it[1]}" else currDateIso }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFEF3C7),
            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f))
        ) {
            Text(
                text = "Gap $startShort – $endShort ($gapDays Days)",
                fontSize = 11.sp,
                color = Color(0xFF92400E),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            )
        }
    }
}

private fun shortScheduleMethodLabel(rawMethod: String): String =
    AgriCatalog.shortScheduleMethodEnglish(rawMethod)

@Composable
private fun AnimatedMethodBadge(
    label: String,
    rawMethod: String,
    isDone: Boolean,
    modifier: Modifier = Modifier
) {
    val isDrip = rawMethod.contains("ड्रीप", true) || rawMethod.contains("Drip", true)
    val isSpray = rawMethod.contains("फवारणी", true) || rawMethod.contains("Spray", true)
    val isFertilizer = rawMethod.contains("खत", true) || rawMethod.contains("Fertilizer", true)
    val isDrench = rawMethod.contains("ड्रिंचिंग", true) || rawMethod.contains("आळवणी", true) || rawMethod.contains("Drench", true)
    val baseColor = when {
        isDone -> Color(0xFF15803D)
        isDrip -> Color(0xFF0284C7)
        isSpray -> Color(0xFFD97706)
        isFertilizer -> Color(0xFF0D9488)
        else -> Color(0xFF6D28D9)
    }
    val infiniteTransition = rememberInfiniteTransition(label = "method_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "method_scale"
    )
    val bgAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.26f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "method_alpha"
    )
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "method_motion_phase"
    )
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = baseColor.copy(alpha = bgAlpha),
        border = BorderStroke(1.dp, baseColor.copy(alpha = 0.5f)),
        modifier = modifier.scale(pulseScale)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val w = size.width
                val h = size.height
                when {
                    isDrip -> {
                        // Emitter pipe tip at top + animated falling water drop + bottom ripple
                        drawLine(
                            color = baseColor,
                            start = Offset(w * 0.2f, h * 0.12f),
                            end = Offset(w * 0.8f, h * 0.12f),
                            strokeWidth = w * 0.14f,
                            cap = StrokeCap.Round
                        )
                        val dropY = h * (0.28f + 0.52f * phase)
                        val dropPath = Path().apply {
                            moveTo(w * 0.5f, dropY - h * 0.16f)
                            quadraticTo(w * 0.72f, dropY + h * 0.06f, w * 0.5f, dropY + h * 0.16f)
                            quadraticTo(w * 0.28f, dropY + h * 0.06f, w * 0.5f, dropY - h * 0.16f)
                            close()
                        }
                        drawPath(
                            path = dropPath,
                            color = baseColor.copy(alpha = (1.15f - phase * 0.45f).coerceIn(0.35f, 1f))
                        )
                        drawOval(
                            color = baseColor.copy(alpha = (1f - phase).coerceIn(0f, 0.8f)),
                            topLeft = Offset(w * (0.36f - phase * 0.22f), h * 0.84f),
                            size = androidx.compose.ui.geometry.Size(
                                width = w * (0.28f + phase * 0.44f),
                                height = h * 0.12f
                            ),
                            style = Stroke(width = w * 0.08f)
                        )
                    }
                    isSpray -> {
                        // Left spray nozzle + animated expanding 3-ray mist particles
                        drawCircle(
                            color = baseColor,
                            radius = w * 0.13f,
                            center = Offset(w * 0.18f, h * 0.5f)
                        )
                        val reach = 0.30f + 0.62f * phase
                        val alphaFade = (1.05f - phase * 0.75f).coerceIn(0.2f, 1f)
                        val targets = listOf(0.22f, 0.5f, 0.78f)
                        targets.forEach { ty ->
                            val ex = w * reach
                            val ey = h * (0.5f + (ty - 0.5f) * (0.4f + 0.6f * phase))
                            drawLine(
                                color = baseColor.copy(alpha = alphaFade * 0.75f),
                                start = Offset(w * 0.26f, h * 0.5f),
                                end = Offset(ex, ey),
                                strokeWidth = w * 0.08f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = baseColor.copy(alpha = alphaFade),
                                radius = w * (0.07f + 0.03f * phase),
                                center = Offset(ex, ey)
                            )
                        }
                    }
                    isDrench -> {
                        // Pouring drench stream + animated circular splash
                        drawLine(
                            color = baseColor,
                            start = Offset(w * 0.35f, h * 0.15f),
                            end = Offset(w * 0.52f, h * (0.55f + 0.25f * phase)),
                            strokeWidth = w * 0.14f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = baseColor.copy(alpha = (1f - phase * 0.6f).coerceIn(0.2f, 1f)),
                            radius = w * (0.12f + 0.24f * phase),
                            center = Offset(w * 0.54f, h * 0.78f),
                            style = Stroke(width = w * 0.09f)
                        )
                    }
                    else -> {
                        // Pulsing sparkle / granule icon for Basal / Gap / Mix
                        val r = w * (0.24f + 0.12f * kotlin.math.sin(phase * Math.PI).toFloat())
                        val center = Offset(w * 0.5f, h * 0.5f)
                        drawLine(baseColor, Offset(center.x - r, center.y), Offset(center.x + r, center.y), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                        drawLine(baseColor, Offset(center.x, center.y - r), Offset(center.x, center.y + r), strokeWidth = w * 0.12f, cap = StrokeCap.Round)
                        drawCircle(baseColor.copy(alpha = 0.55f), radius = r * 0.55f, center = center)
                    }
                }
            }
            Text(
                text = label,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                color = baseColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ScheduleTimelineCard(
    displayIndex: Int,
    schedule: CachedScheduleEntity,
    savedProducts: List<AgroProductCatalogItem>,
    onToggleDone: () -> Unit,
    onEditDosageClick: (productIndex: Int) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    showEditControls: Boolean = true,
    canToggleDone: Boolean = showEditControls,
    showTechnicalMoa: Boolean = true
) {
    val products = remember(schedule.productsJson) {
        ConsultingJsonCodec.decodeProducts(schedule.productsJson)
    }
    val (shortDate, shortDay) = remember(schedule.scheduleDateIso) {
        formatIsoToCompactDateAndShortMarathiDay(schedule.scheduleDateIso)
    }
    val methodLabel = remember(schedule.method) {
        shortScheduleMethodLabel(schedule.method)
    }
    val cardBg by animateColorAsState(
        targetValue = if (schedule.isDone) Color(0xFFF0FDF4) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(220),
        label = "sched_card_bg"
    )
    val accentColor = if (schedule.isDone) Color(0xFF16A34A) else Color(0xFF1D4ED8)
    val allCatalog = remember(savedProducts) { savedProducts + AgriCatalog.products }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(
            width = 1.dp,
            color = if (schedule.isDone) Color(0xFF16A34A).copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_card_${schedule.id}")
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            // Single-line Header: Day -> Date -> Weekday -> Animated Method -> Pending/Done -> Edit -> Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // 1. Day
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = accentColor,
                ) {
                    Text(
                        text = "${schedule.dayNumber} Days",
                        color = Color.White,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp)
                    )
                }

                // 2. Date
                Text(
                    text = shortDate,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )

                // 3. Weekday
                if (shortDay.isNotBlank()) {
                    Text(
                        text = shortDay,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        maxLines = 1
                    )
                }

                // 4. Animated Drip / Spray / Method
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    AnimatedMethodBadge(
                        label = methodLabel,
                        rawMethod = schedule.method,
                        isDone = schedule.isDone
                    )
                }

                // 5. Pending / Done toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (schedule.isDone) Color(0xFF16A34A) else Color(0xFFE2E8F0),
                    modifier = Modifier
                        .then(if (canToggleDone) Modifier.clickable(onClick = onToggleDone) else Modifier)
                        .testTag("schedule_done_toggle_${schedule.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp)
                    ) {
                        Icon(
                            imageVector = if (schedule.isDone) Icons.Filled.CheckCircle else DurvaIcons.RadioButtonUnchecked,
                            contentDescription = "Status",
                            tint = if (schedule.isDone) Color.White else Color(0xFF334155),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = if (schedule.isDone) "DONE" else "PENDING",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (schedule.isDone) Color.White else Color(0xFF334155),
                            maxLines = 1
                        )
                    }
                }

                if (showEditControls) {
                    // 6. Edit
                    IconButton(onClick = onEdit, modifier = Modifier.size(24.dp)) {
                        Icon(
                            Icons.Filled.Edit,
                            contentDescription = "Edit Schedule",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    // 7. Delete
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(
                            DurvaIcons.DeleteOutline,
                            contentDescription = "Delete Schedule",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (products.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                Spacer(Modifier.height(4.dp))
                products.forEachIndexed { pIdx, product ->
                    val matchedCatalog = findCatalogProduct(product.productName, allCatalog)
                    val (cleanEn, cleanMr) = if (matchedCatalog != null) {
                        AgriBilingualFormatter.toSmartTitleCase(matchedCatalog.name) to matchedCatalog.nameMarathi
                    } else {
                        AgriBilingualFormatter.splitProductBilingualName(product.productName)
                    }
                    val displayName = when {
                        cleanEn.isNotBlank() && cleanMr.isNotBlank() -> "$cleanEn ($cleanMr)"
                        cleanEn.isNotBlank() -> cleanEn
                        else -> product.productName
                    }
                    val resolvedCompany = AgriBilingualFormatter.toSmartTitleCase(
                        product.company.ifBlank { matchedCatalog?.company.orEmpty() }
                    )
                    val resolvedUnit = resolveProductDefaultUnit(product.productName, product.unit, savedProducts)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                fontSize = 13.5.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val sub = if (showTechnicalMoa) {
                                listOf(resolvedCompany, product.moa).filter { it.isNotBlank() }.joinToString(" • ")
                            } else {
                                resolvedCompany
                            }
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFDBEAFE),
                            border = BorderStroke(1.dp, Color(0xFF1D4ED8).copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .then(if (showEditControls) Modifier.clickable { onEditDosageClick(pIdx) } else Modifier)
                                .testTag("edit_dosage_${schedule.id}_$pIdx")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${product.dosage} $resolvedUnit".trim(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E3A8A)
                                )
                                if (showEditControls) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edit dosage",
                                        tint = Color(0xFF1D4ED8),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (pIdx < products.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                    }
                }
            }

            val decodedAdvNote = remember(schedule.advisoryTip) {
                ConsultingJsonCodec.decodeAdvisoryAndNote(schedule.advisoryTip)
            }
            if (decodedAdvNote.advisory.isNotBlank() || decodedAdvNote.note.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            if (decodedAdvNote.advisory.isNotBlank()) {
                                Text(
                                    text = "Advisory: ${decodedAdvNote.advisory}",
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    color = Color(0xFF78350F),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (decodedAdvNote.note.isNotBlank()) {
                                Text(
                                    text = "Note: ${decodedAdvNote.note}",
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    color = Color(0xFF92400E),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleEditorScreen(
    farmers: List<CachedFarmerEntity>,
    allSchedules: List<CachedScheduleEntity>,
    savedProducts: List<AgroProductCatalogItem>,
    initialFarmer: CachedFarmerEntity,
    initialSchedule: CachedScheduleEntity?,
    initialCropFilter: String?,
    nextStepNumber: Long,
    onBack: () -> Unit,
    onSave: (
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
    modifier: Modifier = Modifier
) {
    val schedKey = initialSchedule?.id ?: "__new_${initialFarmer.id}"
    var selectedFarmer by remember(schedKey) { mutableStateOf(initialFarmer) }
    val farmerCrops = remember(selectedFarmer.cropsJson) {
        ConsultingJsonCodec.decodeCrops(selectedFarmer.cropsJson)
    }

    fun latestScheduleFor(farmerId: String, crop: String?): CachedScheduleEntity? {
        val matching = allSchedules.filter { s ->
            s.farmerId == farmerId && (crop.isNullOrBlank() || s.cropName == crop)
        }
        return matching.maxWithOrNull(
            compareBy<CachedScheduleEntity> { it.dayNumber }
                .thenBy { it.scheduleDateIso }
                .thenBy { it.stepNumber }
        )
    }

    fun nextScheduleDefaults(targetFarmer: CachedFarmerEntity, targetCrop: String): Pair<String, Long> {
        val latest = latestScheduleFor(targetFarmer.id, targetCrop)
            ?: latestScheduleFor(targetFarmer.id, null)
        if (latest != null) {
            val nextDay = (latest.dayNumber + 1L).coerceIn(-365L, 2000L)
            val nextDate = addDaysToIso(latest.scheduleDateIso, 1L)
            return nextDate to nextDay
        }
        val crops = ConsultingJsonCodec.decodeCrops(targetFarmer.cropsJson)
        val pruningIso = crops.firstOrNull { it.cropName == targetCrop }?.pruningDateIso
            ?: crops.firstOrNull()?.pruningDateIso
            ?: todayIsoDate()
        val today = todayIsoDate()
        return today to daysBetweenIso(pruningIso, today).coerceAtLeast(1L)
    }

    val initialCropName = remember(schedKey, initialCropFilter) {
        initialSchedule?.cropName
            ?: initialCropFilter?.takeIf { it.isNotBlank() }
            ?: latestScheduleFor(initialFarmer.id, null)?.cropName
            ?: farmerCrops.firstOrNull()?.cropName
            ?: AgriCatalog.crops.first()
    }
    val initialNextPoint = remember(schedKey, initialCropName) {
        if (initialSchedule != null) {
            initialSchedule.scheduleDateIso to initialSchedule.dayNumber
        } else {
            nextScheduleDefaults(initialFarmer, initialCropName)
        }
    }

    var cropName by remember(schedKey) { mutableStateOf(initialCropName) }
    var season by remember(schedKey) {
        mutableStateOf(
            initialSchedule?.season
                ?: latestScheduleFor(initialFarmer.id, initialCropName)?.season?.takeIf { it.isNotBlank() }
                ?: farmerCrops.firstOrNull { it.cropName == initialCropName }?.season
                ?: AgriCatalog.seasonsForCrop(initialCropName).firstOrNull().orEmpty()
        )
    }
    var scheduleDateIso by remember(schedKey) { mutableStateOf(initialNextPoint.first) }
    val pruningBaseIso = remember(farmerCrops, cropName) {
        farmerCrops.firstOrNull { it.cropName == cropName }?.pruningDateIso ?: todayIsoDate()
    }
    var dayNumberText by remember(schedKey) {
        mutableStateOf(initialNextPoint.second.toString())
    }
    var method by remember(schedKey) {
        mutableStateOf(
            AgriCatalog.formatScheduleMethodEnglishFirst(
                initialSchedule?.method ?: AgriCatalog.scheduleMethods.first()
            )
        )
    }
    val initialAdvNote = remember(schedKey) {
        ConsultingJsonCodec.decodeAdvisoryAndNote(initialSchedule?.advisoryTip)
    }
    var advisoryText by remember(schedKey) { mutableStateOf(initialAdvNote.advisory) }
    var noteText by remember(schedKey) { mutableStateOf(initialAdvNote.note) }
    var inlineProductQuery by remember(schedKey) { mutableStateOf("") }
    var inlineFertilizersOnly by remember(schedKey) { mutableStateOf(false) }

    val allCatalogProducts = remember(savedProducts) {
        val seen = HashSet<String>()
        buildList {
            savedProducts.forEach { item ->
                if (seen.add(item.name.lowercase(Locale.getDefault()))) add(item)
            }
            AgriCatalog.products.forEach { item ->
                if (seen.add(item.name.lowercase(Locale.getDefault()))) add(item)
            }
        }
    }

    val selectedProducts = remember(schedKey) {
        mutableStateListOf<ScheduleProductItem>().apply {
            addAll(ConsultingJsonCodec.decodeProducts(initialSchedule?.productsJson))
        }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Compact Top Bar matching Farmer/Dealer/Consultant editor style
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                }
                Text(
                    text = if (initialSchedule == null) "New Schedule" else "Edit Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("Cancel", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        val cleanedProducts = selectedProducts.map { prod ->
                            prod.copy(
                                unit = resolveProductDefaultUnit(prod.productName, prod.unit, savedProducts)
                            )
                        }
                        onSave(
                            selectedFarmer.id,
                            AgriBilingualFormatter.toSmartTitleCase(selectedFarmer.fullName),
                            cropName,
                            season,
                            scheduleDateIso,
                            dayNumberText.toLongOrNull() ?: 1L,
                            initialSchedule?.stepNumber ?: nextStepNumber,
                            AgriCatalog.formatScheduleMethodEnglishFirst(method),
                            cleanedProducts,
                            ConsultingJsonCodec.encodeAdvisoryAndNote(advisoryText, noteText),
                            initialSchedule?.isDone ?: false
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                    shape = RoundedCornerShape(9.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("save_schedule_button")
                ) {
                    Text("Save", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 6.dp, bottom = 14.dp)
        ) {
            // Compact Primary Info Card
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text(
                        text = "PRIMARY INFO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1D4ED8)
                    )

                    SearchableSelectTextField(
                        label = "Farmer",
                        value = AgriBilingualFormatter.toSmartTitleCase(selectedFarmer.fullName),
                        options = farmers.map { AgriBilingualFormatter.toSmartTitleCase(it.fullName) },
                        onValueSelected = { chosenName ->
                            farmers.firstOrNull {
                                AgriBilingualFormatter.toSmartTitleCase(it.fullName).equals(chosenName, ignoreCase = true) ||
                                    it.fullName.equals(chosenName, ignoreCase = true)
                            }?.let { f ->
                                selectedFarmer = f
                                val fCrops = ConsultingJsonCodec.decodeCrops(f.cropsJson)
                                val latestForFarmer = latestScheduleFor(f.id, null)
                                val targetCrop = latestForFarmer?.cropName
                                    ?: fCrops.firstOrNull()?.cropName
                                    ?: cropName
                                cropName = AgriCatalog.compactCropLabel(targetCrop)
                                season = latestForFarmer?.season?.takeIf { it.isNotBlank() }
                                    ?: fCrops.firstOrNull {
                                        AgriCatalog.compactCropLabel(it.cropName) == AgriCatalog.compactCropLabel(targetCrop)
                                    }?.season
                                    ?: AgriCatalog.seasonsForCrop(targetCrop).firstOrNull().orEmpty()
                                if (initialSchedule == null) {
                                    val (nextDate, nextDay) = nextScheduleDefaults(f, targetCrop)
                                    scheduleDateIso = nextDate
                                    dayNumberText = nextDay.toString()
                                }
                            }
                        },
                        onManualChange = {},
                        modifier = Modifier.fillMaxWidth()
                    )

                    val cropOptions = remember(farmerCrops) {
                        (farmerCrops.map { AgriCatalog.compactCropLabel(it.cropName) } + AgriCatalog.crops).distinct()
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        SearchableSelectTextField(
                            label = "Crops",
                            value = AgriCatalog.compactCropLabel(cropName),
                            options = cropOptions,
                            onValueSelected = { chosenCrop ->
                                cropName = chosenCrop
                                val matched = farmerCrops.firstOrNull { it.cropName == chosenCrop }
                                season = latestScheduleFor(selectedFarmer.id, chosenCrop)?.season?.takeIf { it.isNotBlank() }
                                    ?: matched?.season
                                    ?: AgriCatalog.seasonsForCrop(chosenCrop).firstOrNull().orEmpty()
                                if (initialSchedule == null) {
                                    val (nextDate, nextDay) = nextScheduleDefaults(selectedFarmer, chosenCrop)
                                    scheduleDateIso = nextDate
                                    dayNumberText = nextDay.toString()
                                }
                            },
                            onManualChange = { cropName = it },
                            modifier = Modifier.weight(1.25f)
                        )
                        SearchableSelectTextField(
                            label = "Season (हंगाम)",
                            value = season,
                            options = AgriCatalog.seasonsForCrop(cropName),
                            onValueSelected = { season = it },
                            onManualChange = { season = it },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        CompactFormField(
                            value = formatIsoToDisplayWithMarathiWeekday(scheduleDateIso),
                            onValueChange = {},
                            label = "Schedule Date",
                            readOnly = true,
                            onClickWhenReadOnly = { showDatePicker = true },
                            trailingIcon = {
                                Icon(
                                    DurvaIcons.CalendarMonth,
                                    contentDescription = "Pick Date",
                                    tint = Color(0xFF1D4ED8),
                                    modifier = Modifier.size(17.dp)
                                )
                            },
                            modifier = Modifier.weight(1.55f)
                        )
                        CompactFormField(
                            value = dayNumberText,
                            onValueChange = { raw -> dayNumberText = raw.filter { it.isDigit() || it == '-' }.take(4) },
                            label = "Day",
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(0.55f)
                        )
                    }

                    SearchableSelectTextField(
                        label = "Method (पद्धत)",
                        value = method,
                        options = AgriCatalog.scheduleMethods,
                        onValueSelected = { method = it },
                        onManualChange = { method = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Compact Products & Inline Fertilizer Search Card + Direct Dosage
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFF1D4ED8).copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "PRODUCTS (${selectedProducts.size})",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { showProductPicker = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("select_products_button")
                        ) {
                            AnimatedAddProductIcon(
                                size = 28.dp,
                                tint = Color(0xFF1D4ED8),
                                plusBadgeColor = Color(0xFF15803D)
                            )
                        }
                    }

                    CompactSearchBar(
                        value = inlineProductQuery,
                        onValueChange = { inlineProductQuery = it },
                        placeholder = "Search fertilizers or products...",
                        accent = Color(0xFF1D4ED8),
                        trailingAction = {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (inlineFertilizersOnly) Color(0xFF15803D) else Color(0xFF15803D).copy(alpha = 0.12f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { inlineFertilizersOnly = !inlineFertilizersOnly }
                                    .testTag("inline_fertilizer_filter_chip")
                            ) {
                                Text(
                                    text = "Fertilizers",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inlineFertilizersOnly) Color.White else Color(0xFF15803D),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inline_fertilizer_search_input")
                    )

                    if (inlineProductQuery.isNotBlank() || inlineFertilizersOnly) {
                        val inlineMatches = remember(allCatalogProducts, inlineProductQuery, inlineFertilizersOnly) {
                            val q = inlineProductQuery.trim().lowercase(Locale.getDefault())
                            allCatalogProducts.filter { prod ->
                                val fertMatch = !inlineFertilizersOnly ||
                                    prod.category.contains("Fertilizer", ignoreCase = true) ||
                                    prod.category.contains("WSF", ignoreCase = true) ||
                                    prod.category.contains("Micronutrient", ignoreCase = true) ||
                                    prod.category.contains("खते", ignoreCase = true)
                                val qMatch = q.isEmpty() ||
                                    prod.name.lowercase(Locale.getDefault()).contains(q) ||
                                    prod.nameMarathi.lowercase(Locale.getDefault()).contains(q) ||
                                    prod.company.lowercase(Locale.getDefault()).contains(q) ||
                                    prod.moa.lowercase(Locale.getDefault()).contains(q)
                                fertMatch && qMatch
                            }.take(6)
                        }

                        if (inlineMatches.isEmpty() && inlineProductQuery.isNotBlank()) {
                            val customName = AgriBilingualFormatter.toSmartTitleCase(inlineProductQuery.trim())
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF15803D).copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedProducts.add(
                                            ScheduleProductItem(
                                                productName = customName,
                                                company = "",
                                                moa = "",
                                                category = "Fertilizer / WSF (खते / विद्राव्य खते)",
                                                dosage = "1",
                                                unit = "gm/ltr"
                                            )
                                        )
                                        inlineProductQuery = ""
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Add \"$customName\"",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF15803D)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                inlineMatches.forEach { match ->
                                    val displayTitle = if (match.nameMarathi.isNotBlank()) {
                                        "${match.name} (${match.nameMarathi})"
                                    } else {
                                        match.name
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFEFF6FF),
                                        border = BorderStroke(0.8.dp, Color(0xFF1D4ED8).copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedProducts.add(
                                                    ScheduleProductItem(
                                                        productName = match.name,
                                                        company = match.company,
                                                        moa = match.moa,
                                                        category = match.category,
                                                        dosage = match.defaultDose,
                                                        unit = match.defaultUnit.ifBlank { "ml/ltr" }
                                                    )
                                                )
                                                inlineProductQuery = ""
                                            }
                                            .testTag("inline_product_option_${match.name}")
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = displayTitle,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                val sub = listOf(match.company, "${match.defaultDose} ${match.defaultUnit}")
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • ")
                                                if (sub.isNotBlank()) {
                                                    Text(
                                                        text = sub,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = "Add ${match.name}",
                                                tint = Color(0xFF1D4ED8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (selectedProducts.isEmpty()) {
                        Text(
                            text = "Search above or tap + to add products and fertilizers.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        selectedProducts.forEachIndexed { idx, prod ->
                            val resolvedUnit = resolveProductDefaultUnit(prod.productName, prod.unit, savedProducts)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFF1D4ED8).copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(7.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = prod.productName,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val metaSub = listOf(prod.company, prod.moa).filter { it.isNotBlank() }.joinToString(" • ")
                                            if (metaSub.isNotBlank()) {
                                                Text(
                                                    text = metaSub,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { selectedProducts.removeAt(idx) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Remove product",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        CompactFormField(
                                            value = prod.dosage,
                                            onValueChange = { raw ->
                                                selectedProducts[idx] = prod.copy(
                                                    dosage = raw.take(20),
                                                    unit = resolvedUnit
                                                )
                                            },
                                            label = "Dosage (e.g. 2 / 3)",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("editor_product_dosage_$idx")
                                        )
                                        SearchableSelectTextField(
                                            label = "Unit",
                                            value = resolvedUnit,
                                            options = AgriCatalog.doseUnits,
                                            onValueSelected = { selectedProducts[idx] = prod.copy(unit = it) },
                                            onManualChange = { selectedProducts[idx] = prod.copy(unit = it.take(20)) },
                                            modifier = Modifier
                                                .weight(0.95f)
                                                .testTag("editor_product_unit_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Separate Advisory & Note Card (no "टीप")
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(8.dp)
                ) {
                    Text(
                        text = "ADVISORY / NOTE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFD97706)
                    )
                    OutlinedTextField(
                        value = advisoryText,
                        onValueChange = { advisoryText = it.take(500) },
                        label = { Text("Advisory") },
                        placeholder = { Text("Enter farmer advisory...") },
                        textStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_advisory_input")
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(400) },
                        label = { Text("Note") },
                        placeholder = { Text("Enter additional note...") },
                        textStyle = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_note_input")
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
                            scheduleDateIso = iso
                            val anchorSchedule = initialSchedule
                                ?: latestScheduleFor(selectedFarmer.id, cropName)
                                ?: latestScheduleFor(selectedFarmer.id, null)
                            dayNumberText = if (anchorSchedule != null) {
                                (anchorSchedule.dayNumber + daysBetweenIso(anchorSchedule.scheduleDateIso, iso))
                                    .coerceIn(-365L, 2000L)
                                    .toString()
                            } else {
                                daysBetweenIso(pruningBaseIso, iso).coerceAtLeast(1L).toString()
                            }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showProductPicker) {
        ProductCatalogPickerDialog(
            savedProducts = savedProducts,
            alreadySelectedNames = selectedProducts.map { it.productName }.toSet(),
            onDismiss = { showProductPicker = false },
            onAddProduct = { item ->
                selectedProducts.add(
                    ScheduleProductItem(
                        productName = item.name,
                        company = item.company,
                        moa = item.moa,
                        category = item.category,
                        dosage = item.defaultDose,
                        unit = item.defaultUnit.ifBlank { "ml/ltr" }
                    )
                )
            }
        )
    }
}

@Composable
private fun ProductCatalogPickerDialog(
    savedProducts: List<AgroProductCatalogItem>,
    alreadySelectedNames: Set<String>,
    onDismiss: () -> Unit,
    onAddProduct: (AgroProductCatalogItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AgriCatalog.productCategories.first()) }

    val allProducts = remember(savedProducts) {
        val seen = HashSet<String>()
        buildList {
            savedProducts.forEach { item ->
                if (seen.add(item.name.lowercase(Locale.getDefault()))) add(item)
            }
            AgriCatalog.products.forEach { item ->
                if (seen.add(item.name.lowercase(Locale.getDefault()))) add(item)
            }
        }
    }

    val filtered = remember(allProducts, search, selectedCategory) {
        val q = search.trim().lowercase(Locale.getDefault())
        allProducts.filter { prod ->
            val catMatch = AgriBilingualFormatter.categoryMatchesFilter(prod.category, selectedCategory)
            val qMatch = q.isEmpty() ||
                prod.name.lowercase(Locale.getDefault()).contains(q) ||
                prod.nameMarathi.lowercase(Locale.getDefault()).contains(q) ||
                prod.company.lowercase(Locale.getDefault()).contains(q) ||
                prod.moa.lowercase(Locale.getDefault()).contains(q)
            catMatch && qMatch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Products & Dosage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                CompactSearchBar(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = "Search product, fertilizer, or company...",
                    accent = Color(0xFF1D4ED8)
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AgriCatalog.productCategories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.5.sp) },
                            modifier = Modifier.height(30.dp)
                        )
                    }
                }
                val customQuery = search.trim()
                if (customQuery.isNotEmpty() && allProducts.none { it.name.equals(customQuery, ignoreCase = true) }) {
                    val cleanCustomName = AgriBilingualFormatter.toSmartTitleCase(customQuery)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF15803D).copy(alpha = 0.12f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAddProduct(
                                    AgroProductCatalogItem(
                                        name = cleanCustomName,
                                        company = "",
                                        moa = "",
                                        category = if (selectedCategory == AgriCatalog.productCategories.first()) {
                                            "Fertilizer / WSF (खते / विद्राव्य खते)"
                                        } else {
                                            selectedCategory
                                        },
                                        defaultDose = "1",
                                        defaultUnit = "ml/ltr"
                                    )
                                )
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Add \"$cleanCustomName\" (Custom Product)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(290.dp)
                ) {
                    items(filtered, key = { it.name }) { item ->
                        val isAdded = item.name in alreadySelectedNames ||
                            "${item.name} (${item.nameMarathi})" in alreadySelectedNames
                        val titleLine = if (item.nameMarathi.isNotBlank()) {
                            "${item.name} (${item.nameMarathi})"
                        } else {
                            item.name
                        }
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isAdded) Color(0xFFDBEAFE) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(titleLine, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                    Text(
                                        listOf(item.company, item.moa, "${item.defaultDose} ${item.defaultUnit}")
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onAddProduct(item) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(if (isAdded) "+ Again" else "+ Add", fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (alreadySelectedNames.isEmpty()) "Done"
                        else "Done (${alreadySelectedNames.size})"
                    )
                }
            }
        }
    }
}

@Composable
private fun FarmerSearchPickerDialog(
    farmers: List<CachedFarmerEntity>,
    onDismiss: () -> Unit,
    onSelect: (CachedFarmerEntity) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, farmers) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) farmers
        else farmers.filter {
            it.fullName.lowercase(Locale.getDefault()).contains(q) ||
                it.village.lowercase(Locale.getDefault()).contains(q) ||
                it.taluka.lowercase(Locale.getDefault()).contains(q) ||
                it.district.lowercase(Locale.getDefault()).contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Farmer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactSearchBar(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search farmer name or village...",
                    accent = Color(0xFF1D4ED8)
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(270.dp)
                ) {
                    items(filtered, key = { it.id }) { farmer ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(farmer) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = AgriBilingualFormatter.toSmartTitleCase(farmer.fullName),
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2
                                )
                                val loc = formatShortLocationHierarchy(
                                    district = AgriBilingualFormatter.toSmartTitleCase(farmer.district),
                                    taluka = AgriBilingualFormatter.toSmartTitleCase(farmer.taluka),
                                    village = AgriBilingualFormatter.toSmartTitleCase(farmer.village),
                                    pinCode = farmer.pinCode
                                )
                                if (loc.isNotBlank()) {
                                    Text(
                                        text = loc,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun FarmerPortalScheduleScreen(
    companyName: String,
    session: ActiveCompanySession,
    farmers: List<CachedFarmerEntity>,
    schedules: List<CachedScheduleEntity>,
    records: List<CachedRecordEntity>,
    isSyncing: Boolean,
    onToggleScheduleDone: (scheduleId: String, done: Boolean) -> Unit,
    onRefreshSync: () -> Unit,
    onSwitchAccount: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val savedProducts = remember(records) {
        records.filter { it.recordType.equals("Product", ignoreCase = true) && !it.isDeleted }
            .map { rec ->
                val meta = AgriBilingualFormatter.formatProductMeta(
                    ConsultingJsonCodec.decodeProductMeta(
                        rec.notes,
                        rec.title,
                        rec.subtitle,
                        rec.amountInr
                    )
                )
                AgroProductCatalogItem(
                    name = meta.productName.ifBlank { AgriBilingualFormatter.toSmartTitleCase(rec.title) },
                    company = meta.company.takeUnless { it.equals("N/A", ignoreCase = true) }.orEmpty(),
                    moa = meta.moa.takeUnless { it.equals("N/A", ignoreCase = true) }.orEmpty(),
                    category = meta.category.takeUnless { it.equals("N/A", ignoreCase = true) }.orEmpty()
                        .ifBlank { "Fertilizer / WSF (खते / विद्राव्य खते)" },
                    defaultDose = meta.defaultDose.takeUnless { it.equals("N/A", ignoreCase = true) }.orEmpty().ifBlank { "1" },
                    defaultUnit = meta.defaultUnit.takeUnless { it.equals("N/A", ignoreCase = true) }.orEmpty().ifBlank { "ml/ltr" },
                    nameMarathi = meta.productNameMarathi.takeUnless { it.equals("N/A", ignoreCase = true) }.orEmpty()
                )
            }
    }

    val dealers = remember(records) {
        records.filter { it.recordType.equals("Dealer", ignoreCase = true) && !it.isDeleted }
            .map { rec ->
                ConsultingJsonCodec.decodeDealerMeta(
                    rec.notes,
                    rec.title,
                    rec.subtitle,
                    rec.locationName
                )
            }
    }

    val activeFarmer = remember(farmers, session.staffId, session.loginId) {
        val targetMobile = CompanyCrypto.normalizeFarmerMobileLoginId(session.loginId)
        farmers.firstOrNull { !it.isDeleted && it.id == session.staffId }
            ?: farmers.firstOrNull {
                !it.isDeleted &&
                    targetMobile.isNotBlank() &&
                    CompanyCrypto.normalizeFarmerMobileLoginId(it.mobileNumber) == targetMobile
            }
    }

    val farmerSettings = remember(activeFarmer?.cropsJson) {
        ConsultingJsonCodec.decodeFarmerSettings(activeFarmer?.cropsJson)
    }
    val hideDoneSteps = farmerSettings.scheduleVisibilityMode == FarmerScheduleVisibility.HIDE_DONE.key

    var selectedCropFilter by remember(activeFarmer?.id) { mutableStateOf<String?>(null) }

    val totalDoneCount = remember(schedules, activeFarmer?.id, selectedCropFilter) {
        val fId = activeFarmer?.id ?: return@remember 0
        val targetCompact = selectedCropFilter?.let { AgriCatalog.compactCropLabel(it) }
        schedules.count {
            !it.isDeleted &&
                it.farmerId == fId &&
                (selectedCropFilter.isNullOrBlank() ||
                    it.cropName.equals(selectedCropFilter, ignoreCase = true) ||
                    AgriCatalog.compactCropLabel(it.cropName).equals(targetCompact, ignoreCase = true)) &&
                it.isDone
        }
    }

    val farmerSchedules = remember(schedules, activeFarmer?.id, selectedCropFilter, hideDoneSteps) {
        val fId = activeFarmer?.id ?: return@remember emptyList()
        val list = schedules.filter { !it.isDeleted && it.farmerId == fId }
        val cropFiltered = if (selectedCropFilter.isNullOrBlank()) {
            list
        } else {
            val targetCompact = AgriCatalog.compactCropLabel(selectedCropFilter.orEmpty())
            list.filter {
                it.cropName.equals(selectedCropFilter, ignoreCase = true) ||
                    AgriCatalog.compactCropLabel(it.cropName).equals(targetCompact, ignoreCase = true)
            }
        }
        val visibilityFiltered = if (hideDoneSteps) {
            cropFiltered.filter { !it.isDone }
        } else {
            cropFiltered
        }
        visibilityFiltered.sortedWith(
            compareBy<CachedScheduleEntity> { it.scheduleDateIso }
                .thenBy { it.dayNumber }
                .thenBy { it.stepNumber }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Company + Farmer Portal Top Header Bar
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = DurvaNavy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                DurvaKavachLogo(size = 34.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = companyName.ifBlank { "PS Durva Kavach Private Limited" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DurvaGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Farmer Schedule Portal",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onRefreshSync,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("farmer_portal_sync_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = DurvaGold,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = DurvaIcons.Sync,
                            contentDescription = "Sync Schedule",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                TextButton(
                    onClick = onSwitchAccount,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("farmer_portal_switch_button")
                ) {
                    Text(
                        text = "Switch",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DurvaGold
                    )
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("farmer_portal_signout_button")
                ) {
                    Icon(
                        imageVector = DurvaIcons.Logout,
                        contentDescription = "Sign Out",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (activeFarmer == null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp)
                ) {
                    Icon(
                        imageVector = DurvaIcons.EventNote,
                        contentDescription = null,
                        tint = Color(0xFF1D4ED8),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Syncing schedule for ${AgriBilingualFormatter.toSmartTitleCase(session.displayName).ifBlank { session.loginId }}...",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap Sync Now below if schedules are not visible.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onRefreshSync) {
                        Icon(DurvaIcons.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sync Now")
                    }
                }
            }
            return@Column
        }

        val farmerCrops = remember(activeFarmer.cropsJson) {
            ConsultingJsonCodec.decodeCrops(activeFarmer.cropsJson)
        }
        val hierarchyPlace = remember(
            activeFarmer.district,
            activeFarmer.taluka,
            activeFarmer.village,
            activeFarmer.pinCode
        ) {
            formatShortLocationHierarchy(
                district = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.district),
                taluka = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.taluka),
                village = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.village),
                pinCode = activeFarmer.pinCode
            )
        }
        val matchedDealer = remember(activeFarmer.dealerName, dealers) {
            dealers.firstOrNull {
                it.shopName.equals(activeFarmer.dealerName.trim(), ignoreCase = true) ||
                    it.ownerName.equals(activeFarmer.dealerName.trim(), ignoreCase = true)
            }
        }
        val effectiveDealerPhone = remember(activeFarmer.dealerPhone, matchedDealer) {
            activeFarmer.dealerPhone.ifBlank { matchedDealer?.mobile.orEmpty() }
        }

        // Farmer Header Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
                        )
                    )
                    .padding(horizontal = 11.dp, vertical = 9.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.fullName),
                            fontSize = 15.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeFarmer.mobileNumber.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = activeFarmer.mobileNumber,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    if (hierarchyPlace.isNotBlank()) {
                        Text(
                            text = hierarchyPlace,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (activeFarmer.dealerName.isNotBlank() || effectiveDealerPhone.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (effectiveDealerPhone.isNotBlank()) {
                                        Modifier.clickable {
                                            val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$effectiveDealerPhone"))
                                            runCatching { context.startActivity(dial) }
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    DurvaIcons.Storefront,
                                    contentDescription = null,
                                    tint = Color(0xFF93C5FD),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = AgriBilingualFormatter.toSmartTitleCase(activeFarmer.dealerName)
                                        .ifBlank { "Assigned" },
                                    fontSize = 10.5.sp,
                                    color = Color(0xFFE2E8F0),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (effectiveDealerPhone.isNotBlank()) {
                                    Icon(
                                        Icons.Filled.Phone,
                                        contentDescription = "Call Dealer",
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = effectiveDealerPhone,
                                        fontSize = 10.5.sp,
                                        color = Color(0xFFFDE68A),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (farmerCrops.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCropFilter == null,
                                    onClick = { selectedCropFilter = null },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFDE68A),
                                        selectedLabelColor = Color(0xFF0F172A),
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White
                                    ),
                                    border = null,
                                    label = { Text("All Crops", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                            items(farmerCrops) { crop ->
                                val shortCrop = AgriCatalog.compactCropLabel(crop.cropName)
                                val label = buildString {
                                    append(shortCrop)
                                    if (crop.variety.isNotBlank()) append(" (${crop.variety})")
                                    if (crop.areaAcres.isNotBlank()) append(" • ${crop.areaAcres}A")
                                }
                                FilterChip(
                                    selected = selectedCropFilter == crop.cropName ||
                                        selectedCropFilter == shortCrop,
                                    onClick = {
                                        selectedCropFilter = if (selectedCropFilter == crop.cropName) null else crop.cropName
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFDE68A),
                                        selectedLabelColor = Color(0xFF0F172A),
                                        containerColor = Color.White.copy(alpha = 0.14f),
                                        labelColor = Color.White
                                    ),
                                    border = null,
                                    label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        if (farmerSchedules.isEmpty()) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "portal_empty_schedule") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Icon(
                                imageVector = if (hideDoneSteps && totalDoneCount > 0) Icons.Filled.CheckCircle else DurvaIcons.EventNote,
                                contentDescription = null,
                                tint = if (hideDoneSteps && totalDoneCount > 0) Color(0xFF15803D) else Color(0xFF1D4ED8),
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (hideDoneSteps && totalDoneCount > 0) {
                                    "All schedules completed ($totalDoneCount Done)"
                                } else {
                                    "No schedule available yet"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                item(key = "portal_schedule_disclaimer_empty") {
                    ScheduleAdvisoryDisclaimerFooter()
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(farmerSchedules, key = { _, item -> item.id }) { idx, schedule ->
                    if (idx > 0) {
                        val prev = farmerSchedules[idx - 1]
                        val gapDays = daysBetweenIso(prev.scheduleDateIso, schedule.scheduleDateIso)
                        if (gapDays > 0L) {
                            GapDayConnectorPill(
                                prevDateIso = prev.scheduleDateIso,
                                currDateIso = schedule.scheduleDateIso,
                                gapDays = gapDays
                            )
                        }
                    }

                    ScheduleTimelineCard(
                        displayIndex = idx + 1,
                        schedule = schedule,
                        savedProducts = savedProducts,
                        onToggleDone = {
                            val nextDone = !schedule.isDone
                            onToggleScheduleDone(schedule.id, nextDone)
                            if (nextDone && hideDoneSteps) {
                                Toast.makeText(context, "Schedule marked Done", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onEditDosageClick = {},
                        onEdit = {},
                        onDelete = {},
                        showEditControls = false,
                        canToggleDone = true,
                        showTechnicalMoa = false
                    )
                }

                item(key = "portal_schedule_disclaimer") {
                    ScheduleAdvisoryDisclaimerFooter()
                }
            }
        }
    }
}

@Composable
private fun ScheduleAdvisoryDisclaimerFooter() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFFFFBEB),
        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .testTag("schedule_disclaimer_footer")
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = Color(0xFFD97706),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
            )
            Text(
                text = SCHEDULE_ADVISORY_DISCLAIMER_MR,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF78350F)
            )
        }
    }
}
