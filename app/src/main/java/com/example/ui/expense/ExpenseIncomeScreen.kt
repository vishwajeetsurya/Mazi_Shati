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
import com.example.data.model.expense.ExpenseScope
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.KrushiHeroMetric
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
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
                            Text(session.sessionName, style = MaterialTheme.typography.bodyMedium)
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
            if (state.selectedCategoryFilter != null && exp.categoryEnum != state.selectedCategoryFilter) return@filter false
            if (state.selectedApplicabilityFilter != null && exp.applicabilityEnum != state.selectedApplicabilityFilter) return@filter false
            if (searchQuery.isNotBlank()) {
                val q = searchQuery.trim().lowercase()
                val matchesDesc = exp.description.lowercase().contains(q)
                val matchesFarm = exp.farmName.lowercase().contains(q)
                val matchesVendor = exp.vendor.lowercase().contains(q)
                val matchesCat = exp.categoryEnum.labelEn.lowercase().contains(q) || exp.categoryEnum.labelMr.lowercase().contains(q)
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

                    item {
                        FilterChip(
                            selected = state.selectedApplicabilityFilter == CropApplicability.PRE_CROP_UNASSIGNED,
                            onClick = {
                                viewModel.setApplicabilityFilter(
                                    if (state.selectedApplicabilityFilter == CropApplicability.PRE_CROP_UNASSIGNED) null else CropApplicability.PRE_CROP_UNASSIGNED
                                )
                            },
                            label = { Text(if (isMarathi) "पूर्व-हंगाम" else "Pre-Crop / Unallocated") },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }

                    ExpenseCategory.values().forEach { cat ->
                        item {
                            FilterChip(
                                selected = state.selectedCategoryFilter == cat,
                                onClick = {
                                    viewModel.setCategoryFilter(if (state.selectedCategoryFilter == cat) null else cat)
                                },
                                label = { Text(if (isMarathi) cat.labelMr else cat.labelEn) },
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
                        onClick = { viewModel.selectExpenseForDetail(expense) }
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
    onClick: () -> Unit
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
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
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
                            if (!expense.sessionName.isNullOrBlank()) append(" • ${expense.sessionName}")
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
            }

            // Category + Payer Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusBadge(
                        label = if (isMarathi) expense.categoryEnum.labelMr else expense.categoryEnum.labelEn,
                        status = BadgeStatus.INFO
                    )
                    if (expense.applicabilityEnum == CropApplicability.PRE_CROP_UNASSIGNED) {
                        StatusBadge(
                            label = if (isMarathi) "पूर्व-हंगाम" else "Pre-Crop",
                            status = BadgeStatus.WARNING
                        )
                    } else {
                        StatusBadge(
                            label = if (isMarathi) "पिकांना वाटप" else "Allocated",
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
// 2. ADD / EDIT EXPENSE FORM VIEW (Numbered Form Sections 01 - 05)
// =================================================================

@Composable
fun AddExpenseFormView(
    state: ExpenseIncomeUiState,
    viewModel: ExpenseIncomeViewModel,
    isMarathi: Boolean
) {
    val form = state.formState
    val currentAllocations = viewModel.computeCurrentAllocations()
    val bataiBreakdown = viewModel.computeCurrentBataiBreakdown()
    var descriptionTouched by remember(form.editingExpenseId) { mutableStateOf(false) }
    var amountTouched by remember(form.editingExpenseId) { mutableStateOf(false) }
    val amountValue = form.amountRupees.toDoubleOrNull()
    val canSubmit = !form.isSubmitting &&
        form.description.isNotBlank() &&
        amountValue != null && amountValue.isFinite() && amountValue > 0.0 &&
        (form.scope != ExpenseScope.PLOT || !form.selectedPlotId.isNullOrBlank()) &&
        (form.cropApplicability != CropApplicability.SPECIFIC_CROP || form.selectedCropIds.isNotEmpty())

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            form.validationError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // 01 — Expense Information
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "खर्चाची माहिती" else "Expense Information",
                description = if (isMarathi) "खर्चाचा प्रकार आणि तपशील निवडा" else "Select category and enter expense title"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isMarathi) "खर्चाचा प्रकार (Category) *" else "Expense Category *",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ExpenseCategory.values()) { cat ->
                            FilterChip(
                                selected = form.category == cat,
                                onClick = { viewModel.onFormCategoryChange(cat) },
                                label = { Text(if (isMarathi) cat.labelMr else cat.labelEn, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = form.description,
                        onValueChange = {
                            descriptionTouched = true
                            viewModel.onFormDescriptionChange(it)
                        },
                        label = { Text(if (isMarathi) "खर्चाचे शीर्षक / तपशील *" else "Expense Title / Description *") },
                        placeholder = { Text("e.g. 10:26:26 NPK Fertilizer 5 bags / नांगरणी ट्रॅक्टर भाडे") },
                        isError = descriptionTouched && form.description.isBlank(),
                        supportingText = if (descriptionTouched && form.description.isBlank()) {
                            { Text(if (isMarathi) "तपशील आवश्यक आहे" else "Description is required") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_expense_description"),
                        singleLine = true
                    )
                }
            }

            // 02 — Farm and Crop Details
            NumberedFormSection(
                number = 2,
                title = if (isMarathi) "शेत आणि पीक तपशील" else "Farm and Crop Details",
                description = if (isMarathi) "खर्च लागू असलेले शेत, प्लॉट आणि पिके निवडा" else "Select farm, scope, and applicable crop allocations"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isMarathi) "शेत निवडा *" else "Select Farm *",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.farms) { farm ->
                            FilterChip(
                                selected = form.selectedFarmId == farm.id,
                                onClick = { viewModel.onFormFarmChange(farm.id) },
                                label = { Text(farm.farmName) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isMarathi) "खर्चाची व्याप्ती (Scope):" else "Expense Scope:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseScope.values().forEach { scope ->
                            FilterChip(
                                selected = form.scope == scope,
                                onClick = { viewModel.onFormScopeChange(scope) },
                                label = { Text(if (isMarathi) scope.labelMr else scope.labelEn, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (form.scope == ExpenseScope.PLOT || state.farmPlots.isNotEmpty()) {
                        Text(
                            text = if (isMarathi) "प्लॉट निवडा ${if (form.scope == ExpenseScope.PLOT) "*" else "(पर्यायी)"}:" else "Select Plot ${if (form.scope == ExpenseScope.PLOT) "*" else "(Optional)"}:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = form.selectedPlotId == null,
                                    onClick = { viewModel.onFormPlotChange(null) },
                                    label = { Text(if (isMarathi) "प्लॉट नाही" else "No Plot") },
                                    shape = RoundedCornerShape(999.dp)
                                )
                            }
                            items(state.farmPlots) { plot ->
                                FilterChip(
                                    selected = form.selectedPlotId == plot.id,
                                    onClick = { viewModel.onFormPlotChange(plot.id) },
                                    label = { Text("${plot.name} (${plot.area} ${plot.unit})") },
                                    shape = RoundedCornerShape(999.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isMarathi) "लागू पडणारे पीक:" else "Crop Applicability:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(CropApplicability.values()) { app ->
                            FilterChip(
                                selected = form.cropApplicability == app,
                                onClick = { viewModel.onFormApplicabilityChange(app) },
                                label = { Text(if (isMarathi) app.labelMr else app.labelEn, style = MaterialTheme.typography.labelSmall) },
                                shape = RoundedCornerShape(999.dp)
                            )
                        }
                    }

                    if (form.cropApplicability != CropApplicability.PRE_CROP_UNASSIGNED) {
                        Text(
                            text = if (isMarathi) "हंगाम (Session):" else "Crop Session:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.farmSessions) { sess ->
                                FilterChip(
                                    selected = form.selectedSessionId == sess.id,
                                    onClick = { viewModel.onFormSessionChange(sess.id) },
                                    label = { Text(sess.sessionName) },
                                    shape = RoundedCornerShape(999.dp)
                                )
                            }
                        }

                        if (state.sessionCrops.isNotEmpty()) {
                            Text(
                                text = if (form.cropApplicability == CropApplicability.SPECIFIC_CROP) {
                                    if (isMarathi) "विशिष्ट पीक निवडा (१००% वाटणी):" else "Select Specific Crop (100%):"
                                } else {
                                    if (isMarathi) "लागू पिके निवडा:" else "Select Applicable Crops:"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(state.sessionCrops) { crop ->
                                    val isSelected = form.selectedCropIds.contains(crop.id) || form.selectedCropIds.contains(crop.cropId)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { viewModel.onFormCropToggle(crop.id) },
                                        label = { Text("${crop.cropName} (${crop.allocatedArea} ${crop.unit})") },
                                        shape = RoundedCornerShape(999.dp)
                                    )
                                }
                            }

                            if (form.cropApplicability == CropApplicability.COMMON || form.cropApplicability == CropApplicability.MULTIPLE_CROPS) {
                                Text(
                                    text = if (isMarathi) "वाटणी पद्धत (Method):" else "Allocation Method:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val allocationMethodsList = listOf(
                                    CropAllocationMethod.AREA_WEIGHTED to if (isMarathi) "क्षेत्रफळानुसार (Area-Weighted)" else "Area-Weighted",
                                    CropAllocationMethod.SOWING_RATIO to if (isMarathi) "पेरणी गुणोत्तर (Sowing Ratio)" else "Sowing Ratio",
                                    CropAllocationMethod.SELECTED_CROPS to if (isMarathi) "समान वाटणी (Equal Split)" else "Equal Split",
                                    CropAllocationMethod.MANUAL to if (isMarathi) "स्वतः वाटप (Manual)" else "Manual"
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(allocationMethodsList) { (method, label) ->
                                        FilterChip(
                                            selected = form.allocationMethod == method,
                                            onClick = { viewModel.onFormAllocationMethodChange(method) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (currentAllocations.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (isMarathi) "पिकानिहाय वाटप पडताळणी:" else "Calculated Crop Allocations:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    currentAllocations.forEach { alloc ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(alloc.cropName, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                "₹${alloc.allocatedAmountRupees} (${String.format(Locale.US, "%.1f", alloc.percentage)}%)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 03 — Payment Information (Prominent Large Currency Input)
            NumberedFormSection(
                number = 3,
                title = if (isMarathi) "रक्कम आणि पेमेंट माहिती" else "Payment Information",
                description = if (isMarathi) "खर्चाची अचूक रक्कम भरा (₹ INR)" else "Enter the exact expense amount in INR"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = form.amountRupees,
                        onValueChange = {
                            amountTouched = true
                            viewModel.onFormAmountChange(it)
                        },
                        label = { Text(if (isMarathi) "रक्कम (₹ रुपये) *" else "Amount (₹ INR) *") },
                        placeholder = { Text("2500") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        ),
                        leadingIcon = {
                            Text(
                                text = "₹",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        },
                        isError = amountTouched && (amountValue == null || !amountValue.isFinite() || amountValue <= 0.0),
                        supportingText = if (amountTouched && (amountValue == null || !amountValue.isFinite() || amountValue <= 0.0)) {
                            { Text(if (isMarathi) "रक्कम शून्यापेक्षा जास्त असावी" else "Amount must be greater than zero") }
                        } else null,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_expense_amount"),
                        singleLine = true
                    )
                }
            }

            // 04 — Responsibility Allocation
            NumberedFormSection(
                number = 4,
                title = if (isMarathi) "जबाबदारी आणि भरणा वाटप" else "Responsibility Allocation",
                description = if (isMarathi) "प्रत्यक्ष भरणा कोणी केला आणि बटाई नियम" else "Who paid the expense & Batai partner share"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isMarathi) "रक्कम कोणी भरली? (Actual Payer):" else "Who actually paid?",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = form.actualPayer == "OWNER",
                            onClick = { viewModel.onFormPayerChange("OWNER") },
                            label = { Text(if (isMarathi) "शेतमालक (Owner)" else "Owner") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = form.actualPayer == "PARTNER",
                            onClick = { viewModel.onFormPayerChange("PARTNER") },
                            label = { Text(if (isMarathi) "बटाईदार (Bataidar)" else "Bataidar") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = bataiBreakdown.statusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (bataiBreakdown.isConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (bataiBreakdown.isConfigured && bataiBreakdown.settlementAdjustmentPaise > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${if (isMarathi) "हिशोब समायोजन (Settlement Adjustment):" else "Settlement adjustment:"} ₹${bataiBreakdown.settlementAdjustmentRupees}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            // 05 — Additional Information
            NumberedFormSection(
                number = 5,
                title = if (isMarathi) "अतिरिक्त माहिती" else "Additional Information",
                description = if (isMarathi) "दुकान, पावती क्रमांक आणि टीप (पर्यायी)" else "Vendor, bill reference, and notes (optional)"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = form.vendor,
                        onValueChange = { viewModel.onFormVendorChange(it) },
                        label = { Text(if (isMarathi) "दुकान / कृषी केंद्र (पर्यायी)" else "Vendor / Krushi Kendra (Optional)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = form.receiptReference,
                        onValueChange = { viewModel.onFormReceiptChange(it) },
                        label = { Text(if (isMarathi) "बिल / पावती क्रमांक (पर्यायी)" else "Bill / Receipt Number (Optional)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = form.notes,
                        onValueChange = { viewModel.onFormNotesChange(it) },
                        label = { Text(if (isMarathi) "इतर नोंदी (पर्यायी)" else "Notes (Optional)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryButton(
                    text = if (isMarathi) "रद्द करा" else "Cancel",
                    onClick = { viewModel.resetForm() },
                    modifier = Modifier.weight(1f)
                )

                PrimaryButton(
                    text = if (form.isSubmitting) {
                        if (isMarathi) "जतन करत आहे..." else "Saving..."
                    } else {
                        if (isMarathi) "खर्च जतन करा" else "Save Expense"
                    },
                    icon = Icons.Default.Check,
                    enabled = canSubmit,
                    loading = form.isSubmitting,
                    onClick = { viewModel.submitExpense() },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("btn_save_expense")
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// =================================================================
// 3. EXPENSE DETAIL DIALOG (Large Amount Display + Structured Breakdown)
// =================================================================

@Composable
fun ExpenseDetailDialog(
    expense: Expense,
    isMarathi: Boolean,
    currencyFormat: NumberFormat,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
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
                StatusBadge(
                    label = if (isMarathi) expense.categoryEnum.labelMr else expense.categoryEnum.labelEn,
                    status = BadgeStatus.INFO
                )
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
                        if (!expense.sessionName.isNullOrBlank()) DetailRow(label = if (isMarathi) "हंगाम:" else "Session:", value = expense.sessionName)
                        DetailRow(label = if (isMarathi) "व्याप्ती:" else "Scope:", value = if (isMarathi) expense.scopeEnum.labelMr else expense.scopeEnum.labelEn)
                        DetailRow(label = if (isMarathi) "पीक संबंध:" else "Crop Applicability:", value = if (isMarathi) expense.applicabilityEnum.labelMr else expense.applicabilityEnum.labelEn)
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
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isMarathi) "हंगामाशी लिंक" else "Link Session")
                    }
                }
                OutlinedButton(
                    onClick = onEdit,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "संपादित करा" else "Edit")
                }
                OutlinedButton(
                    onClick = onVoid,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "रद्द (Void)" else "Void")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isMarathi) "बंद करा" else "Close")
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
