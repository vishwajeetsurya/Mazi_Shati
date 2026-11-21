package com.example.ui.harvest

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.farm.SessionCrop
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.example.data.model.harvest.SalePaymentStatus
import com.example.ui.auth.AuthUiState
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiHeroMetric
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarvestSaleScreen(
    state: HarvestSaleUiState,
    authState: AuthUiState,
    viewModel: HarvestSaleViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = authState.strings
    val isMarathi = authState.language == com.example.ui.i18n.AppLanguage.MARATHI
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddHarvestDialog by remember { mutableStateOf(false) }
    var showAddBuyerDialog by remember { mutableStateOf(false) }
    var showRecordSaleDialog by remember { mutableStateOf(false) }
    var cropPendingLock by remember { mutableStateOf<SessionCrop?>(null) }

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    BackHandler {
        onBackClick()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = strings.harvestSaleTitle,
                subtitle = if (isMarathi) "काढणी, शेतमाल साठा आणि विक्री व्यवहार" else "Harvest yield, produce lots, buyers & sales",
                onBack = onBackClick,
                backModifier = Modifier.testTag("back_button")
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                0 -> {
                    FloatingActionButton(
                        onClick = { viewModel.clearMessages(); showAddHarvestDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_harvest_fab")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = strings.addHarvestTab, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                2 -> {
                    FloatingActionButton(
                        onClick = { viewModel.clearMessages(); showAddBuyerDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_buyer_fab")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = strings.addBuyerTab, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                3 -> {
                    FloatingActionButton(
                        onClick = { viewModel.clearMessages(); showRecordSaleDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("record_sale_fab")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.MonetizationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = strings.recordSaleTab, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedVisibility(visible = state.errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.errorMessage ?: "",
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        IconButton(onClick = { viewModel.clearMessages() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = state.successMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = state.successMessage ?: "",
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        IconButton(onClick = { viewModel.clearMessages() }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 16.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.harvestsTab, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("tab_harvests")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.stockLotsTab, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("tab_stock_lots")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.buyersTab, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("tab_buyers")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(strings.salesTab, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.testTag("tab_sales")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(modifier = Modifier.widthIn(max = 640.dp)) {
                    when (selectedTab) {
                        0 -> HarvestsTabContent(
                            state = state,
                            strings = strings,
                            isMarathi = isMarathi,
                            dateFormat = dateFormat,
                            onEditHarvest = {
                                viewModel.startEditHarvest(it)
                                viewModel.clearMessages()
                                showAddHarvestDialog = true
                            },
                            onDeleteHarvest = { viewModel.deleteHarvest(it.id) },
                            onRequestEndCropSession = { cropPendingLock = it },
                            onReopenCropSession = { viewModel.reopenCropSession(it) }
                        )
                        1 -> ProduceStockTabContent(state = state, strings = strings)
                        2 -> BuyersTabContent(
                            state = state,
                            strings = strings,
                            onEditBuyer = {
                                viewModel.startEditBuyer(it)
                                viewModel.clearMessages()
                                showAddBuyerDialog = true
                            },
                            onArchiveBuyer = { viewModel.archiveBuyer(it) }
                        )
                        3 -> SalesTabContent(
                            state = state,
                            strings = strings,
                            dateFormat = dateFormat,
                            currencyFormat = currencyFormat,
                            onCancelSale = { viewModel.cancelSale(it) }
                        )
                    }
                }

                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }

    if (showAddHarvestDialog) {
        AddHarvestDialog(
            state = state,
            strings = strings,
            isMarathi = isMarathi,
            viewModel = viewModel,
            onDismiss = { showAddHarvestDialog = false }
        )
    }

    if (showAddBuyerDialog) {
        AddBuyerDialog(
            state = state,
            strings = strings,
            isMarathi = isMarathi,
            viewModel = viewModel,
            onDismiss = { showAddBuyerDialog = false }
        )
    }

    if (showRecordSaleDialog) {
        RecordSaleDialog(
            state = state,
            strings = strings,
            isMarathi = isMarathi,
            viewModel = viewModel,
            onDismiss = { showRecordSaleDialog = false }
        )
    }

    cropPendingLock?.let { targetCrop ->
        AlertDialog(
            onDismissRequest = { cropPendingLock = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            icon = {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = if (isMarathi) "पीक सत्र समाप्त करा — ${targetCrop.cropName}" else "End Crop Session — ${targetCrop.cropName}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isMarathi) {
                        "हे सत्र समाप्त केल्यास हे पीक पूर्ण (Completed) म्हणून चिन्हांकित केले जाईल आणि पुढील संपादन, खर्च किंवा काढणी नोंदींसाठी लॉक केले जाईल. पुढे सुरू ठेवायचे का?"
                    } else {
                        "Ending this session will mark the crop as Completed and lock it from further edits, expenses, or harvest entries. Continue?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.endAndLockCropSession(targetCrop)
                        cropPendingLock = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_end_crop_session_btn")
                ) {
                    Text(if (isMarathi) "होय, लॉक करा" else "End & Lock Session", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { cropPendingLock = null },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}

@Composable
private fun HarvestsTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    isMarathi: Boolean,
    dateFormat: SimpleDateFormat,
    onEditHarvest: (Harvest) -> Unit = {},
    onDeleteHarvest: (Harvest) -> Unit = {},
    onRequestEndCropSession: (SessionCrop) -> Unit = {},
    onReopenCropSession: (SessionCrop) -> Unit = {}
) {
    // Only show real persisted SessionCrops (ones linked to a real sessionId)
    val persistedCrops = remember(state.crops) {
        state.crops.filter { it.sessionId.isNotBlank() }
    }
    val lockedCropIds = remember(state.crops) {
        state.crops.filter { it.isCompletedOrLocked }.flatMap { listOf(it.id, it.cropId) }.toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            HeroKpiCard(
                title = if (isMarathi) "एकूण काढणी उत्पादन" else "Total Harvested Produce",
                subtitle = if (isMarathi) "${state.harvests.size} काढणी नोंदी" else "${state.harvests.size} harvest records",
                metrics = listOf(
                    KrushiHeroMetric(
                        value = "%.2f Qtl".format(state.totalHarvestedQuantityQuintals),
                        label = if (isMarathi) "एकूण उत्पादन" else "Total Yield",
                        icon = Icons.Default.Eco
                    ),
                    KrushiHeroMetric(
                        value = "${state.harvestLots.size}",
                        label = if (isMarathi) "साठा लॉट्स" else "Stock Lots",
                        icon = Icons.Default.Inventory2
                    )
                )
            )
        }

        // Crop Session Lifecycle Controls (End Crop Session / Lock & Reopen)
        if (persistedCrops.isNotEmpty()) {
            item {
                Text(
                    text = if (isMarathi) "पीक सत्र स्थिती (Crop Sessions)" else "Crop Sessions & Lock Status",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            items(persistedCrops, key = { "crop_session_${it.id}" }) { crop ->
                val farmName = state.farms.firstOrNull { it.id == crop.farmId }?.farmName ?: ""
                StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = crop.cropName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                StatusBadge(
                                    label = if (crop.isCompletedOrLocked) {
                                        if (isMarathi) "पूर्ण / लॉक" else "COMPLETED / LOCKED"
                                    } else {
                                        if (isMarathi) "सक्रिय" else "ACTIVE"
                                    },
                                    status = if (crop.isCompletedOrLocked) BadgeStatus.WARNING else BadgeStatus.SUCCESS
                                )
                            }
                            if (farmName.isNotBlank()) {
                                Text(
                                    text = "$farmName • ${crop.allocatedArea} ${crop.unitEnum.labelEn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (crop.isCompletedOrLocked) {
                            OutlinedButton(
                                onClick = { onReopenCropSession(crop) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("reopen_crop_session_btn_${crop.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMarathi) "पुन्हा सुरू" else "Reopen",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onRequestEndCropSession(crop) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("end_crop_session_btn_${crop.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMarathi) "सत्र समाप्त" else "End Crop Session",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.harvests.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Default.Eco,
                    title = strings.noHarvestsYet,
                    subtitle = if (isMarathi) {
                        "विक्रीसाठी शेतमाल साठा तयार करण्यासाठी पीक काढणीची नोंद करा."
                    } else {
                        "Record crop harvests to automatically create produce stock lots for sale."
                    }
                )
            }
        } else {
            item {
                Text(
                    text = if (isMarathi) "काढणी नोंदी (Harvest Register)" else "Harvest Register",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            items(state.harvests, key = { it.id }) { harvest ->
                val isCropLocked = lockedCropIds.contains(harvest.cropId)
                HarvestItemRow(
                    harvest = harvest,
                    dateFormat = dateFormat,
                    isCropLocked = isCropLocked,
                    isMarathi = isMarathi,
                    onEdit = { onEditHarvest(harvest) },
                    onDelete = { onDeleteHarvest(harvest) }
                )
            }
        }
    }
}

@Composable
private fun HarvestItemRow(
    harvest: Harvest,
    dateFormat: SimpleDateFormat,
    isCropLocked: Boolean = false,
    isMarathi: Boolean = false,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = harvest.cropName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isCropLocked) {
                        StatusBadge(
                            label = if (isMarathi) "लॉक" else "LOCKED",
                            status = BadgeStatus.WARNING
                        )
                    }
                }
                StatusBadge(
                    label = "%.2f %s".format(harvest.quantity, harvest.unit),
                    status = BadgeStatus.SUCCESS
                )
            }
            Text(
                text = "Farm: ${harvest.farmName}" + (harvest.cropVariety?.let { " • Variety: $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Date: ${dateFormat.format(Date(harvest.harvestDateMillis))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!isCropLocked) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Harvest", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Harvest", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isMarathi) "सत्र लॉक आहे" else "Session Locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            harvest.qualityGrade?.let { grade ->
                if (grade.isNotBlank()) {
                    StatusBadge(
                        label = "Grade: $grade",
                        status = BadgeStatus.INFO
                    )
                }
            }
        }
    }
}

@Composable
private fun ProduceStockTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HeroKpiCard(
            title = strings.lotAvailableStock,
            subtitle = "${state.harvestLots.count { it.isAvailable }} active produce lots",
            metrics = listOf(
                KrushiHeroMetric(
                    value = "%.2f Qtl".format(state.totalAvailableStockQuintals),
                    label = strings.lotAvailableStock,
                    icon = Icons.Default.Inventory2
                )
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.harvestLots.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Inventory2,
                title = strings.noLotsYet,
                subtitle = "Harvest lots appear here automatically once produce is harvested."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.harvestLots, key = { it.id }) { lot ->
                    HarvestLotItemRow(lot = lot)
                }
            }
        }
    }
}

@Composable
private fun HarvestLotItemRow(lot: HarvestLot) {
    val progress = if (lot.initialHarvestedQuantity > 0) {
        (lot.remainingAvailableQuantity / lot.initialHarvestedQuantity).toFloat().coerceIn(0f, 1f)
    } else 0f

    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${lot.cropName} Lot",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusBadge(
                    label = if (lot.isAvailable) "AVAILABLE" else "DEPLETED",
                    status = if (lot.isAvailable) BadgeStatus.SUCCESS else BadgeStatus.NEUTRAL
                )
            }
            Text(
                text = "Farm: ${lot.farmName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = androidx.compose.ui.graphics.Color(0xFF061412),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Available: %.2f %s".format(lot.remainingAvailableQuantity, lot.unit),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Sold: %.2f %s".format(lot.quantitySold, lot.unit),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BuyersTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    onEditBuyer: (Buyer) -> Unit = {},
    onArchiveBuyer: (String) -> Unit
) {
    if (state.buyers.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Default.Store,
            title = strings.noBuyersYet,
            subtitle = "Add buyers, traders, or mandi agents to track sales and pending receivables."
        )
    } else {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.buyers, key = { it.id }) { buyer ->
                BuyerItemRow(buyer = buyer, onEdit = { onEditBuyer(buyer) }, onArchive = { onArchiveBuyer(buyer.id) })
            }
        }
    }
}

@Composable
private fun BuyerItemRow(buyer: Buyer, onEdit: () -> Unit = {}, onArchive: () -> Unit) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileAvatar(name = buyer.name, size = 44.dp)
                Column {
                    Text(
                        text = buyer.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (buyer.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = buyer.phone,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    if (buyer.address.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = buyer.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Buyer",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onArchive) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Archive",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun SalesTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    dateFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onCancelSale: (Sale) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HeroKpiCard(
            title = strings.totalSaleAmountLabel,
            subtitle = "${state.sales.size} sales recorded",
            metrics = listOf(
                KrushiHeroMetric(
                    value = currencyFormat.format(state.totalSalesIncomeRupees).substringBefore("."),
                    label = strings.totalSaleAmountLabel,
                    icon = Icons.Default.MonetizationOn
                ),
                KrushiHeroMetric(
                    value = currencyFormat.format(state.totalPendingBalanceRupees).substringBefore("."),
                    label = strings.balanceDueLabel,
                    icon = Icons.Default.Store
                )
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (state.sales.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.MonetizationOn,
                title = strings.noSalesYet,
                subtitle = "Record produce sales to calculate revenue, Batai partner share, and buyer dues."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.sales, key = { it.id }) { sale ->
                    SaleItemRow(
                        sale = sale,
                        dateFormat = dateFormat,
                        currencyFormat = currencyFormat,
                        onCancel = { onCancelSale(sale) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SaleItemRow(
    sale: Sale,
    dateFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onCancel: () -> Unit
) {
    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sale.cropName} Sale • ${sale.buyerName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currencyFormat.format(sale.totalAmountRupees),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "Qty: %.2f %s @ ₹%.2f / %s".format(sale.quantitySold, sale.unit, sale.pricePerUnitRupees, sale.unit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Date: ${dateFormat.format(Date(sale.saleDateMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    label = sale.paymentStatusEnum.labelEn,
                    status = when (sale.paymentStatusEnum) {
                        SalePaymentStatus.PAID -> BadgeStatus.SUCCESS
                        SalePaymentStatus.PARTIAL -> BadgeStatus.WARNING
                        SalePaymentStatus.UNPAID -> BadgeStatus.ERROR
                    }
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (sale.bataiAgreementId != null) {
                        Text(
                            text = "Batai Split: Owner ₹%.0f / Partner ₹%.0f".format(sale.bataiOwnerShareRupees, sale.bataiPartnerShareRupees),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    IconButton(onClick = onCancel, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Cancel Sale",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHarvestDialog(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    isMarathi: Boolean,
    viewModel: HarvestSaleViewModel,
    onDismiss: () -> Unit
) {
    val form = state.harvestForm
    var farmExpanded by remember { mutableStateOf(false) }
    var cropExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }
    var quantityTouched by remember { mutableStateOf(false) }
    val quantityValue = form.quantity.toDoubleOrNull()
    val quantityValid = quantityValue != null && quantityValue.isFinite() && quantityValue > 0.0

    LaunchedEffect(state.successMessage) {
        if (state.successMessage != null) onDismiss()
    }

    val selectedFarm = state.farms.find { it.id == form.selectedFarmId }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(strings.addHarvestTab, fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(number = 1, title = strings.addHarvestTab) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = farmExpanded,
                        onExpandedChange = { farmExpanded = !farmExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedFarm?.farmName ?: "Select Farm",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Farm") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = farmExpanded,
                            onDismissRequest = { farmExpanded = false }
                        ) {
                            state.farms.forEach { farm ->
                                DropdownMenuItem(
                                    text = { Text(farm.farmName) },
                                    onClick = {
                                        viewModel.onHarvestFarmSelected(farm.id)
                                        farmExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = cropExpanded,
                        onExpandedChange = { cropExpanded = !cropExpanded }
                    ) {
                        val crop = state.crops.find { it.id == form.selectedCropId }
                        val cropLocked = crop?.isCompletedOrLocked == true
                        OutlinedTextField(
                            value = crop?.let {
                                if (it.isCompletedOrLocked) "${it.cropName} (COMPLETED / LOCKED)" else it.cropName
                            } ?: "Select Crop",
                            onValueChange = {},
                            readOnly = true,
                            isError = cropLocked,
                            supportingText = if (cropLocked) {
                                {
                                    Text(
                                        if (isMarathi) "हे पीक पूर्ण आणि लॉक आहे. काढणी नोंदवण्यासाठी सत्र पुन्हा सुरू करा."
                                        else "This crop session is Completed & Locked. Reopen it to add harvests."
                                    )
                                }
                            } else null,
                            label = { Text("Crop") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = cropExpanded,
                            onDismissRequest = { cropExpanded = false }
                        ) {
                            state.crops.forEach { c ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(c.cropName)
                                            if (c.isCompletedOrLocked) {
                                                StatusBadge(label = "LOCKED", status = BadgeStatus.WARNING)
                                            }
                                        }
                                    },
                                    enabled = !c.isCompletedOrLocked,
                                    onClick = {
                                        viewModel.onHarvestCropSelected(c.id)
                                        cropExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = form.quantity,
                            onValueChange = {
                                quantityTouched = true
                                viewModel.onHarvestQuantityChange(it)
                            },
                            label = { Text(strings.harvestQuantityLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = quantityTouched && !quantityValid,
                            supportingText = if (quantityTouched && !quantityValid) {
                                { Text(if (isMarathi) "प्रमाण शून्यापेक्षा जास्त असावे" else "Quantity must be greater than zero") }
                            } else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        ExposedDropdownMenuBox(
                            expanded = unitExpanded,
                            onExpandedChange = { unitExpanded = !unitExpanded },
                            modifier = Modifier.width(130.dp)
                        ) {
                            OutlinedTextField(
                                value = form.unit.labelEn,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.unitLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = unitExpanded,
                                onDismissRequest = { unitExpanded = false }
                            ) {
                                ProduceUnit.values().forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text(u.labelEn) },
                                        onClick = {
                                            viewModel.onHarvestUnitSelected(u)
                                            unitExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = form.qualityGrade,
                        onValueChange = { viewModel.onHarvestQualityChange(it) },
                        label = { Text(strings.harvestQualityLabel) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = form.notes,
                        onValueChange = { viewModel.onHarvestNotesChange(it) },
                        label = { Text("Notes (Optional)") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val selectedCropLocked = state.crops.find { it.id == form.selectedCropId }?.isCompletedOrLocked == true
            Button(
                onClick = { viewModel.saveHarvest() },
                shape = RoundedCornerShape(12.dp),
                enabled = quantityValid && !selectedCropLocked && !state.isLoading
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(strings.saveHarvestButton)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
private fun AddBuyerDialog(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    isMarathi: Boolean,
    viewModel: HarvestSaleViewModel,
    onDismiss: () -> Unit
) {
    val form = state.buyerForm
    var nameTouched by remember { mutableStateOf(false) }
    val nameValid = form.name.isNotBlank()

    LaunchedEffect(state.successMessage) {
        if (state.successMessage != null) onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(strings.addBuyerTab, fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(number = 1, title = strings.addBuyerTab) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = form.name,
                        onValueChange = { nameTouched = true; viewModel.onBuyerNameChange(it) },
                        label = { Text(strings.buyerNameLabel) },
                        isError = nameTouched && !nameValid,
                        supportingText = if (nameTouched && !nameValid) {
                            { Text(if (isMarathi) "नाव आवश्यक आहे" else "Name is required") }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = form.phone,
                        onValueChange = { viewModel.onBuyerPhoneChange(it) },
                        label = { Text(strings.buyerPhoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = form.address,
                        onValueChange = { viewModel.onBuyerAddressChange(it) },
                        label = { Text(strings.buyerAddressLabel) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.saveBuyer() },
                shape = RoundedCornerShape(12.dp),
                enabled = nameValid && !state.isLoading
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(strings.saveBuyerButton)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecordSaleDialog(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    isMarathi: Boolean,
    viewModel: HarvestSaleViewModel,
    onDismiss: () -> Unit
) {
    val form = state.saleForm
    var buyerExpanded by remember { mutableStateOf(false) }
    var lotExpanded by remember { mutableStateOf(false) }
    var lotTouched by remember { mutableStateOf(false) }
    var quantityTouched by remember { mutableStateOf(false) }
    var priceTouched by remember { mutableStateOf(false) }
    val saleQuantity = form.quantitySold.toDoubleOrNull()
    val salePrice = form.pricePerUnitRupees.toDoubleOrNull()
    val receivedRupees = when (form.paymentStatus) {
        SalePaymentStatus.PAID -> saleQuantity?.times(salePrice ?: 0.0) ?: 0.0
        SalePaymentStatus.PARTIAL -> form.amountReceivedRupees.toDoubleOrNull() ?: 0.0
        SalePaymentStatus.UNPAID -> 0.0
    }
    val receiverSelected = receivedRupees <= 0.0 || form.cashReceivedBy in setOf("OWNER", "PARTNER")
    val saleValid = !form.selectedLotId.isBlank() && saleQuantity != null && saleQuantity > 0.0 &&
        salePrice != null && salePrice > 0.0 && receiverSelected && !state.isLoading

    LaunchedEffect(state.successMessage) {
        if (state.successMessage != null) onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(strings.recordSaleTab, fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(number = 1, title = strings.recordSaleTab) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = lotExpanded,
                        onExpandedChange = { lotExpanded = !lotExpanded; lotTouched = true }
                    ) {
                        val lot = state.harvestLots.find { it.id == form.selectedLotId }
                        OutlinedTextField(
                            value = lot?.let { "${it.cropName} (${it.remainingAvailableQuantity} ${it.unit} avail)" } ?: "Select Stock Lot",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Produce Stock Lot") },
                            isError = lotTouched && form.selectedLotId.isBlank(),
                            supportingText = if (lotTouched && form.selectedLotId.isBlank()) {
                                { Text(if (isMarathi) "मालाचा साठा निवडा" else "Select a produce stock lot") }
                            } else null,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = lotExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = lotExpanded,
                            onDismissRequest = { lotExpanded = false }
                        ) {
                            state.harvestLots.filter { it.isAvailable }.forEach { l ->
                                DropdownMenuItem(
                                    text = { Text("${l.cropName} - ${l.farmName} (${l.remainingAvailableQuantity} ${l.unit})") },
                                    onClick = {
                                        viewModel.onSaleLotSelected(l.id)
                                        lotExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = buyerExpanded,
                        onExpandedChange = { buyerExpanded = !buyerExpanded }
                    ) {
                        val buyer = state.buyers.find { it.id == form.selectedBuyerId }
                        OutlinedTextField(
                            value = buyer?.name ?: "Select Buyer (Optional)",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.buyerNameLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = buyerExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = buyerExpanded,
                            onDismissRequest = { buyerExpanded = false }
                        ) {
                            state.buyers.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.name) },
                                    onClick = {
                                        viewModel.onSaleBuyerSelected(b.id)
                                        buyerExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = form.quantitySold,
                            onValueChange = { quantityTouched = true; viewModel.onSaleQuantityChange(it) },
                            label = { Text(strings.quantitySoldLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = quantityTouched && (saleQuantity == null || saleQuantity <= 0.0),
                            supportingText = if (quantityTouched && (saleQuantity == null || saleQuantity <= 0.0)) {
                                { Text(if (isMarathi) "प्रमाण शून्यापेक्षा जास्त असावे" else "Quantity must be greater than zero") }
                            } else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = form.pricePerUnitRupees,
                            onValueChange = { priceTouched = true; viewModel.onSaleUnitPriceChange(it) },
                            label = { Text(strings.pricePerUnitLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = priceTouched && (salePrice == null || salePrice <= 0.0),
                            supportingText = if (priceTouched && (salePrice == null || salePrice <= 0.0)) {
                                { Text(if (isMarathi) "दर शून्यापेक्षा जास्त असावा" else "Price must be greater than zero") }
                            } else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (form.paymentStatus == SalePaymentStatus.PARTIAL) {
                        OutlinedTextField(
                            value = form.amountReceivedRupees,
                            onValueChange = { viewModel.onSaleAmountReceivedChange(it) },
                            label = { Text(strings.amountReceivedLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (form.paymentStatus != SalePaymentStatus.UNPAID) {
                        Text(strings.saleCashReceiverLabel, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.onSaleCashReceivedByChange("OWNER") },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (form.cashReceivedBy == "OWNER") "✓ ${strings.ownerLabel}" else strings.ownerLabel)
                            }
                            OutlinedButton(
                                onClick = { viewModel.onSaleCashReceivedByChange("PARTNER") },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (form.cashReceivedBy == "PARTNER") "✓ ${strings.partnerLabel}" else strings.partnerLabel)
                            }
                        }
                        if (!receiverSelected) {
                            Text(
                                strings.saleCashReceiverRequired,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { viewModel.recordSale() },
                shape = RoundedCornerShape(12.dp),
                enabled = saleValid
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(strings.saveSaleButton)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}
