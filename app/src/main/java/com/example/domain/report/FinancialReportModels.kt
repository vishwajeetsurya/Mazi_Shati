package com.example.domain.report

import com.example.data.model.batai.BataiAgreement
import com.example.data.model.expense.Expense
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.Sale
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.inventory.InventoryTransaction
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.Worker

data class ReportFilterState(
    val selectedFarmId: String? = null,
    val selectedPlotId: String? = null,
    val selectedSessionId: String? = null,
    val selectedCropId: String? = null,
    val startDateMillis: Long? = null,
    val endDateMillis: Long? = null,
    val managementType: String? = null // null, "OWNER_MANAGED", "PARTNER_MANAGED"
)

data class CropFinancialSummary(
    val cropId: String,
    val cropName: String,
    val farmName: String,
    val plotName: String?,
    val allocatedAreaAcres: Double,
    val allocatedExpensePaise: Long,
    val labourCostPaise: Long,
    val totalCostPaise: Long,
    val totalHarvestQuantity: Double,
    val harvestUnit: String,
    val totalSalesQuantity: Double,
    val grossRevenuePaise: Long,
    val netProfitPaise: Long,
    val profitPerAcreRupees: Double?,
    val roiPercentage: Double?,
    val isBataiManaged: Boolean = false
) {
    val allocatedExpenseRupees: Double get() = allocatedExpensePaise / 100.0
    val labourCostRupees: Double get() = labourCostPaise / 100.0
    val totalCostRupees: Double get() = totalCostPaise / 100.0
    val grossRevenueRupees: Double get() = grossRevenuePaise / 100.0
    val netProfitRupees: Double get() = netProfitPaise / 100.0
}

data class PlotFinancialSummary(
    val plotId: String,
    val plotName: String,
    val farmName: String,
    val totalAreaAcres: Double,
    val cropCount: Int,
    val cropNames: List<String>,
    val totalCostPaise: Long,
    val grossRevenuePaise: Long,
    val netProfitPaise: Long,
    val profitPerAcreRupees: Double?,
    val isBataiManaged: Boolean = false
) {
    val totalCostRupees: Double get() = totalCostPaise / 100.0
    val grossRevenueRupees: Double get() = grossRevenuePaise / 100.0
    val netProfitRupees: Double get() = netProfitPaise / 100.0
}

