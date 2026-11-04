package com.example.ui.expense

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.batai.BataiAgreement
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
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreExpenseRepository
import com.example.data.repository.FirestoreFarmRepository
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
    val category: ExpenseCategory = ExpenseCategory.FERTILIZER,
    val description: String = "",
    val amountRupees: String = "",
    val scope: ExpenseScope = ExpenseScope.FARM,
    val cropApplicability: CropApplicability = CropApplicability.PRE_CROP_UNASSIGNED,
    val selectedSessionId: String? = null,
    val selectedCropIds: Set<String> = emptySet(),
    val allocationMethod: CropAllocationMethod = CropAllocationMethod.UNALLOCATED,
    val customRatioString: String = "",
    val manualAllocations: Map<String, String> = emptyMap(), // cropId -> rupees string
    val actualPayer: String = "OWNER", // "OWNER" or "PARTNER"
    val vendor: String = "",
    val receiptReference: String = "",
    val notes: String = "",
    val validationError: String? = null,
    val isSubmitting: Boolean = false
) {
    val amountDouble: Double get() = amountRupees.toDoubleOrNull() ?: 0.0
    val amountPaise: Long get() = (amountDouble * 100.0).roundToLong()
}

data class ExpenseIncomeUiState(
    val currentTab: ExpenseViewTab = ExpenseViewTab.EXPENSE_LIST,
    val expenses: List<Expense> = emptyList(),
    val farms: List<Farm> = emptyList(),
    val farmPlots: List<Plot> = emptyList(),
    val farmSessions: List<FarmSession> = emptyList(),
    val sessionCrops: List<SessionCrop> = emptyList(),
    val activeAgreements: List<BataiAgreement> = emptyList(),
    val formState: AddExpenseFormState = AddExpenseFormState(),
    val selectedFarmFilterId: String? = null,
    val selectedCategoryFilter: ExpenseCategory? = null,
    val selectedApplicabilityFilter: CropApplicability? = null,
    val selectedExpenseForDetail: Expense? = null,
    val voidExpenseDialogId: String? = null,
    val linkExpenseDialogExpense: Expense? = null,
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val language: AppLanguage = AppLanguage.ENGLISH
) {
    val strings: AppStrings get() = getAppStrings(language)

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

    private val _formState = MutableStateFlow(AddExpenseFormState())
    private val _selectedFarmFilterId = MutableStateFlow<String?>(null)
    private val _selectedCategoryFilter = MutableStateFlow<ExpenseCategory?>(null)
    private val _selectedApplicabilityFilter = MutableStateFlow<CropApplicability?>(null)
    private val _selectedExpenseForDetail = MutableStateFlow<Expense?>(null)
    private val _voidExpenseDialogId = MutableStateFlow<String?>(null)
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
            _linkExpenseDialogExpense
        ) { appFilter, detailExp, voidId, linkExp ->
            FourGroup3(appFilter, detailExp, voidId, linkExp)
        },
        combine(
            _isLoading,
            _isActionLoading,
            _errorMessage,
            _successMessage,
            userPrefsRepo.userProfile
        ) { loading, actionLoading, errorMsg, successMsg, profile ->
            FiveGroup4(loading, actionLoading, errorMsg, successMsg, profile.language)
        }
    ) { g1, g2, g3, g4 ->
        ExpenseIncomeUiState(
            currentTab = g1.tab,
            expenses = g1.expenses,
            farms = g1.farms.ifEmpty { listOf(Farm(id = "default_farm", ownerId = userPrefsRepo.resolveEffectiveUid(), farmName = "Main Farm", totalArea = 5.0)) },
            farmPlots = g1.plots,
            farmSessions = g1.sessions,
            sessionCrops = g2.crops,
            activeAgreements = g2.agreements,
            formState = g2.form,
            selectedFarmFilterId = g2.farmFilter,
            selectedCategoryFilter = g2.catFilter,
            selectedApplicabilityFilter = g3.appFilter,
            selectedExpenseForDetail = g3.detailExp,
            voidExpenseDialogId = g3.voidId,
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
                    val firstFarmId = farms.first().id
                    _formState.update { it.copy(selectedFarmId = firstFarmId) }
                    loadFarmDependents(uid, firstFarmId)
                }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading farms", e) }
            .launchIn(viewModelScope)

        agreementsJob = bataiRepo.observeAgreements(uid)
            .onEach { agreements ->
                _activeAgreementsFlow.value = agreements.filter { it.status == "ACTIVE" }
            }
            .catch { e -> Log.e("ExpenseViewModel", "Error loading agreements", e) }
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
                    _formState.update { it.copy(selectedCropIds = setOf(crops.first().id)) }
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

    fun promptLinkExpense(expense: Expense?) {
        _linkExpenseDialogExpense.value = expense
    }

    fun clearFeedback() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun onFormFarmChange(farmId: String) {
        _formState.update {
            it.copy(
                selectedFarmId = farmId,
                selectedPlotId = null,
                selectedSessionId = null,
                selectedCropIds = emptySet(),
                validationError = null
            )
        }
        val uid = userPrefsRepo.resolveEffectiveUid()
        loadFarmDependents(uid, farmId)
    }

    fun onFormPlotChange(plotId: String?) {
        _formState.update { it.copy(selectedPlotId = plotId, validationError = null) }
    }

    fun onFormDateChange(dateMillis: Long) {
        _formState.update { it.copy(dateMillis = dateMillis, validationError = null) }
    }

    fun onFormCategoryChange(cat: ExpenseCategory) {
        _formState.update { it.copy(category = cat, validationError = null) }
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
        _formState.value = AddExpenseFormState(selectedFarmId = defaultFarmId)
        _currentTab.value = ExpenseViewTab.EXPENSE_LIST
    }

    fun startEditExpense(expense: Expense) {
        _formState.value = AddExpenseFormState(
            editingExpenseId = expense.id,
            selectedFarmId = expense.farmId,
            selectedPlotId = expense.plotId,
            dateMillis = expense.expenseDateMillis,
            category = expense.categoryEnum,
            description = expense.description,
            amountRupees = (expense.amountPaise / 100.0).toString(),
            scope = expense.scopeEnum,
            cropApplicability = expense.applicabilityEnum,
            selectedSessionId = expense.farmSessionId,
            selectedCropIds = expense.cropAllocations.map { it.cropId }.toSet(),
            allocationMethod = expense.allocationMethodEnum,
            actualPayer = expense.effectivePaidBy,
            vendor = expense.vendor,
            receiptReference = expense.receiptReference,
            notes = expense.notes
        )
        _currentTab.value = ExpenseViewTab.ADD_EXPENSE
    }

    fun computeCurrentAllocations(): List<CropAllocationDetail> {
        val form = _formState.value
        val amountPaise = form.amountPaise
        if (amountPaise <= 0L) return emptyList()

        if (form.cropApplicability == CropApplicability.PRE_CROP_UNASSIGNED || form.allocationMethod == CropAllocationMethod.UNALLOCATED) {
            return emptyList()
        }

        val allCrops = _sessionCropsFlow.value
        val targetCrops = if (form.selectedCropIds.isNotEmpty()) {
            allCrops.filter { form.selectedCropIds.contains(it.id) || form.selectedCropIds.contains(it.cropId) }
        } else {
            allCrops
        }

        if (targetCrops.isEmpty()) return emptyList()

        return when (form.allocationMethod) {
            CropAllocationMethod.DIRECT_CROP -> {
                CropAllocationEngine.allocateDirectCrop(amountPaise, targetCrops.first())
            }
            CropAllocationMethod.SELECTED_CROPS -> {
                CropAllocationEngine.allocateSelectedCropsEqual(amountPaise, targetCrops)
            }
            CropAllocationMethod.AREA_WEIGHTED -> {
                CropAllocationEngine.allocateAreaWeighted(amountPaise, targetCrops)
            }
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
        val farmAgreements = _activeAgreementsFlow.value.filter { it.farmId == form.selectedFarmId }

        val applicableAgreement = farmAgreements.firstOrNull { agree ->
            if (form.selectedPlotId != null && agree.scope == "SELECTED_PLOTS") {
                agree.applicablePlotIds.contains(form.selectedPlotId)
            } else if (agree.scope == "ENTIRE_FARM") {
                true
            } else false
        } ?: farmAgreements.firstOrNull()

        return CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = amountPaise,
            agreement = applicableAgreement,
            category = form.category,
            actualPayer = form.actualPayer
        )
    }

    fun submitExpense() {
        val form = _formState.value
        if (form.isSubmitting) return

        val uid = userPrefsRepo.resolveEffectiveUid()

        val effectiveFarmId = form.selectedFarmId.ifBlank { _farmsFlow.value.firstOrNull()?.id ?: "default_farm" }
        if (form.amountDouble <= 0.0) {
            _formState.update { it.copy(validationError = "Expense amount must be greater than zero.") }
            return
        }
        if (form.description.trim().isBlank()) {
            _formState.update { it.copy(validationError = "Please enter an expense description.") }
            return
        }

        if (form.scope == ExpenseScope.PLOT && form.selectedPlotId.isNullOrBlank()) {
            _formState.update { it.copy(validationError = "Please select a plot for plot-scoped expense.") }
            return
        }

        if (form.cropApplicability == CropApplicability.SPECIFIC_CROP && form.selectedCropIds.isEmpty()) {
            _formState.update { it.copy(validationError = "Please select the specific crop.") }
            return
        }

        val allocations = computeCurrentAllocations()
        if (form.allocationMethod != CropAllocationMethod.UNALLOCATED && form.cropApplicability != CropApplicability.PRE_CROP_UNASSIGNED) {
            val allocatedTotal = allocations.sumOf { it.allocatedAmountPaise }
            if (allocations.isNotEmpty() && allocatedTotal != form.amountPaise) {
                _formState.update {
                    it.copy(
                        validationError = "Allocated crop total (₹${allocatedTotal / 100.0}) does not match expense amount (₹${form.amountDouble})."
                    )
                }
                return
            }
        }

        val bataiBreakdown = computeCurrentBataiBreakdown()
        val allocatedResponsibilityList = CropAllocationEngine.buildAllocatedResponsibilityList(bataiBreakdown)

        _formState.update { it.copy(isSubmitting = true, validationError = null) }
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                val uid = userPrefsRepo.resolveEffectiveUid()
                val farm = _farmsFlow.value.firstOrNull { it.id == effectiveFarmId }
                val plot = _farmPlotsFlow.value.firstOrNull { it.id == form.selectedPlotId }
                val session = _farmSessionsFlow.value.firstOrNull { it.id == form.selectedSessionId }

                val expense = Expense(
                    id = form.editingExpenseId ?: "",
                    ownerUid = uid,
                    farmId = effectiveFarmId,
                    farmName = farm?.farmName ?: form.selectedFarmId,
                    plotId = form.selectedPlotId,
                    plotName = plot?.name,
                    farmSessionId = form.selectedSessionId,
                    sessionName = session?.sessionName,
                    description = form.description.trim(),
                    category = form.category.name,
                    amountPaise = form.amountPaise,
                    currency = "INR",
                    expenseDateMillis = form.dateMillis,
                    expenseScope = form.scope.name,
                    cropApplicability = form.cropApplicability.name,
                    cropAllocationMethod = form.allocationMethod.name,
                    cropAllocations = allocations,
                    bataiBreakdown = bataiBreakdown,
                    actualPayer = form.actualPayer,
                    paidBy = form.actualPayer,
                    allocatedResponsibility = allocatedResponsibilityList,
                    vendor = form.vendor.trim(),
                    receiptReference = form.receiptReference.trim(),
                    notes = form.notes.trim(),
                    status = "ACTIVE",
                    isVoided = false
                )

                if (form.editingExpenseId.isNullOrBlank()) {
                    expenseRepo.createExpense(uid, expense)
                    _successMessage.value = "Expense of ₹${form.amountDouble} recorded successfully!"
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
private data class FourGroup3<A, B, C, D>(val appFilter: A, val detailExp: B, val voidId: C, val linkExp: D)
private data class FiveGroup4<A, B, C, D, E>(val loading: A, val actionLoading: B, val errorMsg: C, val successMsg: D, val language: E)