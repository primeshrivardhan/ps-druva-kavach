package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CachedFarmerEntity
import com.example.data.local.CachedRecordEntity
import com.example.data.local.CachedScheduleEntity
import com.example.model.AgriBilingualFormatter
import com.example.model.AgroProductCatalogItem
import com.example.model.ConsultingJsonCodec
import com.example.model.FarmerCropItem
import com.example.model.FarmerPortalSettings
import com.example.model.ScheduleProductItem
import com.example.ui.components.AnimatedConsultant2DIcon
import com.example.ui.components.AnimatedDealer2DIcon
import com.example.ui.components.AnimatedFarmer2DIcon
import com.example.ui.components.AnimatedProduct2DIcon
import com.example.ui.components.AnimatedSchedule2DIcon
import com.example.ui.components.DurvaIcons
import com.example.ui.components.DurvaKavachLogo
import java.text.NumberFormat

enum class ConsultingModule(
    val title: String,
    val accent: Color
) {
    FARMER("Farmer", Color(0xFF15803D)),
    SCHEDULE("Schedule", Color(0xFF1D4ED8)),
    PRODUCT("Product", Color(0xFFD97706)),
    DEALER("Dealer", Color(0xFF4F46E5)),
    CONSULTANT("Consultant", Color(0xFF0F4C81))
}

