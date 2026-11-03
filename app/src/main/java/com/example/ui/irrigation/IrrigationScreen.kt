package com.example.ui.irrigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.data.model.irrigation.IrrigationDurationUnit
import com.example.data.model.irrigation.IrrigationMethod
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.irrigation.WaterQuantityUnit
import com.example.data.model.irrigation.WaterSource
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IrrigationScreen(
    state: IrrigationUiState,
    viewModel: IrrigationViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    val strings = state.strings
    val resolvedMessage = state.userMessageRes?.let { stringResource(id = it) } ?: state.userMessage

    LaunchedEffect(resolvedMessage) {
        resolvedMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            KrushiFeatureTopBar(
                title = stringResource(id = R.string.irrigation_title),
                onBack = onBackClick,
                backDescription = stringResource(id = R.string.back),
                backModifier = Modifier.testTag("irrigation_back_button")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text(strings.tabLogIrrigation) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("${strings.tabIrrigationLogs} (${state.records.size})") },
                    icon = { Icon(Icons.Default.WaterDrop, contentDescription = null) }
                )
            }

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (selectedTabIndex == 0) {
                IrrigationFormContent(
                    state = state,
                    viewModel = viewModel,
                    onSuccess = { selectedTabIndex = 1 }
                )
            } else {
                IrrigationListContent(
                    state = state,
                    viewModel = viewModel,
                    dateFormat = dateFormat,
                    currencyFormat = currencyFormat,
                    onEdit = { record ->
                        viewModel.startEditRecord(record)
                        selectedTabIndex = 0
                    },
                    onVoid = { recordId -> viewModel.onVoidRecord(recordId) },
                    onLinkCrop = { recordId, cropId -> viewModel.onLinkRecordToCrop(recordId, cropId) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IrrigationFormContent(
    state: IrrigationUiState,
    viewModel: IrrigationViewModel,
    onSuccess: () -> Unit
) {
    val strings = state.strings

    // Centered responsive container (max 600.dp) for tablet support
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
                    text = stringResource(id = R.string.irrigation_record_header),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(id = R.string.irrigation_record_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Numbered sections group farm context, water use, and equipment costs.
            item {
                NumberedFormSection(number = 1, title = stringResource(id = R.string.irrigation_card_location_timing)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Farm Selector with field-level isError & supportingText
                        var farmExpanded by remember { mutableStateOf(false) }
                        val selectedFarm = state.farms.firstOrNull { it.id == state.selectedFarmId }

                        ExposedDropdownMenuBox(
                            expanded = farmExpanded,
                            onExpandedChange = { farmExpanded = !farmExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedFarm?.farmName ?: stringResource(id = R.string.select_farm_required),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.irrigationFarmPrompt) },
                                isError = state.farmErrorRes != null,
                                supportingText = state.farmErrorRes?.let { errRes ->
                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                                    .testTag("irrigation_farm_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = farmExpanded,
                                onDismissRequest = { farmExpanded = false }
                            ) {
                                state.farms.forEach { farm ->
                                    DropdownMenuItem(
                                        text = { Text(farm.farmName) },
                                        onClick = {
                                            viewModel.onSelectFarm(farm.id)
                                            farmExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Plot Selector (Optional)
                        if (state.plots.isNotEmpty()) {
                            var plotExpanded by remember { mutableStateOf(false) }
                            val selectedPlot = state.plots.firstOrNull { it.id == state.selectedPlotId }

                            ExposedDropdownMenuBox(
                                expanded = plotExpanded,
                                onExpandedChange = { plotExpanded = !plotExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedPlot?.let { "${it.name} (${it.area} ${it.unitEnum.labelEn})" }
                                        ?: stringResource(id = R.string.entire_farm),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.irrigationPlotPrompt) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = plotExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                        .testTag("irrigation_plot_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = plotExpanded,
                                    onDismissRequest = { plotExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(id = R.string.entire_farm)) },
                                        onClick = {
                                            viewModel.onSelectPlot(null)
                                            plotExpanded = false
                                        }
                                    )
                                    state.plots.forEach { plot ->
                                        DropdownMenuItem(
                                            text = { Text("${plot.name} (${plot.area} ${plot.unitEnum.labelEn})") },
                                            onClick = {
                                                viewModel.onSelectPlot(plot.id)
                                                plotExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Crop Selector (Optional)
                        if (state.sessionCrops.isNotEmpty()) {
                            var cropExpanded by remember { mutableStateOf(false) }
                            val selectedCrop = state.sessionCrops.firstOrNull {
                                it.id == state.selectedCropId || it.cropId == state.selectedCropId
                            }

                            ExposedDropdownMenuBox(
                                expanded = cropExpanded,
                                onExpandedChange = { cropExpanded = !cropExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedCrop?.cropName
                                        ?: stringResource(id = R.string.irrigation_general_no_crop),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.irrigationCropPrompt) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                        .testTag("irrigation_crop_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = cropExpanded,
                                    onDismissRequest = { cropExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(id = R.string.irrigation_general_no_crop)) },
                                        onClick = {
                                            viewModel.onSelectCrop(null)
                                            cropExpanded = false
                                        }
                                    )
                                    state.sessionCrops.forEach { crop ->
                                        DropdownMenuItem(
                                            text = { Text("${crop.cropName} (${crop.allocatedArea} ${crop.unitEnum.labelEn})") },
                                            onClick = {
                                                viewModel.onSelectCrop(crop.id.ifBlank { crop.cropId })
                                                cropExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // CARD 2: Method & Water Metrics
            item {
                NumberedFormSection(number = 2, title = stringResource(id = R.string.irrigation_card_method_metrics)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Irrigation Method
                        var methodExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = methodExpanded,
                            onExpandedChange = { methodExpanded = !methodExpanded }
                        ) {
                            OutlinedTextField(
                                value = state.formMethod.labelEn,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("${strings.irrigationMethodLabel} *") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = methodExpanded,
                                onDismissRequest = { methodExpanded = false }
                            ) {
                                IrrigationMethod.entries.forEach { method ->
                                    DropdownMenuItem(
                                        text = { Text(method.labelEn) },
                                        onClick = {
                                            viewModel.onMethodChange(method)
                                            methodExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Water Source
                        var sourceExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = sourceExpanded,
                            onExpandedChange = { sourceExpanded = !sourceExpanded }
                        ) {
                            OutlinedTextField(
                                value = state.formWaterSource.labelEn,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.irrigationWaterSourceLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = sourceExpanded,
                                onDismissRequest = { sourceExpanded = false }
                            ) {
                                WaterSource.entries.forEach { source ->
                                    DropdownMenuItem(
                                        text = { Text(source.labelEn) },
                                        onClick = {
                                            viewModel.onWaterSourceChange(source)
                                            sourceExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Duration & Unit with field-level isError & supportingText
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.formDuration,
                                onValueChange = { viewModel.onDurationChange(it) },
                                label = { Text("${strings.irrigationDurationLabel} *") },
                                isError = state.durationErrorRes != null,
                                supportingText = state.durationErrorRes?.let { errRes ->
                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("irrigation_duration_input")
                            )

                            var unitExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = unitExpanded,
                                onExpandedChange = { unitExpanded = !unitExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = state.formDurationUnit.labelEn,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.irrigationDurationUnitLabel) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = unitExpanded,
                                    onDismissRequest = { unitExpanded = false }
                                ) {
                                    IrrigationDurationUnit.entries.forEach { unit ->
                                        DropdownMenuItem(
                                            text = { Text(unit.labelEn) },
                                            onClick = {
                                                viewModel.onDurationUnitChange(unit)
                                                unitExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Water Quantity (Optional) with field-level isError & supportingText
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.formWaterQuantity,
                                onValueChange = { viewModel.onWaterQuantityChange(it) },
                                label = { Text(strings.waterQuantityOptionalLabel) },
                                isError = state.waterQuantityErrorRes != null,
                                supportingText = state.waterQuantityErrorRes?.let { errRes ->
                                    { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )

                            var qtyUnitExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = qtyUnitExpanded,
                                onExpandedChange = { qtyUnitExpanded = !qtyUnitExpanded },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = state.formQuantityUnit.labelEn,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.waterQuantityUnitLabel) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = qtyUnitExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = qtyUnitExpanded,
                                    onDismissRequest = { qtyUnitExpanded = false }
                                ) {
                                    WaterQuantityUnit.entries.forEach { unit ->
                                        DropdownMenuItem(
                                            text = { Text(unit.labelEn) },
                                            onClick = {
                                                viewModel.onQuantityUnitChange(unit)
                                                qtyUnitExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (state.formWaterQuantity.toDoubleOrNull()?.let { it > 0 } == true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.onIsQuantityMeasuredChange(!state.formIsQuantityMeasured) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = state.formIsQuantityMeasured,
                                    onCheckedChange = { viewModel.onIsQuantityMeasuredChange(it) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.isQuantityMeasuredLabel,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            // CARD 3: Equipment, Cost & Notes
            item {
                NumberedFormSection(number = 3, title = stringResource(id = R.string.irrigation_card_equipment_cost)) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.formPumpEquipment,
                            onValueChange = { viewModel.onPumpEquipmentChange(it) },
                            label = { Text(strings.pumpEquipmentLabel) },
                            placeholder = { Text(strings.pumpEquipmentHint) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = state.formCostAmount,
                            onValueChange = { viewModel.onCostAmountChange(it) },
                            label = { Text(strings.irrigationCostLabel) },
                            placeholder = { Text(strings.irrigationCostHint) },
                            isError = state.costAmountErrorRes != null,
                            supportingText = state.costAmountErrorRes?.let { errRes ->
                                { Text(text = stringResource(id = errRes), color = MaterialTheme.colorScheme.error) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("irrigation_cost_input")
                        )

                        if (state.formCostAmount.toDoubleOrNull()?.let { it > 0 } == true) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.onCreateExpenseToggle(!state.formCreateAssociatedExpense) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = state.formCreateAssociatedExpense,
                                    onCheckedChange = { viewModel.onCreateExpenseToggle(it) }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.autoExpenseIrrigationSwitch,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.formNotes,
                            onValueChange = { viewModel.onNotesChange(it) },
                            label = { Text(strings.irrigationNotesLabel) },
                            placeholder = { Text(strings.irrigationNotesHint) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Submit Button
            item {
                Button(
                    onClick = {
                        viewModel.onSubmitIrrigationRecord(onSavedSuccess = onSuccess)
                    },
                    enabled = !state.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("submit_irrigation_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    } else {
                        Icon(imageVector = Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(strings.saveIrrigationButton, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IrrigationListContent(
    state: IrrigationUiState,
    viewModel: IrrigationViewModel,
    dateFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onEdit: (IrrigationRecord) -> Unit,
    onVoid: (String) -> Unit,
    onLinkCrop: (String, String) -> Unit
) {
    val strings = state.strings
    val records = state.filteredRecords
    val availableCrops = state.sessionCrops

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.irrigation_summary_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(stringResource(id = R.string.irrigation_total_sessions), style = MaterialTheme.typography.labelSmall)
                                Text("${records.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text(stringResource(id = R.string.irrigation_total_duration), style = MaterialTheme.typography.labelSmall)
                                Text(
                                    "${String.format(Locale.getDefault(), "%.1f", state.totalDurationHours)} ${stringResource(id = R.string.irrigation_hours_short)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(stringResource(id = R.string.irrigation_total_costs), style = MaterialTheme.typography.labelSmall)
                                Text(
                                    currencyFormat.format(state.totalCostPaise / 100.0),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(id = R.string.irrigation_filter_logs),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )

                        var farmFilterExpanded by remember { mutableStateOf(false) }
                        val selectedFilterFarm = state.farms.firstOrNull { it.id == state.listFilterFarmId }

                        ExposedDropdownMenuBox(
                            expanded = farmFilterExpanded,
                            onExpandedChange = { farmFilterExpanded = !farmFilterExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedFilterFarm?.farmName ?: stringResource(id = R.string.all_farms),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(id = R.string.filter_by_farm)) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmFilterExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = farmFilterExpanded,
                                onDismissRequest = { farmFilterExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(id = R.string.all_farms)) },
                                    onClick = {
                                        viewModel.onListFilterFarmChange(null)
                                        farmFilterExpanded = false
                                    }
                                )
                                state.farms.forEach { farm ->
                                    DropdownMenuItem(
                                        text = { Text(farm.farmName) },
                                        onClick = {
                                            viewModel.onListFilterFarmChange(farm.id)
                                            farmFilterExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (state.plots.isNotEmpty()) {
                            var plotFilterExpanded by remember { mutableStateOf(false) }
                            val selectedFilterPlot = state.plots.firstOrNull { it.id == state.listFilterPlotId }

                            ExposedDropdownMenuBox(
                                expanded = plotFilterExpanded,
                                onExpandedChange = { plotFilterExpanded = !plotFilterExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedFilterPlot?.name ?: stringResource(id = R.string.all_plots),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(id = R.string.filter_by_plot)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = plotFilterExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = plotFilterExpanded,
                                    onDismissRequest = { plotFilterExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(id = R.string.all_plots)) },
                                        onClick = {
                                            viewModel.onListFilterPlotChange(null)
                                            plotFilterExpanded = false
                                        }
                                    )
                                    state.plots.forEach { plot ->
                                        DropdownMenuItem(
                                            text = { Text(plot.name) },
                                            onClick = {
                                                viewModel.onListFilterPlotChange(plot.id)
                                                plotFilterExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (state.sessionCrops.isNotEmpty()) {
                            var cropFilterExpanded by remember { mutableStateOf(false) }
                            val selectedFilterCrop = state.sessionCrops.firstOrNull {
                                it.id == state.listFilterCropId || it.cropId == state.listFilterCropId
                            }

                            ExposedDropdownMenuBox(
                                expanded = cropFilterExpanded,
                                onExpandedChange = { cropFilterExpanded = !cropFilterExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedFilterCrop?.cropName ?: stringResource(id = R.string.all_crops),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(stringResource(id = R.string.filter_by_crop)) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropFilterExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                )
                                ExposedDropdownMenu(
                                    expanded = cropFilterExpanded,
                                    onDismissRequest = { cropFilterExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(id = R.string.all_crops)) },
                                        onClick = {
                                            viewModel.onListFilterCropChange(null)
                                            cropFilterExpanded = false
                                        }
                                    )
                                    state.sessionCrops.forEach { crop ->
                                        DropdownMenuItem(
                                            text = { Text(crop.cropName) },
                                            onClick = {
                                                viewModel.onListFilterCropChange(crop.id.ifBlank { crop.cropId })
                                                cropFilterExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (records.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text(
                            text = strings.noIrrigationYet,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(records, key = { it.id }) { record ->
                    val farmCrops = availableCrops.filter { it.farmId == record.farmId }
                    IrrigationCard(
                        record = record,
                        availableCrops = farmCrops,
                        dateFormat = dateFormat,
                        currencyFormat = currencyFormat,
                        strings = strings,
                        onEdit = { onEdit(record) },
                        onVoid = { onVoid(record.id) },
                        onLinkCrop = { cropId -> onLinkCrop(record.id, cropId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun IrrigationCard(
    record: IrrigationRecord,
    availableCrops: List<com.example.data.model.farm.SessionCrop>,
    dateFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    strings: com.example.ui.i18n.AppStrings,
    onEdit: () -> Unit,
    onVoid: () -> Unit,
    onLinkCrop: (String) -> Unit
) {
    val plotPrefix = stringResource(id = R.string.irrigation_plot_prefix)
    val cropPrefix = stringResource(id = R.string.irrigation_crop_prefix)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.farmName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dateFormat.format(Date(record.irrigationDateMillis)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            val plotCropText = buildString {
                if (!record.plotName.isNullOrBlank()) append("$plotPrefix ${record.plotName}")
                if (!record.cropName.isNullOrBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append("$cropPrefix ${record.cropName}")
                }
            }
            if (plotCropText.isNotBlank()) {
                Text(
                    text = plotCropText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${stringResource(id = R.string.irrigation_method_prefix)} ${record.methodEnum.labelEn} (${record.waterSourceEnum.labelEn})",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${record.duration} ${record.durationUnitEnum.labelEn}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (record.waterQuantity != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${stringResource(id = R.string.irrigation_water_qty_prefix)} ${record.waterQuantity} ${record.quantityUnitEnum?.labelEn ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (record.isQuantityMeasured) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = if (record.isQuantityMeasured) strings.measuredBadge else strings.estimatedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (record.isQuantityMeasured) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (record.pumpEquipment.isNotBlank()) {
                Text(
                    text = "${stringResource(id = R.string.irrigation_equipment_prefix)} ${record.pumpEquipment}",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (record.costAmountPaise > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(id = R.string.irrigation_cost_prefix)} ${currencyFormat.format(record.costAmountPaise / 100.0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (!record.linkedExpenseId.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stringResource(id = R.string.irrigation_linked_expense_badge),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (record.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${stringResource(id = R.string.irrigation_notes_prefix)} ${record.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record.cropId.isNullOrBlank() && availableCrops.isNotEmpty()) {
                    var showLinkMenu by remember { mutableStateOf(false) }
                    Box {
                        TextButton(
                            onClick = { showLinkMenu = true },
                            modifier = Modifier.testTag("link_crop_button_${record.id}")
                        ) {
                            Text(stringResource(id = R.string.irrigation_link_to_crop), style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(
                            expanded = showLinkMenu,
                            onDismissRequest = { showLinkMenu = false }
                        ) {
                            availableCrops.forEach { crop ->
                                DropdownMenuItem(
                                    text = { Text(crop.cropName) },
                                    onClick = {
                                        showLinkMenu = false
                                        onLinkCrop(crop.id.ifBlank { crop.cropId })
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_irrigation_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Irrigation",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onVoid,
                        modifier = Modifier.testTag("void_irrigation_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(id = R.string.irrigation_void_record),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
