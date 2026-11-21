package com.example.ui.irrigation

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.irrigation.IrrigationDurationUnit
import com.example.data.model.irrigation.IrrigationMethod
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.irrigation.WaterQuantityUnit
import com.example.data.model.irrigation.WaterSource
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreExpenseRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreIrrigationRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToLong
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class IrrigationUiState(
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val farms: List<Farm> = emptyList(),
    val plots: List<Plot> = emptyList(),
    val sessionCrops: List<SessionCrop> = emptyList(),
    val records: List<IrrigationRecord> = emptyList(),
    val editingRecordId: String? = null,
    val selectedFarmId: String? = null,
    val selectedPlotId: String? = null,
    val selectedCropId: String? = null,
    val formDateMillis: Long = LocalDate.now(ZoneId.systemDefault())
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli(),
    val formMethod: IrrigationMethod = IrrigationMethod.DRIP,
    val formWaterSource: WaterSource = WaterSource.WELL,
    val formDuration: String = "2.0",
    val formDurationUnit: IrrigationDurationUnit = IrrigationDurationUnit.HOURS,
    val formWaterQuantity: String = "",
    val formQuantityUnit: WaterQuantityUnit = WaterQuantityUnit.LITERS,
    val formIsQuantityMeasured: Boolean = false,
    val formPumpEquipment: String = "",
    val formCostAmount: String = "",
    val formCostPayer: String = "OWNER",
    val formCreateAssociatedExpense: Boolean = true,
    val formNotes: String = "",
    // Field-specific real-time validation error resource IDs
    @StringRes val farmErrorRes: Int? = null,
    @StringRes val durationErrorRes: Int? = null,
    @StringRes val waterQuantityErrorRes: Int? = null,
    @StringRes val costAmountErrorRes: Int? = null,
    val listFilterFarmId: String? = null,
    val listFilterPlotId: String? = null,
    val listFilterCropId: String? = null,
    @StringRes val userMessageRes: Int? = null,
    val userMessage: String? = null
) {
    val filteredRecords: List<IrrigationRecord>
        get() = records.filter { rec ->
            if (listFilterFarmId != null && rec.farmId != listFilterFarmId) return@filter false
            if (listFilterPlotId != null && rec.plotId != listFilterPlotId) return@filter false
            if (listFilterCropId != null && rec.cropId != listFilterCropId) return@filter false
            true
        }

    val totalDurationHours: Double
        get() = filteredRecords.sumOf { rec ->
            when (rec.durationUnitEnum) {
                IrrigationDurationUnit.HOURS -> rec.duration
                IrrigationDurationUnit.MINUTES -> rec.duration / 60.0
                IrrigationDurationUnit.DAYS -> rec.duration * 24.0
            }
        }

    val totalCostPaise: Long get() = filteredRecords.sumOf { it.costAmountPaise }
    val strings: AppStrings get() = getAppStrings(language)
}

class IrrigationViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val irrigationRepo = FirestoreIrrigationRepository.create(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val expenseRepo = FirestoreExpenseRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)

    private val _uiState = MutableStateFlow(IrrigationUiState())
    val uiState: StateFlow<IrrigationUiState> = _uiState.asStateFlow()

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
                if (userPrefsRepo.resolveAuthenticatedUid().isNotBlank()) {
                    loadData()
                }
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

    companion object {
        fun normalizeStartOfDay(
            timeMillis: Long? = null,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            val localDate = if (timeMillis != null) {
                Instant.ofEpochMilli(timeMillis).atZone(zoneId).toLocalDate()
            } else {
                LocalDate.now(zoneId)
            }
            return localDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
    }

    private var dataJob: Job? = null

    fun loadData() {
        val uid = userPrefsRepo.resolveAuthenticatedUid()
        if (uid.isBlank()) {
            dataJob?.cancel()
            _uiState.update { it.copy(isLoading = false) }
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        dataJob?.cancel()

        dataJob = viewModelScope.launch {
            combine(
                farmRepo.observeFarms(uid),
                farmRepo.observeAllSessionCrops(uid),
                irrigationRepo.observeIrrigationRecords(uid)
            ) { farms, crops, records ->
                val activeFarms = farms.filter { !it.isArchived }.ifEmpty { listOf(Farm(id = "default_farm", ownerId = uid, farmName = "Main Farm", totalArea = 5.0)) }
                val activeCrops = crops.filter { !it.isArchived }
                val currentFarmId = _uiState.value.selectedFarmId ?: activeFarms.firstOrNull()?.id

                _uiState.value.copy(
                    isLoading = false,
                    farms = activeFarms,
                    sessionCrops = activeCrops,
                    records = records,
                    selectedFarmId = currentFarmId
                )
            }.collect { updatedState ->
                _uiState.value = updatedState
                updatedState.selectedFarmId?.let { farmId ->
                    loadPlotsForFarm(uid, farmId)
                }
            }
        }
    }

    private var plotsJob: Job? = null
    private fun loadPlotsForFarm(uid: String, farmId: String) {
        plotsJob?.cancel()
        plotsJob = farmRepo.observePlots(uid, farmId)
            .onEach { plots ->
                _uiState.update { it.copy(plots = plots.filter { p -> !p.isArchived }) }
            }
            .launchIn(viewModelScope)
    }

    fun onSelectFarm(farmId: String?) {
        _uiState.update {
            it.copy(
                selectedFarmId = farmId,
                selectedPlotId = null,
                selectedCropId = null,
                plots = emptyList(),
                farmErrorRes = if (farmId.isNullOrBlank()) R.string.err_select_farm else null
            )
        }
        val uid = currentUid
        if (uid.isNotBlank() && !farmId.isNullOrBlank()) {
            loadPlotsForFarm(uid, farmId)
        }
    }

    fun onSelectPlot(plotId: String?) {
        _uiState.update { it.copy(selectedPlotId = plotId, selectedCropId = null) }
    }

    fun onSelectCrop(cropId: String?) {
        _uiState.update { it.copy(selectedCropId = cropId) }
    }

    fun onDateChange(dateMillis: Long) {
        _uiState.update { it.copy(formDateMillis = normalizeStartOfDay(dateMillis)) }
    }

    fun onMethodChange(method: IrrigationMethod) {
        _uiState.update { it.copy(formMethod = method) }
    }

    fun onWaterSourceChange(source: WaterSource) {
        _uiState.update { it.copy(formWaterSource = source) }
    }

    fun onDurationChange(duration: String) {
        val parsed = duration.toDoubleOrNull()
        val errRes = if (duration.isNotBlank() && (parsed == null || parsed <= 0.0)) {
            R.string.err_invalid_duration
        } else null
        _uiState.update { it.copy(formDuration = duration, durationErrorRes = errRes) }
    }

    fun onDurationUnitChange(unit: IrrigationDurationUnit) {
        _uiState.update { it.copy(formDurationUnit = unit) }
    }

    fun onWaterQuantityChange(quantity: String) {
        val parsed = quantity.toDoubleOrNull()
        val errRes = if (quantity.isNotBlank() && (parsed == null || parsed <= 0.0)) {
            R.string.err_invalid_water_qty
        } else null
        _uiState.update { it.copy(formWaterQuantity = quantity, waterQuantityErrorRes = errRes) }
    }

    fun onQuantityUnitChange(unit: WaterQuantityUnit) {
        _uiState.update { it.copy(formQuantityUnit = unit) }
    }

    fun onPumpEquipmentChange(pump: String) {
        _uiState.update { it.copy(formPumpEquipment = pump) }
    }

    fun onCostAmountChange(cost: String) {
        val parsed = cost.toDoubleOrNull()
        val errRes = if (cost.isNotBlank() && (parsed == null || parsed < 0.0)) {
            R.string.err_invalid_cost
        } else null
        _uiState.update { it.copy(formCostAmount = cost, costAmountErrorRes = errRes) }
    }

    fun onCostPayerChange(payer: String) {
        _uiState.update { it.copy(formCostPayer = payer) }
    }

    fun onCreateExpenseToggle(enabled: Boolean) {
        _uiState.update { it.copy(formCreateAssociatedExpense = enabled) }
    }

    fun onNotesChange(notes: String) {
        _uiState.update { it.copy(formNotes = notes) }
    }

    fun onIsQuantityMeasuredChange(measured: Boolean) {
        _uiState.update { it.copy(formIsQuantityMeasured = measured) }
    }

    fun onListFilterFarmChange(farmId: String?) {
        _uiState.update { it.copy(listFilterFarmId = farmId, listFilterPlotId = null, listFilterCropId = null) }
    }

    fun onListFilterPlotChange(plotId: String?) {
        _uiState.update { it.copy(listFilterPlotId = plotId) }
    }

    fun onListFilterCropChange(cropId: String?) {
        _uiState.update { it.copy(listFilterCropId = cropId) }
    }

    fun onSubmitIrrigationRecord(onSavedSuccess: () -> Unit = {}) {
        val state = _uiState.value
        val uid = currentUid
        if (uid.isBlank()) {
            _uiState.update { it.copy(userMessageRes = R.string.err_user_not_authenticated) }
            return
        }

        val farm = state.farms.firstOrNull { it.id == state.selectedFarmId }
            ?: state.farms.firstOrNull()
            ?: Farm(id = "default_farm", ownerId = uid, farmName = "Main Farm", totalArea = 5.0)
        val durationVal = state.formDuration.toDoubleOrNull()
        val waterQtyVal = if (state.formWaterQuantity.isBlank()) null else state.formWaterQuantity.toDoubleOrNull()
        val costVal = if (state.formCostAmount.isBlank()) 0.0 else state.formCostAmount.toDoubleOrNull()

        val farmErr: Int? = null
        val durationErr = if (durationVal == null || durationVal <= 0.0) R.string.err_invalid_duration else null
        val waterQtyErr = if (state.formWaterQuantity.isNotBlank() && (waterQtyVal == null || waterQtyVal <= 0.0)) R.string.err_invalid_water_qty else null
        val costErr = if (costVal == null || costVal < 0.0) R.string.err_invalid_cost else null

        if (farmErr != null || durationErr != null || waterQtyErr != null || costErr != null) {
            _uiState.update {
                it.copy(
                    farmErrorRes = farmErr,
                    durationErrorRes = durationErr,
                    waterQuantityErrorRes = waterQtyErr,
                    costAmountErrorRes = costErr
                )
            }
            return
        }

        val validFarm = farm
        val validDuration = durationVal!!
        val costPaise = ((costVal ?: 0.0) * 100).roundToLong()

        val plot = state.plots.firstOrNull { it.id == state.selectedPlotId }
        val crop = state.sessionCrops.firstOrNull { it.id == state.selectedCropId || it.cropId == state.selectedCropId }

        if (crop != null && crop.isCompletedOrLocked) {
            _uiState.update {
                it.copy(
                    userMessage = "Crop '${crop.cropName}' is Completed & Locked. Reopen the session from Crop Details before logging irrigation."
                )
            }
            return
        }

        val record = IrrigationRecord(
            ownerUid = uid,
            farmId = validFarm.id,
            farmName = validFarm.farmName,
            plotId = plot?.id,
            plotName = plot?.name,
            farmSessionId = crop?.sessionId,
            sessionName = null,
            cropId = crop?.id ?: crop?.cropId,
            cropName = crop?.cropName,
            irrigationDateMillis = normalizeStartOfDay(state.formDateMillis),
            method = state.formMethod.name,
            waterSource = state.formWaterSource.name,
            duration = validDuration,
            durationUnit = state.formDurationUnit.name,
            waterQuantity = waterQtyVal,
            quantityUnit = if (waterQtyVal != null) state.formQuantityUnit.name else null,
            isQuantityMeasured = state.formIsQuantityMeasured,
            pumpEquipment = state.formPumpEquipment,
            costAmountPaise = costPaise,
            costPayer = state.formCostPayer,
            notes = state.formNotes
        )

        _uiState.update { it.copy(isSubmitting = true) }

        viewModelScope.launch {
            if (!state.editingRecordId.isNullOrBlank()) {
                irrigationRepo.voidIrrigationRecord(uid, state.editingRecordId)
            }
            val result = irrigationRepo.addIrrigationRecord(
                record = record,
                createAssociatedExpense = state.formCreateAssociatedExpense && state.editingRecordId.isNullOrBlank(),
                expenseRepo = expenseRepo
            )

            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            editingRecordId = null,
                            formWaterQuantity = "",
                            formCostAmount = "",
                            formNotes = "",
                            farmErrorRes = null,
                            durationErrorRes = null,
                            waterQuantityErrorRes = null,
                            costAmountErrorRes = null,
                            userMessageRes = R.string.msg_irrigation_saved
                        )
                    }
                    onSavedSuccess()
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            userMessageRes = R.string.msg_irrigation_save_failed
                        )
                    }
                }
            )
        }
    }

    fun onVoidRecord(recordId: String) {
        val uid = currentUid
        if (uid.isBlank()) return

        viewModelScope.launch {
            val res = irrigationRepo.voidIrrigationRecord(uid, recordId)
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(userMessageRes = R.string.msg_irrigation_voided) }
                },
                onFailure = {
                    _uiState.update { it.copy(userMessageRes = R.string.msg_irrigation_save_failed) }
                }
            )
        }
    }

    fun onLinkRecordToCrop(recordId: String, cropId: String) {
        val uid = currentUid
        if (uid.isBlank()) return
        val crop = _uiState.value.sessionCrops.firstOrNull { it.id == cropId || it.cropId == cropId } ?: return

        viewModelScope.launch {
            val res = irrigationRepo.linkIrrigationRecordToSessionOrCrop(
                ownerUid = uid,
                recordId = recordId,
                farmSessionId = crop.sessionId,
                sessionName = null,
                cropId = crop.id.ifBlank { crop.cropId },
                cropName = crop.cropName,
                plotId = crop.plotId
            )
            res.fold(
                onSuccess = {
                    _uiState.update { it.copy(userMessageRes = R.string.msg_irrigation_linked) }
                },
                onFailure = {
                    _uiState.update { it.copy(userMessageRes = R.string.msg_irrigation_save_failed) }
                }
            )
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessageRes = null, userMessage = null) }
    }

    fun startEditRecord(record: IrrigationRecord) {
        _uiState.update {
            it.copy(
                editingRecordId = record.id,
                selectedFarmId = record.farmId,
                selectedPlotId = record.plotId,
                selectedCropId = record.cropId,
                formDateMillis = record.irrigationDateMillis,
                formMethod = record.methodEnum,
                formWaterSource = record.waterSourceEnum,
                formDuration = record.duration.toString(),
                formDurationUnit = record.durationUnitEnum,
                formWaterQuantity = record.waterQuantity?.toString() ?: "",
                formQuantityUnit = record.quantityUnitEnum ?: WaterQuantityUnit.LITERS,
                formIsQuantityMeasured = record.isQuantityMeasured,
                formPumpEquipment = record.pumpEquipment,
                formCostAmount = if (record.costAmountPaise > 0) (record.costAmountPaise / 100.0).toString() else "",
                formCostPayer = record.costPayer,
                formNotes = record.notes,
                farmErrorRes = null,
                durationErrorRes = null,
                waterQuantityErrorRes = null,
                costAmountErrorRes = null
            )
        }
    }

    fun cancelEditRecord() {
        _uiState.update {
            it.copy(
                editingRecordId = null,
                formDuration = "2.0",
                formWaterQuantity = "",
                formCostAmount = "",
                formNotes = ""
            )
        }
    }
}