@Composable
fun ConsultingDashboardContent(
    selectedModule: ConsultingModule?,
    records: List<CachedRecordEntity>,
    farmers: List<CachedFarmerEntity>,
    schedules: List<CachedScheduleEntity>,
    selectedScheduleFarmerId: String?,
    @Suppress("UNUSED_PARAMETER") inrFormat: NumberFormat,
    onSelectModule: (ConsultingModule?) -> Unit,
    onSaveStructuredRecord: (
        existingId: String?,
        recordType: String,
        title: String,
        subtitle: String,
        locationName: String,
        latitude: Double,
        longitude: Double,
        amountInr: Double,
        notes: String?
    ) -> Unit,
    onSoftDeleteRecord: (String) -> Unit,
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
    allowedModules: Set<ConsultingModule> = ConsultingModule.entries.toSet(),
    isAdmin: Boolean = false,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var startFarmerAddMode by remember { mutableStateOf(false) }
    val visibleModules = remember(allowedModules) {
        ConsultingModule.entries.filter { it in allowedModules }
    }

    when (selectedModule) {
        null -> {
            BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = modifier.fillMaxSize()
            ) {
                val isCompactWidth = maxWidth < 390.dp
                val columnCount = if (maxWidth >= 640.dp) 3 else 2
                val iconSize = when {
                    isCompactWidth -> 52.dp
                    maxWidth >= 640.dp -> 62.dp
                    else -> 58.dp
                }
                val gridGap = if (isCompactWidth) 10.dp else 14.dp

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columnCount),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                    verticalArrangement = Arrangement.spacedBy(gridGap),
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "consulting_hero_banner") {
                        AnimatedConsultingHeroBanner(onOpenSettings = onOpenSettings)
                    }
                    items(visibleModules, key = { it.name }) { module ->
                        ConsultingModuleCard(
                            module = module,
                            iconSize = iconSize,
                            onClick = {
                                startFarmerAddMode = false
                                onSelectModule(module)
                            }
                        )
                    }
                }
            }
        }

        ConsultingModule.FARMER -> {
            val savedDealers = remember(records, farmers) {
                val fromRecords = records
                    .filter { it.recordType.equals("Dealer", ignoreCase = true) && !it.isDeleted && it.title.isNotBlank() }
                    .map { AgriBilingualFormatter.toSmartTitleCase(it.title) }
                val fromFarmers = farmers
                    .mapNotNull { it.dealerName.trim().takeIf { name -> name.isNotBlank() } }
                    .map { AgriBilingualFormatter.toSmartTitleCase(it) }
                (fromRecords + fromFarmers).filter { it.isNotBlank() }.distinct()
            }
            FarmersSection(
                farmers = farmers,
                savedDealers = savedDealers,
                startInAddMode = startFarmerAddMode,
                isAdmin = isAdmin,
                onConsumedStartAddMode = { startFarmerAddMode = false },
                onBack = { onSelectModule(null) },
                onSaveFarmer = onSaveFarmer,
                onDeleteFarmer = onDeleteFarmer,
                onExportFarmersPdf = onExportFarmersPdf,
                onOpenFarmerSchedule = { farmerId ->
                    onSelectScheduleFarmer(farmerId)
                    onSelectModule(ConsultingModule.SCHEDULE)
                },
                modifier = modifier
            )
        }

        ConsultingModule.SCHEDULE -> {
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
            val savedDealersMeta = remember(records) {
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
            SchedulesSection(
                farmers = farmers,
                schedules = schedules,
                savedProducts = savedProducts,
                dealers = savedDealersMeta,
                selectedFarmerId = selectedScheduleFarmerId,
                onSelectFarmer = onSelectScheduleFarmer,
                onQuickAddFarmer = {
                    startFarmerAddMode = true
                    onSelectModule(ConsultingModule.FARMER)
                },
                onBack = { onSelectModule(null) },
                onSaveSchedule = onSaveSchedule,
                onToggleScheduleDone = onToggleScheduleDone,
                onDeleteSchedule = onDeleteSchedule,
                onExportSchedulePdf = onExportSchedulePdf,
                onShareSchedulePdf = onShareSchedulePdf,
                modifier = modifier
            )
        }

        ConsultingModule.DEALER -> {
            val dealerRecords = remember(records) {
                records.filter { it.recordType.equals("Dealer", ignoreCase = true) }
            }
            DealersSection(
                records = dealerRecords,
                onBack = { onSelectModule(null) },
                onSaveDealer = { existingId, title, subtitle, locationName, lat, lng, notesJson ->
                    onSaveStructuredRecord(
                        existingId,
                        "Dealer",
                        title,
                        subtitle,
                        locationName,
                        lat,
                        lng,
                        0.0,
                        notesJson
                    )
                },
                onSoftDelete = onSoftDeleteRecord,
                modifier = modifier
            )
        }

        ConsultingModule.CONSULTANT -> {
            val consultantRecords = remember(records) {
                records.filter { it.recordType.equals("Consultant", ignoreCase = true) }
            }
            ConsultantsSection(
                records = consultantRecords,
                onBack = { onSelectModule(null) },
                onSaveConsultant = { existingId, title, subtitle, locationName, lat, lng, notesJson ->
                    onSaveStructuredRecord(
                        existingId,
                        "Consultant",
                        title,
                        subtitle,
                        locationName,
                        lat,
                        lng,
                        0.0,
                        notesJson
                    )
                },
                onSoftDelete = onSoftDeleteRecord,
                modifier = modifier
            )
        }

        ConsultingModule.PRODUCT -> {
            val productRecords = remember(records) {
                records.filter { it.recordType.equals("Product", ignoreCase = true) }
            }
            ProductsSection(
                records = productRecords,
                onBack = { onSelectModule(null) },
                onSaveProduct = { existingId, title, subtitle, locationName, amountInr, notesJson ->
                    onSaveStructuredRecord(
                        existingId,
                        "Product",
                        title,
                        subtitle,
                        locationName,
                        16.8524,
                        74.5815,
                        amountInr,
                        notesJson
                    )
                },
                onSoftDelete = onSoftDeleteRecord,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AnimatedConsultingHeroBanner(
    onOpenSettings: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "consulting_hero")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_dot_pulse"
    )
    val glowScale by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_logo_scale"
    )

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
                        colors = listOf(
                            Color(0xFF0B1F3A),
                            Color(0xFF1E3A8A),
                            Color(0xFF0F766E)
                        )
                    )
                )
                .padding(start = 12.dp, end = 4.dp, top = 7.dp, bottom = 7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.scale(glowScale)) {
                    DurvaKavachLogo(size = 30.dp)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4ADE80).copy(alpha = pulseAlpha))
                        )
                        Text(
                            text = "AGRI CONSULTING SUITE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.7.sp,
                            color = Color(0xFFFDE68A),
                            maxLines = 1
                        )
                    }
                    Text(
                        text = "PS Durva Kavach Private Limited",
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = DurvaIcons.Settings,
                        contentDescription = "Settings",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsultingModuleCard(
    module: ConsultingModule,
    iconSize: Dp = 58.dp,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
        label = "module_tile_scale"
    )
    val floatTransition = rememberInfiniteTransition(label = "tile_float_${module.name}")
    val floatY by floatTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 2300 + (module.ordinal * 210),
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tile_float_y"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .scale(tileScale)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(
                    bounded = true,
                    color = module.accent
                ),
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag("consulting_option_${module.name.lowercase()}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(iconSize + 10.dp)
                .offset(y = floatY.dp)
        ) {
            ConsultingModuleAnimatedIcon(module = module, size = iconSize)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = module.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConsultingModuleAnimatedIcon(
    module: ConsultingModule,
    size: androidx.compose.ui.unit.Dp
) {
    when (module) {
        ConsultingModule.FARMER -> AnimatedFarmer2DIcon(size = size)
        ConsultingModule.SCHEDULE -> AnimatedSchedule2DIcon(size = size)
        ConsultingModule.PRODUCT -> AnimatedProduct2DIcon(size = size)
        ConsultingModule.DEALER -> AnimatedDealer2DIcon(size = size)
        ConsultingModule.CONSULTANT -> AnimatedConsultant2DIcon(size = size)
    }
}
