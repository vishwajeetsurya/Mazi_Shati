package com.example.ui.inventory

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Outbox
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import com.example.ui.components.BadgeStatus
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HeroKpiCard
import com.example.ui.components.InvoiceUploadCard
import com.example.ui.components.KrushiFeatureTopBar
import com.example.ui.components.KrushiFloatingActionButton
import com.example.ui.components.KrushiHeroMetric
import com.example.ui.components.KrushiSearchBar
import com.example.ui.components.NumberedFormSection
import com.example.ui.components.PrimaryButton
import com.example.ui.components.StandardTonalCard
import com.example.ui.components.StatusBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.EmeraldTrackDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: InventoryUiState,
    viewModel: InventoryViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.currentTab != InventoryTab.STOCK_LIST) {
            viewModel.selectTab(InventoryTab.STOCK_LIST)
        } else {
            onBackClick()
        }
    }

    val strings = state.strings
    val isMarathi = state.language == AppLanguage.MARATHI

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KrushiFeatureTopBar(
                title = strings.inventoryTitle,
                subtitle = if (isMarathi) "खते, बियाणे आणि औषधांचा साठा" else "Seeds, fertilizers, pesticides & stock usage",
                onBack = {
                    if (state.currentTab != InventoryTab.STOCK_LIST) {
                        viewModel.selectTab(InventoryTab.STOCK_LIST)
                    } else {
                        onBackClick()
                    }
                },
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
                                Icon(
                                    Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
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
        },
        floatingActionButton = {
            if (state.currentTab == InventoryTab.STOCK_LIST) {
                KrushiFloatingActionButton(
                    text = if (isMarathi) "नवीन साठा" else "Add Stock",
                    icon = Icons.Default.Add,
                    onClick = { viewModel.selectTab(InventoryTab.ADD_PURCHASE) }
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
                selectedTabIndex = state.currentTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = state.currentTab == InventoryTab.STOCK_LIST,
                    onClick = { viewModel.selectTab(InventoryTab.STOCK_LIST) },
                    text = { Text(strings.inventoryStockTab, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Inventory, contentDescription = null) },
                    modifier = Modifier.testTag("tab_stock_list")
                )
                Tab(
                    selected = state.currentTab == InventoryTab.ADD_PURCHASE,
                    onClick = { viewModel.selectTab(InventoryTab.ADD_PURCHASE) },
                    text = { Text(strings.addPurchaseTab, fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.AddShoppingCart, contentDescription = null) },
                    modifier = Modifier.testTag("tab_add_purchase")
                )
                Tab(
                    selected = state.currentTab == InventoryTab.LOG_USAGE,
                    onClick = { viewModel.selectTab(InventoryTab.LOG_USAGE) },
                    text = { Text(strings.logUsageTab, fontWeight = FontWeight.SemiBold) },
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

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<InventoryCategory?>(null) }

    val filteredItems = remember(items, searchQuery, selectedCategory) {
        items.filter { item ->
            val matchesCat = selectedCategory == null || item.categoryEnum == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                item.name.contains(searchQuery.trim(), ignoreCase = true) ||
                item.supplierName.contains(searchQuery.trim(), ignoreCase = true)
            matchesCat && matchesSearch
        }
    }

    val totalStockValue = remember(items) { items.sumOf { it.totalValueRupees }.toInt() }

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
            // Section 1: Inventory Dashboard KPI Card
            item {
                HeroKpiCard(
                    title = if (isMarathi) "कृषी साठा डॅशबोर्ड" else "Inventory Overview",
                    subtitle = if (isMarathi) "उपलब्ध साठा आणि कमी साठा सूचना" else "Total stock items, value & low-stock alerts",
                    metrics = listOf(
                        KrushiHeroMetric(
                            value = "${items.size}",
                            label = if (isMarathi) "एकूण वस्तू" else "Total Items",
                            icon = Icons.Default.Inventory
                        ),
                        KrushiHeroMetric(
                            value = "${state.lowStockItems.size}",
                            label = if (isMarathi) "कमी साठा" else "Low Stock",
                            icon = Icons.Default.Warning
                        ),
                        KrushiHeroMetric(
                            value = "₹$totalStockValue",
                            label = if (isMarathi) "साठा मूल्य" else "Stock Value",
                            icon = Icons.Default.CurrencyRupee
                        )
                    )
                )
            }

            // Low-Stock Banner if needed
            if (state.lowStockItems.isNotEmpty()) {
                item {
                    StandardTonalCard(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            Text(
                                text = if (isMarathi) "खालील खते/औषधांचा साठा संपत आला आहे. लगेच नवीन खरेदी करा:" else "The following inventory items are running critically low:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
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

            // Section 2: Search Bar
            item {
                KrushiSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = if (isMarathi) "बियाणे, खते किंवा औषध शोधा..." else "Search seeds, fertilizers, or supplier..."
                )
            }

            // Section 3: Category Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(if (isMarathi) "सर्व साठा" else "All Categories", fontWeight = FontWeight.SemiBold) },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                    items(InventoryCategory.values()) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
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

            if (filteredItems.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Inventory,
                        title = strings.noInventoryItems,
                        subtitle = if (isMarathi) "खरेदी केलेली खते, बियाणे आणि औषधांची नोंद करा." else "Add your seeds, fertilizers, and farm inputs to track stock levels.",
                        actionLabel = strings.addPurchaseTab,
                        onAction = { viewModel.selectTab(InventoryTab.ADD_PURCHASE) }
                    )
                }
            } else {
                items(filteredItems, key = { it.id }) { item ->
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

    val isOut = item.remainingQuantity <= 0.0
    val isLow = !isOut && item.isLowStock

    val statusBadgeLabel = when {
        isOut -> if (isMarathi) "साठा संपला" else "Out of stock"
        isLow -> if (isMarathi) "कमी साठा" else "Low stock"
        else -> if (isMarathi) "उपलब्ध" else "Available"
    }
    val statusBadgeType = when {
        isOut -> BadgeStatus.ERROR
        isLow -> BadgeStatus.WARNING
        else -> BadgeStatus.SUCCESS
    }

    StandardTonalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_card_${item.id}")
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
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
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
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!item.invoiceUrl.isNullOrBlank()) {
                            StatusBadge(
                                label = if (isMarathi) "बिल" else "Bill",
                                status = BadgeStatus.INFO
                            )
                        }
                        StatusBadge(
                            label = statusBadgeLabel,
                            status = statusBadgeType
                        )
                    }
                    Text(
                        text = "${item.remainingQuantity} / ${item.totalPurchasedQuantity} ${item.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = when {
                    isOut || isLow -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.primary
                },
                trackColor = EmeraldTrackDark
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isMarathi) {
                        "दर: ₹${item.unitPriceRupees.toInt()}/${item.unit} • एकूण मूल्य: ₹${item.totalValueRupees.toInt()}"
                    } else {
                        "Rate: ₹${item.unitPriceRupees.toInt()}/${item.unit} • Total Value: ₹${item.totalValueRupees.toInt()}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onLogUsage,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = if (isMarathi) "वजा करा (-)" else "Log Usage",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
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
private fun AddPurchaseContent(
    state: InventoryUiState,
    viewModel: InventoryViewModel,
    isMarathi: Boolean
) {
    val strings = state.strings
    val form = state.purchaseForm
    var nameTouched by remember { mutableStateOf(false) }
    var quantityTouched by remember { mutableStateOf(false) }
    var priceTouched by remember { mutableStateOf(false) }
    val quantityValue = form.quantity.toDoubleOrNull()
    val priceValue = form.unitPriceRupees.toDoubleOrNull()
    val purchaseReady = form.name.isNotBlank() && quantityValue != null && quantityValue > 0.0 &&
        priceValue != null && priceValue > 0.0 && !form.isSubmitting && !form.isUploadingInvoice

    var categoryExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = if (isMarathi) "त्वरित निवडा (Quick Suggestions):" else "Quick Suggestions:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                val suggestions = if (isMarathi) {
                    InventoryViewModel.quickPurchaseSuggestionsMarathi
                } else {
                    InventoryViewModel.quickPurchaseSuggestionsEnglish
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(suggestions) { suggestion ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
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

            // 01 — Item Information
            item {
                NumberedFormSection(
                    number = 1,
                    title = if (isMarathi) "वस्तूची माहिती" else "Item Information",
                    description = if (isMarathi) "वस्तूचे नाव आणि प्रकार निवडा" else "Enter item name and category"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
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
                    }
                }
            }

            // 02 — Stock Details
            item {
                NumberedFormSection(
                    number = 2,
                    title = if (isMarathi) "साठा प्रमाण" else "Stock Details",
                    description = if (isMarathi) "खरेदी केलेले प्रमाण, एकक आणि कमी साठा मर्यादा" else "Quantity, measurement unit & low-stock alert limit"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                        OutlinedTextField(
                            value = form.lowStockThreshold,
                            onValueChange = { viewModel.onPurchaseThresholdChange(it) },
                            label = { Text(strings.lowStockThresholdLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            // 03 — Pricing Information
            item {
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "दर आणि किंमत माहिती" else "Pricing Information",
                    description = if (isMarathi) "प्रति एकक दर आणि खर्च खात्यात ऑटो-नोंद" else "Unit rate and automatic expense ledger sync"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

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
                    }
                }
            }

            // Optional Invoice Image / Bill Upload + Global Save Action
            // (Additional Information / Farm restriction removed so inventory stock can be used across ANY farm)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    InvoiceUploadCard(
                        invoiceUrl = form.invoiceUrl,
                        isUploading = form.isUploadingInvoice,
                        isMarathi = isMarathi,
                        onImageSelected = { uri -> viewModel.onPurchaseInvoiceSelected(uri) },
                        onRemoveImage = { viewModel.onPurchaseInvoiceRemoved() },
                        testTagPrefix = "inventory_invoice_upload"
                    )

                    form.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    form.successMessage?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    PrimaryButton(
                        text = strings.savePurchaseButton,
                        enabled = purchaseReady,
                        loading = form.isSubmitting,
                        onClick = { viewModel.savePurchase() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_purchase_btn")
                    )

                    Spacer(modifier = Modifier.height(16.dp))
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
    val farmPlots = state.usageFarmPlots
    val availableCrops = remember(state.sessionCrops, form.selectedFarmId, form.selectedPlotId) {
        state.sessionCrops.filter { crop ->
            (form.selectedFarmId.isNullOrBlank() || crop.farmId == form.selectedFarmId) &&
                (form.selectedPlotId.isNullOrBlank() || crop.plotId == form.selectedPlotId)
        }
    }

    var itemExpanded by remember { mutableStateOf(false) }
    var farmExpanded by remember { mutableStateOf(false) }
    var plotExpanded by remember { mutableStateOf(false) }
    var cropExpanded by remember { mutableStateOf(false) }

    val selectedItem = items.find { it.id == form.selectedItemId }
    val selectedPlot = farmPlots.find { it.id == form.selectedPlotId }
    val selectedCrop = availableCrops.find { it.id == form.selectedCropId }
    var itemTouched by remember { mutableStateOf(false) }
    var quantityTouched by remember { mutableStateOf(false) }
    val usageQuantity = form.quantityToUse.toDoubleOrNull()
    val estimatedCostRupees = if (selectedItem != null && usageQuantity != null && usageQuantity > 0.0) {
        (usageQuantity * selectedItem.unitPricePaise) / 100.0
    } else 0.0
    val selectedCropLocked = selectedCrop?.isCompletedOrLocked == true
    val usageReady = selectedItem != null && usageQuantity != null && usageQuantity > 0.0 && !selectedCropLocked && !form.isSubmitting

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 01 — Stock Selection
            item {
                NumberedFormSection(
                    number = 1,
                    title = if (isMarathi) "साठा निवड" else "Stock Selection",
                    description = if (isMarathi) "वापरासाठी उपलब्ध साठा निवडा" else "Select inventory item and check available balance"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExposedDropdownMenuBox(
                            expanded = itemExpanded,
                            onExpandedChange = { itemExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = selectedItem?.let {
                                    if (isMarathi) "${it.name} (${it.remainingQuantity} ${it.unit} शिल्लक)"
                                    else "${it.name} (${it.remainingQuantity} ${it.unit} left)"
                                } ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(strings.selectItemToUse) },
                                isError = itemTouched && selectedItem == null,
                                supportingText = if (itemTouched && selectedItem == null) {
                                    { Text(if (isMarathi) "साठ्यातील वस्तू निवडा" else "Choose an inventory item") }
                                } else null,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = itemExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                shape = RoundedCornerShape(12.dp)
                            )

                            ExposedDropdownMenu(
                                expanded = itemExpanded,
                                onDismissRequest = { itemExpanded = false }
                            ) {
                                items.forEach { inv ->
                                    DropdownMenuItem(
                                        text = { Text("${inv.name} (${inv.remainingQuantity} ${inv.unit} • ₹${(inv.unitPricePaise / 100.0).toInt()}/${inv.unit})") },
                                        onClick = {
                                            viewModel.onUsageItemSelect(inv.id)
                                            itemTouched = true
                                            itemExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Prominent Available Stock Display
                        selectedItem?.let { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isMarathi) "उपलब्ध साठा (Available Stock)" else "Available Balance",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "${item.remainingQuantity} ${item.unit}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (item.unitPricePaise > 0L) {
                                            Text(
                                                text = if (isMarathi) "दर: ₹%.2f / %s".format(item.unitPriceRupees, item.unit)
                                                else "Rate: ₹%.2f / %s".format(item.unitPriceRupees, item.unit),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    StatusBadge(
                                        label = if (item.isLowStock) (if (isMarathi) "कमी साठा" else "Low Stock") else (if (isMarathi) "उपलब्ध" else "In Stock"),
                                        status = if (item.isLowStock) BadgeStatus.WARNING else BadgeStatus.SUCCESS
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 02 — Usage Information
            item {
                NumberedFormSection(
                    number = 2,
                    title = if (isMarathi) "वापराची माहिती" else "Usage Information",
                    description = if (isMarathi) "वापरलेले प्रमाण, शेत, प्लॉट आणि पीक निवडा" else "Enter quantity used and select target farm, plot & crop"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = form.quantityToUse,
                            onValueChange = {
                                quantityTouched = true
                                viewModel.onUsageQuantityChange(it)
                            },
                            label = { Text(strings.quantityToUse) },
                            placeholder = { Text(if (isMarathi) "उदा. 4" else "e.g. 4") },
                            isError = quantityTouched && (usageQuantity == null || usageQuantity <= 0.0),
                            supportingText = if (quantityTouched && (usageQuantity == null || usageQuantity <= 0.0)) {
                                { Text(if (isMarathi) "प्रमाण शून्यापेक्षा जास्त असावे" else "Quantity must be greater than zero") }
                            } else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        // Live Calculated Stock Cost Preview
                        if (estimatedCostRupees > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isMarathi) "अंदाजित साठा खर्च" else "Calculated Stock Cost",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "₹%.2f".format(estimatedCostRupees),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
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

                        // Show Target Plot only if this farm has configured plots
                        if (farmPlots.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = plotExpanded,
                                onExpandedChange = { plotExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedPlot?.name ?: (if (isMarathi) "संपूर्ण शेत (सर्व प्लॉट)" else "All Plots / Whole Farm"),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(if (isMarathi) "प्लॉट निवडा (पर्यायी)" else "Target Plot (Optional)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = plotExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = plotExpanded,
                                    onDismissRequest = { plotExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isMarathi) "संपूर्ण शेत (सर्व प्लॉट)" else "All Plots / Whole Farm") },
                                        onClick = {
                                            viewModel.onUsagePlotSelect(null)
                                            plotExpanded = false
                                        }
                                    )
                                    farmPlots.forEach { plot ->
                                        DropdownMenuItem(
                                            text = { Text("${plot.name} (${plot.area} ${plot.unitEnum.labelEn})") },
                                            onClick = {
                                                viewModel.onUsagePlotSelect(plot.id)
                                                plotExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Target Crop dropdown (optional)
                        if (availableCrops.isNotEmpty()) {
                            ExposedDropdownMenuBox(
                                expanded = cropExpanded,
                                onExpandedChange = { cropExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = selectedCrop?.let {
                                        if (it.isCompletedOrLocked) "${it.cropName} (LOCKED)" else it.cropName
                                    } ?: (if (isMarathi) "सामान्य / पीक निश्चित नाही" else "General / Unassigned Crop"),
                                    onValueChange = {},
                                    readOnly = true,
                                    isError = selectedCropLocked,
                                    supportingText = if (selectedCropLocked) {
                                        {
                                            Text(
                                                if (isMarathi) "हे पीक पूर्ण आणि लॉक आहे."
                                                else "This crop session is Completed & Locked."
                                            )
                                        }
                                    } else null,
                                    label = { Text(if (isMarathi) "पीक निवडा (पर्यायी)" else "Target Crop (Optional)") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = cropExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                ExposedDropdownMenu(
                                    expanded = cropExpanded,
                                    onDismissRequest = { cropExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isMarathi) "सामान्य / पीक निश्चित नाही" else "General / Unassigned Crop") },
                                        onClick = {
                                            viewModel.onUsageCropSelect(null)
                                            cropExpanded = false
                                        }
                                    )
                                    availableCrops.forEach { crop ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(crop.cropName)
                                                    if (crop.isCompletedOrLocked) {
                                                        StatusBadge(label = "LOCKED", status = BadgeStatus.WARNING)
                                                    }
                                                }
                                            },
                                            enabled = !crop.isCompletedOrLocked,
                                            onClick = {
                                                viewModel.onUsageCropSelect(crop.id)
                                                cropExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Direct Link to Main Farm Expenses Switch
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (form.recordAsExpense) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = if (isMarathi) "शेत खर्चामध्ये देखील नोंदवा" else "Also record as Farm Expense",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isMarathi) {
                                            "वापरलेल्या साठ्याची किंमत थेट मुख्य शेत खर्च आणि नफा-तोटा अहवालात जोडली जाईल."
                                        } else {
                                            "Automatically records stock cost in Farm Expenses & P&L without double-counting."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = form.recordAsExpense,
                                    onCheckedChange = { viewModel.onUsageRecordAsExpenseToggle(it) },
                                    modifier = Modifier.testTag("usage_record_as_expense_switch")
                                )
                            }
                        }
                    }
                }
            }

            // 03 — Additional Details
            item {
                NumberedFormSection(
                    number = 3,
                    title = if (isMarathi) "अतिरिक्त तपशील" else "Additional Details",
                    description = if (isMarathi) "वापराचे कारण आणि टीप" else "Application purpose and notes"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = form.purpose,
                            onValueChange = { viewModel.onUsagePurposeChange(it) },
                            label = { Text(if (isMarathi) "वापराचे कारण" else "Application Purpose") },
                            placeholder = { Text(if (isMarathi) "उदा. पेरणीवेळी पहिला डोस" else "e.g. Basal dose at sowing") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = { viewModel.onUsageNotesChange(it) },
                            label = { Text(if (isMarathi) "टीप / टीपण" else "Notes") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        form.errorMessage?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }

                        form.successMessage?.let {
                            Text(
                                it,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        PrimaryButton(
                            text = strings.saveUsageButton,
                            enabled = usageReady,
                            loading = form.isSubmitting,
                            onClick = { viewModel.saveUsage() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_usage_btn")
                        )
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
}

@Composable
private fun TransactionRow(tx: InventoryTransaction, isMarathi: Boolean) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val dateText = dateFormat.format(Date(tx.transactionDateMillis))

    val isPurchase = tx.transactionType == "PURCHASE"

    StandardTonalCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusBadge(
                        label = if (isPurchase) (if (isMarathi) "खरेदी (+)" else "Purchase (+)") else (if (isMarathi) "वापर (-)" else "Usage (-)"),
                        status = if (isPurchase) BadgeStatus.SUCCESS else BadgeStatus.WARNING
                    )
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
