package com.example.ui.inventory

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.CloudinaryUploadHelper
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.inventory.InventoryCategory
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.inventory.InventoryTransaction
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreInventoryRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InventoryTab {
    STOCK_LIST,
    ADD_PURCHASE,
    LOG_USAGE
}

data class PurchaseFormState(
    val editingItemId: String? = null,
    val name: String = "10:26:26 (IFFCO)",
    val category: InventoryCategory = InventoryCategory.FERTILIZERS,
    val quantity: String = "10",
    val unit: String = "Bags",
    val unitPriceRupees: String = "1470",
    val lowStockThreshold: String = "2",
    val supplierName: String = "",
    val selectedFarmId: String? = null,
    val selectedCropId: String? = null,
    val autoCreateExpense: Boolean = true,
    val actualPayer: String = "OWNER",
    val invoiceUrl: String? = null,
    val isUploadingInvoice: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

data class UsageFormState(
    val selectedItemId: String? = null,
    val selectedFarmId: String? = null,
    val selectedPlotId: String? = null,
    val selectedCropId: String? = null,
    val quantityToUse: String = "",
    val purpose: String = "Field Application",
    val notes: String = "",
    val recordAsExpense: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

data class InventoryUiState(
    val currentTab: InventoryTab = InventoryTab.STOCK_LIST,
    val items: List<InventoryItem> = emptyList(),
    val lowStockItems: List<InventoryItem> = emptyList(),
    val transactions: List<InventoryTransaction> = emptyList(),
    val farms: List<Farm> = emptyList(),
    val usageFarmPlots: List<Plot> = emptyList(),
    val sessionCrops: List<SessionCrop> = emptyList(),
    val purchaseForm: PurchaseFormState = PurchaseFormState(),
    val usageForm: UsageFormState = UsageFormState(),
    val language: AppLanguage = AppLanguage.ENGLISH
) {
    val strings: AppStrings
        get() = getAppStrings(language)
}

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }
    private val inventoryRepo = FirestoreInventoryRepository.create(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)

    private val _uidFlow = MutableStateFlow(userPrefsRepo.resolveAuthenticatedUid())
    private val currentUid: String
        get() = _uidFlow.value.ifBlank { userPrefsRepo.resolveEffectiveUid() }

    private val authStateListener = FirebaseAuth.AuthStateListener { _ ->
        _uidFlow.value = userPrefsRepo.resolveAuthenticatedUid()
    }

    init {
        viewModelScope.launch {
            userPrefsRepo.userProfile.collect {
                _uidFlow.value = userPrefsRepo.resolveAuthenticatedUid()
            }
        }
        try {
            auth.addAuthStateListener(authStateListener)
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        try {
            auth.removeAuthStateListener(authStateListener)
        } catch (_: Exception) {}
    }

    private val _currentTab = MutableStateFlow(InventoryTab.STOCK_LIST)
    private val _purchaseForm = MutableStateFlow(PurchaseFormState())
    private val _usageForm = MutableStateFlow(UsageFormState())

    private val _itemsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) inventoryRepo.observeInventoryItems(uid) else flowOf(emptyList())
    }

    private val _transactionsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) inventoryRepo.observeInventoryTransactions(uid) else flowOf(emptyList())
    }

    private val _farmsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) farmRepo.observeFarms(uid) else flowOf(emptyList())
    }

    private val _sessionCropsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) farmRepo.observeAllSessionCrops(uid) else flowOf(emptyList())
    }

    private val _usagePlotsFlow = combine(
        _uidFlow,
        _usageForm.map { it.selectedFarmId }.distinctUntilChanged(),
        _farmsFlow.map { it.firstOrNull()?.id }.distinctUntilChanged()
    ) { uid, selectedFarmId, fallbackFarmId ->
        uid to (selectedFarmId ?: fallbackFarmId)
    }.flatMapLatest { (uid, farmId) ->
        if (uid.isNotBlank() && !farmId.isNullOrBlank()) {
            farmRepo.observePlots(uid, farmId)
        } else {
            flowOf(emptyList())
        }
    }

    private data class FormBundle(
        val tab: InventoryTab,
        val purchaseForm: PurchaseFormState,
        val usageForm: UsageFormState,
        val language: AppLanguage
    )

    private data class DataBundle(
        val items: List<InventoryItem>,
        val transactions: List<InventoryTransaction>,
        val farms: List<Farm>,
        val usagePlots: List<Plot>,
        val sessionCrops: List<SessionCrop>
    )

    private val _formBundle = combine(_currentTab, _purchaseForm, _usageForm, userPrefsRepo.userProfile) { tab, purchase, usage, profile ->
        FormBundle(tab, purchase, usage, profile.language)
    }

    private val _dataBundle = combine(
        _itemsFlow,
        _transactionsFlow,
        _farmsFlow,
        _usagePlotsFlow,
        _sessionCropsFlow
    ) { items, txs, farms, plots, crops ->
        DataBundle(items, txs, farms, plots, crops)
    }

    val uiState: StateFlow<InventoryUiState> = combine(_formBundle, _dataBundle) { forms, data ->
        val lowStock = data.items.filter { it.isLowStock }

        // Inventory items are global and usable across any farm (no farm restriction forced)
        val updatedPurchaseForm = forms.purchaseForm

        val updatedUsageForm = if (forms.usageForm.selectedItemId == null && data.items.isNotEmpty()) {
            forms.usageForm.copy(
                selectedItemId = data.items.first().id,
                selectedFarmId = forms.usageForm.selectedFarmId ?: data.farms.firstOrNull()?.id
            )
        } else if (forms.usageForm.selectedFarmId == null && data.farms.isNotEmpty()) {
            forms.usageForm.copy(selectedFarmId = data.farms.first().id)
        } else forms.usageForm

        InventoryUiState(
            currentTab = forms.tab,
            items = data.items,
            lowStockItems = lowStock,
            transactions = data.transactions,
            farms = data.farms,
            usageFarmPlots = data.usagePlots,
            sessionCrops = data.sessionCrops,
            purchaseForm = updatedPurchaseForm,
            usageForm = updatedUsageForm,
            language = forms.language
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = InventoryUiState()
    )

    fun selectTab(tab: InventoryTab) {
        _currentTab.value = tab
    }

    // --- Purchase Form Actions ---
    fun onPurchaseNameChange(name: String) {
        _purchaseForm.update { it.copy(name = name, errorMessage = null) }
    }

    fun onPurchaseCategorySelect(category: InventoryCategory) {
        _purchaseForm.update { it.copy(category = category) }
    }

    fun onPurchaseQuantityChange(qty: String) {
        val filtered = qty.filter { it.isDigit() || it == '.' }
        _purchaseForm.update { it.copy(quantity = filtered, errorMessage = null) }
    }

    fun onPurchaseUnitSelect(unit: String) {
        _purchaseForm.update { it.copy(unit = unit) }
    }

    fun onPurchaseUnitPriceChange(price: String) {
        val filtered = price.filter { it.isDigit() || it == '.' }
        _purchaseForm.update { it.copy(unitPriceRupees = filtered, errorMessage = null) }
    }

    fun onPurchaseThresholdChange(limit: String) {
        val filtered = limit.filter { it.isDigit() || it == '.' }
        _purchaseForm.update { it.copy(lowStockThreshold = filtered) }
    }

    fun onPurchaseSupplierChange(supplier: String) {
        _purchaseForm.update { it.copy(supplierName = supplier) }
    }

    fun onPurchaseFarmSelect(farmId: String?) {
        _purchaseForm.update { it.copy(selectedFarmId = farmId) }
    }

    fun onPurchaseAutoExpenseToggle(enabled: Boolean) {
        _purchaseForm.update { it.copy(autoCreateExpense = enabled) }
    }

    fun onPurchaseInvoiceSelected(uri: Uri) {
        _purchaseForm.update { it.copy(isUploadingInvoice = true, errorMessage = null) }
        viewModelScope.launch {
            val result = CloudinaryUploadHelper.uploadInvoiceImage(
                context = getApplication(),
                ownerUid = currentUid,
                imageUri = uri
            )
            result.fold(
                onSuccess = { uploaded ->
                    _purchaseForm.update {
                        it.copy(invoiceUrl = uploaded.url, isUploadingInvoice = false)
                    }
                },
                onFailure = { err ->
                    _purchaseForm.update {
                        it.copy(
                            isUploadingInvoice = false,
                            errorMessage = err.localizedMessage ?: "Failed to attach invoice image"
                        )
                    }
                }
            )
        }
    }

    fun onPurchaseInvoiceRemoved() {
        _purchaseForm.update { it.copy(invoiceUrl = null) }
    }

    fun savePurchase() {
        val uid = currentUid
        if (uid.isBlank()) return

        val form = _purchaseForm.value
        if (form.isSubmitting || form.isUploadingInvoice) return
        val strings = uiState.value.strings

        val qty = form.quantity.toDoubleOrNull()
        val priceRupees = form.unitPriceRupees.toDoubleOrNull()

        if (form.name.trim().isEmpty() || qty == null || qty <= 0.0 || priceRupees == null || priceRupees <= 0.0) {
            _purchaseForm.update { it.copy(errorMessage = strings.fillAllFieldsError) }
            return
        }

        val limit = form.lowStockThreshold.toDoubleOrNull() ?: 2.0
        val pricePaise = (priceRupees * 100).toLong()

        val item = InventoryItem(
            ownerUid = uid,
            name = form.name.trim(),
            category = form.category.name,
            totalPurchasedQuantity = qty,
            remainingQuantity = qty,
            unit = form.unit,
            unitPricePaise = pricePaise,
            lowStockThreshold = limit,
            supplierName = form.supplierName.trim(),
            invoiceUrl = form.invoiceUrl,
            status = "ACTIVE"
        )

        _purchaseForm.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }

        viewModelScope.launch {
            try {
                if (!form.editingItemId.isNullOrBlank()) {
                    inventoryRepo.updateInventoryItem(
                        ownerUid = uid,
                        item = item.copy(id = form.editingItemId)
                    )
                } else {
                    inventoryRepo.addInventoryPurchase(
                        ownerUid = uid,
                        item = item,
                        autoCreateExpense = form.autoCreateExpense,
                        farmId = null,
                        farmName = null,
                        cropId = null,
                        actualPayer = form.actualPayer
                    )
                }

                _purchaseForm.update {
                    PurchaseFormState(
                        successMessage = strings.purchaseSavedSuccess
                    )
                }
                _currentTab.value = InventoryTab.STOCK_LIST
            } catch (e: Exception) {
                _purchaseForm.update { it.copy(errorMessage = e.message ?: "Error saving purchase") }
                _purchaseForm.update { it.copy(isSubmitting = false) }
            }
        }
    }

    // --- Usage Form Actions ---
    fun onUsageItemSelect(itemId: String) {
        _usageForm.update { it.copy(selectedItemId = itemId, errorMessage = null) }
    }

    fun onUsageFarmSelect(farmId: String?) {
        _usageForm.update {
            it.copy(
                selectedFarmId = farmId,
                selectedPlotId = null,
                selectedCropId = null,
                errorMessage = null
            )
        }
    }

    fun onUsagePlotSelect(plotId: String?) {
        _usageForm.update { it.copy(selectedPlotId = plotId, selectedCropId = null, errorMessage = null) }
    }

    fun onUsageCropSelect(cropId: String?) {
        _usageForm.update { it.copy(selectedCropId = cropId, errorMessage = null) }
    }

    fun onUsageRecordAsExpenseToggle(enabled: Boolean) {
        _usageForm.update { it.copy(recordAsExpense = enabled, errorMessage = null) }
    }

    fun onUsageQuantityChange(qty: String) {
        val filtered = qty.filter { it.isDigit() || it == '.' }
        _usageForm.update { it.copy(quantityToUse = filtered, errorMessage = null) }
    }

    fun onUsagePurposeChange(purpose: String) {
        _usageForm.update { it.copy(purpose = purpose) }
    }

    fun onUsageNotesChange(notes: String) {
        _usageForm.update { it.copy(notes = notes) }
    }

    fun saveUsage() {
        val uid = currentUid
        if (uid.isBlank()) return

        val stateSnapshot = uiState.value
        val form = stateSnapshot.usageForm
        if (form.isSubmitting) return
        val strings = stateSnapshot.strings
        val isMarathi = stateSnapshot.language == AppLanguage.MARATHI
        val qty = form.quantityToUse.toDoubleOrNull()

        if (form.selectedItemId.isNullOrBlank() || qty == null || qty <= 0.0) {
            _usageForm.update { it.copy(errorMessage = strings.fillAllFieldsError) }
            return
        }

        val farm = stateSnapshot.farms.find { it.id == form.selectedFarmId }
        val plot = stateSnapshot.usageFarmPlots.find { it.id == form.selectedPlotId }
        val crop = stateSnapshot.sessionCrops.find { it.id == form.selectedCropId }

        if (crop != null && crop.isCompletedOrLocked) {
            _usageForm.update {
                it.copy(
                    errorMessage = if (isMarathi) {
                        "पूर्ण आणि लॉक केलेल्या पिकावर साठा वापर नोंदवता येत नाही."
                    } else {
                        "Cannot log inventory usage for a completed/locked crop session."
                    }
                )
            }
            return
        }

        _usageForm.update { it.copy(isSubmitting = true, errorMessage = null, successMessage = null) }

        viewModelScope.launch {
            try {
                val success = inventoryRepo.recordItemUsage(
                    ownerUid = uid,
                    itemId = form.selectedItemId,
                    quantityUsed = qty,
                    farmId = farm?.id,
                    farmName = farm?.farmName,
                    plotId = plot?.id ?: crop?.plotId,
                    plotName = plot?.name,
                    farmSessionId = crop?.sessionId,
                    cropId = crop?.id,
                    cropName = crop?.cropName,
                    purpose = form.purpose.trim(),
                    notes = form.notes.trim(),
                    recordAsExpense = form.recordAsExpense,
                    actualPayer = "OWNER"
                )

                if (success) {
                    val savedMsg = if (form.recordAsExpense) {
                        if (isMarathi) "साठा वापर आणि शेत खर्च यशस्वीरित्या नोंदवला!" else "Stock usage logged & recorded in Farm Expenses!"
                    } else {
                        strings.usageSavedSuccess
                    }
                    _usageForm.update {
                        UsageFormState(
                            selectedItemId = form.selectedItemId,
                            selectedFarmId = form.selectedFarmId,
                            recordAsExpense = form.recordAsExpense,
                            successMessage = savedMsg
                        )
                    }
                    _currentTab.value = InventoryTab.STOCK_LIST
                } else {
                    _usageForm.update { it.copy(isSubmitting = false, errorMessage = "Insufficient stock or item not found.") }
                }
            } catch (e: Exception) {
                _usageForm.update { it.copy(isSubmitting = false, errorMessage = e.message ?: "Error logging usage") }
            }
        }
    }

    fun startEditItem(item: InventoryItem) {
        _purchaseForm.update {
            it.copy(
                editingItemId = item.id,
                name = item.name,
                category = item.categoryEnum,
                quantity = item.remainingQuantity.toString(),
                unit = item.unit,
                unitPriceRupees = (item.unitPricePaise / 100.0).toInt().toString(),
                lowStockThreshold = item.lowStockThreshold.toString(),
                supplierName = item.supplierName,
                invoiceUrl = item.invoiceUrl,
                isUploadingInvoice = false,
                errorMessage = null,
                successMessage = null
            )
        }
        _currentTab.value = InventoryTab.ADD_PURCHASE
    }

    fun deleteTransaction(txId: String) {
        val uid = currentUid
        if (uid.isBlank()) return
        viewModelScope.launch {
            inventoryRepo.deleteInventoryTransaction(uid, txId)
        }
    }

    fun deleteItem(id: String) {
        val uid = currentUid
        if (uid.isBlank()) return
        viewModelScope.launch {
            inventoryRepo.deleteInventoryItem(uid, id)
        }
    }

    companion object {
        val quickPurchaseSuggestionsEnglish = listOf(
            "10:26:26 (IFFCO)",
            "Urea",
            "DAP (18:46:0)",
            "SSP (Single Super Phosphate)",
            "Diesel Fuel",
            "0:52:34 (Soluble)",
            "Fungicide (Saaf)",
            "Insecticide (Coragen)",
            "Soybean Seeds (JS 335)",
            "Tur Seeds (BDN 711)"
        )

        val quickPurchaseSuggestionsMarathi = listOf(
            "10:26:26 (IFFCO)",
            "युरिया (Urea)",
            "DAP (18:46:0)",
            "SSP (Single Super Phosphate)",
            "डिझेल (Diesel Fuel)",
            "0:52:34 (Soluble)",
            "बुरशीनाशक (Fungicide Saaf)",
            "कीटकनाशक (Insecticide Coragen)",
            "सोयाबीन बियाणे (JS 335)",
            "तूर बियाणे (BDN 711)"
        )
    }
}
