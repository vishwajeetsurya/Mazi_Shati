package com.example.ui.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.model.inventory.InventoryCategory
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.inventory.InventoryTransaction
import com.example.ui.i18n.AppLanguage
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.NumberedFormSection
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.Krushi700
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InventoryScreen(
    state: InventoryUiState,
    viewModel: InventoryViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackClick() }

    val strings = state.strings
    val isMarathi = state.language == AppLanguage.MARATHI

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = strings.inventoryTitle,
                onBack = onBackClick,
                backModifier = Modifier.testTag("inventory_back_button"),
                actions = {
                    if (state.lowStockItems.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.padding(end = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${state.lowStockItems.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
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
            TabRow(
                selectedTabIndex = state.currentTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = state.currentTab == InventoryTab.STOCK_LIST,
                    onClick = { viewModel.selectTab(InventoryTab.STOCK_LIST) },
                    text = { Text(strings.inventoryStockTab, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Inventory, contentDescription = null) },
                    modifier = Modifier.testTag("tab_stock_list")
                )
                Tab(
                    selected = state.currentTab == InventoryTab.ADD_PURCHASE,
                    onClick = { viewModel.selectTab(InventoryTab.ADD_PURCHASE) },
                    text = { Text(strings.addPurchaseTab, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = null) },
                    modifier = Modifier.testTag("tab_add_purchase")
                )
                Tab(
                    selected = state.currentTab == InventoryTab.LOG_USAGE,
                    onClick = { viewModel.selectTab(InventoryTab.LOG_USAGE) },
                    text = { Text(strings.logUsageTab, fontWeight = FontWeight.Bold) },
                    icon = { Icon(Icons.Default.Outbox, contentDescription = null) },
                    modifier = Modifier.testTag("tab_log_usage")
                )
            }

            when (state.currentTab) {
                InventoryTab.STOCK_LIST -> StockListContent(state, viewModel, isMarathi)
                InventoryTab.ADD_PURCHASE -> AddPurchaseContent(state, viewModel, isMarathi)
                InventoryTab.LOG_USAGE -> LogUsageContent(state, viewModel, isMarathi)
            }
        }
    }
}

@Composable
private fun StockListContent(
    state: InventoryUiState,
    viewModel: InventoryViewModel,
    isMarathi: Boolean
) {
    val strings = state.strings
    val items = state.items

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.lowStockItems.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.lowStockAlertBanner,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isMarathi) "खालील खते/औषधांचा साठा संपत आला आहे. लगेच नवीन खरेदी करा:" else "The following inventory items are running critically low:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        state.lowStockItems.forEach { item ->
                            Text(
                                text = "• ${item.name}: ${item.remainingQuantity} ${item.unit} ${if (isMarathi) "शिल्लक (मर्यादा: ${item.lowStockThreshold})" else "left (limit: ${item.lowStockThreshold})"}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.noInventoryItems,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { viewModel.selectTab(InventoryTab.ADD_PURCHASE) }) {
                            Text(strings.addPurchaseTab)
                        }
                    }
                }
            }
        } else {
            items(items, key = { it.id }) { item ->
                InventoryItemCard(
                    item = item,
                    isMarathi = isMarathi,
                    onLogUsage = {
                        viewModel.onUsageItemSelect(item.id)
                        viewModel.selectTab(InventoryTab.LOG_USAGE)
                    },
                    onEdit = { viewModel.startEditItem(item) },
                    onDelete = { viewModel.deleteItem(item.id) }
                )
            }
        }
    }
}

