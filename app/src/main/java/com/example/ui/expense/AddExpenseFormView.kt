package com.example.ui.expense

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.batai.WorkExpensePayer
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.SessionCrop
import com.example.data.model.farm.SessionSeason
import com.example.ui.components.InvoiceUploadCard
import com.example.ui.theme.EmeraldOnMint
import com.example.ui.theme.EmeraldPrimaryText
import com.example.ui.theme.EmeraldSecondaryText
import com.example.ui.theme.ExpenseCardSurface
import com.example.ui.theme.ExpenseDarkBg
import com.example.ui.theme.ExpenseEmeraldAccent
import com.example.ui.theme.ExpenseTileBorder
import com.example.ui.theme.ExpenseTileUnselectedBg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val INVENTORY_SUGGESTED_CATEGORIES = setOf(
    ExpenseCategory.SEEDS,
    ExpenseCategory.FERTILIZER,
    ExpenseCategory.SPRAYING,
    ExpenseCategory.WEED_REMOVE,
    ExpenseCategory.TRACTOR,
    ExpenseCategory.CUSTOM
)

/**
 * Formats a [FarmSession] safely for dropdown labels so "Invalid Date" is never rendered.
 * Handles missing/zero timestamps and cleans any pre-existing "Invalid Date" strings in sessionName.
 */
