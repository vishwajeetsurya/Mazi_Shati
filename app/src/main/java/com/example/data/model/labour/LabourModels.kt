package com.example.data.model.labour

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Worker Employment Type
 */
enum class WorkerType(val code: String, val labelEn: String, val labelMr: String) {
    DAILY("DAILY", "Daily Wage (Rozandari)", "रोजंदारी"),
    MONTHLY("MONTHLY", "Monthly Salaried (Saldaar)", "सालदार / महिना"),
    FAMILY_LABOUR("FAMILY_LABOUR", "Family Member Labour", "घरचे कामगार");

    companion object {
        fun fromString(value: String): WorkerType =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: DAILY
    }
}

/**
 * Wage Unit Basis
 */
enum class WageUnit(val code: String, val labelEn: String, val labelMr: String) {
    PER_DAY("PER_DAY", "Per Day", "प्रति दिवस"),
    PER_MONTH("PER_MONTH", "Per Month", "प्रति महिना"),
    PER_ACRE("PER_ACRE", "Per Acre", "प्रति एकर"),
    FIXED("FIXED", "Fixed Task / Contract", "ठोक काम");

    companion object {
        fun fromString(value: String): WageUnit =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PER_DAY
    }
}

/**
 * Worker Master Record
 */
@IgnoreExtraProperties
data class Worker(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val workerType: String = WorkerType.DAILY.name,
    val defaultWageRatePaise: Long = 35000L, // Default rate in paise (₹350)
    val wageUnit: String = WageUnit.PER_DAY.name,
    val specialty: String = "",
    val addressOrVillage: String = "",
    val notes: String = "",
    val bataiPartnerId: String? = null, // Linked partner ID if family labour of a Bataidar
    @get:PropertyName("isBataiFamilyLabour") @field:PropertyName("isBataiFamilyLabour") val isBataiFamilyLabour: Boolean = false,
    val status: String = "ACTIVE", // "ACTIVE", "INACTIVE"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val defaultWageRateRupees: Double get() = defaultWageRatePaise / 100.0
    @get:Exclude val typeEnum: WorkerType get() = WorkerType.fromString(workerType)
    @get:Exclude val wageUnitEnum: WageUnit get() = WageUnit.fromString(wageUnit)
    @get:Exclude val isActive: Boolean get() = status == "ACTIVE"
}

/**
 * Attendance Status Enum
 */
enum class AttendanceStatus(val code: String, val multiplier: Double, val labelEn: String, val labelMr: String) {
    FULL_DAY("FULL_DAY", 1.0, "Full Day (1.0)", "पूर्ण दिवस"),
    HALF_DAY("HALF_DAY", 0.5, "Half Day (0.5)", "अर्धा दिवस"),
    ABSENT("ABSENT", 0.0, "Absent (0.0)", "गैरहजर"),
    OVERTIME("OVERTIME", 1.5, "Overtime (1.5)", "ओव्हरटाईम (१.५ दिवस)");

    companion object {
        fun fromString(value: String): AttendanceStatus =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FULL_DAY
    }
}

/**
 * Labour Attendance Record
 */
@IgnoreExtraProperties
data class LabourAttendance(
    val id: String = "",
    val ownerUid: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val workerId: String = "",
    val workerName: String = "",
    val workerType: String = WorkerType.DAILY.name,
    val workDateMillis: Long = System.currentTimeMillis(),
    val workDescription: String = "",
    val status: String = AttendanceStatus.FULL_DAY.name,
    val workQuantity: Double = 1.0,
    val appliedWageRatePaise: Long = 0L, // Rate applied at time of attendance
    val earnedAmountPaise: Long = 0L, // Calculated earned amount = (quantity * multiplier * rate)
    val payerType: String = "OWNER", // "OWNER", "BATAIDAR", "UNPAID_FAMILY", "PARTNER_FAMILY"
    @get:PropertyName("isFamilyLabour") @field:PropertyName("isFamilyLabour") val isFamilyLabour: Boolean = false,
    @get:PropertyName("isPartnerFamilyLabour") @field:PropertyName("isPartnerFamilyLabour") val isPartnerFamilyLabour: Boolean = false,
    @get:PropertyName("isBataiFamilyMember") @field:PropertyName("isBataiFamilyMember") val isBataiFamilyMember: Boolean = false,
    val bataiPartnerId: String? = null,
    val bataiPartnerName: String? = null,
    val bataiAgreementId: String? = null,
    @get:PropertyName("isUnpaidFamilyLabour") @field:PropertyName("isUnpaidFamilyLabour") val isUnpaidFamilyLabour: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val earnedAmountRupees: Double get() = earnedAmountPaise / 100.0
    @get:Exclude val appliedWageRateRupees: Double get() = appliedWageRatePaise / 100.0
    @get:Exclude val statusEnum: AttendanceStatus get() = AttendanceStatus.fromString(status)
}

/**
 * Payout Type Enum
 */
enum class PayoutType(val code: String, val labelEn: String, val labelMr: String) {
    ADVANCE("ADVANCE", "Advance", "उचल (Advance)"),
    WAGE_SETTLEMENT("WAGE_SETTLEMENT", "Wage Settlement", "मजुरी हिशोब (Payout)");

    companion object {
        fun fromString(value: String): PayoutType =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ADVANCE
    }
}

/**
 * Labour Payout / Advance Ledger Entry
 */
@IgnoreExtraProperties
data class LabourPayout(
    val id: String = "",
    val ownerUid: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val farmId: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val payoutType: String = PayoutType.ADVANCE.name,
    val amountPaise: Long = 0L,
    val payoutDateMillis: Long = System.currentTimeMillis(),
    val payerType: String = "OWNER", // "OWNER", "BATAIDAR"
    @get:PropertyName("isFamilyLabour") @field:PropertyName("isFamilyLabour") val isFamilyLabour: Boolean = false,
    @get:PropertyName("isPartnerFamilyLabour") @field:PropertyName("isPartnerFamilyLabour") val isPartnerFamilyLabour: Boolean = false,
    val linkedExpenseId: String? = null,
    @get:PropertyName("isVoided") @field:PropertyName("isVoided") val isVoided: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val amountRupees: Double get() = amountPaise / 100.0
    @get:Exclude val typeEnum: PayoutType get() = PayoutType.fromString(payoutType)
}

/**
 * Complete Worker Financial Ledger Summary (Calculated in integer paise for precision)
 */
data class WorkerFinancialSummary(
    val worker: Worker,
    val fullDays: Int = 0,
    val halfDays: Int = 0,
    val absentDays: Int = 0,
    val overtimeDays: Int = 0,
    val totalEarnedPaise: Long = 0L,
    val totalAdvancesPaise: Long = 0L,
    val totalSettlementsPaise: Long = 0L,
    val remainingBalancePaise: Long = 0L // totalEarnedPaise - (totalAdvancesPaise + totalSettlementsPaise)
) {
    @get:Exclude val totalEarnedRupees: Double get() = totalEarnedPaise / 100.0
    @get:Exclude val totalAdvancesRupees: Double get() = totalAdvancesPaise / 100.0
    @get:Exclude val totalSettlementsRupees: Double get() = totalSettlementsPaise / 100.0
    @get:Exclude val remainingBalanceRupees: Double get() = remainingBalancePaise / 100.0
}