data class BataiReportSummary(
    val agreementId: String,
    val partnerName: String,
    val farmName: String,
    val profitMethodLabel: String,
    val ownerProfitPercentage: Double,
    val partnerProfitPercentage: Double,
    val ownerRevenueSharePaise: Long,
    val partnerRevenueSharePaise: Long,
    val ownerRevenueCashReceivedPaise: Long = 0L,
    val partnerRevenueCashReceivedPaise: Long = 0L,
    val ownerCollectedPartnerRevenuePaise: Long = 0L,
    val partnerCollectedOwnerRevenuePaise: Long = 0L,
    val ownerExpenseResponsibilityPaise: Long,
    val partnerExpenseResponsibilityPaise: Long,
    val ownerActualPaidPaise: Long,
    val partnerActualPaidPaise: Long,
    val ownerPaidOnBehalfOfPartnerPaise: Long = 0L,
    val partnerPaidOnBehalfOfOwnerPaise: Long = 0L,
    val partnerFamilyLabourIncomePaise: Long = 0L,
    val partnerFamilyLabourOnOwnerFarmsPaise: Long = 0L,
    val partnerFamilyLabourOnBataiFarmsPaise: Long = 0L,
    val partnerFamilyLabourPaidPaise: Long = 0L,
    val partnerFamilyLabourOutstandingPaise: Long = 0L,
    val ownerFamilyLabourIncomePaise: Long = 0L,
    val ownerFamilyLabourPaidPaise: Long = 0L,
    val ownerFamilyLabourOutstandingPaise: Long = 0L,
    val ownerLabourAdvancePaise: Long = 0L,
    val partnerLabourAdvancePaise: Long = 0L,
    val ownerAdvancesToPartnerPaise: Long = 0L,
    // Section A — Bataidar Farming Profit (Pure Crop P&L)
    val partnerNetCropProfitPaise: Long = 0L,
    val partnerTotalCombinedProfitPaise: Long = 0L,
    // Section B — Final Cash Settlement After Stock Sales (Positive = Owner pays Bataidar; Negative = Bataidar owes Owner)
    val finalStockSaleSettlementPayableToPartnerPaise: Long = 0L,
    val applicablePlotNames: List<String> = emptyList(),
    val settlementBalancePaise: Long, // Positive = Partner owes Owner; Negative = Owner owes Partner
    val isRuleConfigured: Boolean = true,
    val unconfiguredExpensesCount: Int = 0,
    val settlementNoteEn: String,
    val settlementNoteMr: String
) {
    val ownerRevenueShareRupees: Double get() = ownerRevenueSharePaise / 100.0
    val partnerRevenueShareRupees: Double get() = partnerRevenueSharePaise / 100.0
    val ownerExpenseResponsibilityRupees: Double get() = ownerExpenseResponsibilityPaise / 100.0
    val partnerExpenseResponsibilityRupees: Double get() = partnerExpenseResponsibilityPaise / 100.0
    val ownerActualPaidRupees: Double get() = ownerActualPaidPaise / 100.0
    val partnerActualPaidRupees: Double get() = partnerActualPaidPaise / 100.0
    val ownerPaidOnBehalfOfPartnerRupees: Double get() = ownerPaidOnBehalfOfPartnerPaise / 100.0
    val partnerPaidOnBehalfOfOwnerRupees: Double get() = partnerPaidOnBehalfOfOwnerPaise / 100.0
    val partnerFamilyLabourIncomeRupees: Double get() = partnerFamilyLabourIncomePaise / 100.0
    val partnerFamilyLabourOnOwnerFarmsRupees: Double get() = partnerFamilyLabourOnOwnerFarmsPaise / 100.0
    val partnerFamilyLabourOnBataiFarmsRupees: Double get() = partnerFamilyLabourOnBataiFarmsPaise / 100.0
    val partnerFamilyLabourPaidRupees: Double get() = partnerFamilyLabourPaidPaise / 100.0
    val partnerFamilyLabourOutstandingRupees: Double get() = partnerFamilyLabourOutstandingPaise / 100.0
    val ownerFamilyLabourIncomeRupees: Double get() = ownerFamilyLabourIncomePaise / 100.0
    val ownerFamilyLabourPaidRupees: Double get() = ownerFamilyLabourPaidPaise / 100.0
    val ownerFamilyLabourOutstandingRupees: Double get() = ownerFamilyLabourOutstandingPaise / 100.0
    val ownerAdvancesToPartnerRupees: Double get() = ownerAdvancesToPartnerPaise / 100.0
    val partnerNetCropProfitRupees: Double get() = partnerNetCropProfitPaise / 100.0
    val partnerTotalCombinedProfitRupees: Double get() = partnerTotalCombinedProfitPaise / 100.0
    val finalStockSaleSettlementPayableToPartnerRupees: Double get() = finalStockSaleSettlementPayableToPartnerPaise / 100.0
    val settlementBalanceRupees: Double get() = settlementBalancePaise / 100.0
}

/**
 * Category-wise spending breakdown for all 16 activity categories with rupee amount and % of total spend.
 */
data class CategorySpendSummary(
    val categoryCode: String,
    val labelEn: String,
    val labelMr: String,
    val emoji: String,
    val amountPaise: Long,
    val percentageOfTotal: Double
) {
    val amountRupees: Double get() = amountPaise / 100.0
}

