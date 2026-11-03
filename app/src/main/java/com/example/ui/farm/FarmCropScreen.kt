package com.example.ui.farm

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FilterDrama
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.farm.AreaUnit
import com.example.data.model.farm.CropMode
import com.example.data.model.farm.CropStatus
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmManagementType
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.farm.SessionSeason
import com.example.data.model.farm.StandardCropCatalog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.theme.Krushi700
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun FarmCropScreen(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onBackClick: () -> Unit,
    onNavigateToBatai: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.currentTab == FarmViewTab.CREATE_FARM && state.createFlow.currentStep != CreateFarmStep.FARM_INFO) {
            viewModel.setCreateStep(
                when (state.createFlow.currentStep) {
                    CreateFarmStep.REVIEW -> CreateFarmStep.CROP_PLANNING
                    CreateFarmStep.CROP_PLANNING -> if (state.createFlow.manageAsWholeWithoutPlots) CreateFarmStep.FARM_INFO else CreateFarmStep.PLOT_SETUP
                    CreateFarmStep.PLOT_SETUP -> CreateFarmStep.FARM_INFO
                    CreateFarmStep.FARM_INFO -> CreateFarmStep.FARM_INFO
                }
            )
        } else if (state.currentTab == FarmViewTab.CREATE_FARM) {
            viewModel.cancelCreateFarmFlow()
        } else {
            onBackClick()
        }
    }

    var farmToArchive by remember { mutableStateOf<Farm?>(null) }
    var plotToArchive by remember { mutableStateOf<Plot?>(null) }
    var farmToEdit by remember { mutableStateOf<Farm?>(null) }
    var plotToEdit by remember { mutableStateOf<Plot?>(null) }
    var cropToEdit by remember { mutableStateOf<SessionCrop?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FarmScreenTopBar(
                title = if (state.language == AppLanguage.MARATHI) "शेती व पीक नियोजन" else "Farm & Crop Planning",
                currentTab = state.currentTab,
                onBackClick = onBackClick,
                onAddFarmClick = { viewModel.startCreateFarmFlow() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Selector Row
            if (state.currentTab != FarmViewTab.CREATE_FARM) {
                FarmTabHeader(
                    currentTab = state.currentTab,
                    farmsCount = state.farms.size,
                    plotsCount = state.plots.size,
                    sessionsCount = state.sessions.size,
                    language = state.language,
                    onSelectTab = { viewModel.selectTab(it) }
                )
            }

            // Error & Success Feedback Banners
            state.errorMessage?.let { error ->
                FeedbackBanner(
                    message = error,
                    isError = true,
                    onDismiss = { viewModel.clearFeedback() }
                )
            }

            state.successMessage?.let { success ->
                FeedbackBanner(
                    message = success,
                    isError = false,
                    onDismiss = { viewModel.clearFeedback() }
                )
            }



            // Active Tab Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (state.currentTab) {
                    FarmViewTab.CREATE_FARM -> {
                        CreateFarmWizard(
                            state = state,
                            viewModel = viewModel
                        )
                    }
                    FarmViewTab.FARMS -> {
                        FarmsListView(
                            state = state,
                            viewModel = viewModel,
                            onEditClick = { farmToEdit = it },
                            onArchiveClick = { farmToArchive = it },
                            onNavigateToBatai = onNavigateToBatai
                        )
                    }
                    FarmViewTab.PLOTS -> {
                        PlotsListView(
                            state = state,
                            viewModel = viewModel,
                            onEditClick = { plotToEdit = it },
                            onArchiveClick = { plotToArchive = it }
                        )
                    }
                    FarmViewTab.SESSIONS -> {
                        SessionsListView(
                            state = state,
                            viewModel = viewModel,
                            onEditCropClick = { cropToEdit = it },
                            onDeleteCropClick = { viewModel.archiveCrop(it.id) }
                        )
                    }
                }

                if (state.isActionLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }
        }
    }

    // Confirmation Dialog for Archiving Farm
    farmToArchive?.let { farm ->
        AlertDialog(
            onDismissRequest = { farmToArchive = null },
            icon = { Icon(Icons.Default.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(state.strings.archiveFarmConfirm, fontWeight = FontWeight.Bold) },
            text = { Text(state.strings.archiveFarmWarning) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.archiveFarm(farm.id)
                        farmToArchive = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (state.language == AppLanguage.MARATHI) "दप्तरी जमा करा" else "Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { farmToArchive = null }) {
                    Text(state.strings.backButton)
                }
            }
        )
    }

    // Confirmation Dialog for Archiving Plot
    plotToArchive?.let { plot ->
        AlertDialog(
            onDismissRequest = { plotToArchive = null },
            icon = { Icon(Icons.Default.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(state.strings.archivePlotConfirm, fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to archive plot '${plot.name}'? Existing crop sessions will remain intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.archivePlot(plot.farmId, plot.id)
                        plotToArchive = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (state.language == AppLanguage.MARATHI) "दप्तरी जमा करा" else "Archive")
                }
            },
            dismissButton = {
                TextButton(onClick = { plotToArchive = null }) {
                    Text(state.strings.backButton)
                }
            }
        )
    }

    // Edit Farm Dialog
    farmToEdit?.let { farm ->
        var editName by remember(farm.id) { mutableStateOf(farm.farmName) }
        var editArea by remember(farm.id) { mutableStateOf(farm.totalArea.toString()) }
        var editLocation by remember(farm.id) { mutableStateOf(farm.location) }
        var editNotes by remember(farm.id) { mutableStateOf(farm.notes) }
        AlertDialog(
            onDismissRequest = { farmToEdit = null },
            title = { Text(if (state.language == AppLanguage.MARATHI) "शेत संपादित करा" else "Edit Farm", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Farm Name") }, singleLine = true)
                    OutlinedTextField(value = editArea, onValueChange = { editArea = it }, label = { Text("Total Area (${farm.areaUnit})") }, singleLine = true)
                    OutlinedTextField(value = editLocation, onValueChange = { editLocation = it }, label = { Text("Location / Gat No.") }, singleLine = true)
                    OutlinedTextField(value = editNotes, onValueChange = { editNotes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val areaVal = editArea.toDoubleOrNull() ?: farm.totalArea
                    if (editName.isNotBlank() && areaVal > 0) {
                        viewModel.updateFarmDetails(farm.copy(farmName = editName.trim(), totalArea = areaVal, location = editLocation.trim(), notes = editNotes.trim()))
                        farmToEdit = null
                    }
                }) {
                    Text(if (state.language == AppLanguage.MARATHI) "जतन करा" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { farmToEdit = null }) { Text(state.strings.backButton) }
            }
        )
    }

    // Edit Plot Dialog
    plotToEdit?.let { plot ->
        var editName by remember(plot.id) { mutableStateOf(plot.name) }
        var editArea by remember(plot.id) { mutableStateOf(plot.area.toString()) }
        var editNotes by remember(plot.id) { mutableStateOf(plot.notes) }
        AlertDialog(
            onDismissRequest = { plotToEdit = null },
            title = { Text(if (state.language == AppLanguage.MARATHI) "प्लॉट संपादित करा" else "Edit Plot", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Plot Name") }, singleLine = true)
                    OutlinedTextField(value = editArea, onValueChange = { editArea = it }, label = { Text("Plot Area (${plot.unit})") }, singleLine = true)
                    OutlinedTextField(value = editNotes, onValueChange = { editNotes = it }, label = { Text("Notes") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val areaVal = editArea.toDoubleOrNull() ?: plot.area
                    if (editName.isNotBlank() && areaVal > 0) {
                        viewModel.updatePlotDetails(plot.copy(name = editName.trim(), area = areaVal, notes = editNotes.trim()))
                        plotToEdit = null
                    }
                }) {
                    Text(if (state.language == AppLanguage.MARATHI) "जतन करा" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { plotToEdit = null }) { Text(state.strings.backButton) }
            }
        )
    }

    // Edit Crop Dialog
    cropToEdit?.let { crop ->
        var editName by remember(crop.id) { mutableStateOf(crop.cropName) }
        var editVariety by remember(crop.id) { mutableStateOf(crop.variety) }
        var editArea by remember(crop.id) { mutableStateOf(crop.allocatedArea.toString()) }
        AlertDialog(
            onDismissRequest = { cropToEdit = null },
            title = { Text(if (state.language == AppLanguage.MARATHI) "पीक संपादित करा" else "Edit Crop", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Crop Name") }, singleLine = true)
                    OutlinedTextField(value = editVariety, onValueChange = { editVariety = it }, label = { Text("Variety") }, singleLine = true)
                    OutlinedTextField(value = editArea, onValueChange = { editArea = it }, label = { Text("Allocated Area (${crop.unit})") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val areaVal = editArea.toDoubleOrNull() ?: crop.allocatedArea
                    if (editName.isNotBlank() && areaVal > 0) {
                        viewModel.updateCropDetails(crop.copy(cropName = editName.trim(), variety = editVariety.trim(), allocatedArea = areaVal))
                        cropToEdit = null
                    }
                }) {
                    Text(if (state.language == AppLanguage.MARATHI) "जतन करा" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { cropToEdit = null }) { Text(state.strings.backButton) }
            }
        )
    }

}

// -------------------------------------------------------------
// TOP BAR & TAB HEADER
// -------------------------------------------------------------

@Composable
fun FarmScreenTopBar(
    title: String,
    currentTab: FarmViewTab,
    onBackClick: () -> Unit,
    onAddFarmClick: () -> Unit
) {
    KrushiFeatureTopBar(
        title = title,
        onBack = onBackClick,
        actions = {
            if (currentTab != FarmViewTab.CREATE_FARM) {
                Button(
                    onClick = onAddFarmClick,
                    modifier = Modifier.testTag("add_farm_top_button"),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Farm", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

@Composable
fun FarmTabHeader(
    currentTab: FarmViewTab,
    farmsCount: Int,
    plotsCount: Int,
    sessionsCount: Int,
    language: AppLanguage,
    onSelectTab: (FarmViewTab) -> Unit
) {
    val tabs = listOf(
        FarmViewTab.FARMS to (if (language == AppLanguage.MARATHI) "शेती ($farmsCount)" else "Farms ($farmsCount)"),
        FarmViewTab.PLOTS to (if (language == AppLanguage.MARATHI) "प्लॉट्स ($plotsCount)" else "Plots ($plotsCount)"),
        FarmViewTab.SESSIONS to (if (language == AppLanguage.MARATHI) "पीक नियोजन ($sessionsCount)" else "Sessions ($sessionsCount)")
    )

    TabRow(
        selectedTabIndex = tabs.indexOfFirst { it.first == currentTab }.coerceAtLeast(0),
        containerColor = MaterialTheme.colorScheme.surface,
        indicator = { tabPositions ->
            val index = tabs.indexOfFirst { it.first == currentTab }.coerceAtLeast(0)
            TabRowDefaults.SecondaryIndicator(
                modifier = Modifier.tabIndicatorOffset(tabPositions[index]),
                color = MaterialTheme.colorScheme.primary
            )
        }
    ) {
        tabs.forEach { (tab, label) ->
            Tab(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                text = {
                    Text(
                        text = label,
                        fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Normal,
                        color = if (currentTab == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }
    }
}

// -------------------------------------------------------------
// 1. CREATE FARM WIZARD (4 Steps)
// -------------------------------------------------------------

@Composable
fun CreateFarmWizard(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel
) {
    val flow = state.createFlow
    val strings = state.strings
    val isMarathi = state.language == AppLanguage.MARATHI

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Step Indicator Bar
        StepIndicator(
            currentStep = flow.currentStep,
            manageAsWhole = flow.manageAsWholeWithoutPlots,
            isMarathi = isMarathi
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Step Form Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (flow.currentStep) {
                CreateFarmStep.FARM_INFO -> {
                    FarmInfoStepView(flow = flow, strings = strings, viewModel = viewModel, isMarathi = isMarathi)
                }
                CreateFarmStep.PLOT_SETUP -> {
                    PlotSetupStepView(flow = flow, strings = strings, viewModel = viewModel, isMarathi = isMarathi)
                }
                CreateFarmStep.CROP_PLANNING -> {
                    CropPlanningStepView(flow = flow, strings = strings, viewModel = viewModel, language = state.language)
                }
                CreateFarmStep.REVIEW -> {
                    ReviewStepView(flow = flow, strings = strings, isMarathi = isMarathi)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Navigation Footer Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (flow.currentStep != CreateFarmStep.FARM_INFO) {
                OutlinedButton(
                    onClick = {
                        viewModel.setCreateStep(
                            when (flow.currentStep) {
                                CreateFarmStep.REVIEW -> CreateFarmStep.CROP_PLANNING
                                CreateFarmStep.CROP_PLANNING -> if (flow.manageAsWholeWithoutPlots) CreateFarmStep.FARM_INFO else CreateFarmStep.PLOT_SETUP
                                CreateFarmStep.PLOT_SETUP -> CreateFarmStep.FARM_INFO
                                CreateFarmStep.FARM_INFO -> CreateFarmStep.FARM_INFO
                            }
                        )
                    },
                    modifier = Modifier.testTag("wizard_back_button")
                ) {
                    Text(strings.backButton)
                }
            } else {
                TextButton(onClick = { viewModel.cancelCreateFarmFlow() }) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel")
                }
            }

            when (flow.currentStep) {
                CreateFarmStep.FARM_INFO -> {
                    Button(
                        onClick = { viewModel.validateAndProceedToPlots() },
                        enabled = flow.farmName.isNotBlank() && flow.totalAreaInAcres > 0.0,
                        modifier = Modifier.testTag("proceed_to_plots_button")
                    ) {
                        Text(if (flow.manageAsWholeWithoutPlots) "Next: Crop Plan" else strings.nextButton)
                    }
                }
                CreateFarmStep.PLOT_SETUP -> {
                    Button(
                        onClick = { viewModel.proceedToCropPlanning() },
                        modifier = Modifier.testTag("proceed_to_crops_button")
                    ) {
                        Text(strings.nextButton)
                    }
                }
                CreateFarmStep.CROP_PLANNING -> {
                    Button(
                        onClick = { viewModel.proceedToReview() },
                        modifier = Modifier.testTag("proceed_to_review_button")
                    ) {
                        Text("Review Farm")
                    }
                }
                CreateFarmStep.REVIEW -> {
                    Button(
                        onClick = { viewModel.submitCreateFarm() },
                        enabled = !flow.isSubmitting,
                        modifier = Modifier.testTag("submit_farm_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (flow.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(if (isMarathi) "मेघामध्ये जतन करा (Cloud Save)" else "Save Farm to Cloud")
                    }
                }
            }
        }
    }
}

@Composable
fun StepIndicator(
    currentStep: CreateFarmStep,
    manageAsWhole: Boolean,
    isMarathi: Boolean
) {
    val steps = if (manageAsWhole) {
        listOf(
            CreateFarmStep.FARM_INFO to (if (isMarathi) "१. शेत माहिती" else "1. Info"),
            CreateFarmStep.CROP_PLANNING to (if (isMarathi) "२. पीक नियोजन" else "2. Crops"),
            CreateFarmStep.REVIEW to (if (isMarathi) "३. तपासणी" else "3. Review")
        )
    } else {
        listOf(
            CreateFarmStep.FARM_INFO to (if (isMarathi) "१. शेत माहिती" else "1. Info"),
            CreateFarmStep.PLOT_SETUP to (if (isMarathi) "२. प्लॉट्स" else "2. Plots"),
            CreateFarmStep.CROP_PLANNING to (if (isMarathi) "३. पीक नियोजन" else "3. Crops"),
            CreateFarmStep.REVIEW to (if (isMarathi) "४. तपासणी" else "4. Review")
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { index, (step, label) ->
            val isActive = currentStep == step
            val isDone = currentStep.ordinal > step.ordinal
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> MaterialTheme.colorScheme.primary
                                isActive -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// --- Step 1 View: Farm Info ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmInfoStepView(
    flow: CreateFarmFlowState,
    strings: AppStrings,
    viewModel: FarmCropViewModel,
    isMarathi: Boolean = false
) {
    var farmNameTouched by remember { mutableStateOf(false) }
    var totalAreaTouched by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            flow.farmInfoError?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            NumberedFormSection(number = 1, title = strings.farmNameLabel) {
                OutlinedTextField(
                    value = flow.farmName,
                    onValueChange = { farmNameTouched = true; viewModel.onFarmNameChange(it) },
                    label = { Text(strings.farmNameLabel + " *") },
                    placeholder = { Text(strings.farmNameHint) },
                    leadingIcon = { Icon(Icons.Default.Agriculture, contentDescription = null) },
                    isError = farmNameTouched && flow.farmName.isBlank(),
                    supportingText = if (farmNameTouched && flow.farmName.isBlank()) {
                        { Text(if (isMarathi) "शेताचे नाव आवश्यक आहे" else "Farm name is required") }
                    } else null,
                    modifier = Modifier.fillMaxWidth().testTag("farm_name_input"),
                    singleLine = true
                )
            }
        }

        item {
            NumberedFormSection(number = 2, title = strings.plotAreaLabel) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = flow.totalArea,
                    onValueChange = { totalAreaTouched = true; viewModel.onTotalAreaChange(it) },
                    label = { Text(strings.plotAreaLabel + " *") },
                    placeholder = { Text("e.g. 7.5") },
                    isError = totalAreaTouched && flow.totalAreaInAcres <= 0.0,
                    supportingText = if (totalAreaTouched && flow.totalAreaInAcres <= 0.0) {
                        { Text(if (isMarathi) "क्षेत्र शून्यापेक्षा जास्त असावे" else "Area must be greater than zero") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("farm_total_area_input"),
                    singleLine = true
                )

                // Area Unit Selector
                var unitExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = !unitExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = flow.areaUnit.labelEn,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.areaUnitLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = unitExpanded,
                        onDismissRequest = { unitExpanded = false }
                    ) {
                        AreaUnit.values().forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(unit.labelEn) },
                                onClick = {
                                    viewModel.onAreaUnitChange(unit)
                                    unitExpanded = false
                                }
                            )
                        }
                    }
                }
            }
            }
        }

        item {
            // Management Type
            NumberedFormSection(number = 3, title = strings.managementTypeLabel) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = flow.managementType == FarmManagementType.OWNER_MANAGED,
                        onClick = { viewModel.onManagementTypeChange(FarmManagementType.OWNER_MANAGED) },
                        label = { Text(strings.ownerManaged) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = flow.managementType == FarmManagementType.PARTNER_MANAGED,
                        onClick = { viewModel.onManagementTypeChange(FarmManagementType.PARTNER_MANAGED) },
                        label = { Text(strings.partnerManaged) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            NumberedFormSection(number = 4, title = strings.locationLabel) {
                OutlinedTextField(
                    value = flow.location,
                    onValueChange = { viewModel.onLocationChange(it) },
                    label = { Text(strings.locationLabel) },
                    placeholder = { Text("Village / Gat Number e.g. Baramati 142/2") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth().testTag("farm_location_input"),
                    singleLine = true
                )
            }
        }

        item {
            NumberedFormSection(number = 5, title = strings.notesLabel) {
                OutlinedTextField(
                    value = flow.notes,
                    onValueChange = { viewModel.onNotesChange(it) },
                    label = { Text(strings.notesLabel) },
                    placeholder = { Text("Soil details, water source, access road, etc.") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.skipPlotsManageAsWhole,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "No sub-plots needed; plan crops directly on whole farm area.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = flow.manageAsWholeWithoutPlots,
                        onCheckedChange = { viewModel.onToggleManageAsWhole(it) }
                    )
                }
            }
        }
    }
}

// --- Step 2 View: Plot Setup ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlotSetupStepView(
    flow: CreateFarmFlowState,
    strings: AppStrings,
    viewModel: FarmCropViewModel,
    isMarathi: Boolean = false
) {
    var plotNameTouched by remember { mutableStateOf(false) }
    var plotAreaTouched by remember { mutableStateOf(false) }
    val currentPlotArea = flow.currentPlotArea.toDoubleOrNull()
    val plotAreaValid = currentPlotArea != null && currentPlotArea > 0.0 &&
        flow.totalPlotsAreaInAcres + flow.currentPlotUnit.toAcres(currentPlotArea) <= flow.totalAreaInAcres
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Farm Area Budget Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Farm Total Area:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${String.format("%.2f", flow.totalAreaInAcres)} acres (${flow.totalArea} ${flow.areaUnit.labelEn})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.configuredPlotArea + ":", style = MaterialTheme.typography.bodyMedium)
                        Text("${String.format("%.2f", flow.totalPlotsAreaInAcres)} acres", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.remainingFarmArea + ":", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${String.format("%.2f", flow.remainingUnallocatedAcres)} acres",
                            fontWeight = FontWeight.Bold,
                            color = if (flow.remainingUnallocatedAcres < 0.001) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        item {
            flow.plotSetupError?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        item {
            // Add New Plot Card
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "उप-प्लॉट जोडा" else "Add a sub-plot",
                description = if (isMarathi && flow.remainingUnallocatedAcres > 0.0) {
                    "${String.format("%.2f", flow.remainingUnallocatedAcres)} एकर क्षेत्र शिल्लक आहे"
                } else if (isMarathi) {
                    "हे शेत एकाच घटकाप्रमाणे व्यवस्थापित करू शकता"
                } else if (flow.remainingUnallocatedAcres > 0.0) {
                    "${String.format("%.2f", flow.remainingUnallocatedAcres)} acres remain unassigned"
                } else {
                    "You can manage this farm as one unit instead"
                }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {

                    OutlinedTextField(
                        value = flow.currentPlotName,
                        onValueChange = { plotNameTouched = true; viewModel.onCurrentPlotNameChange(it) },
                        label = { Text(strings.plotNameLabel) },
                        placeholder = { Text("e.g. North Plot / Plot 1") },
                        isError = plotNameTouched && flow.currentPlotName.isBlank(),
                        supportingText = if (plotNameTouched && flow.currentPlotName.isBlank()) {
                            { Text(if (isMarathi) "प्लॉटचे नाव आवश्यक आहे" else "Plot name is required") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plot_name_input"),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = flow.currentPlotArea,
                            onValueChange = { plotAreaTouched = true; viewModel.onCurrentPlotAreaChange(it) },
                            label = { Text(strings.plotAreaLabel) },
                            placeholder = { Text("e.g. 3.5") },
                            isError = plotAreaTouched && !plotAreaValid,
                            supportingText = if (plotAreaTouched && !plotAreaValid) {
                                { Text(if (isMarathi) "उर्वरित शेत क्षेत्रातील वैध क्षेत्र भरा" else "Enter a valid area within the remaining farm area") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("plot_area_input"),
                            singleLine = true
                        )

                        var unitMenu by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = unitMenu,
                            onExpandedChange = { unitMenu = !unitMenu },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = flow.currentPlotUnit.labelEn,
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenu) },
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = unitMenu, onDismissRequest = { unitMenu = false }) {
                                AreaUnit.values().forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text(u.labelEn) },
                                        onClick = {
                                            viewModel.onCurrentPlotUnitChange(u)
                                            unitMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = flow.currentPlotNotes,
                        onValueChange = { viewModel.onCurrentPlotNotesChange(it) },
                        label = { Text(strings.notesLabel) },
                        placeholder = { Text("Soil quality, drip installed, etc.") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = { viewModel.addPlotDraft() },
                        enabled = flow.currentPlotName.isNotBlank() && plotAreaValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_plot_draft_button"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addPlotButton)
                    }
                }
            }
        }

        // List of Added Plots
        item {
            Text(
                "Configured Plots (${flow.plots.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (flow.plots.isEmpty()) {
            item {
                Text(
                    "No plots added yet. You can add plots or click Next to manage the farm as a single unit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            itemsIndexed(flow.plots) { index, plot ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(plot.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${plot.area} ${plot.unit.labelEn} (${String.format("%.2f", plot.areaInAcres)} acres)",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (plot.notes.isNotBlank()) {
                                Text(plot.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { viewModel.removePlotDraft(index) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Plot", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

// --- Step 3 View: Crop Planning (Single & Intercrop) ---
@Composable
fun CropPlanningStepView(
    flow: CreateFarmFlowState,
    strings: AppStrings,
    viewModel: FarmCropViewModel,
    language: AppLanguage
) {
    val context = LocalContext.current
    val isMarathi = language == AppLanguage.MARATHI
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            flow.cropPlanningError?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // Session General Info Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Cropping Cycle Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = flow.sessionName,
                        onValueChange = { viewModel.onSessionNameChange(it) },
                        label = { Text(strings.sessionNameLabel) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SessionSeason.values().forEach { season ->
                            FilterChip(
                                selected = flow.season == season,
                                onClick = { viewModel.onSeasonChange(season) },
                                label = { Text(if (isMarathi) season.labelMr else season.labelEn) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Sowing Date Picker
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val cal = Calendar.getInstance().apply { timeInMillis = flow.sowingDateMillis }
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val selectedCal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                                        viewModel.onSowingDateChange(selectedCal.timeInMillis)
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.sowingDateLabel + ":", fontWeight = FontWeight.SemiBold)
                        }
                        Text(dateFormat.format(Date(flow.sowingDateMillis)), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    // Cropping Mode: Single vs Intercrop
                    Text(strings.cropModeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = flow.cropMode == CropMode.SINGLE,
                            onClick = { viewModel.onCropModeChange(CropMode.SINGLE) },
                            label = { Text(strings.singleCropMode) },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = flow.cropMode == CropMode.INTERCROP,
                            onClick = { viewModel.onCropModeChange(CropMode.INTERCROP) },
                            label = { Text(strings.intercropMode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // --- SINGLE CROP CONFIGURATION ---
        if (flow.cropMode == CropMode.SINGLE) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Select Crop", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        // Quick crop selector chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StandardCropCatalog.crops) { crop ->
                                FilterChip(
                                    selected = flow.singleCrop.cropId == crop.id,
                                    onClick = { viewModel.onSelectSingleCrop(crop) },
                                    label = { Text(if (isMarathi) crop.nameMr else crop.nameEn) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = flow.singleCrop.variety,
                            onValueChange = { viewModel.onSingleCropVarietyChange(it) },
                            label = { Text(strings.cropVarietyLabel) },
                            placeholder = { Text("e.g. JS 335 / Phule 265") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = flow.singleCrop.allocatedArea,
                            onValueChange = { viewModel.onSingleCropAreaChange(it) },
                            label = { Text(strings.cropAreaLabel + " (${flow.areaUnit.labelEn}) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Harvest Date preview
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(strings.expectedHarvestLabel, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        dateFormat.format(Date(flow.singleCrop.expectedHarvestDateMillis)),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text("${flow.singleCrop.expectedDurationDays} days duration", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        } else {
            // --- INTERCROP CONFIGURATION (Section E Requirements) ---
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Intercropping Allocation (आंतरपीक)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // Intercrop Ratio Field e.g. 6:1
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = flow.intercropRatio,
                                onValueChange = { viewModel.onIntercropRatioChange(it) },
                                label = { Text(strings.intercropRatioLabel) },
                                placeholder = { Text("e.g. 6:1") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            Button(
                                onClick = { viewModel.recalculateIntercropAllocation() },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(strings.recalculateSuggested, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Crop 1 (Main Crop)
                        Text(strings.mainCropLabel + ":", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StandardCropCatalog.crops) { crop ->
                                FilterChip(
                                    selected = flow.intercropMain.cropId == crop.id,
                                    onClick = { viewModel.onSelectMainCrop(crop) },
                                    label = { Text(if (isMarathi) crop.nameMr else crop.nameEn) }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = flow.intercropMain.allocatedArea,
                                onValueChange = { viewModel.onMainCropAreaChange(it) },
                                label = { Text("Main Area (${flow.areaUnit.labelEn})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = flow.intercropMain.variety,
                                onValueChange = { /* editable */ },
                                label = { Text("Variety") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Text(
                            "Expected Harvest: ${dateFormat.format(Date(flow.intercropMain.expectedHarvestDateMillis))} (${flow.intercropMain.expectedDurationDays}d)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        // Crop 2 (Companion/Intercrop Crop)
                        Text(strings.intercropLabel + ":", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(StandardCropCatalog.crops) { crop ->
                                FilterChip(
                                    selected = flow.intercropCompanion.cropId == crop.id,
                                    onClick = { viewModel.onSelectCompanionCrop(crop) },
                                    label = { Text(if (isMarathi) crop.nameMr else crop.nameEn) }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = flow.intercropCompanion.allocatedArea,
                                onValueChange = { viewModel.onCompanionCropAreaChange(it) },
                                label = { Text("Companion Area (${flow.areaUnit.labelEn})") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = flow.intercropCompanion.variety,
                                onValueChange = { /* editable */ },
                                label = { Text("Variety") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Text(
                            "Expected Harvest: ${dateFormat.format(Date(flow.intercropCompanion.expectedHarvestDateMillis))} (${flow.intercropCompanion.expectedDurationDays}d)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

// --- Step 4 View: Review Step ---
@Composable
fun ReviewStepView(
    flow: CreateFarmFlowState,
    strings: AppStrings,
    isMarathi: Boolean
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Ready to Create Farm in Cloud", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("Review your farm, plots and planned cropping cycle before saving.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Farm Overview
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Farm Information", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ReviewRow("Farm Name", flow.farmName)
                    ReviewRow("Total Land Area", "${flow.totalArea} ${flow.areaUnit.labelEn} (${String.format("%.2f", flow.totalAreaInAcres)} acres)")
                    ReviewRow("Management", if (flow.managementType == FarmManagementType.OWNER_MANAGED) strings.ownerManaged else strings.partnerManaged)
                    if (flow.location.isNotBlank()) ReviewRow("Location", flow.location)
                    if (flow.notes.isNotBlank()) ReviewRow("Notes", flow.notes)
                }
            }
        }

        // Plots Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Plots Setup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (flow.plots.isEmpty()) {
                        Text("Managed as single whole farm (No sub-plots).", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        flow.plots.forEach { plot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("• ${plot.name}", fontWeight = FontWeight.SemiBold)
                                Text("${plot.area} ${plot.unit.labelEn} (${String.format("%.2f", plot.areaInAcres)} ac)")
                            }
                        }
                    }
                }
            }
        }

        // Cropping Cycle Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Crop Planning Session", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    ReviewRow("Session", flow.sessionName)
                    ReviewRow("Season", flow.season.name)
                    ReviewRow("Cropping Mode", if (flow.cropMode == CropMode.SINGLE) "Single Crop" else "Intercrop (Ratio: ${flow.intercropRatio})")

                    if (flow.cropMode == CropMode.SINGLE) {
                        ReviewRow("Crop", "${flow.singleCrop.cropName} (${flow.singleCrop.variety})")
                        ReviewRow("Allocated Area", "${flow.singleCrop.allocatedArea} ${flow.singleCrop.unit.labelEn}")
                    } else {
                        ReviewRow("Main Crop", "${flow.intercropMain.cropName} (${flow.intercropMain.variety}) - ${flow.intercropMain.allocatedArea} ${flow.intercropMain.unit.labelEn}")
                        ReviewRow("Companion Crop", "${flow.intercropCompanion.cropName} (${flow.intercropCompanion.variety}) - ${flow.intercropCompanion.allocatedArea} ${flow.intercropCompanion.unit.labelEn}")
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

// -------------------------------------------------------------
// 2. FARMS LIST VIEW
// -------------------------------------------------------------

@Composable
fun FarmsListView(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onEditClick: (Farm) -> Unit = {},
    onArchiveClick: (Farm) -> Unit,
    onNavigateToBatai: ((String) -> Unit)? = null
) {
    if (state.farms.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Agriculture,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                )
                Text(
                    state.strings.noFarmsYet,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Set up your farm land, register plots, and plan single or intercrop sessions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = { viewModel.startCreateFarmFlow() },
                    modifier = Modifier.testTag("add_first_farm_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(state.strings.addFirstFarm)
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.farms) { farm ->
                val isSelected = farm.id == state.selectedFarmId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.selectFarm(farm.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
                    ),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Landscape, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(farm.farmName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (farm.location.isNotBlank()) {
                                        Text(farm.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Row {
                                IconButton(onClick = { onEditClick(farm) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Farm", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onArchiveClick(farm) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Farm", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Area", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${farm.totalArea} ${farm.areaUnit}", fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Plots", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${farm.plotCount} plots", fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Management", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (farm.managementType == FarmManagementType.OWNER_MANAGED.name) "Owner" else "Partner/Batai",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            if (onNavigateToBatai != null) {
                                TextButton(
                                    onClick = { onNavigateToBatai(farm.id) }
                                ) {
                                    Text(if (state.language == AppLanguage.MARATHI) "बटाई करार ➔" else "Batai Agreement ➔")
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            TextButton(
                                onClick = {
                                    viewModel.selectFarm(farm.id)
                                    viewModel.selectTab(FarmViewTab.PLOTS)
                                }
                            ) {
                                Text("View Plots →")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(
                                onClick = {
                                    viewModel.selectFarm(farm.id)
                                    viewModel.selectTab(FarmViewTab.SESSIONS)
                                }
                            ) {
                                Text("Crop Sessions →")
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 3. PLOTS LIST VIEW
// -------------------------------------------------------------

@Composable
fun PlotsListView(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onEditClick: (Plot) -> Unit = {},
    onArchiveClick: (Plot) -> Unit
) {
    val selectedFarm = state.selectedFarm

    if (selectedFarm == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Please select or create a farm first.")
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "Farm: ${selectedFarm.farmName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Total Area: ${selectedFarm.totalArea} ${selectedFarm.areaUnit} | Sub-Plots: ${state.plots.size}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (state.plots.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("No sub-plots created for this farm.", fontWeight = FontWeight.SemiBold)
                            Text("This farm can be managed as a whole unit or sub-plots can be added.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else {
                items(state.plots) { plot ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(plot.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text("${plot.area} ${plot.unit} (${String.format("%.2f", plot.areaInAcres)} acres)", style = MaterialTheme.typography.bodyMedium)
                                if (plot.notes.isNotBlank()) {
                                    Text(plot.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditClick(plot) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Plot", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onArchiveClick(plot) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Plot", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// 4. SESSIONS & CROPS LIST VIEW
// -------------------------------------------------------------

@Composable
fun SessionsListView(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onEditCropClick: (SessionCrop) -> Unit = {},
    onDeleteCropClick: (SessionCrop) -> Unit = {}
) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

    if (state.sessions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Eco, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Text("No crop planning sessions yet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                Text("Plan single-crop or intercrop sessions with separate crop allocations.", style = MaterialTheme.typography.bodySmall)
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(state.sessions) { session ->
                val sessionCrops = state.allSessionCrops.filter { it.sessionId == session.id }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(session.sessionName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(session.season, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("•", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        if (session.cropMode == CropMode.SINGLE.name) "Single Crop" else "Intercrop (${session.intercropRatio ?: ""})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.archiveSession(session.id) }) {
                                Icon(Icons.Default.Archive, contentDescription = "Archive Session", tint = MaterialTheme.colorScheme.outline)
                            }
                        }

                        HorizontalDivider()

                        Text("Crops in this Session (${sessionCrops.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                        sessionCrops.forEach { crop ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(crop.cropName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        if (crop.variety.isNotBlank()) {
                                            Text("Variety: ${crop.variety}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text("Sown: ${dateFormat.format(Date(crop.sowingDateMillis))}", style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${crop.allocatedArea} ${crop.unit}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                            Text(
                                                "Harvest: ${dateFormat.format(Date(crop.expectedHarvestDateMillis))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(crop.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                        }
                                        IconButton(onClick = { onEditCropClick(crop) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Crop", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { onDeleteCropClick(crop) }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Crop", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// FEEDBACK BANNER COMPONENT
// -------------------------------------------------------------

@Composable
fun FeedbackBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isError) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
            }
        }
    }
}
