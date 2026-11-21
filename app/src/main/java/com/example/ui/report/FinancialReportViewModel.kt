package com.example.ui.report

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.batai.BataiAdvance
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.Partner
import com.example.data.model.expense.Expense
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.Sale
import com.example.data.model.inventory.CropCostAllocation
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.Worker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreExpenseRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreHarvestSaleRepository
import com.example.data.repository.FirestoreInventoryRepository
import com.example.data.repository.FirestoreIrrigationRepository
import com.example.data.repository.FirestoreLabourRepository
import com.example.domain.report.CompleteFinancialReportData
import com.example.domain.report.FinancialReportEngine
import com.example.domain.report.ReportFilterState
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class ReportFilterSelection(
    val managementType: String = "OWNER_MANAGED",
    val selectedFarmId: String? = null,
    val selectedPlotId: String? = null,
    val selectedCropId: String? = null,
    val selectedPartnerId: String? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null
)

data class FinancialReportUiState(
    val isLoading: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val selectedManagementType: String = "OWNER_MANAGED", // "OWNER_MANAGED" or "PARTNER_MANAGED"
    val farms: List<Farm> = emptyList(),
    val allPlots: List<Plot> = emptyList(),
    val plots: List<Plot> = emptyList(),
    val sessionCrops: List<SessionCrop> = emptyList(),
    val partners: List<Partner> = emptyList(),
    val agreements: List<BataiAgreement> = emptyList(),
    val selectedFarmId: String? = null,
    val selectedPlotId: String? = null,
    val selectedCropId: String? = null,
    val selectedPartnerId: String? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val reportData: CompleteFinancialReportData = CompleteFinancialReportData(),
    val userMessage: String? = null
) {
    val strings: AppStrings get() = getAppStrings(language)
}

