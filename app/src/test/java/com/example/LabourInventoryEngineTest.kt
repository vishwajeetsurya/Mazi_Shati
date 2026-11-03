package com.example

import com.example.data.model.inventory.InventoryItem
import com.example.data.model.labour.AttendanceStatus
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.PayoutType
import com.example.data.model.labour.Worker
import com.example.data.model.labour.WorkerFinancialSummary
import com.example.data.model.labour.WorkerType
import com.example.data.model.labour.WageUnit
import com.example.domain.labour.LabourAccountingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LabourInventoryEngineTest {

    @Test
    fun testWorkerDailyWageEarnedCalculationInPaise() {
        val dailyWageRatePaise = 35000L // ₹350.00 = 35000 paise

        val fullDayEarned = (dailyWageRatePaise * AttendanceStatus.FULL_DAY.multiplier).toLong()
        val halfDayEarned = (dailyWageRatePaise * AttendanceStatus.HALF_DAY.multiplier).toLong()
        val overtimeEarned = (dailyWageRatePaise * AttendanceStatus.OVERTIME.multiplier).toLong()
        val absentEarned = (dailyWageRatePaise * AttendanceStatus.ABSENT.multiplier).toLong()

        assertEquals(35000L, fullDayEarned) // ₹350
        assertEquals(17500L, halfDayEarned) // ₹175
        assertEquals(52500L, overtimeEarned) // ₹525
        assertEquals(0L, absentEarned) // ₹0
    }

    @Test
    fun testWorkerFinancialLedgerSummaryReconciliation() {
        val worker = Worker(
            id = "w1",
            ownerUid = "owner_123",
            name = "Laxman Shinde",
            workerType = WorkerType.DAILY.name,
            defaultWageRatePaise = 35000L // ₹350
        )

        // Attendances: 5 full days = 5 * ₹350 = ₹1,750 (175,000 paise), 2 half days = 2 * ₹175 = ₹350 (35,000 paise)
        val attendances = listOf(
            LabourAttendance(id = "a1", workerId = "w1", status = AttendanceStatus.FULL_DAY.name, earnedAmountPaise = 35000L),
            LabourAttendance(id = "a2", workerId = "w1", status = AttendanceStatus.FULL_DAY.name, earnedAmountPaise = 35000L),
            LabourAttendance(id = "a3", workerId = "w1", status = AttendanceStatus.FULL_DAY.name, earnedAmountPaise = 35000L),
            LabourAttendance(id = "a4", workerId = "w1", status = AttendanceStatus.FULL_DAY.name, earnedAmountPaise = 35000L),
            LabourAttendance(id = "a5", workerId = "w1", status = AttendanceStatus.FULL_DAY.name, earnedAmountPaise = 35000L),
            LabourAttendance(id = "a6", workerId = "w1", status = AttendanceStatus.HALF_DAY.name, earnedAmountPaise = 17500L),
            LabourAttendance(id = "a7", workerId = "w1", status = AttendanceStatus.HALF_DAY.name, earnedAmountPaise = 17500L)
        )

        val totalEarned = attendances.sumOf { it.earnedAmountPaise }
        assertEquals(210000L, totalEarned) // ₹2,100

        // Payouts: Advance ₹500 (50,000 paise), Settlement ₹1,000 (100,000 paise)
        val payouts = listOf(
            LabourPayout(id = "p1", workerId = "w1", payoutType = PayoutType.ADVANCE.name, amountPaise = 50000L),
            LabourPayout(id = "p2", workerId = "w1", payoutType = PayoutType.WAGE_SETTLEMENT.name, amountPaise = 100000L)
        )

        val totalAdvances = payouts.filter { it.typeEnum == PayoutType.ADVANCE }.sumOf { it.amountPaise }
        val totalSettlements = payouts.filter { it.typeEnum == PayoutType.WAGE_SETTLEMENT }.sumOf { it.amountPaise }

        val summary = WorkerFinancialSummary(
            worker = worker,
            fullDays = 5,
            halfDays = 2,
            totalEarnedPaise = totalEarned,
            totalAdvancesPaise = totalAdvances,
            totalSettlementsPaise = totalSettlements,
            remainingBalancePaise = totalEarned - (totalAdvances + totalSettlements)
        )

        assertEquals(210000L, summary.totalEarnedPaise)
        assertEquals(50000L, summary.totalAdvancesPaise)
        assertEquals(100000L, summary.totalSettlementsPaise)
        assertEquals(60000L, summary.remainingBalancePaise) // ₹600 remaining
        assertEquals(600.0, summary.remainingBalanceRupees, 0.001)
    }

    @Test
    fun testFamilyLabourNoCashEarnedDoubleCounting() {
        val familyWorker = Worker(
            id = "fw1",
            ownerUid = "owner_123",
            name = "Sandeep (Family)",
            workerType = WorkerType.FAMILY_LABOUR.name,
            defaultWageRatePaise = 0L,
            isBataiFamilyLabour = true
        )

        val attendance = LabourAttendance(
            id = "fa1",
            workerId = "fw1",
            isUnpaidFamilyLabour = true,
            earnedAmountPaise = 0L
        )

        assertEquals(0L, attendance.earnedAmountPaise)
        assertTrue(attendance.isUnpaidFamilyLabour)
    }

    @Test
    fun partnerFamilyEarningsStaySeparateFromFarmResponsibilitySplits() {
        val familyAttendance = LabourAttendance(
            id = "family",
            workerId = "partner-family-worker",
            workerType = WorkerType.FAMILY_LABOUR.name,
            earnedAmountPaise = 30000L,
            payerType = "PARTNER_FAMILY",
            isPartnerFamilyLabour = true
        )
        val regularAttendance = LabourAttendance(
            id = "regular",
            workerId = "hired-worker",
            earnedAmountPaise = 30000L
        )

        val ownerManagedFarm = LabourAccountingEngine.fromRecords(
            attendances = listOf(familyAttendance, regularAttendance),
            payouts = emptyList(),
            ownerPercentage = 100.0,
            partnerPercentage = 0.0
        )
        val sharedFarm = LabourAccountingEngine.fromRecords(
            attendances = listOf(familyAttendance, regularAttendance),
            payouts = emptyList(),
            ownerPercentage = 50.0,
            partnerPercentage = 50.0
        )

        assertEquals(60000L, ownerManagedFarm.totalLabourCostPaise)
        assertEquals(30000L, ownerManagedFarm.partnerFamilyIncomePaise)
        assertEquals(30000L, ownerManagedFarm.ownerResponsibilityPaise)
        assertEquals(0L, ownerManagedFarm.partnerResponsibilityPaise)
        assertEquals(30000L, ownerManagedFarm.partnerFamilyOutstandingPaise)
        assertEquals(60000L, ownerManagedFarm.reconciledTotalPaise)

        assertEquals(60000L, sharedFarm.totalLabourCostPaise)
        assertEquals(30000L, sharedFarm.partnerFamilyIncomePaise)
        assertEquals(15000L, sharedFarm.ownerResponsibilityPaise)
        assertEquals(15000L, sharedFarm.partnerResponsibilityPaise)
        assertEquals(30000L, sharedFarm.partnerFamilyOutstandingPaise)
        assertEquals(60000L, sharedFarm.reconciledTotalPaise)
    }

    @Test
    fun monthlySalaryUsesCalendarDayRateAndPreservesTheAppliedRate() {
        val march15 = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 15, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthlyWorker = Worker(
            id = "monthly-worker",
            workerType = WorkerType.MONTHLY.name,
            wageUnit = WageUnit.PER_MONTH.name,
            defaultWageRatePaise = 3000000L
        )

        assertEquals(96774L, LabourAccountingEngine.dailyRatePaise(monthlyWorker, march15))
        assertEquals(35000L, LabourAccountingEngine.dailyRatePaise(Worker(defaultWageRatePaise = 35000L), march15))
    }

    @Test
    fun testInventoryLowStockThresholdCheck() {
        val item = InventoryItem(
            id = "i1",
            ownerUid = "owner_123",
            name = "10:26:26 (IFFCO)",
            totalPurchasedQuantity = 10.0,
            remainingQuantity = 2.0,
            lowStockThreshold = 2.0
        )

        assertTrue(item.isLowStock)

        val healthyItem = item.copy(remainingQuantity = 5.0)
        assertFalse(healthyItem.isLowStock)
    }
}
