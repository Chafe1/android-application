package com.ams.attendance.presentation.intelligence

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ams.attendance.core.design.components.AMSCard
import com.ams.attendance.core.design.components.AMSPrimaryButton
import com.ams.attendance.core.design.components.AMSTopBar
import com.ams.attendance.core.design.components.DemoModeBanner
import com.ams.attendance.core.design.components.EmptyStateView
import com.ams.attendance.core.design.components.SectionHeader
import com.ams.attendance.core.design.components.StatusPill
import com.ams.attendance.core.design.theme.AMSThemeDefaults
import com.ams.attendance.domain.models.RiskLevel
import java.util.Locale

@Composable
fun AiInsightsScreen(
    viewModel: IntelligenceViewModel,
    onOpenAssistant: () -> Unit,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGeneratingSummary.collectAsStateWithLifecycle()
    val ext = AMSThemeDefaults.colors

    LaunchedEffect(state.user?.id) {
        if (summary == null && state.user != null) {
            viewModel.generateSummary()
        }
    }

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Insights",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!state.isLiveAiEnabled) {
                item {
                    DemoModeBanner(
                        "Sample preview · Live AI requires Firebase."
                    )
                }
            }

            item {
                AMSCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            summary?.headline ?: "Loading summary…",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    summary?.let { insight ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            insight.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Tips", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        insight.recommendations.forEach { rec ->
                            Text(
                                "• $rec",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AMSPrimaryButton(
                            text = if (isGenerating) "Updating…" else "Refresh",
                            enabled = !isGenerating,
                            onClick = { viewModel.generateSummary() },
                            modifier = Modifier.weight(1f)
                        )
                        AMSPrimaryButton(
                            text = "Assistant",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = onOpenAssistant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                AMSCard(contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.TrendingUp, null, tint = ext.success)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Snapshot", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "${String.format(Locale.US, "%.1f%%", state.overallPercentage)} overall · " +
                            "${state.courseStats.size} classes · " +
                            "${state.suspiciousAlerts.size} alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { SectionHeader("Check In With (${state.riskAssessments.size})") }

            if (state.riskAssessments.isEmpty()) {
                item {
                    EmptyStateView("All caught up", "Everyone looks on track right now.")
                }
            } else {
                items(state.riskAssessments, key = { it.studentId }) { item ->
                    val (bg, fg) = when (item.riskLevel) {
                        RiskLevel.CRITICAL, RiskLevel.HIGH -> ext.dangerContainer to ext.onDangerContainer
                        RiskLevel.MODERATE -> ext.warningContainer to ext.onWarningContainer
                        RiskLevel.LOW -> ext.successContainer to ext.onSuccessContainer
                    }
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.studentName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                                Text(
                                    "${item.studentNumber} • ${item.departmentName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill("${item.riskLevel.label} (${item.riskScore})", bg, fg)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        item.reasons.forEach { reason ->
                            Text("• $reason", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item { SectionHeader("Unusual Check-Ins (${state.suspiciousAlerts.size})") }

            if (state.suspiciousAlerts.isEmpty()) {
                item {
                    AMSCard(contentPadding = 14.dp) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, null, tint = ext.success)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Everything looks good.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                items(state.suspiciousAlerts, key = { it.id }) { alert ->
                    AMSCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Warning, null, tint = ext.warning, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(alert.title, style = MaterialTheme.typography.titleSmall)
                            }
                            StatusPill(
                                alert.severity,
                                if (alert.severity == "High") ext.dangerContainer else ext.warningContainer,
                                if (alert.severity == "High") ext.onDangerContainer else ext.onWarningContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(alert.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun AiCampusAssistantScreen(
    viewModel: IntelligenceViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isSending by viewModel.isSendingChat.collectAsStateWithLifecycle()
    var draft by rememberSaveable { mutableStateOf("") }

    val quickPrompts = listOf(
        "Lowest class?",
        "How to check in?",
        "How does location work?",
        "My badges"
    )

    Scaffold(
        topBar = {
            AMSTopBar(
                title = "Assistant",
                subtitle = if (state.isLiveAiEnabled) "Live AI" else "Sample replies",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!state.isLiveAiEnabled) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    DemoModeBanner("Sample mode · Live AI requires Firebase.")
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (msg.isFromUser) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (msg.isFromUser) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { viewModel.sendChatMessage(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Ask a question…") },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        viewModel.sendChatMessage(draft)
                        draft = ""
                    },
                    enabled = !isSending && draft.isNotBlank()
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send question",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
