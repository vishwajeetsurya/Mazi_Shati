package com.example.ui.expense

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.CloudinaryUploadHelper
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.CustomWorkRule
import com.example.data.model.batai.WorkExpensePayer
import com.example.data.model.expense.BataiResponsibilityBreakdown
import com.example.data.model.expense.CropAllocationDetail
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.CropApplicability
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.inventory.InventoryItem
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreExpenseRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreInventoryRepository
import com.example.domain.expense.CropAllocationEngine
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

enum class ExpenseViewTab {
    EXPENSE_LIST,
    ADD_EXPENSE
}

data class AddExpenseFormState(
    val editingExpenseId: String? = null,
    val selectedFarmId: String = "",
    val selectedPlotId: String? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val category: ExpenseCategory = ExpenseCategory.PLOUGH,
    val customCategoryName: String = "",
    val selectedCustomWorkRuleId: String? = null,
    val description: String = "",
    val amountRupees: String = "",
    val scope: ExpenseScope = ExpenseScope.FARM,
    val cropApplicability: CropApplicability = CropApplicability.PRE_CROP_UNASSIGNED,
    val selectedSessionId: String? = null,
    val selectedCropIds: Set<String> = emptySet(),
    val allocationMethod: CropAllocationMethod = CropAllocationMethod.UNALLOCATED,
    val customRatioString: String = "",
    val manualAllocations: Map<String, String> = emptyMap(), // cropId -> rupees string
    val responsibilityPayer: WorkExpensePayer = WorkExpensePayer.OWNER,
    val actualPayer: String = "OWNER", // "OWNER" or "PARTNER"
    val isBataiFamilyMember: Boolean = false,
    val selectedBataiFamilyWorkerId: String? = null,
    val isAddingNewFamilyMember: Boolean = false,
    val newFamilyMemberName: String = "",
    val newFamilyMemberPhone: String = "",
    val selectedBataiPartnerId: String? = null,
    val selectedBataiAgreementId: String? = null,
    val useInventoryStock: Boolean = false,
    val selectedInventoryItemId: String? = null,
    val inventoryQuantityUsed: String = "",
    val invoiceUrl: String? = null,
    val isUploadingInvoice: Boolean = false,
    val vendor: String = "",
    val receiptReference: String = "",
    val notes: String = "",
    val validationError: String? = null,
    val isSubmitting: Boolean = false
) {
    val amountDouble: Double get() = amountRupees.toDoubleOrNull() ?: 0.0
    val amountPaise: Long get() = (amountDouble * 100.0).roundToLong()
    val inventoryQuantityUsedDouble: Double get() = inventoryQuantityUsed.toDoubleOrNull() ?: 0.0
}

data class ExpenseIncomeUiState(
    val currentTab: ExpenseViewTab = ExpenseViewTab.EXPENSE_LIST,
    val expenses: List<Expense> = emptyList(),
    val farms: List<Farm> = emptyList(),
    val farmPlots: List<Plot> = emptyList(),
    val farmSessions: List<FarmSession> = emptyList(),
    val sessionCrops: List<SessionCrop> = emptyList(),
    val activeAgreements: List<BataiAgreement> = emptyList(),
    val partners: List<com.example.data.model.batai.Partner> = emptyList(),
    val workers: List<com.example.data.model.labour.Worker> = emptyList(),
    val inventoryItems: List<InventoryItem> = emptyList(),
    val formState: AddExpenseFormState = AddExpenseFormState(),
    val selectedFarmFilterId: String? = null,
    val selectedCategoryFilter: ExpenseCategory? = null,
    val selectedApplicabilityFilter: CropApplicability? = null,
    val selectedExpenseForDetail: Expense? = null,
    val voidExpenseDialogId: String? = null,
    val deleteExpenseDialogId: String? = null,
    val linkExpenseDialogExpense: Expense? = null,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val language: AppLanguage = AppLanguage.ENGLISH
) {
    val strings: AppStrings get() = getAppStrings(language)

    val selectedFarm: Farm? get() = farms.firstOrNull { it.id == formState.selectedFarmId }

    val applicableBataiAgreement: BataiAgreement?
        get() {
            val farmAgreements = activeAgreements.filter { it.farmId == formState.selectedFarmId && it.status == "ACTIVE" }
            if (farmAgreements.isEmpty()) return null
            val plotId = formState.selectedPlotId
            return if (!plotId.isNullOrBlank()) {
                farmAgreements.firstOrNull { agree ->
                    agree.scope == "ENTIRE_FARM" || (agree.scope == "SELECTED_PLOTS" && agree.applicablePlotIds.contains(plotId))
                }
            } else {
                farmAgreements.firstOrNull { it.scope == "ENTIRE_FARM" }
                    ?: farmAgreements.firstOrNull()
            }
        }

    val isSelectedFarmBatai: Boolean
        get() {
            val plotId = formState.selectedPlotId
            val farmAgreements = activeAgreements.filter { it.farmId == formState.selectedFarmId && it.status == "ACTIVE" }
            if (!plotId.isNullOrBlank() && farmAgreements.isNotEmpty()) {
                return applicableBataiAgreement != null
            }
            return applicableBataiAgreement != null || selectedFarm?.managementType == "PARTNER_MANAGED"
        }

    val totalExpensesPaise: Long get() = expenses.filter { !it.isVoided }.sumOf { it.amountPaise }
    val totalExpensesRupees: Double get() = totalExpensesPaise / 100.0

    val allocatedToCropsPaise: Long get() = expenses
        .filter { !it.isVoided }
        .sumOf { exp -> exp.cropAllocations.sumOf { it.allocatedAmountPaise } }
    val allocatedToCropsRupees: Double get() = allocatedToCropsPaise / 100.0

    val unallocatedPaise: Long get() = totalExpensesPaise - allocatedToCropsPaise
    val unallocatedRupees: Double get() = unallocatedPaise / 100.0
}

class ExpenseIncomeViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val expenseRepo = FirestoreExpenseRepository.create(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val bataiRepo = FirestoreBataiRepository.create(application)
    private val labourRepo = com.example.data.repository.FirestoreLabourRepository.create(application)
    private val inventoryRepo = FirestoreInventoryRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)
    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }

    private val _currentTab = MutableStateFlow(ExpenseViewTab.EXPENSE_LIST)
    private val _expensesFlow = MutableStateFlow<List<Expense>>(emptyList())
    private val _farmsFlow = MutableStateFlow<List<Farm>>(emptyList())
    private val _farmPlotsFlow = MutableStateFlow<List<Plot>>(emptyList())
    private val _farmSessionsFlow = MutableStateFlow<List<FarmSession>>(emptyList())
    private val _sessionCropsFlow = MutableStateFlow<List<SessionCrop>>(emptyList())
    private val _activeAgreementsFlow = MutableStateFlow<List<BataiAgreement>>(emptyList())
    private val _partnersFlow = MutableStateFlow<List<com.example.data.model.batai.Partner>>(emptyList())
    private val _workersFlow = MutableStateFlow<List<com.example.data.model.labour.Worker>>(emptyList())
    private val _inventoryItemsFlow = MutableStateFlow<List<InventoryItem>>(emptyList())

    private val _formState = MutableStateFlow(AddExpenseFormState())
    private val _selectedFarmFilterId = MutableStateFlow<String?>(null)
    private val _selectedCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val _selectedApplicabilityFilter = MutableStateFlow<CropApplicability?>(null)
    private val _selectedExpenseForDetail = MutableStateFlow<Expense?>(null)
    private val _voidExpenseDialogId = MutableStateFlow<String?>(null)
    private val _deleteExpenseDialogId = MutableStateFlow<String?>(null)
    private val _linkExpenseDialogExpense = MutableStateFlow<Expense?>(null)

    private val _isLoading = MutableStateFlow(false)
    private val _isActionLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _successMessage = MutableStateFlow<String?>(null)

    private var activeUserId: String? = null
    private var expensesJob: Job? = null
    private var farmsJob: Job? = null
    private var plotsJob: Job? = null
    private var sessionsJob: Job? = null
    private var cropsJob: Job? = null
    private var agreementsJob: Job? = null
    private var partnersJob: Job? = null
    private var workersJob: Job? = null
    private var inventoryJob: Job? = null

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        if (user != null) {
            val uid = userPrefsRepo.resolveAuthenticatedUid()
            if (uid.isNotBlank() && activeUserId != uid) {
                activeUserId = uid
                startObserving(uid)
            }
        } else {
            activeUserId = null
            stopObserving()
        }
    }

    val uiState: StateFlow<ExpenseIncomeUiState> = combine(
        combine(
            _currentTab,
            _expensesFlow,
            _farmsFlow,
            _farmPlotsFlow,
            _farmSessionsFlow
        ) { tab, expenses, farms, plots, sessions ->
            FiveGroup1(tab, expenses, farms, plots, sessions)
        },
        combine(
            _sessionCropsFlow,
            _activeAgreementsFlow,
            _formState,
            _selectedFarmFilterId,
            _selectedCategoryFilter
        ) { crops, agreements, form, farmFilter, catFilter ->
            FiveGroup2(crops, agreements, form, farmFilter, catFilter)
        },
        combine(
            _selectedApplicabilityFilter,
            _selectedExpenseForDetail,
            _voidExpenseDialogId,
            _deleteExpenseDialogId,
            _linkExpenseDialogExpense
        ) { appFilter, detailExp, voidId, deleteId, linkExp ->
            FiveGroup3(appFilter, detailExp, voidId, deleteId, linkExp)
        },
        combine(
            _isLoading,
            _isActionLoading,
            _errorMessage,
            _successMessage,
            userPrefsRepo.userProfile
        ) { loading, actionLoading, errorMsg, successMsg, profile ->
            FiveGroup4(loading, actionLoading, errorMsg, successMsg, profile.language)
        },
        combine(_partnersFlow, _workersFlow, _inventoryItemsFlow) { partners, workers, inv ->
            Triple(partners, workers, inv)
        }
    ) { g1, g2, g3, g4, pwi ->
        ExpenseIncomeUiState(
            currentTab = g1.tab,
            expenses = g1.expenses,
            farms = g1.farms,
            farmPlots = g1.plots,
            farmSessions = g1.sessions,
            sessionCrops = g2.crops,
            activeAgreements = g2.agreements,
            partners = pwi.first,
            workers = pwi.second,
            inventoryItems = pwi.third,
            formState = g2.form,
            selectedFarmFilterId = g2.farmFilter,
            selectedCategoryFilter = g2.catFilter,
            selectedApplicabilityFilter = g3.appFilter,
            selectedExpenseForDetail = g3.detailExp,
            voidExpenseDialogId = g3.voidId,
            deleteExpenseDialogId = g3.deleteId,
            linkExpenseDialogExpense = g3.linkExp,
            isLoading = g4.loading,
            isActionLoading = g4.actionLoading,
            errorMessage = g4.errorMsg,
            successMessage = g4.successMsg,
            language = g4.language
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ExpenseIncomeUiState()
    )

    init {
        viewModelScope.launch {
            userPrefsRepo.userProfile.collect {
                val uid = userPrefsRepo.resolveAuthenticatedUid()
                if (uid.isNotBlank() && activeUserId != uid) {
                    activeUserId = uid
                    startObserving(uid)
                } else if (uid.isBlank() && activeUserId != null) {
                    activeUserId = null
                    stopObserving()
                }
            }
        }
        try {
            auth.addAuthStateListener(authStateListener)
            val uid = userPrefsRepo.resolveAuthenticatedUid()
            if (uid.isNotBlank() && activeUserId != uid) {
                activeUserId = uid
                startObserving(uid)
            }
        } catch (e: Exception) {
            Log.w("ExpenseIncomeVM", "Auth setup warning: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        stopObserving()
    }

    private fun startObserving(uid: String) {
        stopObserving()
        activeUserId = uid
        _isLoading.value = true

        expensesJob = expenseRepo.observeExpenses(uid)
            .onEach { list ->
                _expensesFlow.value = list
                _isLoading.value = false
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading expenses", e) }
            .launchIn(viewModelScope)

        farmsJob = farmRepo.observeFarms(uid)
            .onEach { farms ->
                _farmsFlow.value = farms
                if (_formState.value.selectedFarmId.isBlank() && farms.isNotEmpty()) {
                    val firstFarm = farms.first()
                    val defaultPayer = resolveDefaultResponsibilityPayer(
                        farmId = firstFarm.id,
                        plotId = null,
                        category = _formState.value.category,
                        customTitle = _formState.value.customCategoryName
                    )
                    _formState.update {
                        it.copy(
                            selectedFarmId = firstFarm.id,
                            responsibilityPayer = defaultPayer
                        )
                    }
                    loadFarmDependents(uid, firstFarm.id)
                }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading farms", e) }
            .launchIn(viewModelScope)

        agreementsJob = bataiRepo.observeAgreements(uid)
            .onEach { agreements ->
                _activeAgreementsFlow.value = agreements.filter { it.status == "ACTIVE" || !it.isArchived }
                val form = _formState.value
                if (form.editingExpenseId == null && form.selectedFarmId.isNotBlank()) {
                    val resolved = resolveDefaultResponsibilityPayer(
                        farmId = form.selectedFarmId,
                        plotId = form.selectedPlotId,
                        category = form.category,
                        customTitle = form.customCategoryName
                    )
                    _formState.update { it.copy(responsibilityPayer = resolved) }
                }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading agreements", e) }
            .launchIn(viewModelScope)

        partnersJob = bataiRepo.observePartners(uid)
            .onEach { partners ->
                _partnersFlow.value = partners.filter { !it.isArchived }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading partners", e) }
            .launchIn(viewModelScope)

        workersJob = labourRepo.observeWorkers(uid)
            .onEach { workers ->
                _workersFlow.value = workers.filter { it.isActive }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading workers", e) }
            .launchIn(viewModelScope)

        inventoryJob = inventoryRepo.observeInventoryItems(uid)
            .onEach { items ->
                _inventoryItemsFlow.value = items
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading inventory items", e) }
            .launchIn(viewModelScope)
    }

    private fun loadFarmDependents(uid: String, farmId: String) {
        plotsJob?.cancel()
        sessionsJob?.cancel()
        cropsJob?.cancel()

        plotsJob = farmRepo.observePlots(uid, farmId)
            .onEach { _farmPlotsFlow.value = it }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading plots", e) }
            .launchIn(viewModelScope)

        sessionsJob = farmRepo.observeSessions(uid, farmId)
            .onEach { sessions ->
                _farmSessionsFlow.value = sessions
                if (_formState.value.selectedSessionId.isNullOrBlank() && sessions.isNotEmpty()) {
                    val firstSession = sessions.first()
                    _formState.update { it.copy(selectedSessionId = firstSession.id) }
                    loadSessionCrops(uid, firstSession.id)
                }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading sessions", e) }
            .launchIn(viewModelScope)
    }

    private fun loadSessionCrops(uid: String, sessionId: String) {
        cropsJob?.cancel()
        cropsJob = farmRepo.observeSessionCrops(uid, sessionId)
            .onEach { crops ->
                _sessionCropsFlow.value = crops
                if (_formState.value.selectedCropIds.isEmpty() && crops.isNotEmpty()) {
                    val activeCropIds = crops.filter { !it.isCompletedOrLocked }.map { c -> c.id }.toSet()
                    if (activeCropIds.isNotEmpty()) {
                        _formState.update { it.copy(selectedCropIds = activeCropIds) }
                    }
                }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading session crops", e) }
            .launchIn(viewModelScope)
    }

    private fun stopObserving() {
        expensesJob?.cancel()
        farmsJob?.cancel()
        plotsJob?.cancel()
        sessionsJob?.cancel()
        cropsJob?.cancel()
        agreementsJob?.cancel()
        partnersJob?.cancel()
        workersJob?.cancel()
        inventoryJob?.cancel()
        _isLoading.value = false
    }

    fun selectTab(tab: ExpenseViewTab) {
        _currentTab.value = tab
    }

    fun setFarmFilter(farmId: String?) {
        _selectedFarmFilterId.value = farmId
    }

    fun setCategoryFilter(category: ExpenseCategory?) {
        _selectedCategoryFilter.value = category
    }

    fun setApplicabilityFilter(app: CropApplicability?) {
        _selectedApplicabilityFilter.value = app
    }

    fun selectExpenseForDetail(expense: Expense?) {
        _selectedExpenseForDetail.value = expense
    }

    fun promptVoidExpense(expenseId: String?) {
        _voidExpenseDialogId.value = expenseId
    }

    fun promptDeleteExpense(expenseId: String?) {
        _deleteExpenseDialogId.value = expenseId
    }

    fun promptLinkExpense(expense: Expense?) {
        _linkExpenseDialogExpense.value = expense
    }

    fun clearFeedback() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    private fun findApplicableAgreement(farmId: String, plotId: String?): BataiAgreement? {
        val farmAgreements = _activeAgreementsFlow.value.filter { it.farmId == farmId && it.status == "ACTIVE" }
        if (farmAgreements.isEmpty()) return null
        return if (!plotId.isNullOrBlank()) {
            farmAgreements.firstOrNull { agree ->
                agree.scope == "ENTIRE_FARM" || (agree.scope == "SELECTED_PLOTS" && agree.applicablePlotIds.contains(plotId))
            }
        } else {
            farmAgreements.firstOrNull { it.scope == "ENTIRE_FARM" }
                ?: farmAgreements.firstOrNull()
        }
    }

    private fun isSelectionBataiManaged(farmId: String, plotId: String?): Boolean {
        val farm = _farmsFlow.value.firstOrNull { it.id == farmId }
        val farmAgreements = _activeAgreementsFlow.value.filter { it.farmId == farmId && it.status == "ACTIVE" }
        if (!plotId.isNullOrBlank() && farmAgreements.isNotEmpty()) {
            return findApplicableAgreement(farmId, plotId) != null
        }
        return findApplicableAgreement(farmId, plotId) != null || farm?.managementType == "PARTNER_MANAGED"
    }

    private fun resolveDefaultResponsibilityPayer(
        farmId: String,
        plotId: String?,
        category: ExpenseCategory,
        customTitle: String
    ): WorkExpensePayer {
        if (!isSelectionBataiManaged(farmId, plotId)) {
            return WorkExpensePayer.OWNER
        }
        val agreement = findApplicableAgreement(farmId, plotId) ?: return WorkExpensePayer.BOTH
        if (category == ExpenseCategory.CUSTOM && customTitle.isNotBlank()) {
            agreement.customWorkRules.firstOrNull {
                it.title.equals(customTitle.trim(), ignoreCase = true)
            }?.let { return it.payerEnum }
        }
        val key = category.workRuleCode ?: category.code
        return agreement.resolvePayerForActivity(key) ?: WorkExpensePayer.BOTH
    }

    fun onFormFarmChange(farmId: String) {
        val isBatai = isSelectionBataiManaged(farmId, null)
        val resolvedPayer = resolveDefaultResponsibilityPayer(
            farmId = farmId,
            plotId = null,
            category = _formState.value.category,
            customTitle = _formState.value.customCategoryName
        )
        _formState.update {
            it.copy(
                selectedFarmId = farmId,
                selectedPlotId = null,
                selectedSessionId = null,
                selectedCropIds = emptySet(),
                responsibilityPayer = resolvedPayer,
                actualPayer = if (isBatai) it.actualPayer else "OWNER",
                validationError = null
            )
        }
        val uid = userPrefsRepo.resolveEffectiveUid()
        loadFarmDependents(uid, farmId)
    }

    fun onFormPlotChange(plotId: String?) {
        val isBatai = isSelectionBataiManaged(_formState.value.selectedFarmId, plotId)
        val resolvedPayer = resolveDefaultResponsibilityPayer(
            farmId = _formState.value.selectedFarmId,
            plotId = plotId,
            category = _formState.value.category,
            customTitle = _formState.value.customCategoryName
        )
        _formState.update {
            it.copy(
                selectedPlotId = plotId,
                responsibilityPayer = resolvedPayer,
                actualPayer = if (isBatai) it.actualPayer else "OWNER",
                validationError = null
            )
        }
    }

    fun onFormDateChange(dateMillis: Long) {
        _formState.update { it.copy(dateMillis = dateMillis, validationError = null) }
    }

    fun onFormCategoryChange(cat: ExpenseCategory) {
        val resolvedPayer = resolveDefaultResponsibilityPayer(
            farmId = _formState.value.selectedFarmId,
            plotId = _formState.value.selectedPlotId,
            category = cat,
            customTitle = if (cat == ExpenseCategory.CUSTOM) _formState.value.customCategoryName else ""
        )
        _formState.update {
            it.copy(
                category = cat,
                customCategoryName = if (cat == ExpenseCategory.CUSTOM) it.customCategoryName else "",
                selectedCustomWorkRuleId = if (cat == ExpenseCategory.CUSTOM) it.selectedCustomWorkRuleId else null,
                responsibilityPayer = resolvedPayer,
                isBataiFamilyMember = if (cat == ExpenseCategory.LABOUR) it.isBataiFamilyMember else false,
                validationError = null
            )
        }
    }

    fun onFormCustomCategoryNameChange(name: String) {
        val resolvedPayer = resolveDefaultResponsibilityPayer(
            farmId = _formState.value.selectedFarmId,
            plotId = _formState.value.selectedPlotId,
            category = ExpenseCategory.CUSTOM,
            customTitle = name
        )
        _formState.update {
            it.copy(
                customCategoryName = name,
                selectedCustomWorkRuleId = null,
                responsibilityPayer = resolvedPayer,
                validationError = null
            )
        }
    }

    fun onFormSelectCustomWorkRule(rule: CustomWorkRule) {
        _formState.update {
            it.copy(
                category = ExpenseCategory.CUSTOM,
                customCategoryName = rule.title,
                selectedCustomWorkRuleId = rule.id,
                responsibilityPayer = rule.payerEnum,
                validationError = null
            )
        }
    }

    fun onFormResponsibilityPayerChange(payer: WorkExpensePayer) {
        _formState.update { it.copy(responsibilityPayer = payer, validationError = null) }
    }

    fun onFormUseInventoryToggle(enabled: Boolean) {
        val firstAvailable = _inventoryItemsFlow.value.firstOrNull { it.remainingQuantity > 0.0 }
        _formState.update {
            it.copy(
                useInventoryStock = enabled,
                selectedInventoryItemId = if (enabled) (it.selectedInventoryItemId ?: firstAvailable?.id) else null,
                inventoryQuantityUsed = if (enabled) it.inventoryQuantityUsed else "",
                validationError = null
            )
        }
    }

    private fun formatAutoCalculatedRupees(paise: Long): String {
        if (paise <= 0L) return ""
        return if (paise % 100L == 0L) {
            (paise / 100L).toString()
        } else {
            String.format(java.util.Locale.US, "%.2f", paise / 100.0)
        }
    }

    fun onFormSelectInventoryItem(itemId: String?) {
        val selectedItem = _inventoryItemsFlow.value.firstOrNull { it.id == itemId }
        _formState.update { current ->
            val qty = current.inventoryQuantityUsedDouble
            val autoAmount = if (selectedItem != null && qty > 0.0 && selectedItem.unitPricePaise > 0L) {
                formatAutoCalculatedRupees((qty * selectedItem.unitPricePaise).roundToLong())
            } else {
                current.amountRupees
            }
            current.copy(
                selectedInventoryItemId = itemId,
                amountRupees = autoAmount,
                validationError = null
            )
        }
    }

    fun onFormInventoryQtyChange(qty: String) {
        val filtered = qty.filter { it.isDigit() || it == '.' }
        val parsedQty = filtered.toDoubleOrNull() ?: 0.0
        _formState.update { current ->
            val selectedItem = _inventoryItemsFlow.value.firstOrNull { it.id == current.selectedInventoryItemId }
            val autoAmount = if (selectedItem != null && parsedQty > 0.0 && selectedItem.unitPricePaise > 0L) {
                formatAutoCalculatedRupees((parsedQty * selectedItem.unitPricePaise).roundToLong())
            } else {
                current.amountRupees
            }
            current.copy(
                inventoryQuantityUsed = filtered,
                amountRupees = autoAmount,
                validationError = null
            )
        }
    }

    fun onFormInvoiceSelected(uri: Uri) {
        _formState.update { it.copy(isUploadingInvoice = true, validationError = null) }
        viewModelScope.launch {
            val uid = userPrefsRepo.resolveEffectiveUid()
            val result = CloudinaryUploadHelper.uploadInvoiceImage(
                context = getApplication(),
                ownerUid = uid,
                imageUri = uri
            )
            result.fold(
                onSuccess = { uploaded ->
                    _formState.update {
                        it.copy(invoiceUrl = uploaded.url, isUploadingInvoice = false)
                    }
                },
                onFailure = { err ->
                    _formState.update {
                        it.copy(
                            isUploadingInvoice = false,
                            validationError = err.localizedMessage ?: "Failed to attach invoice image"
                        )
                    }
                }
            )
        }
    }

    fun onFormInvoiceRemoved() {
        _formState.update { it.copy(invoiceUrl = null) }
    }

    fun onFormBataiFamilyMemberToggle(enabled: Boolean) {
        val workers = _workersFlow.value
        val familyWorkers = workers.filter { it.isBataiFamilyLabour || it.workerType == com.example.data.model.labour.WorkerType.FAMILY_LABOUR.name }
        val defaultWorker = familyWorkers.firstOrNull() ?: workers.firstOrNull()
        val defaultPartnerId = defaultWorker?.bataiPartnerId ?: _partnersFlow.value.firstOrNull()?.id
        val defaultAgreementId = _activeAgreementsFlow.value.firstOrNull { it.partnerId == defaultPartnerId }?.id
            ?: _activeAgreementsFlow.value.firstOrNull()?.id

        _formState.update {
            it.copy(
                isBataiFamilyMember = enabled,
                selectedBataiFamilyWorkerId = defaultWorker?.id,
                isAddingNewFamilyMember = enabled && familyWorkers.isEmpty(),
                selectedBataiPartnerId = defaultPartnerId,
                selectedBataiAgreementId = defaultAgreementId,
                validationError = null
            )
        }
    }

    fun onFormSelectBataiFamilyWorker(workerId: String) {
        val worker = _workersFlow.value.firstOrNull { it.id == workerId }
        val partnerId = worker?.bataiPartnerId ?: _formState.value.selectedBataiPartnerId ?: _partnersFlow.value.firstOrNull()?.id
        val agreementId = _activeAgreementsFlow.value.firstOrNull { it.partnerId == partnerId }?.id
            ?: _formState.value.selectedBataiAgreementId
            ?: _activeAgreementsFlow.value.firstOrNull()?.id
        _formState.update {
            it.copy(
                selectedBataiFamilyWorkerId = workerId,
                isAddingNewFamilyMember = false,
                selectedBataiPartnerId = partnerId,
                selectedBataiAgreementId = agreementId,
                description = if (it.description.isBlank() && worker != null) "Family Labour: ${worker.name}" else it.description,
                amountRupees = if (it.amountRupees.isBlank() && worker != null && worker.defaultWageRatePaise > 0) {
                    worker.defaultWageRateRupees.toInt().toString()
                } else it.amountRupees,
                validationError = null
            )
        }
    }

    fun onFormToggleAddNewFamilyMember(adding: Boolean) {
        _formState.update { it.copy(isAddingNewFamilyMember = adding, validationError = null) }
    }

    fun onFormNewFamilyMemberNameChange(name: String) {
        _formState.update { it.copy(newFamilyMemberName = name, validationError = null) }
    }

    fun onFormNewFamilyMemberPhoneChange(phone: String) {
        val filtered = phone.filter { it.isDigit() }.take(10)
        _formState.update { it.copy(newFamilyMemberPhone = filtered) }
    }

    fun onFormBataiPartnerSelect(partnerId: String?) {
        val agreementId = _activeAgreementsFlow.value.firstOrNull { it.partnerId == partnerId }?.id
            ?: _formState.value.selectedBataiAgreementId
        _formState.update {
            it.copy(
                selectedBataiPartnerId = partnerId,
                selectedBataiAgreementId = agreementId
            )
        }
    }

    fun onFormBataiAgreementSelect(agreementId: String?) {
        val agreement = _activeAgreementsFlow.value.firstOrNull { it.id == agreementId }
        _formState.update {
            it.copy(
                selectedBataiAgreementId = agreementId,
                selectedBataiPartnerId = agreement?.partnerId ?: it.selectedBataiPartnerId
            )
        }
    }

    fun onFormDescriptionChange(desc: String) {
        _formState.update { it.copy(description = desc, validationError = null) }
    }

    fun onFormAmountChange(amt: String) {
        _formState.update { it.copy(amountRupees = amt, validationError = null) }
    }

    fun onFormScopeChange(scope: ExpenseScope) {
        _formState.update { current ->
            val newApp = when (scope) {
                ExpenseScope.FARM, ExpenseScope.PLOT -> CropApplicability.PRE_CROP_UNASSIGNED
                ExpenseScope.SESSION -> CropApplicability.COMMON
                ExpenseScope.CROP -> CropApplicability.SPECIFIC_CROP
            }
            val newMethod = when (newApp) {
                CropApplicability.PRE_CROP_UNASSIGNED -> CropAllocationMethod.UNALLOCATED
                CropApplicability.COMMON -> CropAllocationMethod.AREA_WEIGHTED
                CropApplicability.SPECIFIC_CROP -> CropAllocationMethod.DIRECT_CROP
                CropApplicability.MULTIPLE_CROPS -> CropAllocationMethod.SELECTED_CROPS
            }
            current.copy(
                scope = scope,
                cropApplicability = newApp,
                allocationMethod = newMethod,
                validationError = null
            )
        }
    }

    fun onFormApplicabilityChange(app: CropApplicability) {
        _formState.update { current ->
            val method = when (app) {
                CropApplicability.PRE_CROP_UNASSIGNED -> CropAllocationMethod.UNALLOCATED
                CropApplicability.COMMON -> CropAllocationMethod.AREA_WEIGHTED
                CropApplicability.SPECIFIC_CROP -> CropAllocationMethod.DIRECT_CROP
                CropApplicability.MULTIPLE_CROPS -> CropAllocationMethod.SELECTED_CROPS
            }
            current.copy(
                cropApplicability = app,
                allocationMethod = method,
                validationError = null
            )
        }
    }

    fun onFormSessionChange(sessionId: String?) {
        _formState.update { it.copy(selectedSessionId = sessionId, selectedCropIds = emptySet(), validationError = null) }
        val uid = userPrefsRepo.resolveEffectiveUid()
        if (!sessionId.isNullOrBlank()) {
            loadSessionCrops(uid, sessionId)
        }
    }

    fun onFormCropToggle(cropId: String) {
        val crop = _sessionCropsFlow.value.firstOrNull { it.id == cropId || it.cropId == cropId }
        if (crop != null && crop.isCompletedOrLocked) {
            _formState.update {
                it.copy(validationError = "${crop.cropName} is completed and locked. Reopen the session to add expenses.")
            }
            return
        }
        _formState.update { current ->
            val set = current.selectedCropIds.toMutableSet()
            if (current.cropApplicability == CropApplicability.SPECIFIC_CROP) {
                set.clear()
                set.add(cropId)
            } else {
                if (set.contains(cropId)) set.remove(cropId) else set.add(cropId)
            }
            current.copy(selectedCropIds = set, validationError = null)
        }
    }

    fun onFormAllocationMethodChange(method: CropAllocationMethod) {
        _formState.update { it.copy(allocationMethod = method, validationError = null) }
    }

    fun onFormCustomRatioChange(ratio: String) {
        _formState.update { it.copy(customRatioString = ratio, validationError = null) }
    }

    fun onFormManualAllocationChange(cropId: String, rupeesStr: String) {
        _formState.update { current ->
            val map = current.manualAllocations.toMutableMap()
            map[cropId] = rupeesStr
            current.copy(manualAllocations = map, validationError = null)
        }
    }

    fun onFormPayerChange(payer: String) {
        _formState.update { it.copy(actualPayer = payer, validationError = null) }
    }

    fun onFormVendorChange(v: String) {
        _formState.update { it.copy(vendor = v) }
    }

    fun onFormReceiptChange(r: String) {
        _formState.update { it.copy(receiptReference = r) }
    }

    fun onFormNotesChange(n: String) {
        _formState.update { it.copy(notes = n) }
    }

    fun resetForm() {
        val defaultFarmId = _farmsFlow.value.firstOrNull()?.id ?: ""
        val defaultPayer = resolveDefaultResponsibilityPayer(
            farmId = defaultFarmId,
            plotId = null,
            category = ExpenseCategory.PLOUGH,
            customTitle = ""
        )
        _formState.value = AddExpenseFormState(
            selectedFarmId = defaultFarmId,
            responsibilityPayer = defaultPayer
        )
        _currentTab.value = ExpenseViewTab.EXPENSE_LIST
    }

    fun startEditExpense(expense: Expense) {
        val gridCat = expense.categoryEnum.toGridCategory()
        val existingRespPayer = expense.bataiBreakdown?.let { b ->
            when {
                b.ownerPercentage >= 99.9 -> WorkExpensePayer.OWNER
                b.partnerPercentage >= 99.9 -> WorkExpensePayer.PARTNER
                b.isConfigured -> WorkExpensePayer.BOTH
                else -> null
            }
        } ?: resolveDefaultResponsibilityPayer(
            farmId = expense.farmId,
            plotId = expense.plotId,
            category = gridCat,
            customTitle = expense.customCategoryName
        )

        _formState.value = AddExpenseFormState(
            editingExpenseId = expense.id,
            selectedFarmId = expense.farmId,
            selectedPlotId = expense.plotId,
            dateMillis = expense.expenseDateMillis,
            category = gridCat,
            customCategoryName = expense.customCategoryName,
            description = expense.description,
            amountRupees = if (expense.amountPaise % 100L == 0L) (expense.amountPaise / 100L).toString() else (expense.amountPaise / 100.0).toString(),
            scope = expense.scopeEnum,
            cropApplicability = expense.applicabilityEnum,
            selectedSessionId = expense.farmSessionId,
            selectedCropIds = expense.cropAllocations.map { it.cropId }.toSet(),
            allocationMethod = expense.allocationMethodEnum,
            responsibilityPayer = existingRespPayer,
            actualPayer = expense.effectivePaidBy,
            isBataiFamilyMember = expense.isBataiFamilyMember,
            selectedBataiFamilyWorkerId = expense.bataiFamilyWorkerId,
            selectedBataiPartnerId = expense.bataiPartnerId,
            selectedBataiAgreementId = expense.bataiAgreementId,
            useInventoryStock = !expense.linkedInventoryItemId.isNullOrBlank(),
            selectedInventoryItemId = expense.linkedInventoryItemId,
            inventoryQuantityUsed = if (expense.linkedInventoryQuantityUsed > 0.0) expense.linkedInventoryQuantityUsed.toString() else "",
            invoiceUrl = expense.invoiceUrl,
            vendor = expense.vendor,
            receiptReference = expense.receiptReference,
            notes = expense.notes
        )
        val uid = userPrefsRepo.resolveEffectiveUid()
        if (expense.farmId.isNotBlank()) {
            loadFarmDependents(uid, expense.farmId)
        }
        if (!expense.farmSessionId.isNullOrBlank()) {
            loadSessionCrops(uid, expense.farmSessionId)
        }
        _currentTab.value = ExpenseViewTab.ADD_EXPENSE
    }

    private fun resolveInternalScopeAndAllocation(form: AddExpenseFormState): Triple<ExpenseScope, CropApplicability, CropAllocationMethod> {
        val allCrops = _sessionCropsFlow.value
        val hasSession = !form.selectedSessionId.isNullOrBlank()
        val selectedCrops = if (form.selectedCropIds.isNotEmpty()) {
            allCrops.filter { form.selectedCropIds.contains(it.id) || form.selectedCropIds.contains(it.cropId) }
        } else {
            allCrops
        }

        return when {
            hasSession && selectedCrops.size == 1 -> Triple(
                ExpenseScope.CROP,
                CropApplicability.SPECIFIC_CROP,
                CropAllocationMethod.DIRECT_CROP
            )
            hasSession && selectedCrops.size > 1 -> Triple(
                ExpenseScope.SESSION,
                CropApplicability.COMMON,
                CropAllocationMethod.AREA_WEIGHTED
            )
            hasSession -> Triple(
                ExpenseScope.SESSION,
                CropApplicability.PRE_CROP_UNASSIGNED,
                CropAllocationMethod.UNALLOCATED
            )
            !form.selectedPlotId.isNullOrBlank() -> Triple(
                ExpenseScope.PLOT,
                CropApplicability.PRE_CROP_UNASSIGNED,
                CropAllocationMethod.UNALLOCATED
            )
            else -> Triple(
                ExpenseScope.FARM,
                CropApplicability.PRE_CROP_UNASSIGNED,
                CropAllocationMethod.UNALLOCATED
            )
        }
    }

    fun computeCurrentAllocations(): List<CropAllocationDetail> {
        val form = _formState.value
        val amountPaise = form.amountPaise
        if (amountPaise <= 0L) return emptyList()

        val (_, applicability, method) = resolveInternalScopeAndAllocation(form)
        if (applicability == CropApplicability.PRE_CROP_UNASSIGNED || method == CropAllocationMethod.UNALLOCATED) {
            return emptyList()
        }

        val allCrops = _sessionCropsFlow.value
        val targetCrops = if (form.selectedCropIds.isNotEmpty()) {
            allCrops.filter { form.selectedCropIds.contains(it.id) || form.selectedCropIds.contains(it.cropId) }
        } else {
            allCrops
        }
        if (targetCrops.isEmpty()) return emptyList()

        return when (method) {
            CropAllocationMethod.DIRECT_CROP -> CropAllocationEngine.allocateDirectCrop(amountPaise, targetCrops.first())
            CropAllocationMethod.SELECTED_CROPS -> CropAllocationEngine.allocateSelectedCropsEqual(amountPaise, targetCrops)
            CropAllocationMethod.AREA_WEIGHTED -> CropAllocationEngine.allocateAreaWeighted(amountPaise, targetCrops)
            CropAllocationMethod.SOWING_RATIO -> {
                val session = _farmSessionsFlow.value.firstOrNull { it.id == form.selectedSessionId }
                val ratio = form.customRatioString.ifBlank { session?.intercropRatio ?: "6:1" }
                CropAllocationEngine.allocateSowingRatio(amountPaise, targetCrops, ratio)
            }
            CropAllocationMethod.MANUAL -> {
                val manualPairs = targetCrops.map { crop ->
                    val rupeesStr = form.manualAllocations[crop.id] ?: form.manualAllocations[crop.cropId] ?: "0"
                    val paise = ((rupeesStr.toDoubleOrNull() ?: 0.0) * 100.0).roundToLong()
                    crop to paise
                }
                CropAllocationEngine.allocateManual(amountPaise, manualPairs).getOrDefault(emptyList())
            }
            CropAllocationMethod.UNALLOCATED -> emptyList()
        }
    }

    fun computeCurrentBataiBreakdown(): BataiResponsibilityBreakdown {
        val form = _formState.value
        val amountPaise = form.amountPaise
        if (!isSelectionBataiManaged(form.selectedFarmId, form.selectedPlotId)) {
            return BataiResponsibilityBreakdown(
                agreementId = null,
                isConfigured = true,
                ownerPercentage = 100.0,
                partnerPercentage = 0.0,
                ownerAmountPaise = amountPaise,
                partnerAmountPaise = 0L,
                actualPayer = "OWNER",
                actualAmountPaidPaise = amountPaise,
                settlementAdjustmentPaise = 0L,
                statusNote = "100% Owner expense (Owner-managed farm/plot)"
            )
        }

        val applicableAgreement = findApplicableAgreement(form.selectedFarmId, form.selectedPlotId)
        return CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = amountPaise,
            agreement = applicableAgreement,
            category = form.category,
            actualPayer = form.actualPayer,
            customCategoryName = form.customCategoryName,
            overridePayer = form.responsibilityPayer
        )
    }

    fun submitExpense() {
        val form = _formState.value
        if (form.isSubmitting || form.isUploadingInvoice) return

        val effectiveFarmId = form.selectedFarmId.ifBlank { _farmsFlow.value.firstOrNull()?.id ?: "" }
        if (effectiveFarmId.isBlank()) {
            _formState.update { it.copy(validationError = "Please create and select a farm first.") }
            return
        }
        if (form.amountDouble <= 0.0) {
            _formState.update { it.copy(validationError = "Expense amount must be greater than zero.") }
            return
        }
        if (form.category == ExpenseCategory.CUSTOM && form.customCategoryName.trim().isBlank()) {
            _formState.update { it.copy(validationError = "Please enter a custom activity category name.") }
            return
        }

        // Guard: Prevent logging expenses against completed/locked crop sessions
        val targetedSessionCrops = if (form.selectedCropIds.isNotEmpty()) {
            _sessionCropsFlow.value.filter { form.selectedCropIds.contains(it.id) || form.selectedCropIds.contains(it.cropId) }
        } else if (!form.selectedSessionId.isNullOrBlank()) {
            _sessionCropsFlow.value
        } else {
            emptyList()
        }
        val lockedCrop = targetedSessionCrops.firstOrNull { it.isCompletedOrLocked }
        if (lockedCrop != null) {
            _formState.update {
                it.copy(
                    validationError = "Crop '${lockedCrop.cropName}' is Completed & Locked. Reopen the session from Crop Details before adding expenses."
                )
            }
            return
        }

        val isBataiFamilyLabour = form.category == ExpenseCategory.LABOUR && form.isBataiFamilyMember
        if (isBataiFamilyLabour) {
            if (form.isAddingNewFamilyMember && form.newFamilyMemberName.trim().isBlank()) {
                _formState.update { it.copy(validationError = "Please enter the Bataidar family member name.") }
                return
            }
            if (!form.isAddingNewFamilyMember && form.selectedBataiFamilyWorkerId.isNullOrBlank()) {
                _formState.update { it.copy(validationError = "Please select a Bataidar family member or add a new one.") }
                return
            }
        }

        val shouldDeductInventory = form.useInventoryStock && !form.selectedInventoryItemId.isNullOrBlank()
        val inventoryItemToDeduct = if (shouldDeductInventory) {
            _inventoryItemsFlow.value.firstOrNull { it.id == form.selectedInventoryItemId }
        } else null
        val inventoryUsedQty = form.inventoryQuantityUsedDouble

        if (shouldDeductInventory) {
            if (inventoryItemToDeduct == null) {
                _formState.update { it.copy(validationError = "Please select a valid inventory item to deduct.") }
                return
            }
            if (inventoryUsedQty <= 0.0) {
                _formState.update { it.copy(validationError = "Please enter a valid inventory quantity greater than zero.") }
                return
            }
            if (form.editingExpenseId == null && inventoryUsedQty > inventoryItemToDeduct.remainingQuantity + 0.0001) {
                _formState.update {
                    it.copy(
                        validationError = "Quantity exceeds available stock (${inventoryItemToDeduct.remainingQuantity} ${inventoryItemToDeduct.unit})."
                    )
                }
                return
            }
        }

        val (resolvedScope, resolvedApplicability, resolvedMethod) = resolveInternalScopeAndAllocation(form)
        val allocations = computeCurrentAllocations()

        val farm = _farmsFlow.value.firstOrNull { it.id == effectiveFarmId }
        val isBataiFarm = isSelectionBataiManaged(effectiveFarmId, form.selectedPlotId)

        val finalBataiBreakdown: BataiResponsibilityBreakdown? = if (isBataiFarm) {
            computeCurrentBataiBreakdown()
        } else {
            null
        }
        val allocatedResponsibilityList = if (finalBataiBreakdown != null) {
            CropAllocationEngine.buildAllocatedResponsibilityList(finalBataiBreakdown)
        } else {
            emptyList()
        }
        val finalActualPayer = if (isBataiFarm) form.actualPayer else "OWNER"

        val autoTitle = buildString {
            val baseLabel = if (form.category == ExpenseCategory.CUSTOM && form.customCategoryName.isNotBlank()) {
                form.customCategoryName.trim()
            } else {
                form.category.labelEn
            }
            append(baseLabel)
            if (inventoryItemToDeduct != null && inventoryUsedQty > 0.0) {
                append(" • ${inventoryItemToDeduct.name} ($inventoryUsedQty ${inventoryItemToDeduct.unit})")
            }
        }
        val resolvedDescription = form.description.trim().ifBlank {
            form.notes.trim().take(60).ifBlank { autoTitle }
        }

        _formState.update { it.copy(isSubmitting = true, validationError = null) }
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                val uid = userPrefsRepo.resolveEffectiveUid()
                val plot = _farmPlotsFlow.value.firstOrNull { it.id == form.selectedPlotId }
                val session = _farmSessionsFlow.value.firstOrNull { it.id == form.selectedSessionId }
                val primaryCrop = _sessionCropsFlow.value.firstOrNull {
                    form.selectedCropIds.contains(it.id) || form.selectedCropIds.contains(it.cropId)
                } ?: _sessionCropsFlow.value.firstOrNull()

                val partner = _partnersFlow.value.firstOrNull { it.id == form.selectedBataiPartnerId }
                val agreement = _activeAgreementsFlow.value.firstOrNull { it.id == form.selectedBataiAgreementId }
                    ?: _activeAgreementsFlow.value.firstOrNull { it.partnerId == partner?.id && it.farmId == effectiveFarmId }
                    ?: _activeAgreementsFlow.value.firstOrNull { it.partnerId == partner?.id }
                    ?: _activeAgreementsFlow.value.firstOrNull { it.farmId == effectiveFarmId }

                var resolvedFamilyWorkerId: String? = null
                var resolvedFamilyWorkerName: String? = null

                if (isBataiFamilyLabour) {
                    if (form.isAddingNewFamilyMember) {
                        val newWorker = com.example.data.model.labour.Worker(
                            ownerUid = uid,
                            name = form.newFamilyMemberName.trim(),
                            phone = form.newFamilyMemberPhone.trim(),
                            workerType = com.example.data.model.labour.WorkerType.FAMILY_LABOUR.name,
                            defaultWageRatePaise = form.amountPaise,
                            wageUnit = com.example.data.model.labour.WageUnit.PER_DAY.name,
                            specialty = resolvedDescription,
                            isBataiFamilyLabour = true,
                            bataiPartnerId = partner?.id ?: agreement?.partnerId,
                            status = "ACTIVE"
                        )
                        val savedWorkerId = try {
                            labourRepo.addWorker(uid, newWorker)
                        } catch (_: Exception) {
                            "worker_${System.currentTimeMillis()}"
                        }
                        resolvedFamilyWorkerId = savedWorkerId
                        resolvedFamilyWorkerName = newWorker.name
                    } else {
                        val existingWorker = _workersFlow.value.firstOrNull { it.id == form.selectedBataiFamilyWorkerId }
                        resolvedFamilyWorkerId = existingWorker?.id ?: form.selectedBataiFamilyWorkerId
                        resolvedFamilyWorkerName = existingWorker?.name
                        if (existingWorker != null && (!existingWorker.isBataiFamilyLabour || existingWorker.bataiPartnerId == null)) {
                            try {
                                labourRepo.updateWorker(
                                    uid,
                                    existingWorker.copy(
                                        isBataiFamilyLabour = true,
                                        bataiPartnerId = partner?.id ?: agreement?.partnerId ?: existingWorker.bataiPartnerId
                                    )
                                )
                            } catch (_: Exception) {}
                        }
                    }
                }

                val expense = Expense(
                    id = form.editingExpenseId ?: "",
                    ownerUid = uid,
                    farmId = effectiveFarmId,
                    farmName = farm?.farmName ?: form.selectedFarmId,
                    plotId = form.selectedPlotId,
                    plotName = plot?.name,
                    farmSessionId = form.selectedSessionId,
                    sessionName = session?.sessionName,
                    description = resolvedDescription,
                    category = form.category.name,
                    customCategoryName = if (form.category == ExpenseCategory.CUSTOM) form.customCategoryName.trim() else "",
                    amountPaise = form.amountPaise,
                    currency = "INR",
                    expenseDateMillis = form.dateMillis,
                    expenseScope = resolvedScope.name,
                    cropApplicability = resolvedApplicability.name,
                    cropAllocationMethod = resolvedMethod.name,
                    cropAllocations = allocations,
                    bataiBreakdown = finalBataiBreakdown,
                    actualPayer = finalActualPayer,
                    paidBy = finalActualPayer,
                    allocatedResponsibility = allocatedResponsibilityList,
                    isBataiFamilyMember = isBataiFamilyLabour,
                    bataiFamilyWorkerId = resolvedFamilyWorkerId,
                    bataiFamilyWorkerName = resolvedFamilyWorkerName,
                    bataiPartnerId = if (isBataiFamilyLabour) (partner?.id ?: agreement?.partnerId) else null,
                    bataiPartnerName = if (isBataiFamilyLabour) (partner?.name ?: agreement?.partnerName) else null,
                    bataiAgreementId = if (isBataiFamilyLabour) agreement?.id else null,
                    vendor = form.vendor.trim(),
                    receiptReference = form.receiptReference.trim(),
                    invoiceUrl = form.invoiceUrl,
                    linkedInventoryItemId = if (shouldDeductInventory) inventoryItemToDeduct?.id else null,
                    linkedInventoryQuantityUsed = if (shouldDeductInventory) inventoryUsedQty else 0.0,
                    notes = form.notes.trim(),
                    status = "ACTIVE",
                    isVoided = false
                )

                if (form.editingExpenseId.isNullOrBlank()) {
                    val createdExpenseId = expenseRepo.createExpense(uid, expense)

                    // Automatically deduct inventory stock & log USAGE transaction linked to this Expense
                    if (shouldDeductInventory && inventoryItemToDeduct != null && inventoryUsedQty > 0.0) {
                        val txId = runCatching {
                            inventoryRepo.recordItemUsageForExpense(
                                ownerUid = uid,
                                itemId = inventoryItemToDeduct.id,
                                quantityUsed = inventoryUsedQty,
                                linkedExpenseId = createdExpenseId,
                                farmId = effectiveFarmId,
                                farmName = farm?.farmName,
                                plotId = form.selectedPlotId,
                                plotName = plot?.name,
                                farmSessionId = form.selectedSessionId,
                                cropId = primaryCrop?.id,
                                cropName = primaryCrop?.cropName,
                                purpose = "Used in Expense: $resolvedDescription",
                                notes = form.notes.trim(),
                                invoiceUrl = form.invoiceUrl
                            )
                        }.getOrNull()

                        if (!txId.isNullOrBlank()) {
                            runCatching {
                                expenseRepo.updateExpense(
                                    uid,
                                    expense.copy(
                                        id = createdExpenseId,
                                        linkedInventoryTransactionId = txId
                                    )
                                )
                            }
                        }
                    }

                    _successMessage.value = if (shouldDeductInventory && inventoryItemToDeduct != null) {
                        "Expense ₹${form.amountDouble} saved & $inventoryUsedQty ${inventoryItemToDeduct.unit} deducted from ${inventoryItemToDeduct.name}!"
                    } else {
                        "Expense of ₹${form.amountDouble} recorded successfully!"
                    }
                } else {
                    expenseRepo.updateExpense(uid, expense)
                    _successMessage.value = "Expense record updated successfully!"
                }

                resetForm()
            } catch (e: Exception) {
                Log.e("ExpenseViewModel", "Failed to save expense", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to save expense"
                _formState.update { it.copy(isSubmitting = false, validationError = e.localizedMessage) }
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun confirmVoidExpense(reason: String) {
        val expId = _voidExpenseDialogId.value ?: return
        val uid = userPrefsRepo.resolveEffectiveUid()
        _voidExpenseDialogId.value = null
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                expenseRepo.voidExpense(uid, expId, reason.ifBlank { "Voided by user" })
                _successMessage.value = "Expense voided safely. Financial audit trail preserved."
            } catch (e: Exception) {
                Log.e("ExpenseViewModel", "Failed to void expense", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to void expense"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun confirmDeleteExpense() {
        val expId = _deleteExpenseDialogId.value ?: return
        val uid = userPrefsRepo.resolveEffectiveUid()
        _deleteExpenseDialogId.value = null
        _selectedExpenseForDetail.value = null
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                expenseRepo.deleteExpense(uid, expId)
                _successMessage.value = "Expense entry deleted successfully."
            } catch (e: Exception) {
                Log.e("ExpenseViewModel", "Failed to delete expense", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to delete expense"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun confirmLinkExpenseToSession(sessionId: String, allocationMethod: CropAllocationMethod) {
        val exp = _linkExpenseDialogExpense.value ?: return
        val uid = userPrefsRepo.resolveEffectiveUid()
        val session = _farmSessionsFlow.value.firstOrNull { it.id == sessionId } ?: return
        _linkExpenseDialogExpense.value = null
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                val crops = farmRepo.getSessionCropsOnce(uid, sessionId)
                val newAllocations = when (allocationMethod) {
                    CropAllocationMethod.DIRECT_CROP -> if (crops.isNotEmpty()) CropAllocationEngine.allocateDirectCrop(exp.amountPaise, crops.first()) else emptyList()
                    CropAllocationMethod.AREA_WEIGHTED -> CropAllocationEngine.allocateAreaWeighted(exp.amountPaise, crops)
                    CropAllocationMethod.SOWING_RATIO -> CropAllocationEngine.allocateSowingRatio(exp.amountPaise, crops, session.intercropRatio ?: "6:1")
                    else -> CropAllocationEngine.allocateSelectedCropsEqual(exp.amountPaise, crops)
                }

                expenseRepo.linkExpenseToSession(
                    ownerUid = uid,
                    expenseId = exp.id,
                    sessionId = sessionId,
                    sessionName = session.sessionName,
                    cropApplicability = CropApplicability.COMMON,
                    newAllocations = newAllocations,
                    allocationMethod = allocationMethod
                )
                _successMessage.value = "Expense '${exp.description}' successfully linked to '${session.sessionName}'!"
            } catch (e: Exception) {
                Log.e("ExpenseViewModel", "Failed to link expense", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to link expense"
            } finally {
                _isActionLoading.value = false
            }
        }
    }
}

private data class FiveGroup1<A, B, C, D, E>(val tab: A, val expenses: B, val farms: C, val plots: D, val sessions: E)
private data class FiveGroup2<A, B, C, D, E>(val crops: A, val agreements: B, val form: C, val farmFilter: D, val catFilter: E)
private data class FiveGroup3<A, B, C, D, E>(val appFilter: A, val detailExp: B, val voidId: C, val deleteId: D, val linkExp: E)
private data class FiveGroup4<A, B, C, D, E>(val loading: A, val actionLoading: B, val errorMsg: C, val successMsg: D, val language: E)