fun formatSessionDropdownLabel(
    session: FarmSession,
    crops: List<SessionCrop> = emptyList(),
    isMarathi: Boolean = false
): String {
    val seasonEnum = SessionSeason.fromString(session.season)
    val seasonTitle = if (isMarathi) {
        when (seasonEnum) {
            SessionSeason.KHARIF -> "खरीप"
            SessionSeason.RABI -> "रब्बी"
            SessionSeason.SUMMER -> "उन्हाळी"
        }
    } else {
        when (seasonEnum) {
            SessionSeason.KHARIF -> "Kharif"
            SessionSeason.RABI -> "Rabi"
            SessionSeason.SUMMER -> "Summer"
        }
    }

    val validDateMillis = session.sowingDateMillis.takeIf { it > 946684800000L } // > Year 2000
    val yearStr = if (validDateMillis != null) {
        val cal = Calendar.getInstance().apply { timeInMillis = validDateMillis }
        cal.get(Calendar.YEAR).toString()
    } else {
        Calendar.getInstance().get(Calendar.YEAR).toString()
    }

    val cleanedRawName = session.sessionName
        .replace(Regex("(?i)invalid\\s*date"), "")
        .replace(Regex("\\(\\s*[-–]?\\s*\\)"), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim(' ', '-', '–', '•', ',')

    val baseName = cleanedRawName.ifBlank { "$seasonTitle $yearStr" }
    val dateTag = if (validDateMillis != null) {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        runCatching { fmt.format(Date(validDateMillis)) }.getOrNull()
    } else null

    val cropNames = crops
        .filter { it.sessionId == session.id && it.cropName.isNotBlank() }
        .map { it.cropName }
        .distinct()
        .joinToString(" + ")

    return buildString {
        append(baseName)
        if (cropNames.isNotBlank() && !baseName.contains(cropNames, ignoreCase = true)) {
            append(" • $cropNames")
        }
        if (!dateTag.isNullOrBlank() && !baseName.contains(yearStr)) {
            append(" ($dateTag)")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseFormView(
    state: ExpenseIncomeUiState,
    viewModel: ExpenseIncomeViewModel,
    isMarathi: Boolean
) {
    val form = state.formState
    val isBataiFarm = state.isSelectedFarmBatai
    val applicableAgreement = state.applicableBataiAgreement
    val bataiBreakdown = viewModel.computeCurrentBataiBreakdown()

    var farmDropdownExpanded by remember { mutableStateOf(false) }
    var sessionDropdownExpanded by remember { mutableStateOf(false) }
    var plotDropdownExpanded by remember { mutableStateOf(false) }
    var inventoryDropdownExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var amountTouched by remember(form.editingExpenseId) { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val amountValue = form.amountRupees.toDoubleOrNull()
    val customNameMissing = form.category == ExpenseCategory.CUSTOM && form.customCategoryName.trim().isBlank()
    val canSubmit = !form.isSubmitting &&
        !form.isUploadingInvoice &&
        amountValue != null && amountValue.isFinite() && amountValue > 0.0 &&
        !customNameMissing

    val darkFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ExpenseEmeraldAccent,
        unfocusedBorderColor = ExpenseTileBorder,
        focusedContainerColor = ExpenseCardSurface,
        unfocusedContainerColor = ExpenseCardSurface,
        focusedTextColor = EmeraldPrimaryText,
        unfocusedTextColor = EmeraldPrimaryText,
        focusedLabelColor = ExpenseEmeraldAccent,
        unfocusedLabelColor = EmeraldSecondaryText,
        cursorColor = ExpenseEmeraldAccent
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = form.dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { viewModel.onFormDateChange(it) }
                        showDatePicker = false
                    }
                ) {
                    Text(
                        text = if (isMarathi) "निवडा" else "OK",
                        color = ExpenseEmeraldAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(
                        text = if (isMarathi) "रद्द करा" else "Cancel",
                        color = EmeraldSecondaryText
                    )
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ExpenseDarkBg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            form.validationError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // =================================================================
            // 1. SELECT FARM DROPDOWN
            // =================================================================
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionCapsLabel(if (isMarathi) "शेत निवडा (SELECT FARM)" else "SELECT FARM")

                val selectedFarm = state.selectedFarm
                val selectedFarmLabel = selectedFarm?.let { farm ->
                    val badge = if (farm.managementType == "PARTNER_MANAGED") {
                        if (isMarathi) "बटाई शेत" else "Batai Farm"
                    } else {
                        if (isMarathi) "स्वतःचे शेत" else "Owner Farm"
                    }
                    "${farm.farmName} ($badge)"
                } ?: (if (isMarathi) "शेत निवडा" else "Select Farm")

                ExposedDropdownMenuBox(
                    expanded = farmDropdownExpanded,
                    onExpandedChange = { farmDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedFarmLabel,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmDropdownExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("dropdown_expense_farm")
                    )

                    ExposedDropdownMenu(
                        expanded = farmDropdownExpanded,
                        onDismissRequest = { farmDropdownExpanded = false },
                        containerColor = ExpenseCardSurface
                    ) {
                        state.farms.forEach { farm ->
                            val badge = if (farm.managementType == "PARTNER_MANAGED") {
                                if (isMarathi) "बटाई" else "Batai"
                            } else {
                                if (isMarathi) "मालक" else "Owner"
                            }
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = farm.farmName,
                                            color = EmeraldPrimaryText,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (farm.managementType == "PARTNER_MANAGED") {
                                                ExpenseEmeraldAccent.copy(alpha = 0.16f)
                                            } else {
                                                ExpenseTileUnselectedBg
                                            }
                                        ) {
                                            Text(
                                                text = badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (farm.managementType == "PARTNER_MANAGED") {
                                                    ExpenseEmeraldAccent
                                                } else {
                                                    EmeraldSecondaryText
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.onFormFarmChange(farm.id)
                                    farmDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // =================================================================
            // 2. SELECT SESSION (AND OPTIONAL PLOT / CROP) DROPDOWN
            // =================================================================
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionCapsLabel(if (isMarathi) "हंगाम / पीक सत्र (SELECT SESSION)" else "SELECT SESSION")

                val selectedSession = state.farmSessions.firstOrNull { it.id == form.selectedSessionId }
                val sessionDisplayText = selectedSession?.let { sess ->
                    formatSessionDropdownLabel(sess, state.sessionCrops, isMarathi)
                } ?: (if (isMarathi) "सामान्य शेत खर्च (हंगाम नाही)" else "General Farm Expense (No Session)")

                ExposedDropdownMenuBox(
                    expanded = sessionDropdownExpanded,
                    onExpandedChange = { sessionDropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = sessionDisplayText,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = sessionDropdownExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .testTag("dropdown_expense_session")
                    )

                    ExposedDropdownMenu(
                        expanded = sessionDropdownExpanded,
                        onDismissRequest = { sessionDropdownExpanded = false },
                        containerColor = ExpenseCardSurface
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isMarathi) "सामान्य शेत खर्च (हंगाम नाही)" else "General Farm Expense (No Session)",
                                    color = EmeraldSecondaryText
                                )
                            },
                            onClick = {
                                viewModel.onFormSessionChange(null)
                                sessionDropdownExpanded = false
                            }
                        )
                        state.farmSessions.forEach { sess ->
                            val label = formatSessionDropdownLabel(sess, state.sessionCrops, isMarathi)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = label,
                                        color = EmeraldPrimaryText,
                                        fontWeight = if (sess.id == form.selectedSessionId) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.onFormSessionChange(sess.id)
                                    sessionDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Optional Plot dropdown (only shown if farm has plots)
                if (state.farmPlots.isNotEmpty()) {
                    val selectedPlot = state.farmPlots.firstOrNull { it.id == form.selectedPlotId }
                    ExposedDropdownMenuBox(
                        expanded = plotDropdownExpanded,
                        onExpandedChange = { plotDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedPlot?.let { "${it.name} (${it.area} ${it.unit})" }
                                ?: (if (isMarathi) "संपूर्ण शेत (सर्व प्लॉट)" else "Entire Farm (All Plots)"),
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text(if (isMarathi) "प्लॉट (पर्यायी)" else "Plot (Optional)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = plotDropdownExpanded)
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = darkFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = plotDropdownExpanded,
                            onDismissRequest = { plotDropdownExpanded = false },
                            containerColor = ExpenseCardSurface
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isMarathi) "संपूर्ण शेत (सर्व प्लॉट)" else "Entire Farm (All Plots)",
                                        color = EmeraldSecondaryText
                                    )
                                },
                                onClick = {
                                    viewModel.onFormPlotChange(null)
                                    plotDropdownExpanded = false
                                }
                            )
                            state.farmPlots.forEach { plot ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${plot.name} (${plot.area} ${plot.unit})", color = EmeraldPrimaryText)
                                    },
                                    onClick = {
                                        viewModel.onFormPlotChange(plot.id)
                                        plotDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Session crop quick chips (when a session with crops is selected)
                if (!form.selectedSessionId.isNullOrBlank() && state.sessionCrops.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.sessionCrops) { crop ->
                            val isLocked = crop.isCompletedOrLocked
                            val isSelected = !isLocked && (form.selectedCropIds.contains(crop.id) || form.selectedCropIds.contains(crop.cropId))
                            FilterChip(
                                selected = isSelected,
                                enabled = !isLocked,
                                onClick = { viewModel.onFormCropToggle(crop.id) },
                                label = {
                                    Text(
                                        text = if (isLocked) {
                                            "🔒 ${crop.cropName} (${if (isMarathi) "लॉक" else "LOCKED"})"
                                        } else {
                                            "${crop.cropName} (${crop.allocatedArea} ${crop.unit})"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = ExpenseCardSurface,
                                    labelColor = EmeraldSecondaryText,
                                    selectedContainerColor = ExpenseEmeraldAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = ExpenseEmeraldAccent,
                                    disabledContainerColor = ExpenseCardSurface.copy(alpha = 0.5f),
                                    disabledLabelColor = EmeraldSecondaryText.copy(alpha = 0.6f)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = !isLocked,
                                    selected = isSelected,
                                    borderColor = ExpenseTileBorder,
                                    selectedBorderColor = ExpenseEmeraldAccent
                                )
                            )
                        }
                    }
                }
            }

            // =================================================================
            // 3. ACTIVITY CATEGORY (EXACT 16-TILE 3-COLUMN GRID)
            // =================================================================
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionCapsLabel(if (isMarathi) "काम / खर्च प्रकार (ACTIVITY CATEGORY)" else "ACTIVITY CATEGORY")

                val rows = remember { ExpenseCategory.gridCategories.chunked(3) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { cat ->
                                val isSelected = form.category == cat
                                ActivityCategoryTile(
                                    category = cat,
                                    isSelected = isSelected,
                                    isMarathi = isMarathi,
                                    onClick = { viewModel.onFormCategoryChange(cat) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // CUSTOM Category Name Input + Batai Custom Work Rule Quick Picks
                if (form.category == ExpenseCategory.CUSTOM) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ExpenseCardSurface,
                        border = BorderStroke(1.dp, ExpenseEmeraldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = form.customCategoryName,
                                onValueChange = { viewModel.onFormCustomCategoryNameChange(it) },
                                label = { Text(if (isMarathi) "सानुकूल कामाचे नाव *" else "Custom Activity / Category Name *") },
                                placeholder = { Text(if (isMarathi) "उदा. ताडपत्री, पोती, कापूस वेचणी" else "e.g. Storage Bags, Tadpatri, Cotton Picking") },
                                shape = RoundedCornerShape(12.dp),
                                colors = darkFieldColors,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_custom_category_name")
                            )

                            val customRules = applicableAgreement?.customWorkRules.orEmpty()
                            if (isBataiFarm && customRules.isNotEmpty()) {
                                Text(
                                    text = if (isMarathi) "बटाई करारातील सानुकूल नियम निवडा:" else "Pick from Batai Custom Work Rules:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSecondaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(customRules, key = { it.id }) { rule ->
                                        val selected = form.selectedCustomWorkRuleId == rule.id ||
                                            form.customCategoryName.equals(rule.title, ignoreCase = true)
                                        FilterChip(
                                            selected = selected,
                                            onClick = { viewModel.onFormSelectCustomWorkRule(rule) },
                                            label = {
                                                Text(
                                                    text = "📌 ${rule.title} (${rule.payerEnum.code})",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = ExpenseTileUnselectedBg,
                                                labelColor = EmeraldPrimaryText,
                                                selectedContainerColor = ExpenseEmeraldAccent.copy(alpha = 0.2f),
                                                selectedLabelColor = ExpenseEmeraldAccent
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(
                                                enabled = true,
                                                selected = selected,
                                                borderColor = ExpenseTileBorder,
                                                selectedBorderColor = ExpenseEmeraldAccent
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =================================================================
            // 4. CONDITIONAL RESPONSIBILITY ALLOCATION (BATAI FARMS ONLY!)
            // =================================================================
            if (isBataiFarm) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ExpenseCardSurface,
                    border = BorderStroke(1.dp, ExpenseEmeraldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_batai_responsibility")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            SectionCapsLabel(
                                if (isMarathi) "जबाबदारी वाटप (RESPONSIBILITY ALLOCATION)" else "RESPONSIBILITY ALLOCATION"
                            )
                            Text(
                                text = applicableAgreement?.let {
                                    if (isMarathi) "बटाई करार (${it.partnerName}) नियमांनुसार पूर्व-निवडलेले" else "Pre-selected from Batai Agreement (${it.partnerName}) work rules"
                                } ?: (if (isMarathi) "बटाई खर्चाची जबाबदारी निवडा" else "Select who bears this Batai expense"),
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldSecondaryText
                            )
                        }

                        // 3-way segmented toggle: OWNER | PARTNER | BOTH
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WorkExpensePayer.values().forEach { payerOption ->
                                val isSelected = form.responsibilityPayer == payerOption
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) ExpenseEmeraldAccent.copy(alpha = 0.2f) else ExpenseTileUnselectedBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) ExpenseEmeraldAccent else ExpenseTileBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { viewModel.onFormResponsibilityPayerChange(payerOption) }
                                        .testTag("btn_resp_${payerOption.code.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 6.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = ExpenseEmeraldAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = payerOption.code,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) ExpenseEmeraldAccent else EmeraldSecondaryText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Paid By Selector (Who actually disbursed cash)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isMarathi) "प्रत्यक्ष पैसे कोणी दिले? (Paid By)" else "Paid By",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldPrimaryText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "OWNER" to (if (isMarathi) "शेतमालक (Owner)" else "Owner"),
                                    "PARTNER" to (if (isMarathi) "बटाईदार (Partner)" else "Partner")
                                ).forEach { (code, label) ->
                                    val selected = form.actualPayer == code
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) ExpenseEmeraldAccent.copy(alpha = 0.2f) else ExpenseTileUnselectedBg,
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) ExpenseEmeraldAccent else ExpenseTileBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { viewModel.onFormPayerChange(code) }
                                            .testTag("btn_paid_by_${code.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = ExpenseEmeraldAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(5.dp))
                                            }
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) ExpenseEmeraldAccent else EmeraldSecondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Live Split Summary
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ExpenseTileUnselectedBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = bataiBreakdown.statusNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ExpenseEmeraldAccent
                                )
                                if (bataiBreakdown.isConfigured && bataiBreakdown.settlementAdjustmentPaise > 0) {
                                    Text(
                                        text = "${if (isMarathi) "हिशोब समायोजन:" else "Settlement adjustment:"} ₹${bataiBreakdown.settlementAdjustmentRupees}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // =================================================================
            // 5. BATAIDAR FAMILY MEMBER LABOUR TOGGLE (WHEN LABOUR IS SELECTED)
            // =================================================================
            if (form.category == ExpenseCategory.LABOUR) {
                val selectableFamilyWorkers = remember(state.workers) {
                    val familyOnly = state.workers.filter {
                        it.isBataiFamilyLabour || it.workerType == com.example.data.model.labour.WorkerType.FAMILY_LABOUR.name
                    }
                    familyOnly.ifEmpty { state.workers }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ExpenseCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (form.isBataiFamilyMember) ExpenseEmeraldAccent else ExpenseTileBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) "बटाईदार कुटुंबातील सदस्य काम करत आहे का?" else "Is Bataidar Family Member working?",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimaryText
                                )
                                Text(
                                    text = if (isMarathi) "मजुरी बटाई हिशोबात जमा होईल" else "Credits earnings directly to Batai Settlement",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmeraldSecondaryText
                                )
                            }
                            Switch(
                                checked = form.isBataiFamilyMember,
                                onCheckedChange = { viewModel.onFormBataiFamilyMemberToggle(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldOnMint,
                                    checkedTrackColor = ExpenseEmeraldAccent
                                ),
                                modifier = Modifier.testTag("toggle_expense_batai_family")
                            )
                        }

                        if (form.isBataiFamilyMember) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !form.isAddingNewFamilyMember,
                                    onClick = { viewModel.onFormToggleAddNewFamilyMember(false) },
                                    label = { Text(if (isMarathi) "नोंदणीकृत सदस्य" else "Existing Member") },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = form.isAddingNewFamilyMember,
                                    onClick = { viewModel.onFormToggleAddNewFamilyMember(true) },
                                    label = { Text(if (isMarathi) "+ नवीन जोडा" else "+ Add New") },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_expense_add_new_family_member")
                                )
                            }

                            if (form.isAddingNewFamilyMember) {
                                OutlinedTextField(
                                    value = form.newFamilyMemberName,
                                    onValueChange = { viewModel.onFormNewFamilyMemberNameChange(it) },
                                    label = { Text(if (isMarathi) "कुटुंब सदस्याचे नाव *" else "Family Member Name *") },
                                    placeholder = { Text(if (isMarathi) "उदा. सुरेश पाटील" else "e.g. Suresh Patil") },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = darkFieldColors,
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_expense_new_family_name")
                                )
                                OutlinedTextField(
                                    value = form.newFamilyMemberPhone,
                                    onValueChange = { viewModel.onFormNewFamilyMemberPhoneChange(it) },
                                    label = { Text(if (isMarathi) "मोबाईल नंबर (पर्यायी)" else "Mobile Number (Optional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = darkFieldColors,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                if (selectableFamilyWorkers.isEmpty()) {
                                    Text(
                                        text = if (isMarathi) "कोणताही सदस्य आढळला नाही. '+ नवीन जोडा' वर टॅप करा." else "No existing family members found. Tap '+ Add New'.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldSecondaryText
                                    )
                                } else {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(selectableFamilyWorkers) { worker ->
                                            FilterChip(
                                                selected = form.selectedBataiFamilyWorkerId == worker.id,
                                                onClick = { viewModel.onFormSelectBataiFamilyWorker(worker.id) },
                                                label = { Text("${worker.name} (₹${worker.defaultWageRateRupees.toInt()})") },
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (state.partners.isNotEmpty()) {
                                Text(
                                    text = if (isMarathi) "संबंधित बटाईदार:" else "Batai Partner:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSecondaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(state.partners) { partner ->
                                        FilterChip(
                                            selected = form.selectedBataiPartnerId == partner.id,
                                            onClick = { viewModel.onFormBataiPartnerSelect(partner.id) },
                                            label = { Text(partner.name) },
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                    }
                                }
                            }

                            if (state.activeAgreements.isNotEmpty()) {
                                Text(
                                    text = if (isMarathi) "बटाई करार:" else "Batai Agreement:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldSecondaryText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(state.activeAgreements) { ag ->
                                        val fName = state.farms.firstOrNull { it.id == ag.farmId }?.farmName ?: ""
                                        FilterChip(
                                            selected = form.selectedBataiAgreementId == ag.id,
                                            onClick = { viewModel.onFormBataiAgreementSelect(ag.id) },
                                            label = { Text("${ag.partnerName}${if (fName.isNotBlank()) " • $fName" else ""}") },
                                            shape = RoundedCornerShape(999.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =================================================================
            // 6. USE / DEDUCT FROM INVENTORY (GLOBAL STOCK DEDUCTION)
            // =================================================================
            val availableInventory = remember(state.inventoryItems) {
                state.inventoryItems.filter { it.remainingQuantity > 0.0 }
            }
            val showInventorySection = availableInventory.isNotEmpty() &&
                (form.category in INVENTORY_SUGGESTED_CATEGORIES || form.useInventoryStock)

            if (showInventorySection) {
                val selectedInv = state.inventoryItems.firstOrNull { it.id == form.selectedInventoryItemId }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ExpenseCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (form.useInventoryStock) ExpenseEmeraldAccent else ExpenseTileBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_deduct_inventory")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = ExpenseEmeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isMarathi) "साठ्यातून वजा करा (Inventory Stock)" else "Use / Deduct from Inventory",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimaryText
                                    )
                                    Text(
                                        text = if (isMarathi) "वापरलेले प्रमाण आपोआप साठ्यातून कमी होईल" else "Auto-deduct stock & link transaction to this expense",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = EmeraldSecondaryText
                                    )
                                }
                            }
                            Switch(
                                checked = form.useInventoryStock,
                                onCheckedChange = { viewModel.onFormUseInventoryToggle(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldOnMint,
                                    checkedTrackColor = ExpenseEmeraldAccent
                                ),
                                modifier = Modifier.testTag("toggle_deduct_inventory")
                            )
                        }

                        if (form.useInventoryStock) {
                            ExposedDropdownMenuBox(
                                expanded = inventoryDropdownExpanded,
                                onExpandedChange = { inventoryDropdownExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedInv?.let { "${it.name} (${it.remainingQuantity} ${it.unit} left)" }
                                        ?: (if (isMarathi) "साठा वस्तू निवडा" else "Select Inventory Item"),
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text(if (isMarathi) "साठा वस्तू" else "Inventory Item") },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = inventoryDropdownExpanded)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = darkFieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .testTag("dropdown_expense_inventory_item")
                                )

                                ExposedDropdownMenu(
                                    expanded = inventoryDropdownExpanded,
                                    onDismissRequest = { inventoryDropdownExpanded = false },
                                    containerColor = ExpenseCardSurface
                                ) {
                                    availableInventory.forEach { inv ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${inv.name} • ${inv.remainingQuantity} ${inv.unit} left",
                                                    color = EmeraldPrimaryText
                                                )
                                            },
                                            onClick = {
                                                viewModel.onFormSelectInventoryItem(inv.id)
                                                inventoryDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = form.inventoryQuantityUsed,
                                onValueChange = { viewModel.onFormInventoryQtyChange(it) },
                                label = {
                                    Text(
                                        if (isMarathi) "वापरलेले प्रमाण (${selectedInv?.unit ?: "एकक"})"
                                        else "Quantity Used (${selectedInv?.unit ?: "Units"})"
                                    )
                                },
                                placeholder = { Text("e.g. 2") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                colors = darkFieldColors,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_expense_inventory_qty")
                            )

                            if (selectedInv != null && form.inventoryQuantityUsedDouble > 0.0) {
                                val afterQty = (selectedInv.remainingQuantity - form.inventoryQuantityUsedDouble).coerceAtLeast(0.0)
                                Text(
                                    text = if (isMarathi) {
                                        "वजावटीनंतर शिल्लक साठा: $afterQty ${selectedInv.unit}"
                                    } else {
                                        "Remaining after deduction: $afterQty ${selectedInv.unit}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ExpenseEmeraldAccent
                                )
                            }
                        }
                    }
                }
            }

            // =================================================================
            // 7. AMOUNT (₹), DATE (DatePickerDialog), NOTES
            // =================================================================
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // AMOUNT
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionCapsLabel(if (isMarathi) "रक्कम (AMOUNT ₹)" else "AMOUNT (₹)")
                    OutlinedTextField(
                        value = form.amountRupees,
                        onValueChange = {
                            amountTouched = true
                            viewModel.onFormAmountChange(it)
                        },
                        placeholder = { Text("0.00", color = EmeraldSecondaryText) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = EmeraldPrimaryText
                        ),
                        leadingIcon = {
                            Text(
                                text = "₹",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = ExpenseEmeraldAccent,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        },
                        isError = amountTouched && (amountValue == null || !amountValue.isFinite() || amountValue <= 0.0),
                        supportingText = if (amountTouched && (amountValue == null || !amountValue.isFinite() || amountValue <= 0.0)) {
                            { Text(if (isMarathi) "रक्कम शून्यापेक्षा जास्त असावी" else "Amount must be greater than zero") }
                        } else null,
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_expense_amount")
                    )
                }

                // DATE (Clickable Field Opening Material 3 DatePickerDialog)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionCapsLabel(if (isMarathi) "तारीख (DATE)" else "DATE")
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ExpenseCardSurface,
                        border = BorderStroke(1.dp, ExpenseTileBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDatePicker = true }
                            .testTag("btn_expense_date_picker")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFormatter.format(Date(form.dateMillis)),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = EmeraldPrimaryText
                            )
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = if (isMarathi) "तारीख निवडा" else "Select expense date",
                                tint = ExpenseEmeraldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // NOTES
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionCapsLabel(if (isMarathi) "नोंदी / तपशील (NOTES)" else "NOTES")
                    OutlinedTextField(
                        value = form.notes,
                        onValueChange = { viewModel.onFormNotesChange(it) },
                        placeholder = {
                            Text(
                                text = if (isMarathi) "खर्चाबद्दल अतिरिक्त माहिती लिहा (पर्यायी)..." else "Add notes, vendor or details (optional)...",
                                color = EmeraldSecondaryText
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = darkFieldColors,
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_expense_notes")
                    )
                }
            }

            // =================================================================
            // 8. OPTIONAL INVOICE IMAGE / BILL UPLOAD (CLOUDINARY)
            // =================================================================
            InvoiceUploadCard(
                invoiceUrl = form.invoiceUrl,
                isUploading = form.isUploadingInvoice,
                isMarathi = isMarathi,
                onImageSelected = { uri -> viewModel.onFormInvoiceSelected(uri) },
                onRemoveImage = { viewModel.onFormInvoiceRemoved() },
                testTagPrefix = "expense_invoice_upload"
            )

            // =================================================================
            // 9. SAVE / CANCEL ACTIONS
            // =================================================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.resetForm() },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ExpenseTileBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimaryText),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        text = if (isMarathi) "रद्द करा" else "Cancel",
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { viewModel.submitExpense() },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ExpenseEmeraldAccent,
                        contentColor = EmeraldOnMint,
                        disabledContainerColor = ExpenseEmeraldAccent.copy(alpha = 0.3f),
                        disabledContentColor = EmeraldOnMint.copy(alpha = 0.6f)
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 52.dp)
                        .testTag("btn_save_expense")
                ) {
                    if (form.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = EmeraldOnMint,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (form.editingExpenseId != null) {
                            if (isMarathi) "खर्च अपडेट करा" else "Update Expense"
                        } else {
                            if (isMarathi) "खर्च जतन करा" else "Save Expense"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionCapsLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = EmeraldSecondaryText
    )
}

@Composable
private fun ActivityCategoryTile(
    category: ExpenseCategory,
    isSelected: Boolean,
    isMarathi: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) ExpenseEmeraldAccent.copy(alpha = 0.16f) else ExpenseCardSurface,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) ExpenseEmeraldAccent else ExpenseTileBorder
        ),
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("cat_tile_${category.code.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = category.emoji,
                fontSize = 22.sp
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = if (isMarathi) category.labelMr else category.labelEn,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) ExpenseEmeraldAccent else EmeraldPrimaryText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 14.sp
            )
        }
    }
}