@OptIn(ExperimentalCoroutinesApi::class)
class FinancialReportViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val farmRepo = FirestoreFarmRepository.create(application)
    private val expenseRepo = FirestoreExpenseRepository.create(application)
    private val harvestSaleRepo = FirestoreHarvestSaleRepository.create(application)
    private val labourRepo = FirestoreLabourRepository.create(application)
    private val inventoryRepo = FirestoreInventoryRepository.create(application)
    private val irrigationRepo = FirestoreIrrigationRepository.create(application)
    private val bataiRepo = FirestoreBataiRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)

    private val _filterSelection = MutableStateFlow(ReportFilterSelection())
    private val _uiState = MutableStateFlow(FinancialReportUiState())
    val uiState: StateFlow<FinancialReportUiState> = _uiState.asStateFlow()

    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }
    private val currentUid: String
        get() = userPrefsRepo.resolveEffectiveUid()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        if (firebaseAuth.currentUser != null) {
            loadData()
        } else {
            dataJob?.cancel()
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    init {
        viewModelScope.launch {
            userPrefsRepo.userProfile.collect { profile ->
                _uiState.update { it.copy(language = profile.language) }
            }
        }
        try {
            auth.addAuthStateListener(authStateListener)
        } catch (_: Exception) {}
        if (userPrefsRepo.resolveAuthenticatedUid().isNotBlank()) {
            loadData()
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            auth.removeAuthStateListener(authStateListener)
        } catch (_: Exception) {}
    }

    private var dataJob: Job? = null

    private fun observeAllPlotsForFarms(uid: String, farms: List<Farm>): Flow<List<Plot>> {
        val activeFarms = farms.filter { !it.isArchived && it.id.isNotBlank() }
        if (activeFarms.isEmpty()) return flowOf(emptyList())
        val plotFlows = activeFarms.map { farm -> farmRepo.observePlots(uid, farm.id) }
        return combine(plotFlows) { plotLists ->
            plotLists.flatMap { it }.filter { !it.isArchived }
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun loadData() {
        val uid = userPrefsRepo.resolveAuthenticatedUid()
        if (uid.isBlank()) {
            dataJob?.cancel()
            _uiState.update { it.copy(isLoading = false) }
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        dataJob?.cancel()

        val farmsFlow = farmRepo.observeFarms(uid)
        val allPlotsFlow = farmsFlow.flatMapLatest { farms -> observeAllPlotsForFarms(uid, farms) }

        dataJob = viewModelScope.launch {
            combine(
                farmsFlow,
                allPlotsFlow,
                farmRepo.observeAllSessionCrops(uid),
                expenseRepo.observeExpenses(uid),
                harvestSaleRepo.observeHarvests(uid),
                harvestSaleRepo.observeHarvestLots(uid),
                harvestSaleRepo.observeSales(uid),
                harvestSaleRepo.observeBuyers(uid),
                labourRepo.observeAttendances(uid),
                inventoryRepo.observeInventoryItems(uid),
                irrigationRepo.observeIrrigationRecords(uid),
                bataiRepo.observePartners(uid),
                bataiRepo.observeAgreements(uid),
                inventoryRepo.observeCropCostAllocations(uid),
                labourRepo.observePayouts(uid),
                bataiRepo.observeAdvances(uid),
                labourRepo.observeWorkers(uid),
                _filterSelection
            ) { tuple ->
                val farms = tuple[0] as List<Farm>
                val allPlots = tuple[1] as List<Plot>
                val crops = tuple[2] as List<SessionCrop>
                val expenses = tuple[3] as List<Expense>
                val harvests = tuple[4] as List<Harvest>
                val lots = tuple[5] as List<HarvestLot>
                val sales = tuple[6] as List<Sale>
                val buyers = tuple[7] as List<Buyer>
                val attendances = tuple[8] as List<LabourAttendance>
                val inventory = tuple[9] as List<InventoryItem>
                val irrigations = tuple[10] as List<IrrigationRecord>
                val partners = tuple[11] as List<Partner>
                val agreements = tuple[12] as List<BataiAgreement>
                val cropCostAllocations = tuple[13] as List<CropCostAllocation>
                val labourPayouts = tuple[14] as List<LabourPayout>
                val bataiAdvances = tuple[15] as List<BataiAdvance>
                val workers = tuple[16] as List<Worker>
                val sel = tuple[17] as ReportFilterSelection

                val selectedFarmPlots = if (sel.selectedFarmId != null) {
                    allPlots.filter { it.farmId == sel.selectedFarmId && !it.isArchived }
                } else {
                    emptyList()
                }
                val validSelectedPlotId = sel.selectedPlotId?.takeIf { pId ->
                    selectedFarmPlots.any { it.id == pId }
                }

                val filter = ReportFilterState(
                    selectedFarmId = sel.selectedFarmId,
                    selectedPlotId = validSelectedPlotId,
                    selectedCropId = sel.selectedCropId,
                    startDateMillis = sel.startDateMillis,
                    endDateMillis = sel.endDateMillis,
                    managementType = sel.managementType
                )

                val computedReport = FinancialReportEngine.generateReport(
                    filter = filter,
                    farms = farms,
                    plots = allPlots,
                    sessionCrops = crops,
                    expenses = expenses,
                    attendances = attendances,
                    inventoryItems = inventory,
                    harvests = harvests,
                    harvestLots = lots,
                    sales = sales,
                    buyers = buyers,
                    irrigationRecords = irrigations,
                    bataiAgreements = agreements,
                    cropCostAllocations = cropCostAllocations,
                    labourPayouts = labourPayouts,
                    bataiAdvances = bataiAdvances,
                    workers = workers
                )

                _uiState.value.copy(
                    isLoading = false,
                    selectedManagementType = sel.managementType,
                    farms = farms.filter { !it.isArchived },
                    allPlots = allPlots,
                    plots = selectedFarmPlots,
                    sessionCrops = crops.filter { !it.isArchived },
                    partners = partners.filter { !it.isArchived },
                    agreements = agreements.filter { !it.isArchived },
                    selectedFarmId = sel.selectedFarmId,
                    selectedPlotId = validSelectedPlotId,
                    selectedCropId = sel.selectedCropId,
                    selectedPartnerId = sel.selectedPartnerId,
                    startDateMillis = sel.startDateMillis,
                    endDateMillis = sel.endDateMillis,
                    reportData = computedReport
                )
            }.collect { updatedState ->
                _uiState.value = updatedState
            }
        }
    }

    fun onSelectManagementType(managementType: String) {
        if (_filterSelection.value.managementType == managementType) return
        _filterSelection.update {
            it.copy(
                managementType = managementType,
                selectedFarmId = null,
                selectedPlotId = null,
                selectedCropId = null
            )
        }
    }

    fun onSelectFarm(farmId: String?) {
        _filterSelection.update {
            it.copy(
                selectedFarmId = farmId,
                selectedPlotId = null,
                selectedCropId = null
            )
        }
    }

    fun onSelectPlot(plotId: String?) {
        _filterSelection.update { it.copy(selectedPlotId = plotId) }
    }

    fun onSelectCrop(cropId: String?) {
        _filterSelection.update { it.copy(selectedCropId = cropId) }
    }

    fun onSelectPartner(partnerId: String?) {
        _filterSelection.update { it.copy(selectedPartnerId = partnerId) }
    }

    fun onSelectDateRange(startMillis: Long?, endMillis: Long?) {
        _filterSelection.update { it.copy(startDateMillis = startMillis, endDateMillis = endMillis) }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
