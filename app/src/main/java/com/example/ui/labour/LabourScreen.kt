package com.example.ui.labour

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.labour.AttendanceStatus
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.PayoutType
import com.example.data.model.labour.WorkerFinancialSummary
import com.example.data.model.labour.WorkerType
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiHeroMetric
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.PrimaryButton
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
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
        containerColor = MaterialTheme.colorScheme.background,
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
    val isMarathi = state.language == AppLanguage.MARATHI
    var searchQuery by remember { mutableStateOf("") }

    val filteredSummaries = remember(summaries, searchQuery) {
        if (searchQuery.isBlank()) summaries
        else summaries.filter {
            val q = searchQuery.trim().lowercase()
            it.worker.name.lowercase().contains(q) ||
                it.worker.phone.lowercase().contains(q) ||
                it.worker.specialty.lowercase().contains(q)
        }
    }

    val totalPayable = remember(summaries) { summaries.sumOf { it.remainingBalanceRupees }.toInt() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Worker Summary Hero KPI + Quick Add
            item {
                HeroKpiCard(
                    title = stringResource(id = R.string.labour_total_registered_workers),
                    subtitle = if (isMarathi) "दैनिक हजेरी, उचल आणि मजुरी हिशोब" else "Workforce attendance, advances & wage balances",
                    metrics = listOf(
                        KrushiHeroMetric(
                            value = "${summaries.size}",
                            label = stringResource(id = R.string.labour_workers_suffix),
                            icon = Icons.Default.Groups
                        ),
                        KrushiHeroMetric(
                            value = "${state.todayPresentCount}",
                            label = if (isMarathi) "आज हजर" else "Present Today",
                            icon = Icons.Default.CalendarMonth
                        ),
                        KrushiHeroMetric(
                            value = "₹$totalPayable",
                            label = if (isMarathi) "देय बाकी" else "Payable Due",
                            icon = Icons.Default.Payments
                        )
                    )
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KrushiSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isMarathi) "मजूर नाव किंवा काम शोधा..." else "Search worker name, phone, or skill...",
                        modifier = Modifier.weight(1f)
                    )

                    Button(
                        onClick = { viewModel.selectTab(LabourTab.ADD_WORKER) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_add_worker_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(id = R.string.labour_add_short), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (filteredSummaries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Groups,
                        title = strings.noWorkersYet,
                        subtitle = if (isMarathi) "शेतातील मजूर नोंदणी करा आणि रोजची हजेरी व मजुरी राखा." else "Register farm workers to track attendance, advances, and wage settlements.",
                        actionLabel = strings.addWorkerTab,
                        onAction = { viewModel.selectTab(LabourTab.ADD_WORKER) }
                    )
                }
            } else {
                items(filteredSummaries, key = { it.worker.id }) { summary ->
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

    val badgeStatus = when (worker.typeEnum) {
        WorkerType.FAMILY_LABOUR -> BadgeStatus.INFO
        WorkerType.DAILY -> BadgeStatus.SUCCESS
        WorkerType.MONTHLY -> BadgeStatus.WARNING
    }

    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_card_${worker.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    ProfileAvatar(
                        name = worker.name,
                        size = 44.dp
                    )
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
                    StatusBadge(
                        label = typeLabel,
                        status = badgeStatus
                    )
                    IconButton(onClick = onEditWorker, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Worker",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDeleteWorker, modifier = Modifier.size(34.dp)) {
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

            HorizontalDivider()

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

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Text(
                        text = "${stringResource(id = R.string.labour_earned_prefix)} ₹${summary.totalEarnedRupees.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${stringResource(id = R.string.labour_advance_prefix)} ₹${summary.totalAdvancesRupees.toInt()}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(id = R.string.labour_mark_today_attendance),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onMarkAttendance(AttendanceStatus.FULL_DAY) },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(id = R.string.labour_full_short))
                    }
                    OutlinedButton(
                        onClick = { onMarkAttendance(AttendanceStatus.HALF_DAY) },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(id = R.string.labour_half_short))
                    }
                    OutlinedButton(
                        onClick = { onMarkAttendance(AttendanceStatus.ABSENT) },
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(id = R.string.labour_absent_short))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickAdvance,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.quickAdvanceButton, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onSettleWages,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.settleWageButton, fontWeight = FontWeight.SemiBold)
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
    val isMarathi = state.language == AppLanguage.MARATHI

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
                HeroKpiCard(
                    title = strings.todayAttendanceSummary,
                    subtitle = selectedDateStr,
                    metrics = listOf(
                        KrushiHeroMetric(
                            value = "${state.todayPresentCount}",
                            label = strings.presentWorkersLabel,
                            icon = Icons.Default.Check
                        ),
                        KrushiHeroMetric(
                            value = "${state.todayAbsentCount}",
                            label = strings.absentWorkersLabel,
                            icon = Icons.Default.Groups
                        ),
                        KrushiHeroMetric(
                            value = "₹${state.totalTodayWageRupees.toInt()}",
                            label = strings.totalDayWageLabel,
                            icon = Icons.Default.Payments
                        )
                    )
                )
            }

            // 01 — Attendance Details
            item {
                var partnerExpanded by remember { mutableStateOf(false) }
                var agreementExpanded by remember { mutableStateOf(false) }
                val selectableWorkers = remember(workers, form.isBataiFamilyMember) {
                    if (form.isBataiFamilyMember) {
                        val familyOnly = workers.filter { it.isBataiFamilyLabour || it.workerType == WorkerType.FAMILY_LABOUR.name }
                        familyOnly.ifEmpty { workers }
                    } else workers
                }
                val selectedPartner = state.partners.firstOrNull { it.id == form.selectedBataiPartnerId }
                val selectedAgreement = state.agreements.firstOrNull { it.id == form.selectedBataiAgreementId }

                NumberedFormSection(
                    number = 1,
                    title = stringResource(id = R.string.labour_card_attendance_timing),
                    description = if (isMarathi) "तारीख, मजूर आणि हजेरी स्थिती निवडा" else "Select date, worker & attendance status"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${strings.attendanceDateLabel}: $selectedDateStr",
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Toggle: "Is Bataidar / Batai Family Member working?"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (form.isBataiFamilyMember) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isMarathi) "बटाईदार / बटाई कुटुंबातील सदस्य काम करत आहे का?" else "Is Bataidar / Batai Family Member working?",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isMarathi) "मालकाच्या किंवा बटाई शेतावरील कामाची मजुरी बटाई हिशोबात जमा होईल" else "Credits family labour wages to Bataidar settlement (Owner or Batai farm)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = form.isBataiFamilyMember,
                                        onCheckedChange = { viewModel.onAttendanceBataiFamilyToggle(it) },
                                        modifier = Modifier.testTag("toggle_attendance_batai_family")
                                    )
                                }

                                AnimatedVisibility(visible = form.isBataiFamilyMember) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            FilterChip(
                                                selected = !form.isAddingNewFamilyMember,
                                                onClick = { viewModel.onToggleAddNewFamilyMember(false) },
                                                label = {
                                                    Text(if (isMarathi) "नोंदणीकृत सदस्य निवडा" else "Existing Family Member")
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                            FilterChip(
                                                selected = form.isAddingNewFamilyMember,
                                                onClick = { viewModel.onToggleAddNewFamilyMember(true) },
                                                label = {
                                                    Text(if (isMarathi) "+ नवीन सदस्य जोडा" else "+ Add New Family Member")
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("btn_add_new_batai_family_member")
                                            )
                                        }

                                        if (form.isAddingNewFamilyMember) {
                                            OutlinedTextField(
                                                value = form.newFamilyMemberName,
                                                onValueChange = { viewModel.onNewFamilyMemberNameChange(it) },
                                                label = { Text(if (isMarathi) "कुटुंब सदस्याचे नाव *" else "Family Member Name *") },
                                                placeholder = { Text(if (isMarathi) "उदा. सुरेश पाटील" else "e.g. Suresh Patil") },
                                                isError = form.workerErrorRes != null,
                                                supportingText = form.workerErrorRes?.let { errRes ->
                                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("input_new_batai_family_name"),
                                                shape = RoundedCornerShape(12.dp),
                                                singleLine = true
                                            )
                                            OutlinedTextField(
                                                value = form.newFamilyMemberPhone,
                                                onValueChange = { viewModel.onNewFamilyMemberPhoneChange(it) },
                                                label = { Text(if (isMarathi) "मोबाईल नंबर (पर्यायी)" else "Mobile Number (Optional)") },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                singleLine = true
                                            )
                                        }

                                        if (state.partners.isNotEmpty()) {
                                            ExposedDropdownMenuBox(
                                                expanded = partnerExpanded,
                                                onExpandedChange = { partnerExpanded = it }
                                            ) {
                                                OutlinedTextField(
                                                    value = selectedPartner?.name ?: (if (isMarathi) "बटाईदार निवडा" else "Select Batai Partner"),
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text(if (isMarathi) "संबंधित बटाईदार भागीदार" else "Batai Partner") },
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = partnerExpanded) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = partnerExpanded,
                                                    onDismissRequest = { partnerExpanded = false }
                                                ) {
                                                    state.partners.forEach { p ->
                                                        DropdownMenuItem(
                                                            text = { Text(p.name, fontWeight = FontWeight.SemiBold) },
                                                            onClick = {
                                                                viewModel.onAttendanceBataiPartnerSelect(p.id)
                                                                partnerExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        if (state.agreements.isNotEmpty()) {
                                            ExposedDropdownMenuBox(
                                                expanded = agreementExpanded,
                                                onExpandedChange = { agreementExpanded = it }
                                            ) {
                                                val agreementFarmName = state.farms.firstOrNull { it.id == selectedAgreement?.farmId }?.farmName ?: ""
                                                val agreementDisplay = if (selectedAgreement != null) {
                                                    "${selectedAgreement.partnerName} ${if (agreementFarmName.isNotBlank()) "• $agreementFarmName" else ""}"
                                                } else {
                                                    if (isMarathi) "बटाई करार निवडा" else "Select Batai Agreement"
                                                }
                                                OutlinedTextField(
                                                    value = agreementDisplay,
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    label = { Text(if (isMarathi) "बटाई करार (Settlement Link)" else "Batai Agreement") },
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = agreementExpanded) },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = agreementExpanded,
                                                    onDismissRequest = { agreementExpanded = false }
                                                ) {
                                                    state.agreements.forEach { ag ->
                                                        val fName = state.farms.firstOrNull { it.id == ag.farmId }?.farmName ?: ""
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text("${ag.partnerName} ${if (fName.isNotBlank()) "• $fName" else ""} (${ag.ownerProfitPercentage.toInt()}/${ag.partnerProfitPercentage.toInt()}%)")
                                                            },
                                                            onClick = {
                                                                viewModel.onAttendanceBataiAgreementSelect(ag.id)
                                                                agreementExpanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!form.isAddingNewFamilyMember) {
                            ExposedDropdownMenuBox(
                                expanded = workerDropdownExpanded,
                                onExpandedChange = { workerDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedWorker?.name ?: "",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = {
                                        Text(
                                            if (form.isBataiFamilyMember) {
                                                if (isMarathi) "बटाई कुटुंबातील सदस्य निवडा" else "Select Bataidar Family Member"
                                            } else strings.selectWorkerLabel
                                        )
                                    },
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
                                    selectableWorkers.forEach { worker ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(worker.name, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = "${if (worker.isBataiFamilyLabour) "Bataidar Family" else worker.workerType} • ₹${worker.defaultWageRateRupees.toInt()}",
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
                                    if (form.isBataiFamilyMember) {
                                        HorizontalDivider()
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (isMarathi) "+ नवीन बटाई कुटुंब सदस्य जोडा" else "+ Add New Family Member",
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            onClick = {
                                                workerDropdownExpanded = false
                                                viewModel.onToggleAddNewFamilyMember(true)
                                            }
                                        )
                                    }
                                }
                            }
                        }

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
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.status == AttendanceStatus.HALF_DAY,
                                onClick = { viewModel.onAttendanceStatusSelect(AttendanceStatus.HALF_DAY) },
                                label = { Text(strings.statusHalfDay) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.status == AttendanceStatus.ABSENT,
                                onClick = { viewModel.onAttendanceStatusSelect(AttendanceStatus.ABSENT) },
                                label = { Text(strings.statusAbsent) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 02 — Work Details
            item {
                NumberedFormSection(
                    number = 2,
                    title = stringResource(id = R.string.labour_card_attendance_task),
                    description = if (isMarathi) "शेतातील काम आणि संबंधित शेत (मालक किंवा बटाई शेत) निवडा" else "Specify work task and farm (Owner-Managed or Batai Farm)"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            val farmTypeBadge = when (selectedFarm?.managementType) {
                                "PARTNER_MANAGED" -> if (isMarathi) " (बटाई शेत)" else " (Batai Farm)"
                                "OWNER_MANAGED" -> if (isMarathi) " (मालक शेत)" else " (Owner Farm)"
                                else -> ""
                            }
                            OutlinedTextField(
                                value = (selectedFarm?.farmName ?: stringResource(id = R.string.labour_general_farm)) + farmTypeBadge,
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
                                    val badge = if (farm.managementType == "PARTNER_MANAGED") {
                                        if (isMarathi) "बटाई शेत" else "Batai Farm"
                                    } else {
                                        if (isMarathi) "मालक शेत" else "Owner Farm"
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(farm.farmName, fontWeight = FontWeight.Medium)
                                                Text(
                                                    text = badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        },
                                        onClick = {
                                            viewModel.onAttendanceFarmSelect(farm.id)
                                            farmDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 03 — Payment Details
            item {
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "मजुरी दर तपशील" else "Payment Details",
                    description = if (isMarathi) "आजचा लागू मजुरी दर आणि हजेरी जतन करा" else "Configure daily wage rate & save attendance"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AnimatedVisibility(visible = selectedWorker?.typeEnum == WorkerType.FAMILY_LABOUR && !form.isBataiFamilyMember) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (form.isUnpaidFamilyLabour) {
                                        if (isMarathi) "कुटुंबीयांची विनामूल्य मदत" else "Record as unpaid family help"
                                    } else {
                                        if (isMarathi) "कुटुंबीयांना मजुरी द्या" else "Record paid family labour"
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

                        PrimaryButton(
                            text = strings.saveAttendanceButton,
                            onClick = { viewModel.saveAttendance() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_attendance_btn")
                        )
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

    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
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
                StatusBadge(
                    label = when (attendance.statusEnum) {
                        AttendanceStatus.FULL_DAY -> stringResource(id = R.string.labour_full_short)
                        AttendanceStatus.HALF_DAY -> stringResource(id = R.string.labour_half_short)
                        AttendanceStatus.ABSENT -> stringResource(id = R.string.labour_absent_short)
                        AttendanceStatus.OVERTIME -> stringResource(id = R.string.labour_ot_short)
                    },
                    status = when (attendance.statusEnum) {
                        AttendanceStatus.FULL_DAY -> BadgeStatus.SUCCESS
                        AttendanceStatus.HALF_DAY -> BadgeStatus.WARNING
                        AttendanceStatus.ABSENT -> BadgeStatus.ERROR
                        AttendanceStatus.OVERTIME -> BadgeStatus.INFO
                    }
                )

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
            // 01 — Payout Type & Worker
            item {
                NumberedFormSection(
                    number = 1,
                    title = stringResource(id = R.string.labour_card_payout_details)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.payoutType == PayoutType.WAGE_SETTLEMENT,
                                onClick = { viewModel.onPayoutTypeSelect(PayoutType.WAGE_SETTLEMENT) },
                                label = { Text(strings.payoutSettlement) },
                                leadingIcon = if (form.payoutType == PayoutType.WAGE_SETTLEMENT) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                shape = RoundedCornerShape(999.dp),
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

            // 02 — Amount, Notes & Expense Link
            item {
                NumberedFormSection(
                    number = 2,
                    title = stringResource(id = R.string.labour_card_payout_amount)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                        PrimaryButton(
                            text = strings.recordPayoutButton,
                            onClick = { viewModel.savePayout() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_payout_btn")
                        )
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

    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        label = if (payout.typeEnum == PayoutType.ADVANCE) strings.payoutAdvance else strings.payoutSettlement,
                        status = if (payout.typeEnum == PayoutType.ADVANCE) BadgeStatus.WARNING else BadgeStatus.SUCCESS
                    )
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

            // 01 — Personal Details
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

            // 02 — Employment Details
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
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.workerType == WorkerType.FAMILY_LABOUR,
                                onClick = { viewModel.onWorkerTypeChange(WorkerType.FAMILY_LABOUR) },
                                label = { Text(strings.typeFamily) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = form.workerType == WorkerType.MONTHLY,
                                onClick = { viewModel.onWorkerTypeChange(WorkerType.MONTHLY) },
                                label = { Text(strings.typeContract) },
                                shape = RoundedCornerShape(999.dp),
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

            // 03 — Additional Details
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

                        PrimaryButton(
                            text = strings.saveWorkerButton,
                            onClick = { viewModel.saveWorker() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_worker_btn")
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
