package com.example.ui.batai

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAdvance
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.CustomWorkRule
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.LabourResponsibilityRule
import com.example.data.model.batai.Partner
import com.example.data.model.batai.PartnerAssignment
import com.example.data.model.batai.ProfitSharingMethod
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.batai.StandardWorkRuleCategory
import com.example.data.model.batai.WorkExpensePayer
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import java.util.UUID
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BataiTab {
    AGREEMENTS,
    PARTNERS,
    ADVANCES,
    CREATE_AGREEMENT
}

enum class CreateAgreementStep {
    SELECT_FARM,
    SELECT_PARTNER,
    ASSIGNMENT_SCOPE,
    RULES_CONFIGURATION,
    REVIEW
}

data class PartnerDialogState(
    val isOpen: Boolean = false,
    val partnerId: String? = null,
    val name: String = "",
    val phone: String = "",
    val village: String = "",
    val notes: String = "",
    val error: String? = null,
    val isSaving: Boolean = false
)

data class AdvanceDialogState(
    val isOpen: Boolean = false,
    val advanceId: String? = null,
    val agreementId: String = "",
    val partnerId: String = "",
    val farmId: String = "",
    val amountRupees: String = "",
    val advanceDateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val error: String? = null,
    val isSaving: Boolean = false
)

sealed class ConfirmAction {
    data class EndAgreement(val agreement: BataiAgreement) : ConfirmAction()
    data class CancelAgreement(val agreement: BataiAgreement) : ConfirmAction()
    data class ArchivePartner(val partner: Partner) : ConfirmAction()
    data class DeleteAdvance(val advance: BataiAdvance) : ConfirmAction()
}

data class CreateAgreementFlowState(
    val editingAgreementId: String? = null,
    val editingAssignmentId: String? = null,
    val editingPreviousFarmId: String? = null,
    val currentStep: CreateAgreementStep = CreateAgreementStep.SELECT_FARM,
    val selectedFarmId: String = "",
    val selectedPartnerId: String = "",
    val scope: AssignmentScope = AssignmentScope.ENTIRE_FARM,
    val selectedPlotIds: Set<String> = emptySet(),
    val startDateMillis: Long = System.currentTimeMillis(),
    val endDateMillis: Long? = null,
    val profitSharingMethod: ProfitSharingMethod = ProfitSharingMethod.PERCENTAGE,
    val ownerProfitPercentage: String = "50",
    val partnerProfitPercentage: String = "50",
    // Map with all 12 categories, defaulting to UNCONFIGURED (Requirement E: missing rules are not assumed 50:50)
    val expenseRules: Map<ExpenseWorkCategory, ExpenseResponsibilityRule> = ExpenseWorkCategory.values().associateWith { cat ->
        ExpenseResponsibilityRule(category = cat.code, responsibilityType = ResponsibilityType.UNCONFIGURED.name)
    },
    val labourRule: LabourResponsibilityRule = LabourResponsibilityRule(
        responsibilityType = ResponsibilityType.UNCONFIGURED.name
    ),
    // 15 Standard Work Division Rules (OWNER | PARTNER | BOTH) + Dynamic Custom Work Rules
    val workDivisionRules: Map<StandardWorkRuleCategory, WorkExpensePayer> = StandardWorkRuleCategory.defaultRulesMap(),
    val customWorkRules: List<CustomWorkRule> = emptyList(),
    val notes: String = "",
    val validationError: String? = null,
    val isSubmitting: Boolean = false
) {
    val isEditMode: Boolean get() = !editingAgreementId.isNullOrBlank()
    val ownerProfitDouble: Double get() = ownerProfitPercentage.toDoubleOrNull() ?: 0.0
    val partnerProfitDouble: Double get() = partnerProfitPercentage.toDoubleOrNull() ?: 0.0

    fun validateCurrentStep(farm: Farm?, farmPlots: List<Plot>): String? {
        when (currentStep) {
            CreateAgreementStep.SELECT_FARM -> {
                if (selectedFarmId.isBlank()) return "Please select a farm."
                if (farm == null) return "Selected farm not found."
            }
            CreateAgreementStep.SELECT_PARTNER -> {
                if (selectedPartnerId.isBlank()) return "Please select or create a Bataidar partner."
            }
            CreateAgreementStep.ASSIGNMENT_SCOPE -> {
                if (scope == AssignmentScope.SELECTED_PLOTS) {
                    if (selectedPlotIds.isEmpty()) return "Please select at least one plot for plot-scoped agreement."
                    val validFarmPlotIds = farmPlots.map { it.id }.toSet()
                    val invalidPlots = selectedPlotIds.filter { !validFarmPlotIds.contains(it) }
                    if (invalidPlots.isNotEmpty()) {
                        return "Security Error: Selected plot(s) do not belong to this farm."
                    }
                }
            }
            CreateAgreementStep.RULES_CONFIGURATION -> {
                if (profitSharingMethod == ProfitSharingMethod.PERCENTAGE) {
                    val ownerP = ownerProfitDouble
                    val partnerP = partnerProfitDouble
                    if (ownerP < 0 || partnerP < 0) return "Percentages cannot be negative."
                    if (kotlin.math.abs((ownerP + partnerP) - 100.0) > 0.01) {
                        return "Profit sharing percentages must total exactly 100% (currently ${ownerP + partnerP}%)."
                    }
                }
                for ((cat, rule) in expenseRules) {
                    val err = rule.validate()
                    if (err != null) return "${cat.labelEn}: $err"
                }
                val labourErr = labourRule.validate()
                if (labourErr != null) return "Labour rule: $labourErr"
            }
            CreateAgreementStep.REVIEW -> {
                // All steps are validated together before final submission
            }
        }
        return null
    }
}

