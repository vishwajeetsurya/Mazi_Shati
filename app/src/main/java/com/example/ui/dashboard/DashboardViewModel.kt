package com.example.ui.dashboard

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartKrushiApp
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreExpenseRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreHarvestSaleRepository
import com.example.data.repository.FirestoreLabourRepository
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

data class DashboardSummaryUiState(
    val totalIncome: Double = 0.0,
    val totalExpense: Double = 0.0,
    val netProfit: Double = 0.0,
    val farmsCount: Int = 0,
    val activeCropsCount: Int = 0,
    val workersCount: Int = 0,
    val syncState: SyncState = SyncState.Idle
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

    private val _uidFlow = MutableStateFlow<String>(userPrefsRepo.resolveEffectiveUid())
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { _ ->
        _uidFlow.value = userPrefsRepo.resolveEffectiveUid()
    }

    init {
        try {
            auth.addAuthStateListener(authStateListener)
        } catch (e: Exception) {
            Log.w("DashboardViewModel", "Auth listener registration warning: ${e.message}")
        }
        viewModelScope.launch {
            userPrefsRepo.userProfile.collect {
                _uidFlow.value = userPrefsRepo.resolveEffectiveUid()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            auth.removeAuthStateListener(authStateListener)
        } catch (_: Exception) {}
    }

    val summaryState: StateFlow<DashboardSummaryUiState> = _uidFlow.flatMapLatest { uid: String ->
        if (uid.isBlank()) {
            flowOf(DashboardSummaryUiState(syncState = _syncState.value))
        } else {
            combine(
                harvestSaleRepo.observeSales(uid),
                expenseRepo.observeExpenses(uid),
                farmRepo.observeFarms(uid),
                farmRepo.observeAllSessionCrops(uid),
                labourRepo.observeWorkers(uid)
            ) { sales, expenses, farms, crops, workers ->
                val activeSales = sales.filter { it.status == "ACTIVE" }
                val activeExpenses = expenses.filter { it.isActive }
                val activeFarms = farms.filter { !it.isArchived }
                val activeCrops = crops.filter { !it.isArchived }
                val activeWorkers = workers.filter { it.isActive }

                val totalIncomeRupees = activeSales.sumOf { it.totalAmountRupees }
                val totalExpenseRupees = activeExpenses.sumOf { it.amountRupees }

                DashboardSummaryUiState(
                    totalIncome = totalIncomeRupees,
                    totalExpense = totalExpenseRupees,
                    netProfit = totalIncomeRupees - totalExpenseRupees,
                    farmsCount = activeFarms.size,
                    activeCropsCount = activeCrops.size,
                    workersCount = activeWorkers.size,
                    syncState = _syncState.value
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