package com.example.ui.harvest

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ProfitSharingMethod
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.farm.StandardCropCatalog
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.example.data.model.harvest.SalePaymentStatus
import com.example.data.repository.FirestoreBataiRepository
import com.example.data.repository.FirestoreFarmRepository
import com.example.data.repository.FirestoreHarvestSaleRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HarvestFormState(
    val id: String = "",
    val selectedFarmId: String = "",
    val selectedPlotId: String? = null,
    val selectedSessionId: String? = null,
    val selectedCropId: String = "",
    val quantity: String = "",
    val unit: ProduceUnit = ProduceUnit.QUINTAL,
    val qualityGrade: String = "",
    val notes: String = "",
    val harvestDateMillis: Long = System.currentTimeMillis()
)

data class BuyerFormState(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = ""
)

data class SaleFormState(
    val id: String = "",
    val selectedBuyerId: String = "",
    val selectedLotId: String = "",
    val quantitySold: String = "",
    val unit: ProduceUnit = ProduceUnit.QUINTAL,
    val pricePerUnitRupees: String = "",
    val paymentStatus: SalePaymentStatus = SalePaymentStatus.PAID,
    val amountReceivedRupees: String = "",
    val cashReceivedBy: String? = null,
    val paymentMethodNotes: String = "",
    val saleDateMillis: Long = System.currentTimeMillis()
)

data class HarvestSaleUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val farms: List<Farm> = emptyList(),
    val plots: List<Plot> = emptyList(),
    val sessions: List<FarmSession> = emptyList(),
    val crops: List<SessionCrop> = emptyList(),
    val harvests: List<Harvest> = emptyList(),
    val harvestLots: List<HarvestLot> = emptyList(),
    val buyers: List<Buyer> = emptyList(),
    val sales: List<Sale> = emptyList(),
    val bataiAgreements: List<BataiAgreement> = emptyList(),
    val harvestForm: HarvestFormState = HarvestFormState(),
    val buyerForm: BuyerFormState = BuyerFormState(),
    val saleForm: SaleFormState = SaleFormState(),
    val totalHarvestedQuantityQuintals: Double = 0.0,
    val totalAvailableStockQuintals: Double = 0.0,
    val totalSalesIncomeRupees: Double = 0.0,
    val totalPendingBalanceRupees: Double = 0.0
)

private data class FormsData(
    val isLoading: Boolean,
    val errorMessage: String?,
    val successMessage: String?,
    val harvestForm: HarvestFormState,
    val buyerForm: BuyerFormState,
    val saleForm: SaleFormState
)

private data class RepoData(
    val farms: List<Farm>,
    val crops: List<SessionCrop>,
    val harvests: List<Harvest>,
    val lots: List<HarvestLot>,
    val buyers: List<Buyer>,
    val sales: List<Sale>,
    val bataiAgreements: List<BataiAgreement>
)

private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)

@OptIn(ExperimentalCoroutinesApi::class)
class HarvestSaleViewModel(application: Application) : AndroidViewModel(application) {

    init {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
    }

    private val harvestSaleRepo = FirestoreHarvestSaleRepository.create(application)
    private val farmRepo = FirestoreFarmRepository.create(application)
    private val bataiRepo = FirestoreBataiRepository.create(application)
    private val userPrefsRepo = UserPreferencesRepository(application)
    private val auth by lazy {
        com.example.SmartKrushiApp.ensureFirebaseInitialized(application)
        FirebaseAuth.getInstance()
    }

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

    private val _isLoading = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _successMessage = MutableStateFlow<String?>(null)

    private val _harvestForm = MutableStateFlow(HarvestFormState())
    private val _buyerForm = MutableStateFlow(BuyerFormState())
    private val _saleForm = MutableStateFlow(SaleFormState())

