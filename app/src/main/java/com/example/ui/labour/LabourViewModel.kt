package com.example.ui.labour

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.batai.Partner
import com.example.data.model.farm.Farm
import com.example.data.model.farm.SessionCrop
import com.example.data.model.labour.AttendanceStatus
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.PayoutType
import com.example.data.model.labour.WageUnit
import com.example.data.model.labour.Worker
import com.example.data.model.labour.WorkerFinancialSummary
import com.example.data.model.labour.WorkerType
import com.example.domain.labour.LabourAccountingEngine
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreLabourRepository
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.getAppStrings
import com.google.firebase.auth.FirebaseAuth
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class LabourTab {
    WORKERS_LIST,
    ATTENDANCE,
    WAGES_ADVANCE,
    ADD_WORKER
}

data class WorkerFormState(
    val editingWorkerId: String? = null,
    val name: String = "",
    val phone: String = "",
    val workerType: WorkerType = WorkerType.DAILY,
    val dailyWageRateRupees: String = "350",
    val wageUnit: WageUnit = WageUnit.PER_DAY,
    val specialty: String = "",
    val addressOrVillage: String = "",
    val isBataiFamilyLabour: Boolean = false,
    val selectedPartnerId: String? = null,
    val notes: String = "",
    // Field-specific validation error resource IDs
    @StringRes val nameErrorRes: Int? = null,
    @StringRes val phoneErrorRes: Int? = null,
    @StringRes val wageRateErrorRes: Int? = null,
    @StringRes val successMessageRes: Int? = null
)

data class AttendanceFormState(
    val selectedWorkerId: String? = null,
    val dateMillis: Long = FirestoreLabourRepository.getStartOfDay(),
    val status: AttendanceStatus = AttendanceStatus.FULL_DAY,
    val selectedFarmId: String? = null,
    val selectedPlotId: String? = null,
    val selectedCropId: String? = null,
    val workDescription: String = "",
    val customWageRateRupees: String = "",
    val isBataiFamilyMember: Boolean = false,
    val selectedBataiPartnerId: String? = null,
    val selectedBataiAgreementId: String? = null,
    val isAddingNewFamilyMember: Boolean = false,
    val newFamilyMemberName: String = "",
    val newFamilyMemberPhone: String = "",
    val isUnpaidFamilyLabour: Boolean = false,
    val notes: String = "",
    @StringRes val workerErrorRes: Int? = null,
    @StringRes val rateErrorRes: Int? = null,
    val cropLockError: String? = null,
    @StringRes val successMessageRes: Int? = null
)

data class PayoutFormState(
    val selectedWorkerId: String? = null,
    val payoutType: PayoutType = PayoutType.ADVANCE,
    val amountRupees: String = "500",
    val selectedFarmId: String? = null,
    val payerType: String = "OWNER",
    val notes: String = "",
    val autoAddToExpenses: Boolean = true,
    @StringRes val workerErrorRes: Int? = null,
    @StringRes val amountErrorRes: Int? = null,
    @StringRes val successMessageRes: Int? = null
)

