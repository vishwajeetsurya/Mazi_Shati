package com.example

import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.farm.Farm
import com.example.data.model.harvest.Sale
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.labour.LabourAttendance
import com.example.domain.report.BataiReportSummary
import com.example.domain.report.CropFinancialSummary
import com.example.domain.report.FinancialChartDataEngine
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialChartDataEngineTest {
    private fun date(year: Int, month: Int, day: Int) =
        LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun costCategoryChartReconcilesExpensesLabourAndStandaloneIrrigation() {
        val chart = FinancialChartDataEngine.costCategories(
            expenses = listOf(
                Expense(category = ExpenseCategory.FERTILIZER.name, amountPaise = 10_000L),
                Expense(category = ExpenseCategory.IRRIGATION.name, amountPaise = 5_000L)
            ),
            attendances = listOf(LabourAttendance(earnedAmountPaise = 6_000L)),
            standaloneIrrigationCostPaise = 2_000L
        )
        assertEquals(3, chart.size)
        assertEquals(10_000L, chart.first().amountPaise)
        assertEquals(7_000L, chart.single { it.category == ExpenseCategory.IRRIGATION.name }.amountPaise)
        assertEquals(23_000L, chart.sumOf { it.amountPaise })
    }

    @Test
    fun monthlyChartGroupsLedgerByMonthAndDoesNotDoubleCountLinkedIrrigation() {
        val chart = FinancialChartDataEngine.monthlyTrend(
            expenses = listOf(Expense(expenseDateMillis = date(2026, 1, 5), amountPaise = 10_000L)),
            attendances = listOf(LabourAttendance(workDateMillis = date(2026, 1, 7), earnedAmountPaise = 5_000L)),
            sales = listOf(Sale(saleDateMillis = date(2026, 2, 2), totalAmountPaise = 30_000L)),
            irrigationRecords = listOf(
                IrrigationRecord(irrigationDateMillis = date(2026, 1, 9), costAmountPaise = 2_000L),
                IrrigationRecord(irrigationDateMillis = date(2026, 1, 10), costAmountPaise = 9_000L, linkedExpenseId = "expense-1")
            ),
            zoneId = ZoneOffset.UTC
        )
        assertEquals(listOf("2026-01", "2026-02"), chart.map { it.monthLabel })
        assertEquals(17_000L, chart[0].costPaise)
        assertEquals(0L, chart[0].revenuePaise)
        assertEquals(30_000L, chart[1].revenuePaise)
        assertEquals(30_000L, chart[1].netPaise)
    }

    @Test
    fun farmCostComparisonUsesEachFarmLedgerAndOmitsArchivedFarms() {
        val chart = FinancialChartDataEngine.farmCosts(
            farms = listOf(Farm(id = "f1", farmName = "North"), Farm(id = "f2", farmName = "Archived", isArchived = true)),
            expenses = listOf(Expense(farmId = "f1", amountPaise = 10_000L), Expense(farmId = "f2", amountPaise = 90_000L)),
            attendances = listOf(LabourAttendance(farmId = "f1", earnedAmountPaise = 5_000L)),
            irrigationRecords = listOf(
                IrrigationRecord(farmId = "f1", costAmountPaise = 2_500L),
                IrrigationRecord(farmId = "f1", costAmountPaise = 99_000L, linkedExpenseId = "expense-1")
            )
        )
        assertEquals(listOf("North"), chart.map { it.label })
        assertEquals(17_500L, chart.single().amountPaise)
    }

    @Test
    fun cropProfitAndBataiShareDatasetsUsePersistedReportAmounts() {
        val crops = listOf(
            CropFinancialSummary("c1", "Soybean", "Farm", null, 1.0, 0, 0, 0, 0.0, "q", 0.0, 2_000L, -2_000L, null, null),
            CropFinancialSummary("c2", "Wheat", "Farm", null, 1.0, 0, 0, 0, 0.0, "q", 0.0, 5_000L, 5_000L, null, null)
        )
        assertEquals("Wheat", FinancialChartDataEngine.cropProfit(crops).first().label)
        assertTrue(FinancialChartDataEngine.cropProfit(crops).last().amountPaise < 0L)

        val shares = FinancialChartDataEngine.bataiRevenueShares(
            listOf(BataiReportSummary(
                agreementId = "a1", partnerName = "Ramesh", farmName = "Farm", profitMethodLabel = "Percentage",
                ownerProfitPercentage = 60.0, partnerProfitPercentage = 40.0,
                ownerRevenueSharePaise = 6_000L, partnerRevenueSharePaise = 4_000L,
                ownerExpenseResponsibilityPaise = 3_000L, partnerExpenseResponsibilityPaise = 2_000L,
                ownerActualPaidPaise = 3_500L, partnerActualPaidPaise = 1_500L,
                settlementBalancePaise = 0L, settlementNoteEn = "", settlementNoteMr = ""
            ))
        )
        assertEquals(listOf(6_000L, 4_000L), shares.map { it.amountPaise })
        assertEquals(listOf("Owner", "Partner"), shares.map { it.series })
        val responsibility = FinancialChartDataEngine.bataiResponsibilityComparison(
            listOf(BataiReportSummary(
                agreementId = "a1", partnerName = "Ramesh", farmName = "Farm", profitMethodLabel = "Percentage",
                ownerProfitPercentage = 60.0, partnerProfitPercentage = 40.0,
                ownerRevenueSharePaise = 6_000L, partnerRevenueSharePaise = 4_000L,
                ownerExpenseResponsibilityPaise = 3_000L, partnerExpenseResponsibilityPaise = 2_000L,
                ownerActualPaidPaise = 3_500L, partnerActualPaidPaise = 1_500L,
                settlementBalancePaise = 0L, settlementNoteEn = "", settlementNoteMr = ""
            ))
        )
        assertEquals(4, responsibility.size)
        assertEquals(listOf(3_000L, 3_500L, 2_000L, 1_500L), responsibility.map { it.amountPaise })
    }

    @Test
    fun costCategoriesMapAll16GridCategoriesAndGroupCustomByName() {
        val gridExpenses = ExpenseCategory.gridCategories
            .filter { it != ExpenseCategory.CUSTOM }
            .mapIndexed { idx, cat ->
                Expense(
                    id = "exp_$idx",
                    category = cat.name,
                    amountPaise = 10_000L
                )
            } + listOf(
            Expense(
                id = "exp_custom_1",
                category = ExpenseCategory.CUSTOM.name,
                customCategoryName = "Tadpatri",
                amountPaise = 25_000L
            ),
            Expense(
                id = "exp_custom_2",
                category = ExpenseCategory.CUSTOM.name,
                customCategoryName = "Tadpatri",
                amountPaise = 15_000L
            ),
            Expense(
                id = "exp_custom_3",
                category = ExpenseCategory.CUSTOM.name,
                customCategoryName = "Bags for Storage",
                amountPaise = 8_000L
            )
        )

        val chart = FinancialChartDataEngine.costCategories(
            expenses = gridExpenses,
            attendances = emptyList(),
            standaloneIrrigationCostPaise = 0L
        )

        // 15 standard grid categories + 2 distinct custom category names = 17 breakdown buckets
        assertEquals(17, chart.size)
        assertEquals(198_000L, chart.sumOf { it.amountPaise })
        val tadpatriPoint = chart.single { it.label == "Tadpatri" }
        assertEquals(40_000L, tadpatriPoint.amountPaise)
        val bagsPoint = chart.single { it.label == "Bags for Storage" }
        assertEquals(8_000L, bagsPoint.amountPaise)
        assertTrue(chart.any { it.category == ExpenseCategory.PLOUGH.name })
        assertTrue(chart.any { it.category == ExpenseCategory.TRACTOR_PALLI.name })
        assertTrue(chart.any { it.category == ExpenseCategory.ELECTRICITY.name })
    }

    @Test
    fun formatSessionDropdownLabelNeverProducesInvalidDate() {
        val brokenSession = com.example.data.model.farm.FarmSession(
            id = "sess_1",
            season = "KHARIF",
            sessionName = "Kharif (Invalid Date)",
            sowingDateMillis = 0L
        )
        val crops = listOf(
            com.example.data.model.farm.SessionCrop(
                id = "c1",
                sessionId = "sess_1",
                cropName = "Soybean"
            ),
            com.example.data.model.farm.SessionCrop(
                id = "c2",
                sessionId = "sess_1",
                cropName = "Tur"
            )
        )

        val label = com.example.ui.expense.formatSessionDropdownLabel(brokenSession, crops, isMarathi = false)
        assertTrue(!label.contains("Invalid Date", ignoreCase = true))
        assertTrue(label.contains("Kharif"))
        assertTrue(label.contains("Soybean + Tur"))

        val emptyDateSession = com.example.data.model.farm.FarmSession(
            id = "sess_2",
            season = "RABI",
            sessionName = "",
            sowingDateMillis = 0L
        )
        val rabiLabel = com.example.ui.expense.formatSessionDropdownLabel(emptyDateSession, emptyList(), isMarathi = false)
        assertTrue(!rabiLabel.contains("Invalid Date", ignoreCase = true))
        assertTrue(rabiLabel.startsWith("Rabi "))
    }
}
