package com.example.domain.report

import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAdvance
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ProfitSharingMethod
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.example.data.model.inventory.CropCostAllocation
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.Worker
import com.example.data.model.labour.WorkerType
import kotlin.math.roundToLong

object FinancialReportEngine {

    fun generateReport(
        filter: ReportFilterState,
        farms: List<Farm>,
        plots: List<Plot>,
        sessionCrops: List<SessionCrop>,
        expenses: List<Expense>,
        attendances: List<LabourAttendance>,
        inventoryItems: List<InventoryItem>,
        harvests: List<Harvest>,
        harvestLots: List<HarvestLot>,
        sales: List<Sale>,
        buyers: List<Buyer>,
        irrigationRecords: List<IrrigationRecord>,
        bataiAgreements: List<BataiAgreement>,
        cropCostAllocations: List<CropCostAllocation> = emptyList(),
        labourPayouts: List<LabourPayout> = emptyList(),
        bataiAdvances: List<BataiAdvance> = emptyList(),
        workers: List<Worker> = emptyList()
    ): CompleteFinancialReportData {

        val activeBataiAgreements = bataiAgreements.filter {
            !it.isArchived && it.statusEnum == AgreementStatus.ACTIVE
        }

        // Plot-aware check for whether a record belongs to Batai-managed land vs Owner-managed land
        fun isRecordBatai(farmId: String?, plotId: String?): Boolean {
            if (farmId.isNullOrBlank()) return false
            val farmAgreements = activeBataiAgreements.filter { it.farmId == farmId }
            if (farmAgreements.isNotEmpty()) {
                if (farmAgreements.any { it.scopeEnum == AssignmentScope.ENTIRE_FARM }) return true
                if (!plotId.isNullOrBlank()) {
                    return farmAgreements.any {
                        it.scopeEnum == AssignmentScope.SELECTED_PLOTS && it.applicablePlotIds.contains(plotId)
                    }
                }
                return false
            }
            val farm = farms.firstOrNull { it.id == farmId }
            return farm?.managementType == "PARTNER_MANAGED"
        }

        fun matchesManagementFilter(farmId: String?, plotId: String?): Boolean {
            val mode = filter.managementType ?: return true
            if (farmId.isNullOrBlank()) return true
            val isBatai = isRecordBatai(farmId, plotId)
            return if (mode == "PARTNER_MANAGED") isBatai else !isBatai
        }

        // 1. Filter Expenses
        val filteredExpenses = expenses.filter { exp ->
            if (!exp.isActive) return@filter false
            if (filter.selectedFarmId != null && exp.farmId != filter.selectedFarmId) return@filter false
            if (filter.selectedPlotId != null && exp.plotId != filter.selectedPlotId) return@filter false
            if (filter.selectedSessionId != null && exp.farmSessionId != filter.selectedSessionId) return@filter false
            if (filter.startDateMillis != null && exp.expenseDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && exp.expenseDateMillis > filter.endDateMillis) return@filter false

            if (filter.selectedCropId != null) {
                val matchesDirect = exp.cropAllocations.any { it.cropId == filter.selectedCropId }
                if (!matchesDirect && exp.allocationMethodEnum != CropAllocationMethod.UNALLOCATED) {
                    return@filter false
                }
            }

            if (!matchesManagementFilter(exp.farmId, exp.plotId)) return@filter false
            true
        }

        // 2. Filter Labour Attendance
        val filteredAttendances = attendances.filter { att ->
            if (att.isUnpaidFamilyLabour) return@filter false
            if (filter.selectedFarmId != null && att.farmId != filter.selectedFarmId) return@filter false
            if (filter.selectedPlotId != null && att.plotId != filter.selectedPlotId) return@filter false
            if (filter.selectedSessionId != null && att.farmSessionId != filter.selectedSessionId) return@filter false
            if (filter.selectedCropId != null && att.cropId != filter.selectedCropId) return@filter false
            if (filter.startDateMillis != null && att.workDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && att.workDateMillis > filter.endDateMillis) return@filter false

            if (!matchesManagementFilter(att.farmId, att.plotId)) return@filter false
            true
        }

        val filteredPayouts = labourPayouts.filter { payout ->
            if (payout.isVoided) return@filter false
            if (filter.selectedFarmId != null && payout.farmId != filter.selectedFarmId) return@filter false
            if (filter.startDateMillis != null && payout.payoutDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && payout.payoutDateMillis > filter.endDateMillis) return@filter false
            if (!matchesManagementFilter(payout.farmId, null)) return@filter false
            true
        }

        // 3. Filter Sales
        val filteredSales = sales.filter { sale ->
            if (sale.status != "ACTIVE") return@filter false
            if (filter.selectedFarmId != null && sale.farmId != filter.selectedFarmId) return@filter false
            if (filter.selectedPlotId != null && sale.plotId != filter.selectedPlotId) return@filter false
            if (filter.selectedSessionId != null && sale.farmSessionId != filter.selectedSessionId) return@filter false
            if (filter.selectedCropId != null && sale.cropId != filter.selectedCropId) return@filter false
            if (filter.startDateMillis != null && sale.saleDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && sale.saleDateMillis > filter.endDateMillis) return@filter false

            if (!matchesManagementFilter(sale.farmId, sale.plotId)) return@filter false
            true
        }

        // 4. Filter Harvests
        val filteredHarvests = harvests.filter { har ->
            if (!har.isActive) return@filter false
            if (filter.selectedFarmId != null && har.farmId != filter.selectedFarmId) return@filter false
            if (filter.selectedPlotId != null && har.plotId != filter.selectedPlotId) return@filter false
            if (filter.selectedSessionId != null && har.farmSessionId != filter.selectedSessionId) return@filter false
            if (filter.selectedCropId != null && har.cropId != filter.selectedCropId) return@filter false
            if (filter.startDateMillis != null && har.harvestDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && har.harvestDateMillis > filter.endDateMillis) return@filter false
            if (!matchesManagementFilter(har.farmId, har.plotId)) return@filter false
            true
        }

        // 5. Filter Irrigation Records
        val filteredIrrigation = irrigationRecords.filter { irr ->
            if (!irr.isActive) return@filter false
            if (filter.selectedFarmId != null && irr.farmId != filter.selectedFarmId) return@filter false
            if (filter.selectedPlotId != null && irr.plotId != filter.selectedPlotId) return@filter false
            if (filter.selectedSessionId != null && irr.farmSessionId != filter.selectedSessionId) return@filter false
            if (filter.selectedCropId != null && irr.cropId != filter.selectedCropId) return@filter false
            if (filter.startDateMillis != null && irr.irrigationDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && irr.irrigationDateMillis > filter.endDateMillis) return@filter false
            if (!matchesManagementFilter(irr.farmId, irr.plotId)) return@filter false
            true
        }

        // 6. Filter Inventory CropCostAllocations (stock consumption allocated to crops, no cash outflow)
        val filteredInventoryAllocations = cropCostAllocations.filter { alloc ->
            if (filter.selectedFarmId != null && alloc.farmId != filter.selectedFarmId) return@filter false
            if (filter.selectedPlotId != null && alloc.plotId != filter.selectedPlotId) return@filter false
            if (filter.selectedSessionId != null && alloc.farmSessionId != filter.selectedSessionId) return@filter false
            if (filter.selectedCropId != null && alloc.cropId != filter.selectedCropId) return@filter false
            if (filter.startDateMillis != null && alloc.allocationDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && alloc.allocationDateMillis > filter.endDateMillis) return@filter false
            if (!matchesManagementFilter(alloc.farmId, alloc.plotId)) return@filter false
            true
        }

        // --- Aggregations ---
        // Cash Expenses in CashLedger/Expenses: inventory usage (`CropCostAllocation`) is NOT added here,
        // preventing any second cash outflow when diesel/fertilizer stock is consumed.
        val accountingExpenses = filteredExpenses.filterNot { it.isLabourPayoutRecord() }
        val linkedLabourPayoutExpensePaise = filteredExpenses
            .filter { it.isLabourPayoutRecord() }
            .sumOf { it.amountPaise }
        val labourCashPayoutPaise = maxOf(filteredPayouts.sumOf { it.amountPaise }, linkedLabourPayoutExpensePaise)
        val totalExpensesPaise = accountingExpenses.sumOf { it.amountPaise }
        val allocatedExpensesPaise = accountingExpenses.sumOf { exp ->
            if (exp.allocationMethodEnum != CropAllocationMethod.UNALLOCATED) {
                exp.cropAllocations.sumOf { it.allocatedAmountPaise }
            } else 0L
        }
        val unallocatedExpensesPaise = totalExpensesPaise - allocatedExpensesPaise

        val totalLabourCostPaise = filteredAttendances.sumOf { it.earnedAmountPaise }
        val partnerFamilyLabourEarningsFromExpenses = accountingExpenses
            .filter { it.isBataiFamilyMember }
            .sumOf { it.amountPaise }
        val partnerFamilyLabourEarningsPaise = filteredAttendances
            .filter { it.isPartnerFamilyLabourRecord() }
            .sumOf { it.earnedAmountPaise } + partnerFamilyLabourEarningsFromExpenses
        val ownerFamilyLabourEarningsPaise = filteredAttendances
            .filter { it.isFamilyLabourRecord() && !it.isPartnerFamilyLabourRecord() }
            .sumOf { it.earnedAmountPaise }
        val partnerFamilyWorkerIds = filteredAttendances
            .filter { it.isPartnerFamilyLabourRecord() }
            .map { it.workerId }
            .toSet() + accountingExpenses.filter { it.isBataiFamilyMember && !it.bataiFamilyWorkerId.isNullOrBlank() }
            .mapNotNull { it.bataiFamilyWorkerId }
            .toSet()
        val ownerFamilyWorkerIds = filteredAttendances
            .filter { it.isFamilyLabourRecord() && !it.isPartnerFamilyLabourRecord() }
            .map { it.workerId }
            .toSet()
        val partnerFamilyLabourPaidPaise = filteredPayouts
            .filter { it.isPartnerFamilyLabour || it.workerId in partnerFamilyWorkerIds }
            .sumOf { it.amountPaise }
        val ownerFamilyLabourPaidPaise = filteredPayouts
            .filter { (it.isFamilyLabour || it.workerId in ownerFamilyWorkerIds) && !it.isPartnerFamilyLabour && it.workerId !in partnerFamilyWorkerIds }
            .sumOf { it.amountPaise }

        // Irrigation cost integration: do not double-count if already recorded as an Expense document
        val standaloneIrrigationCostPaise = filteredIrrigation
            .filter { it.linkedExpenseId.isNullOrBlank() }
            .sumOf { it.costAmountPaise }
        val irrigationExpensesPaise = accountingExpenses
            .filter { it.category == com.example.data.model.expense.ExpenseCategory.IRRIGATION.name }
            .sumOf { it.amountPaise }
        val totalIrrigationCostPaise = irrigationExpensesPaise + standaloneIrrigationCostPaise

        val totalCostPaise = totalExpensesPaise + totalLabourCostPaise + standaloneIrrigationCostPaise
        val costCategoryChart = FinancialChartDataEngine.costCategories(
            expenses = accountingExpenses,
            attendances = filteredAttendances,
            standaloneIrrigationCostPaise = standaloneIrrigationCostPaise
        )
        val monthlyTrendChart = FinancialChartDataEngine.monthlyTrend(
            expenses = accountingExpenses,
            attendances = filteredAttendances,
            sales = filteredSales,
            irrigationRecords = filteredIrrigation
        )
        val relevantFarmsForChart = if (filter.managementType != null) {
            farms.filter { it.managementType == filter.managementType }
        } else {
            farms
        }
        val farmCostChart = FinancialChartDataEngine.farmCosts(
            farms = relevantFarmsForChart,
            expenses = accountingExpenses,
            attendances = filteredAttendances,
            irrigationRecords = filteredIrrigation
        )

        val grossSalesPaise = filteredSales.sumOf { it.totalAmountPaise }
        val cashReceivedPaise = filteredSales.sumOf { it.amountReceivedPaise }
        val outstandingReceivablesPaise = filteredSales.sumOf { it.balanceDuePaise }

        val inventoryPurchaseValuePaise = inventoryItems.sumOf { (it.totalPurchasedQuantity * it.unitPricePaise).toLong() }
        val inventoryConsumedFromItemsPaise = inventoryItems.sumOf { ((it.totalPurchasedQuantity - it.remainingQuantity).coerceAtLeast(0.0) * it.unitPricePaise).toLong() }
        val inventoryConsumedValuePaise = maxOf(
            inventoryConsumedFromItemsPaise,
            filteredInventoryAllocations.sumOf { it.allocatedCostPaise }
        )
        val inventoryRemainingValuePaise = inventoryItems.sumOf { (it.remainingQuantity * it.unitPricePaise).toLong() }

        val netSalesPaise = grossSalesPaise
        val netProfitPaise = netSalesPaise - totalCostPaise

        val overallRoiPercentage: Double? = if (totalCostPaise > 0L) {
            (netProfitPaise.toDouble() / totalCostPaise.toDouble()) * 100.0
        } else null

        // --- Crop-Level Breakdown (Strictly separated into Owned Farm Crops vs Batai Shared Crops) ---
        val allScopeExpensesForCrops = expenses.filter { exp ->
            exp.isActive &&
                !exp.isLabourPayoutRecord() &&
                (filter.selectedFarmId == null || exp.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || exp.plotId == filter.selectedPlotId) &&
                (filter.selectedSessionId == null || exp.farmSessionId == filter.selectedSessionId) &&
                (filter.startDateMillis == null || exp.expenseDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || exp.expenseDateMillis <= filter.endDateMillis)
        }
        val allScopeAttendancesForCrops = attendances.filter { att ->
            !att.isUnpaidFamilyLabour &&
                (filter.selectedFarmId == null || att.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || att.plotId == filter.selectedPlotId) &&
                (filter.selectedSessionId == null || att.farmSessionId == filter.selectedSessionId) &&
                (filter.startDateMillis == null || att.workDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || att.workDateMillis <= filter.endDateMillis)
        }
        val allScopeHarvestsForCrops = harvests.filter { har ->
            har.isActive &&
                (filter.selectedFarmId == null || har.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || har.plotId == filter.selectedPlotId) &&
                (filter.selectedSessionId == null || har.farmSessionId == filter.selectedSessionId) &&
                (filter.startDateMillis == null || har.harvestDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || har.harvestDateMillis <= filter.endDateMillis)
        }
        val allScopeSalesForCrops = sales.filter { sale ->
            sale.status == "ACTIVE" &&
                (filter.selectedFarmId == null || sale.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || sale.plotId == filter.selectedPlotId) &&
                (filter.selectedSessionId == null || sale.farmSessionId == filter.selectedSessionId) &&
                (filter.startDateMillis == null || sale.saleDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || sale.saleDateMillis <= filter.endDateMillis)
        }
        val allScopeInvAllocForCrops = cropCostAllocations.filter { alloc ->
            (filter.selectedFarmId == null || alloc.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || alloc.plotId == filter.selectedPlotId) &&
                (filter.selectedSessionId == null || alloc.farmSessionId == filter.selectedSessionId) &&
                (filter.startDateMillis == null || alloc.allocationDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || alloc.allocationDateMillis <= filter.endDateMillis)
        }

        val allScopeCrops = sessionCrops.filter { crop ->
            if (!crop.isArchived) {
                if (filter.selectedFarmId != null && crop.farmId != filter.selectedFarmId) return@filter false
                if (filter.selectedPlotId != null && crop.plotId != filter.selectedPlotId) return@filter false
                if (filter.selectedSessionId != null && crop.sessionId != filter.selectedSessionId) return@filter false
                if (filter.selectedCropId != null && crop.id != filter.selectedCropId && crop.cropId != filter.selectedCropId) return@filter false
                true
            } else false
        }

        fun buildCropSummary(crop: SessionCrop): CropFinancialSummary {
            val cId = crop.id.ifBlank { crop.cropId }
            val cropFarm = farms.firstOrNull { it.id == crop.farmId }
            val cropPlot = plots.firstOrNull { it.id == crop.plotId }
            val cropIsBatai = isRecordBatai(crop.farmId, crop.plotId)

            val directAllocatedExpense = allScopeExpensesForCrops
                .filter { isRecordBatai(it.farmId, it.plotId) == cropIsBatai }
                .sumOf { exp ->
                    exp.cropAllocations.filter { it.cropId == cId || it.cropId == crop.cropId }
                        .sumOf { it.allocatedAmountPaise }
                }
            val consumedStockAllocatedCost = allScopeInvAllocForCrops
                .filter { isRecordBatai(it.farmId, it.plotId) == cropIsBatai && (it.cropId == cId || it.cropId == crop.cropId) }
                .sumOf { it.allocatedCostPaise }

            val cropAllocatedExpense = directAllocatedExpense + consumedStockAllocatedCost

            val cropLabourCost = allScopeAttendancesForCrops
                .filter { isRecordBatai(it.farmId, it.plotId) == cropIsBatai && (it.cropId == cId || it.cropId == crop.cropId) }
                .sumOf { it.earnedAmountPaise }

            val totalCropCost = cropAllocatedExpense + cropLabourCost

            val cropHarvests = allScopeHarvestsForCrops
                .filter { isRecordBatai(it.farmId, it.plotId) == cropIsBatai && (it.cropId == cId || it.cropId == crop.cropId) }
            val totalHarvestQty = cropHarvests.sumOf {
                ProduceUnit.convert(it.quantity, it.unitEnum, ProduceUnit.QUINTAL)
            }

            val cropSales = allScopeSalesForCrops
                .filter { isRecordBatai(it.farmId, it.plotId) == cropIsBatai && (it.cropId == cId || it.cropId == crop.cropId) }
            val totalSalesQty = cropSales.sumOf {
                ProduceUnit.convert(it.quantitySold, it.unitEnum, ProduceUnit.QUINTAL)
            }
            val grossRevenue = cropSales.sumOf { it.totalAmountPaise }
            val cropNetProfit = grossRevenue - totalCropCost

            val profitPerAcre: Double? = if (crop.allocatedArea > 0) {
                (cropNetProfit / 100.0) / crop.allocatedArea
            } else null

            val cropRoi: Double? = if (totalCropCost > 0) {
                (cropNetProfit.toDouble() / totalCropCost.toDouble()) * 100.0
            } else null

            return CropFinancialSummary(
                cropId = cId,
                cropName = crop.cropName,
                farmName = cropFarm?.farmName ?: "Farm",
                plotName = cropPlot?.name,
                allocatedAreaAcres = crop.allocatedArea,
                allocatedExpensePaise = cropAllocatedExpense,
                labourCostPaise = cropLabourCost,
                totalCostPaise = totalCropCost,
                totalHarvestQuantity = totalHarvestQty,
                harvestUnit = ProduceUnit.QUINTAL.labelEn,
                totalSalesQuantity = totalSalesQty,
                grossRevenuePaise = grossRevenue,
                netProfitPaise = cropNetProfit,
                profitPerAcreRupees = profitPerAcre,
                roiPercentage = cropRoi,
                isBataiManaged = cropIsBatai
            )
        }

        val allCropSummaries = allScopeCrops.map { buildCropSummary(it) }
        val ownedCropSummaries = allCropSummaries.filter { !it.isBataiManaged }
        val bataiCropSummaries = allCropSummaries.filter { it.isBataiManaged }
        val cropSummaries = when (filter.managementType) {
            "OWNER_MANAGED" -> ownedCropSummaries
            "PARTNER_MANAGED" -> bataiCropSummaries
            else -> allCropSummaries
        }

        // --- Plot-Level Breakdown (Plot-aware Owned vs Batai separation) ---
        val allScopePlots = plots.filter { plot ->
            if (!plot.isArchived) {
                if (filter.selectedFarmId != null && plot.farmId != filter.selectedFarmId) return@filter false
                if (filter.selectedPlotId != null && plot.id != filter.selectedPlotId) return@filter false
                true
            } else false
        }

        val allPlotSummaries = allScopePlots.mapNotNull { plot ->
            val plotIsBatai = isRecordBatai(plot.farmId, plot.id)
            val plotCrops = allCropSummaries.filter { cs ->
                cs.isBataiManaged == plotIsBatai &&
                    sessionCrops.any { sc -> sc.plotId == plot.id && (sc.id == cs.cropId || sc.cropId == cs.cropId) }
            }
            if (plotCrops.isEmpty()) return@mapNotNull null

            val totalPlotCost = plotCrops.sumOf { it.totalCostPaise }
            val totalPlotRevenue = plotCrops.sumOf { it.grossRevenuePaise }
            val totalPlotProfit = totalPlotRevenue - totalPlotCost
            val profitPerAcre = if (plot.areaInAcres > 0) (totalPlotProfit / 100.0) / plot.areaInAcres else null

            PlotFinancialSummary(
                plotId = plot.id,
                plotName = plot.name,
                farmName = farms.firstOrNull { it.id == plot.farmId }?.farmName ?: "Farm",
                totalAreaAcres = plot.areaInAcres,
                cropCount = plotCrops.size,
                cropNames = plotCrops.map { it.cropName },
                totalCostPaise = totalPlotCost,
                grossRevenuePaise = totalPlotRevenue,
                netProfitPaise = totalPlotProfit,
                profitPerAcreRupees = profitPerAcre,
                isBataiManaged = plotIsBatai
            )
        }
        val ownedPlotSummaries = allPlotSummaries.filter { !it.isBataiManaged }
        val bataiPlotSummaries = allPlotSummaries.filter { it.isBataiManaged }
        val plotSummaries = when (filter.managementType) {
            "OWNER_MANAGED" -> ownedPlotSummaries
            "PARTNER_MANAGED" -> bataiPlotSummaries
            else -> allPlotSummaries
        }

        // --- Batai Summaries (Using `paidBy` and `allocatedResponsibility` without double-counting) ---
        val relevantBataiAgreements = bataiAgreements.filter { ag ->
            if (!ag.isArchived) {
                if (filter.selectedFarmId != null && ag.farmId != filter.selectedFarmId) return@filter false
                true
            } else false
        }

        // Unfiltered-by-managementType sales/expenses/attendances for Batai Agreements so Batai Settlement
        // remains accurate regardless of top-level managementType filter and captures Bataidar family labour across all farms.
        val allActiveExpenses = expenses.filter { exp ->
            exp.isActive &&
                !exp.isLabourPayoutRecord() &&
                (filter.startDateMillis == null || exp.expenseDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || exp.expenseDateMillis <= filter.endDateMillis)
        }
        val allActiveSales = sales.filter { sale ->
            sale.status == "ACTIVE" &&
                (filter.startDateMillis == null || sale.saleDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || sale.saleDateMillis <= filter.endDateMillis)
        }
        val allActiveAttendances = attendances.filter { att ->
            !att.isUnpaidFamilyLabour &&
                (filter.startDateMillis == null || att.workDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || att.workDateMillis <= filter.endDateMillis)
        }
        val allActivePayouts = labourPayouts.filter { payout ->
            !payout.isVoided &&
                (filter.startDateMillis == null || payout.payoutDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || payout.payoutDateMillis <= filter.endDateMillis)
        }

        val bataiSummaries = relevantBataiAgreements.map { ag ->
            val agFarm = farms.firstOrNull { it.id == ag.farmId }

            val agSales = allActiveSales.filter { sale ->
                val matchesExplicitId = sale.bataiAgreementId == ag.id
                val matchesFarm = (sale.bataiAgreementId.isNullOrBlank() && sale.farmId == ag.farmId)
                if (!matchesExplicitId && !matchesFarm) return@filter false

                if (ag.scopeEnum == com.example.data.model.batai.AssignmentScope.SELECTED_PLOTS && sale.plotId != null) {
                    if (!ag.applicablePlotIds.contains(sale.plotId)) return@filter false
                }

                if (sale.saleDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && sale.saleDateMillis > ag.effectiveEndDateMillis) return@filter false

                true
            }

            val salesAccounting = agSales.map { sale ->
                val shares = if (ag.profitMethodEnum == ProfitSharingMethod.PERCENTAGE) {
                    BataiSettlementEngine.resolveRevenueShares(
                        totalPaise = sale.totalAmountPaise,
                        storedOwnerPaise = sale.bataiOwnerSharePaise,
                        storedPartnerPaise = sale.bataiPartnerSharePaise,
                        ownerPercent = ag.ownerProfitPercentage
                    )
                } else null
                val receipt = if (sale.amountReceivedPaise > 0L && shares != null) {
                    BataiSettlementEngine.allocateReceipt(sale.amountReceivedPaise, shares, sale.cashReceivedBy)
                } else null
                Triple(sale, shares, receipt)
            }
            val ownerRevenue = salesAccounting.sumOf { it.second?.ownerPaise ?: 0L }
            val partnerRevenue = salesAccounting.sumOf { it.second?.partnerPaise ?: 0L }
            val ownerRevenueCashReceived = salesAccounting.sumOf { it.third?.ownerReceivedPaise ?: 0L }
            val partnerRevenueCashReceived = salesAccounting.sumOf { it.third?.partnerReceivedPaise ?: 0L }
            val ownerCollectedPartnerRevenue = salesAccounting.sumOf { it.third?.ownerCollectedPartnerSharePaise ?: 0L }
            val partnerCollectedOwnerRevenue = salesAccounting.sumOf { it.third?.partnerCollectedOwnerSharePaise ?: 0L }
            val unconfiguredRevenueCount = salesAccounting.count { (sale, shares, receipt) ->
                (sale.totalAmountPaise > 0L && shares == null) || (sale.amountReceivedPaise > 0L && receipt == null)
            }

            val agExpenses = allActiveExpenses.filter { exp ->
                if (exp.farmId != ag.farmId) return@filter false
                if (exp.isBataiFamilyMember) return@filter false // Handled in Bataidar Family Labour Earnings credit section

                if (ag.scopeEnum == com.example.data.model.batai.AssignmentScope.SELECTED_PLOTS && exp.plotId != null) {
                    if (!ag.applicablePlotIds.contains(exp.plotId)) return@filter false
                }

                if (exp.expenseDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && exp.expenseDateMillis > ag.effectiveEndDateMillis) return@filter false

                true
            }

            val agLabourAttendances = allActiveAttendances.filter { attendance ->
                if (attendance.farmId != ag.farmId) return@filter false
                if (ag.scopeEnum == com.example.data.model.batai.AssignmentScope.SELECTED_PLOTS &&
                    attendance.plotId != null && !ag.applicablePlotIds.contains(attendance.plotId)
                ) return@filter false
                if (attendance.workDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && attendance.workDateMillis > ag.effectiveEndDateMillis) return@filter false
                true
            }

            // Bataidar family labour attendances across BOTH Owner Farms and Batai Farms for this agreement/partner
            val agPartnerFamilyAttendances = allActiveAttendances.filter { attendance ->
                if (!attendance.isPartnerFamilyLabourRecord()) return@filter false
                if (attendance.workDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && attendance.workDateMillis > ag.effectiveEndDateMillis) return@filter false

                val matchesExplicitAg = !attendance.bataiAgreementId.isNullOrBlank() && attendance.bataiAgreementId == ag.id
                val matchesPartner = attendance.bataiAgreementId.isNullOrBlank() &&
                    !ag.partnerId.isBlank() && attendance.bataiPartnerId == ag.partnerId
                val matchesAgFarm = attendance.bataiAgreementId.isNullOrBlank() &&
                    attendance.bataiPartnerId.isNullOrBlank() && attendance.farmId == ag.farmId
                matchesExplicitAg || matchesPartner || matchesAgFarm
            }

            // Bataidar family labour expenses across BOTH Owner Farms and Batai Farms for this agreement/partner
            val agPartnerFamilyExpenses = allActiveExpenses.filter { exp ->
                if (!exp.isBataiFamilyMember) return@filter false
                if (exp.expenseDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && exp.expenseDateMillis > ag.effectiveEndDateMillis) return@filter false

                val matchesExplicitAg = !exp.bataiAgreementId.isNullOrBlank() && exp.bataiAgreementId == ag.id
                val matchesPartner = exp.bataiAgreementId.isNullOrBlank() &&
                    !ag.partnerId.isBlank() && exp.bataiPartnerId == ag.partnerId
                val matchesAgFarm = exp.bataiAgreementId.isNullOrBlank() &&
                    exp.bataiPartnerId.isNullOrBlank() && exp.farmId == ag.farmId
                matchesExplicitAg || matchesPartner || matchesAgFarm
            }

            val agLabourPayouts = allActivePayouts.filter { payout ->
                payout.farmId == ag.farmId &&
                    payout.payoutDateMillis >= ag.effectiveStartDateMillis &&
                    (ag.effectiveEndDateMillis == null || payout.payoutDateMillis <= ag.effectiveEndDateMillis)
            }

            var ownerResp = 0L
            var partnerResp = 0L
            var ownerPaid = 0L
            var partnerPaid = 0L
            var ownerPaidOnBehalfOfPartner = 0L
            var partnerPaidOnBehalfOfOwner = 0L
            var unconfiguredCount = unconfiguredRevenueCount
            var labourOwnerResponsibility = 0L
            var labourPartnerResponsibility = 0L

            for (exp in agExpenses) {
                // Resolve who disbursed the cash (`paidBy` takes precedence, falling back to `bataiBreakdown.actualPayer` or `actualPayer`)
                val cashDisbursedBy = when {
                    exp.paidBy.isNotBlank() && exp.paidBy != "OWNER" -> exp.paidBy.uppercase()
                    exp.bataiBreakdown != null && exp.bataiBreakdown.actualPayer.isNotBlank() -> exp.bataiBreakdown.actualPayer.uppercase()
                    exp.paidBy.isNotBlank() -> exp.paidBy.uppercase()
                    else -> exp.actualPayer.uppercase()
                }

                val b = exp.bataiBreakdown
                val expenseRule = when {
                    exp.customCategoryName.isNotBlank() && ag.customWorkRules.any {
                        it.title.equals(exp.customCategoryName.trim(), ignoreCase = true)
                    } -> {
                        val customRule = ag.customWorkRules.first {
                            it.title.equals(exp.customCategoryName.trim(), ignoreCase = true)
                        }
                        ag.payerToResponsibilityRule(exp.categoryEnum.code, customRule.payerEnum)
                    }
                    exp.categoryEnum.workRuleCode != null && ag.workDivisionRules.containsKey(exp.categoryEnum.workRuleCode) -> {
                        val payer = com.example.data.model.batai.WorkExpensePayer.fromString(
                            ag.workDivisionRules[exp.categoryEnum.workRuleCode]
                        )
                        ag.payerToResponsibilityRule(exp.categoryEnum.code, payer)
                    }
                    else -> ag.getRuleForCategory(exp.categoryEnum.bataiWorkCategory)
                }
                val split = BataiSettlementEngine.resolveExpenseResponsibilities(
                    totalPaise = exp.amountPaise,
                    allocated = exp.allocatedResponsibility,
                    savedBreakdown = b,
                    agreementRule = expenseRule
                )
                if (split == null) {
                    unconfiguredCount++
                } else {
                    ownerResp += split.ownerPaise
                    partnerResp += split.partnerPaise
                    val paidAmount = (b?.actualAmountPaidPaise?.takeIf { it > 0L } ?: exp.amountPaise)
                        .coerceAtMost(exp.amountPaise)
                    when (cashDisbursedBy) {
                        "PARTNER", "BATAIDAR" -> {
                            partnerPaid += paidAmount
                            partnerPaidOnBehalfOfOwner += (paidAmount - split.partnerPaise).coerceAtLeast(0L)
                        }
                        "OWNER" -> {
                            ownerPaid += paidAmount
                            ownerPaidOnBehalfOfPartner += (paidAmount - split.ownerPaise).coerceAtLeast(0L)
                        }
                        else -> unconfiguredCount++
                    }
                }
            }

            val ownerFamilyAttendances = agLabourAttendances
                .filter { it.isFamilyLabourRecord() && !it.isPartnerFamilyLabourRecord() }

            val isBataiLocation: (String, String?) -> Boolean = { fId, pId ->
                if (fId == ag.farmId) {
                    if (ag.scopeEnum == AssignmentScope.SELECTED_PLOTS && !pId.isNullOrBlank()) {
                        ag.applicablePlotIds.contains(pId)
                    } else {
                        ag.scopeEnum == AssignmentScope.ENTIRE_FARM
                    }
                } else {
                    isRecordBatai(fId, pId)
                }
            }

            val partnerFamilyLabourOnOwnerFarms = agPartnerFamilyAttendances
                .filter { !isBataiLocation(it.farmId, it.plotId) }
                .sumOf { it.earnedAmountPaise } +
                agPartnerFamilyExpenses
                    .filter { !isBataiLocation(it.farmId, it.plotId) }
                    .sumOf { it.amountPaise }

            val partnerFamilyLabourOnBataiFarms = agPartnerFamilyAttendances
                .filter { isBataiLocation(it.farmId, it.plotId) }
                .sumOf { it.earnedAmountPaise } +
                agPartnerFamilyExpenses
                    .filter { isBataiLocation(it.farmId, it.plotId) }
                    .sumOf { it.amountPaise }

            val partnerFamilyLabourIncome = partnerFamilyLabourOnOwnerFarms + partnerFamilyLabourOnBataiFarms
            val ownerFamilyLabourIncome = ownerFamilyAttendances.sumOf { it.earnedAmountPaise }
            val partnerFamilyWorkerIdsForAgreement = agPartnerFamilyAttendances.map { it.workerId }.toSet() +
                agPartnerFamilyExpenses.mapNotNull { it.bataiFamilyWorkerId }.filter { it.isNotBlank() }.toSet()
            val ownerFamilyWorkerIdsForAgreement = ownerFamilyAttendances.map { it.workerId }.toSet()
            val regularLabourAttendances = agLabourAttendances.filterNot { it.isFamilyLabourRecord() }
            val labourRule = ag.labourRule
            val labourRuleConfigured = labourRule.respTypeEnum != com.example.data.model.batai.ResponsibilityType.UNCONFIGURED

            if (labourRuleConfigured) {
                regularLabourAttendances.forEach { attendance ->
                    val earned = attendance.earnedAmountPaise
                    if (earned <= 0L) return@forEach
                    val ownerShare = (earned * labourRule.ownerPercentage / 100.0).roundToLong().coerceIn(0L, earned)
                    val partnerShare = earned - ownerShare
                    labourOwnerResponsibility += ownerShare
                    labourPartnerResponsibility += partnerShare
                }
            } else {
                unconfiguredCount += regularLabourAttendances.count { it.earnedAmountPaise > 0L }
            }

            ownerResp += labourOwnerResponsibility
            partnerResp += labourPartnerResponsibility

            // Payouts reduce accrued labour liabilities once; any advance beyond recorded work
            // remains in the worker ledger and is not treated as a Batai expense yet.
            var remainingRegularLabourToPay = regularLabourAttendances.sumOf { it.earnedAmountPaise }
            var ownerLabourPaid = 0L
            var partnerLabourPaid = 0L
            var ownerLabourAdvance = 0L
            var partnerLabourAdvance = 0L
            for (payout in agLabourPayouts.filterNot { it.isPartnerFamilyLabour }.sortedBy { it.payoutDateMillis }) {
                val appliedAmount = minOf(payout.amountPaise, remainingRegularLabourToPay)
                remainingRegularLabourToPay -= appliedAmount
                when (payout.payerType.uppercase()) {
                    "PARTNER", "BATAIDAR" -> {
                        partnerLabourPaid += appliedAmount
                        partnerLabourAdvance += (payout.amountPaise - appliedAmount).coerceAtLeast(0L)
                    }
                    "OWNER" -> {
                        ownerLabourPaid += appliedAmount
                        ownerLabourAdvance += (payout.amountPaise - appliedAmount).coerceAtLeast(0L)
                    }
                    else -> unconfiguredCount++
                }
            }
            ownerPaid += ownerLabourPaid
            partnerPaid += partnerLabourPaid
            if (labourRuleConfigured) {
                ownerPaidOnBehalfOfPartner += (ownerLabourPaid - labourOwnerResponsibility).coerceAtLeast(0L)
                partnerPaidOnBehalfOfOwner += (partnerLabourPaid - labourPartnerResponsibility).coerceAtLeast(0L)
            }

            val partnerFamilyLabourPaid = allActivePayouts
                .filter { payout ->
                    payout.payoutDateMillis >= ag.effectiveStartDateMillis &&
                        (ag.effectiveEndDateMillis == null || payout.payoutDateMillis <= ag.effectiveEndDateMillis) &&
                        ((payout.isPartnerFamilyLabour && payout.farmId == ag.farmId) || payout.workerId in partnerFamilyWorkerIdsForAgreement)
                }
                .sumOf { it.amountPaise }
            val ownerFamilyLabourPaid = agLabourPayouts
                .filter { (it.isFamilyLabour || it.workerId in ownerFamilyWorkerIdsForAgreement) &&
                    !it.isPartnerFamilyLabour && it.workerId !in partnerFamilyWorkerIdsForAgreement
                }
                .sumOf { it.amountPaise }

            val partnerFamilyLabourOutstanding = (partnerFamilyLabourIncome - partnerFamilyLabourPaid).coerceAtLeast(0L)

            // Cash Advances Given by Owner to this Bataidar / Agreement
            val agAdvancesPaise = bataiAdvances
                .filter { adv ->
                    !adv.isVoided &&
                        (filter.startDateMillis == null || adv.advanceDateMillis >= filter.startDateMillis) &&
                        (filter.endDateMillis == null || adv.advanceDateMillis <= filter.endDateMillis) &&
                        adv.advanceDateMillis >= ag.effectiveStartDateMillis &&
                        (ag.effectiveEndDateMillis == null || adv.advanceDateMillis <= ag.effectiveEndDateMillis) &&
                        (adv.agreementId == ag.id ||
                            (adv.agreementId.isBlank() && adv.partnerId == ag.partnerId && (adv.farmId.isBlank() || adv.farmId == ag.farmId)))
                }
                .sumOf { it.amountPaise }

            // Section A — Bataidar Farming Profit (Pure Crop P&L)
            val partnerNetCropProfit = partnerRevenue - partnerResp
            val partnerTotalCombinedProfit = partnerNetCropProfit + partnerFamilyLabourIncome

            // Section B — Final Cash Settlement After Stock Sales (Positive = Owner pays Bataidar; Negative = Bataidar owes Owner)
            val finalStockSaleSettlementPayableToPartner = BataiSettlementEngine.computeStockSaleSettlementPayableToPartnerPaise(
                partnerGrossCropSharePaise = partnerRevenue,
                ownerPaidOnBehalfOfPartnerPaise = ownerPaidOnBehalfOfPartner,
                partnerPaidOnBehalfOfOwnerPaise = partnerPaidOnBehalfOfOwner,
                unpaidPartnerFamilyLabourPaise = partnerFamilyLabourOutstanding,
                ownerAdvancesToPartnerPaise = agAdvancesPaise
            )

            // Settlement Balance calculation (Cash-collected basis):
            // settlementBalance > 0: Partner owes Owner
            // settlementBalance < 0: Owner owes Partner (reimburses Bataidar for Owner's share + unpaid Bataidar family labour earnings)
            val settlementBalance = BataiSettlementEngine.signedBalancePaise(
                ownerPaidPartnerExpensePaise = ownerPaidOnBehalfOfPartner,
                partnerPaidOwnerExpensePaise = partnerPaidOnBehalfOfOwner,
                ownerCollectedPartnerRevenuePaise = ownerCollectedPartnerRevenue,
                partnerCollectedOwnerRevenuePaise = partnerCollectedOwnerRevenue,
                unpaidPartnerFamilyLabourCreditPaise = partnerFamilyLabourOutstanding,
                ownerAdvancesToPartnerPaise = agAdvancesPaise
            )
            val isConfigured = unconfiguredCount == 0

            val applicablePlotNames = if (ag.scopeEnum == AssignmentScope.SELECTED_PLOTS) {
                plots.filter { it.farmId == ag.farmId && ag.applicablePlotIds.contains(it.id) }.map { it.name }
            } else emptyList()

            val noteEn = when {
                !isConfigured -> "Incomplete settlement data: $unconfiguredCount expense, labour, or sales item(s) lack a configured responsibility or payment recipient. No 50:50 default assumed."
                settlementBalance > 0 -> "Bataidar (${ag.partnerName}) owes Owner ₹${settlementBalance / 100.0} in net settlement"
                settlementBalance < 0 -> "Owner owes Bataidar (${ag.partnerName}) ₹${Math.abs(settlementBalance) / 100.0} in net settlement"
                else -> "All expenses and revenue shares are balanced"
            }

            val noteMr = when {
                !isConfigured -> "अपूर्ण हिशोब: $unconfiguredCount खर्च, मजुरी किंवा विक्री नोंदींची जबाबदारी अथवा पैसे मिळालेली व्यक्ती निश्चित नाही. ५०:५० गृहीत धरले नाही."
                settlementBalance > 0 -> "बटाईदार (${ag.partnerName}) यांनी मालकाला ₹${settlementBalance / 100.0} देणे बाकी आहे"
                settlementBalance < 0 -> "मालक यांनी बटाईदार (${ag.partnerName}) यांना ₹${Math.abs(settlementBalance) / 100.0} देणे बाकी आहे"
                else -> "सर्व खर्च व नफा वाटणी समतोल आहे"
            }

            BataiReportSummary(
                agreementId = ag.id,
                partnerName = ag.partnerName,
                farmName = agFarm?.farmName ?: "Farm",
                profitMethodLabel = ag.profitMethodEnum.labelEn,
                ownerProfitPercentage = ag.ownerProfitPercentage,
                partnerProfitPercentage = ag.partnerProfitPercentage,
                ownerRevenueSharePaise = ownerRevenue,
                partnerRevenueSharePaise = partnerRevenue,
                ownerRevenueCashReceivedPaise = ownerRevenueCashReceived,
                partnerRevenueCashReceivedPaise = partnerRevenueCashReceived,
                ownerCollectedPartnerRevenuePaise = ownerCollectedPartnerRevenue,
                partnerCollectedOwnerRevenuePaise = partnerCollectedOwnerRevenue,
                ownerExpenseResponsibilityPaise = ownerResp,
                partnerExpenseResponsibilityPaise = partnerResp,
                ownerActualPaidPaise = ownerPaid,
                partnerActualPaidPaise = partnerPaid,
                ownerPaidOnBehalfOfPartnerPaise = ownerPaidOnBehalfOfPartner,
                partnerPaidOnBehalfOfOwnerPaise = partnerPaidOnBehalfOfOwner,
                partnerFamilyLabourIncomePaise = partnerFamilyLabourIncome,
                partnerFamilyLabourOnOwnerFarmsPaise = partnerFamilyLabourOnOwnerFarms,
                partnerFamilyLabourOnBataiFarmsPaise = partnerFamilyLabourOnBataiFarms,
                partnerFamilyLabourPaidPaise = partnerFamilyLabourPaid,
                partnerFamilyLabourOutstandingPaise = partnerFamilyLabourOutstanding,
                ownerFamilyLabourIncomePaise = ownerFamilyLabourIncome,
                ownerFamilyLabourPaidPaise = ownerFamilyLabourPaid,
                ownerFamilyLabourOutstandingPaise = (ownerFamilyLabourIncome - ownerFamilyLabourPaid).coerceAtLeast(0L),
                ownerLabourAdvancePaise = ownerLabourAdvance,
                partnerLabourAdvancePaise = partnerLabourAdvance,
                ownerAdvancesToPartnerPaise = agAdvancesPaise,
                partnerNetCropProfitPaise = partnerNetCropProfit,
                partnerTotalCombinedProfitPaise = partnerTotalCombinedProfit,
                finalStockSaleSettlementPayableToPartnerPaise = finalStockSaleSettlementPayableToPartner,
                applicablePlotNames = applicablePlotNames,
                settlementBalancePaise = settlementBalance,
                isRuleConfigured = isConfigured,
                unconfiguredExpensesCount = unconfiguredCount,
                settlementNoteEn = noteEn,
                settlementNoteMr = noteMr
            )
        }

        // --- Strict Owner Farms/Plots vs Batai Farms/Plots Separation ---
        val ownedExpensesList = allActiveExpenses.filter {
            (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                !isRecordBatai(it.farmId, it.plotId)
        }
        val ownedAttendancesList = allActiveAttendances.filter {
            (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                !isRecordBatai(it.farmId, it.plotId)
        }
        val ownedStandaloneIrrList = irrigationRecords.filter {
            it.isActive && it.linkedExpenseId.isNullOrBlank() &&
                (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                (filter.startDateMillis == null || it.irrigationDateMillis >= filter.startDateMillis) &&
                (filter.endDateMillis == null || it.irrigationDateMillis <= filter.endDateMillis) &&
                !isRecordBatai(it.farmId, it.plotId)
        }

        val ownerFarmsIncomePaise = allActiveSales
            .filter {
                (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                    (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                    !isRecordBatai(it.farmId, it.plotId)
            }
            .sumOf { it.totalAmountPaise }
        val ownerFarmsDirectExpensesPaise = ownedExpensesList.sumOf { it.amountPaise }
        val ownerFarmsLabourPaise = ownedAttendancesList.sumOf { it.earnedAmountPaise }
        val ownerFarmsStandaloneIrrPaise = ownedStandaloneIrrList.sumOf { it.costAmountPaise }
        val ownerFarmsExpensePaise = ownerFarmsDirectExpensesPaise + ownerFarmsLabourPaise + ownerFarmsStandaloneIrrPaise
        val ownerFarmsNetProfitPaise = ownerFarmsIncomePaise - ownerFarmsExpensePaise

        // --- Owned Farms Category-Wise Spending Breakdown (All 16 Activity Categories with ₹ and %) ---
        val ownedCategoryTotals = LinkedHashMap<ExpenseCategory, Long>()
        ExpenseCategory.gridCategories.forEach { ownedCategoryTotals[it] = 0L }
        ownedExpensesList.forEach { exp ->
            val gridCat = exp.categoryEnum.toGridCategory()
            ownedCategoryTotals[gridCat] = (ownedCategoryTotals[gridCat] ?: 0L) + exp.amountPaise
        }
        if (ownerFarmsLabourPaise > 0L) {
            ownedCategoryTotals[ExpenseCategory.LABOUR] =
                (ownedCategoryTotals[ExpenseCategory.LABOUR] ?: 0L) + ownerFarmsLabourPaise
        }
        if (ownerFarmsStandaloneIrrPaise > 0L) {
            ownedCategoryTotals[ExpenseCategory.IRRIGATION] =
                (ownedCategoryTotals[ExpenseCategory.IRRIGATION] ?: 0L) + ownerFarmsStandaloneIrrPaise
        }
        val ownedTotalSpendForPct = ownedCategoryTotals.values.sum()
        val ownedCategoryBreakdown = ExpenseCategory.gridCategories.map { cat ->
            val amt = ownedCategoryTotals[cat] ?: 0L
            val pct = if (ownedTotalSpendForPct > 0L) (amt.toDouble() / ownedTotalSpendForPct.toDouble()) * 100.0 else 0.0
            CategorySpendSummary(
                categoryCode = cat.code,
                labelEn = cat.labelEn,
                labelMr = cat.labelMr,
                emoji = cat.emoji,
                amountPaise = amt,
                percentageOfTotal = pct
            )
        }.sortedWith(compareByDescending<CategorySpendSummary> { it.amountPaise }.thenBy { it.labelEn })

        // --- Worker / Labour Earnings Breakdown Across ALL Labour Types & ALL Farms (Owned + Shared/Batai) ---
        data class MutableWorkerEarnings(
            val workerId: String,
            var workerName: String,
            var workerTypeLabelEn: String,
            var workerTypeLabelMr: String,
            var isBataiFamilyMember: Boolean,
            var ownedEarnedPaise: Long = 0L,
            var bataiEarnedPaise: Long = 0L,
            var paidPaise: Long = 0L
        )
        val workerById = workers.associateBy { it.id }
        val workerEarningsMap = LinkedHashMap<String, MutableWorkerEarnings>()

        fun getOrCreateWorkerEntry(
            wId: String,
            fallbackName: String,
            isBataiFam: Boolean,
            rawWorkerType: String
        ): MutableWorkerEarnings {
            val key = wId.ifBlank { "name_${fallbackName.trim().lowercase()}" }
            return workerEarningsMap.getOrPut(key) {
                val w = workerById[wId]
                val famFlag = isBataiFam || (w?.isBataiFamilyLabour == true)
                val typeEnum = WorkerType.fromString(w?.workerType ?: rawWorkerType)
                val labelEn = if (famFlag) "Bataidar Family" else typeEnum.labelEn
                val labelMr = if (famFlag) "बटाईदार कुटुंब" else typeEnum.labelMr
                MutableWorkerEarnings(
                    workerId = key,
                    workerName = w?.name?.ifBlank { fallbackName } ?: fallbackName.ifBlank { "Worker" },
                    workerTypeLabelEn = labelEn,
                    workerTypeLabelMr = labelMr,
                    isBataiFamilyMember = famFlag
                )
            }
        }

        // 1. Attendance-based earnings across BOTH Owned and Batai farms
        allActiveAttendances.forEach { att ->
            val entry = getOrCreateWorkerEntry(
                wId = att.workerId,
                fallbackName = att.workerName,
                isBataiFam = att.isPartnerFamilyLabourRecord(),
                rawWorkerType = att.workerType
            )
            if (isRecordBatai(att.farmId, att.plotId)) {
                entry.bataiEarnedPaise += att.earnedAmountPaise
            } else {
                entry.ownedEarnedPaise += att.earnedAmountPaise
            }
        }

        // 2. Expense-based Bataidar Family Labour earnings across BOTH Owned and Batai farms
        allActiveExpenses.filter { it.isBataiFamilyMember }.forEach { exp ->
            val wId = exp.bataiFamilyWorkerId.orEmpty()
            val wName = exp.bataiFamilyWorkerName?.ifBlank { null }
                ?: exp.bataiPartnerName?.ifBlank { null }
                ?: exp.description.removePrefix("Family Labour:").trim().ifBlank { "Bataidar Family" }
            val entry = getOrCreateWorkerEntry(
                wId = wId,
                fallbackName = wName,
                isBataiFam = true,
                rawWorkerType = WorkerType.FAMILY_LABOUR.name
            )
            if (isRecordBatai(exp.farmId, exp.plotId)) {
                entry.bataiEarnedPaise += exp.amountPaise
            } else {
                entry.ownedEarnedPaise += exp.amountPaise
            }
        }

        // 3. Labour Payouts across ALL farms
        allActivePayouts.forEach { payout ->
            val key = payout.workerId.ifBlank { "name_${payout.workerName.trim().lowercase()}" }
            val entry = workerEarningsMap[key] ?: getOrCreateWorkerEntry(
                wId = payout.workerId,
                fallbackName = payout.workerName,
                isBataiFam = payout.isPartnerFamilyLabour,
                rawWorkerType = if (payout.isFamilyLabour || payout.isPartnerFamilyLabour) WorkerType.FAMILY_LABOUR.name else WorkerType.DAILY.name
            )
            entry.paidPaise += payout.amountPaise
        }

        val workerEarningsBreakdown = workerEarningsMap.values
            .map { e ->
                val totalEarned = e.ownedEarnedPaise + e.bataiEarnedPaise
                val balanceDue = (totalEarned - e.paidPaise).coerceAtLeast(0L)
                WorkerEarningsSummary(
                    workerId = e.workerId,
                    workerName = e.workerName,
                    workerTypeLabelEn = e.workerTypeLabelEn,
                    workerTypeLabelMr = e.workerTypeLabelMr,
                    isBataiFamilyMember = e.isBataiFamilyMember,
                    ownedFarmsEarnedPaise = e.ownedEarnedPaise,
                    bataiFarmsEarnedPaise = e.bataiEarnedPaise,
                    totalEarnedPaise = totalEarned,
                    amountPaidPaise = e.paidPaise,
                    balanceDuePaise = balanceDue
                )
            }
            .filter { it.totalEarnedPaise > 0L || it.amountPaidPaise > 0L }
            .sortedByDescending { it.totalEarnedPaise }

        val bataiFarmsIncomePaise = allActiveSales
            .filter {
                (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                    (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                    isRecordBatai(it.farmId, it.plotId)
            }
            .sumOf { it.totalAmountPaise }
        val bataiExpensesList = allActiveExpenses
            .filter {
                (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                    (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                    isRecordBatai(it.farmId, it.plotId)
            }
        val bataiFarmsDirectExpensesPaise = bataiExpensesList.sumOf { it.amountPaise }
        val bataiFarmsLabourPaise = allActiveAttendances
            .filter {
                (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                    (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                    isRecordBatai(it.farmId, it.plotId)
            }
            .sumOf { it.earnedAmountPaise }
        val bataiFarmsStandaloneIrrPaise = irrigationRecords
            .filter {
                it.isActive && it.linkedExpenseId.isNullOrBlank() &&
                    (filter.selectedFarmId == null || it.farmId == filter.selectedFarmId) &&
                    (filter.selectedPlotId == null || it.plotId == filter.selectedPlotId) &&
                    (filter.startDateMillis == null || it.irrigationDateMillis >= filter.startDateMillis) &&
                    (filter.endDateMillis == null || it.irrigationDateMillis <= filter.endDateMillis) &&
                    isRecordBatai(it.farmId, it.plotId)
            }
            .sumOf { it.costAmountPaise }
        val bataiFarmsExpensePaise = bataiFarmsDirectExpensesPaise + bataiFarmsLabourPaise + bataiFarmsStandaloneIrrPaise
        val bataiCategoryTotals = LinkedHashMap<ExpenseCategory, Long>()
        ExpenseCategory.gridCategories.forEach { bataiCategoryTotals[it] = 0L }
        bataiExpensesList.forEach { exp ->
            val gridCat = exp.categoryEnum.toGridCategory()
            bataiCategoryTotals[gridCat] = (bataiCategoryTotals[gridCat] ?: 0L) + exp.amountPaise
        }
        if (bataiFarmsLabourPaise > 0L) {
            bataiCategoryTotals[ExpenseCategory.LABOUR] =
                (bataiCategoryTotals[ExpenseCategory.LABOUR] ?: 0L) + bataiFarmsLabourPaise
        }
        if (bataiFarmsStandaloneIrrPaise > 0L) {
            bataiCategoryTotals[ExpenseCategory.IRRIGATION] =
                (bataiCategoryTotals[ExpenseCategory.IRRIGATION] ?: 0L) + bataiFarmsStandaloneIrrPaise
        }
        val bataiTotalSpendForPct = bataiCategoryTotals.values.sum()
        val bataiCategoryBreakdown = ExpenseCategory.gridCategories.map { cat ->
            val amt = bataiCategoryTotals[cat] ?: 0L
            val pct = if (bataiTotalSpendForPct > 0L) (amt.toDouble() / bataiTotalSpendForPct.toDouble()) * 100.0 else 0.0
            CategorySpendSummary(
                categoryCode = cat.code,
                labelEn = cat.labelEn,
                labelMr = cat.labelMr,
                emoji = cat.emoji,
                amountPaise = amt,
                percentageOfTotal = pct
            )
        }.sortedWith(compareByDescending<CategorySpendSummary> { it.amountPaise }.thenBy { it.labelEn })

        val bataiFarmsOwnerSharePaise = bataiSummaries.sumOf { it.ownerRevenueSharePaise - it.ownerExpenseResponsibilityPaise }
        val bataiFarmsPartnerSharePaise = bataiSummaries.sumOf { it.partnerRevenueSharePaise - it.partnerExpenseResponsibilityPaise }
        val bataiFarmsFamilyLabourCreditPaise = bataiSummaries.sumOf { it.partnerFamilyLabourOutstandingPaise }
        val bataiFarmsNetSettlementPaise = bataiSummaries.sumOf { it.settlementBalancePaise }

        // --- Buyer Receivables Breakdown ---
        val buyerMap = hashMapOf<String, BuyerReceivablesSummary>()
        for (sale in filteredSales) {
            val bId = sale.buyerId ?: sale.buyerName.ifBlank { "Unregistered Buyer" }
            val existing = buyerMap[bId]
            if (existing == null) {
                val b = buyers.firstOrNull { it.id == bId }
                buyerMap[bId] = BuyerReceivablesSummary(
                    buyerId = bId,
                    buyerName = sale.buyerName.ifBlank { b?.name ?: "Market Trader" },
                    phone = b?.phone ?: "",
                    totalSalesAmountPaise = sale.totalAmountPaise,
                    amountReceivedPaise = sale.amountReceivedPaise,
                    balanceDuePaise = sale.balanceDuePaise
                )
            } else {
                buyerMap[bId] = existing.copy(
                    totalSalesAmountPaise = existing.totalSalesAmountPaise + sale.totalAmountPaise,
                    amountReceivedPaise = existing.amountReceivedPaise + sale.amountReceivedPaise,
                    balanceDuePaise = existing.balanceDuePaise + sale.balanceDuePaise
                )
            }
        }

        return CompleteFinancialReportData(
            totalExpensesPaise = totalExpensesPaise,
            allocatedCropExpensesPaise = allocatedExpensesPaise,
            unallocatedExpensesPaise = unallocatedExpensesPaise,
            totalLabourCostPaise = totalLabourCostPaise,
            partnerFamilyLabourEarningsPaise = partnerFamilyLabourEarningsPaise,
            partnerFamilyLabourPaidPaise = partnerFamilyLabourPaidPaise,
            ownerFamilyLabourEarningsPaise = ownerFamilyLabourEarningsPaise,
            ownerFamilyLabourPaidPaise = ownerFamilyLabourPaidPaise,
            labourCashPayoutPaise = labourCashPayoutPaise,
            totalIrrigationCostPaise = totalIrrigationCostPaise,
            totalCostPaise = totalCostPaise,
            grossSalesPaise = grossSalesPaise,
            salesDeductionsPaise = 0L,
            netSalesPaise = netSalesPaise,
            cashReceivedPaise = cashReceivedPaise,
            outstandingReceivablesPaise = outstandingReceivablesPaise,
            inventoryPurchaseValuePaise = inventoryPurchaseValuePaise,
            inventoryConsumedValuePaise = inventoryConsumedValuePaise,
            inventoryRemainingValuePaise = inventoryRemainingValuePaise,
            netProfitPaise = netProfitPaise,
            overallRoiPercentage = overallRoiPercentage,
            ownerFarmsIncomePaise = ownerFarmsIncomePaise,
            ownerFarmsExpensePaise = ownerFarmsExpensePaise,
            ownerFarmsNetProfitPaise = ownerFarmsNetProfitPaise,
            bataiFarmsIncomePaise = bataiFarmsIncomePaise,
            bataiFarmsExpensePaise = bataiFarmsExpensePaise,
            bataiFarmsOwnerSharePaise = bataiFarmsOwnerSharePaise,
            bataiFarmsPartnerSharePaise = bataiFarmsPartnerSharePaise,
            bataiFarmsFamilyLabourCreditPaise = bataiFarmsFamilyLabourCreditPaise,
            bataiFarmsNetSettlementPaise = bataiFarmsNetSettlementPaise,
            cropSummaries = cropSummaries,
            ownedCropSummaries = ownedCropSummaries,
            bataiCropSummaries = bataiCropSummaries,
            plotSummaries = plotSummaries,
            ownedPlotSummaries = ownedPlotSummaries,
            bataiPlotSummaries = bataiPlotSummaries,
            bataiSummaries = bataiSummaries,
            buyerSummaries = buyerMap.values.sortedByDescending { it.balanceDuePaise },
            costCategoryChart = costCategoryChart,
            monthlyTrendChart = monthlyTrendChart,
            farmCostChart = farmCostChart,
            ownedCategoryBreakdown = ownedCategoryBreakdown,
            bataiCategoryBreakdown = bataiCategoryBreakdown,
            workerEarningsBreakdown = workerEarningsBreakdown
        )
    }

    private fun Expense.isLabourPayoutRecord(): Boolean {
        if (isLabourPayout) return true
        if (categoryEnum != com.example.data.model.expense.ExpenseCategory.LABOUR) return false
        return description.startsWith("Labour Advance:", ignoreCase = true) ||
            description.startsWith("Wage Settlement:", ignoreCase = true)
    }

    private fun LabourAttendance.isFamilyLabourRecord(): Boolean =
        isFamilyLabour || isBataiFamilyMember || isPartnerFamilyLabour || isUnpaidFamilyLabour || workerType.equals("FAMILY_LABOUR", ignoreCase = true)

    private fun LabourAttendance.isPartnerFamilyLabourRecord(): Boolean =
        isBataiFamilyMember || isPartnerFamilyLabour || payerType.equals("PARTNER_FAMILY", ignoreCase = true)
}
