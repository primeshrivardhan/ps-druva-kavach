package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import com.example.ui.components.DurvaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CachedBusinessEntity
import com.example.model.VerticalType
import com.example.ui.components.DurvaKavachLogo
import com.example.ui.theme.DurvaGold
import com.example.ui.theme.DurvaNavy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessesScreen(
    businesses: List<CachedBusinessEntity>,
    activeVerticalId: Long,
    onSelectBusiness: (CachedBusinessEntity) -> Unit,
    onAddBusiness: (name: String, sector: String, branchLocation: String, description: String?) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val activeBiz = remember(businesses, activeVerticalId) {
        businesses.firstOrNull { it.verticalId == activeVerticalId } ?: businesses.firstOrNull()
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (dropdownExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "businesses_dropdown_chevron"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "brand_banner_anim")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_shift"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Animated single-line corporate header + single Add icon right beside it
            Card(
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    DurvaNavy,
                                    Color(0xFF143C5A),
                                    DurvaNavy
                                ),
                                start = Offset(shimmerShift * 600f, 0f),
                                end = Offset(shimmerShift * 600f + 450f, 180f)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DurvaKavachLogo(size = 34.dp)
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
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = DurvaGold,
                            modifier = Modifier.size(40.dp)
                        ) {
                            IconButton(
                                onClick = { showAddSheet = true },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("add_business_button")
                            ) {
                                Icon(
                                    imageVector = DurvaIcons.AddBusiness,
                                    contentDescription = "Add new business",
                                    tint = DurvaNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Dropdown selector for all business verticals
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dropdownExpanded = !dropdownExpanded }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("businesses_dropdown_trigger")
                    ) {
                        Icon(
                            imageVector = DurvaIcons.BusinessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = activeBiz?.name ?: "Select Business",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (dropdownExpanded) "Collapse businesses" else "Expand businesses",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(24.dp)
                                .rotate(chevronRotation)
                        )
                    }

                    AnimatedVisibility(
                        visible = dropdownExpanded,
                        enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                        exit = shrinkVertically(tween(180)) + fadeOut(tween(180))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            businesses.forEachIndexed { index, biz ->
                                val accent = when (biz.sector) {
                                    "CONSULTING" -> VerticalType.CONSULTING.primaryColor
                                    "AGRI_CENTER" -> VerticalType.AGRI_CENTER.primaryColor
                                    "LOGISTICS" -> VerticalType.LOGISTICS.primaryColor
                                    else -> Color(0xFF334155)
                                }
                                val icon = when (biz.sector) {
                                    "CONSULTING" -> DurvaIcons.BusinessCenter
                                    "AGRI_CENTER" -> DurvaIcons.Agriculture
                                    "LOGISTICS" -> DurvaIcons.LocalShipping
                                    else -> DurvaIcons.Business
                                }
                                val isSelected = biz.verticalId == activeVerticalId
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isSelected) accent.copy(alpha = 0.08f) else Color.Transparent
                                        )
                                        .clickable {
                                            dropdownExpanded = false
                                            onSelectBusiness(biz)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("business_card_${biz.verticalId}")
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = accent.copy(alpha = 0.14f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = biz.name,
                                            tint = accent,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = biz.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open ${biz.name}",
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (index < businesses.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        ModalBottomSheet(onDismissRequest = { showAddSheet = false }) {
            AddBusinessSheetContent(
                onDismiss = { showAddSheet = false },
                onSave = { name, sector, branch, desc ->
                    onAddBusiness(name, sector, branch, desc)
                    showAddSheet = false
                }
            )
        }
    }
}

@Composable
private fun AddBusinessSheetContent(
    onDismiss: () -> Unit,
    onSave: (name: String, sector: String, branchLocation: String, description: String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var sector by remember { mutableStateOf("GENERAL") }
    var branchLocation by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Add New Business",
            style = MaterialTheme.typography.titleLarge
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(80) },
            label = { Text("Business Name (e.g., Dairy, Real Estate, Finance)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_business_name_input")
        )
        OutlinedTextField(
            value = branchLocation,
            onValueChange = { branchLocation = it.take(120) },
            label = { Text("Branch / City (e.g., Sangli, Pune, Kolhapur)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_business_branch_input")
        )
        Text(
            text = "Sector Template",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("CONSULTING", "AGRI_CENTER", "LOGISTICS", "GENERAL")) { item ->
                FilterChip(
                    selected = sector == item,
                    onClick = { sector = item },
                    label = { Text(item) }
                )
            }
        }
        OutlinedTextField(
            value = description,
            onValueChange = { description = it.take(300) },
            label = { Text("Scope / Notes (Optional)") },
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
                        name,
                        sector,
                        branchLocation.ifBlank { "PS Durva Kavach Branch" },
                        description.ifBlank { null }
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_new_business_button")
            ) {
                Text("Create Business")
            }
        }
    }
}
