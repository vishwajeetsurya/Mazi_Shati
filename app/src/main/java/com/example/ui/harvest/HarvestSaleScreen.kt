package com.example.ui.harvest

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.example.data.model.harvest.SalePaymentStatus
import com.example.ui.auth.AuthUiState
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.theme.Krushi700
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

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("en", "IN")) }

    BackHandler {
        onBackClick()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            KrushiFeatureTopBar(
                title = strings.harvestSaleTitle,
                onBack = onBackClick,
                backModifier = Modifier.testTag("back_button")
            )
        },
        floatingActionButton = {
            when (selectedTab) {
                0 -> {
                    FloatingActionButton(
                        onClick = { viewModel.clearMessages(); showAddHarvestDialog = true },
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
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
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
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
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
            // Success & Error Banners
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

            // Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth(),
                edgePadding = 16.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.harvestsTab, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("tab_harvests")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(strings.stockLotsTab, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("tab_stock_lots")
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(strings.buyersTab, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("tab_buyers")
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(strings.salesTab, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("tab_sales")
                )
            }

            // Tab Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                when (selectedTab) {
                    0 -> HarvestsTabContent(
                        state = state,
                        strings = strings,
                        dateFormat = dateFormat,
                        onEditHarvest = {
                            viewModel.startEditHarvest(it)
                            viewModel.clearMessages()
                            showAddHarvestDialog = true
                        },
                        onDeleteHarvest = { viewModel.deleteHarvest(it.id) }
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

                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
    }

    // Dialogs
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
}

// -------------------------------------------------------------
// TAB 1: HARVESTS
// -------------------------------------------------------------
@Composable
private fun HarvestsTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    dateFormat: SimpleDateFormat,
    onEditHarvest: (Harvest) -> Unit = {},
    onDeleteHarvest: (Harvest) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Harvested Produce",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "%.2f Quintals".format(state.totalHarvestedQuantityQuintals),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.Default.Eco,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.harvests.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noHarvestsYet,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.harvests, key = { it.id }) { harvest ->
                    HarvestItemRow(
                        harvest = harvest,
                        dateFormat = dateFormat,
                        onEdit = { onEditHarvest(harvest) },
                        onDelete = { onDeleteHarvest(harvest) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HarvestItemRow(
    harvest: Harvest,
    dateFormat: SimpleDateFormat,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = harvest.cropName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "%.2f %s".format(harvest.quantity, harvest.unit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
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
                    color = MaterialTheme.colorScheme.outline
                )
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Harvest", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Harvest", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
            harvest.qualityGrade?.let { grade ->
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Grade: $grade",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 2: PRODUCE STOCK (LOTS)
// -------------------------------------------------------------
@Composable
private fun ProduceStockTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.lotAvailableStock,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "%.2f Quintals".format(state.totalAvailableStockQuintals),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.harvestLots.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noLotsYet,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (lot.isAvailable) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (lot.isAvailable) "AVAILABLE" else "DEPLETED",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Farm: ${lot.farmName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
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
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

// -------------------------------------------------------------
// TAB 3: BUYERS DIRECTORY
// -------------------------------------------------------------
@Composable
private fun BuyersTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    onEditBuyer: (Buyer) -> Unit = {},
    onArchiveBuyer: (String) -> Unit
) {
    if (state.buyers.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = strings.noBuyersYet,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.outline
            )
        }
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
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
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = buyer.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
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

// -------------------------------------------------------------
// TAB 4: SALES & PAYMENTS
// -------------------------------------------------------------
@Composable
private fun SalesTabContent(
    state: HarvestSaleUiState,
    strings: com.example.ui.i18n.AppStrings,
    dateFormat: SimpleDateFormat,
    currencyFormat: NumberFormat,
    onCancelSale: (Sale) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = strings.totalSaleAmountLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = currencyFormat.format(state.totalSalesIncomeRupees),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = strings.balanceDueLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Text(
                        text = currencyFormat.format(state.totalPendingBalanceRupees),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.sales.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noSalesYet,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.outline
                )
            }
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Qty: %.2f %s @ ₹%.2f / %s".format(sale.quantitySold, sale.unit, sale.pricePerUnitRupees, sale.unit),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Date: ${dateFormat.format(Date(sale.saleDateMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = when (sale.paymentStatusEnum) {
                        SalePaymentStatus.PAID -> MaterialTheme.colorScheme.primaryContainer
                        SalePaymentStatus.PARTIAL -> MaterialTheme.colorScheme.tertiaryContainer
                        SalePaymentStatus.UNPAID -> MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Text(
                        text = sale.paymentStatusEnum.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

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

// -------------------------------------------------------------
// DIALOGS
// -------------------------------------------------------------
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
        title = { Text(strings.addHarvestTab, fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(number = 1, title = strings.addHarvestTab) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Select Farm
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

                // Select Crop
                ExposedDropdownMenuBox(
                    expanded = cropExpanded,
                    onExpandedChange = { cropExpanded = !cropExpanded }
                ) {
                    val crop = state.crops.find { it.id == form.selectedCropId }
                    OutlinedTextField(
                        value = crop?.cropName ?: "Select Crop",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Crop") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropExpanded) },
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
                                text = { Text(c.cropName) },
                                onClick = {
                                    viewModel.onHarvestCropSelected(c.id)
                                    cropExpanded = false
                                }
                            )
                        }
                    }
                }

                // Quantity & Unit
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
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = form.notes,
                    onValueChange = { viewModel.onHarvestNotesChange(it) },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.saveHarvest()
                },
                enabled = quantityValid && !state.isLoading
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(strings.saveHarvestButton)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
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
        title = { Text(strings.addBuyerTab, fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(number = 1, title = strings.addBuyerTab) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { nameTouched = true; viewModel.onBuyerNameChange(it) },
                    label = { Text(strings.buyerNameLabel) },
                    isError = nameTouched && !nameValid,
                    supportingText = if (nameTouched && !nameValid) {
                        { Text(if (isMarathi) "नाव आवश्यक आहे" else "Name is required") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.phone,
                    onValueChange = { viewModel.onBuyerPhoneChange(it) },
                    label = { Text(strings.buyerPhoneLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = form.address,
                    onValueChange = { viewModel.onBuyerAddressChange(it) },
                    label = { Text(strings.buyerAddressLabel) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.saveBuyer()
                },
                enabled = nameValid && !state.isLoading
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(strings.saveBuyerButton)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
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
        title = { Text(strings.recordSaleTab, fontWeight = FontWeight.Bold) },
        text = {
            NumberedFormSection(number = 1, title = strings.recordSaleTab) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Select Lot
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

                // Select Buyer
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
                        modifier = Modifier.weight(1f)
                    )
                }

                if (form.paymentStatus == SalePaymentStatus.PARTIAL) {
                    OutlinedTextField(
                        value = form.amountReceivedRupees,
                        onValueChange = { viewModel.onSaleAmountReceivedChange(it) },
                        label = { Text(strings.amountReceivedLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (form.paymentStatus != SalePaymentStatus.UNPAID) {
                    Text(strings.saleCashReceiverLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.onSaleCashReceivedByChange("OWNER") }) {
                            Text(if (form.cashReceivedBy == "OWNER") "✓ ${strings.ownerLabel}" else strings.ownerLabel)
                        }
                        OutlinedButton(onClick = { viewModel.onSaleCashReceivedByChange("PARTNER") }) {
                            Text(if (form.cashReceivedBy == "PARTNER") "✓ ${strings.partnerLabel}" else strings.partnerLabel)
                        }
                    }
                    if (!receiverSelected) Text(strings.saleCashReceiverRequired, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.recordSale()
                },
                enabled = saleValid
            ) {
                if (state.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(strings.saveSaleButton)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    )
}