    private val _formsData: Flow<FormsData> = combine(
        combine(_isLoading, _errorMessage, _successMessage) { isLoading, error, success ->
            Triple(isLoading, error, success)
        },
        combine(_harvestForm, _buyerForm, _saleForm) { harvest, buyer, sale ->
            Triple(harvest, buyer, sale)
        }
    ) { (isLoading, error, success), (harvestForm, buyerForm, saleForm) ->
        FormsData(isLoading, error, success, harvestForm, buyerForm, saleForm)
    }

    private val _repoData: Flow<RepoData> = _uidFlow.flatMapLatest { uid ->
        if (uid.isBlank()) {
            flowOf(RepoData(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()))
        } else {
            combine(
                farmRepo.observeFarms(uid),
                harvestSaleRepo.observeHarvests(uid),
                harvestSaleRepo.observeHarvestLots(uid),
                harvestSaleRepo.observeBuyers(uid),
                harvestSaleRepo.observeSales(uid)
            ) { farms, harvests, lots, buyers, sales ->
                Tuple5(farms, harvests, lots, buyers, sales)
            }.combine(
                combine(
                    farmRepo.observeAllSessionCrops(uid),
                    bataiRepo.observeAgreements(uid)
                ) { crops, agreements -> Pair(crops, agreements) }
            ) { (farms, harvests, lots, buyers, sales), (crops, bataiAgreements) ->
                RepoData(farms, crops, harvests, lots, buyers, sales, bataiAgreements)
            }
        }
    }

