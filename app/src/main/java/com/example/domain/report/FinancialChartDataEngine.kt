package com.example.domain.report

import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.farm.Farm
import com.example.data.model.harvest.Sale
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.labour.LabourAttendance
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/** Builds chart values from the already-filtered ledger records used by the financial report. */
object FinancialChartDataEngine {
    fun costCategories(
        expenses: List<Expense>,
        attendances: List<LabourAttendance>,
        standaloneIrrigationCostPaise: Long
    ): List<FinancialCategoryChartPoint> {
        data class CategoryBucket(val id: String, val label: String, var amountPaise: Long = 0L)
        val totals = linkedMapOf<String, CategoryBucket>()

        fun add(id: String, label: String, amount: Long) {
            if (amount == 0L) return
            val bucket = totals.getOrPut(id) { CategoryBucket(id, label, 0L) }
            bucket.amountPaise += amount
        }

        expenses.forEach { expense ->
            val category = expense.categoryEnum
            val customLabel = expense.customCategoryName.trim()
            if (category == ExpenseCategory.CUSTOM && customLabel.isNotBlank()) {
                val customKey = "CUSTOM:${customLabel.uppercase(Locale.US)}"
                add(customKey, customLabel, expense.amountPaise)
            } else {
                add(category.name, category.labelEn, expense.amountPaise)
            }
        }
        val labour = attendances.sumOf { it.earnedAmountPaise }
        if (labour != 0L) {
            add(ExpenseCategory.LABOUR.name, ExpenseCategory.LABOUR.labelEn, labour)
        }
        if (standaloneIrrigationCostPaise != 0L) {
            add(ExpenseCategory.IRRIGATION.name, ExpenseCategory.IRRIGATION.labelEn, standaloneIrrigationCostPaise)
        }
        return totals.values
            .filter { it.amountPaise != 0L }
            .sortedByDescending { it.amountPaise }
            .map { bucket ->
                FinancialCategoryChartPoint(bucket.id, bucket.label, bucket.amountPaise)
            }
    }

    fun monthlyTrend(
        expenses: List<Expense>,
        attendances: List<LabourAttendance>,
        sales: List<Sale>,
        irrigationRecords: List<IrrigationRecord>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<FinancialMonthChartPoint> {
        data class MonthTotal(var revenue: Long = 0L, var cost: Long = 0L)
        val totals = sortedMapOf<YearMonth, MonthTotal>()
        fun monthFor(millis: Long) = YearMonth.from(Instant.ofEpochMilli(millis).atZone(zoneId))
        fun bucket(millis: Long) = totals.getOrPut(monthFor(millis)) { MonthTotal() }

        expenses.forEach { bucket(it.expenseDateMillis).cost += it.amountPaise }
        attendances.forEach { bucket(it.workDateMillis).cost += it.earnedAmountPaise }
        sales.forEach { bucket(it.saleDateMillis).revenue += it.totalAmountPaise }
        irrigationRecords.filter { it.linkedExpenseId.isNullOrBlank() }.forEach {
            bucket(it.irrigationDateMillis).cost += it.costAmountPaise
        }

        return totals.map { (month, amount) ->
            FinancialMonthChartPoint(
                monthStartMillis = month.atDay(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                monthLabel = String.format(Locale.US, "%04d-%02d", month.year, month.monthValue),
                revenuePaise = amount.revenue,
                costPaise = amount.cost
            )
        }
    }

    fun farmCosts(
        farms: List<Farm>,
        expenses: List<Expense>,
        attendances: List<LabourAttendance>,
        irrigationRecords: List<IrrigationRecord>
    ): List<FinancialCategoryChartPoint> {
        val totals = mutableMapOf<String, Long>()
        expenses.forEach { expense -> totals[expense.farmId] = (totals[expense.farmId] ?: 0L) + expense.amountPaise }
        attendances.forEach { attendance -> totals[attendance.farmId] = (totals[attendance.farmId] ?: 0L) + attendance.earnedAmountPaise }
        irrigationRecords.filter { it.linkedExpenseId.isNullOrBlank() }.forEach { irrigation ->
            totals[irrigation.farmId] = (totals[irrigation.farmId] ?: 0L) + irrigation.costAmountPaise
        }
        return farms.filterNot { it.isArchived }
            .mapNotNull { farm ->
                val value = totals[farm.id] ?: return@mapNotNull null
                if (value == 0L) return@mapNotNull null
                FinancialCategoryChartPoint(farm.id, farm.farmName, value)
            }
            .sortedByDescending { it.amountPaise }
    }

    fun cropProfit(crops: List<CropFinancialSummary>): List<FinancialCategoryChartPoint> =
        crops.sortedByDescending { it.netProfitPaise }.map {
            FinancialCategoryChartPoint(it.cropId, it.cropName, it.netProfitPaise, "Crop")
        }

    fun bataiRevenueShares(summaries: List<BataiReportSummary>): List<FinancialCategoryChartPoint> =
        summaries.flatMap { summary ->
            listOf(
                FinancialCategoryChartPoint("${summary.agreementId}:OWNER", "${summary.partnerName} · Owner", summary.ownerRevenueSharePaise, "Owner"),
                FinancialCategoryChartPoint("${summary.agreementId}:PARTNER", "${summary.partnerName} · Partner", summary.partnerRevenueSharePaise, "Partner")
            )
        }

    fun bataiResponsibilityComparison(summaries: List<BataiReportSummary>): List<FinancialCategoryChartPoint> =
        summaries.flatMap { summary ->
            listOf(
                FinancialCategoryChartPoint("${summary.agreementId}:OWNER:RESP", "${summary.partnerName} · Owner responsibility", summary.ownerExpenseResponsibilityPaise, "Owner"),
                FinancialCategoryChartPoint("${summary.agreementId}:OWNER:PAID", "${summary.partnerName} · Owner paid", summary.ownerActualPaidPaise, "Owner"),
                FinancialCategoryChartPoint("${summary.agreementId}:PARTNER:RESP", "${summary.partnerName} · Partner responsibility", summary.partnerExpenseResponsibilityPaise, "Partner"),
                FinancialCategoryChartPoint("${summary.agreementId}:PARTNER:PAID", "${summary.partnerName} · Partner paid", summary.partnerActualPaidPaise, "Partner")
            )
        }
}
