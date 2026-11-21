package com.example.ui.farm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.farm.AreaUnit
import com.example.data.model.farm.CropMode
import com.example.data.model.farm.CropStatus
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmManagementType
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.farm.SessionSeason
import com.example.data.model.farm.SessionStatus
import com.example.data.model.farm.StandardCrop
import com.example.data.model.farm.StandardCropCatalog
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class FarmViewTab {
    FARMS,
    PLOTS,
    SESSIONS,
    CREATE_FARM
}

enum class CreateFarmStep {
    FARM_INFO,
    PLOT_SETUP,
    CROP_PLANNING,
    REVIEW
}

data class PlotDraft(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val area: String = "",
    val unit: AreaUnit = AreaUnit.ACRES,
    val notes: String = ""
) {
    val areaDouble: Double get() = area.toDoubleOrNull() ?: 0.0
    val areaInAcres: Double get() = unit.toAcres(areaDouble)
}

private const val MILLIS_PER_DAY = 86_400_000L

data class CropDraft(
    val cropId: String = "soybean",
    val cropName: String = "Soybean",
    val variety: String = "JS 335",
    val allocatedArea: String = "",
    val unit: AreaUnit = AreaUnit.ACRES,
    val sowingDateMillis: Long = System.currentTimeMillis(),
    val expectedDurationDays: Int = 100,
    val expectedHarvestDateMillis: Long = System.currentTimeMillis() + (100L * MILLIS_PER_DAY)
) {
    val areaDouble: Double get() = allocatedArea.toDoubleOrNull() ?: 0.0
    val areaInAcres: Double get() = unit.toAcres(areaDouble)
}

const val WHOLE_FARM_PLAN_KEY = "WHOLE_FARM"

data class PlotCropPlanDraft(
    val targetKey: String = WHOLE_FARM_PLAN_KEY,
    val sessionName: String = "Kharif 2026",
    val season: SessionSeason = SessionSeason.KHARIF,
    val sowingDateMillis: Long = System.currentTimeMillis(),
    val cropMode: CropMode = CropMode.SINGLE,
    val singleCrop: CropDraft = CropDraft(),
    val intercropMain: CropDraft = CropDraft(
        cropId = "soybean",
        cropName = "Soybean",
        variety = "JS 335",
        expectedDurationDays = 100,
        expectedHarvestDateMillis = System.currentTimeMillis() + (100L * MILLIS_PER_DAY)
    ),
    val intercropCompanion: CropDraft = CropDraft(
        cropId = "tur_pigeonpea",
        cropName = "Tur (Pigeonpea)",
        variety = "BDN 711",
        expectedDurationDays = 160,
        expectedHarvestDateMillis = System.currentTimeMillis() + (160L * MILLIS_PER_DAY)
    ),
    val extraIntercrops: List<CropDraft> = emptyList(),
    val intercropRatio: String = "6:1"
)

data class CreateFarmFlowState(
    val currentStep: CreateFarmStep = CreateFarmStep.FARM_INFO,
    // Step 1: Farm Info (All newly created farms default to OWNER_MANAGED; Batai assignment happens in Batai screen)
    val farmName: String = "",
    val totalArea: String = "",
    val areaUnit: AreaUnit = AreaUnit.ACRES,
    val location: String = "",
    val notes: String = "",
    val managementType: FarmManagementType = FarmManagementType.OWNER_MANAGED,
    val manageAsWholeWithoutPlots: Boolean = false,
    val farmInfoError: String? = null,

    // Step 2: Plot Setup
    val plots: List<PlotDraft> = emptyList(),
    val currentPlotName: String = "",
    val currentPlotArea: String = "",
    val currentPlotUnit: AreaUnit = AreaUnit.ACRES,
    val currentPlotNotes: String = "",
    val plotSetupError: String? = null,

    // Step 3: Crop Planning (active target + per-plot saved plans map)
    val planCropInitial: Boolean = true,
    val selectedPlotId: String? = null,
    val sessionName: String = "Kharif 2026",
    val season: SessionSeason = SessionSeason.KHARIF,
    val sowingDateMillis: Long = System.currentTimeMillis(),
    val cropMode: CropMode = CropMode.SINGLE,
    val singleCrop: CropDraft = CropDraft(),
    val intercropMain: CropDraft = CropDraft(
        cropId = "soybean",
        cropName = "Soybean",
        variety = "JS 335",
        expectedDurationDays = 100,
        expectedHarvestDateMillis = System.currentTimeMillis() + (100L * MILLIS_PER_DAY)
    ),
    val intercropCompanion: CropDraft = CropDraft(
        cropId = "tur_pigeonpea",
        cropName = "Tur (Pigeonpea)",
        variety = "BDN 711",
        expectedDurationDays = 160,
        expectedHarvestDateMillis = System.currentTimeMillis() + (160L * MILLIS_PER_DAY)
    ),
    val extraIntercrops: List<CropDraft> = emptyList(),
    val intercropRatio: String = "6:1",
    val plotCropPlans: Map<String, PlotCropPlanDraft> = emptyMap(),
    val cropPlanningError: String? = null,

    val isSubmitting: Boolean = false
) {
    val totalAreaDouble: Double get() = totalArea.toDoubleOrNull() ?: 0.0
    val totalAreaInAcres: Double get() = areaUnit.toAcres(totalAreaDouble)

    val totalPlotsAreaInAcres: Double get() = plots.sumOf { it.areaInAcres }
    val remainingUnallocatedAcres: Double get() = (totalAreaInAcres - totalPlotsAreaInAcres).coerceAtLeast(0.0)

    val activePlanKey: String get() = selectedPlotId ?: WHOLE_FARM_PLAN_KEY

    fun snapshotActivePlan(): PlotCropPlanDraft = PlotCropPlanDraft(
        targetKey = activePlanKey,
        sessionName = sessionName,
        season = season,
        sowingDateMillis = sowingDateMillis,
        cropMode = cropMode,
        singleCrop = singleCrop,
        intercropMain = intercropMain,
        intercropCompanion = intercropCompanion,
        extraIntercrops = extraIntercrops,
        intercropRatio = intercropRatio
    )

    fun allConfiguredPlans(): List<PlotCropPlanDraft> {
        val merged = plotCropPlans.toMutableMap()
        merged[activePlanKey] = snapshotActivePlan()
        return merged.values.toList()
    }
}

data class FarmCropUiState(
    val currentTab: FarmViewTab = FarmViewTab.FARMS,
    val farms: List<Farm> = emptyList(),
    val selectedFarmId: String? = null,
    val selectedFarm: Farm? = null,
    val plots: List<Plot> = emptyList(),
    val allPlots: List<Plot> = emptyList(),
    val sessions: List<FarmSession> = emptyList(),
    val allSessions: List<FarmSession> = emptyList(),
    val allSessionCrops: List<SessionCrop> = emptyList(),
    val createFlow: CreateFarmFlowState = CreateFarmFlowState(),
    val isLoading: Boolean = false,
    val isActionLoading: Boolean = false,
    val isCloudAuthenticated: Boolean = true,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val language: AppLanguage = AppLanguage.ENGLISH
) {
    val strings: AppStrings get() = getAppStrings(language)
}

class FarmCropViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val repository = FirestoreFarmRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)
    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }

    private val _currentTab = MutableStateFlow(FarmViewTab.FARMS)
    private val _selectedFarmId = MutableStateFlow<String?>(null)
    private val _createFlow = MutableStateFlow(CreateFarmFlowState())
    private val _actionLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _successMessage = MutableStateFlow<String?>(null)
    private val _isCloudAuthenticated = MutableStateFlow(true)

    private val _farmsFlow = MutableStateFlow<List<Farm>>(emptyList())
    private val _plotsFlow = MutableStateFlow<List<Plot>>(emptyList())
    private val _allPlotsFlow = MutableStateFlow<List<Plot>>(emptyList())
    private val _sessionsFlow = MutableStateFlow<List<FarmSession>>(emptyList())
    private val _allSessionsFlow = MutableStateFlow<List<FarmSession>>(emptyList())
    private val _allCropsFlow = MutableStateFlow<List<SessionCrop>>(emptyList())
    private val _isDataLoading = MutableStateFlow(false)

    private var activeUserId: String? = null
    private var farmsJob: Job? = null
    private var allCropsJob: Job? = null
    private var allSessionsJob: Job? = null
    private var allPlotsJob: Job? = null
    private var allPlotsInnerJob: Job? = null
    private var selectedFarmObserverJob: Job? = null
    private var plotsJob: Job? = null
    private var sessionsJob: Job? = null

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
            Log.w("FarmCropViewModel", "Auth setup warning: ${e.message}")
        }
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authStateListener)
        stopObserving()
    }

    fun startObserving(uid: String) {
        stopObserving()
        activeUserId = uid
        _isDataLoading.value = true

        farmsJob = repository.observeFarms(uid)
            .onEach { farms ->
                val uniqueFarms = farms.distinctBy { it.id }
                _farmsFlow.value = uniqueFarms
                _isDataLoading.value = false
                if (_selectedFarmId.value == null && uniqueFarms.isNotEmpty()) {
                    _selectedFarmId.value = uniqueFarms.first().id
                }
            }
            .catch { e ->
                Log.e("FarmCropViewModel", "Error loading farms for $uid", e)
                _isDataLoading.value = false
                _errorMessage.value = e.localizedMessage ?: "Failed to load farms from cloud"
            }
            .launchIn(viewModelScope)

        allSessionsJob = repository.observeSessions(uid, farmId = null)
            .onEach { sessions -> _allSessionsFlow.value = sessions.distinctBy { it.id } }
            .catch { e -> Log.e("FarmCropViewModel", "Error loading all sessions for $uid", e) }
            .launchIn(viewModelScope)

        allCropsJob = repository.observeAllSessionCrops(uid)
            .onEach { crops -> _allCropsFlow.value = crops.distinctBy { it.id } }
            .catch { e -> Log.e("FarmCropViewModel", "Error loading session crops for $uid", e) }
            .launchIn(viewModelScope)

        allPlotsJob = _farmsFlow.onEach { farms ->
            allPlotsInnerJob?.cancel()
            allPlotsInnerJob = null
            if (farms.isEmpty()) {
                _allPlotsFlow.value = emptyList()
            } else {
                allPlotsInnerJob = combine(farms.map { farm -> repository.observePlots(uid, farm.id) }) { plotLists ->
                    plotLists.flatMap { it }.distinctBy { it.id }
                }
                    .onEach { combinedPlots -> _allPlotsFlow.value = combinedPlots }
                    .catch { e -> Log.e("FarmCropViewModel", "Error loading all plots", e) }
                    .launchIn(viewModelScope)
            }
        }.launchIn(viewModelScope)

        selectedFarmObserverJob = _selectedFarmId.onEach { farmId ->
            plotsJob?.cancel()
            sessionsJob?.cancel()
            if (!farmId.isNullOrBlank()) {
                plotsJob = repository.observePlots(uid, farmId)
                    .onEach { plots -> _plotsFlow.value = plots.distinctBy { it.id } }
                    .catch { e -> Log.e("FarmCropViewModel", "Error loading plots", e) }
                    .launchIn(viewModelScope)

                sessionsJob = repository.observeSessions(uid, farmId)
                    .onEach { sessions -> _sessionsFlow.value = sessions.distinctBy { it.id } }
                    .catch { e -> Log.e("FarmCropViewModel", "Error loading sessions", e) }
                    .launchIn(viewModelScope)
            } else {
                _plotsFlow.value = emptyList()
                _sessionsFlow.value = emptyList()
            }
        }.launchIn(viewModelScope)
    }

    private fun stopObserving() {
        farmsJob?.cancel()
        allCropsJob?.cancel()
        allSessionsJob?.cancel()
        allPlotsJob?.cancel()
        allPlotsInnerJob?.cancel()
        selectedFarmObserverJob?.cancel()
        plotsJob?.cancel()
        sessionsJob?.cancel()
        farmsJob = null
        allCropsJob = null
        allSessionsJob = null
        allPlotsJob = null
        allPlotsInnerJob = null
        selectedFarmObserverJob = null
        plotsJob = null
        sessionsJob = null
        _farmsFlow.value = emptyList()
        _plotsFlow.value = emptyList()
        _allPlotsFlow.value = emptyList()
        _sessionsFlow.value = emptyList()
        _allSessionsFlow.value = emptyList()
        _allCropsFlow.value = emptyList()
        _isDataLoading.value = false
    }

    val uiState: StateFlow<FarmCropUiState> = combine(
        _currentTab,
        _farmsFlow,
        _selectedFarmId,
        _plotsFlow,
        _allPlotsFlow,
        _sessionsFlow,
        _allSessionsFlow,
        _allCropsFlow,
        _createFlow,
        _isDataLoading,
        _actionLoading,
        _errorMessage,
        _successMessage,
        _isCloudAuthenticated,
        userPrefsRepo.userProfile
    ) { args ->
        val currentTab = args[0] as FarmViewTab
        val farms = args[1] as List<Farm>
        val selectedFarmId = args[2] as String?
        val plots = args[3] as List<Plot>
        val allPlots = args[4] as List<Plot>
        val sessions = args[5] as List<FarmSession>
        val allSessions = args[6] as List<FarmSession>
        val allCrops = args[7] as List<SessionCrop>
        val createFlow = args[8] as CreateFarmFlowState
        val isDataLoading = args[9] as Boolean
        val isActionLoading = args[10] as Boolean
        val errorMessage = args[11] as String?
        val successMessage = args[12] as String?
        val isCloudAuthenticated = args[13] as Boolean
        val userProfile = args[14] as com.example.data.preferences.UserProfile

        val selectedFarm = farms.firstOrNull { it.id == selectedFarmId }

        FarmCropUiState(
            currentTab = currentTab,
            farms = farms,
            selectedFarmId = selectedFarmId,
            selectedFarm = selectedFarm,
            plots = plots,
            allPlots = allPlots,
            sessions = sessions,
            allSessions = allSessions,
            allSessionCrops = allCrops,
            createFlow = createFlow,
            isLoading = isDataLoading,
            isActionLoading = isActionLoading,
            isCloudAuthenticated = isCloudAuthenticated,
            errorMessage = errorMessage,
            successMessage = successMessage,
            language = userProfile.language
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FarmCropUiState()
    )


    fun selectTab(tab: FarmViewTab) {
        _currentTab.value = tab
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun selectFarm(farmId: String) {
        _selectedFarmId.value = farmId
    }

    fun clearFeedback() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    // -------------------------------------------------------------
    // CREATE FARM FLOW METHODS
    // -------------------------------------------------------------

    fun startCreateFarmFlow() {
        _createFlow.value = CreateFarmFlowState()
        _currentTab.value = FarmViewTab.CREATE_FARM
    }

    fun cancelCreateFarmFlow() {
        _createFlow.value = CreateFarmFlowState()
        _currentTab.value = FarmViewTab.FARMS
    }

    fun setCreateStep(step: CreateFarmStep) {
        _createFlow.update { it.copy(currentStep = step, farmInfoError = null, plotSetupError = null, cropPlanningError = null) }
    }

    // --- Step 1: Farm Info Handlers ---
    fun onFarmNameChange(name: String) {
        _createFlow.update { it.copy(farmName = name, farmInfoError = null) }
    }

    fun onTotalAreaChange(area: String) {
        val filtered = area.filter { it.isDigit() || it == '.' }
        _createFlow.update { it.copy(totalArea = filtered, farmInfoError = null) }
    }

    fun onAreaUnitChange(unit: AreaUnit) {
        _createFlow.update { it.copy(areaUnit = unit) }
    }

    fun onLocationChange(location: String) {
        _createFlow.update { it.copy(location = location) }
    }

    fun onNotesChange(notes: String) {
        _createFlow.update { it.copy(notes = notes) }
    }

    fun onManagementTypeChange(type: FarmManagementType) {
        _createFlow.update { it.copy(managementType = type) }
    }

    fun onToggleManageAsWhole(manageAsWhole: Boolean) {
        _createFlow.update { it.copy(manageAsWholeWithoutPlots = manageAsWhole) }
    }

    fun validateAndProceedToPlots(): Boolean {
        val flow = _createFlow.value
        val name = flow.farmName.trim()
        val area = flow.totalAreaDouble

        if (name.isBlank()) {
            _createFlow.update { it.copy(farmInfoError = "Farm name is required.") }
            return false
        }
        if (area <= 0) {
            _createFlow.update { it.copy(farmInfoError = "Total farm area must be greater than zero.") }
            return false
        }

        // If managing as whole farm, skip plot setup step or allow direct planning
        if (flow.manageAsWholeWithoutPlots) {
            _createFlow.update {
                it.copy(
                    currentStep = CreateFarmStep.CROP_PLANNING,
                    managementType = FarmManagementType.OWNER_MANAGED,
                    plots = emptyList(),
                    selectedPlotId = null,
                    singleCrop = it.singleCrop.copy(allocatedArea = flow.totalArea, unit = flow.areaUnit),
                    intercropMain = it.intercropMain.copy(
                        allocatedArea = String.format(java.util.Locale.US, "%.2f", flow.totalAreaDouble * 0.85),
                        unit = flow.areaUnit
                    ),
                    intercropCompanion = it.intercropCompanion.copy(
                        allocatedArea = String.format(java.util.Locale.US, "%.2f", flow.totalAreaDouble * 0.15),
                        unit = flow.areaUnit
                    )
                )
            }
        } else {
            _createFlow.update {
                it.copy(
                    currentStep = CreateFarmStep.PLOT_SETUP,
                    managementType = FarmManagementType.OWNER_MANAGED,
                    currentPlotUnit = flow.areaUnit
                )
            }
        }
        return true
    }

    // --- Step 2: Plot Setup Handlers ---
    fun onCurrentPlotNameChange(name: String) {
        _createFlow.update { it.copy(currentPlotName = name, plotSetupError = null) }
    }

    fun onCurrentPlotAreaChange(area: String) {
        val filtered = area.filter { it.isDigit() || it == '.' }
        _createFlow.update { it.copy(currentPlotArea = filtered, plotSetupError = null) }
    }

    fun onCurrentPlotUnitChange(unit: AreaUnit) {
        _createFlow.update { it.copy(currentPlotUnit = unit) }
    }

    fun onCurrentPlotNotesChange(notes: String) {
        _createFlow.update { it.copy(currentPlotNotes = notes) }
    }

    fun addPlotDraft(): Boolean {
        val flow = _createFlow.value
        val plotName = flow.currentPlotName.trim()
        val plotArea = flow.currentPlotArea.toDoubleOrNull() ?: 0.0

        if (plotName.isBlank()) {
            _createFlow.update { it.copy(plotSetupError = "Plot name or number is required.") }
            return false
        }
        if (plotArea <= 0) {
            _createFlow.update { it.copy(plotSetupError = "Plot area must be greater than zero.") }
            return false
        }

        val plotAreaInAcres = flow.currentPlotUnit.toAcres(plotArea)
        val projectedTotalPlotsAcres = flow.totalPlotsAreaInAcres + plotAreaInAcres

        if (projectedTotalPlotsAcres > flow.totalAreaInAcres + 0.001) {
            _createFlow.update {
                it.copy(
                    plotSetupError = "Total configured plots area (${String.format("%.2f", projectedTotalPlotsAcres)} acres) exceeds total farm area (${String.format("%.2f", flow.totalAreaInAcres)} acres)."
                )
            }
            return false
        }

        val newPlot = PlotDraft(
            name = plotName,
            area = flow.currentPlotArea,
            unit = flow.currentPlotUnit,
            notes = flow.currentPlotNotes.trim()
        )

        _createFlow.update {
            it.copy(
                plots = it.plots + newPlot,
                currentPlotName = "",
                currentPlotArea = "",
                currentPlotNotes = "",
                plotSetupError = null
            )
        }
        return true
    }

    fun removePlotDraft(index: Int) {
        _createFlow.update {
            val updated = it.plots.toMutableList()
            val removed = if (index in updated.indices) updated.removeAt(index) else null
            val updatedPlans = if (removed != null) it.plotCropPlans - removed.id else it.plotCropPlans
            it.copy(plots = updated, plotCropPlans = updatedPlans)
        }
    }

    fun proceedToCropPlanning() {
        val flow = _createFlow.value
        val firstPlot = flow.plots.firstOrNull()
        val targetKey = firstPlot?.id ?: WHOLE_FARM_PLAN_KEY
        val existingPlan = flow.plotCropPlans[targetKey]
        val targetArea = firstPlot?.areaDouble ?: flow.totalAreaDouble
        val targetUnit = firstPlot?.unit ?: flow.areaUnit

        _createFlow.update {
            if (existingPlan != null) {
                it.copy(
                    currentStep = CreateFarmStep.CROP_PLANNING,
                    selectedPlotId = firstPlot?.id,
                    sessionName = existingPlan.sessionName,
                    season = existingPlan.season,
                    sowingDateMillis = existingPlan.sowingDateMillis,
                    cropMode = existingPlan.cropMode,
                    singleCrop = existingPlan.singleCrop,
                    intercropMain = existingPlan.intercropMain,
                    intercropCompanion = existingPlan.intercropCompanion,
                    extraIntercrops = existingPlan.extraIntercrops,
                    intercropRatio = existingPlan.intercropRatio,
                    cropPlanningError = null
                )
            } else {
                it.copy(
                    currentStep = CreateFarmStep.CROP_PLANNING,
                    selectedPlotId = firstPlot?.id,
                    singleCrop = it.singleCrop.copy(allocatedArea = targetArea.toString(), unit = targetUnit),
                    intercropMain = it.intercropMain.copy(unit = targetUnit),
                    intercropCompanion = it.intercropCompanion.copy(unit = targetUnit),
                    extraIntercrops = emptyList(),
                    cropPlanningError = null
                )
            }
        }
        if (existingPlan == null) {
            recalculateIntercropAllocation()
        }
    }

    fun onSelectCreateFlowPlot(plotId: String?) {
        val flow = _createFlow.value
        val currentKey = flow.activePlanKey
        val nextKey = plotId ?: WHOLE_FARM_PLAN_KEY
        if (currentKey == nextKey) return

        val savedPlans = flow.plotCropPlans.toMutableMap()
        savedPlans[currentKey] = flow.snapshotActivePlan()

        val targetPlot = flow.plots.firstOrNull { it.id == plotId }
        val targetArea = targetPlot?.areaDouble ?: flow.totalAreaDouble
        val targetUnit = targetPlot?.unit ?: flow.areaUnit
        val nextPlan = savedPlans[nextKey]

        _createFlow.update {
            if (nextPlan != null) {
                it.copy(
                    selectedPlotId = plotId,
                    plotCropPlans = savedPlans,
                    sessionName = nextPlan.sessionName,
                    season = nextPlan.season,
                    sowingDateMillis = nextPlan.sowingDateMillis,
                    cropMode = nextPlan.cropMode,
                    singleCrop = nextPlan.singleCrop,
                    intercropMain = nextPlan.intercropMain,
                    intercropCompanion = nextPlan.intercropCompanion,
                    extraIntercrops = nextPlan.extraIntercrops,
                    intercropRatio = nextPlan.intercropRatio,
                    cropPlanningError = null
                )
            } else {
                val now = it.sowingDateMillis
                it.copy(
                    selectedPlotId = plotId,
                    plotCropPlans = savedPlans,
                    cropMode = CropMode.SINGLE,
                    singleCrop = CropDraft(
                        cropId = "soybean",
                        cropName = "Soybean",
                        variety = "JS 335",
                        allocatedArea = targetArea.toString(),
                        unit = targetUnit,
                        sowingDateMillis = now,
                        expectedDurationDays = 100,
                        expectedHarvestDateMillis = now + (100L * MILLIS_PER_DAY)
                    ),
                    intercropMain = CropDraft(
                        cropId = "soybean",
                        cropName = "Soybean",
                        variety = "JS 335",
                        allocatedArea = String.format(java.util.Locale.US, "%.2f", targetArea * 0.85),
                        unit = targetUnit,
                        sowingDateMillis = now,
                        expectedDurationDays = 100,
                        expectedHarvestDateMillis = now + (100L * MILLIS_PER_DAY)
                    ),
                    intercropCompanion = CropDraft(
                        cropId = "tur_pigeonpea",
                        cropName = "Tur (Pigeonpea)",
                        variety = "BDN 711",
                        allocatedArea = String.format(java.util.Locale.US, "%.2f", targetArea * 0.15),
                        unit = targetUnit,
                        sowingDateMillis = now,
                        expectedDurationDays = 160,
                        expectedHarvestDateMillis = now + (160L * MILLIS_PER_DAY)
                    ),
                    extraIntercrops = emptyList(),
                    intercropRatio = "6:1",
                    cropPlanningError = null
                )
            }
        }
    }

    fun addExtraIntercropDraft() {
        val flow = _createFlow.value
        val targetPlot = flow.plots.firstOrNull { it.id == flow.selectedPlotId }
        val targetUnit = targetPlot?.unit ?: flow.areaUnit
        val now = flow.sowingDateMillis
        val nextCrop = StandardCropCatalog.crops.firstOrNull { c ->
            c.id != flow.intercropMain.cropId &&
                c.id != flow.intercropCompanion.cropId &&
                flow.extraIntercrops.none { it.cropId == c.id }
        } ?: StandardCropCatalog.crops.last()
        val draft = CropDraft(
            cropId = nextCrop.id,
            cropName = nextCrop.nameEn,
            variety = nextCrop.defaultVariety,
            allocatedArea = "0.5",
            unit = targetUnit,
            sowingDateMillis = now,
            expectedDurationDays = nextCrop.typicalDurationDays,
            expectedHarvestDateMillis = now + (nextCrop.typicalDurationDays.toLong() * MILLIS_PER_DAY)
        )
        _createFlow.update {
            it.copy(extraIntercrops = it.extraIntercrops + draft, cropPlanningError = null)
        }
    }

    fun removeExtraIntercropDraft(index: Int) {
        _createFlow.update {
            val list = it.extraIntercrops.toMutableList()
            if (index in list.indices) list.removeAt(index)
            it.copy(extraIntercrops = list, cropPlanningError = null)
        }
    }

    fun onSelectExtraIntercrop(index: Int, crop: StandardCrop) {
        val sowing = _createFlow.value.sowingDateMillis
        _createFlow.update { flow ->
            val updated = flow.extraIntercrops.mapIndexed { i, item ->
                if (i == index) {
                    item.copy(
                        cropId = crop.id,
                        cropName = crop.nameEn,
                        variety = crop.defaultVariety,
                        expectedDurationDays = crop.typicalDurationDays,
                        expectedHarvestDateMillis = sowing + (crop.typicalDurationDays.toLong() * MILLIS_PER_DAY)
                    )
                } else item
            }
            flow.copy(extraIntercrops = updated, cropPlanningError = null)
        }
    }

    fun onExtraIntercropAreaChange(index: Int, area: String) {
        val filtered = area.filter { it.isDigit() || it == '.' }
        _createFlow.update { flow ->
            val updated = flow.extraIntercrops.mapIndexed { i, item ->
                if (i == index) item.copy(allocatedArea = filtered) else item
            }
            flow.copy(extraIntercrops = updated, cropPlanningError = null)
        }
    }

    fun onExtraIntercropVarietyChange(index: Int, variety: String) {
        _createFlow.update { flow ->
            val updated = flow.extraIntercrops.mapIndexed { i, item ->
                if (i == index) item.copy(variety = variety) else item
            }
            flow.copy(extraIntercrops = updated)
        }
    }

    fun onExtraIntercropDurationChange(index: Int, days: Int) {
        val safeDays = days.coerceAtLeast(0)
        _createFlow.update { flow ->
            val updated = flow.extraIntercrops.mapIndexed { i, item ->
                if (i == index) {
                    item.copy(
                        expectedDurationDays = safeDays,
                        expectedHarvestDateMillis = if (safeDays > 0) item.sowingDateMillis + (safeDays.toLong() * MILLIS_PER_DAY) else item.sowingDateMillis
                    )
                } else item
            }
            flow.copy(extraIntercrops = updated)
        }
    }

    // --- Step 3: Crop Planning Handlers ---
    fun onSessionNameChange(name: String) {
        _createFlow.update { it.copy(sessionName = name, cropPlanningError = null) }
    }

    fun onSeasonChange(season: SessionSeason) {
        _createFlow.update { it.copy(season = season) }
    }

    fun onSowingDateChange(millis: Long) {
        _createFlow.update {
            it.copy(
                sowingDateMillis = millis,
                singleCrop = it.singleCrop.copy(
                    sowingDateMillis = millis,
                    expectedHarvestDateMillis = millis + (it.singleCrop.expectedDurationDays.toLong() * MILLIS_PER_DAY)
                ),
                intercropMain = it.intercropMain.copy(
                    sowingDateMillis = millis,
                    expectedHarvestDateMillis = millis + (it.intercropMain.expectedDurationDays.toLong() * MILLIS_PER_DAY)
                ),
                intercropCompanion = it.intercropCompanion.copy(
                    sowingDateMillis = millis,
                    expectedHarvestDateMillis = millis + (it.intercropCompanion.expectedDurationDays.toLong() * MILLIS_PER_DAY)
                ),
                extraIntercrops = it.extraIntercrops.map { ex ->
                    ex.copy(
                        sowingDateMillis = millis,
                        expectedHarvestDateMillis = millis + (ex.expectedDurationDays.toLong() * MILLIS_PER_DAY)
                    )
                }
            )
        }
    }

    fun onCropModeChange(mode: CropMode) {
        _createFlow.update { it.copy(cropMode = mode) }
    }

    // Single crop handlers
    fun onSelectSingleCrop(crop: StandardCrop) {
        val currentSowing = _createFlow.value.sowingDateMillis
        _createFlow.update {
            it.copy(
                singleCrop = it.singleCrop.copy(
                    cropId = crop.id,
                    cropName = crop.nameEn,
                    variety = crop.defaultVariety,
                    expectedDurationDays = crop.typicalDurationDays,
                    expectedHarvestDateMillis = currentSowing + (crop.typicalDurationDays.toLong() * MILLIS_PER_DAY)
                )
            )
        }
    }

    fun onSingleCropVarietyChange(variety: String) {
        _createFlow.update { it.copy(singleCrop = it.singleCrop.copy(variety = variety)) }
    }

    fun onSingleCropAreaChange(area: String) {
        val filtered = area.filter { it.isDigit() || it == '.' }
        _createFlow.update { it.copy(singleCrop = it.singleCrop.copy(allocatedArea = filtered), cropPlanningError = null) }
    }

    fun onSingleCropDurationChange(days: Int) {
        val safeDays = days.coerceAtLeast(0)
        val sowing = _createFlow.value.singleCrop.sowingDateMillis
        _createFlow.update {
            it.copy(
                singleCrop = it.singleCrop.copy(
                    expectedDurationDays = safeDays,
                    expectedHarvestDateMillis = if (safeDays > 0) sowing + (safeDays.toLong() * MILLIS_PER_DAY) else sowing
                )
            )
        }
    }

    fun onSingleCropHarvestDateChange(millis: Long) {
        _createFlow.update { it.copy(singleCrop = it.singleCrop.copy(expectedHarvestDateMillis = millis)) }
    }

    // Intercrop handlers
    fun onSelectMainCrop(crop: StandardCrop) {
        val currentSowing = _createFlow.value.intercropMain.sowingDateMillis
        _createFlow.update {
            it.copy(
                intercropMain = it.intercropMain.copy(
                    cropId = crop.id,
                    cropName = crop.nameEn,
                    variety = crop.defaultVariety,
                    expectedDurationDays = crop.typicalDurationDays,
                    expectedHarvestDateMillis = currentSowing + (crop.typicalDurationDays.toLong() * MILLIS_PER_DAY)
                )
            )
        }
    }

    fun onSelectCompanionCrop(crop: StandardCrop) {
        val currentSowing = _createFlow.value.intercropCompanion.sowingDateMillis
        _createFlow.update {
            it.copy(
                intercropCompanion = it.intercropCompanion.copy(
                    cropId = crop.id,
                    cropName = crop.nameEn,
                    variety = crop.defaultVariety,
                    expectedDurationDays = crop.typicalDurationDays,
                    expectedHarvestDateMillis = currentSowing + (crop.typicalDurationDays.toLong() * MILLIS_PER_DAY)
                )
            )
        }
    }

    fun onMainCropVarietyChange(variety: String) {
        _createFlow.update { it.copy(intercropMain = it.intercropMain.copy(variety = variety)) }
    }

    fun onCompanionCropVarietyChange(variety: String) {
        _createFlow.update { it.copy(intercropCompanion = it.intercropCompanion.copy(variety = variety)) }
    }

    fun onMainCropDurationChange(days: Int) {
        val safeDays = days.coerceAtLeast(0)
        val sowing = _createFlow.value.intercropMain.sowingDateMillis
        _createFlow.update {
            it.copy(
                intercropMain = it.intercropMain.copy(
                    expectedDurationDays = safeDays,
                    expectedHarvestDateMillis = if (safeDays > 0) sowing + (safeDays.toLong() * MILLIS_PER_DAY) else sowing
                )
            )
        }
    }

    fun onCompanionCropDurationChange(days: Int) {
        val safeDays = days.coerceAtLeast(0)
        val sowing = _createFlow.value.intercropCompanion.sowingDateMillis
        _createFlow.update {
            it.copy(
                intercropCompanion = it.intercropCompanion.copy(
                    expectedDurationDays = safeDays,
                    expectedHarvestDateMillis = if (safeDays > 0) sowing + (safeDays.toLong() * MILLIS_PER_DAY) else sowing
                )
            )
        }
    }

    fun onIntercropRatioChange(ratio: String) {
        _createFlow.update { it.copy(intercropRatio = ratio) }
        recalculateIntercropAllocation()
    }

    fun onMainCropAreaChange(area: String) {
        val filtered = area.filter { it.isDigit() || it == '.' }
        _createFlow.update { it.copy(intercropMain = it.intercropMain.copy(allocatedArea = filtered), cropPlanningError = null) }
    }

    fun onCompanionCropAreaChange(area: String) {
        val filtered = area.filter { it.isDigit() || it == '.' }
        _createFlow.update { it.copy(intercropCompanion = it.intercropCompanion.copy(allocatedArea = filtered), cropPlanningError = null) }
    }

    fun onMainCropHarvestDateChange(millis: Long) {
        _createFlow.update { it.copy(intercropMain = it.intercropMain.copy(expectedHarvestDateMillis = millis)) }
    }

    fun onCompanionCropHarvestDateChange(millis: Long) {
        _createFlow.update { it.copy(intercropCompanion = it.intercropCompanion.copy(expectedHarvestDateMillis = millis)) }
    }

    /**
     * Recalculates suggested allocations from the intercrop ratio e.g. "6:1"
     * Example: 7 acres, ratio 6:1 -> 6.0 acres Soybean, 1.0 acre Tur
     */
    fun recalculateIntercropAllocation() {
        val flow = _createFlow.value
        val ratioStr = flow.intercropRatio.trim()
        val parts = ratioStr.split(":").mapNotNull { it.trim().toDoubleOrNull() }
        val selectedPlot = flow.plots.firstOrNull { it.id == flow.selectedPlotId } ?: flow.plots.firstOrNull()
        val targetArea = selectedPlot?.areaDouble ?: flow.totalAreaDouble

        if (parts.size == 2 && parts[0] > 0 && parts[1] > 0 && targetArea > 0) {
            val totalRatioParts = parts[0] + parts[1]
            val mainShare = (parts[0] / totalRatioParts) * targetArea
            val companionShare = (parts[1] / totalRatioParts) * targetArea

            _createFlow.update {
                it.copy(
                    intercropMain = it.intercropMain.copy(allocatedArea = String.format(java.util.Locale.US, "%.2f", mainShare)),
                    intercropCompanion = it.intercropCompanion.copy(allocatedArea = String.format(java.util.Locale.US, "%.2f", companionShare)),
                    cropPlanningError = null
                )
            }
        }
    }

    fun proceedToReview(): Boolean {
        val flow = _createFlow.value
        val allPlans = flow.allConfiguredPlans()

        for (plan in allPlans) {
            val plot = flow.plots.firstOrNull { it.id == plan.targetKey }
            val maxApplicableArea = plot?.areaDouble ?: flow.totalAreaDouble
            val targetLabel = plot?.name ?: "Whole Farm"

            if (plan.sessionName.isBlank()) {
                _createFlow.update { it.copy(cropPlanningError = "Session name is required for $targetLabel.") }
                return false
            }

            if (plan.cropMode == CropMode.SINGLE) {
                val area = plan.singleCrop.areaDouble
                if (area <= 0) {
                    _createFlow.update { it.copy(cropPlanningError = "Crop allocated area for $targetLabel must be greater than zero.") }
                    return false
                }
                if (area > maxApplicableArea + 0.001) {
                    _createFlow.update { it.copy(cropPlanningError = "Allocated area ($area) exceeds available area ($maxApplicableArea) on $targetLabel.") }
                    return false
                }
            } else {
                val mainArea = plan.intercropMain.areaDouble
                val compArea = plan.intercropCompanion.areaDouble
                val extraAreas = plan.extraIntercrops.sumOf { it.areaDouble }
                if (mainArea <= 0 || compArea <= 0 || plan.extraIntercrops.any { it.areaDouble <= 0 }) {
                    _createFlow.update { it.copy(cropPlanningError = "All crops in the intercrop on $targetLabel must have positive allocated areas.") }
                    return false
                }
                val total = mainArea + compArea + extraAreas
                if (total > maxApplicableArea + 0.001) {
                    _createFlow.update {
                        it.copy(
                            cropPlanningError = "Total intercrop area (${String.format("%.2f", total)}) exceeds available area (${String.format("%.2f", maxApplicableArea)}) on $targetLabel."
                        )
                    }
                    return false
                }
            }
        }

        val updatedPlans = flow.plotCropPlans.toMutableMap()
        updatedPlans[flow.activePlanKey] = flow.snapshotActivePlan()
        _createFlow.update {
            it.copy(
                currentStep = CreateFarmStep.REVIEW,
                plotCropPlans = updatedPlans,
                cropPlanningError = null
            )
        }
        return true
    }

    private fun resolveUserId(): String {
        val user = auth.currentUser
        if (user != null) {
            return user.uid
        }
        val currentActive = activeUserId
        if (!currentActive.isNullOrBlank()) {
            return currentActive
        }
        val profile = userPrefsRepo.userProfile.value
        if (profile.phoneNumber.isNotBlank()) {
            return "user_${profile.phoneNumber}"
        }
        throw IllegalStateException("Please sign in with Google to enable cloud farm storage")
    }

    fun setErrorMessage(msg: String) {
        _errorMessage.value = msg
    }

    fun setSuccessMessage(msg: String) {
        _successMessage.value = msg
    }

    // --- Step 4: Submit to Firestore ---
    fun submitCreateFarm() {
        val flow = _createFlow.value
        if (flow.isSubmitting) return // Prevent duplicate submission

        _createFlow.update { it.copy(isSubmitting = true) }
        _actionLoading.value = true
        _errorMessage.value = null

        viewModelScope.launch {
            try {
                val uid = resolveUserId()

                // 1. Create Farm Document (Always starts with plotCount = 0 and OWNER_MANAGED;
                //    createPlot recalculates exact plotCount and Batai screen controls PARTNER_MANAGED)
                val farmDoc = Farm(
                    ownerId = uid,
                    farmName = flow.farmName.trim(),
                    totalArea = flow.totalAreaDouble,
                    areaUnit = flow.areaUnit.name,
                    plotCount = 0,
                    location = flow.location.trim(),
                    notes = flow.notes.trim(),
                    managementType = FarmManagementType.OWNER_MANAGED.name,
                    isArchived = false
                )
                val newFarmId = repository.createFarm(uid, farmDoc)

                // 2. Create Plot Documents if any
                val draftIdToCreatedId = mutableMapOf<String, String>()
                val createdPlots = mutableListOf<String>()
                flow.plots.forEach { draft ->
                    val plot = Plot(
                        farmId = newFarmId,
                        ownerId = uid,
                        name = draft.name.trim(),
                        area = draft.areaDouble,
                        unit = draft.unit.name,
                        notes = draft.notes.trim(),
                        isArchived = false
                    )
                    val plotId = repository.createPlot(
                        userId = uid,
                        farmId = newFarmId,
                        plot = plot,
                        farmTotalAreaInAcres = flow.totalAreaInAcres,
                        existingPlotsAreaInAcres = flow.plots.take(createdPlots.size).sumOf { it.areaInAcres }
                    )
                    createdPlots.add(plotId)
                    draftIdToCreatedId[draft.id] = plotId
                }

                // 3. Create independent FarmSession & SessionCrop records for EVERY configured plot plan
                val configuredPlans = flow.allConfiguredPlans()
                for (plan in configuredPlans) {
                    val plotDraft = flow.plots.firstOrNull { it.id == plan.targetKey }
                    val resolvedPlotId = if (plan.targetKey != WHOLE_FARM_PLAN_KEY) {
                        draftIdToCreatedId[plan.targetKey]
                    } else null
                    val applicableAreaAcres = plotDraft?.areaInAcres ?: flow.totalAreaInAcres

                    val session = FarmSession(
                        ownerId = uid,
                        farmId = newFarmId,
                        plotId = resolvedPlotId,
                        sessionName = if (plotDraft != null && configuredPlans.size > 1 && !plan.sessionName.contains(plotDraft.name, ignoreCase = true)) {
                            "${plan.sessionName.trim()} - ${plotDraft.name}"
                        } else plan.sessionName.trim(),
                        season = plan.season.name,
                        sowingDateMillis = plan.sowingDateMillis,
                        cropMode = plan.cropMode.name,
                        status = SessionStatus.PLANNING.name,
                        intercropRatio = if (plan.cropMode == CropMode.INTERCROP) plan.intercropRatio else null,
                        notes = "",
                        isArchived = false
                    )

                    val cropRecords = if (plan.cropMode == CropMode.SINGLE) {
                        listOf(
                            SessionCrop(
                                ownerId = uid,
                                farmId = newFarmId,
                                plotId = resolvedPlotId,
                                cropId = plan.singleCrop.cropId,
                                cropName = plan.singleCrop.cropName,
                                variety = plan.singleCrop.variety,
                                allocatedArea = plan.singleCrop.areaDouble,
                                unit = plan.singleCrop.unit.name,
                                sowingDateMillis = plan.singleCrop.sowingDateMillis,
                                expectedDurationDays = plan.singleCrop.expectedDurationDays,
                                expectedHarvestDateMillis = plan.singleCrop.expectedHarvestDateMillis,
                                status = CropStatus.PLANNED.name
                            )
                        )
                    } else {
                        val allIntercrops = listOf(plan.intercropMain, plan.intercropCompanion) + plan.extraIntercrops
                        allIntercrops.map { draft ->
                            SessionCrop(
                                ownerId = uid,
                                farmId = newFarmId,
                                plotId = resolvedPlotId,
                                cropId = draft.cropId,
                                cropName = draft.cropName,
                                variety = draft.variety,
                                allocatedArea = draft.areaDouble,
                                unit = draft.unit.name,
                                sowingDateMillis = draft.sowingDateMillis,
                                expectedDurationDays = draft.expectedDurationDays,
                                expectedHarvestDateMillis = draft.expectedHarvestDateMillis,
                                status = CropStatus.PLANNED.name
                            )
                        }
                    }

                    repository.createSessionWithCrops(
                        userId = uid,
                        session = session,
                        crops = cropRecords,
                        maxApplicableAreaInAcres = applicableAreaAcres
                    )
                }

                _selectedFarmId.value = newFarmId
                _createFlow.value = CreateFarmFlowState()
                _currentTab.value = FarmViewTab.FARMS
                _successMessage.value = "Farm '${flow.farmName}' created successfully in cloud!"
            } catch (e: Exception) {
                Log.e("FarmCropViewModel", "Failed to create farm", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to save farm to Firestore"
                _createFlow.update { it.copy(isSubmitting = false) }
            } finally {
                _actionLoading.value = false
            }
        }
    }

    // -------------------------------------------------------------
    // MANAGEMENT ACTIONS
    // -------------------------------------------------------------

    fun archiveFarm(farmId: String) {
        val resolvedUid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                val uid = resolvedUid
                repository.archiveFarm(uid, farmId)
                _successMessage.value = "Farm archived safely. Historical records preserved."
                if (_selectedFarmId.value == farmId) {
                    val remaining = _farmsFlow.value.filter { it.id != farmId }
                    _selectedFarmId.value = remaining.firstOrNull()?.id
                }
            } catch (e: Exception) {
                Log.e("FarmCropViewModel", "Failed to archive farm", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to archive farm"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun archivePlot(farmId: String, plotId: String) {
        val resolvedUid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                val uid = resolvedUid
                repository.archivePlot(uid, farmId, plotId)
                _successMessage.value = "Plot archived safely."
            } catch (e: Exception) {
                Log.e("FarmCropViewModel", "Failed to archive plot", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to archive plot"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun archiveSession(sessionId: String) {
        val resolvedUid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                val uid = resolvedUid
                repository.archiveSession(uid, sessionId)
                _successMessage.value = "Crop session archived safely."
            } catch (e: Exception) {
                Log.e("FarmCropViewModel", "Failed to archive session", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to archive session"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun updateFarmDetails(farm: Farm) {
        val uid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                repository.updateFarm(uid, farm)
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) "शेत माहिती अपडेट केली." else "Farm updated successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update farm"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun updatePlotDetails(plot: Plot) {
        val uid = userPrefsRepo.resolveEffectiveUid()
        val selectedFarm = uiState.value.selectedFarm ?: return
        val otherPlotsAcres = uiState.value.plots.filter { it.id != plot.id }.sumOf { it.areaInAcres }
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                repository.updatePlot(uid, selectedFarm.id, plot, selectedFarm.totalAreaInAcres.coerceAtLeast(plot.areaInAcres + otherPlotsAcres), otherPlotsAcres)
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) "प्लॉट माहिती अपडेट केली." else "Plot updated successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update plot"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun addPlotToExistingFarm(
        farm: Farm,
        name: String,
        area: Double,
        unit: AreaUnit,
        notes: String
    ) {
        if (_actionLoading.value) return
        val uid = userPrefsRepo.resolveEffectiveUid()
        if (name.isBlank() || area <= 0.0) {
            _errorMessage.value = "Please enter a valid plot name and area."
            return
        }
        val existingPlotsAcres = _allPlotsFlow.value
            .filter { it.farmId == farm.id && !it.isArchived }
            .distinctBy { it.id }
            .sumOf { it.areaInAcres }

        _actionLoading.value = true
        viewModelScope.launch {
            try {
                val plot = Plot(
                    farmId = farm.id,
                    ownerId = uid,
                    name = name.trim(),
                    area = area,
                    unit = unit.name,
                    notes = notes.trim(),
                    isArchived = false
                )
                repository.createPlot(
                    userId = uid,
                    farmId = farm.id,
                    plot = plot,
                    farmTotalAreaInAcres = farm.totalAreaInAcres,
                    existingPlotsAreaInAcres = existingPlotsAcres
                )
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) "नवीन प्लॉट जोडला." else "Plot added successfully!"
            } catch (e: Exception) {
                Log.e("FarmCropViewModel", "Failed to add plot", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to add plot"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun updateCropDetails(
        crop: SessionCrop,
        updatedCropMode: CropMode? = null,
        additionalIntercrop: CropDraft? = null
    ) {
        if (_actionLoading.value) return
        val existingCrop = _allCropsFlow.value.firstOrNull { it.id == crop.id } ?: crop
        if (existingCrop.isCompletedOrLocked) {
            val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
            _errorMessage.value = if (isMarathi) {
                "हे पीक पूर्ण आणि लॉक आहे. संपादनासाठी आधी सत्र पुन्हा सुरू करा."
            } else {
                "This crop is Completed & Locked. Reopen the session first to edit it."
            }
            return
        }
        val uid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                repository.updateSessionCrop(uid, crop)
                if (updatedCropMode != null) {
                    val session = _allSessionsFlow.value.firstOrNull { it.id == crop.sessionId }
                        ?: _sessionsFlow.value.firstOrNull { it.id == crop.sessionId }
                    if (session != null && session.cropMode != updatedCropMode.name) {
                        repository.updateSession(uid, session.copy(cropMode = updatedCropMode.name))
                    }
                }
                if (updatedCropMode == CropMode.INTERCROP && additionalIntercrop != null && additionalIntercrop.areaDouble > 0.0) {
                    val intercropHarvest = additionalIntercrop.sowingDateMillis +
                        (additionalIntercrop.expectedDurationDays.coerceAtLeast(1).toLong() * MILLIS_PER_DAY)
                    repository.addSessionCrop(
                        userId = uid,
                        crop = SessionCrop(
                            ownerId = uid,
                            sessionId = crop.sessionId,
                            farmId = crop.farmId,
                            plotId = crop.plotId,
                            cropId = additionalIntercrop.cropId,
                            cropName = additionalIntercrop.cropName,
                            variety = additionalIntercrop.variety,
                            allocatedArea = additionalIntercrop.areaDouble,
                            unit = crop.unit,
                            sowingDateMillis = additionalIntercrop.sowingDateMillis,
                            expectedDurationDays = additionalIntercrop.expectedDurationDays.coerceAtLeast(1),
                            expectedHarvestDateMillis = intercropHarvest,
                            status = CropStatus.PLANNED.name
                        )
                    )
                }
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) "पीक माहिती अपडेट केली." else "Crop updated successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to update crop"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun endAndLockCropSession(crop: SessionCrop) {
        if (_actionLoading.value || crop.id.isBlank()) return
        val uid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                repository.setCropSessionLocked(uid, crop.id, locked = true)
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) {
                    "'${crop.cropName}' पूर्ण आणि लॉक झाले."
                } else {
                    "'${crop.cropName}' marked Completed & Locked."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to lock crop session"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun reopenCropSession(crop: SessionCrop) {
        if (_actionLoading.value || crop.id.isBlank()) return
        val uid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                repository.setCropSessionLocked(uid, crop.id, locked = false)
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) {
                    "'${crop.cropName}' सत्र पुन्हा सुरू केले."
                } else {
                    "'${crop.cropName}' session reopened for editing."
                }
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to reopen crop session"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun archiveCrop(cropId: String) {
        val uid = userPrefsRepo.resolveEffectiveUid()
        _actionLoading.value = true
        viewModelScope.launch {
            try {
                repository.archiveSessionCrop(uid, cropId)
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) "पीक हटवले." else "Crop removed successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to remove crop"
            } finally {
                _actionLoading.value = false
            }
        }
    }

    fun createSessionForExistingFarm(
        farm: Farm,
        plot: Plot?,
        sessionName: String,
        season: SessionSeason,
        crop: StandardCrop,
        variety: String,
        allocatedArea: Double,
        sowingDateMillis: Long,
        maturityDays: Int,
        cropMode: CropMode = CropMode.SINGLE,
        intercropRatio: String? = null,
        companionCrops: List<CropDraft> = emptyList()
    ) {
        if (_actionLoading.value) return
        val uid = userPrefsRepo.resolveEffectiveUid()
        if (sessionName.isBlank() || allocatedArea <= 0.0) {
            _errorMessage.value = "Please enter a valid session name and allocated area."
            return
        }
        val safeDays = maturityDays.coerceAtLeast(1)
        val harvestMillis = sowingDateMillis + (safeDays.toLong() * MILLIS_PER_DAY)
        val maxAcres = plot?.areaInAcres ?: farm.totalAreaInAcres
        val effectiveUnit = plot?.unit ?: farm.areaUnit

        _actionLoading.value = true
        viewModelScope.launch {
            try {
                val session = FarmSession(
                    ownerId = uid,
                    farmId = farm.id,
                    plotId = plot?.id,
                    sessionName = sessionName.trim(),
                    season = season.name,
                    sowingDateMillis = sowingDateMillis,
                    cropMode = cropMode.name,
                    status = SessionStatus.PLANNING.name,
                    intercropRatio = if (cropMode == CropMode.INTERCROP) intercropRatio else null,
                    isArchived = false
                )
                val primaryCrop = SessionCrop(
                    ownerId = uid,
                    farmId = farm.id,
                    plotId = plot?.id,
                    cropId = crop.id,
                    cropName = crop.nameEn,
                    variety = variety.trim(),
                    allocatedArea = allocatedArea,
                    unit = effectiveUnit,
                    sowingDateMillis = sowingDateMillis,
                    expectedDurationDays = safeDays,
                    expectedHarvestDateMillis = harvestMillis,
                    status = CropStatus.PLANNED.name
                )
                val allCrops = if (cropMode == CropMode.INTERCROP && companionCrops.isNotEmpty()) {
                    listOf(primaryCrop) + companionCrops.filter { it.areaDouble > 0.0 }.map { comp ->
                        val compDays = comp.expectedDurationDays.coerceAtLeast(1)
                        SessionCrop(
                            ownerId = uid,
                            farmId = farm.id,
                            plotId = plot?.id,
                            cropId = comp.cropId,
                            cropName = comp.cropName,
                            variety = comp.variety.trim(),
                            allocatedArea = comp.areaDouble,
                            unit = effectiveUnit,
                            sowingDateMillis = sowingDateMillis,
                            expectedDurationDays = compDays,
                            expectedHarvestDateMillis = sowingDateMillis + (compDays.toLong() * MILLIS_PER_DAY),
                            status = CropStatus.PLANNED.name
                        )
                    }
                } else {
                    listOf(primaryCrop)
                }
                repository.createSessionWithCrops(
                    userId = uid,
                    session = session,
                    crops = allCrops,
                    maxApplicableAreaInAcres = maxAcres
                )
                val isMarathi = userPrefsRepo.userProfile.value.language == AppLanguage.MARATHI
                _successMessage.value = if (isMarathi) "नवीन पीक हंगाम जोडला." else "Crop session planned successfully!"
            } catch (e: Exception) {
                Log.e("FarmCropViewModel", "Failed to create session", e)
                _errorMessage.value = e.localizedMessage ?: "Failed to create crop session"
            } finally {
                _actionLoading.value = false
            }
        }
    }
}