/**
 * Worker / Labour earnings summary across ALL labour types (Daily Wage, Monthly/Contract, Bataidar Family)
 * and across ALL farms (Owned Farms + Shared/Batai Farms).
 */
data class WorkerEarningsSummary(
    val workerId: String,
    val workerName: String,
    val workerTypeLabelEn: String,
    val workerTypeLabelMr: String,
    val isBataiFamilyMember: Boolean,
    val ownedFarmsEarnedPaise: Long,
    val bataiFarmsEarnedPaise: Long,
    val totalEarnedPaise: Long,
    val amountPaidPaise: Long,
    val balanceDuePaise: Long
) {
    val ownedFarmsEarnedRupees: Double get() = ownedFarmsEarnedPaise / 100.0
    val bataiFarmsEarnedRupees: Double get() = bataiFarmsEarnedPaise / 100.0
    val totalEarnedRupees: Double get() = totalEarnedPaise / 100.0
    val amountPaidRupees: Double get() = amountPaidPaise / 100.0
    val balanceDueRupees: Double get() = balanceDuePaise / 100.0
}

data class BuyerReceivablesSummary(
    val buyerId: String,
    val buyerName: String,
    val phone: String,
    val totalSalesAmountPaise: Long,
    val amountReceivedPaise: Long,
    val balanceDuePaise: Long
) {
    val totalSalesAmountRupees: Double get() = totalSalesAmountPaise / 100.0
    val amountReceivedRupees: Double get() = amountReceivedPaise / 100.0
    val balanceDueRupees: Double get() = balanceDuePaise / 100.0
}

data class FinancialCategoryChartPoint(
    val category: String,
    val label: String,
    val amountPaise: Long,
    val series: String? = null
)

data class FinancialMonthChartPoint(
    val monthStartMillis: Long,
    val monthLabel: String,
    val revenuePaise: Long,
    val costPaise: Long,
    val netPaise: Long = revenuePaise - costPaise
)

