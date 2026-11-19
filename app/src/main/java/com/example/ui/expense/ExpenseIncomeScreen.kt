package com.example.ui.expense

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.CropApplicability
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.KrushiHeroMetric
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseIncomeScreen(
    state: ExpenseIncomeUiState,
    viewModel: ExpenseIncomeViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.currentTab == ExpenseViewTab.ADD_EXPENSE) {
            viewModel.selectTab(ExpenseViewTab.EXPENSE_LIST)
        } else {
            onBackClick()
        }
    }

    val isMarathi = state.language == AppLanguage.MARATHI
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN"))

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = if (isMarathi) "खर्च व्यवस्थापन" else "Farm Expenses",
                subtitle = if (isMarathi) "शेत आणि पिकानिहाय खर्च आणि बटाई हिशोब" else "Track farm costs, crop allocations & Batai shares",
                onBack = {
                    if (state.currentTab == ExpenseViewTab.ADD_EXPENSE) viewModel.selectTab(ExpenseViewTab.EXPENSE_LIST)
                    else onBackClick()
                },
                backModifier = Modifier.testTag("expense_back_button"),
                actions = {
                    if (state.currentTab != ExpenseViewTab.ADD_EXPENSE) {
                        Button(
                            onClick = {
                                viewModel.resetForm()
                                viewModel.selectTab(ExpenseViewTab.ADD_EXPENSE)
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("btn_add_expense_top")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarathi) "नवीन खर्च" else "Add Expense",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (state.currentTab == ExpenseViewTab.EXPENSE_LIST) {
                KrushiFloatingActionButton(
                    text = if (isMarathi) "खर्च नोंदवा" else "Add Expense",
                    icon = Icons.Default.Add,
                    onClick = {
                        viewModel.resetForm()
                        viewModel.selectTab(ExpenseViewTab.ADD_EXPENSE)
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = if (state.currentTab == ExpenseViewTab.EXPENSE_LIST) 0 else 1,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = state.currentTab == ExpenseViewTab.EXPENSE_LIST,
                    onClick = { viewModel.selectTab(ExpenseViewTab.EXPENSE_LIST) },
                    text = {
                        Text(
                            text = if (isMarathi) "खर्च यादी (${state.expenses.size})" else "Expenses (${state.expenses.size})",
                            fontWeight = if (state.currentTab == ExpenseViewTab.EXPENSE_LIST) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("tab_expense_list")
                )
                Tab(
                    selected = state.currentTab == ExpenseViewTab.ADD_EXPENSE,
                    onClick = { viewModel.selectTab(ExpenseViewTab.ADD_EXPENSE) },
                    text = {
                        Text(
                            text = if (state.formState.editingExpenseId != null) {
                                if (isMarathi) "खर्च संपादन" else "Edit Expense"
                            } else {
                                if (isMarathi) "नवीन खर्च नोंद" else "Record Expense"
                            },
                            fontWeight = if (state.currentTab == ExpenseViewTab.ADD_EXPENSE) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("tab_add_expense")
                )
            }

            state.errorMessage?.let { error ->
                ExpenseFeedbackBanner(message = error, isError = true, onDismiss = { viewModel.clearFeedback() })
            }
            state.successMessage?.let { success ->
                ExpenseFeedbackBanner(message = success, isError = false, onDismiss = { viewModel.clearFeedback() })
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (state.currentTab) {
                    ExpenseViewTab.EXPENSE_LIST -> {
                        ExpenseListView(
                            state = state,
                            viewModel = viewModel,
                            isMarathi = isMarathi,
                            currencyFormat = currencyFormat
                        )
                    }
                    ExpenseViewTab.ADD_EXPENSE -> {
                        AddExpenseFormView(
                            state = state,
                            viewModel = viewModel,
                            isMarathi = isMarathi
                        )
                    }
                }

                if (state.isActionLoading) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text(
                                        text = if (isMarathi) "प्रक्रिया सुरू आहे..." else "Processing...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Expense Details Modal
    state.selectedExpenseForDetail?.let { expense ->
        ExpenseDetailDialog(
            expense = expense,
            isMarathi = isMarathi,
            currencyFormat = currencyFormat,
            onDismiss = { viewModel.selectExpenseForDetail(null) },
            onEdit = {
                viewModel.selectExpenseForDetail(null)
                viewModel.startEditExpense(expense)
            },
            onDelete = {
                viewModel.selectExpenseForDetail(null)
                viewModel.promptDeleteExpense(expense.id)
            },
            onVoid = {
                viewModel.selectExpenseForDetail(null)
                viewModel.promptVoidExpense(expense.id)
            },
            onLinkToSession = {
                viewModel.selectExpenseForDetail(null)
                viewModel.promptLinkExpense(expense)
            }
        )
    }

    // Delete Expense Confirmation Dialog
    state.deleteExpenseDialogId?.let {
        AlertDialog(
            onDismissRequest = { viewModel.promptDeleteExpense(null) },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (isMarathi) "खर्च नोंद कायमची हटवायची का?" else "Delete Expense Entry?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isMarathi)
                        "ही खर्च नोंद कायमची हटवली जाईल आणि ती परत आणता येणार नाही."
                    else
                        "This expense entry will be permanently deleted from your farm ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteExpense() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("btn_confirm_delete_expense")
                ) {
                    Text(if (isMarathi) "हटवा (Delete)" else "Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.promptDeleteExpense(null) }) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel")
                }
            }
        )
    }

    // Void Confirmation Dialog
    state.voidExpenseDialogId?.let {
        var voidReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.promptVoidExpense(null) },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (isMarathi) "खर्च रद्द (Void) करायचा का?" else "Void Expense Record?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = if (isMarathi)
                            "हा खर्च रद्द म्हणून चिन्हांकित केला जाईल. हिशोबाच्या सुरक्षिततेसाठी मूळ नोंद अभिलेखात कायम राहील."
                        else
                            "This expense will be marked as VOIDED. Financial audit history will be preserved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = { Text(if (isMarathi) "रद्द करण्याचे कारण (पर्यायी)" else "Reason for voiding") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmVoidExpense(voidReason) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isMarathi) "रद्द करा (Void)" else "Confirm Void", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.promptVoidExpense(null) }) {
                    Text(if (isMarathi) "मागे" else "Cancel")
                }
            }
        )
    }

    // Link Pre-Crop Expense Dialog
    state.linkExpenseDialogExpense?.let {
        var selectedSessionId by remember { mutableStateOf(state.farmSessions.firstOrNull()?.id ?: "") }
        var allocationMethod by remember { mutableStateOf(CropAllocationMethod.AREA_WEIGHTED) }

        AlertDialog(
            onDismissRequest = { viewModel.promptLinkExpense(null) },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    if (isMarathi) "हंगामाशी लिंक करा" else "Link Expense to Crop Session",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column {
                    Text(
                        text = if (isMarathi)
                            "हा पूर्व-हंगाम खर्च (उदा. उन्हाळी मशागत) नुकत्याच सुरू केलेल्या हंगामाशी लिंक करा. मूळ व्यवहार डुप्लिकेट न होता सुरक्षितपणे जोडला जाईल."
                        else
                            "Link this pre-crop expense to a crop session. The original financial record is preserved without duplicate accounting.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isMarathi) "हंगाम निवडा:" else "Select Session:",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    state.farmSessions.forEach { session ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSessionId = session.id },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedSessionId == session.id,
                                onClick = { selectedSessionId = session.id }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatSessionDropdownLabel(session, state.sessionCrops, isMarathi),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isMarathi) "वाटणी पद्धत:" else "Allocation Method:",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                    listOf(
                        CropAllocationMethod.AREA_WEIGHTED to if (isMarathi) "क्षेत्रफळानुसार (Area-Weighted)" else "Area-Weighted",
                        CropAllocationMethod.SOWING_RATIO to if (isMarathi) "पेरणी गुणोत्तर (Sowing Ratio)" else "Sowing Ratio",
                        CropAllocationMethod.SELECTED_CROPS to if (isMarathi) "समान वाटणी (Equal Split)" else "Equal Split"
                    ).forEach { (m, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { allocationMethod = m },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = allocationMethod == m,
                                onClick = { allocationMethod = m }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmLinkExpenseToSession(selectedSessionId, allocationMethod) },
                    enabled = selectedSessionId.isNotBlank(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isMarathi) "लिंक करा" else "Link to Session", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.promptLinkExpense(null) }) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel")
                }
            }
        )
    }
}

// =================================================================
// 1. EXPENSE LIST VIEW (Bento KPI + Search + Filter Chips + Cards)
// =================================================================

@Composable
fun ExpenseListView(
    state: ExpenseIncomeUiState,
    viewModel: ExpenseIncomeViewModel,
    isMarathi: Boolean,
    currencyFormat: NumberFormat
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredExpenses = remember(
        state.expenses,
        state.selectedFarmFilterId,
        state.selectedCategoryFilter,
        state.selectedApplicabilityFilter,
        searchQuery
    ) {
        state.expenses.filter { exp ->
            if (state.selectedFarmFilterId != null && exp.farmId != state.selectedFarmFilterId) return@filter false
            if (state.selectedCategoryFilter != null && exp.categoryEnum.toGridCategory() != state.selectedCategoryFilter) return@filter false
            if (state.selectedApplicabilityFilter != null && exp.applicabilityEnum != state.selectedApplicabilityFilter) return@filter false
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                val matchesDesc = exp.description.lowercase().contains(q)
                val matchesFarm = exp.farmName.lowercase().contains(q)
                val matchesVendor = exp.vendor.lowercase().contains(q)
                val matchesCat = exp.displayCategoryLabelEn.lowercase().contains(q) || exp.displayCategoryLabelMr.lowercase().contains(q)
                if (!matchesDesc && !matchesFarm && !matchesVendor && !matchesCat) return@filter false
            }
            true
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section 1: Total Expense KPI Card
            item {
                HeroKpiCard(
                    title = if (isMarathi) "एकूण शेत खर्च सारांश" else "Total Farm Expense Summary",
                    subtitle = if (isMarathi) "${state.expenses.size} नोंदवलेले व्यवहार" else "${state.expenses.size} recorded expense transactions",
                    metrics = listOf(
                        KrushiHeroMetric(
                            value = currencyFormat.format(state.totalExpensesRupees).substringBefore("."),
                            label = if (isMarathi) "एकूण खर्च" else "Total Spent",
                            icon = Icons.Default.AccountBalanceWallet
                        ),
                        KrushiHeroMetric(
                            value = currencyFormat.format(state.allocatedToCropsRupees).substringBefore("."),
                            label = if (isMarathi) "पिकांना वाटप" else "Crop Allocated",
                            icon = Icons.Default.Spa
                        ),
                        KrushiHeroMetric(
                            value = currencyFormat.format(state.unallocatedRupees).substringBefore("."),
                            label = if (isMarathi) "पूर्व-हंगाम" else "Pre-Crop",
                            icon = Icons.Default.Agriculture
                        )
                    )
                )
            }

            // Section 2: Search Bar
            item {
                KrushiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = if (isMarathi) "खर्च, शेत किंवा दुकान शोधा..." else "Search expenses, farm, or vendor..."
                )
            }

            // Section 3: Farm & Category Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = state.selectedFarmFilterId == null && state.selectedCategoryFilter == null && state.selectedApplicabilityFilter == null,
                            onClick = {
                                viewModel.setFarmFilter(null)
                                viewModel.setCategoryFilter(null)
                                viewModel.setApplicabilityFilter(null)
                            },
                            label = {
                                Text(
                                    text = if (isMarathi) "सर्व खर्च" else "All Expenses",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }

                    state.farms.forEach { farm ->
                        item {
                            FilterChip(
                                selected = state.selectedFarmFilterId == farm.id,
                                onClick = {
                                    viewModel.setFarmFilter(if (state.selectedFarmFilterId == farm.id) null else farm.id)
                                },
                                label = { Text(farm.farmName, fontWeight = FontWeight.Medium) },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }

                    ExpenseCategory.gridCategories.forEach { cat ->
                        item {
                            FilterChip(
                                selected = state.selectedCategoryFilter == cat,
                                onClick = {
                                    viewModel.setCategoryFilter(if (state.selectedCategoryFilter == cat) null else cat)
                                },
                                label = { Text("${cat.emoji} ${if (isMarathi) cat.labelMr else cat.labelEn}") },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (filteredExpenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Paid,
                        title = if (isMarathi) "कोणतीही खर्च नोंद आढळली नाही" else "No Expense Records Found",
                        subtitle = if (isMarathi)
                            "खते, बियाणे, मजुरी किंवा मशागतीचा खर्च अचूक नोंदवा व पिकांना वाटप करा."
                        else
                            "Record farm expenses and allocate costs accurately across crops and Batai partners.",
                        actionLabel = if (isMarathi) "नवीन खर्च नोंदवा" else "Record New Expense",
                        onAction = { viewModel.selectTab(ExpenseViewTab.ADD_EXPENSE) },
                        actionModifier = Modifier.testTag("btn_empty_record_expense")
                    )
                }
            } else {
                items(filteredExpenses, key = { it.id }) { expense ->
                    ExpenseCard(
                        expense = expense,
                        isMarathi = isMarathi,
                        currencyFormat = currencyFormat,
                        onClick = { viewModel.selectExpenseForDetail(expense) },
                        onDeleteClick = { viewModel.promptDeleteExpense(expense.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseCard(
    expense: Expense,
    isMarathi: Boolean,
    currencyFormat: NumberFormat,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}"),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = expense.categoryEnum.emoji,
                            fontSize = 20.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = expense.description,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        val locationTag = buildString {
                            append(expense.farmName)
                            if (!expense.plotName.isNullOrBlank()) append(" • ${expense.plotName}")
                            if (!expense.sessionName.isNullOrBlank()) {
                                val cleanSession = expense.sessionName.replace(Regex("(?i)invalid\\s*date"), "").trim(' ', '-', '–')
                                if (cleanSession.isNotBlank()) append(" • $cleanSession")
                            }
                        }
                        Text(
                            text = locationTag,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = currencyFormat.format(expense.amountRupees),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = dateFormat.format(Date(expense.expenseDateMillis)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("btn_delete_expense_${expense.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = if (isMarathi) "खर्च हटवा" else "Delete expense",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Category + Bill + Payer Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        label = if (isMarathi) expense.displayCategoryLabelMr else expense.displayCategoryLabelEn,
                        status = BadgeStatus.INFO
                    )
                    if (!expense.invoiceUrl.isNullOrBlank()) {
                        StatusBadge(
                            label = if (isMarathi) "बिल" else "Bill",
                            status = BadgeStatus.SUCCESS
                        )
                    }
                }

                expense.bataiBreakdown?.let { b ->
                    StatusBadge(
                        label = if (b.actualPayer == "PARTNER") {
                            if (isMarathi) "बटाईदार भरणा" else "Paid: Partner"
                        } else {
                            if (isMarathi) "मालक भरणा" else "Paid: Owner"
                        },
                        status = BadgeStatus.NEUTRAL
                    )
                }
            }

            // Crop Allocations Pills
            if (expense.cropAllocations.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(expense.cropAllocations) { alloc ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "${alloc.cropName}: ${currencyFormat.format(alloc.allocatedAmountRupees)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Batai Breakdown Summary Line
            expense.bataiBreakdown?.let { b ->
                if (b.isConfigured) {
                    Text(
                        text = "${if (isMarathi) "बटाई हिस्सा: मालक" else "Batai Share: Owner"} ${b.ownerPercentage.toInt()}% (${currencyFormat.format(b.ownerAmountRupees)}) • ${if (isMarathi) "बटाईदार" else "Partner"} ${b.partnerPercentage.toInt()}% (${currencyFormat.format(b.partnerAmountRupees)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// =================================================================
// 2. EXPENSE DETAIL DIALOG (Large Amount Display + Structured Breakdown)
// =================================================================

@Composable
fun ExpenseDetailDialog(
    expense: Expense,
    isMarathi: Boolean,
    currencyFormat: NumberFormat,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onVoid: () -> Unit,
    onLinkToSession: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        label = "${expense.categoryEnum.emoji} ${if (isMarathi) expense.displayCategoryLabelMr else expense.displayCategoryLabelEn}",
                        status = BadgeStatus.INFO
                    )
                    if (!expense.invoiceUrl.isNullOrBlank()) {
                        StatusBadge(
                            label = if (isMarathi) "बिल संलग्न" else "Invoice Attached",
                            status = BadgeStatus.SUCCESS
                        )
                    }
                }
                Text(
                    text = expense.description,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = currencyFormat.format(expense.amountRupees),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailRow(label = if (isMarathi) "तारीख:" else "Date:", value = dateFormat.format(Date(expense.expenseDateMillis)))
                        DetailRow(label = if (isMarathi) "शेत:" else "Farm:", value = expense.farmName)
                        if (!expense.plotName.isNullOrBlank()) DetailRow(label = if (isMarathi) "प्लॉट:" else "Plot:", value = expense.plotName)
                        if (!expense.sessionName.isNullOrBlank()) {
                            val cleanSession = expense.sessionName.replace(Regex("(?i)invalid\\s*date"), "").trim(' ', '-', '–')
                            if (cleanSession.isNotBlank()) {
                                DetailRow(label = if (isMarathi) "हंगाम:" else "Session:", value = cleanSession)
                            }
                        }
                        if (!expense.linkedInventoryItemId.isNullOrBlank() && expense.linkedInventoryQuantityUsed > 0.0) {
                            DetailRow(
                                label = if (isMarathi) "साठा वजावट:" else "Inventory Deducted:",
                                value = "${expense.linkedInventoryQuantityUsed} units"
                            )
                        }
                    }
                }

                if (expense.cropAllocations.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isMarathi) "पिकांची वाटणी (Allocations):" else "Crop Allocations:",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            expense.cropAllocations.forEach { alloc ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(alloc.cropName, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${currencyFormat.format(alloc.allocatedAmountRupees)} (${String.format(Locale.US, "%.1f", alloc.percentage)}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                expense.bataiBreakdown?.let { b ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Handshake,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMarathi) "बटाई वाटणी तपशील:" else "Owner / Partner Breakdown:",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(b.statusNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (expense.vendor.isNotBlank() || expense.receiptReference.isNotBlank() || expense.notes.isNotBlank()) {
                    HorizontalDivider()
                    if (expense.vendor.isNotBlank()) DetailRow(label = if (isMarathi) "विक्रेता:" else "Vendor:", value = expense.vendor)
                    if (expense.receiptReference.isNotBlank()) DetailRow(label = if (isMarathi) "पावती क्र.:" else "Receipt No:", value = expense.receiptReference)
                    if (expense.notes.isNotBlank()) DetailRow(label = if (isMarathi) "नोंदी:" else "Notes:", value = expense.notes)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (expense.applicabilityEnum == CropApplicability.PRE_CROP_UNASSIGNED) {
                    OutlinedButton(
                        onClick = onLinkToSession,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isMarathi) "लिंक" else "Link")
                    }
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "संपादन" else "Edit")
                }
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "हटवा" else "Delete")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onVoid) {
                    Text(if (isMarathi) "रद्द (Void)" else "Void")
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isMarathi) "बंद करा" else "Close")
                }
            }
        }
    )
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ExpenseFeedbackBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag(if (isError) "expense_error_banner" else "expense_success_banner")
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (isError) Icons.Default.Warning else Icons.Default.CheckCircle,
                contentDescription = null,
                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(imageVector = Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
            }
        }
    }
}