    val uiState: StateFlow<HarvestSaleUiState> = combine(_formsData, _repoData) { forms, repo ->
        val totalHarvested = repo.harvests.sumOf { ProduceUnit.convert(it.quantity, it.unitEnum, ProduceUnit.QUINTAL) }
        val totalAvailable = repo.lots.sumOf { ProduceUnit.convert(it.remainingAvailableQuantity, it.unitEnum, ProduceUnit.QUINTAL) }
        val totalSalesIncome = repo.sales.sumOf { it.totalAmountRupees }
        val totalPendingBalance = repo.sales.sumOf { it.balanceDueRupees }

        val effectiveFarms = repo.farms.ifEmpty {
            listOf(Farm(id = "default_farm", ownerId = currentUid, farmName = "Main Farm", totalArea = 5.0))
        }
        val defaultFarmId = effectiveFarms.first().id
        val effectiveCrops = if (repo.crops.isNotEmpty()) {
            repo.crops
        } else {
            StandardCropCatalog.crops.map { std ->
                SessionCrop(
                    id = std.id,
                    ownerId = currentUid,
                    farmId = forms.harvestForm.selectedFarmId.ifBlank { defaultFarmId },
                    cropId = std.id,
                    cropName = std.nameEn,
                    variety = std.defaultVariety,
                    allocatedArea = 2.0
                )
            }
        }
        val effectiveHarvestForm = if (forms.harvestForm.selectedFarmId.isBlank()) {
            forms.harvestForm.copy(
                selectedFarmId = defaultFarmId,
                selectedCropId = effectiveCrops.firstOrNull()?.id ?: ""
            )
        } else forms.harvestForm

        HarvestSaleUiState(
            isLoading = forms.isLoading,
            errorMessage = forms.errorMessage,
            successMessage = forms.successMessage,
            farms = effectiveFarms,
            crops = effectiveCrops,
            harvests = repo.harvests,
            harvestLots = repo.lots,
            buyers = repo.buyers,
            sales = repo.sales,
            bataiAgreements = repo.bataiAgreements,
            harvestForm = effectiveHarvestForm,
            buyerForm = forms.buyerForm,
            saleForm = forms.saleForm,
            totalHarvestedQuantityQuintals = totalHarvested,
            totalAvailableStockQuintals = totalAvailable,
            totalSalesIncomeRupees = totalSalesIncome,
            totalPendingBalanceRupees = totalPendingBalance
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HarvestSaleUiState()
    )

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun onHarvestFarmSelected(farmId: String) {
        _harvestForm.value = _harvestForm.value.copy(
            selectedFarmId = farmId,
            selectedPlotId = null,
            selectedSessionId = null,
            selectedCropId = ""
        )
    }

    fun onHarvestCropSelected(cropId: String) {
        _harvestForm.value = _harvestForm.value.copy(selectedCropId = cropId)
    }

    fun onHarvestQuantityChange(value: String) {
        _harvestForm.value = _harvestForm.value.copy(quantity = value)
    }

    fun onHarvestUnitSelected(unit: ProduceUnit) {
        _harvestForm.value = _harvestForm.value.copy(unit = unit)
    }

    fun onHarvestQualityChange(value: String) {
        _harvestForm.value = _harvestForm.value.copy(qualityGrade = value)
    }

    fun onHarvestNotesChange(value: String) {
        _harvestForm.value = _harvestForm.value.copy(notes = value)
    }

    fun saveHarvest() {
        if (_isLoading.value) return
        val form = _harvestForm.value
        val qty = form.quantity.toDoubleOrNull() ?: 0.0

        val resolvedFarmId = form.selectedFarmId.ifBlank { uiState.value.farms.firstOrNull()?.id ?: "default_farm" }
        val resolvedCropId = form.selectedCropId.ifBlank { uiState.value.crops.firstOrNull()?.id ?: "soybean" }
        if (qty <= 0.0) {
            _errorMessage.value = "Please enter a valid harvest quantity greater than zero."
            return
        }

        val state = uiState.value
        val selectedFarm = state.farms.find { it.id == resolvedFarmId }
        val selectedCrop = state.crops.find { it.id == resolvedCropId || it.cropId == resolvedCropId }

        if (selectedCrop != null && selectedCrop.isCompletedOrLocked) {
            _errorMessage.value = "Crop '${selectedCrop.cropName}' is Completed & Locked. Reopen the session from Crop Details before recording harvests."
            return
        }

        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val harvest = Harvest(
                    ownerUid = currentUid,
                    farmId = resolvedFarmId,
                    farmName = selectedFarm?.farmName ?: "Farm",
                    plotId = form.selectedPlotId,
                    farmSessionId = form.selectedSessionId,
                    cropId = resolvedCropId,
                    cropName = selectedCrop?.cropName ?: "Crop",
                    cropVariety = selectedCrop?.variety,
                    harvestDateMillis = form.harvestDateMillis,
                    quantity = qty,
                    unit = form.unit.name,
                    qualityGrade = form.qualityGrade.ifBlank { null },
                    notes = form.notes
                )
                if (form.id.isNotBlank()) {
                    harvestSaleRepo.updateHarvest(currentUid, harvest.copy(id = form.id))
                    _successMessage.value = "Harvest updated successfully!"
                } else {
                    harvestSaleRepo.addHarvest(currentUid, harvest)
                    _successMessage.value = "Harvest recorded and added to Produce Stock!"
                }
                _harvestForm.value = HarvestFormState()
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to save harvest"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun onBuyerNameChange(value: String) {
        _buyerForm.value = _buyerForm.value.copy(name = value)
    }

    fun onBuyerPhoneChange(value: String) {
        _buyerForm.value = _buyerForm.value.copy(phone = value)
    }

    fun onBuyerAddressChange(value: String) {
        _buyerForm.value = _buyerForm.value.copy(address = value)
    }

    fun onBuyerNotesChange(value: String) {
        _buyerForm.value = _buyerForm.value.copy(notes = value)
    }

    fun saveBuyer() {
        if (_isLoading.value) return
        val form = _buyerForm.value
        if (form.name.isBlank()) {
            _errorMessage.value = "Please enter buyer / trader name."
            return
        }

        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val buyer = Buyer(
                    id = form.id,
                    ownerUid = currentUid,
                    name = form.name.trim(),
                    phone = form.phone.trim(),
                    address = form.address.trim(),
                    notes = form.notes.trim()
                )
                harvestSaleRepo.saveBuyer(currentUid, buyer)
                _successMessage.value = "Buyer profile saved successfully!"
                _buyerForm.value = BuyerFormState()
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to save buyer profile"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun archiveBuyer(buyerId: String) {
        viewModelScope.launch {
            try {
                harvestSaleRepo.archiveBuyer(currentUid, buyerId)
                _successMessage.value = "Buyer archived successfully."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to archive buyer"
            }
        }
    }

    fun onSaleBuyerSelected(buyerId: String) {
        _saleForm.value = _saleForm.value.copy(selectedBuyerId = buyerId)
    }

    fun onSaleLotSelected(lotId: String) {
        val lot = uiState.value.harvestLots.find { it.id == lotId }
        _saleForm.value = _saleForm.value.copy(
            selectedLotId = lotId,
            unit = lot?.unitEnum ?: ProduceUnit.QUINTAL
        )
    }

    fun onSaleQuantityChange(value: String) {
        _saleForm.value = _saleForm.value.copy(quantitySold = value)
    }

    fun onSaleUnitPriceChange(value: String) {
        _saleForm.value = _saleForm.value.copy(pricePerUnitRupees = value)
    }

    fun onSalePaymentStatusSelected(status: SalePaymentStatus) {
        _saleForm.value = _saleForm.value.copy(paymentStatus = status)
    }

    fun onSaleAmountReceivedChange(value: String) {
        _saleForm.value = _saleForm.value.copy(amountReceivedRupees = value)
    }

    fun onSaleCashReceivedByChange(value: String?) {
        _saleForm.value = _saleForm.value.copy(cashReceivedBy = value)
    }

    fun onSalePaymentNotesChange(value: String) {
        _saleForm.value = _saleForm.value.copy(paymentMethodNotes = value)
    }

    fun recordSale() {
        if (_isLoading.value) return
        val form = _saleForm.value
        val qty = form.quantitySold.toDoubleOrNull() ?: 0.0
        val pricePerUnit = form.pricePerUnitRupees.toDoubleOrNull() ?: 0.0

        if (form.selectedLotId.isBlank()) {
            _errorMessage.value = "Please select a produce stock lot."
            return
        }
        if (qty <= 0.0) {
            _errorMessage.value = "Please enter valid quantity sold."
            return
        }
        if (pricePerUnit <= 0.0) {
            _errorMessage.value = "Please enter valid price per unit."
            return
        }

        val state = uiState.value
        val lot = state.harvestLots.find { it.id == form.selectedLotId }
        if (lot == null) {
            _errorMessage.value = "Selected harvest lot not found."
            return
        }

        val buyer = state.buyers.find { it.id == form.selectedBuyerId }

        val totalRupees = qty * pricePerUnit
        val totalPaise = (totalRupees * 100).toLong()
        val pricePerUnitPaise = (pricePerUnit * 100).toLong()

        val amountReceivedRupees = when (form.paymentStatus) {
            SalePaymentStatus.PAID -> totalRupees
            SalePaymentStatus.UNPAID -> 0.0
            SalePaymentStatus.PARTIAL -> form.amountReceivedRupees.toDoubleOrNull() ?: 0.0
        }
        val amountReceivedPaise = (amountReceivedRupees * 100).toLong().coerceIn(0L, totalPaise)
        val balanceDuePaise = totalPaise - amountReceivedPaise
        if (amountReceivedPaise > 0L && form.cashReceivedBy !in setOf("OWNER", "PARTNER")) {
            _errorMessage.value = "Choose whether the owner or partner received the sale payment."
            return
        }

        val agreement = state.bataiAgreements.find {
            it.farmId == lot.farmId && it.statusEnum == AgreementStatus.ACTIVE
        }

        var bataiOwnerShare = 0L
        var bataiPartnerShare = 0L
        var bataiAgreementId: String? = null

        if (agreement?.profitMethodEnum == ProfitSharingMethod.PERCENTAGE) {
            bataiAgreementId = agreement.id
            val ownerPct = agreement.ownerProfitPercentage / 100.0
            bataiOwnerShare = (totalPaise * ownerPct).toLong()
            bataiPartnerShare = totalPaise - bataiOwnerShare
        }

        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val sale = Sale(
                    ownerUid = currentUid,
                    buyerId = buyer?.id,
                    buyerName = buyer?.name ?: "Direct Sale",
                    saleDateMillis = form.saleDateMillis,
                    farmId = lot.farmId,
                    farmName = lot.farmName,
                    plotId = lot.plotId,
                    plotName = lot.plotName,
                    farmSessionId = lot.farmSessionId,
                    sessionName = lot.sessionName,
                    cropId = lot.cropId,
                    cropName = lot.cropName,
                    lotId = lot.id,
                    quantitySold = qty,
                    unit = form.unit.name,
                    pricePerUnitPaise = pricePerUnitPaise,
                    totalAmountPaise = totalPaise,
                    paymentStatus = form.paymentStatus.name,
                    amountReceivedPaise = amountReceivedPaise,
                    cashReceivedBy = form.cashReceivedBy,
                    balanceDuePaise = balanceDuePaise,
                    paymentMethodNotes = form.paymentMethodNotes,
                    bataiAgreementId = bataiAgreementId,
                    bataiOwnerSharePaise = bataiOwnerShare,
                    bataiPartnerSharePaise = bataiPartnerShare,
                    bataiNotes = if (bataiAgreementId != null) "Batai split applied" else ""
                )

                harvestSaleRepo.recordSale(currentUid, sale, lot)
                _successMessage.value = "Produce sale recorded successfully!"
                _saleForm.value = SaleFormState()
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to record sale"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun cancelSale(sale: Sale) {
        viewModelScope.launch {
            try {
                harvestSaleRepo.cancelSale(currentUid, sale)
                _successMessage.value = "Sale cancelled and stock restored."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to cancel sale"
            }
        }
    }

    fun startEditHarvest(harvest: Harvest) {
        val crop = uiState.value.crops.find { it.id == harvest.cropId || it.cropId == harvest.cropId }
        if (crop != null && crop.isCompletedOrLocked) {
            _errorMessage.value = "Crop '${crop.cropName}' is Completed & Locked. Reopen the session to edit harvests."
            return
        }
        _harvestForm.value = HarvestFormState(
            id = harvest.id,
            selectedFarmId = harvest.farmId,
            selectedPlotId = harvest.plotId,
            selectedSessionId = harvest.farmSessionId,
            selectedCropId = harvest.cropId,
            quantity = harvest.quantity.toString(),
            unit = harvest.unitEnum,
            qualityGrade = harvest.qualityGrade ?: "",
            notes = harvest.notes,
            harvestDateMillis = harvest.harvestDateMillis
        )
    }

    fun deleteHarvest(harvestId: String) {
        viewModelScope.launch {
            try {
                harvestSaleRepo.deleteHarvest(currentUid, harvestId)
                _successMessage.value = "Harvest record deleted."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to delete harvest"
            }
        }
    }

    fun endAndLockCropSession(crop: SessionCrop) {
        if (currentUid.isBlank() || crop.id.isBlank()) return
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                farmRepo.setCropSessionLocked(currentUid, crop.id, locked = true)
                _successMessage.value = "'${crop.cropName}' marked Completed & Locked."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to end crop session"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun reopenCropSession(crop: SessionCrop) {
        if (currentUid.isBlank() || crop.id.isBlank()) return
        _isLoading.value = true
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                farmRepo.setCropSessionLocked(currentUid, crop.id, locked = false)
                _successMessage.value = "'${crop.cropName}' session reopened for editing."
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "Failed to reopen crop session"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun startEditBuyer(buyer: Buyer) {
        _buyerForm.value = BuyerFormState(
            id = buyer.id,
            name = buyer.name,
            phone = buyer.phone,
            address = buyer.address,
            notes = buyer.notes
        )
    }
}
