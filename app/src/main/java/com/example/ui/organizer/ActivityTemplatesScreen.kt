package com.example.ui.organizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.farm.SessionCrop
import com.example.data.model.organizer.FarmActivityTemplate
import com.example.domain.organizer.ActivityScheduleEngine
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.PrimaryButton
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import java.text.DateFormat
import java.util.Date

@Composable
fun ActivityTemplatesScreen(
    state: FarmOrganizerUiState,
    viewModel: FarmOrganizerViewModel,
    isMarathi: Boolean,
    onBackClick: () -> Unit
) {
    var draft by remember { mutableStateOf(FarmActivityTemplate()) }
    var editOpen by remember { mutableStateOf(false) }
    var generationTemplate by remember { mutableStateOf<FarmActivityTemplate?>(null) }
    var archiveTemplate by remember { mutableStateOf<FarmActivityTemplate?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = if (isMarathi) "कृती वेळापत्रक" else "Activity Templates",
                subtitle = if (isMarathi) "पेरणीनंतरच्या दिवसांनुसार कृती नियोजन" else "Reusable sowing-relative crop activity schedules",
                onBack = onBackClick,
                backDescription = if (isMarathi) "मागे" else "Back"
            )
        },
        floatingActionButton = {
            KrushiFloatingActionButton(
                text = if (isMarathi) "नवीन टेम्पलेट" else "New Template",
                icon = Icons.Default.Add,
                onClick = { draft = FarmActivityTemplate(); editOpen = true }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (isMarathi) "प्रत्येक टेम्पलेटमध्ये पेरणीनंतरचे दिवस आणि सूचना किती दिवस आधी द्यायची ते ठरवा. तारखा निवडलेल्या पीक सत्राच्या पेरणी दिनांकावरून मोजल्या जातात."
                            else "Set the day window and reminder lead time for each activity. Dates are calculated from the selected crop session's sowing date; no spray or treatment dates are preconfigured.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                if (state.error != null) item { Text(state.error, color = MaterialTheme.colorScheme.error) }
                if (state.statusMessage != null) {
                    item {
                        Text(
                            state.statusMessage,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (state.templates.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Default.EventRepeat,
                            title = if (isMarathi) "अजून टेम्पलेट नाही" else "No Activity Templates Yet",
                            subtitle = if (isMarathi) "तुमच्या शेती पद्धतीनुसार कृती तयार करा." else "Add schedules that match your farming practice.",
                            actionLabel = if (isMarathi) "टेम्पलेट तयार करा" else "Create Template",
                            onAction = { draft = FarmActivityTemplate(); editOpen = true }
                        )
                    }
                }
                items(state.templates, key = { it.id }) { template ->
                    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.EventRepeat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    template.title,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 8.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(onClick = { draft = template; editOpen = true }) {
                                    Text(if (isMarathi) "बदला" else "Edit", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                IconButton(onClick = { archiveTemplate = template }) {
                                    Icon(Icons.Default.Archive, contentDescription = if (isMarathi) "संग्रहित" else "Archive")
                                }
                            }
                            if (template.details.isNotBlank()) {
                                Text(template.details, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusBadge(
                                    label = "${if (isMarathi) "दिवस" else "Day"} ${template.windowStartDay}–${template.windowEndDay}",
                                    status = BadgeStatus.SUCCESS
                                )
                                StatusBadge(
                                    label = "${if (isMarathi) "आधी सूचना" else "Lead"}: ${template.reminderLeadDays}d",
                                    status = BadgeStatus.INFO
                                )
                            }
                            PrimaryButton(
                                text = if (isMarathi) "पीकासाठी कृती तयार करा" else "Schedule for a crop",
                                icon = Icons.Default.PlayArrow,
                                onClick = { generationTemplate = template }
                            )
                        }
                    }
                }
            }
        }
    }

    if (editOpen) AlertDialog(
        onDismissRequest = { editOpen = false },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (draft.id.isBlank()) if (isMarathi) "नवीन कृती टेम्पलेट" else "New activity template" else if (isMarathi) "टेम्पलेट बदला" else "Edit template", fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "टेम्पलेट माहिती" else "Template Configuration"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(draft.title, { draft = draft.copy(title = it) }, label = { Text(if (isMarathi) "कृतीचे नाव" else "Activity name") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(draft.details, { draft = draft.copy(details = it) }, label = { Text(if (isMarathi) "तपशील / सूचना" else "Details / instructions") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), minLines = 2)
                    OutlinedTextField(draft.windowStartDay.toString(), { v -> v.toIntOrNull()?.let { draft = draft.copy(windowStartDay = it) } }, label = { Text(if (isMarathi) "सुरुवातीचा दिवस (पेरणीनंतर)" else "Window start day after sowing") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(draft.windowEndDay.toString(), { v -> v.toIntOrNull()?.let { draft = draft.copy(windowEndDay = it) } }, label = { Text(if (isMarathi) "शेवटचा दिवस (पेरणीनंतर)" else "Window end day after sowing") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(draft.reminderLeadDays.toString(), { v -> v.toIntOrNull()?.let { draft = draft.copy(reminderLeadDays = it) } }, label = { Text(if (isMarathi) "किती दिवस आधी सूचना" else "Notify this many days before") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(draft.notificationHour.toString(), { v -> v.toIntOrNull()?.let { draft = draft.copy(notificationHour = it) } }, label = { Text(if (isMarathi) "सूचनेची वेळ (0–23)" else "Notification hour (0–23)") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            }
        },
        confirmButton = { Button(enabled = draft.title.isNotBlank() && !state.saving, shape = RoundedCornerShape(12.dp), onClick = { viewModel.saveTemplate(draft) { editOpen = false } }) { Text(if (isMarathi) "जतन" else "Save") } },
        dismissButton = { TextButton(onClick = { editOpen = false }) { Text(if (isMarathi) "रद्द" else "Cancel") } }
    )

    generationTemplate?.let { template ->
        var selectedCrop by remember(template.id) { mutableStateOf<SessionCrop?>(null) }
        var expanded by remember(template.id) { mutableStateOf(false) }
        val candidates = state.crops.filterNot { it.isArchived }
        val window = selectedCrop?.let { runCatching { ActivityScheduleEngine.calculateWindow(it.sowingDateMillis, template) }.getOrNull() }
        AlertDialog(
            onDismissRequest = { generationTemplate = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (isMarathi) "कृती पीक सत्राशी जोडा" else "Schedule activity for a crop", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        OutlinedButton(onClick = { expanded = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(selectedCrop?.let { "${it.cropName} · ${state.sessions.firstOrNull { s -> s.id == it.sessionId }?.sessionName.orEmpty()}" } ?: if (isMarathi) "पीक निवडा" else "Select a crop")
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            candidates.forEach { crop ->
                                val sessionName = state.sessions.firstOrNull { it.id == crop.sessionId }?.sessionName.orEmpty()
                                DropdownMenuItem(text = { Text("${crop.cropName} · $sessionName") }, onClick = { selectedCrop = crop; expanded = false })
                            }
                        }
                    }
                    selectedCrop?.let { crop ->
                        Text("${if (isMarathi) "पेरणी" else "Sown"}: ${formatDate(crop.sowingDateMillis, isMarathi)}")
                        if (window != null) Text("${if (isMarathi) "कृतीची वेळ" else "Activity window"}: ${formatDate(window.startMillis, isMarathi)} – ${formatDate(window.endMillis, isMarathi)}\n${if (isMarathi) "सूचना" else "Notification"}: ${formatDate(window.notifyAtMillis, isMarathi)}")
                    }
                    if (candidates.isEmpty()) Text(if (isMarathi) "सक्रिय पीक नोंदी उपलब्ध नाहीत." else "No crop records are available.")
                }
            },
            confirmButton = {
                Button(
                    enabled = selectedCrop != null && !state.saving,
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        selectedCrop?.let { crop -> viewModel.generateReminder(template, crop) { generationTemplate = null } }
                    }
                ) { Text(if (isMarathi) "स्मरणपत्र तयार करा" else "Create reminder") }
            },
            dismissButton = { TextButton(onClick = { generationTemplate = null }) { Text(if (isMarathi) "रद्द" else "Cancel") } }
        )
    }

    archiveTemplate?.let { current ->
        AlertDialog(
            onDismissRequest = { archiveTemplate = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(if (isMarathi) "टेम्पलेट संग्रहित करायचे?" else "Archive template?", fontWeight = FontWeight.Bold) },
            text = { Text(current.title) },
            confirmButton = { TextButton(onClick = { viewModel.archiveTemplate(current.id); archiveTemplate = null }) { Text(if (isMarathi) "संग्रहित" else "Archive") } },
            dismissButton = { TextButton(onClick = { archiveTemplate = null }) { Text(if (isMarathi) "रद्द" else "Cancel") } }
        )
    }
}

private fun formatDate(millis: Long, isMarathi: Boolean = false): String {
    val locale = if (isMarathi) java.util.Locale("mr") else java.util.Locale.ENGLISH
    return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(millis))
}
