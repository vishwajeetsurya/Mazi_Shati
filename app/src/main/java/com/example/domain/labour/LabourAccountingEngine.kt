package com.example.domain.labour

import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.WageUnit
import com.example.data.model.labour.Worker
import com.example.data.model.labour.WorkerType
import java.util.Calendar
import kotlin.math.roundToLong

data class LabourAccountingBreakdown(
    val totalLabourCostPaise: Long,
    val partnerFamilyIncomePaise: Long,
    val sharedLabourCostPaise: Long,
    val ownerResponsibilityPaise: Long,
    val partnerResponsibilityPaise: Long,
    val partnerFamilyPaidPaise: Long,
    val partnerFamilyOutstandingPaise: Long
) {
    val reconciledTotalPaise: Long
        get() = ownerResponsibilityPaise + partnerResponsibilityPaise + partnerFamilyIncomePaise
}

/**
 * Keeps a partner-family worker's earnings outside the owner/partner split. Only the
 * remaining labour cost is split under the agreement, and every amount stays in paise.
 */
object LabourAccountingEngine {

    /** Converts a monthly salary to a per-day rate using the selected month's calendar days. */
    fun dailyRatePaise(worker: Worker, workDateMillis: Long): Long {
        if (worker.wageUnitEnum != WageUnit.PER_MONTH && worker.typeEnum != WorkerType.MONTHLY) {
            return worker.defaultWageRatePaise
        }
        val daysInMonth = Calendar.getInstance().apply { timeInMillis = workDateMillis }
            .getActualMaximum(Calendar.DAY_OF_MONTH)
        return (worker.defaultWageRatePaise.toDouble() / daysInMonth).roundToLong()
    }

    fun calculate(
        totalLabourCostPaise: Long,
        partnerFamilyIncomePaise: Long,
        ownerPercentage: Double,
        partnerPercentage: Double,
        partnerFamilyPaidPaise: Long = 0L
    ): LabourAccountingBreakdown {
        require(totalLabourCostPaise >= 0L) { "Labour cost cannot be negative." }
        require(partnerFamilyIncomePaise in 0L..totalLabourCostPaise) {
            "Partner-family earnings must be between zero and the total labour cost."
        }
        require(partnerFamilyPaidPaise >= 0L) { "Paid amount cannot be negative." }
        require(partnerFamilyPaidPaise <= partnerFamilyIncomePaise) {
            "Paid amount cannot exceed partner-family earnings."
        }
        require(ownerPercentage in 0.0..100.0 && partnerPercentage in 0.0..100.0) {
            "Responsibility percentages must be between zero and 100."
        }
        require(kotlin.math.abs(ownerPercentage + partnerPercentage - 100.0) <= 0.01) {
            "Responsibility percentages must total 100%."
        }

        val sharedLabourCostPaise = totalLabourCostPaise - partnerFamilyIncomePaise
        val ownerResponsibilityPaise =
            (sharedLabourCostPaise * ownerPercentage / 100.0).roundToLong().coerceIn(0L, sharedLabourCostPaise)
        val partnerResponsibilityPaise = sharedLabourCostPaise - ownerResponsibilityPaise

        return LabourAccountingBreakdown(
            totalLabourCostPaise = totalLabourCostPaise,
            partnerFamilyIncomePaise = partnerFamilyIncomePaise,
            sharedLabourCostPaise = sharedLabourCostPaise,
            ownerResponsibilityPaise = ownerResponsibilityPaise,
            partnerResponsibilityPaise = partnerResponsibilityPaise,
            partnerFamilyPaidPaise = partnerFamilyPaidPaise,
            partnerFamilyOutstandingPaise = partnerFamilyIncomePaise - partnerFamilyPaidPaise
        )
    }

    fun fromRecords(
        attendances: List<LabourAttendance>,
        payouts: List<LabourPayout>,
        ownerPercentage: Double,
        partnerPercentage: Double
    ): LabourAccountingBreakdown {
        val activeAttendances = attendances.filterNot { it.isUnpaidFamilyLabour }
        val totalCost = activeAttendances.sumOf { it.earnedAmountPaise }
        val familyIncome = activeAttendances
            .filter { it.isPartnerFamilyLabour }
            .sumOf { it.earnedAmountPaise }
        val familyPaid = payouts
            .filter { it.isPartnerFamilyLabour }
            .sumOf { it.amountPaise }

        return calculate(
            totalLabourCostPaise = totalCost,
            partnerFamilyIncomePaise = familyIncome,
            ownerPercentage = ownerPercentage,
            partnerPercentage = partnerPercentage,
            partnerFamilyPaidPaise = familyPaid
        )
    }
}
