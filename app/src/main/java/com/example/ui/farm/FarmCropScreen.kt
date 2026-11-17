package com.example.ui.farm

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.farm.AreaUnit
import com.example.data.model.farm.CropMode
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmManagementType
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.farm.SessionSeason
import com.example.data.model.farm.StandardCrop
import com.example.data.model.farm.StandardCropCatalog
import com.example.ui.components.BadgeStatus
import com.example.ui.components.ConfirmationDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FilterChips
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.HeroMetricItem
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.Krushi100
import com.example.ui.theme.Krushi700
import com.example.ui.theme.Krushi800
import com.example.ui.theme.EmeraldTrackDark
import com.example.ui.theme.PastelAmberIconDark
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

    val isMarathi = state.language == AppLanguage.MARATHI
    var farmToArchive by remember { mutableStateOf<Farm?>(null) }
    var plotToArchive by remember { mutableStateOf<Plot?>(null) }
    var farmToEdit by remember { mutableStateOf<Farm?>(null) }
    var plotToEdit by remember { mutableStateOf<Plot?>(null) }
    var cropToEdit by remember { mutableStateOf<SessionCrop?>(null) }
    var farmDetailTarget by remember { mutableStateOf<Farm?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            FarmScreenTopBar(
                title = if (isMarathi) "शेती व पीक नियोजन" else "Farm & Crop Management",
                currentTab = state.currentTab,
                onBackClick = onBackClick,
                onAddFarmClick = { viewModel.startCreateFarmFlow() }
            )
        },
        floatingActionButton = {
            if (state.currentTab == FarmViewTab.FARMS && state.farms.isNotEmpty()) {
                KrushiFloatingActionButton(
                    onClick = { viewModel.startCreateFarmFlow() },
                    text = if (isMarathi) "नवीन शेत" else "Add Farm"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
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
                            onOpenDetails = { farmDetailTarget = it },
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

    // Farm Details Modal (Section 4.2: Farm detail view)
    farmDetailTarget?.let { farm ->
        val farmSessions = state.sessions.filter { it.farmId == farm.id }
        val farmCrops = state.allSessionCrops.filter { it.farmId == farm.id && !it.isArchived }
        Dialog(
            onDismissRequest = { farmDetailTarget = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 600.dp)
                    .clip(RoundedCornerShape(24.dp)),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = farm.farmName,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (farm.location.isNotBlank()) {
                                Text(
                                    text = "📍 ${farm.location}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { farmDetailTarget = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    // Total Acreage KPI & Active Crop Summary
                    HeroKpiCard(
                        title = if (isMarathi) "एकूण शेत क्षेत्रफळ" else "Total Farm Acreage",
                        primaryValue = "${farm.totalArea} ${farm.areaUnit}",
                        subtitle = if (farm.managementType == FarmManagementType.OWNER_MANAGED.name) {
                            if (isMarathi) "स्वतःचे व्यवस्थापन (Owner Managed)" else "Owner Managed Farm"
                        } else {
                            if (isMarathi) "बटाई भागीदारी (Partner Managed)" else "Batai Partner Managed"
                        },
                        badgeText = if (farmCrops.isNotEmpty()) "${farmCrops.size} Crops" else "Active",
                        metrics = listOf(
                            HeroMetricItem(
                                icon = Icons.Default.Landscape,
                                value = "${farm.plotCount}",
                                label = if (isMarathi) "प्लॉट्स" else "Sub-Plots"
                            ),
                            HeroMetricItem(
                                icon = Icons.Default.Eco,
                                value = "${farmCrops.size}",
                                label = if (isMarathi) "सक्रिय पिके" else "Active Crops"
                            ),
                            HeroMetricItem(
                                icon = Icons.Default.CalendarToday,
                                value = "${farmSessions.size}",
                                label = if (isMarathi) "हंगाम" else "Sessions"
                            )
                        )
                    )

                    // Active Crop & Partner Summary Card
                    StandardTonalCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isMarathi) "सक्रिय पिके आणि माहिती" else "Active Crops & Farm Details",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (farmCrops.isEmpty()) {
                                Text(
                                    text = if (isMarathi) "अद्याप कोणतेही पीक जोडलेले नाही" else "No active crops configured for this farm yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                farmCrops.forEach { c ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🌱 ${c.cropName} ${if (c.variety.isNotBlank()) "(${c.variety})" else ""}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        StatusBadge(
                                            text = "${c.allocatedArea} ${c.unit}",
                                            status = BadgeStatus.SUCCESS
                                        )
                                    }
                                }
                            }
                            if (farm.notes.isNotBlank()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                Text(
                                    text = farm.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Quick Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryButton(
                            text = if (isMarathi) "शेत बदला" else "Edit Farm",
                            icon = Icons.Default.Edit,
                            onClick = {
                                val target = farm
                                farmDetailTarget = null
                                farmToEdit = target
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryButton(
                            text = if (isMarathi) "पीक हंगाम पहा" else "Crop Sessions",
                            icon = Icons.Default.Eco,
                            onClick = {
                                val targetId = farm.id
                                farmDetailTarget = null
                                viewModel.selectFarm(targetId)
                                viewModel.selectTab(FarmViewTab.SESSIONS)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // Confirmation Dialog for Archiving Farm
    farmToArchive?.let { farm ->
        ConfirmationDialog(
            title = state.strings.archiveFarmConfirm,
            message = state.strings.archiveFarmWarning,
            confirmText = if (isMarathi) "दप्तरी जमा करा" else "Archive",
            dismissText = state.strings.backButton,
            isDestructive = true,
            icon = Icons.Default.Archive,
            onConfirm = {
                viewModel.archiveFarm(farm.id)
                farmToArchive = null
            },
            onDismiss = { farmToArchive = null }
        )
    }

    // Confirmation Dialog for Archiving Plot
    plotToArchive?.let { plot ->
        ConfirmationDialog(
            title = state.strings.archivePlotConfirm,
            message = "Are you sure you want to archive plot '${plot.name}'? Existing crop sessions will remain intact.",
            confirmText = if (isMarathi) "दप्तरी जमा करा" else "Archive",
            dismissText = state.strings.backButton,
            isDestructive = true,
            icon = Icons.Default.Archive,
            onConfirm = {
                viewModel.archivePlot(plot.farmId, plot.id)
                plotToArchive = null
            },
            onDismiss = { plotToArchive = null }
        )
    }

    // Edit Farm Dialog with Numbered Form Sections
    farmToEdit?.let { farm ->
        var editName by remember(farm.id) { mutableStateOf(farm.farmName) }
        var editArea by remember(farm.id) { mutableStateOf(farm.totalArea.toString()) }
        var editLocation by remember(farm.id) { mutableStateOf(farm.location) }
        var editNotes by remember(farm.id) { mutableStateOf(farm.notes) }
        AlertDialog(
            onDismissRequest = { farmToEdit = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.background,
            title = {
                Text(
                    text = if (isMarathi) "शेत संपादित करा" else "Edit Farm",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberedFormSection(
                        number = 1,
                        title = if (isMarathi) "शेत माहिती" else "Farm Information"
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Farm Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editLocation,
                            onValueChange = { editLocation = it },
                            label = { Text("Location / Gat No.") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    NumberedFormSection(
                        number = 2,
                        title = if (isMarathi) "जमीन तपशील" else "Land Details"
                    ) {
                        OutlinedTextField(
                            value = editArea,
                            onValueChange = { editArea = it },
                            label = { Text("Total Area (${farm.areaUnit})") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editNotes,
                            onValueChange = { editNotes = it },
                            label = { Text("Notes") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val areaVal = editArea.toDoubleOrNull() ?: farm.totalArea
                        if (editName.isNotBlank() && areaVal > 0) {
                            viewModel.updateFarmDetails(
                                farm.copy(
                                    farmName = editName.trim(),
                                    totalArea = areaVal,
                                    location = editLocation.trim(),
                                    notes = editNotes.trim()
                                )
                            )
                            farmToEdit = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isMarathi) "जतन करा" else "Save")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { farmToEdit = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(state.strings.backButton)
                }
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
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.background,
            title = {
                Text(
                    text = if (isMarathi) "प्लॉट संपादित करा" else "Edit Plot",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                NumberedFormSection(
                    number = 1,
                    title = if (isMarathi) "प्लॉट माहिती" else "Plot Information"
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Plot Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editArea,
                        onValueChange = { editArea = it },
                        label = { Text("Plot Area (${plot.unit})") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editNotes,
                        onValueChange = { editNotes = it },
                        label = { Text("Notes") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val areaVal = editArea.toDoubleOrNull() ?: plot.area
                        if (editName.isNotBlank() && areaVal > 0) {
                            viewModel.updatePlotDetails(
                                plot.copy(
                                    name = editName.trim(),
                                    area = areaVal,
                                    notes = editNotes.trim()
                                )
                            )
                            plotToEdit = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isMarathi) "जतन करा" else "Save")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { plotToEdit = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(state.strings.backButton)
                }
            }
        )
    }

    // Edit Crop Dialog with Numbered Form Sections
    cropToEdit?.let { crop ->
        var editName by remember(crop.id) { mutableStateOf(crop.cropName) }
        var editVariety by remember(crop.id) { mutableStateOf(crop.variety) }
        var editArea by remember(crop.id) { mutableStateOf(crop.allocatedArea.toString()) }
        AlertDialog(
            onDismissRequest = { cropToEdit = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.background,
            title = {
                Text(
                    text = if (isMarathi) "पीक संपादित करा" else "Edit Crop",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    NumberedFormSection(
                        number = 1,
                        title = if (isMarathi) "पीक माहिती" else "Crop Information"
                    ) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Crop Name") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editVariety,
                            onValueChange = { editVariety = it },
                            label = { Text("Variety") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    NumberedFormSection(
                        number = 2,
                        title = if (isMarathi) "लागवड क्षेत्र" else "Cultivation Area"
                    ) {
                        OutlinedTextField(
                            value = editArea,
                            onValueChange = { editArea = it },
                            label = { Text("Allocated Area (${crop.unit})") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val areaVal = editArea.toDoubleOrNull() ?: crop.allocatedArea
                        if (editName.isNotBlank() && areaVal > 0) {
                            viewModel.updateCropDetails(
                                crop.copy(
                                    cropName = editName.trim(),
                                    variety = editVariety.trim(),
                                    allocatedArea = areaVal
                                )
                            )
                            cropToEdit = null
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isMarathi) "जतन करा" else "Save")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { cropToEdit = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(state.strings.backButton)
                }
            }
        )
    }
}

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
                    shape = RoundedCornerShape(12.dp),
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
        FarmViewTab.SESSIONS to (if (language == AppLanguage.MARATHI) "पीक हंगाम ($sessionsCount)" else "Crops & Sessions ($sessionsCount)")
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
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (currentTab == tab) FontWeight.Bold else FontWeight.Medium,
                        color = if (currentTab == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }
    }
}

// ============================================================================
// 1. CREATE FARM & CROP WIZARD (Centered 600dp Numbered Form Cards)
// ============================================================================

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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            StepIndicator(
                currentStep = flow.currentStep,
                manageAsWhole = flow.manageAsWholeWithoutPlots,
                isMarathi = isMarathi
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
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

        // Bottom Footer Bar with preserved test tags
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("wizard_back_button")
                ) {
                    Text(strings.backButton, fontWeight = FontWeight.SemiBold)
                }
            } else {
                OutlinedButton(
                    onClick = { viewModel.cancelCreateFarmFlow() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(if (isMarathi) "रद्द करा" else "Cancel", fontWeight = FontWeight.SemiBold)
                }
            }

            when (flow.currentStep) {
                CreateFarmStep.FARM_INFO -> {
                    Button(
                        onClick = { viewModel.validateAndProceedToPlots() },
                        enabled = flow.farmName.isNotBlank() && flow.totalAreaInAcres > 0.0,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("proceed_to_plots_button")
                    ) {
                        Text(
                            text = if (flow.manageAsWholeWithoutPlots) "Next: Crop Plan" else strings.nextButton,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                CreateFarmStep.PLOT_SETUP -> {
                    Button(
                        onClick = { viewModel.proceedToCropPlanning() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("proceed_to_crops_button")
                    ) {
                        Text(strings.nextButton, fontWeight = FontWeight.Bold)
                    }
                }
                CreateFarmStep.CROP_PLANNING -> {
                    Button(
                        onClick = { viewModel.proceedToReview() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("proceed_to_review_button")
                    ) {
                        Text("Review Farm", fontWeight = FontWeight.Bold)
                    }
                }
                CreateFarmStep.REVIEW -> {
                    Button(
                        onClick = { viewModel.submitCreateFarm() },
                        enabled = !flow.isSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("submit_farm_button"),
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
                        Text(
                            text = if (isMarathi) "मेघामध्ये जतन करा (Cloud Save)" else "Save Farm to Cloud",
                            fontWeight = FontWeight.Bold
                        )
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
            CreateFarmStep.FARM_INFO to (if (isMarathi) "०१. शेत माहिती" else "01. Farm Info"),
            CreateFarmStep.CROP_PLANNING to (if (isMarathi) "०२. पीक नियोजन" else "02. Crop Plan"),
            CreateFarmStep.REVIEW to (if (isMarathi) "०३. तपासणी" else "03. Review")
        )
    } else {
        listOf(
            CreateFarmStep.FARM_INFO to (if (isMarathi) "०१. शेत माहिती" else "01. Farm Info"),
            CreateFarmStep.PLOT_SETUP to (if (isMarathi) "०२. प्लॉट्स" else "02. Plots"),
            CreateFarmStep.CROP_PLANNING to (if (isMarathi) "०३. पीक नियोजन" else "03. Crops"),
            CreateFarmStep.REVIEW to (if (isMarathi) "०४. तपासणी" else "04. Review")
        )
    }

    StandardTonalCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            steps.forEachIndexed { index, (step, label) ->
                val isActive = currentStep == step
                val isDone = currentStep.ordinal > step.ordinal
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    isDone -> MaterialTheme.colorScheme.primary
                                    isActive -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

// ============================================================================
// STEP 1: Add / Edit Farm Form (Sections 01, 02, 03)
// ============================================================================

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            flow.farmInfoError?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // 01 — Farm Information
        item {
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "शेत माहिती (Farm Information)" else "Farm Information",
                description = if (isMarathi) "शेताचे नाव आणि गाव / गट क्रमांक" else "Enter your farm name and village or Gat number"
            ) {
                OutlinedTextField(
                    value = flow.farmName,
                    onValueChange = { farmNameTouched = true; viewModel.onFarmNameChange(it) },
                    label = { Text(strings.farmNameLabel + " *") },
                    placeholder = { Text(strings.farmNameHint) },
                    leadingIcon = { Icon(Icons.Default.Agriculture, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    isError = farmNameTouched && flow.farmName.isBlank(),
                    supportingText = if (farmNameTouched && flow.farmName.isBlank()) {
                        { Text(if (isMarathi) "शेताचे नाव आवश्यक आहे" else "Farm name is required") }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("farm_name_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                OutlinedTextField(
                    value = flow.location,
                    onValueChange = { viewModel.onLocationChange(it) },
                    label = { Text(strings.locationLabel) },
                    placeholder = { Text("Village / Gat Number e.g. Baramati 142/2") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("farm_location_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        }

        // 02 — Land Details
        item {
            NumberedFormSection(
                number = 2,
                title = if (isMarathi) "जमीन तपशील (Land Details)" else "Land Details",
                description = if (isMarathi) "शेताचे एकूण क्षेत्रफळ आणि एकक निवडा" else "Specify total land area and measurement unit"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                            .weight(1.4f)
                            .testTag("farm_total_area_input"),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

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
                            shape = RoundedCornerShape(12.dp),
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

        // 03 — Farm Configuration
        item {
            NumberedFormSection(
                number = 3,
                title = if (isMarathi) "शेत व्यवस्थापन स्वरूप (Farm Configuration)" else "Farm Configuration",
                description = if (isMarathi) "मालकी प्रकार, उप-प्लॉट पर्याय आणि इतर नोंदी" else "Ownership mode, sub-plot configuration & field notes"
            ) {
                Text(
                    text = strings.managementTypeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                text = if (isMarathi) "उप-प्लॉट न पाडता संपूर्ण शेतावर थेट पीक नियोजन करा" else "Manage crops directly across the whole farm without sub-plots",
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

                OutlinedTextField(
                    value = flow.notes,
                    onValueChange = { viewModel.onNotesChange(it) },
                    label = { Text(strings.notesLabel) },
                    placeholder = { Text("Soil details, water source, access road, etc.") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )
            }
        }
    }
}

// ============================================================================
// STEP 2: Plot Setup
// ============================================================================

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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StandardTonalCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.configuredPlotArea + ":", style = MaterialTheme.typography.bodyMedium)
                        Text("${String.format("%.2f", flow.totalPlotsAreaInAcres)} acres", fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.remainingFarmArea + ":", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${String.format("%.2f", flow.remainingUnallocatedAcres)} acres",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            flow.plotSetupError?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp)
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
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "उप-प्लॉट जोडा" else "Add Sub-Plot",
                description = if (flow.remainingUnallocatedAcres > 0.0) {
                    "${String.format("%.2f", flow.remainingUnallocatedAcres)} acres remain unassigned"
                } else {
                    "All farm area allocated"
                }
            ) {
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
                    shape = RoundedCornerShape(12.dp),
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
                        shape = RoundedCornerShape(12.dp),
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
                            shape = RoundedCornerShape(12.dp),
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
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Button(
                    onClick = { viewModel.addPlotDraft() },
                    enabled = flow.currentPlotName.isNotBlank() && plotAreaValid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_plot_draft_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.addPlotButton, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            SectionHeader(
                title = "Configured Plots (${flow.plots.size})"
            )
        }

        if (flow.plots.isEmpty()) {
            item {
                StandardTonalCard {
                    Text(
                        "No plots added yet. You can add plots or click Next to manage the farm as a single unit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(flow.plots) { index, plot ->
                StandardTonalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(plot.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${plot.area} ${plot.unit.labelEn} (${String.format("%.2f", plot.areaInAcres)} acres)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

// ============================================================================
// STEP 3: Crop Management & Intercropping (Section 4.3: 2-Column Crop Grid + Numbered Forms)
// ============================================================================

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            flow.cropPlanningError?.let { err ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // 01 — Crop Session & Season Information
        item {
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "पीक हंगाम माहिती (Crop Information)" else "Crop & Season Information",
                description = if (isMarathi) "हंगामाचे नाव, खरीप/रब्बी निवड आणि लागवड पद्धत" else "Select season, sowing date, and single vs intercrop mode"
            ) {
                OutlinedTextField(
                    value = flow.sessionName,
                    onValueChange = { viewModel.onSessionNameChange(it) },
                    label = { Text(strings.sessionNameLabel) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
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
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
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
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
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
                }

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

        // --- SINGLE CROP CONFIGURATION ---
        if (flow.cropMode == CropMode.SINGLE) {
            item {
                NumberedFormSection(
                    number = 2,
                    title = if (isMarathi) "पीक निवड आणि लागवड तपशील (Cultivation Details)" else "Crop Selection & Cultivation Details",
                    description = if (isMarathi) "२-स्तंभ ग्रीडमधून पीक निवडा आणि क्षेत्रफळ टाका" else "Select a crop from the 2-column grid and enter variety & area"
                ) {
                    // 2-Column Crop Selection Grid (Section 4.3)
                    CropTwoColumnSelectorGrid(
                        crops = StandardCropCatalog.crops,
                        selectedCropId = flow.singleCrop.cropId,
                        isMarathi = isMarathi,
                        onSelectCrop = { viewModel.onSelectSingleCrop(it) }
                    )

                    OutlinedTextField(
                        value = flow.singleCrop.variety,
                        onValueChange = { viewModel.onSingleCropVarietyChange(it) },
                        label = { Text(strings.cropVarietyLabel) },
                        placeholder = { Text("e.g. JS 335 / Phule 265") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = flow.singleCrop.allocatedArea,
                        onValueChange = { viewModel.onSingleCropAreaChange(it) },
                        label = { Text(strings.cropAreaLabel + " (${flow.areaUnit.labelEn}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                }
            }

            item {
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "अतिरिक्त तपशील (Additional Details)" else "Additional Harvest Details",
                    description = if (isMarathi) "अपेक्षित काढणी दिनांक आणि कालावधी" else "Estimated crop duration and expected harvest window"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.expectedHarvestLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                dateFormat.format(Date(flow.singleCrop.expectedHarvestDateMillis)),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        StatusBadge(
                            text = "${flow.singleCrop.expectedDurationDays} days duration",
                            status = BadgeStatus.SUCCESS
                        )
                    }
                }
            }
        } else {
            // --- INTERCROPPING FORM (Section 4.3: 01 Main Crop, 02 Intercrop with Visual Ratio, 03 Cultivation Details) ---
            item {
                NumberedFormSection(
                    number = 1,
                    title = if (isMarathi) "मुख्य पीक (01 — Main Crop)" else "Main Crop",
                    description = if (isMarathi) "मुख्य पीक निवडा आणि त्याचे क्षेत्रफळ ठरवा" else "Select primary crop and allocated area"
                ) {
                    CropTwoColumnSelectorGrid(
                        crops = StandardCropCatalog.crops,
                        selectedCropId = flow.intercropMain.cropId,
                        isMarathi = isMarathi,
                        onSelectCrop = { viewModel.onSelectMainCrop(it) }
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = flow.intercropMain.allocatedArea,
                            onValueChange = { viewModel.onMainCropAreaChange(it) },
                            label = { Text("Main Area (${flow.areaUnit.labelEn})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = flow.intercropMain.variety,
                            onValueChange = {},
                            label = { Text("Variety") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }
                }
            }

            item {
                NumberedFormSection(
                    number = 2,
                    title = if (isMarathi) "आंतरपीक आणि गुणोत्तर (02 — Intercrop)" else "Intercrop & Ratio Split",
                    description = if (isMarathi) "आंतरपीक निवडा आणि पेरणी गुणोत्तर (उदा. 6:1) ठरवा" else "Configure companion crop and visual sowing ratio"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = flow.intercropRatio,
                            onValueChange = { viewModel.onIntercropRatioChange(it) },
                            label = { Text(strings.intercropRatioLabel) },
                            placeholder = { Text("e.g. 6:1") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Button(
                            onClick = { viewModel.recalculateIntercropAllocation() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text(strings.recalculateSuggested, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Visual Ratio Representation Bar
                    val parts = flow.intercropRatio.split(":").mapNotNull { it.trim().toFloatOrNull() }
                    val mainWeight = parts.getOrNull(0)?.coerceAtLeast(1f) ?: 6f
                    val compWeight = parts.getOrNull(1)?.coerceAtLeast(1f) ?: 1f
                    val totalWeight = mainWeight + compWeight
                    val mainPct = ((mainWeight / totalWeight) * 100).toInt()
                    val compPct = 100 - mainPct

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${flow.intercropMain.cropName.ifBlank { "Main Crop" }} ($mainPct%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${flow.intercropCompanion.cropName.ifBlank { "Intercrop" }} ($compPct%)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PastelAmberIconDark
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(EmeraldTrackDark)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(mainWeight)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(compWeight)
                                    .fillMaxHeight()
                                    .background(PastelAmberIconDark)
                            )
                        }
                    }

                    CropTwoColumnSelectorGrid(
                        crops = StandardCropCatalog.crops,
                        selectedCropId = flow.intercropCompanion.cropId,
                        isMarathi = isMarathi,
                        onSelectCrop = { viewModel.onSelectCompanionCrop(it) }
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = flow.intercropCompanion.allocatedArea,
                            onValueChange = { viewModel.onCompanionCropAreaChange(it) },
                            label = { Text("Companion Area (${flow.areaUnit.labelEn})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = flow.intercropCompanion.variety,
                            onValueChange = {},
                            label = { Text("Variety") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }
                }
            }

            item {
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "काढणी वेळापत्रक (03 — Cultivation Details)" else "Cultivation & Harvest Timeline",
                    description = if (isMarathi) "दोन्ही पिकांचा अपेक्षित काढणी दिनांक" else "Expected harvest schedule for main and companion crops"
                ) {
                    ReviewRow(
                        label = "${flow.intercropMain.cropName} Harvest",
                        value = "${dateFormat.format(Date(flow.intercropMain.expectedHarvestDateMillis))} (${flow.intercropMain.expectedDurationDays}d)"
                    )
                    ReviewRow(
                        label = "${flow.intercropCompanion.cropName} Harvest",
                        value = "${dateFormat.format(Date(flow.intercropCompanion.expectedHarvestDateMillis))} (${flow.intercropCompanion.expectedDurationDays}d)"
                    )
                }
            }
        }
    }
}

/**
 * Section 4.3: Two-column grid of crop cards with large tinted crop icon, crop name, and active selection border/tonal background.
 */
@Composable
private fun CropTwoColumnSelectorGrid(
    crops: List<StandardCrop>,
    selectedCropId: String,
    isMarathi: Boolean,
    onSelectCrop: (StandardCrop) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        crops.chunked(2).forEach { rowCrops ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowCrops.forEach { crop ->
                    val isSelected = selectedCropId == crop.id
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectCrop(crop) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier.size(36.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Default.Check else Icons.Default.Spa,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMarathi) crop.nameMr else crop.nameEn,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${crop.typicalDurationDays}d cycle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (rowCrops.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

// ============================================================================
// STEP 4: Review Step
// ============================================================================

@Composable
fun ReviewStepView(
    flow: CreateFarmFlowState,
    strings: AppStrings,
    isMarathi: Boolean
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            StandardTonalCard(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Ready to Create Farm in Cloud", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Text("Review your farm, plots and planned cropping cycle before saving.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item {
            NumberedFormSection(number = 1, title = "Farm Information") {
                ReviewRow("Farm Name", flow.farmName)
                ReviewRow("Total Land Area", "${flow.totalArea} ${flow.areaUnit.labelEn} (${String.format("%.2f", flow.totalAreaInAcres)} acres)")
                ReviewRow("Management", if (flow.managementType == FarmManagementType.OWNER_MANAGED) strings.ownerManaged else strings.partnerManaged)
                if (flow.location.isNotBlank()) ReviewRow("Location", flow.location)
                if (flow.notes.isNotBlank()) ReviewRow("Notes", flow.notes)
            }
        }

        item {
            NumberedFormSection(number = 2, title = "Plots Setup") {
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

        item {
            NumberedFormSection(number = 3, title = "Crop Planning Session") {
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

// ============================================================================
// 2. FARMS LIST VIEW (Section 4.2: SearchBar, FilterChips, Vertical Tonal Farm Cards)
// ============================================================================

@Composable
fun FarmsListView(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onOpenDetails: (Farm) -> Unit = {},
    onEditClick: (Farm) -> Unit = {},
    onArchiveClick: (Farm) -> Unit,
    onNavigateToBatai: ((String) -> Unit)? = null
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }

    if (state.farms.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                title = state.strings.noFarmsYet,
                message = "Set up your farm land, register plots, and plan single or intercrop sessions.",
                icon = Icons.Default.Agriculture,
                actionLabel = state.strings.addFirstFarm,
                actionTestTag = "add_first_farm_button",
                onAction = { viewModel.startCreateFarmFlow() },
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
    } else {
        val filteredFarms = remember(state.farms, searchQuery, selectedFilter) {
            state.farms.filter { farm ->
                val matchesQuery = searchQuery.isBlank() ||
                    farm.farmName.contains(searchQuery, ignoreCase = true) ||
                    farm.location.contains(searchQuery, ignoreCase = true)
                val matchesFilter = when (selectedFilter) {
                    "OWNER" -> farm.managementType == FarmManagementType.OWNER_MANAGED.name
                    "PARTNER" -> farm.managementType == FarmManagementType.PARTNER_MANAGED.name
                    else -> true
                }
                matchesQuery && matchesFilter
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KrushiSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isMarathi) "शेताचे नाव किंवा गाव शोधा..." else "Search farm by name or location..."
                    )
                    FilterChips(
                        items = listOf("ALL", "OWNER", "PARTNER"),
                        selectedItem = selectedFilter,
                        itemLabel = { code ->
                            when (code) {
                                "OWNER" -> if (isMarathi) "स्वतःचे शेत" else "Owner Managed"
                                "PARTNER" -> if (isMarathi) "बटाई भागीदारी" else "Batai Partner"
                                else -> if (isMarathi) "सर्व शेती (${state.farms.size})" else "All Farms (${state.farms.size})"
                            }
                        },
                        onItemSelected = { selectedFilter = it }
                    )
                }
            }

            items(filteredFarms, key = { it.id }) { farm ->
                val isSelected = farm.id == state.selectedFarmId
                val activeCropsForFarm = state.allSessionCrops.filter { it.farmId == farm.id && !it.isArchived }
                val primaryCropBadge = activeCropsForFarm.firstOrNull()?.cropName
                    ?: if (isMarathi) "पीक नियोजन करा" else "No active crop"

                StandardTonalCard(
                    modifier = Modifier.widthIn(max = 600.dp),
                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    onClick = {
                        viewModel.selectFarm(farm.id)
                        onOpenDetails(farm)
                    }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    modifier = Modifier.size(46.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Landscape,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = farm.farmName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusBadge(
                                            text = if (farm.managementType == FarmManagementType.OWNER_MANAGED.name) {
                                                if (isMarathi) "स्वतःचे" else "Owner"
                                            } else {
                                                if (isMarathi) "बटाई" else "Batai"
                                            },
                                            status = if (farm.managementType == FarmManagementType.OWNER_MANAGED.name) {
                                                BadgeStatus.SUCCESS
                                            } else {
                                                BadgeStatus.INFO
                                            }
                                        )
                                    }
                                    if (farm.location.isNotBlank()) {
                                        Text(
                                            text = "📍 ${farm.location}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total Area", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${farm.totalArea} ${farm.areaUnit}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Plots", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${farm.plotCount} plots", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            StatusBadge(
                                text = "🌱 $primaryCropBadge",
                                status = if (activeCropsForFarm.isNotEmpty()) BadgeStatus.SUCCESS else BadgeStatus.NEUTRAL
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onNavigateToBatai != null) {
                                TextButton(onClick = { onNavigateToBatai(farm.id) }) {
                                    Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (isMarathi) "बटाई करार ➔" else "Batai Agreement ➔")
                                }
                            }
                            TextButton(
                                onClick = {
                                    viewModel.selectFarm(farm.id)
                                    viewModel.selectTab(FarmViewTab.PLOTS)
                                }
                            ) {
                                Text("View Plots →")
                            }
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

// ============================================================================
// 3. PLOTS LIST VIEW
// ============================================================================

@Composable
fun PlotsListView(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onEditClick: (Plot) -> Unit = {},
    onArchiveClick: (Plot) -> Unit
) {
    val selectedFarm = state.selectedFarm

    if (selectedFarm == null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                title = "No Farm Selected",
                message = "Please select or create a farm first to view its plots.",
                icon = Icons.Default.Landscape
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                StandardTonalCard(
                    modifier = Modifier.widthIn(max = 600.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Text(
                        "Farm: ${selectedFarm.farmName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Total Area: ${selectedFarm.totalArea} ${selectedFarm.areaUnit} • Sub-Plots: ${state.plots.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (state.plots.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "No sub-plots created for this farm.",
                        message = "This farm is managed as a single whole unit.",
                        icon = Icons.Default.Landscape,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            } else {
                items(state.plots) { plot ->
                    StandardTonalCard(modifier = Modifier.widthIn(max = 600.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(plot.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${plot.area} ${plot.unit} (${String.format("%.2f", plot.areaInAcres)} acres)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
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

// ============================================================================
// 4. SESSIONS & CROPS LIST VIEW (Section 4.3: Season Selector, Search, Kharif vs Rabi Badges)
// ============================================================================

@Composable
fun SessionsListView(
    state: FarmCropUiState,
    viewModel: FarmCropViewModel,
    onEditCropClick: (SessionCrop) -> Unit = {},
    onDeleteCropClick: (SessionCrop) -> Unit = {}
) {
    val isMarathi = state.language == AppLanguage.MARATHI
    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    var searchQuery by remember { mutableStateOf("") }
    var selectedSeasonFilter by remember { mutableStateOf("ALL") }

    if (state.sessions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            EmptyStateCard(
                title = "No crop planning sessions yet",
                message = "Plan single-crop or intercrop sessions with separate crop allocations.",
                icon = Icons.Default.Eco,
                modifier = Modifier.widthIn(max = 520.dp)
            )
        }
    } else {
        val filteredSessions = remember(state.sessions, searchQuery, selectedSeasonFilter) {
            state.sessions.filter { session ->
                val matchesSeason = selectedSeasonFilter == "ALL" || session.season.equals(selectedSeasonFilter, ignoreCase = true)
                val matchesSearch = searchQuery.isBlank() || session.sessionName.contains(searchQuery, ignoreCase = true)
                matchesSeason && matchesSearch
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KrushiSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = if (isMarathi) "हंगाम किंवा पीक शोधा..." else "Search session or crop..."
                    )
                    FilterChips(
                        items = listOf("ALL", "KHARIF", "RABI", "SUMMER"),
                        selectedItem = selectedSeasonFilter,
                        itemLabel = { s ->
                            when (s) {
                                "KHARIF" -> if (isMarathi) "खरीप (Kharif)" else "Kharif"
                                "RABI" -> if (isMarathi) "रब्बी (Rabi)" else "Rabi"
                                "SUMMER" -> if (isMarathi) "उन्हाळी (Summer)" else "Summer"
                                else -> if (isMarathi) "सर्व हंगाम" else "All Seasons"
                            }
                        },
                        onItemSelected = { selectedSeasonFilter = it }
                    )
                }
            }

            items(filteredSessions, key = { it.id }) { session ->
                val sessionCrops = state.allSessionCrops.filter { it.sessionId == session.id }
                val isKharif = session.season.equals("KHARIF", ignoreCase = true)
                val isRabi = session.season.equals("RABI", ignoreCase = true)

                StandardTonalCard(modifier = Modifier.widthIn(max = 600.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(session.sessionName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    // Clear visual differentiation between Kharif and Rabi crops
                                    StatusBadge(
                                        text = session.season,
                                        status = when {
                                            isKharif -> BadgeStatus.SUCCESS
                                            isRabi -> BadgeStatus.WARNING
                                            else -> BadgeStatus.INFO
                                        },
                                        icon = if (isKharif) Icons.Default.Eco else Icons.Default.WbSunny
                                    )
                                    StatusBadge(
                                        text = if (session.cropMode == CropMode.SINGLE.name) "Single Crop" else "Intercrop (${session.intercropRatio ?: ""})",
                                        status = BadgeStatus.NEUTRAL
                                    )
                                }
                            }
                            IconButton(onClick = { viewModel.archiveSession(session.id) }) {
                                Icon(Icons.Default.Archive, contentDescription = "Archive Session", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        Text(
                            text = "Crops in this Session (${sessionCrops.size}):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        sessionCrops.forEach { crop ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(crop.cropName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                            StatusBadge(
                                                text = crop.status,
                                                status = when (crop.status.uppercase()) {
                                                    "ACTIVE" -> BadgeStatus.SUCCESS
                                                    "COMPLETED", "HARVESTED" -> BadgeStatus.INFO
                                                    else -> BadgeStatus.WARNING
                                                }
                                            )
                                        }
                                        if (crop.variety.isNotBlank()) {
                                            Text("Variety: ${crop.variety}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(
                                            "Sown: ${dateFormat.format(Date(crop.sowingDateMillis))} • Harvest: ${dateFormat.format(Date(crop.expectedHarvestDateMillis))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${crop.allocatedArea} ${crop.unit}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        IconButton(onClick = { onEditCropClick(crop) }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Crop", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteCropClick(crop) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Crop", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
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
        shape = RoundedCornerShape(12.dp)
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
                    fontWeight = FontWeight.Medium,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
            }
        }
    }
}
