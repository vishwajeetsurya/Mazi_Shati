package com.example.domain.report

import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.Expense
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
import com.example.data.model.batai.ProfitSharingMethod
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
        labourPayouts: List<LabourPayout> = emptyList()
    ): CompleteFinancialReportData {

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

            if (filter.managementType != null) {
                val farm = farms.firstOrNull { it.id == exp.farmId }
                if (farm != null && farm.managementType != filter.managementType) return@filter false
            }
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

            if (filter.managementType != null) {
                val farm = farms.firstOrNull { it.id == att.farmId }
                if (farm != null && farm.managementType != filter.managementType) return@filter false
            }
            true
        }

        val filteredPayouts = labourPayouts.filter { payout ->
            if (payout.isVoided) return@filter false
            if (filter.selectedFarmId != null && payout.farmId != filter.selectedFarmId) return@filter false
            if (filter.startDateMillis != null && payout.payoutDateMillis < filter.startDateMillis) return@filter false
            if (filter.endDateMillis != null && payout.payoutDateMillis > filter.endDateMillis) return@filter false
            if (filter.managementType != null) {
                val farm = farms.firstOrNull { it.id == payout.farmId }
                if (farm != null && farm.managementType != filter.managementType) return@filter false
            }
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

            if (filter.managementType != null) {
                val farm = farms.firstOrNull { it.id == sale.farmId }
                if (farm != null && farm.managementType != filter.managementType) return@filter false
            }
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
        val partnerFamilyLabourEarningsPaise = filteredAttendances
            .filter { it.isPartnerFamilyLabourRecord() }
            .sumOf { it.earnedAmountPaise }
        val ownerFamilyLabourEarningsPaise = filteredAttendances
            .filter { it.isFamilyLabourRecord() && !it.isPartnerFamilyLabourRecord() }
            .sumOf { it.earnedAmountPaise }
        val partnerFamilyWorkerIds = filteredAttendances
            .filter { it.isPartnerFamilyLabourRecord() }
            .map { it.workerId }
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
        val farmCostChart = FinancialChartDataEngine.farmCosts(
            farms = farms,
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

        // --- Crop-Level Breakdown ---
        val relevantCrops = sessionCrops.filter { crop ->
            if (!crop.isArchived) {
                if (filter.selectedFarmId != null && crop.farmId != filter.selectedFarmId) return@filter false
                if (filter.selectedPlotId != null && crop.plotId != filter.selectedPlotId) return@filter false
                if (filter.selectedSessionId != null && crop.sessionId != filter.selectedSessionId) return@filter false
                if (filter.selectedCropId != null && crop.id != filter.selectedCropId && crop.cropId != filter.selectedCropId) return@filter false
                true
            } else false
        }

        val cropSummaries = relevantCrops.map { crop ->
            val cId = crop.id.ifBlank { crop.cropId }
            val cropFarm = farms.firstOrNull { it.id == crop.farmId }
            val cropPlot = plots.firstOrNull { it.id == crop.plotId }

            // Direct & shared allocated expenses + inventory consumption CropCostAllocations for this crop
            val directAllocatedExpense = accountingExpenses.sumOf { exp ->
                exp.cropAllocations.filter { it.cropId == cId || it.cropId == crop.cropId }
                    .sumOf { it.allocatedAmountPaise }
            }
            val consumedStockAllocatedCost = filteredInventoryAllocations
                .filter { it.cropId == cId || it.cropId == crop.cropId }
                .sumOf { it.allocatedCostPaise }

            val cropAllocatedExpense = directAllocatedExpense + consumedStockAllocatedCost

            // Labour cost for this crop
            val cropLabourCost = filteredAttendances.filter { it.cropId == cId || it.cropId == crop.cropId }
                .sumOf { it.earnedAmountPaise }

            val totalCropCost = cropAllocatedExpense + cropLabourCost

            // Harvest quantity
            val cropHarvests = filteredHarvests.filter { it.cropId == cId || it.cropId == crop.cropId }
            val totalHarvestQty = cropHarvests.sumOf {
                ProduceUnit.convert(it.quantity, it.unitEnum, ProduceUnit.QUINTAL)
            }

            // Sales quantity & revenue
            val cropSales = filteredSales.filter { it.cropId == cId || it.cropId == crop.cropId }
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

            CropFinancialSummary(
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
                roiPercentage = cropRoi
            )
        }

        // --- Plot-Level Breakdown ---
        val relevantPlots = plots.filter { plot ->
            if (!plot.isArchived) {
                if (filter.selectedFarmId != null && plot.farmId != filter.selectedFarmId) return@filter false
                if (filter.selectedPlotId != null && plot.id != filter.selectedPlotId) return@filter false
                true
            } else false
        }

        val plotSummaries = relevantPlots.mapNotNull { plot ->
            val plotCrops = cropSummaries.filter { cs ->
                cs.plotName == plot.name || sessionCrops.any { sc -> sc.plotId == plot.id && (sc.id == cs.cropId || sc.cropId == cs.cropId) }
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
                profitPerAcreRupees = profitPerAcre
            )
        }

        // --- Batai Summaries (Using `paidBy` and `allocatedResponsibility` without double-counting) ---
        val relevantBataiAgreements = bataiAgreements.filter { ag ->
            if (!ag.isArchived) {
                if (filter.selectedFarmId != null && ag.farmId != filter.selectedFarmId) return@filter false
                true
            } else false
        }

        val bataiSummaries = relevantBataiAgreements.map { ag ->
            val agFarm = farms.firstOrNull { it.id == ag.farmId }

            val agSales = filteredSales.filter { sale ->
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

            val agExpenses = accountingExpenses.filter { exp ->
                if (exp.farmId != ag.farmId) return@filter false

                if (ag.scopeEnum == com.example.data.model.batai.AssignmentScope.SELECTED_PLOTS && exp.plotId != null) {
                    if (!ag.applicablePlotIds.contains(exp.plotId)) return@filter false
                }

                if (exp.expenseDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && exp.expenseDateMillis > ag.effectiveEndDateMillis) return@filter false

                true
            }

            val agLabourAttendances = filteredAttendances.filter { attendance ->
                if (attendance.farmId != ag.farmId) return@filter false
                if (ag.scopeEnum == com.example.data.model.batai.AssignmentScope.SELECTED_PLOTS &&
                    attendance.plotId != null && !ag.applicablePlotIds.contains(attendance.plotId)
                ) return@filter false
                if (attendance.workDateMillis < ag.effectiveStartDateMillis) return@filter false
                if (ag.effectiveEndDateMillis != null && attendance.workDateMillis > ag.effectiveEndDateMillis) return@filter false
                true
            }

            val agLabourPayouts = filteredPayouts.filter { payout ->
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
                val expenseRule = ag.getRuleForCategory(exp.categoryEnum.bataiWorkCategory)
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

            val partnerFamilyAttendances = agLabourAttendances.filter { it.isPartnerFamilyLabourRecord() }
            val ownerFamilyAttendances = agLabourAttendances
                .filter { it.isFamilyLabourRecord() && !it.isPartnerFamilyLabourRecord() }
            val partnerFamilyLabourIncome = partnerFamilyAttendances
                .sumOf { it.earnedAmountPaise }
            val ownerFamilyLabourIncome = ownerFamilyAttendances.sumOf { it.earnedAmountPaise }
            val partnerFamilyWorkerIdsForAgreement = partnerFamilyAttendances.map { it.workerId }.toSet()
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

            val partnerFamilyLabourPaid = agLabourPayouts
                .filter { it.isPartnerFamilyLabour || it.workerId in partnerFamilyWorkerIdsForAgreement }
                .sumOf { it.amountPaise }
            val ownerFamilyLabourPaid = agLabourPayouts
                .filter { (it.isFamilyLabour || it.workerId in ownerFamilyWorkerIdsForAgreement) &&
                    !it.isPartnerFamilyLabour && it.workerId !in partnerFamilyWorkerIdsForAgreement
                }
                .sumOf { it.amountPaise }

            // Settlement Balance calculation:
            // settlementBalance > 0: Partner owes Owner
            // settlementBalance < 0: Owner owes Partner (reimburses Bataidar for Owner's share)
            val settlementBalance = BataiSettlementEngine.signedBalancePaise(
                ownerPaidPartnerExpensePaise = ownerPaidOnBehalfOfPartner,
                partnerPaidOwnerExpensePaise = partnerPaidOnBehalfOfOwner,
                ownerCollectedPartnerRevenuePaise = ownerCollectedPartnerRevenue,
                partnerCollectedOwnerRevenuePaise = partnerCollectedOwnerRevenue
            )
            val isConfigured = unconfiguredCount == 0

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
                partnerFamilyLabourPaidPaise = partnerFamilyLabourPaid,
                partnerFamilyLabourOutstandingPaise = (partnerFamilyLabourIncome - partnerFamilyLabourPaid).coerceAtLeast(0L),
                ownerFamilyLabourIncomePaise = ownerFamilyLabourIncome,
                ownerFamilyLabourPaidPaise = ownerFamilyLabourPaid,
                ownerFamilyLabourOutstandingPaise = (ownerFamilyLabourIncome - ownerFamilyLabourPaid).coerceAtLeast(0L),
                ownerLabourAdvancePaise = ownerLabourAdvance,
                partnerLabourAdvancePaise = partnerLabourAdvance,
                settlementBalancePaise = settlementBalance,
                isRuleConfigured = isConfigured,
                unconfiguredExpensesCount = unconfiguredCount,
                settlementNoteEn = noteEn,
                settlementNoteMr = noteMr
            )
        }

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
            cropSummaries = cropSummaries,
            plotSummaries = plotSummaries,
            bataiSummaries = bataiSummaries,
            buyerSummaries = buyerMap.values.sortedByDescending { it.balanceDuePaise },
            costCategoryChart = costCategoryChart,
            monthlyTrendChart = monthlyTrendChart,
            farmCostChart = farmCostChart
        )
    }

    private fun Expense.isLabourPayoutRecord(): Boolean {
        if (isLabourPayout) return true
        if (categoryEnum != com.example.data.model.expense.ExpenseCategory.LABOUR) return false
        return description.startsWith("Labour Advance:", ignoreCase = true) ||
            description.startsWith("Wage Settlement:", ignoreCase = true)
    }

    private fun LabourAttendance.isFamilyLabourRecord(): Boolean =
        isFamilyLabour || isPartnerFamilyLabour || isUnpaidFamilyLabour || workerType.equals("FAMILY_LABOUR", ignoreCase = true)

    private fun LabourAttendance.isPartnerFamilyLabourRecord(): Boolean =
        isPartnerFamilyLabour || payerType.equals("PARTNER_FAMILY", ignoreCase = true)
}
