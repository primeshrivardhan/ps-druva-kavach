package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import com.example.ui.components.DurvaIcons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.CachedChatMessageEntity
import com.example.model.VerticalType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConsultingHubScreen(
    activeVertical: VerticalType,
    activeVerticalId: Long,
    activeBusinessName: String,
    activeBranch: String,
    messages: List<CachedChatMessageEntity>,
    onSendMessage: (senderRole: String, body: String) -> Unit
) {
    val roles = remember(activeVertical, activeVerticalId) {
        when {
            activeVerticalId == 1L || activeVertical == VerticalType.CONSULTING ->
                listOf("CONSULTANT", "FARMER", "DEALER", "MANAGER")
            activeVertical == VerticalType.AGRI_CENTER ->
                listOf("AGRI_OFFICER", "FARMER", "DEALER")
            activeVertical == VerticalType.LOGISTICS ->
                listOf("DISPATCHER", "DRIVER", "CLIENT")
            else -> listOf("MANAGER", "CLIENT", "STAFF")
        }
    }

    var draft by remember { mutableStateOf("") }
    var activePersona by remember(activeVerticalId) { mutableStateOf(roles.first()) }
    LaunchedEffect(roles) {
        if (activePersona !in roles) activePersona = roles.first()
    }

    val timeFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "$activeBusinessName Hub",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "$activeBranch • Vertical #$activeVerticalId",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(roles) { role ->
                FilterChip(
                    selected = activePersona == role,
                    onClick = { activePersona = role },
                    label = { Text(role) },
                    modifier = Modifier.testTag("chat_role_$role")
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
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
                                imageVector = DurvaIcons.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Start a $activeBusinessName thread",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Real-time messages for $activeBusinessName sync across devices.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isClientSide = msg.senderRole == "CLIENT" || msg.senderRole == "FARMER"
                    Row(
                        horizontalArrangement = if (isClientSide) Arrangement.Start else Arrangement.End,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isClientSide) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            },
                            modifier = Modifier.fillMaxWidth(0.84f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${msg.senderName} • ${msg.senderRole}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${timeFormatter.format(Date(msg.createdAtEpochMs))} • ${msg.syncStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (msg.syncStatus == "SYNCED") Color(0xFF16A34A) else Color(0xFFD97706)
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(1000) },
                placeholder = { Text("Message in $activeBusinessName Hub...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
                maxLines = 3
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(activePersona, draft)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .size(50.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
            }
        }
    }
}
