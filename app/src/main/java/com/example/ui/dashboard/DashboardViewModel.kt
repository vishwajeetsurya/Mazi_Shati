package com.example.ui.dashboard

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartKrushiApp
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.expense.Expense
import com.example.data.model.farm.Farm
import com.example.data.model.farm.SessionCrop
import com.example.data.model.harvest.Sale
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.Worker
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreExpenseRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreHarvestSaleRepository
import com.example.data.repository.FirestoreLabourRepository
import com.example.domain.report.FinancialReportEngine
import com.example.domain.report.ReportFilterState
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class SyncState {
    object Idle : SyncState()
    object Syncing : SyncState()
    data class Success(val message: String, val syncedCount: Int) : SyncState()
    data class Error(val error: String) : SyncState()
}

data class DashboardActivityItem(
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val categoryCode: String = "",
    val amountRupees: Double = 0.0,
    val isIncome: Boolean = false,
    val isBataiFarm: Boolean = false,
    val dateMillis: Long = 0L
)

data class DashboardSummaryUiState(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netProfit: Double = 0.0,
    val ownerIncome: Double = 0.0,
    val ownerExpense: Double = 0.0,
    val ownerNetProfit: Double = 0.0,
    val bataiIncome: Double = 0.0,
    val bataiExpense: Double = 0.0,
    val bataiNetProfit: Double = 0.0,
    val bataiOwnerShare: Double = 0.0,
    val bataiPartnerShare: Double = 0.0,
    val bataiFamilyLabourCredit: Double = 0.0,
    val bataiNetSettlement: Double = 0.0, // Positive = Partner owes Owner; Negative = Owner owes Partner
    val farmsCount: Int = 0,
    val ownerFarmsCount: Int = 0,
    val bataiFarmsCount: Int = 0,
    val activeCropsCount: Int = 0,
    val workersCount: Int = 0,
    val totalAcres: Double = 0.0,
    val ownerAcres: Double = 0.0,
    val bataiAcres: Double = 0.0,
    val primaryFarmLocation: String = "",
    val activeCropNames: List<String> = emptyList(),
    val syncState: SyncState = SyncState.Idle,
    val recentActivities: List<DashboardActivityItem> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    init {
        SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val auth by lazy {
        SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }
    private val userPrefsRepo = UserPreferencesRepository(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val expenseRepo = FirestoreExpenseRepository.create(application)
    private val harvestSaleRepo = FirestoreHarvestSaleRepository.create(application)
    private val labourRepo = FirestoreLabourRepository.create(application)
    private val bataiRepo = FirestoreBataiRepository.create(application)

    private val _uidFlow = MutableStateFlow<String>(userPrefsRepo.resolveAuthenticatedUid())
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { _ ->
        _uidFlow.value = userPrefsRepo.resolveAuthenticatedUid()
    }

    init {
        try {
            auth.addAuthStateListener(authStateListener)
        } catch (e: Exception) {
            Log.w("DashboardViewModel", "Auth listener registration warning: ${e.message}")
        }
        viewModelScope.launch {
            userPrefsRepo.userProfile.collect {
                _uidFlow.value = userPrefsRepo.resolveAuthenticatedUid()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            auth.removeAuthStateListener(authStateListener)
        } catch (_: Exception) {}
    }

    @Suppress("UNCHECKED_CAST")
    val summaryState: StateFlow<DashboardSummaryUiState> = _uidFlow.flatMapLatest { uid: String ->
        if (uid.isBlank()) {
            flowOf(DashboardSummaryUiState(syncState = _syncState.value))
        } else {
            combine(
                harvestSaleRepo.observeSales(uid),
                expenseRepo.observeExpenses(uid),
                farmRepo.observeFarms(uid),
                farmRepo.observeAllSessionCrops(uid),
                labourRepo.observeWorkers(uid),
                bataiRepo.observeAgreements(uid),
                labourRepo.observeAttendances(uid),
                labourRepo.observePayouts(uid)
            ) { tuple ->
                val sales = tuple[0] as List<Sale>
                val expenses = tuple[1] as List<Expense>
                val farms = tuple[2] as List<Farm>
                val crops = tuple[3] as List<SessionCrop>
                val workers = tuple[4] as List<Worker>
                val agreements = tuple[5] as List<BataiAgreement>
                val attendances = tuple[6] as List<LabourAttendance>
                val payouts = tuple[7] as List<LabourPayout>

                val activeSales = sales.filter { it.status == "ACTIVE" }
                val activeExpenses = expenses.filter { it.isActive }
                val activeFarms = farms.filter { !it.isArchived }
                val activeCrops = crops.filter { !it.isArchived }
                val activeWorkers = workers.filter { it.isActive }

                val bataiFarmIds = activeFarms
                    .filter { it.managementType == "PARTNER_MANAGED" }
                    .map { it.id }
                    .toSet()

                val report = FinancialReportEngine.generateReport(
                    filter = ReportFilterState(),
                    farms = activeFarms,
                    plots = emptyList(),
                    sessionCrops = activeCrops,
                    expenses = activeExpenses,
                    attendances = attendances,
                    inventoryItems = emptyList(),
                    harvests = emptyList(),
                    harvestLots = emptyList(),
                    sales = activeSales,
                    buyers = emptyList(),
                    irrigationRecords = emptyList(),
                    bataiAgreements = agreements.filter { !it.isArchived },
                    labourPayouts = payouts
                )

                val ownerIncomeRupees = report.ownerFarmsIncomeRupees
                val ownerExpenseRupees = report.ownerFarmsExpenseRupees
                val ownerNetProfitRupees = report.ownerFarmsNetProfitRupees

                val bataiIncomeRupees = report.bataiFarmsIncomeRupees
                val bataiExpenseRupees = report.bataiFarmsExpenseRupees
                val bataiOwnerShareRupees = report.bataiFarmsOwnerShareRupees
                val bataiPartnerShareRupees = report.bataiFarmsPartnerShareRupees
                val bataiFamilyLabourCreditRupees = report.bataiFarmsFamilyLabourCreditRupees
                val bataiNetSettlementRupees = report.bataiFarmsNetSettlementRupees

                val expenseActivities = activeExpenses.map { exp ->
                    DashboardActivityItem(
                        id = "exp_${exp.id}",
                        title = exp.description.ifBlank { exp.categoryEnum.labelEn },
                        subtitle = listOfNotNull(
                            exp.farmName.takeIf { it.isNotBlank() },
                            exp.categoryEnum.labelEn
                        ).joinToString(" • "),
                        categoryCode = exp.category,
                        amountRupees = exp.amountRupees,
                        isIncome = false,
                        isBataiFarm = exp.farmId in bataiFarmIds,
                        dateMillis = exp.expenseDateMillis
                    )
                }

                val saleActivities = activeSales.map { sale ->
                    DashboardActivityItem(
                        id = "sale_${sale.id}",
                        title = sale.cropName.ifBlank { "Crop Sale" },
                        subtitle = listOfNotNull(
                            sale.farmName.takeIf { it.isNotBlank() },
                            sale.buyerName.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        categoryCode = "SALE",
                        amountRupees = sale.totalAmountRupees,
                        isIncome = true,
                        isBataiFarm = sale.farmId in bataiFarmIds || !sale.bataiAgreementId.isNullOrBlank(),
                        dateMillis = sale.saleDateMillis
                    )
                }

                val mergedRecent = (expenseActivities + saleActivities)
                    .sortedByDescending { it.dateMillis }
                    .take(10)

                val totalAcres = activeFarms.sumOf { it.totalArea }
                val bataiAcres = activeFarms.filter { it.id in bataiFarmIds }.sumOf { it.totalArea }
                val ownerAcres = (totalAcres - bataiAcres).coerceAtLeast(0.0)
                val primaryLocation = activeFarms.firstOrNull { it.location.isNotBlank() }?.location.orEmpty()
                val cropNames = activeCrops.mapNotNull { it.cropName.trim().takeIf { n -> n.isNotEmpty() } }.distinct()

                DashboardSummaryUiState(
                    totalIncome = ownerIncomeRupees + bataiIncomeRupees,
                    totalExpense = ownerExpenseRupees + bataiExpenseRupees,
                    netProfit = (ownerIncomeRupees + bataiIncomeRupees) - (ownerExpenseRupees + bataiExpenseRupees),
                    ownerIncome = ownerIncomeRupees,
                    ownerExpense = ownerExpenseRupees,
                    ownerNetProfit = ownerNetProfitRupees,
                    bataiIncome = bataiIncomeRupees,
                    bataiExpense = bataiExpenseRupees,
                    bataiNetProfit = bataiIncomeRupees - bataiExpenseRupees,
                    bataiOwnerShare = bataiOwnerShareRupees,
                    bataiPartnerShare = bataiPartnerShareRupees,
                    bataiFamilyLabourCredit = bataiFamilyLabourCreditRupees,
                    bataiNetSettlement = bataiNetSettlementRupees,
                    farmsCount = activeFarms.size,
                    ownerFarmsCount = activeFarms.size - bataiFarmIds.size,
                    bataiFarmsCount = bataiFarmIds.size,
                    activeCropsCount = activeCrops.size,
                    workersCount = activeWorkers.size,
                    totalAcres = totalAcres,
                    ownerAcres = ownerAcres,
                    bataiAcres = bataiAcres,
                    primaryFarmLocation = primaryLocation,
                    activeCropNames = cropNames,
                    syncState = _syncState.value,
                    recentActivities = mergedRecent
                )
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardSummaryUiState()
    )

    fun syncToFirestore() {
        val current = summaryState.value
        val count = current.farmsCount + current.activeCropsCount + current.workersCount
        _syncState.value = SyncState.Success("Cloud Firestore real-time persistence active", count)
    }
}