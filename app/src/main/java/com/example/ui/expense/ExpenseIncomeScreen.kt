package com.example.ui.expense

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.expense.CropAllocationDetail
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.CropApplicability
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.ui.i18n.AppLanguage
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.theme.Krushi700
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_add_expense_top")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isMarathi) "नवीन खर्च" else "Add Expense",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Selector Row
            SecondaryTabRow(
                selectedTabIndex = if (state.currentTab == ExpenseViewTab.EXPENSE_LIST) 0 else 1,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = state.currentTab == ExpenseViewTab.EXPENSE_LIST,
                    onClick = { viewModel.selectTab(ExpenseViewTab.EXPENSE_LIST) },
                    text = {
                        Text(
                            text = if (isMarathi) "खर्च यादी (${state.expenses.size})" else "Expenses (${state.expenses.size})",
                            fontWeight = if (state.currentTab == ExpenseViewTab.EXPENSE_LIST) FontWeight.Bold else FontWeight.Normal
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
                            fontWeight = if (state.currentTab == ExpenseViewTab.ADD_EXPENSE) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    modifier = Modifier.testTag("tab_add_expense")
                )
            }

            // Notification / Feedback Banners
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

    // Detail Dialog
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

    // Void Dialog
    state.voidExpenseDialogId?.let { expId ->
        var voidReason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { viewModel.promptVoidExpense(null) },
            title = { Text(if (isMarathi) "खर्च रद्द (Void) करायचा का?" else "Void Expense Record?", fontWeight = FontWeight.Bold) },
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
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = voidReason,
                        onValueChange = { voidReason = it },
                        label = { Text(if (isMarathi) "रद्द करण्याचे कारण (पर्यायी)" else "Reason for voiding") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmVoidExpense(voidReason) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isMarathi) "रद्द करा (Void)" else "Confirm Void")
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
    state.linkExpenseDialogExpense?.let { exp ->
        var selectedSessionId by remember { mutableStateOf(state.farmSessions.firstOrNull()?.id ?: "") }
        var allocationMethod by remember { mutableStateOf(CropAllocationMethod.AREA_WEIGHTED) }

        AlertDialog(
            onDismissRequest = { viewModel.promptLinkExpense(null) },
            title = { Text(if (isMarathi) "हंगामाशी लिंक करा" else "Link Expense to Crop Session", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        text = if (isMarathi)
                            "हा पूर्व-हंगाम खर्च (उदा. उन्हाळी मशागत) नुकत्याच सुरू केलेल्या हंगामाशी लिंक करा. मूळ व्यवहार डुप्लिकेट न होता सुरक्षितपणे जोडला जाईल."
                        else
                            "Link this pre-crop expense to a crop session. The original financial record is preserved without duplicate accounting.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = if (isMarathi) "हंगाम निवडा:" else "Select Session:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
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
                    Text(text = if (isMarathi) "वाटणी पद्धत:" else "Allocation Method:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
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
                    enabled = selectedSessionId.isNotBlank()
                ) {
                    Text(if (isMarathi) "लिंक करा" else "Link to Session")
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
// 1. EXPENSE LIST VIEW
// =================================================================

@Composable
fun ExpenseListView(
    state: ExpenseIncomeUiState,
    viewModel: ExpenseIncomeViewModel,
    isMarathi: Boolean,
    currencyFormat: NumberFormat
) {
    val filteredExpenses = state.expenses.filter { exp ->
        if (state.selectedFarmFilterId != null && exp.farmId != state.selectedFarmFilterId) return@filter false
        if (state.selectedCategoryFilter != null && exp.categoryEnum != state.selectedCategoryFilter) return@filter false
        if (state.selectedApplicabilityFilter != null && exp.applicabilityEnum != state.selectedApplicabilityFilter) return@filter false
        true
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Summary Dashboard Cards
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseStatMetric(
                    title = if (isMarathi) "एकूण खर्च" else "Total Expense",
                    amount = currencyFormat.format(state.totalExpensesRupees),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                ExpenseStatMetric(
                    title = if (isMarathi) "पिकांना वाटप" else "Crop Allocated",
                    amount = currencyFormat.format(state.allocatedToCropsRupees),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                ExpenseStatMetric(
                    title = if (isMarathi) "अनावंटित / पूर्व" else "Unallocated",
                    amount = currencyFormat.format(state.unallocatedRupees),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filters Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                FilterChip(
                    selected = state.selectedFarmFilterId == null && state.selectedCategoryFilter == null && state.selectedApplicabilityFilter == null,
                    onClick = {
                        viewModel.setFarmFilter(null)
                        viewModel.setCategoryFilter(null)
                        viewModel.setApplicabilityFilter(null)
                    },
                    label = { Text(if (isMarathi) "सर्व खर्च" else "All Expenses") }
                )
            }

            state.farms.forEach { farm ->
                item {
                    FilterChip(
                        selected = state.selectedFarmFilterId == farm.id,
                        onClick = {
                            viewModel.setFarmFilter(if (state.selectedFarmFilterId == farm.id) null else farm.id)
                        },
                        label = { Text(farm.farmName) }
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
                    label = { Text(if (isMarathi) "पूर्व-हंगाम" else "Pre-Crop / Unallocated") }
                )
            }
        }

        if (filteredExpenses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Paid,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isMarathi) "कोणतीही खर्च नोंद आढळली नाही" else "No Expense Records Found",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isMarathi)
                            "खते, बियाणे, मजुरी किंवा मशागतीचा खर्च अचूक नोंदवा व पिकांना वाटप करा."
                        else
                            "Record farm expenses and allocate costs accurately across crops and Batai partners.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.selectTab(ExpenseViewTab.ADD_EXPENSE) },
                        modifier = Modifier.testTag("btn_empty_record_expense")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isMarathi) "नवीन खर्च नोंदवा" else "Record New Expense")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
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
fun ExpenseStatMetric(
    title: String,
    amount: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = amount, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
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
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("expense_card_${expense.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Category Badge + Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = if (isMarathi) expense.categoryEnum.labelMr else expense.categoryEnum.labelEn,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = currencyFormat.format(expense.amountRupees),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Description
            Text(
                text = expense.description,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Metadata: Farm, Plot, Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = dateFormat.format(Date(expense.expenseDateMillis)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            // Crop Allocations Chips
            if (expense.cropAllocations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    expense.cropAllocations.forEach { alloc ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = "${alloc.cropName}: ${currencyFormat.format(alloc.allocatedAmountRupees)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else if (expense.applicabilityEnum == CropApplicability.PRE_CROP_UNASSIGNED) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isMarathi) "⚠️ पूर्व-हंगाम खर्च (अद्याप पिकाला वाटप नाही)" else "⚠️ Pre-crop expense (unallocated)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // Batai Breakdown Tag
            expense.bataiBreakdown?.let { b ->
                if (b.isConfigured) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${if (isMarathi) "बटाई वाटणी: मालक" else "Batai: Owner"} ${b.ownerPercentage.toInt()}% (${currencyFormat.format(b.ownerAmountRupees)}) • ${if (isMarathi) "बटाई" else "Partner"} ${b.partnerPercentage.toInt()}% (${currencyFormat.format(b.partnerAmountRupees)}) • ${if (isMarathi) "भरणा:" else "Paid by:"} ${b.actualPayer}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isMarathi) "ℹ️ बटाई नियम अनिश्चित (हिशोब प्रलंबित)" else "ℹ️ Batai rule unconfigured (settlement pending)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

// =================================================================
// 2. ADD / EDIT EXPENSE FORM VIEW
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = if (form.editingExpenseId != null) {
                if (isMarathi) "खर्च संपादन करा" else "Edit Expense Record"
            } else {
                if (isMarathi) "नवीन खर्च नोंदवा" else "Record New Farm Expense"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isMarathi)
                "खर्चाची रक्कम, व्याप्ती व पिकांची वाटणी अचूक भरा. पैशांत (Paise) अचूक हिशोब ठेवला जाईल."
            else
                "Enter expense details and allocate costs precisely across crops in integer paise.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        form.validationError?.let { err ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        NumberedFormSection(
            number = 1,
            title = if (isMarathi) "शेत आणि खर्चाची व्याप्ती" else "Farm and expense scope",
            description = if (isMarathi) "खर्च कोणत्या शेत, प्लॉट किंवा पिकासाठी आहे ते निवडा" else "Choose where this expense belongs"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 1. Farm Selection
        Text(text = if (isMarathi) "१. शेत निवडा *" else "1. Select Farm *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.farms) { farm ->
                FilterChip(
                    selected = form.selectedFarmId == farm.id,
                    onClick = { viewModel.onFormFarmChange(farm.id) },
                    label = { Text(farm.farmName) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Expense Scope (FARM, PLOT, SESSION, CROP)
        Text(text = if (isMarathi) "२. खर्चाची व्याप्ती (Scope):" else "2. Expense Scope:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ExpenseScope.values().forEach { scope ->
                FilterChip(
                    selected = form.scope == scope,
                    onClick = { viewModel.onFormScopeChange(scope) },
                    label = { Text(if (isMarathi) scope.labelMr else scope.labelEn, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Plot Selection (if scope is PLOT, or optional)
        if (form.scope == ExpenseScope.PLOT || state.farmPlots.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (isMarathi) "प्लॉट निवडा ${if (form.scope == ExpenseScope.PLOT) "*" else "(पर्यायी)"}:" else "Select Plot ${if (form.scope == ExpenseScope.PLOT) "*" else "(Optional)"}:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = form.selectedPlotId == null,
                        onClick = { viewModel.onFormPlotChange(null) },
                        label = { Text(if (isMarathi) "प्लॉट नाही" else "No Plot") }
                    )
                }
                items(state.farmPlots) { plot ->
                    FilterChip(
                        selected = form.selectedPlotId == plot.id,
                        onClick = { viewModel.onFormPlotChange(plot.id) },
                        label = { Text("${plot.name} (${plot.area} ${plot.unit})") }
                    )
                }
            }
        }

            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        NumberedFormSection(
            number = 2,
            title = if (isMarathi) "प्रकार आणि रक्कम" else "Category and amount",
            description = if (isMarathi) "खर्चाचे कारण आणि अचूक रक्कम भरा" else "Describe the expense and enter its amount"
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 3. Category & Description
        Text(text = if (isMarathi) "३. खर्चाचा प्रकार (Category) *" else "3. Expense Category *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ExpenseCategory.values()) { cat ->
                FilterChip(
                    selected = form.category == cat,
                    onClick = { viewModel.onFormCategoryChange(cat) },
                    label = { Text(if (isMarathi) cat.labelMr else cat.labelEn, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = form.description,
            onValueChange = {
                descriptionTouched = true
                viewModel.onFormDescriptionChange(it)
            },
            label = { Text(if (isMarathi) "तपशील / वर्णन *" else "Expense Description *") },
            placeholder = { Text("e.g. 10:26:26 NPK Fertilizer 5 bags / नांगरणी ट्रॅक्टर भाडे") },
            isError = descriptionTouched && form.description.isBlank(),
            supportingText = if (descriptionTouched && form.description.isBlank()) {
                { Text(if (isMarathi) "तपशील आवश्यक आहे" else "Description is required") }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_expense_description"),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Amount in Rupees (Integer Paise internally)
        OutlinedTextField(
            value = form.amountRupees,
            onValueChange = {
                amountTouched = true
                viewModel.onFormAmountChange(it)
            },
            label = { Text(if (isMarathi) "रक्कम (₹ रुपये) *" else "Amount (₹ INR) *") },
            placeholder = { Text("e.g. 2500") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            leadingIcon = { Text("₹", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) },
            isError = amountTouched && (amountValue == null || !amountValue.isFinite() || amountValue <= 0.0),
            supportingText = if (amountTouched && (amountValue == null || !amountValue.isFinite() || amountValue <= 0.0)) {
                { Text(if (isMarathi) "रक्कम शून्यापेक्षा जास्त असावी" else "Amount must be greater than zero") }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_expense_amount"),
            singleLine = true
        )

            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 5. Crop Applicability & Sessions
        NumberedFormSection(
            number = 3,
            title = if (isMarathi) "पीक वाटप" else "Crop cost allocation",
            description = if (isMarathi) "लागू पिके आणि खर्च वाटप पद्धत निवडा" else "Choose the applicable crops and allocation method"
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Spacer(modifier = Modifier.height(6.dp))

                // Applicability
                Text(text = if (isMarathi) "लागू पडणारे पीक:" else "Crop Applicability:", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CropApplicability.values()) { app ->
                        FilterChip(
                            selected = form.cropApplicability == app,
                            onClick = { viewModel.onFormApplicabilityChange(app) },
                            label = { Text(if (isMarathi) app.labelMr else app.labelEn, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (form.cropApplicability != CropApplicability.PRE_CROP_UNASSIGNED) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = if (isMarathi) "हंगाम (Session):" else "Crop Session:", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.farmSessions) { sess ->
                            FilterChip(
                                selected = form.selectedSessionId == sess.id,
                                onClick = { viewModel.onFormSessionChange(sess.id) },
                                label = { Text(sess.sessionName) }
                            )
                        }
                    }

                    if (state.sessionCrops.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (form.cropApplicability == CropApplicability.SPECIFIC_CROP) {
                                if (isMarathi) "विशिष्ट पीक निवडा (१००% वाटणी):" else "Select Specific Crop (100%):"
                            } else {
                                if (isMarathi) "लागू पिके निवडा:" else "Select Applicable Crops:"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.sessionCrops) { crop ->
                                val isSelected = form.selectedCropIds.contains(crop.id) || form.selectedCropIds.contains(crop.cropId)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.onFormCropToggle(crop.id) },
                                    label = { Text("${crop.cropName} (${crop.allocatedArea} ${crop.unit})") }
                                )
                            }
                        }

                        // Allocation method if multiple crops or common
                        if (form.cropApplicability == CropApplicability.COMMON || form.cropApplicability == CropApplicability.MULTIPLE_CROPS) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = if (isMarathi) "वाटणी पद्धत (Method):" else "Allocation Method:", style = MaterialTheme.typography.labelSmall)
                            Spacer(modifier = Modifier.height(4.dp))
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
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    // Live Allocation Preview
                    if (currentAllocations.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (isMarathi) "पिकानिहाय वाटप पडताळणी (Preview):" else "Calculated Crop Allocations (Paise-reconciled):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        currentAllocations.forEach { alloc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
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

        Spacer(modifier = Modifier.height(12.dp))

        // 6. Actual Payer & Batai Responsibility
        NumberedFormSection(
            number = 4,
            title = if (isMarathi) "भरणा आणि बटाई जबाबदारी" else "Payer and Batai responsibility"
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Spacer(modifier = Modifier.height(6.dp))

                Text(text = if (isMarathi) "रक्कम कोणी भरली? (Actual Payer):" else "Who actually paid?", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = form.actualPayer == "OWNER",
                        onClick = { viewModel.onFormPayerChange("OWNER") },
                        label = { Text(if (isMarathi) "शेतमालक (Owner)" else "Owner") }
                    )
                    FilterChip(
                        selected = form.actualPayer == "PARTNER",
                        onClick = { viewModel.onFormPayerChange("PARTNER") },
                        label = { Text(if (isMarathi) "बटाईदार (Bataidar)" else "Bataidar") }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = bataiBreakdown.statusNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (bataiBreakdown.isConfigured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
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

        Spacer(modifier = Modifier.height(12.dp))

        NumberedFormSection(
            number = 5,
            title = if (isMarathi) "पर्यायी नोंदी" else "Optional details",
            description = if (isMarathi) "विक्रेता, पावती आणि इतर माहिती" else "Vendor, receipt, and notes"
        ) {
        // 7. Optional Details (Vendor, Receipt, Notes)
        OutlinedTextField(
            value = form.vendor,
            onValueChange = { viewModel.onFormVendorChange(it) },
            label = { Text(if (isMarathi) "दुकान / विक्रेता / कृषी केंद्र (पर्यायी)" else "Vendor / Krushi Kendra (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = form.receiptReference,
            onValueChange = { viewModel.onFormReceiptChange(it) },
            label = { Text(if (isMarathi) "बिल / पावती क्रमांक (पर्यायी)" else "Bill / Receipt Number (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = form.notes,
            onValueChange = { viewModel.onFormNotesChange(it) },
            label = { Text(if (isMarathi) "इतर नोंदी (पर्यायी)" else "Notes (Optional)") },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2
        )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.resetForm() },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(if (isMarathi) "रद्द करा" else "Cancel")
            }

            Button(
                onClick = { viewModel.submitExpense() },
                enabled = canSubmit,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_save_expense")
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (form.isSubmitting) (if (isMarathi) "जतन करत आहे..." else "Saving...")
                    else (if (isMarathi) "खर्च जतन करा" else "Save Expense"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// =================================================================
// 3. EXPENSE DETAIL DIALOG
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
    val dateFormat = SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(expense.description, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(currencyFormat.format(expense.amountRupees), fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.error)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DetailRow(label = if (isMarathi) "प्रकार:" else "Category:", value = if (isMarathi) expense.categoryEnum.labelMr else expense.categoryEnum.labelEn)
                DetailRow(label = if (isMarathi) "तारीख:" else "Date:", value = dateFormat.format(Date(expense.expenseDateMillis)))
                DetailRow(label = if (isMarathi) "शेत:" else "Farm:", value = expense.farmName)
                if (!expense.plotName.isNullOrBlank()) DetailRow(label = if (isMarathi) "प्लॉट:" else "Plot:", value = expense.plotName)
                if (!expense.sessionName.isNullOrBlank()) DetailRow(label = if (isMarathi) "हंगाम:" else "Session:", value = expense.sessionName)
                DetailRow(label = if (isMarathi) "व्याप्ती:" else "Scope:", value = if (isMarathi) expense.scopeEnum.labelMr else expense.scopeEnum.labelEn)
                DetailRow(label = if (isMarathi) "पीक संबंध:" else "Crop Applicability:", value = if (isMarathi) expense.applicabilityEnum.labelMr else expense.applicabilityEnum.labelEn)

                if (expense.cropAllocations.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(text = if (isMarathi) "पिकांची वाटणी (Allocations):" else "Crop Allocations:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    expense.cropAllocations.forEach { alloc ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(alloc.cropName, style = MaterialTheme.typography.bodySmall)
                            Text("${currencyFormat.format(alloc.allocatedAmountRupees)} (${String.format(Locale.US, "%.1f", alloc.percentage)}%)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                expense.bataiBreakdown?.let { b ->
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text(text = if (isMarathi) "बटाई वाटणी तपशील:" else "Batai Breakdown:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(b.statusNote, style = MaterialTheme.typography.bodySmall)
                }

                if (expense.vendor.isNotBlank()) DetailRow(label = if (isMarathi) "विक्रेता:" else "Vendor:", value = expense.vendor)
                if (expense.receiptReference.isNotBlank()) DetailRow(label = if (isMarathi) "पावती क्र.:" else "Receipt No:", value = expense.receiptReference)
                if (expense.notes.isNotBlank()) DetailRow(label = if (isMarathi) "नोंदी:" else "Notes:", value = expense.notes)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (expense.applicabilityEnum == CropApplicability.PRE_CROP_UNASSIGNED) {
                    OutlinedButton(onClick = onLinkToSession) {
                        Icon(imageVector = Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isMarathi) "हंगामाशी लिंक" else "Link Session")
                    }
                }
                OutlinedButton(onClick = onEdit) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isMarathi) "संपादित करा" else "Edit")
                }
                OutlinedButton(onClick = onVoid, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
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
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ExpenseFeedbackBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    Surface(
        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(10.dp),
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
