package com.example.ui.organizer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.FarmNote
import com.example.data.model.organizer.GiveTakeRecord
import com.example.domain.organizer.ActivityCalendarEngine
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import java.text.DateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmOrganizerScreen(
    state: FarmOrganizerUiState,
    viewModel: FarmOrganizerViewModel,
    isMarathi: Boolean,
    onManageTemplates: () -> Unit,
    onBackClick: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var noteSearch by remember { mutableStateOf("") }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedCalendarDate by remember { mutableStateOf(LocalDate.now()) }
    var showAllReminders by remember { mutableStateOf(true) }
    var noteDraft by remember { mutableStateOf(FarmNote()) }
    var reminderDraft by remember { mutableStateOf(FarmActivityReminder(dueAtMillis = System.currentTimeMillis() + 86_400_000L)) }
    var giveTakeDraft by remember { mutableStateOf(GiveTakeRecord(expectedReturnAtMillis = System.currentTimeMillis() + 86_400_000L)) }
    var noteDialog by remember { mutableStateOf(false) }
    var reminderDialog by remember { mutableStateOf(false) }
    var giveTakeDialog by remember { mutableStateOf(false) }
    var deleteReminderTarget by remember { mutableStateOf<FarmActivityReminder?>(null) }
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
    val tabs = listOf(
        text(isMarathi, "Reminders", "स्मरणपत्रे"),
        text(isMarathi, "Give & Take", "देणे-घेणे"),
        text(isMarathi, "Notes", "नोंदी")
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = text(isMarathi, "Farm Organizer", "शेती आयोजक"),
                subtitle = text(isMarathi, "Schedules, give-and-take ledger & farm notes", "स्मरणपत्रे, देणे-घेणे आणि नोंदी"),
                onBack = onBackClick,
                backDescription = text(isMarathi, "Back", "मागे"),
                actions = {
                    OutlinedButton(
                        onClick = onManageTemplates,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(text(isMarathi, "Templates", "टेम्पलेट"), fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        },
        floatingActionButton = {
            KrushiFloatingActionButton(
                text = text(isMarathi, "Add", "जोडा"),
                icon = Icons.Default.Add,
                onClick = {
                    when (selectedTab) {
                        0 -> {
                            reminderDraft = FarmActivityReminder(dueAtMillis = System.currentTimeMillis() + 86_400_000L)
                            reminderDialog = true
                        }
                        1 -> {
                            giveTakeDraft = GiveTakeRecord(expectedReturnAtMillis = System.currentTimeMillis() + 86_400_000L)
                            giveTakeDialog = true
                        }
                        else -> {
                            noteDraft = FarmNote()
                            noteDialog = true
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, label ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(label, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
            if (state.error != null) {
                Text(
                    state.error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            if (selectedTab == 0) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showAllReminders = !showAllReminders }) {
                        Text(
                            text(
                                isMarathi,
                                if (showAllReminders) "Selected day" else "All",
                                if (showAllReminders) "निवडलेला दिवस" else "सर्व"
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                ActivityMonthCalendar(
                    month = calendarMonth,
                    selectedDate = selectedCalendarDate,
                    reminders = state.reminders,
                    isMarathi = isMarathi,
                    onMonthChange = { month -> calendarMonth = month; selectedCalendarDate = month.atDay(1) },
                    onSelectDate = { selectedCalendarDate = it; showAllReminders = false }
                )
            }
            if (selectedTab == 2) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    KrushiSearchBar(
                        query = noteSearch,
                        onQueryChange = { noteSearch = it },
                        placeholder = text(isMarathi, "Search notes...", "नोंदी शोधा...")
                    )
                }
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            val visibleReminders = if (showAllReminders) state.reminders else ActivityCalendarEngine.remindersOnDate(state.reminders, selectedCalendarDate)
                            if (visibleReminders.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.Event,
                                        title = text(isMarathi, "No Reminders Scheduled", "या तारखेला कृती नाही"),
                                        subtitle = text(isMarathi, "No activities for this date. Add a template or reminder.", "या तारखेला कृती नाही. टेम्पलेट किंवा स्मरणपत्र जोडा.")
                                    )
                                }
                            }
                            items(visibleReminders, key = { "rem_${it.id}" }) { item ->
                                ReminderCard(
                                    item = item,
                                    isMarathi = isMarathi,
                                    onEdit = { reminderDraft = item; reminderDialog = true },
                                    onToggleComplete = { viewModel.toggleReminderCompletion(item) },
                                    onStatus = { status -> viewModel.setReminderStatus(item, status) },
                                    onPostpone = { viewModel.postponeReminder(item) },
                                    onDelete = { deleteReminderTarget = item }
                                )
                            }
                        }
                        1 -> {
                            if (state.giveTakeRecords.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.SwapHoriz,
                                        title = text(isMarathi, "No Give & Take Records", "देणे-घेणे नोंद नाही"),
                                        subtitle = text(isMarathi, "No items or amounts recorded yet.", "अजून वस्तू किंवा रक्कम नोंदवली नाही.")
                                    )
                                }
                            }
                            items(state.giveTakeRecords, key = { "gt_${it.id}" }) { item ->
                                GiveTakeCard(
                                    item = item,
                                    isMarathi = isMarathi,
                                    onEdit = { giveTakeDraft = item; giveTakeDialog = true },
                                    onStatus = { status, returned -> viewModel.setGiveTakeStatus(item, status, returned) }
                                )
                            }
                        }
                        else -> {
                            val visibleNotes = state.notes.filter { note ->
                                note.title.contains(noteSearch, ignoreCase = true) ||
                                    note.body.contains(noteSearch, ignoreCase = true) ||
                                    note.category.contains(noteSearch, ignoreCase = true) ||
                                    note.farmName.contains(noteSearch, ignoreCase = true)
                            }
                            if (visibleNotes.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Default.NoteAlt,
                                        title = text(isMarathi, "No Matching Notes", "नोंदी सापडल्या नाहीत"),
                                        subtitle = text(isMarathi, "No matching notes. Add a note or change the search.", "नोंदी सापडल्या नाहीत. नोंद जोडा किंवा शोध बदला.")
                                    )
                                }
                            }
                            items(visibleNotes, key = { "note_${it.id}" }) { item ->
                                NoteCard(
                                    item = item,
                                    isMarathi = isMarathi,
                                    onEdit = { noteDraft = item; noteDialog = true },
                                    onArchive = { viewModel.archiveNote(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (noteDialog) AlertDialog(
        onDismissRequest = { noteDialog = false },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(text(isMarathi, if (noteDraft.id.isBlank()) "New note" else "Edit note", if (noteDraft.id.isBlank()) "नवीन नोंद" else "नोंद बदला"), fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(
                number = 1,
                title = text(isMarathi, "Note Details", "नोंदीचा तपशील")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(noteDraft.title, { noteDraft = noteDraft.copy(title = it) }, label = { Text(text(isMarathi, "Title", "शीर्षक")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(noteDraft.category, { noteDraft = noteDraft.copy(category = it) }, label = { Text(text(isMarathi, "Category", "प्रकार")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    EntityLinkDropdown(
                        label = text(isMarathi, "Farm", "शेत"),
                        emptyLabel = text(isMarathi, "No farm link", "शेत जोडू नका"),
                        selectedId = noteDraft.farmId,
                        options = state.farms.map { it.id to it.farmName },
                        isMarathi = isMarathi
                    ) { id ->
                        val farm = state.farms.firstOrNull { it.id == id }
                        noteDraft = noteDraft.copy(farmId = id, farmName = farm?.farmName.orEmpty(), plotId = null, plotName = null, sessionId = null, sessionName = null, cropId = null, cropName = null)
                    }
                    EntityLinkDropdown(
                        label = text(isMarathi, "Plot", "प्लॉट"),
                        emptyLabel = text(isMarathi, "No plot link", "प्लॉट जोडू नका"),
                        selectedId = noteDraft.plotId,
                        options = state.plots.filter { it.farmId == noteDraft.farmId }.map { it.id to it.name },
                        isMarathi = isMarathi,
                        enabled = !noteDraft.farmId.isNullOrBlank()
                    ) { id ->
                        val plot = state.plots.firstOrNull { it.id == id }
                        noteDraft = noteDraft.copy(plotId = id, plotName = plot?.name)
                    }
                    EntityLinkDropdown(
                        label = text(isMarathi, "Crop session", "पीक हंगाम"),
                        emptyLabel = text(isMarathi, "No session link", "हंगाम जोडू नका"),
                        selectedId = noteDraft.sessionId,
                        options = state.sessions.filter { it.farmId == noteDraft.farmId }.map { it.id to it.sessionName },
                        isMarathi = isMarathi,
                        enabled = !noteDraft.farmId.isNullOrBlank()
                    ) { id ->
                        val session = state.sessions.firstOrNull { it.id == id }
                        noteDraft = noteDraft.copy(sessionId = id, sessionName = session?.sessionName, cropId = null, cropName = null)
                    }
                    EntityLinkDropdown(
                        label = text(isMarathi, "Crop", "पीक"),
                        emptyLabel = text(isMarathi, "No crop link", "पीक जोडू नका"),
                        selectedId = noteDraft.cropId,
                        options = state.crops.filter { it.sessionId == noteDraft.sessionId }.map { it.id to it.cropName },
                        isMarathi = isMarathi,
                        enabled = !noteDraft.sessionId.isNullOrBlank()
                    ) { id ->
                        val crop = state.crops.firstOrNull { it.id == id }
                        noteDraft = noteDraft.copy(cropId = id, cropName = crop?.cropName)
                    }
                    OutlinedTextField(noteDraft.body, { noteDraft = noteDraft.copy(body = it) }, label = { Text(text(isMarathi, "Description", "तपशील")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), minLines = 3)
                }
            }
        },
        confirmButton = { Button(enabled = noteDraft.title.isNotBlank() && !state.saving, shape = RoundedCornerShape(12.dp), onClick = { viewModel.saveNote(noteDraft) { noteDialog = false } }) { Text(text(isMarathi, "Save", "जतन करा")) } },
        dismissButton = { TextButton(onClick = { noteDialog = false }) { Text(text(isMarathi, "Cancel", "रद्द")) } }
    )

    if (reminderDialog) AlertDialog(
        onDismissRequest = { reminderDialog = false },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(text(isMarathi, if (reminderDraft.id.isBlank()) "New reminder" else "Edit reminder", if (reminderDraft.id.isBlank()) "नवीन स्मरणपत्र" else "स्मरणपत्र बदला"), fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(
                number = 1,
                title = text(isMarathi, "Activity Schedule", "कृती वेळापत्रक")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(reminderDraft.title, { reminderDraft = reminderDraft.copy(title = it) }, label = { Text(text(isMarathi, "Activity", "कृती")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    DateButton(reminderDraft.dueAtMillis, isMarathi) { reminderDraft = com.example.domain.organizer.ActivityScheduleEngine.moveDueDate(reminderDraft, it) }
                    OutlinedTextField(reminderDraft.notes, { reminderDraft = reminderDraft.copy(notes = it) }, label = { Text(text(isMarathi, "Notes", "नोंदी")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), minLines = 2)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = reminderDraft.title.isNotBlank() && reminderDraft.dueAtMillis > 0L && !state.saving,
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    val statusToSave = if (reminderDraft.id.isBlank()) "PENDING" else reminderDraft.status.ifBlank { "PENDING" }
                    viewModel.saveReminder(reminderDraft.copy(status = statusToSave)) { reminderDialog = false }
                }
            ) {
                Text(text(isMarathi, "Save", "जतन करा"))
            }
        },
        dismissButton = { TextButton(onClick = { reminderDialog = false }) { Text(text(isMarathi, "Cancel", "रद्द")) } }
    )

    deleteReminderTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteReminderTarget = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(text(isMarathi, "Delete reminder?", "स्मरणपत्र हटवायचे का?"), fontWeight = FontWeight.Bold) },
            text = { Text(target.title) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteReminder(target) { deleteReminderTarget = null }
                }) {
                    Text(text(isMarathi, "Delete", "हटवा"), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteReminderTarget = null }) {
                    Text(text(isMarathi, "Cancel", "रद्द"))
                }
            }
        )
    }

    if (giveTakeDialog) AlertDialog(
        onDismissRequest = { giveTakeDialog = false },
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(text(isMarathi, if (giveTakeDraft.id.isBlank()) "New Give & Take" else "Edit Give & Take", if (giveTakeDraft.id.isBlank()) "नवीन देणे-घेणे" else "देणे-घेणे बदला"), fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(
                number = 1,
                title = text(isMarathi, "Transaction Details", "देवाण-घेवाण तपशील")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { giveTakeDraft = giveTakeDraft.copy(direction = "GAVE") }, shape = RoundedCornerShape(10.dp)) { Text(text(isMarathi, "I gave", "मी दिले")) }
                        OutlinedButton(onClick = { giveTakeDraft = giveTakeDraft.copy(direction = "TOOK") }, shape = RoundedCornerShape(10.dp)) { Text(text(isMarathi, "I took", "मी घेतले")) }
                    }
                    OutlinedTextField(giveTakeDraft.personName, { giveTakeDraft = giveTakeDraft.copy(personName = it) }, label = { Text(text(isMarathi, "Person", "व्यक्तीचे नाव")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(giveTakeDraft.phoneNumber, { giveTakeDraft = giveTakeDraft.copy(phoneNumber = it) }, label = { Text(text(isMarathi, "Mobile (optional)", "मोबाईल (ऐच्छिक)")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(giveTakeDraft.item, { giveTakeDraft = giveTakeDraft.copy(item = it) }, label = { Text(text(isMarathi, "Item or amount", "वस्तू किंवा रक्कम")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(giveTakeDraft.quantity.toString(), { v -> v.toDoubleOrNull()?.let { giveTakeDraft = giveTakeDraft.copy(quantity = it) } }, label = { Text(text(isMarathi, "Quantity", "प्रमाण")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(giveTakeDraft.unit, { giveTakeDraft = giveTakeDraft.copy(unit = it) }, label = { Text(text(isMarathi, "Unit", "एकक")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    DateButton(giveTakeDraft.transactionAtMillis, isMarathi, text(isMarathi, "Transaction date", "व्यवहाराची तारीख")) { giveTakeDraft = giveTakeDraft.copy(transactionAtMillis = it) }
                    DateButton(giveTakeDraft.expectedReturnAtMillis, isMarathi, text(isMarathi, "Expected return date", "परत करण्याची तारीख")) { giveTakeDraft = giveTakeDraft.copy(expectedReturnAtMillis = it) }
                    OutlinedTextField(giveTakeDraft.notes, { giveTakeDraft = giveTakeDraft.copy(notes = it) }, label = { Text(text(isMarathi, "Notes", "नोंदी")) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth(), minLines = 2)
                }
            }
        },
        confirmButton = { Button(enabled = giveTakeDraft.personName.isNotBlank() && giveTakeDraft.item.isNotBlank() && giveTakeDraft.quantity > 0 && !state.saving, shape = RoundedCornerShape(12.dp), onClick = { viewModel.saveGiveTake(giveTakeDraft.copy(status = "PENDING")) { giveTakeDialog = false } }) { Text(text(isMarathi, "Save", "जतन करा")) } },
        dismissButton = { TextButton(onClick = { giveTakeDialog = false }) { Text(text(isMarathi, "Cancel", "रद्द")) } }
    )
}

@Composable
private fun ReminderCard(
    item: FarmActivityReminder,
    isMarathi: Boolean,
    onEdit: () -> Unit,
    onToggleComplete: () -> Unit,
    onStatus: (String) -> Unit,
    onPostpone: () -> Unit,
    onDelete: () -> Unit
) {
    StandardTonalCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = item.status == "COMPLETED",
                onCheckedChange = { onToggleComplete() }
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                val start = item.windowStartMillis.takeIf { it > 0L } ?: item.dueAtMillis
                val end = item.windowEndMillis.takeIf { it > 0L } ?: item.dueAtMillis
                val whenLabel = if (start != end) "${dateLabel(start, isMarathi)} – ${dateLabel(end, isMarathi)}" else dateLabel(item.dueAtMillis, isMarathi)
                Text(whenLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(item.cropName, item.sessionName, item.farmName)
                    .filterNot { it.isNullOrBlank() }
                    .joinToString(" · ")
                    .takeIf { it.isNotBlank() }
                    ?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall)
                StatusBadge(
                    label = item.status,
                    status = when (item.status) {
                        "COMPLETED" -> BadgeStatus.SUCCESS
                        "CANCELLED" -> BadgeStatus.ERROR
                        else -> BadgeStatus.WARNING
                    }
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = text(isMarathi, "Delete reminder", "स्मरणपत्र हटवा"),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                if (item.status == "PENDING") {
                    TextButton(onClick = onPostpone) { Text(text(isMarathi, "+1 day", "+१ दिवस")) }
                    TextButton(onClick = { onStatus("COMPLETED") }) { Text(text(isMarathi, "Done", "पूर्ण")) }
                    TextButton(onClick = { onStatus("CANCELLED") }) { Text(text(isMarathi, "Cancel", "रद्द")) }
                }
            }
        }
    }
}

@Composable
private fun ActivityMonthCalendar(
    month: YearMonth,
    selectedDate: LocalDate,
    reminders: List<FarmActivityReminder>,
    isMarathi: Boolean,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val locale = if (isMarathi) Locale("mr") else Locale.ENGLISH
    val monthLabel = month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    val weekdays = if (isMarathi) listOf("रवि", "सोम", "मंगळ", "बुध", "गुरु", "शुक्र", "शनि") else listOf("S", "M", "T", "W", "T", "F", "S")
    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { onMonthChange(month.minusMonths(1)) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = text(isMarathi, "Previous month", "मागील महिना"))
                }
                Text(monthLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = { onMonthChange(month.plusMonths(1)) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = text(isMarathi, "Next month", "पुढील महिना"))
                }
            }
            Row(Modifier.fillMaxWidth()) {
                weekdays.forEach { weekday ->
                    Text(
                        weekday,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ActivityCalendarEngine.monthGrid(month, weekStartsOnMonday = false).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(
                                Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            )
                        } else {
                            val count = ActivityCalendarEngine.remindersOnDate(reminders, date).size
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .padding(2.dp)
                                    .clickable { onSelectDate(date) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (date == selectedDate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        if (count > 0) "${date.dayOfMonth} · $count" else date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (date == selectedDate) FontWeight.Bold else FontWeight.Normal,
                                        color = if (date == selectedDate) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiveTakeCard(
    item: GiveTakeRecord,
    isMarathi: Boolean,
    onEdit: () -> Unit,
    onStatus: (String, Double) -> Unit
) {
    StandardTonalCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text(isMarathi, if (item.direction == "GAVE") "I gave" else "I took", if (item.direction == "GAVE") "मी दिले" else "मी घेतले"),
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                StatusBadge(
                    label = item.status,
                    status = if (item.status == "RETURNED") BadgeStatus.SUCCESS else BadgeStatus.WARNING
                )
            }
            Text("${item.item} · ${item.quantity} ${item.unit}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${text(isMarathi, "Person", "व्यक्ती")}: ${item.personName}", style = MaterialTheme.typography.bodyMedium)
            if (item.expectedReturnAtMillis > 0) Text("${text(isMarathi, "Due", "परत तारीख")}: ${dateLabel(item.expectedReturnAtMillis, isMarathi)}", style = MaterialTheme.typography.bodySmall)
            if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall)
            if (item.status == "PENDING" || item.status == "PARTIALLY_RETURNED") {
                val returned = item.returnedQuantity
                val fullyReturned = returned >= item.quantity
                TextButton(
                    onClick = {
                        onStatus(
                            if (fullyReturned || item.quantity - returned <= 1.0) "RETURNED" else "PARTIALLY_RETURNED",
                            minOf(item.quantity, returned + 1.0)
                        )
                    }
                ) {
                    Icon(Icons.Default.CheckCircle, null)
                    Text(
                        text(
                            isMarathi,
                            if (fullyReturned || item.quantity - returned <= 1.0) "Mark returned" else "Return 1 ${item.unit}",
                            if (fullyReturned || item.quantity - returned <= 1.0) "परत मिळाले" else "१ ${item.unit} परत"
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCard(
    item: FarmNote,
    isMarathi: Boolean,
    onEdit: () -> Unit,
    onArchive: () -> Unit
) {
    StandardTonalCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onEdit
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(item.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onArchive) {
                    Icon(Icons.Default.Archive, contentDescription = text(isMarathi, "Archive", "संग्रहित करा"))
                }
            }
            Text(item.body, style = MaterialTheme.typography.bodyMedium)
            val contextLine = listOf(item.category, item.farmName, item.plotName, item.sessionName, item.cropName)
                .filterNotNull()
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (contextLine.isNotBlank()) {
                Text(contextLine, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EntityLinkDropdown(
    label: String,
    emptyLabel: String,
    selectedId: String?,
    options: List<Pair<String, String>>,
    isMarathi: Boolean,
    enabled: Boolean = true,
    onSelect: (String?) -> Unit
) {
    var expanded by remember(label) { mutableStateOf(false) }
    val selectedName = options.firstOrNull { it.first == selectedId }?.second
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("$label: ${selectedName ?: emptyLabel}")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(emptyLabel) }, onClick = { onSelect(null); expanded = false })
            options.forEach { (id, name) ->
                DropdownMenuItem(text = { Text(name) }, onClick = { onSelect(id); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateButton(millis: Long, isMarathi: Boolean, label: String? = null, onDate: (Long) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    val safeMillis = millis.takeIf { it > 0L } ?: System.currentTimeMillis()
    if (showPicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = safeMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { selectedUtc ->
                            val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = selectedUtc
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    9,
                                    0,
                                    0
                                )
                                set(Calendar.MILLISECOND, 0)
                            }
                            onDate(localCal.timeInMillis)
                        }
                        showPicker = false
                    }
                ) {
                    Text(text(isMarathi, "OK", "निवडा"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(text(isMarathi, "Cancel", "रद्द"))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
    OutlinedButton(
        onClick = { showPicker = true },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.Event, contentDescription = null)
        Spacer(Modifier.size(8.dp))
        Text("${label ?: text(isMarathi, "Date", "तारीख")}: ${dateLabel(safeMillis, isMarathi)}")
    }
}

private fun dateLabel(value: Long, isMarathi: Boolean = false): String {
    val locale = if (isMarathi) Locale("mr") else Locale.ENGLISH
    return DateFormat.getDateInstance(DateFormat.MEDIUM, locale).format(Date(value))
}

private fun text(isMarathi: Boolean, english: String, marathi: String) = if (isMarathi) marathi else english