data class BataiUiState(
    val currentTab: BataiTab = BataiTab.AGREEMENTS,
    val partners: List<Partner> = emptyList(),
    val assignments: List<PartnerAssignment> = emptyList(),
    val agreements: List<BataiAgreement> = emptyList(),
    val advances: List<BataiAdvance> = emptyList(),
    val farms: List<Farm> = emptyList(),
    val farmPlotsMap: Map<String, List<Plot>> = emptyMap(),
    val selectedAgreement: BataiAgreement? = null,
    val partnerDialog: PartnerDialogState = PartnerDialogState(),
    val advanceDialog: AdvanceDialogState = AdvanceDialogState(),
    val confirmAction: ConfirmAction? = null,
    val createFlow: CreateAgreementFlowState = CreateAgreementFlowState(),
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val isCloudAuthenticated: Boolean = true,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val language: AppLanguage = AppLanguage.ENGLISH
) {
    val strings: AppStrings get() = getAppStrings(language)
}

class BataiViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val bataiRepo = FirestoreBataiRepository.create(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)
    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }

    private val _currentTab = MutableStateFlow(BataiTab.AGREEMENTS)
    private val _partnersFlow = MutableStateFlow<List<Partner>>(emptyList())
    private val _assignmentsFlow = MutableStateFlow<List<PartnerAssignment>>(emptyList())
    private val _agreementsFlow = MutableStateFlow<List<BataiAgreement>>(emptyList())
    private val _advancesFlow = MutableStateFlow<List<BataiAdvance>>(emptyList())
    private val _farmsFlow = MutableStateFlow<List<Farm>>(emptyList())
    private val _farmPlotsMapFlow = MutableStateFlow<Map<String, List<Plot>>>(emptyMap())
    private val _selectedAgreement = MutableStateFlow<BataiAgreement?>(null)
    private val _partnerDialog = MutableStateFlow(PartnerDialogState())
    private val _advanceDialog = MutableStateFlow(AdvanceDialogState())
    private val _confirmAction = MutableStateFlow<ConfirmAction?>(null)
    private val _createFlow = MutableStateFlow(CreateAgreementFlowState())
    private val _isLoading = MutableStateFlow(false)
    private val _isActionLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _successMessage = MutableStateFlow<String?>(null)
    private val _isCloudAuthenticated = MutableStateFlow(true)

    private var activeUserId: String? = null
    private var partnersJob: Job? = null
    private var assignmentsJob: Job? = null
    private var agreementsJob: Job? = null
    private var advancesJob: Job? = null
    private var farmsJob: Job? = null
    private val plotsJobs = mutableMapOf<String, Job>()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _isCloudAuthenticated.value = user != null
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

    val uiState: StateFlow<BataiUiState> = combine(
        combine(
            _currentTab,
            _partnersFlow,
            _assignmentsFlow,
            _agreementsFlow,
            _farmsFlow
        ) { tab, partners, assignments, agreements, farms ->
            FiveTuples(tab, partners, assignments, agreements, farms)
        },
        combine(
            _farmPlotsMapFlow,
            _selectedAgreement,
            _partnerDialog,
            _confirmAction,
            _createFlow
        ) { plotsMap, selectedAgreement, partnerDialog, confirmAction, createFlow ->
            FiveTuples2(plotsMap, selectedAgreement, partnerDialog, confirmAction, createFlow)
        },
        combine(
            _isLoading,
            _isActionLoading,
            _isCloudAuthenticated,
            _errorMessage,
            _successMessage
        ) { loading, actionLoading, cloudAuth, errorMsg, successMsg ->
            FiveTuples3(loading, actionLoading, cloudAuth, errorMsg, successMsg)
        },
        combine(_advancesFlow, _advanceDialog, userPrefsRepo.userProfile) { advances, advDialog, profile ->
            Triple(advances, advDialog, profile)
        }
    ) { group1, group2, group3, group4 ->
        BataiUiState(
            currentTab = group1.tab,
            partners = group1.partners,
            assignments = group1.assignments,
            agreements = group1.agreements,
            advances = group4.first,
            farms = group1.farms,
            farmPlotsMap = group2.plotsMap,
            selectedAgreement = group2.selectedAgreement,
            partnerDialog = group2.partnerDialog,
            advanceDialog = group4.second,
            confirmAction = group2.confirmAction,
            createFlow = group2.createFlow,
            isLoading = group3.loading,
            isActionLoading = group3.actionLoading,
            isCloudAuthenticated = group3.cloudAuth,
            errorMessage = group3.errorMsg,
            successMessage = group3.successMsg,
            language = group4.third.language
        )
    }.stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5000),
        initialValue = BataiUiState()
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
            _isCloudAuthenticated.value = uid.isNotBlank()
            if (uid.isNotBlank() && activeUserId != uid) {
                activeUserId = uid
                startObserving(uid)
            }
        } catch (e: Exception) {
            Log.w("BataiViewModel", "Auth setup warning: ${e.message}")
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

        partnersJob = bataiRepo.observePartners(uid)
            .onEach { partners ->
                _partnersFlow.value = partners
                _isLoading.value = false
            }
            .catch { e -> Log.e("BataiViewModel", "Error observing partners", e) }
            .launchIn(viewModelScope)

        assignmentsJob = bataiRepo.observeAssignments(uid)
            .onEach { assignments -> _assignmentsFlow.value = assignments }
            .catch { e -> Log.e("BataiViewModel", "Error observing assignments", e) }
            .launchIn(viewModelScope)

        agreementsJob = bataiRepo.observeAgreements(uid)
            .onEach { agreements -> _agreementsFlow.value = agreements }
            .catch { e -> Log.e("BataiViewModel", "Error observing agreements", e) }
            .launchIn(viewModelScope)

        advancesJob = bataiRepo.observeAdvances(uid)
            .onEach { advances -> _advancesFlow.value = advances }
            .catch { e -> Log.e("BataiViewModel", "Error observing advances", e) }
            .launchIn(viewModelScope)

        farmsJob = farmRepo.observeFarms(uid)
            .onEach { farms ->
                _farmsFlow.value = farms.distinctBy { it.id }
                // Observe plots for each farm
                farms.forEach { farm ->
                    if (!plotsJobs.containsKey(farm.id)) {
                        plotsJobs[farm.id] = farmRepo.observePlots(uid, farm.id)
                            .onEach { plots ->
                                val distinctPlots = plots.filter { !it.isArchived }.distinctBy { it.id }
                                _farmPlotsMapFlow.update { currentMap ->
                                    currentMap + (farm.id to distinctPlots)
                                }
                                if (distinctPlots.isEmpty() && _createFlow.value.selectedFarmId == farm.id) {
                                    _createFlow.update { current ->
                                        if (current.scope == AssignmentScope.SELECTED_PLOTS) {
                                            current.copy(scope = AssignmentScope.ENTIRE_FARM, selectedPlotIds = emptySet())
                                        } else current
                                    }
                                }
                            }
                            .catch { e -> Log.e("BataiViewModel", "Error observing plots for ${farm.id}", e) }
                            .launchIn(viewModelScope)
                    }
                }
            }
            .catch { e -> Log.e("BataiViewModel", "Error observing farms", e) }
            .launchIn(viewModelScope)
    }

    private fun stopObserving() {
        partnersJob?.cancel()
        partnersJob = null
        assignmentsJob?.cancel()
        assignmentsJob = null
        agreementsJob?.cancel()
        agreementsJob = null
        advancesJob?.cancel()
        advancesJob = null
        farmsJob?.cancel()
        farmsJob = null
        plotsJobs.values.forEach { it.cancel() }
        plotsJobs.clear()
        _isLoading.value = false
    }

    // -------------------------------------------------------------
    // NAVIGATION / TABS
    // -------------------------------------------------------------

    fun selectTab(tab: BataiTab) {
        _currentTab.value = tab
        if (tab == BataiTab.CREATE_AGREEMENT && _createFlow.value.selectedFarmId.isBlank() && _farmsFlow.value.isNotEmpty()) {
            _createFlow.update { it.copy(selectedFarmId = _farmsFlow.value.first().id) }
        }
    }

    fun selectAgreement(agreement: BataiAgreement?) {
        _selectedAgreement.value = agreement
    }

    fun clearFeedback() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun setErrorMessage(msg: String) {
        _errorMessage.value = msg
    }

    // -------------------------------------------------------------
    // PARTNER MANAGEMENT
    // -------------------------------------------------------------

    fun openCreatePartnerDialog() {
        _partnerDialog.value = PartnerDialogState(isOpen = true)
    }

    fun openEditPartnerDialog(partner: Partner) {
        _partnerDialog.value = PartnerDialogState(
            isOpen = true,
            partnerId = partner.id,
            name = partner.name,
            phone = partner.phoneNumber,
            village = partner.village,
            notes = partner.notes
        )
    }

    fun closePartnerDialog() {
        _partnerDialog.value = PartnerDialogState(isOpen = false)
    }

    fun onPartnerNameChange(name: String) {
        _partnerDialog.update { it.copy(name = name, error = null) }
    }

    fun onPartnerPhoneChange(phone: String) {
        _partnerDialog.update { it.copy(phone = phone, error = null) }
    }

    fun onPartnerVillageChange(village: String) {
        _partnerDialog.update { it.copy(village = village, error = null) }
    }

    fun onPartnerNotesChange(notes: String) {
        _partnerDialog.update { it.copy(notes = notes, error = null) }
    }

    fun savePartner(onSuccess: ((Partner) -> Unit)? = null) {
        val form = _partnerDialog.value
        val nameTrimmed = form.name.trim()
        if (nameTrimmed.isEmpty()) {
            _partnerDialog.update { it.copy(error = "Partner name is required") }
            return
        }
        val phoneTrimmed = form.phone.trim()
        if (phoneTrimmed.isNotEmpty() && !Partner.isValidPhoneNumber(phoneTrimmed)) {
            _partnerDialog.update { it.copy(error = "Enter a valid 10-digit mobile number") }
            return
        }

        val uid = userPrefsRepo.resolveEffectiveUid()

        _partnerDialog.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                if (form.partnerId.isNullOrBlank()) {
                    val newPartner = Partner(
                        ownerId = uid,
                        name = nameTrimmed,
                        phoneNumber = phoneTrimmed,
                        village = form.village.trim(),
                        notes = form.notes.trim()
                    )
                    val newId = bataiRepo.createPartner(uid, newPartner)
                    val saved = newPartner.copy(id = newId)
                    _successMessage.value = "Partner '${nameTrimmed}' created successfully!"
                    _partnerDialog.value = PartnerDialogState(isOpen = false)
                    onSuccess?.invoke(saved)
                } else {
                    val updated = Partner(
                        id = form.partnerId,
                        ownerId = uid,
                        name = nameTrimmed,
                        phoneNumber = phoneTrimmed,
                        village = form.village.trim(),
                        notes = form.notes.trim()
                    )
                    bataiRepo.updatePartner(uid, updated)
                    _successMessage.value = "Partner details updated successfully!"
                    _partnerDialog.value = PartnerDialogState(isOpen = false)
                    onSuccess?.invoke(updated)
                }
            } catch (e: Exception) {
                Log.e("BataiViewModel", "Failed to save partner", e)
                _partnerDialog.update { it.copy(isSaving = false, error = e.localizedMessage ?: "Failed to save partner") }
            }
        }
    }

    fun promptArchivePartner(partner: Partner) {
        _confirmAction.value = ConfirmAction.ArchivePartner(partner)
    }

    fun confirmArchivePartner() {
        val action = _confirmAction.value as? ConfirmAction.ArchivePartner ?: return
        val uid = userPrefsRepo.resolveEffectiveUid()
        _confirmAction.value = null
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                bataiRepo.archivePartner(uid, action.partner.id)
                _successMessage.value = "Partner '${action.partner.name}' archived safely."
            } catch (e: Exception) {
                Log.e("BataiViewModel", "Error archiving partner", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to archive partner"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    // -------------------------------------------------------------
    // AGREEMENT LIFECYCLE (END / CANCEL)
    // -------------------------------------------------------------

    fun promptEndAgreement(agreement: BataiAgreement) {
        _confirmAction.value = ConfirmAction.EndAgreement(agreement)
    }

    fun promptCancelAgreement(agreement: BataiAgreement) {
        _confirmAction.value = ConfirmAction.CancelAgreement(agreement)
    }

    fun dismissConfirmAction() {
        _confirmAction.value = null
    }

    fun executeConfirmAction() {
        val action = _confirmAction.value ?: return
        val uid = userPrefsRepo.resolveEffectiveUid()
        _confirmAction.value = null
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                when (action) {
                    is ConfirmAction.EndAgreement -> {
                        bataiRepo.updateAgreementStatus(
                            ownerId = uid,
                            agreementId = action.agreement.id,
                            assignmentId = action.agreement.assignmentId,
                            newStatus = AgreementStatus.ENDED,
                            endDateMillis = System.currentTimeMillis(),
                            farmId = action.agreement.farmId
                        )
                        _successMessage.value = "Agreement ended successfully. Farm management updated and history preserved."
                    }
                    is ConfirmAction.CancelAgreement -> {
                        bataiRepo.updateAgreementStatus(
                            ownerId = uid,
                            agreementId = action.agreement.id,
                            assignmentId = action.agreement.assignmentId,
                            newStatus = AgreementStatus.CANCELLED,
                            endDateMillis = System.currentTimeMillis(),
                            farmId = action.agreement.farmId
                        )
                        _successMessage.value = "Agreement cancelled safely. Farm management updated."
                    }
                    is ConfirmAction.ArchivePartner -> {
                        bataiRepo.archivePartner(uid, action.partner.id)
                        _successMessage.value = "Partner archived."
                    }
                    is ConfirmAction.DeleteAdvance -> {
                        bataiRepo.deleteAdvance(uid, action.advance.id)
                        _successMessage.value = "Cash advance removed safely."
                    }
                }
            } catch (e: Exception) {
                Log.e("BataiViewModel", "Failed to execute confirm action", e)
                _errorMessage.value = e.localizedMessage ?: "Operation failed"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    // -------------------------------------------------------------
    // OWNER CASH ADVANCES TO BATAIDAR
    // -------------------------------------------------------------

    fun openAddAdvanceDialog(preselectedAgreement: BataiAgreement? = null) {
        val defaultAgreement = preselectedAgreement
            ?: _agreementsFlow.value.firstOrNull { it.statusEnum == AgreementStatus.ACTIVE }
            ?: _agreementsFlow.value.firstOrNull()
        val defaultPartnerId = defaultAgreement?.partnerId ?: _partnersFlow.value.firstOrNull()?.id.orEmpty()
        val defaultFarmId = defaultAgreement?.farmId ?: _farmsFlow.value.firstOrNull()?.id.orEmpty()
        _advanceDialog.value = AdvanceDialogState(
            isOpen = true,
            agreementId = defaultAgreement?.id.orEmpty(),
            partnerId = defaultPartnerId,
            farmId = defaultFarmId,
            advanceDateMillis = System.currentTimeMillis()
        )
    }

    fun openEditAdvanceDialog(advance: BataiAdvance) {
        val amtText = if (advance.amountPaise % 100L == 0L) {
            (advance.amountPaise / 100L).toString()
        } else {
            (advance.amountPaise / 100.0).toString()
        }
        _advanceDialog.value = AdvanceDialogState(
            isOpen = true,
            advanceId = advance.id,
            agreementId = advance.agreementId,
            partnerId = advance.partnerId,
            farmId = advance.farmId,
            amountRupees = amtText,
            advanceDateMillis = advance.advanceDateMillis,
            note = advance.note
        )
    }

    fun closeAdvanceDialog() {
        _advanceDialog.value = AdvanceDialogState(isOpen = false)
    }

    fun onAdvanceAgreementChange(agreementId: String) {
        val agreement = _agreementsFlow.value.firstOrNull { it.id == agreementId }
        _advanceDialog.update {
            it.copy(
                agreementId = agreementId,
                partnerId = agreement?.partnerId ?: it.partnerId,
                farmId = agreement?.farmId ?: it.farmId,
                error = null
            )
        }
    }

    fun onAdvancePartnerChange(partnerId: String) {
        val matchingAgreement = _agreementsFlow.value.firstOrNull { it.partnerId == partnerId && it.statusEnum == AgreementStatus.ACTIVE }
            ?: _agreementsFlow.value.firstOrNull { it.partnerId == partnerId }
        _advanceDialog.update {
            it.copy(
                partnerId = partnerId,
                agreementId = matchingAgreement?.id ?: it.agreementId,
                farmId = matchingAgreement?.farmId ?: it.farmId,
                error = null
            )
        }
    }

    fun onAdvanceAmountChange(amount: String) {
        val filtered = amount.filter { it.isDigit() || it == '.' }
        _advanceDialog.update { it.copy(amountRupees = filtered, error = null) }
    }

    fun onAdvanceDateChange(dateMillis: Long) {
        _advanceDialog.update { it.copy(advanceDateMillis = dateMillis, error = null) }
    }

    fun onAdvanceNoteChange(note: String) {
        _advanceDialog.update { it.copy(note = note, error = null) }
    }

    fun promptDeleteAdvance(advance: BataiAdvance) {
        _confirmAction.value = ConfirmAction.DeleteAdvance(advance)
    }

    fun saveAdvance() {
        val dialog = _advanceDialog.value
        val amountDouble = dialog.amountRupees.toDoubleOrNull() ?: 0.0
        if (amountDouble <= 0.0) {
            _advanceDialog.update { it.copy(error = "Enter an advance amount greater than ₹0") }
            return
        }
        val agreement = _agreementsFlow.value.firstOrNull { it.id == dialog.agreementId }
        val partnerId = dialog.partnerId.ifBlank { agreement?.partnerId.orEmpty() }
        if (partnerId.isBlank()) {
            _advanceDialog.update { it.copy(error = "Please select a Bataidar partner or agreement") }
            return
        }
        val partnerName = _partnersFlow.value.firstOrNull { it.id == partnerId }?.name
            ?: agreement?.partnerName
            ?: "Bataidar"
        val farmId = dialog.farmId.ifBlank { agreement?.farmId.orEmpty() }
        val farmName = _farmsFlow.value.firstOrNull { it.id == farmId }?.farmName.orEmpty()
        val amountPaise = kotlin.math.round(amountDouble * 100.0).toLong()
        val uid = userPrefsRepo.resolveEffectiveUid()

        _advanceDialog.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            try {
                val model = BataiAdvance(
                    id = dialog.advanceId ?: "",
                    ownerId = uid,
                    agreementId = agreement?.id ?: dialog.agreementId,
                    partnerId = partnerId,
                    partnerName = partnerName,
                    farmId = farmId,
                    farmName = farmName,
                    amountPaise = amountPaise,
                    advanceDateMillis = dialog.advanceDateMillis,
                    note = dialog.note.trim()
                )
                if (dialog.advanceId.isNullOrBlank()) {
                    bataiRepo.createAdvance(uid, model)
                    _successMessage.value = "Cash advance of ₹${dialog.amountRupees} recorded for $partnerName."
                } else {
                    bataiRepo.updateAdvance(uid, model)
                    _successMessage.value = "Cash advance updated successfully."
                }
                _advanceDialog.value = AdvanceDialogState(isOpen = false)
            } catch (e: Exception) {
                Log.e("BataiViewModel", "Failed to save advance", e)
                _advanceDialog.update { it.copy(isSaving = false, error = e.localizedMessage ?: "Failed to save advance") }
            }
        }
    }

    // -------------------------------------------------------------
    // CREATE AGREEMENT WIZARD
    // -------------------------------------------------------------

    fun startCreateAgreementFlow(preselectedFarmId: String? = null) {
        val initialFarmId = preselectedFarmId ?: _farmsFlow.value.firstOrNull()?.id ?: ""
        _createFlow.value = CreateAgreementFlowState(
            selectedFarmId = initialFarmId,
            currentStep = CreateAgreementStep.SELECT_FARM
        )
        _currentTab.value = BataiTab.CREATE_AGREEMENT
    }

    fun startEditAgreementFlow(agreement: BataiAgreement, initialStep: CreateAgreementStep = CreateAgreementStep.SELECT_FARM) {
        val restoredExpenseRules = ExpenseWorkCategory.values().associateWith { cat ->
            agreement.expenseRules.firstOrNull { it.category == cat.code }
                ?: ExpenseResponsibilityRule(category = cat.code, responsibilityType = ResponsibilityType.UNCONFIGURED.name)
        }
        val restoredWorkDivisionRules = StandardWorkRuleCategory.values().associateWith { stdCat ->
            val savedPayer = agreement.workDivisionRules[stdCat.code]
            if (savedPayer != null) {
                WorkExpensePayer.fromString(savedPayer)
            } else {
                val legacy = restoredExpenseRules[stdCat.legacyWorkCategory]
                when (legacy?.respTypeEnum) {
                    ResponsibilityType.OWNER_FULL -> WorkExpensePayer.OWNER
                    ResponsibilityType.PARTNER_FULL -> WorkExpensePayer.PARTNER
                    ResponsibilityType.SHARED_PERCENTAGE -> WorkExpensePayer.BOTH
                    else -> stdCat.defaultPayer
                }
            }
        }
        _createFlow.value = CreateAgreementFlowState(
            editingAgreementId = agreement.id,
            editingAssignmentId = agreement.assignmentId,
            editingPreviousFarmId = agreement.farmId,
            currentStep = initialStep,
            selectedFarmId = agreement.farmId,
            selectedPartnerId = agreement.partnerId,
            scope = agreement.scopeEnum,
            selectedPlotIds = agreement.applicablePlotIds.toSet(),
            startDateMillis = agreement.effectiveStartDateMillis,
            endDateMillis = agreement.effectiveEndDateMillis,
            profitSharingMethod = agreement.profitMethodEnum,
            ownerProfitPercentage = agreement.ownerProfitPercentage.toInt().toString(),
            partnerProfitPercentage = agreement.partnerProfitPercentage.toInt().toString(),
            expenseRules = restoredExpenseRules,
            labourRule = agreement.labourRule,
            workDivisionRules = restoredWorkDivisionRules,
            customWorkRules = agreement.customWorkRules,
            notes = agreement.notes
        )
        _currentTab.value = BataiTab.CREATE_AGREEMENT
    }

    fun setWizardStep(step: CreateAgreementStep) {
        _createFlow.update { it.copy(currentStep = step, validationError = null) }
    }

    fun selectWizardFarm(farmId: String) {
        val farmPlots = _farmPlotsMapFlow.value[farmId].orEmpty()
        _createFlow.update {
            it.copy(
                selectedFarmId = farmId,
                scope = if (farmPlots.isEmpty()) AssignmentScope.ENTIRE_FARM else it.scope,
                selectedPlotIds = emptySet(),
                validationError = null
            )
        }
    }

    fun selectWizardPartner(partnerId: String) {
        _createFlow.update { it.copy(selectedPartnerId = partnerId, validationError = null) }
    }

    fun setWizardScope(scope: AssignmentScope) {
        val farmPlots = _farmPlotsMapFlow.value[_createFlow.value.selectedFarmId].orEmpty()
        val effectiveScope = if (farmPlots.isEmpty()) AssignmentScope.ENTIRE_FARM else scope
        _createFlow.update {
            it.copy(
                scope = effectiveScope,
                selectedPlotIds = if (effectiveScope == AssignmentScope.ENTIRE_FARM) emptySet() else it.selectedPlotIds,
                validationError = null
            )
        }
    }

    fun toggleWizardPlotSelection(plotId: String) {
        _createFlow.update { current ->
            val set = current.selectedPlotIds.toMutableSet()
            if (set.contains(plotId)) set.remove(plotId) else set.add(plotId)
            current.copy(selectedPlotIds = set, validationError = null)
        }
    }

    fun setWizardProfitSharing(ownerPercent: String, partnerPercent: String) {
        _createFlow.update {
            it.copy(
                ownerProfitPercentage = ownerPercent,
                partnerProfitPercentage = partnerPercent,
                validationError = null
            )
        }
    }

    fun setWizardWorkDivisionRule(category: StandardWorkRuleCategory, payer: WorkExpensePayer) {
        _createFlow.update { current ->
            val updatedWorkMap = current.workDivisionRules.toMutableMap()
            updatedWorkMap[category] = payer

            val ownerPct = current.ownerProfitDouble.takeIf { it in 0.0..100.0 } ?: 50.0
            val partnerPct = (100.0 - ownerPct).coerceIn(0.0, 100.0)
            val (respType, oP, pP) = when (payer) {
                WorkExpensePayer.OWNER -> Triple(ResponsibilityType.OWNER_FULL, 100.0, 0.0)
                WorkExpensePayer.PARTNER -> Triple(ResponsibilityType.PARTNER_FULL, 0.0, 100.0)
                WorkExpensePayer.BOTH -> Triple(ResponsibilityType.SHARED_PERCENTAGE, ownerPct, partnerPct)
            }

            val updatedExpenseMap = current.expenseRules.toMutableMap()
            updatedExpenseMap[category.legacyWorkCategory] = ExpenseResponsibilityRule(
                category = category.legacyWorkCategory.code,
                responsibilityType = respType.name,
                ownerPercentage = oP,
                partnerPercentage = pP
            )

            val updatedLabour = if (category == StandardWorkRuleCategory.LABOUR) {
                LabourResponsibilityRule(
                    responsibilityType = respType.name,
                    ownerPercentage = oP,
                    partnerPercentage = pP
                )
            } else {
                current.labourRule
            }

            current.copy(
                workDivisionRules = updatedWorkMap,
                expenseRules = updatedExpenseMap,
                labourRule = updatedLabour,
                validationError = null
            )
        }
    }

    fun addCustomWorkRule(initialTitle: String = "") {
        _createFlow.update { current ->
            val newRule = CustomWorkRule(
                id = UUID.randomUUID().toString(),
                title = initialTitle,
                payer = WorkExpensePayer.BOTH.name
            )
            current.copy(customWorkRules = current.customWorkRules + newRule, validationError = null)
        }
    }

    fun updateCustomWorkRuleTitle(ruleId: String, title: String) {
        _createFlow.update { current ->
            val updated = current.customWorkRules.map {
                if (it.id == ruleId) it.copy(title = title) else it
            }
            current.copy(customWorkRules = updated, validationError = null)
        }
    }

    fun updateCustomWorkRulePayer(ruleId: String, payer: WorkExpensePayer) {
        _createFlow.update { current ->
            val updated = current.customWorkRules.map {
                if (it.id == ruleId) it.copy(payer = payer.name) else it
            }
            current.copy(customWorkRules = updated, validationError = null)
        }
    }

    fun removeCustomWorkRule(ruleId: String) {
        _createFlow.update { current ->
            current.copy(
                customWorkRules = current.customWorkRules.filterNot { it.id == ruleId },
                validationError = null
            )
        }
    }

    fun setWizardExpenseRule(
        category: ExpenseWorkCategory,
        respType: ResponsibilityType,
        ownerPercent: Double = 0.0,
        partnerPercent: Double = 0.0,
        notes: String = ""
    ) {
        _createFlow.update { current ->
            val updatedMap = current.expenseRules.toMutableMap()
            updatedMap[category] = ExpenseResponsibilityRule(
                category = category.code,
                responsibilityType = respType.name,
                ownerPercentage = ownerPercent,
                partnerPercentage = partnerPercent,
                notes = notes
            )
            current.copy(expenseRules = updatedMap, validationError = null)
        }
    }

    fun setWizardLabourRule(
        respType: ResponsibilityType,
        ownerPercent: Double = 0.0,
        partnerPercent: Double = 0.0,
        notes: String = ""
    ) {
        _createFlow.update { current ->
            current.copy(
                labourRule = LabourResponsibilityRule(
                    responsibilityType = respType.name,
                    ownerPercentage = ownerPercent,
                    partnerPercentage = partnerPercent,
                    notes = notes
                ),
                validationError = null
            )
        }
    }

    fun setWizardNotes(notes: String) {
        _createFlow.update { it.copy(notes = notes) }
    }

    fun nextWizardStep() {
        val flow = _createFlow.value
        val farm = _farmsFlow.value.firstOrNull { it.id == flow.selectedFarmId }
        val farmPlots = _farmPlotsMapFlow.value[flow.selectedFarmId] ?: emptyList()

        val error = flow.validateCurrentStep(farm, farmPlots)
        if (error != null) {
            _createFlow.update { it.copy(validationError = error) }
            return
        }

        val next = when (flow.currentStep) {
            CreateAgreementStep.SELECT_FARM -> CreateAgreementStep.SELECT_PARTNER
            CreateAgreementStep.SELECT_PARTNER -> CreateAgreementStep.ASSIGNMENT_SCOPE
            CreateAgreementStep.ASSIGNMENT_SCOPE -> CreateAgreementStep.RULES_CONFIGURATION
            CreateAgreementStep.RULES_CONFIGURATION -> CreateAgreementStep.REVIEW
            CreateAgreementStep.REVIEW -> CreateAgreementStep.REVIEW
        }
        _createFlow.update { it.copy(currentStep = next, validationError = null) }
    }

    fun prevWizardStep() {
        val flow = _createFlow.value
        val prev = when (flow.currentStep) {
            CreateAgreementStep.SELECT_FARM -> CreateAgreementStep.SELECT_FARM
            CreateAgreementStep.SELECT_PARTNER -> CreateAgreementStep.SELECT_FARM
            CreateAgreementStep.ASSIGNMENT_SCOPE -> CreateAgreementStep.SELECT_PARTNER
            CreateAgreementStep.RULES_CONFIGURATION -> CreateAgreementStep.ASSIGNMENT_SCOPE
            CreateAgreementStep.REVIEW -> CreateAgreementStep.RULES_CONFIGURATION
        }
        _createFlow.update { it.copy(currentStep = prev, validationError = null) }
    }

    /**
     * Requirement G: Prevent duplicate agreement creation from repeated taps.
     */
    fun submitAgreement() {
        val flow = _createFlow.value
        if (flow.isSubmitting) return

        val resolvedUid = userPrefsRepo.resolveEffectiveUid()

        val farm = _farmsFlow.value.firstOrNull { it.id == flow.selectedFarmId }
        val partner = _partnersFlow.value.firstOrNull { it.id == flow.selectedPartnerId }
        val farmPlots = _farmPlotsMapFlow.value[flow.selectedFarmId] ?: emptyList()

        if (farm == null) {
            _createFlow.update { it.copy(validationError = "Please create and select a valid farm first.") }
            return
        }
        if (partner == null) {
            _createFlow.update { it.copy(validationError = "Selected partner not found.") }
            return
        }

        // Validate final state
        val error = flow.validateCurrentStep(farm, farmPlots)
        if (error != null) {
            _createFlow.update { it.copy(validationError = error) }
            return
        }

        _createFlow.update { it.copy(isSubmitting = true, validationError = null) }
        _isActionLoading.value = true

        viewModelScope.launch {
            try {
                val uid = resolvedUid

                val ownerProfitPct = flow.ownerProfitDouble
                val partnerProfitPct = flow.partnerProfitDouble

                // Sync 15 workDivisionRules into 12 legacy expenseRules so settlement & report engines stay 100% consistent
                val syncedExpenseRules = ExpenseWorkCategory.values().map { legacyCat ->
                    val existing = flow.expenseRules[legacyCat]
                    if (existing != null && existing.respTypeEnum != ResponsibilityType.UNCONFIGURED) {
                        existing
                    } else {
                        val stdMatch = StandardWorkRuleCategory.values().firstOrNull { it.legacyWorkCategory == legacyCat }
                        val payer = stdMatch?.let { flow.workDivisionRules[it] }
                        when (payer) {
                            WorkExpensePayer.OWNER -> ExpenseResponsibilityRule(
                                category = legacyCat.code,
                                responsibilityType = ResponsibilityType.OWNER_FULL.name,
                                ownerPercentage = 100.0,
                                partnerPercentage = 0.0
                            )
                            WorkExpensePayer.PARTNER -> ExpenseResponsibilityRule(
                                category = legacyCat.code,
                                responsibilityType = ResponsibilityType.PARTNER_FULL.name,
                                ownerPercentage = 0.0,
                                partnerPercentage = 100.0
                            )
                            WorkExpensePayer.BOTH -> ExpenseResponsibilityRule(
                                category = legacyCat.code,
                                responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
                                ownerPercentage = ownerProfitPct,
                                partnerPercentage = partnerProfitPct
                            )
                            null -> existing ?: ExpenseResponsibilityRule(category = legacyCat.code)
                        }
                    }
                }

                val labourPayer = flow.workDivisionRules[StandardWorkRuleCategory.LABOUR] ?: WorkExpensePayer.PARTNER
                val syncedLabourRule = if (flow.labourRule.respTypeEnum != ResponsibilityType.UNCONFIGURED) {
                    flow.labourRule
                } else {
                    when (labourPayer) {
                        WorkExpensePayer.OWNER -> LabourResponsibilityRule(ResponsibilityType.OWNER_FULL.name, 100.0, 0.0)
                        WorkExpensePayer.PARTNER -> LabourResponsibilityRule(ResponsibilityType.PARTNER_FULL.name, 0.0, 100.0)
                        WorkExpensePayer.BOTH -> LabourResponsibilityRule(ResponsibilityType.SHARED_PERCENTAGE.name, ownerProfitPct, partnerProfitPct)
                    }
                }

                val workDivisionMap = flow.workDivisionRules.entries.associate { it.key.code to it.value.name }
                val cleanedCustomRules = flow.customWorkRules
                    .filter { it.title.isNotBlank() }
                    .map { it.copy(title = it.title.trim().uppercase()) }

                val assignment = PartnerAssignment(
                    id = flow.editingAssignmentId ?: "",
                    ownerId = uid,
                    farmId = farm.id,
                    partnerId = partner.id,
                    partnerName = partner.name,
                    partnerPhone = partner.phoneNumber,
                    scope = flow.scope.name,
                    selectedPlotIds = if (flow.scope == AssignmentScope.SELECTED_PLOTS) flow.selectedPlotIds.toList() else emptyList(),
                    startDateMillis = flow.startDateMillis,
                    endDateMillis = flow.endDateMillis,
                    status = AgreementStatus.ACTIVE.name,
                    notes = flow.notes.trim()
                )

                val agreement = BataiAgreement(
                    id = flow.editingAgreementId ?: "",
                    ownerId = uid,
                    farmId = farm.id,
                    assignmentId = flow.editingAssignmentId ?: "",
                    partnerId = partner.id,
                    partnerName = partner.name,
                    scope = flow.scope.name,
                    applicablePlotIds = if (flow.scope == AssignmentScope.SELECTED_PLOTS) flow.selectedPlotIds.toList() else emptyList(),
                    effectiveStartDateMillis = flow.startDateMillis,
                    effectiveEndDateMillis = flow.endDateMillis,
                    status = AgreementStatus.ACTIVE.name,
                    profitSharingMethod = flow.profitSharingMethod.name,
                    ownerProfitPercentage = ownerProfitPct,
                    partnerProfitPercentage = partnerProfitPct,
                    expenseRules = syncedExpenseRules,
                    labourRule = syncedLabourRule,
                    workDivisionRules = workDivisionMap,
                    customWorkRules = cleanedCustomRules,
                    notes = flow.notes.trim()
                )

                if (!flow.editingAgreementId.isNullOrBlank()) {
                    bataiRepo.updateAssignmentWithAgreement(
                        ownerId = uid,
                        assignmentId = flow.editingAssignmentId ?: "",
                        agreementId = flow.editingAgreementId,
                        assignment = assignment,
                        agreement = agreement,
                        previousFarmId = flow.editingPreviousFarmId
                    )
                    _successMessage.value = "Batai agreement for '${farm.farmName}' updated successfully!"
                } else {
                    bataiRepo.createAssignmentWithAgreement(
                        ownerId = uid,
                        assignment = assignment,
                        agreement = agreement
                    )
                    _successMessage.value = "Batai agreement for '${farm.farmName}' with partner '${partner.name}' successfully activated!"
                }

                _createFlow.value = CreateAgreementFlowState()
                _currentTab.value = BataiTab.AGREEMENTS
            } catch (e: Exception) {
                Log.e("BataiViewModel", "Failed to save agreement", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to save agreement"
                _createFlow.update { it.copy(isSubmitting = false, validationError = e.localizedMessage) }
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun updateAgreementDetails(agreement: BataiAgreement, ownerProfitPct: Double, partnerProfitPct: Double, notes: String) {
        val uid = userPrefsRepo.resolveEffectiveUid()
        _isActionLoading.value = true
        viewModelScope.launch {
            try {
                val updated = agreement.copy(
                    ownerProfitPercentage = ownerProfitPct,
                    partnerProfitPercentage = partnerProfitPct,
                    notes = notes.trim()
                )
                bataiRepo.updateAgreement(uid, updated)
                _successMessage.value = "Batai agreement updated successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update agreement"
            } finally {
                _isActionLoading.value = false
            }
        }
    }

    fun deleteAgreement(agreement: BataiAgreement) {
        val uid = userPrefsRepo.resolveEffectiveUid()
        _isActionLoading.value = true
        viewModelScope.launch {
            try {
                bataiRepo.deleteAgreement(uid, agreement.id, agreement.assignmentId, agreement.farmId)
                _successMessage.value = "Batai agreement deleted. Farm management updated."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to delete agreement"
            } finally {
                _isActionLoading.value = false
            }
        }
    }
}

// Helper tuples for combine
private data class FiveTuples<A, B, C, D, E>(val tab: A, val partners: B, val assignments: C, val agreements: D, val farms: E)
private data class FiveTuples2<A, B, C, D, E>(val plotsMap: A, val selectedAgreement: B, val partnerDialog: C, val confirmAction: D, val createFlow: E)
private data class FiveTuples3<A, B, C, D, E>(val loading: A, val actionLoading: B, val cloudAuth: C, val errorMsg: D, val successMsg: E)