data class CompleteFinancialReportData(
    val totalExpensesPaise: Long = 0L,
    val allocatedCropExpensesPaise: Long = 0L,
    val unallocatedExpensesPaise: Long = 0L,
    val totalLabourCostPaise: Long = 0L,
    val partnerFamilyLabourEarningsPaise: Long = 0L,
    val partnerFamilyLabourPaidPaise: Long = 0L,
    val ownerFamilyLabourEarningsPaise: Long = 0L,
    val ownerFamilyLabourPaidPaise: Long = 0L,
    val labourCashPayoutPaise: Long = 0L,
    val totalIrrigationCostPaise: Long = 0L,
    val totalCostPaise: Long = 0L,
    val grossSalesPaise: Long = 0L,
    val salesDeductionsPaise: Long = 0L,
    val netSalesPaise: Long = 0L,
    val cashReceivedPaise: Long = 0L,
    val outstandingReceivablesPaise: Long = 0L,
    val inventoryPurchaseValuePaise: Long = 0L,
    val inventoryConsumedValuePaise: Long = 0L,
    val inventoryRemainingValuePaise: Long = 0L,
    val netProfitPaise: Long = 0L,
    val overallRoiPercentage: Double? = null,
    // Strict Owner Farms vs Batai Farms separation
    val ownerFarmsIncomePaise: Long = 0L,
    val ownerFarmsExpensePaise: Long = 0L,
    val ownerFarmsNetProfitPaise: Long = 0L,
    val bataiFarmsIncomePaise: Long = 0L,
    val bataiFarmsExpensePaise: Long = 0L,
    val bataiFarmsOwnerSharePaise: Long = 0L,
    val bataiFarmsPartnerSharePaise: Long = 0L,
    val bataiFarmsFamilyLabourCreditPaise: Long = 0L,
    val bataiFarmsNetSettlementPaise: Long = 0L,
    val cropSummaries: List<CropFinancialSummary> = emptyList(),
    val ownedCropSummaries: List<CropFinancialSummary> = emptyList(),
    val bataiCropSummaries: List<CropFinancialSummary> = emptyList(),
    val plotSummaries: List<PlotFinancialSummary> = emptyList(),
    val ownedPlotSummaries: List<PlotFinancialSummary> = emptyList(),
    val bataiPlotSummaries: List<PlotFinancialSummary> = emptyList(),
    val bataiSummaries: List<BataiReportSummary> = emptyList(),
    val buyerSummaries: List<BuyerReceivablesSummary> = emptyList(),
    val costCategoryChart: List<FinancialCategoryChartPoint> = emptyList(),
    val monthlyTrendChart: List<FinancialMonthChartPoint> = emptyList(),
    val farmCostChart: List<FinancialCategoryChartPoint> = emptyList(),
    val ownedCategoryBreakdown: List<CategorySpendSummary> = emptyList(),
    val bataiCategoryBreakdown: List<CategorySpendSummary> = emptyList(),
    val workerEarningsBreakdown: List<WorkerEarningsSummary> = emptyList()
) {
    val totalExpensesRupees: Double get() = totalExpensesPaise / 100.0
    val allocatedCropExpensesRupees: Double get() = allocatedCropExpensesPaise / 100.0
    val unallocatedExpensesRupees: Double get() = unallocatedExpensesPaise / 100.0
    val totalLabourCostRupees: Double get() = totalLabourCostPaise / 100.0
    val partnerFamilyLabourEarningsRupees: Double get() = partnerFamilyLabourEarningsPaise / 100.0
    val partnerFamilyLabourPaidRupees: Double get() = partnerFamilyLabourPaidPaise / 100.0
    val ownerFamilyLabourEarningsRupees: Double get() = ownerFamilyLabourEarningsPaise / 100.0
    val ownerFamilyLabourPaidRupees: Double get() = ownerFamilyLabourPaidPaise / 100.0
    val labourCashPayoutRupees: Double get() = labourCashPayoutPaise / 100.0
    val totalIrrigationCostRupees: Double get() = totalIrrigationCostPaise / 100.0
    val totalCostRupees: Double get() = totalCostPaise / 100.0
    val grossSalesRupees: Double get() = grossSalesPaise / 100.0
    val salesDeductionsRupees: Double get() = salesDeductionsPaise / 100.0
    val netSalesRupees: Double get() = netSalesPaise / 100.0
    val cashReceivedRupees: Double get() = cashReceivedPaise / 100.0
    val outstandingReceivablesRupees: Double get() = outstandingReceivablesPaise / 100.0
    val inventoryPurchaseValueRupees: Double get() = inventoryPurchaseValuePaise / 100.0
    val inventoryConsumedValueRupees: Double get() = inventoryConsumedValuePaise / 100.0
    val inventoryRemainingValueRupees: Double get() = inventoryRemainingValuePaise / 100.0
    val netProfitRupees: Double get() = netProfitPaise / 100.0
    val ownerFarmsIncomeRupees: Double get() = ownerFarmsIncomePaise / 100.0
    val ownerFarmsExpenseRupees: Double get() = ownerFarmsExpensePaise / 100.0
    val ownerFarmsNetProfitRupees: Double get() = ownerFarmsNetProfitPaise / 100.0
    val bataiFarmsIncomeRupees: Double get() = bataiFarmsIncomePaise / 100.0
    val bataiFarmsExpenseRupees: Double get() = bataiFarmsExpensePaise / 100.0
    val bataiFarmsOwnerShareRupees: Double get() = bataiFarmsOwnerSharePaise / 100.0
    val bataiFarmsPartnerShareRupees: Double get() = bataiFarmsPartnerSharePaise / 100.0
    val bataiFarmsFamilyLabourCreditRupees: Double get() = bataiFarmsFamilyLabourCreditPaise / 100.0
    val bataiFarmsNetSettlementRupees: Double get() = bataiFarmsNetSettlementPaise / 100.0
}