data class LabourUiState(
    val currentTab: LabourTab = LabourTab.WORKERS_LIST,
    val workers: List<Worker> = emptyList(),
    val workerSummaries: List<WorkerFinancialSummary> = emptyList(),
    val attendances: List<LabourAttendance> = emptyList(),
    val payouts: List<LabourPayout> = emptyList(),
    val farms: List<Farm> = emptyList(),
    val activeCrops: List<SessionCrop> = emptyList(),
    val partners: List<Partner> = emptyList(),
    val agreements: List<com.example.data.model.batai.BataiAgreement> = emptyList(),
    val workerForm: WorkerFormState = WorkerFormState(),
    val attendanceForm: AttendanceFormState = AttendanceFormState(),
    val payoutForm: PayoutFormState = PayoutFormState(),
    val selectedDateMillis: Long = FirestoreLabourRepository.getStartOfDay(),
    val searchQuery: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val strings: AppStrings = getAppStrings(AppLanguage.ENGLISH),
    val isLoading: Boolean = false,
    val totalTodayWageRupees: Double = 0.0,
    val todayPresentCount: Int = 0,
    val todayAbsentCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class LabourViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }
    private val labourRepo = FirestoreLabourRepository.create(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val bataiRepo = FirestoreBataiRepository.create(application)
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

    companion object {
        /**
         * Computes the start of day epoch millis using `java.time.LocalDate` and `ZoneId.systemDefault()`
         * to prevent timezone drift.
         */
        fun getStartOfDayMillis(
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

    private val _currentTab = MutableStateFlow(LabourTab.WORKERS_LIST)
    private val _workerForm = MutableStateFlow(WorkerFormState())
    private val _attendanceForm = MutableStateFlow(AttendanceFormState())
    private val _payoutForm = MutableStateFlow(PayoutFormState())
    private val _selectedDateMillis = MutableStateFlow(getStartOfDayMillis())
    private val _searchQuery = MutableStateFlow("")

    private val _workersFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) labourRepo.observeWorkers(uid) else flowOf(emptyList())
    }

    private val _attendancesFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) labourRepo.observeAttendances(uid) else flowOf(emptyList())
    }

    private val _payoutsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) labourRepo.observePayouts(uid) else flowOf(emptyList())
    }

    private val _farmsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) farmRepo.observeFarms(uid) else flowOf(emptyList())
    }

    private val _partnersFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) bataiRepo.observePartners(uid) else flowOf(emptyList())
    }

    private val _agreementsFlow = _uidFlow.flatMapLatest { uid ->
        if (uid.isNotBlank()) bataiRepo.observeAgreements(uid) else flowOf(emptyList())
    }

    private data class FormBundle(
        val tab: LabourTab,
        val wForm: WorkerFormState,
        val aForm: AttendanceFormState,
        val pForm: PayoutFormState,
        val dateMillis: Long,
        val search: String,
        val language: AppLanguage
    )

    private data class DataBundle(
        val workers: List<Worker>,
        val attendances: List<LabourAttendance>,
        val payouts: List<LabourPayout>,
        val farms: List<Farm>,
        val partners: List<Partner>,
        val agreements: List<com.example.data.model.batai.BataiAgreement>
    )

    private val _formBundle = combine(
        combine(_currentTab, _workerForm, _attendanceForm) { tab, w, a -> Triple(tab, w, a) },
        combine(_payoutForm, _selectedDateMillis, _searchQuery) { p, date, search -> Triple(p, date, search) },
        userPrefsRepo.userProfile
    ) { (tab, wForm, aForm), (pForm, dateMillis, search), profile ->
        FormBundle(tab, wForm, aForm, pForm, dateMillis, search, profile.language)
    }

    private val _dataBundle = combine(
        combine(_workersFlow, _attendancesFlow, _payoutsFlow) { w, a, p -> Triple(w, a, p) },
        combine(_farmsFlow, _partnersFlow, _agreementsFlow) { f, pt, ag -> Triple(f, pt, ag) }
    ) { (w, a, p), (f, pt, ag) ->
        DataBundle(w, a, p, f, pt, ag.filter { !it.isArchived })
    }

    val uiState: StateFlow<LabourUiState> = combine(_formBundle, _dataBundle) { forms, data ->
        val filteredWorkers = data.workers.filter {
            forms.search.isBlank() || it.name.contains(forms.search, ignoreCase = true) || it.phone.contains(forms.search)
        }

        val summaries = data.workers.map { worker ->
            val workerAttendances = data.attendances.filter { it.workerId == worker.id }
            val workerPayouts = data.payouts.filter { it.workerId == worker.id }

            val fullDays = workerAttendances.count { it.statusEnum == AttendanceStatus.FULL_DAY }
            val halfDays = workerAttendances.count { it.statusEnum == AttendanceStatus.HALF_DAY }
            val absentDays = workerAttendances.count { it.statusEnum == AttendanceStatus.ABSENT }
            val overtimeDays = workerAttendances.count { it.statusEnum == AttendanceStatus.OVERTIME }

            val totalEarnedPaise = workerAttendances.sumOf { it.earnedAmountPaise }
            val totalAdvancesPaise = workerPayouts.filter { it.typeEnum == PayoutType.ADVANCE }.sumOf { it.amountPaise }
            val totalSettlementsPaise = workerPayouts.filter { it.typeEnum == PayoutType.WAGE_SETTLEMENT }.sumOf { it.amountPaise }

            val remainingBalancePaise = totalEarnedPaise - (totalAdvancesPaise + totalSettlementsPaise)

            WorkerFinancialSummary(
                worker = worker,
                fullDays = fullDays,
                halfDays = halfDays,
                absentDays = absentDays,
                overtimeDays = overtimeDays,
                totalEarnedPaise = totalEarnedPaise,
                totalAdvancesPaise = totalAdvancesPaise,
                totalSettlementsPaise = totalSettlementsPaise,
                remainingBalancePaise = remainingBalancePaise
            )
        }

        val todayStart = getStartOfDayMillis()
        val todayAttendances = data.attendances.filter {
            getStartOfDayMillis(it.workDateMillis) == todayStart
        }
        val todayPresent = todayAttendances.count { it.statusEnum != AttendanceStatus.ABSENT }
        val todayAbsent = todayAttendances.count { it.statusEnum == AttendanceStatus.ABSENT }
        val todayTotalWagePaise = todayAttendances.sumOf { it.earnedAmountPaise }

        val updatedAttendanceForm = if (forms.aForm.selectedWorkerId == null && !forms.aForm.isAddingNewFamilyMember && data.workers.isNotEmpty()) {
            val candidateWorkers = if (forms.aForm.isBataiFamilyMember) {
                data.workers.filter { it.isBataiFamilyLabour || it.workerType == WorkerType.FAMILY_LABOUR.name }.ifEmpty { data.workers }
            } else {
                data.workers
            }
            val firstWorker = candidateWorkers.first()
            forms.aForm.copy(
                selectedWorkerId = firstWorker.id,
                customWageRateRupees = firstWorker.defaultWageRateRupees.toInt().toString(),
                selectedFarmId = forms.aForm.selectedFarmId ?: data.farms.firstOrNull()?.id,
                selectedBataiPartnerId = forms.aForm.selectedBataiPartnerId ?: firstWorker.bataiPartnerId ?: data.partners.firstOrNull()?.id,
                selectedBataiAgreementId = forms.aForm.selectedBataiAgreementId ?: data.agreements.firstOrNull()?.id
            )
        } else forms.aForm

        val updatedPayoutForm = if (forms.pForm.selectedWorkerId == null && data.workers.isNotEmpty()) {
            forms.pForm.copy(
                selectedWorkerId = data.workers.first().id,
                selectedFarmId = data.farms.firstOrNull()?.id
            )
        } else forms.pForm

        LabourUiState(
            currentTab = forms.tab,
            workers = filteredWorkers,
            workerSummaries = summaries,
            attendances = data.attendances,
            payouts = data.payouts,
            farms = data.farms,
            partners = data.partners,
            agreements = data.agreements,
            workerForm = forms.wForm,
            attendanceForm = updatedAttendanceForm,
            payoutForm = updatedPayoutForm,
            selectedDateMillis = forms.dateMillis,
            searchQuery = forms.search,
            language = forms.language,
            strings = getAppStrings(forms.language),
            isLoading = false,
            totalTodayWageRupees = todayTotalWagePaise / 100.0,
            todayPresentCount = todayPresent,
            todayAbsentCount = todayAbsent
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LabourUiState()
    )

    fun selectTab(tab: LabourTab) {
        _currentTab.value = tab
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    // --- Worker Form Actions (with real-time field validation) ---
    fun onWorkerNameChange(name: String) {
        val err = if (name.isNotBlank() && name.trim().isEmpty()) R.string.err_worker_name_required else null
        _workerForm.update { it.copy(name = name, nameErrorRes = err, successMessageRes = null) }
    }

    fun onWorkerPhoneChange(phone: String) {
        val filtered = phone.filter { it.isDigit() }.take(10)
        val err = if (filtered.isNotEmpty() && filtered.length != 10) R.string.err_worker_phone_invalid else null
        _workerForm.update { it.copy(phone = filtered, phoneErrorRes = err) }
    }

    fun onWorkerTypeChange(type: WorkerType) = _workerForm.update { it.copy(workerType = type, wageRateErrorRes = null) }

    fun onDailyWageRateChange(rate: String) {
        val parsed = rate.toDoubleOrNull()
        val err = if (rate.isNotBlank() && (parsed == null || parsed < 0.0)) R.string.err_worker_rate_invalid else null
        _workerForm.update { it.copy(dailyWageRateRupees = rate, wageRateErrorRes = err) }
    }

    fun onWageUnitChange(unit: WageUnit) = _workerForm.update { it.copy(wageUnit = unit) }
    fun onWorkerSpecialtyChange(specialty: String) = _workerForm.update { it.copy(specialty = specialty) }
    fun onWorkerAddressChange(address: String) = _workerForm.update { it.copy(addressOrVillage = address) }
    fun onBataiFamilyLabourToggle(enabled: Boolean) = _workerForm.update { it.copy(isBataiFamilyLabour = enabled) }
    fun onPartnerSelect(partnerId: String?) = _workerForm.update { it.copy(selectedPartnerId = partnerId) }

    fun startEditWorker(worker: Worker) {
        _workerForm.value = WorkerFormState(
            editingWorkerId = worker.id,
            name = worker.name,
            phone = worker.phone,
            workerType = worker.typeEnum,
            dailyWageRateRupees = worker.defaultWageRateRupees.toInt().toString(),
            wageUnit = worker.wageUnitEnum,
            specialty = worker.specialty,
            addressOrVillage = worker.addressOrVillage,
            isBataiFamilyLabour = worker.isBataiFamilyLabour,
            selectedPartnerId = worker.bataiPartnerId,
            notes = worker.notes
        )
        _currentTab.value = LabourTab.ADD_WORKER
    }

    fun saveWorker() {
        val form = _workerForm.value
        val uid = currentUid
        if (uid.isBlank()) return

        val nameErr = if (form.name.trim().isEmpty()) R.string.err_worker_name_required else null
        val phoneErr = if (form.phone.isNotBlank() && form.phone.length != 10) R.string.err_worker_phone_invalid else null
        val requiresWageRate = form.workerType != WorkerType.FAMILY_LABOUR || form.isBataiFamilyLabour
        val rateVal = if (requiresWageRate) form.dailyWageRateRupees.toDoubleOrNull() else 0.0
        val rateErr = if (requiresWageRate && (rateVal == null || rateVal <= 0.0)) {
            R.string.err_worker_rate_invalid
        } else null

        if (nameErr != null || phoneErr != null || rateErr != null) {
            _workerForm.update {
                it.copy(
                    nameErrorRes = nameErr,
                    phoneErrorRes = phoneErr,
                    wageRateErrorRes = rateErr
                )
            }
            return
        }

        val ratePaise = ((rateVal ?: 0.0) * 100).toLong()

        val worker = Worker(
            id = form.editingWorkerId ?: "",
            ownerUid = uid,
            name = form.name.trim(),
            phone = form.phone.trim(),
            workerType = form.workerType.name,
            defaultWageRatePaise = ratePaise,
            wageUnit = if (form.workerType == WorkerType.MONTHLY) WageUnit.PER_MONTH.name else WageUnit.PER_DAY.name,
            specialty = form.specialty.trim(),
            addressOrVillage = form.addressOrVillage.trim(),
            isBataiFamilyLabour = form.isBataiFamilyLabour,
            bataiPartnerId = form.selectedPartnerId,
            notes = form.notes.trim(),
            status = "ACTIVE"
        )

        viewModelScope.launch {
            try {
                if (form.editingWorkerId.isNullOrBlank()) {
                    labourRepo.addWorker(uid, worker)
                } else {
                    labourRepo.updateWorker(uid, worker)
                }
                _workerForm.value = WorkerFormState(
                    successMessageRes = R.string.msg_worker_saved
                )
                _currentTab.value = LabourTab.WORKERS_LIST
            } catch (_: Exception) {}
        }
    }

    fun archiveWorker(workerId: String) {
        val uid = currentUid
        if (uid.isBlank()) return
        viewModelScope.launch {
            labourRepo.archiveWorker(uid, workerId)
        }
    }

    // --- Attendance Form Actions ---
    fun onAttendanceBataiFamilyToggle(enabled: Boolean) {
        val state = uiState.value
        val familyWorkers = state.workers.filter { it.isBataiFamilyLabour || it.workerType == WorkerType.FAMILY_LABOUR.name }
        val defaultWorker = if (enabled) familyWorkers.firstOrNull() else state.workers.firstOrNull()
        val defaultPartnerId = defaultWorker?.bataiPartnerId ?: state.partners.firstOrNull()?.id
        val defaultAgreementId = state.agreements.firstOrNull { it.partnerId == defaultPartnerId }?.id
            ?: state.agreements.firstOrNull()?.id

        _attendanceForm.update {
            it.copy(
                isBataiFamilyMember = enabled,
                selectedWorkerId = defaultWorker?.id ?: it.selectedWorkerId,
                isAddingNewFamilyMember = enabled && familyWorkers.isEmpty(),
                selectedBataiPartnerId = defaultPartnerId,
                selectedBataiAgreementId = defaultAgreementId,
                isUnpaidFamilyLabour = false,
                customWageRateRupees = if (defaultWorker != null && defaultWorker.defaultWageRatePaise > 0) {
                    defaultWorker.defaultWageRateRupees.toInt().toString()
                } else it.customWageRateRupees.ifBlank { "350" },
                workerErrorRes = null
            )
        }
    }

    fun onAttendanceBataiPartnerSelect(partnerId: String?) {
        val matchingAgreementId = uiState.value.agreements.firstOrNull { it.partnerId == partnerId }?.id
            ?: _attendanceForm.value.selectedBataiAgreementId
        _attendanceForm.update {
            it.copy(
                selectedBataiPartnerId = partnerId,
                selectedBataiAgreementId = matchingAgreementId
            )
        }
    }

    fun onAttendanceBataiAgreementSelect(agreementId: String?) {
        val agreement = uiState.value.agreements.firstOrNull { it.id == agreementId }
        _attendanceForm.update {
            it.copy(
                selectedBataiAgreementId = agreementId,
                selectedBataiPartnerId = agreement?.partnerId ?: it.selectedBataiPartnerId
            )
        }
    }

    fun onToggleAddNewFamilyMember(adding: Boolean) {
        _attendanceForm.update {
            it.copy(
                isAddingNewFamilyMember = adding,
                workerErrorRes = null
            )
        }
    }

    fun onNewFamilyMemberNameChange(name: String) {
        _attendanceForm.update { it.copy(newFamilyMemberName = name, workerErrorRes = null) }
    }

    fun onNewFamilyMemberPhoneChange(phone: String) {
        val filtered = phone.filter { it.isDigit() }.take(10)
        _attendanceForm.update { it.copy(newFamilyMemberPhone = filtered) }
    }

    fun onAttendanceWorkerSelect(workerId: String) {
        val worker = uiState.value.workers.find { it.id == workerId }
        val dailyRatePaise = worker?.let { LabourAccountingEngine.dailyRatePaise(it, _attendanceForm.value.dateMillis) }
        val rateStr = dailyRatePaise?.takeIf { it > 0L }?.let { String.format(java.util.Locale.US, "%.0f", it / 100.0) } ?: "350"
        val isBataiMember = _attendanceForm.value.isBataiFamilyMember || worker?.isBataiFamilyLabour == true
        val partnerId = worker?.bataiPartnerId ?: _attendanceForm.value.selectedBataiPartnerId ?: uiState.value.partners.firstOrNull()?.id
        val agreementId = uiState.value.agreements.firstOrNull { it.partnerId == partnerId }?.id
            ?: _attendanceForm.value.selectedBataiAgreementId
            ?: uiState.value.agreements.firstOrNull()?.id
        _attendanceForm.update {
            it.copy(
                selectedWorkerId = workerId,
                isAddingNewFamilyMember = false,
                customWageRateRupees = rateStr,
                workDescription = worker?.specialty?.takeIf { s -> s.isNotBlank() } ?: it.workDescription,
                isBataiFamilyMember = isBataiMember,
                selectedBataiPartnerId = partnerId,
                selectedBataiAgreementId = agreementId,
                isUnpaidFamilyLabour = worker?.workerType == WorkerType.FAMILY_LABOUR.name && !isBataiMember,
                workerErrorRes = null
            )
        }
    }

    fun onUnpaidFamilyLabourChange(isUnpaid: Boolean) {
        _attendanceForm.update { it.copy(isUnpaidFamilyLabour = isUnpaid, rateErrorRes = null) }
    }

    fun onAttendanceDateSelect(dateMillis: Long) {
        val normalized = getStartOfDayMillis(dateMillis)
        _attendanceForm.update { it.copy(dateMillis = normalized) }
        _selectedDateMillis.value = normalized
    }

    fun onAttendanceStatusSelect(status: AttendanceStatus) {
        _attendanceForm.update { it.copy(status = status) }
    }

    fun onAttendanceFarmSelect(farmId: String?) {
        _attendanceForm.update { it.copy(selectedFarmId = farmId, selectedPlotId = null, selectedCropId = null) }
    }

    fun onAttendanceWorkDescriptionChange(desc: String) {
        _attendanceForm.update { it.copy(workDescription = desc) }
    }

    fun onAttendanceCustomRateChange(rate: String) {
        val parsed = rate.toDoubleOrNull()
        val err = if (rate.isNotBlank() && (parsed == null || parsed < 0.0)) R.string.err_worker_rate_invalid else null
        _attendanceForm.update { it.copy(customWageRateRupees = rate, rateErrorRes = err) }
    }

    fun saveAttendance() {
        val uid = currentUid
        if (uid.isBlank()) return

        val form = _attendanceForm.value
        val existingWorker = if (!form.isAddingNewFamilyMember) {
            uiState.value.workers.find { it.id == form.selectedWorkerId }
        } else null
        val rateParsed = if (form.customWageRateRupees.isBlank()) existingWorker?.defaultWageRateRupees else form.customWageRateRupees.toDoubleOrNull()

        val workerErr = when {
            form.isBataiFamilyMember && form.isAddingNewFamilyMember && form.newFamilyMemberName.trim().isEmpty() -> R.string.err_worker_name_required
            !form.isAddingNewFamilyMember && existingWorker == null -> R.string.err_select_worker
            else -> null
        }
        val rateErr = if (!form.isUnpaidFamilyLabour && (rateParsed == null || rateParsed <= 0.0)) {
            R.string.err_worker_rate_invalid
        } else null

        if (workerErr != null || rateErr != null) {
            _attendanceForm.update {
                it.copy(workerErrorRes = workerErr, rateErrorRes = rateErr)
            }
            return
        }

        val farm = uiState.value.farms.find { it.id == form.selectedFarmId } ?: uiState.value.farms.firstOrNull()
        val appliedRatePaise = ((rateParsed ?: existingWorker?.defaultWageRateRupees ?: 350.0) * 100).toLong()
        val multiplier = form.status.multiplier
        val earnedAmountPaise = if (form.isUnpaidFamilyLabour || form.status == AttendanceStatus.ABSENT) {
            0L
        } else {
            (appliedRatePaise * multiplier).toLong()
        }

        val partner = uiState.value.partners.firstOrNull { it.id == form.selectedBataiPartnerId }
            ?: uiState.value.agreements.firstOrNull { it.id == form.selectedBataiAgreementId }?.let { ag ->
                Partner(id = ag.partnerId, name = ag.partnerName)
            }
        val agreement = uiState.value.agreements.firstOrNull { it.id == form.selectedBataiAgreementId }
            ?: uiState.value.agreements.firstOrNull { it.partnerId == partner?.id && it.farmId == farm?.id }
            ?: uiState.value.agreements.firstOrNull { it.partnerId == partner?.id }

        val selectedCrop = uiState.value.activeCrops.firstOrNull { it.id == form.selectedCropId || it.cropId == form.selectedCropId }
        if (selectedCrop != null && selectedCrop.isCompletedOrLocked) {
            _attendanceForm.update {
                it.copy(
                    cropLockError = "Crop '${selectedCrop.cropName}' is Completed & Locked. Reopen the session from Crop Details before logging labour."
                )
            }
            return
        }
        val selectedFarm = farm ?: uiState.value.farms.firstOrNull { it.id == selectedCrop?.farmId }

        viewModelScope.launch {
            try {
                val validWorker: Worker = if (form.isBataiFamilyMember && form.isAddingNewFamilyMember) {
                    val newWorker = Worker(
                        ownerUid = uid,
                        name = form.newFamilyMemberName.trim(),
                        phone = form.newFamilyMemberPhone.trim(),
                        workerType = WorkerType.FAMILY_LABOUR.name,
                        defaultWageRatePaise = appliedRatePaise,
                        wageUnit = WageUnit.PER_DAY.name,
                        specialty = form.workDescription.trim(),
                        isBataiFamilyLabour = true,
                        bataiPartnerId = partner?.id,
                        status = "ACTIVE"
                    )
                    val savedId = labourRepo.addWorker(uid, newWorker)
                    newWorker.copy(id = savedId)
                } else {
                    val w = existingWorker!!
                    if (form.isBataiFamilyMember && (!w.isBataiFamilyLabour || w.bataiPartnerId != partner?.id)) {
                        val updatedW = w.copy(
                            isBataiFamilyLabour = true,
                            bataiPartnerId = partner?.id ?: w.bataiPartnerId
                        )
                        try {
                            labourRepo.updateWorker(uid, updatedW)
                        } catch (_: Exception) {}
                        updatedW
                    } else w
                }

                val partnerFamilyWork = (form.isBataiFamilyMember || validWorker.isBataiFamilyLabour) && !form.isUnpaidFamilyLabour

                val attendance = LabourAttendance(
                    ownerUid = uid,
                    farmId = selectedFarm?.id ?: "",
                    farmName = selectedFarm?.farmName ?: "",
                    plotId = form.selectedPlotId ?: selectedCrop?.plotId,
                    plotName = null,
                    farmSessionId = selectedCrop?.sessionId,
                    cropId = selectedCrop?.cropId,
                    cropName = selectedCrop?.cropName,
                    workerId = validWorker.id,
                    workerName = validWorker.name,
                    workerType = if (partnerFamilyWork) WorkerType.FAMILY_LABOUR.name else validWorker.workerType,
                    workDateMillis = getStartOfDayMillis(form.dateMillis),
                    workDescription = form.workDescription.trim().ifBlank { "Manual Farm Labour" },
                    status = form.status.name,
                    workQuantity = multiplier,
                    appliedWageRatePaise = appliedRatePaise,
                    earnedAmountPaise = earnedAmountPaise,
                    payerType = when {
                        form.isUnpaidFamilyLabour -> "UNPAID_FAMILY"
                        partnerFamilyWork -> "PARTNER_FAMILY"
                        else -> "OWNER"
                    },
                    isFamilyLabour = partnerFamilyWork || validWorker.workerType == WorkerType.FAMILY_LABOUR.name,
                    isPartnerFamilyLabour = partnerFamilyWork,
                    isBataiFamilyMember = partnerFamilyWork,
                    bataiPartnerId = if (partnerFamilyWork) (partner?.id ?: validWorker.bataiPartnerId) else null,
                    bataiPartnerName = if (partnerFamilyWork) (partner?.name ?: agreement?.partnerName) else null,
                    bataiAgreementId = if (partnerFamilyWork) agreement?.id else null,
                    isUnpaidFamilyLabour = form.isUnpaidFamilyLabour,
                    notes = form.notes.trim()
                )

                labourRepo.recordAttendance(uid, attendance)
                _attendanceForm.update {
                    it.copy(
                        selectedWorkerId = validWorker.id,
                        isAddingNewFamilyMember = false,
                        newFamilyMemberName = "",
                        newFamilyMemberPhone = "",
                        successMessageRes = R.string.msg_attendance_saved,
                        workerErrorRes = null,
                        rateErrorRes = null,
                        cropLockError = null
                    )
                }
            } catch (_: Exception) {}
        }
    }

    fun quickMarkAttendance(worker: Worker, status: AttendanceStatus, dateMillis: Long = _selectedDateMillis.value) {
        val uid = currentUid
        if (uid.isBlank()) return

        val appliedRatePaise = LabourAccountingEngine.dailyRatePaise(worker, dateMillis)
        val isUnpaidFamily = worker.workerType == WorkerType.FAMILY_LABOUR.name && !worker.isBataiFamilyLabour
        val partnerFamilyWork = worker.isBataiFamilyLabour && !isUnpaidFamily
        val earnedAmountPaise = if (isUnpaidFamily || status == AttendanceStatus.ABSENT) {
            0L
        } else {
            (appliedRatePaise * status.multiplier).toLong()
        }

        viewModelScope.launch {
            val attendance = LabourAttendance(
                ownerUid = uid,
                farmId = uiState.value.farms.firstOrNull()?.id ?: "",
                farmName = uiState.value.farms.firstOrNull()?.farmName ?: "",
                workerId = worker.id,
                workerName = worker.name,
                workerType = worker.workerType,
                workDateMillis = getStartOfDayMillis(dateMillis),
                workDescription = worker.specialty,
                status = status.name,
                workQuantity = status.multiplier,
                appliedWageRatePaise = appliedRatePaise,
                earnedAmountPaise = earnedAmountPaise,
                isUnpaidFamilyLabour = isUnpaidFamily,
                isFamilyLabour = worker.workerType == WorkerType.FAMILY_LABOUR.name,
                isPartnerFamilyLabour = partnerFamilyWork,
                payerType = when {
                    isUnpaidFamily -> "UNPAID_FAMILY"
                    partnerFamilyWork -> "PARTNER_FAMILY"
                    else -> "OWNER"
                }
            )
            labourRepo.recordAttendance(uid, attendance)
        }
    }

    // --- Payout Form Actions ---
    fun onPayoutWorkerSelect(workerId: String) {
        _payoutForm.update { it.copy(selectedWorkerId = workerId, workerErrorRes = null) }
    }

    fun onPayoutTypeSelect(type: PayoutType) {
        _payoutForm.update { it.copy(payoutType = type) }
    }

    fun onPayoutAmountChange(amount: String) {
        val parsed = amount.toDoubleOrNull()
        val err = if (amount.isNotBlank() && (parsed == null || parsed <= 0.0)) R.string.err_payout_amount_invalid else null
        _payoutForm.update { it.copy(amountRupees = amount, amountErrorRes = err) }
    }

    fun onPayoutNotesChange(notes: String) {
        _payoutForm.update { it.copy(notes = notes) }
    }

    fun onPayoutAutoExpenseToggle(enable: Boolean) {
        _payoutForm.update { it.copy(autoAddToExpenses = enable) }
    }

    fun prepareQuickPayout(workerId: String, isSettlement: Boolean) {
        val summary = uiState.value.workerSummaries.find { it.worker.id == workerId }
        val amount = if (isSettlement && summary != null && summary.remainingBalancePaise > 0) {
            summary.remainingBalanceRupees.toInt().toString()
        } else {
            "500"
        }

        _payoutForm.value = PayoutFormState(
            selectedWorkerId = workerId,
            payoutType = if (isSettlement) PayoutType.WAGE_SETTLEMENT else PayoutType.ADVANCE,
            amountRupees = amount
        )
        _currentTab.value = LabourTab.WAGES_ADVANCE
    }

    fun savePayout() {
        val uid = currentUid
        if (uid.isBlank()) return

        val form = _payoutForm.value
        val worker = uiState.value.workers.find { it.id == form.selectedWorkerId }
        val amtRupees = form.amountRupees.toDoubleOrNull()

        val workerErr = if (worker == null) R.string.err_select_worker else null
        val amountErr = if (amtRupees == null || amtRupees <= 0.0) R.string.err_payout_amount_invalid else null

        if (workerErr != null || amountErr != null) {
            _payoutForm.update {
                it.copy(workerErrorRes = workerErr, amountErrorRes = amountErr)
            }
            return
        }

        val validWorker = worker!!
        val amtPaise = (amtRupees!! * 100).toLong()
        val farm = uiState.value.farms.find { it.id == form.selectedFarmId } ?: uiState.value.farms.firstOrNull()

        viewModelScope.launch {
            try {
                val payout = LabourPayout(
                    ownerUid = uid,
                    workerId = validWorker.id,
                    workerName = validWorker.name,
                    farmId = farm?.id,
                    payoutType = form.payoutType.name,
                    amountPaise = amtPaise,
                    payoutDateMillis = getStartOfDayMillis(),
                    payerType = form.payerType,
                    isFamilyLabour = validWorker.workerType == WorkerType.FAMILY_LABOUR.name,
                    isPartnerFamilyLabour = validWorker.isBataiFamilyLabour,
                    notes = form.notes.trim()
                )

                labourRepo.recordPayout(
                    ownerUid = uid,
                    payout = payout,
                    autoCreateExpense = form.autoAddToExpenses,
                    farmId = farm?.id,
                    farmName = farm?.farmName
                )

                _payoutForm.update {
                    it.copy(
                        successMessageRes = R.string.msg_payout_saved,
                        workerErrorRes = null,
                        amountErrorRes = null
                    )
                }
            } catch (_: Exception) {}
        }
    }

    fun deleteAttendance(id: String) {
        val uid = currentUid
        if (uid.isBlank()) return
        viewModelScope.launch {
            labourRepo.deleteAttendance(uid, id)
        }
    }

    fun deletePayout(id: String) {
        val uid = currentUid
        if (uid.isBlank()) return
        viewModelScope.launch {
            labourRepo.deletePayout(uid, id)
        }
    }
}
