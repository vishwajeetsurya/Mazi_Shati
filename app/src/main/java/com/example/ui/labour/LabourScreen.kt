package com.example.ui.labour

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.data.model.labour.AttendanceStatus
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.PayoutType
import com.example.data.model.labour.WorkerFinancialSummary
import com.example.data.model.labour.WorkerType
import com.example.ui.i18n.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabourScreen(
    state: LabourUiState,
    viewModel: LabourViewModel,
    onBackClick: () -> Unit
) {
    val strings = state.strings

    Scaffold(
        topBar = {
            KrushiFeatureTopBar(
                title = stringResource(id = R.string.labour_title),
                subtitle = stringResource(id = R.string.labour_subtitle),
                onBack = onBackClick,
                backDescription = stringResource(id = R.string.back),
                backModifier = Modifier.testTag("labour_back_button")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = state.currentTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = state.currentTab == LabourTab.WORKERS_LIST,
                    onClick = { viewModel.selectTab(LabourTab.WORKERS_LIST) },
                    text = { Text(strings.workerProfilesTab, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Groups, contentDescription = null) },
                    modifier = Modifier.testTag("tab_workers_list")
                )
                Tab(
                    selected = state.currentTab == LabourTab.ATTENDANCE,
                    onClick = { viewModel.selectTab(LabourTab.ATTENDANCE) },
                    text = { Text(strings.attendanceTab, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                    modifier = Modifier.testTag("tab_attendance")
                )
                Tab(
                    selected = state.currentTab == LabourTab.WAGES_ADVANCE,
                    onClick = { viewModel.selectTab(LabourTab.WAGES_ADVANCE) },
                    text = { Text(strings.wagesAdvanceTab, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Payments, contentDescription = null) },
                    modifier = Modifier.testTag("tab_wages_advance")
                )
                Tab(
                    selected = state.currentTab == LabourTab.ADD_WORKER,
                    onClick = { viewModel.selectTab(LabourTab.ADD_WORKER) },
                    text = { Text(strings.addWorkerTab, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                    modifier = Modifier.testTag("tab_add_worker")
                )
            }

            when (state.currentTab) {
                LabourTab.WORKERS_LIST -> WorkersListTab(state, viewModel)
                LabourTab.ATTENDANCE -> AttendanceTab(state, viewModel)
                LabourTab.WAGES_ADVANCE -> WagesAdvanceTab(state, viewModel)
                LabourTab.ADD_WORKER -> AddWorkerTab(state, viewModel)
            }
        }
    }
}

@Composable
private fun WorkersListTab(
    state: LabourUiState,
    viewModel: LabourViewModel
) {
    val summaries = state.workerSummaries
    val strings = state.strings

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.labour_total_registered_workers),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${summaries.size} ${stringResource(id = R.string.labour_workers_suffix)}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Button(
                            onClick = { viewModel.selectTab(LabourTab.ADD_WORKER) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("quick_add_worker_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(id = R.string.labour_add_short))
                        }
                    }
                }
            }

            if (summaries.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 32.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.noWorkersYet,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = { viewModel.selectTab(LabourTab.ADD_WORKER) }) {
                                Text(strings.addWorkerTab)
                            }
                        }
                    }
                }
            } else {
                items(summaries, key = { it.worker.id }) { summary ->
                    WorkerProfileCard(
                        summary = summary,
                        strings = strings,
                        onQuickAdvance = {
                            viewModel.prepareQuickPayout(summary.worker.id, isSettlement = false)
                        },
                        onSettleWages = {
                            viewModel.prepareQuickPayout(summary.worker.id, isSettlement = true)
                        },
                        onMarkAttendance = { status ->
                            viewModel.quickMarkAttendance(summary.worker, status)
                        },
                        onEditWorker = {
                            viewModel.startEditWorker(summary.worker)
                        },
                        onDeleteWorker = {
                            viewModel.archiveWorker(summary.worker.id)
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun WorkerProfileCard(
    summary: WorkerFinancialSummary,
    strings: com.example.ui.i18n.AppStrings,
    onQuickAdvance: () -> Unit,
    onSettleWages: () -> Unit,
    onMarkAttendance: (AttendanceStatus) -> Unit,
    onEditWorker: () -> Unit = {},
    onDeleteWorker: () -> Unit = {}
) {
    val worker = summary.worker

    val typeLabel = when (worker.typeEnum) {
        WorkerType.FAMILY_LABOUR -> stringResource(id = R.string.labour_type_family)
        WorkerType.DAILY -> stringResource(id = R.string.labour_type_casual)
        WorkerType.MONTHLY -> stringResource(id = R.string.labour_type_monthly)
    }

    val typeContainerColor = when (worker.typeEnum) {
        WorkerType.FAMILY_LABOUR -> MaterialTheme.colorScheme.tertiaryContainer
        WorkerType.DAILY -> MaterialTheme.colorScheme.secondaryContainer
        WorkerType.MONTHLY -> MaterialTheme.colorScheme.primaryContainer
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_card_${worker.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = worker.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (worker.phone.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = worker.phone,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = typeContainerColor
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onEditWorker, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Worker",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDeleteWorker, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Worker",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (worker.specialty.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Work,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = worker.specialty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(id = R.string.labour_daily_rate_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (worker.typeEnum == WorkerType.FAMILY_LABOUR) {
                            stringResource(id = R.string.labour_family_work)
                        } else {
                            "₹${worker.defaultWageRateRupees.toInt()}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(id = R.string.labour_days_worked),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${summary.fullDays} P / ${summary.halfDays} H",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(id = R.string.labour_payable_balance),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₹${summary.remainingBalanceRupees.toInt()}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (summary.remainingBalancePaise > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Text(
                        text = "${stringResource(id = R.string.labour_earned_prefix)} ₹${summary.totalEarnedRupees.toInt()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "${stringResource(id = R.string.labour_advance_prefix)} ₹${summary.totalAdvancesRupees.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(id = R.string.labour_mark_today_attendance),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onMarkAttendance(AttendanceStatus.FULL_DAY) },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(id = R.string.labour_full_short))
                }
                OutlinedButton(
                    onClick = { onMarkAttendance(AttendanceStatus.HALF_DAY) },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(id = R.string.labour_half_short))
                }
                OutlinedButton(
                    onClick = { onMarkAttendance(AttendanceStatus.ABSENT) },
                    modifier = Modifier.weight(1f).height(38.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(id = R.string.labour_absent_short))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickAdvance,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.quickAdvanceButton)
                }

                Button(
                    onClick = onSettleWages,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.settleWageButton)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttendanceTab(
    state: LabourUiState,
    viewModel: LabourViewModel
) {
    val strings = state.strings
    val form = state.attendanceForm
    val attendances = state.attendances
    val workers = state.workers
    val farms = state.farms
    val selectedWorker = workers.find { it.id == form.selectedWorkerId }

    var showDatePicker by remember { mutableStateOf(false) }
    var workerDropdownExpanded by remember { mutableStateOf(false) }
    var farmDropdownExpanded by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()) }
    val selectedDateStr = dateFormat.format(Date(form.dateMillis))

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.todayAttendanceSummary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = selectedDateStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = strings.presentWorkersLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${state.todayPresentCount} ${stringResource(id = R.string.labour_present_suffix)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Column {
                                Text(
                                    text = strings.absentWorkersLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${state.todayAbsentCount} ${stringResource(id = R.string.labour_absent_short)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.totalDayWageLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "₹${state.totalTodayWageRupees.toInt()}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // GROUPED CARD 1: Worker & Timing
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.labour_card_attendance_timing),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${strings.attendanceDateLabel}: $selectedDateStr",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        ExposedDropdownMenuBox(
                            expanded = workerDropdownExpanded,
                            onExpandedChange = { workerDropdownExpanded = it }
                        ) {
                            val selectedWorker = workers.find { it.id == form.selectedWorkerId }
                            OutlinedTextField(
                                value = selectedWorker?.name ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.selectWorkerLabel) },
                                isError = form.workerErrorRes != null,
                                supportingText = form.workerErrorRes?.let { errRes ->
                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = workerDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = workerDropdownExpanded,
                                onDismissRequest = { workerDropdownExpanded = false }
                            ) {
                                workers.forEach { worker ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(worker.name, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "${worker.workerType} • ₹${worker.defaultWageRateRupees.toInt()}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.onAttendanceWorkerSelect(worker.id)
                                            workerDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // GROUPED CARD 2: Status, Farm & Wage Rate
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.labour_card_attendance_task),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = form.status == AttendanceStatus.FULL_DAY,
                                onClick = { viewModel.onAttendanceStatusSelect(AttendanceStatus.FULL_DAY) },
                                label = { Text(strings.statusFullDay) },
                                leadingIcon = if (form.status == AttendanceStatus.FULL_DAY) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.status == AttendanceStatus.HALF_DAY,
                                onClick = { viewModel.onAttendanceStatusSelect(AttendanceStatus.HALF_DAY) },
                                label = { Text(strings.statusHalfDay) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.status == AttendanceStatus.ABSENT,
                                onClick = { viewModel.onAttendanceStatusSelect(AttendanceStatus.ABSENT) },
                                label = { Text(strings.statusAbsent) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        AnimatedVisibility(visible = selectedWorker?.typeEnum == WorkerType.FAMILY_LABOUR) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (form.isUnpaidFamilyLabour) {
                                        if (state.language == AppLanguage.MARATHI) "कुटुंबीयांची विनामूल्य मदत" else "Record as unpaid family help"
                                    } else {
                                        if (state.language == AppLanguage.MARATHI) "कुटुंबीयांना मजुरी द्या" else "Record paid family labour"
                                    },
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Switch(
                                    checked = !form.isUnpaidFamilyLabour,
                                    onCheckedChange = { viewModel.onUnpaidFamilyLabourChange(!it) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = form.workDescription,
                            onValueChange = { viewModel.onAttendanceWorkDescriptionChange(it) },
                            label = { Text(strings.taskActivityLabel) },
                            placeholder = { Text(strings.taskActivityHint) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenuBox(
                            expanded = farmDropdownExpanded,
                            onExpandedChange = { farmDropdownExpanded = it }
                        ) {
                            val selectedFarm = farms.find { it.id == form.selectedFarmId }
                            OutlinedTextField(
                                value = selectedFarm?.farmName ?: stringResource(id = R.string.labour_general_farm),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(id = R.string.filter_by_farm)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = farmDropdownExpanded,
                                onDismissRequest = { farmDropdownExpanded = false }
                            ) {
                                farms.forEach { farm ->
                                    DropdownMenuItem(
                                        text = { Text(farm.farmName) },
                                        onClick = {
                                            viewModel.onAttendanceFarmSelect(farm.id)
                                            farmDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = form.customWageRateRupees,
                            onValueChange = { viewModel.onAttendanceCustomRateChange(it) },
                            label = { Text(stringResource(id = R.string.labour_applied_rate_label)) },
                            isError = form.rateErrorRes != null,
                            supportingText = form.rateErrorRes?.let { errRes ->
                                { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        form.successMessageRes?.let { resId ->
                            Text(
                                text = stringResource(id = resId),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.saveAttendance() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_attendance_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.saveAttendanceButton, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(id = R.string.labour_recent_attendance_logs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (attendances.isEmpty()) {
                item {
                    Text(
                        text = strings.noAttendancesYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(attendances.take(15), key = { it.id }) { attendance ->
                    AttendanceItemRow(
                        attendance = attendance,
                        onDelete = { viewModel.deleteAttendance(attendance.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = form.dateMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            viewModel.onAttendanceDateSelect(it)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(id = R.string.select_date))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(id = R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun AttendanceItemRow(
    attendance: LabourAttendance,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val dateText = dateFormat.format(Date(attendance.workDateMillis))

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(6.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = attendance.workerName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${attendance.workDescription} ${if (attendance.farmName.isNotBlank()) "• ${attendance.farmName}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = when (attendance.statusEnum) {
                        AttendanceStatus.FULL_DAY -> MaterialTheme.colorScheme.primaryContainer
                        AttendanceStatus.HALF_DAY -> MaterialTheme.colorScheme.secondaryContainer
                        AttendanceStatus.ABSENT -> MaterialTheme.colorScheme.errorContainer
                        AttendanceStatus.OVERTIME -> MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = when (attendance.statusEnum) {
                            AttendanceStatus.FULL_DAY -> stringResource(id = R.string.labour_full_short)
                            AttendanceStatus.HALF_DAY -> stringResource(id = R.string.labour_half_short)
                            AttendanceStatus.ABSENT -> stringResource(id = R.string.labour_absent_short)
                            AttendanceStatus.OVERTIME -> stringResource(id = R.string.labour_ot_short)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "₹${attendance.earnedAmountRupees.toInt()}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )

                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = stringResource(id = R.string.delete),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WagesAdvanceTab(
    state: LabourUiState,
    viewModel: LabourViewModel
) {
    val strings = state.strings
    val form = state.payoutForm
    val workers = state.workers
    val payouts = state.payouts

    var workerDropdownExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // GROUPED CARD 1: Payout Type & Worker
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.labour_card_payout_details),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = form.payoutType == PayoutType.ADVANCE,
                                onClick = { viewModel.onPayoutTypeSelect(PayoutType.ADVANCE) },
                                label = { Text(strings.payoutAdvance) },
                                leadingIcon = if (form.payoutType == PayoutType.ADVANCE) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.payoutType == PayoutType.WAGE_SETTLEMENT,
                                onClick = { viewModel.onPayoutTypeSelect(PayoutType.WAGE_SETTLEMENT) },
                                label = { Text(strings.payoutSettlement) },
                                leadingIcon = if (form.payoutType == PayoutType.WAGE_SETTLEMENT) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        ExposedDropdownMenuBox(
                            expanded = workerDropdownExpanded,
                            onExpandedChange = { workerDropdownExpanded = it }
                        ) {
                            val selectedWorker = workers.find { it.id == form.selectedWorkerId }
                            OutlinedTextField(
                                value = selectedWorker?.name ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.selectWorkerLabel) },
                                isError = form.workerErrorRes != null,
                                supportingText = form.workerErrorRes?.let { errRes ->
                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = workerDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = workerDropdownExpanded,
                                onDismissRequest = { workerDropdownExpanded = false }
                            ) {
                                workers.forEach { worker ->
                                    DropdownMenuItem(
                                        text = { Text(worker.name, fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            viewModel.onPayoutWorkerSelect(worker.id)
                                            workerDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // GROUPED CARD 2: Amount, Notes & Expense Link
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.labour_card_payout_amount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        OutlinedTextField(
                            value = form.amountRupees,
                            onValueChange = { viewModel.onPayoutAmountChange(it) },
                            label = { Text(strings.payoutAmountLabel) },
                            placeholder = { Text(strings.payoutAmountHint) },
                            isError = form.amountErrorRes != null,
                            supportingText = form.amountErrorRes?.let { errRes ->
                                { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = { viewModel.onPayoutNotesChange(it) },
                            label = { Text(strings.payoutNotesLabel) },
                            placeholder = { Text(strings.payoutNotesHint) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(id = R.string.labour_auto_link_expense_title),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(id = R.string.labour_auto_link_expense_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = form.autoAddToExpenses,
                                    onCheckedChange = { viewModel.onPayoutAutoExpenseToggle(it) }
                                )
                            }
                        }

                        form.successMessageRes?.let { resId ->
                            Text(
                                text = stringResource(id = resId),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.savePayout() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_payout_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.recordPayoutButton, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(id = R.string.labour_payout_history),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (payouts.isEmpty()) {
                item {
                    Text(
                        text = strings.noPayoutsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(payouts, key = { it.id }) { payout ->
                    PayoutItemRow(
                        payout = payout,
                        strings = strings,
                        onDelete = { viewModel.deletePayout(payout.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun PayoutItemRow(
    payout: LabourPayout,
    strings: com.example.ui.i18n.AppStrings,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateText = dateFormat.format(Date(payout.payoutDateMillis))

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (payout.typeEnum == PayoutType.ADVANCE) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (payout.typeEnum == PayoutType.ADVANCE) strings.payoutAdvance else strings.payoutSettlement,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = payout.workerName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$dateText ${if (payout.notes.isNotBlank()) "• ${payout.notes}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "₹${payout.amountRupees.toInt()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )

                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = stringResource(id = R.string.delete),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddWorkerTab(
    state: LabourUiState,
    viewModel: LabourViewModel
) {
    val strings = state.strings
    val form = state.workerForm
    val partners = state.partners

    var partnerDropdownExpanded by remember { mutableStateOf(false) }

    // Centered responsive container with Modifier.widthIn(max = 600.dp) for tablet support
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = if (form.editingWorkerId == null) {
                        stringResource(id = R.string.labour_new_worker_header)
                    } else {
                        stringResource(id = R.string.labour_edit_worker_header)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            // Numbered sections keep identity, pay, and farm assignment data separate.
            item {
                NumberedFormSection(number = 1, title = stringResource(id = R.string.labour_card_basic_details)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = form.name,
                            onValueChange = { viewModel.onWorkerNameChange(it) },
                            label = { Text(strings.workerNameLabel) },
                            placeholder = { Text(strings.workerNameHint) },
                            isError = form.nameErrorRes != null,
                            supportingText = form.nameErrorRes?.let { errRes ->
                                { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_name_input"),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = form.phone,
                            onValueChange = { viewModel.onWorkerPhoneChange(it) },
                            label = { Text(strings.workerPhoneLabel) },
                            placeholder = { Text(strings.workerPhoneHint) },
                            isError = form.phoneErrorRes != null,
                            supportingText = form.phoneErrorRes?.let { errRes ->
                                { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // GROUPED CARD 2: Employment Type & Wage Rate
            item {
                NumberedFormSection(number = 2, title = stringResource(id = R.string.labour_card_wage_role)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = form.workerType == WorkerType.DAILY,
                                onClick = { viewModel.onWorkerTypeChange(WorkerType.DAILY) },
                                label = { Text(strings.typeCasual) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.workerType == WorkerType.FAMILY_LABOUR,
                                onClick = { viewModel.onWorkerTypeChange(WorkerType.FAMILY_LABOUR) },
                                label = { Text(strings.typeFamily) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.workerType == WorkerType.MONTHLY,
                                onClick = { viewModel.onWorkerTypeChange(WorkerType.MONTHLY) },
                                label = { Text(strings.typeContract) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        AnimatedVisibility(visible = form.workerType != WorkerType.FAMILY_LABOUR || form.isBataiFamilyLabour) {
                            OutlinedTextField(
                                value = form.dailyWageRateRupees,
                                onValueChange = { viewModel.onDailyWageRateChange(it) },
                                label = { Text(if (form.workerType == WorkerType.MONTHLY) strings.monthlySalaryLabel else strings.dailyWageRateLabel) },
                                placeholder = { Text("350") },
                                isError = form.wageRateErrorRes != null,
                                supportingText = form.wageRateErrorRes?.let { errRes ->
                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }

            // GROUPED CARD 3: Specialty, Village & Batai Link
            item {
                NumberedFormSection(number = 3, title = stringResource(id = R.string.labour_card_location_notes)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedVisibility(visible = form.workerType == WorkerType.FAMILY_LABOUR && partners.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.labour_bataidar_family_member),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Switch(
                                            checked = form.isBataiFamilyLabour,
                                            onCheckedChange = { viewModel.onBataiFamilyLabourToggle(it) }
                                        )
                                    }

                                    if (form.isBataiFamilyLabour) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        ExposedDropdownMenuBox(
                                            expanded = partnerDropdownExpanded,
                                            onExpandedChange = { partnerDropdownExpanded = it }
                                        ) {
                                            val partner = partners.find { it.id == form.selectedPartnerId }
                                            OutlinedTextField(
                                                value = partner?.name ?: "",
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text(stringResource(id = R.string.labour_select_bataidar_partner)) },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partnerDropdownExpanded) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            ExposedDropdownMenu(
                                                expanded = partnerDropdownExpanded,
                                                onDismissRequest = { partnerDropdownExpanded = false }
                                            ) {
                                                partners.forEach { p ->
                                                    DropdownMenuItem(
                                                        text = { Text(p.name) },
                                                        onClick = {
                                                            viewModel.onPartnerSelect(p.id)
                                                            partnerDropdownExpanded = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = form.specialty,
                            onValueChange = { viewModel.onWorkerSpecialtyChange(it) },
                            label = { Text(strings.workerSpecialtyLabel) },
                            placeholder = { Text(strings.workerSpecialtyHint) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = form.addressOrVillage,
                            onValueChange = { viewModel.onWorkerAddressChange(it) },
                            label = { Text(stringResource(id = R.string.labour_address_village_label)) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        form.successMessageRes?.let { resId ->
                            Text(
                                text = stringResource(id = resId),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = { viewModel.saveWorker() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_worker_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(strings.saveWorkerButton, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