@Composable
private fun InventoryItemCard(
    item: InventoryItem,
    isMarathi: Boolean,
    onLogUsage: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = if (item.totalPurchasedQuantity > 0) {
        (item.remainingQuantity / item.totalPurchasedQuantity).toFloat().coerceIn(0f, 1f)
    } else 0f

    val isLow = item.isLowStock

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLow) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.categoryEnum.labelMr.takeIf { isMarathi } ?: item.categoryEnum.labelEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLow) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${item.remainingQuantity} / ${item.totalPurchasedQuantity} ${item.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isLow) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "दर: ₹${item.unitPriceRupees.toInt()}/${item.unit} • एकूण मूल्य: ₹${item.totalValueRupees.toInt()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onLogUsage,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(if (isMarathi) "वजा करा (-)" else "Log Usage")
                    }

                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPurchaseContent(
    state: InventoryUiState,
    viewModel: InventoryViewModel,
    isMarathi: Boolean
) {
    val strings = state.strings
    val form = state.purchaseForm
    val farms = state.farms
    var nameTouched by remember { mutableStateOf(false) }
    var quantityTouched by remember { mutableStateOf(false) }
    var priceTouched by remember { mutableStateOf(false) }
    val quantityValue = form.quantity.toDoubleOrNull()
    val priceValue = form.unitPriceRupees.toDoubleOrNull()
    val purchaseReady = form.name.isNotBlank() && quantityValue != null && quantityValue > 0.0 &&
        priceValue != null && priceValue > 0.0 && !form.isSubmitting

    var categoryExpanded by remember { mutableStateOf(false) }
    var farmExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = if (isMarathi) "त्वरित निवडा (Quick Suggestions):" else "Quick Suggestions:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InventoryViewModel.quickPurchaseSuggestionsMarathi) { suggestion ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.clickable { viewModel.onPurchaseNameChange(suggestion) }
                    ) {
                        Text(
                            text = suggestion,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "खरेदीची माहिती" else "Purchase details",
                description = if (isMarathi) "साठा आणि खर्च नोंद तयार करा" else "Add stock and its purchase record"
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {

                    OutlinedTextField(
                        value = form.name,
                        onValueChange = {
                            nameTouched = true
                            viewModel.onPurchaseNameChange(it)
                        },
                        label = { Text(strings.itemNameLabel) },
                        placeholder = { Text(strings.itemNameHint) },
                        isError = nameTouched && form.name.isBlank(),
                        supportingText = if (nameTouched && form.name.isBlank()) {
                            { Text(if (isMarathi) "नाव आवश्यक आहे" else "Item name is required") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inventory_item_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = form.category.labelMr.takeIf { isMarathi } ?: form.category.labelEn,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.categoryLabel) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            InventoryCategory.values().forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(if (isMarathi) cat.labelMr else cat.labelEn) },
                                    onClick = {
                                        viewModel.onPurchaseCategorySelect(cat)
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = form.quantity,
                            onValueChange = {
                                quantityTouched = true
                                viewModel.onPurchaseQuantityChange(it)
                            },
                            label = { Text(strings.quantityLabel) },
                            isError = quantityTouched && (quantityValue == null || quantityValue <= 0.0),
                            supportingText = if (quantityTouched && (quantityValue == null || quantityValue <= 0.0)) {
                                { Text(if (isMarathi) "प्रमाण शून्यापेक्षा जास्त असावे" else "Quantity must be greater than zero") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = form.unit,
                            onValueChange = { viewModel.onPurchaseUnitSelect(it) },
                            label = { Text(strings.unitLabel) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = form.unitPriceRupees,
                            onValueChange = {
                                priceTouched = true
                                viewModel.onPurchaseUnitPriceChange(it)
                            },
                            label = { Text(strings.unitPriceLabel) },
                            isError = priceTouched && (priceValue == null || priceValue <= 0.0),
                            supportingText = if (priceTouched && (priceValue == null || priceValue <= 0.0)) {
                                { Text(if (isMarathi) "दर शून्यापेक्षा जास्त असावा" else "Unit price must be greater than zero") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = form.lowStockThreshold,
                            onValueChange = { viewModel.onPurchaseThresholdChange(it) },
                            label = { Text(strings.lowStockThresholdLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = form.supplierName,
                        onValueChange = { viewModel.onPurchaseSupplierChange(it) },
                        label = { Text(strings.supplierLabel) },
                        placeholder = { Text(strings.supplierHint) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ExposedDropdownMenuBox(
                        expanded = farmExpanded,
                        onExpandedChange = { farmExpanded = it }
                    ) {
                        val selectedFarm = farms.find { it.id == form.selectedFarmId }
                        OutlinedTextField(
                            value = selectedFarm?.farmName ?: (if (isMarathi) "सामान्य शेत (General)" else "General Farm"),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isMarathi) "शेत निवडा" else "Select Farm") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = farmExpanded,
                            onDismissRequest = { farmExpanded = false }
                        ) {
                            farms.forEach { farm ->
                                DropdownMenuItem(
                                    text = { Text(farm.farmName) },
                                    onClick = {
                                        viewModel.onPurchaseFarmSelect(farm.id)
                                        farmExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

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
                                    text = if (isMarathi) "खर्च नोंदवहीमध्ये ऑटो-जोडा" else "Auto Expense Creation",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isMarathi) "खरेदी रक्कम आपोआप खर्च खात्यात जमा होईल" else "Creates matching expense record",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = form.autoCreateExpense,
                                onCheckedChange = { viewModel.onPurchaseAutoExpenseToggle(it) }
                            )
                        }
                    }

                    form.errorMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    form.successMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.savePurchase() },
                        enabled = purchaseReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_purchase_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.savePurchaseButton, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogUsageContent(
    state: InventoryUiState,
    viewModel: InventoryViewModel,
    isMarathi: Boolean
) {
    val strings = state.strings
    val form = state.usageForm
    val items = state.items
    val farms = state.farms

    var itemExpanded by remember { mutableStateOf(false) }
    var farmExpanded by remember { mutableStateOf(false) }

    val selectedItem = items.find { it.id == form.selectedItemId }
    var itemTouched by remember { mutableStateOf(false) }
    var quantityTouched by remember { mutableStateOf(false) }
    val usageQuantity = form.quantityToUse.toDoubleOrNull()
    val usageReady = selectedItem != null && usageQuantity != null && usageQuantity > 0.0 && !form.isSubmitting

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            NumberedFormSection(
                number = 1,
                title = if (isMarathi) "साठा वापर नोंद" else "Inventory usage",
                description = if (isMarathi) "वापरलेला साठा आणि संबंधित शेत निवडा" else "Choose the stock item and farm where it was used"
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {

                    ExposedDropdownMenuBox(
                        expanded = itemExpanded,
                        onExpandedChange = { itemExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedItem?.let { "${it.name} (${it.remainingQuantity} ${it.unit} शिल्लक)" } ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectItemToUse) },
                            isError = itemTouched && selectedItem == null,
                            supportingText = if (itemTouched && selectedItem == null) {
                                { Text(if (isMarathi) "साठ्यातील वस्तू निवडा" else "Choose an inventory item") }
                            } else null,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = itemExpanded,
                            onDismissRequest = { itemExpanded = false }
                        ) {
                            items.forEach { inv ->
                                DropdownMenuItem(
                                    text = { Text("${inv.name} (${inv.remainingQuantity} ${inv.unit})") },
                                    onClick = {
                                        viewModel.onUsageItemSelect(inv.id)
                                        itemTouched = true
                                        itemExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = form.quantityToUse,
                        onValueChange = {
                            quantityTouched = true
                            viewModel.onUsageQuantityChange(it)
                        },
                        label = { Text(strings.quantityToUse) },
                        placeholder = { Text("उदा. 4") },
                        isError = quantityTouched && (usageQuantity == null || usageQuantity <= 0.0),
                        supportingText = if (quantityTouched && (usageQuantity == null || usageQuantity <= 0.0)) {
                            { Text(if (isMarathi) "प्रमाण शून्यापेक्षा जास्त असावे" else "Quantity must be greater than zero") }
                        } else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    ExposedDropdownMenuBox(
                        expanded = farmExpanded,
                        onExpandedChange = { farmExpanded = it }
                    ) {
                        val selectedFarm = farms.find { it.id == form.selectedFarmId }
                        OutlinedTextField(
                            value = selectedFarm?.farmName ?: (if (isMarathi) "सामान्य शेत वापर" else "General Farm Application"),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isMarathi) "कोणत्या शेतात वापरले?" else "Target Farm") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = farmExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = farmExpanded,
                            onDismissRequest = { farmExpanded = false }
                        ) {
                            farms.forEach { farm ->
                                DropdownMenuItem(
                                    text = { Text(farm.farmName) },
                                    onClick = {
                                        viewModel.onUsageFarmSelect(farm.id)
                                        farmExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = form.purpose,
                        onValueChange = { viewModel.onUsagePurposeChange(it) },
                        label = { Text(if (isMarathi) "वापराचे कारण" else "Application Purpose") },
                        placeholder = { Text("उदा. पेरणीवेळी पहिला डोस") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = form.notes,
                        onValueChange = { viewModel.onUsageNotesChange(it) },
                        label = { Text(if (isMarathi) "टीप / टीपण" else "Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    form.errorMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    form.successMessage?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = { viewModel.saveUsage() },
                        enabled = usageReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_usage_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (form.isSubmitting) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(strings.saveUsageButton, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = if (isMarathi) "साठा वापर इतिहास (Usage History)" else "Usage Ledger",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.transactions.isEmpty()) {
            item {
                Text(
                    text = strings.noUsagesYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.transactions, key = { it.id }) { tx ->
                TransactionRow(tx = tx, isMarathi = isMarathi)
            }
        }
    }
}

@Composable
private fun TransactionRow(tx: InventoryTransaction, isMarathi: Boolean) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateText = dateFormat.format(Date(tx.transactionDateMillis))

    val isPurchase = tx.transactionType == "PURCHASE"

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isPurchase) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = if (isPurchase) (if (isMarathi) "खरेदी (+)" else "Purchase (+)") else (if (isMarathi) "वापर (-)" else "Usage (-)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tx.itemName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$dateText • ${tx.purpose} ${if (!tx.farmName.isNullOrBlank()) "(${tx.farmName})" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${if (isPurchase) "+" else "-"}${tx.quantity} ${tx.unit}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isPurchase) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}
