package com.example.data.model.expense

import com.example.data.model.batai.ExpenseWorkCategory
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * 16 Agricultural Expense Categories
 */
enum class ExpenseCategory(
    val code: String,
    val labelEn: String,
    val labelMr: String,
    val bataiWorkCategory: ExpenseWorkCategory
) {
    LAND_PREPARATION(
        "LAND_PREPARATION",
        "Land Preparation",
        "नांगरणी व मशागत",
        ExpenseWorkCategory.LAND_PREPARATION
    ),
    SOWING(
        "SOWING",
        "Sowing & Dibbling",
        "पेरणी व टोकण",
        ExpenseWorkCategory.LAND_PREPARATION
    ),
    SEEDS_TREATMENT(
        "SEEDS_TREATMENT",
        "Seeds & Seed Treatment",
        "बियाणे व बीजप्रक्रिया",
        ExpenseWorkCategory.SEEDS
    ),
    FERTILIZER(
        "FERTILIZER",
        "Fertilizer (Chemical / Organic)",
        "रासायनिक व सेंद्रिय खते",
        ExpenseWorkCategory.FERTILIZER
    ),
    HERBICIDE(
        "HERBICIDE",
        "Herbicide & Weeding",
        "तणनाशक व निंदणी",
        ExpenseWorkCategory.HERBICIDE
    ),
    INSECTICIDE(
        "INSECTICIDE",
        "Insecticide",
        "कीटकनाशक",
        ExpenseWorkCategory.INSECTICIDE_FUNGICIDE
    ),
    FUNGICIDE(
        "FUNGICIDE",
        "Fungicide",
        "बुरशीनाशक",
        ExpenseWorkCategory.INSECTICIDE_FUNGICIDE
    ),
    FOLIAR_SPRAY_NUTRIENTS(
        "FOLIAR_SPRAY_NUTRIENTS",
        "Foliar Spray & Micro-Nutrients",
        "फवारणी व सूक्ष्म अन्नद्रव्ये",
        ExpenseWorkCategory.OTHER_SPRAYS_NUTRIENTS
    ),
    PGR(
        "PGR",
        "PGR (Plant Growth Regulator / Tonic)",
        "संजीवके (PGR) व टॉनिक",
        ExpenseWorkCategory.OTHER_SPRAYS_NUTRIENTS
    ),
    IRRIGATION(
        "IRRIGATION",
        "Irrigation & Electricity",
        "पाणी व्यवस्थापन व वीज",
        ExpenseWorkCategory.IRRIGATION
    ),
    LABOUR(
        "LABOUR",
        "Labour & Wages",
        "मजुरी व कामगार",
        ExpenseWorkCategory.LABOUR
    ),
    MACHINERY(
        "MACHINERY",
        "Machinery Rental / Implements",
        "यंत्रसामग्री भाडे",
        ExpenseWorkCategory.MACHINERY_FUEL
    ),
    FUEL(
        "FUEL",
        "Fuel & Diesel",
        "डिझेल व इंधन",
        ExpenseWorkCategory.MACHINERY_FUEL
    ),
    HARVESTING(
        "HARVESTING",
        "Harvesting & Threshing",
        "काढणी व मळणी",
        ExpenseWorkCategory.HARVESTING
    ),
    TRANSPORT(
        "TRANSPORT",
        "Transport & Market Fees",
        "वाहतूक व बाजार हमाली",
        ExpenseWorkCategory.TRANSPORT
    ),
    OTHER(
        "OTHER",
        "Other Miscellaneous",
        "इतर संकीर्ण खर्च",
        ExpenseWorkCategory.OTHER
    );

    companion object {
        fun fromString(value: String): ExpenseCategory =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: OTHER
    }
}

/**
 * Expense Scope
 */
enum class ExpenseScope(val code: String, val labelEn: String, val labelMr: String) {
    FARM("FARM", "Farm-Wide", "संपूर्ण शेत"),
    PLOT("PLOT", "Specific Plot", "विशिष्ट प्लॉट"),
    SESSION("SESSION", "Crop Session", "हंगामी पीक सत्र"),
    CROP("CROP", "Crop-Specific", "विशिष्ट पीक");

    companion object {
        fun fromString(value: String): ExpenseScope =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FARM
    }
}

/**
 * Crop Applicability
 */
enum class CropApplicability(val code: String, val labelEn: String, val labelMr: String) {
    PRE_CROP_UNASSIGNED("PRE_CROP_UNASSIGNED", "Pre-Crop / Unassigned", "पूर्व-हंगाम / पीक निश्चित नाही"),
    COMMON("COMMON", "Common (All Session Crops)", "सामायिक (सर्व पिकांसाठी)"),
    SPECIFIC_CROP("SPECIFIC_CROP", "Specific Crop (100%)", "एकाच पिकासाठी (१००%)"),
    MULTIPLE_CROPS("MULTIPLE_CROPS", "Selected Crops Only", "निवडक पिकांसाठी");

    companion object {
        fun fromString(value: String): CropApplicability =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PRE_CROP_UNASSIGNED
    }
}

/**
 * Crop Allocation Method
 */
enum class CropAllocationMethod(val code: String, val labelEn: String, val labelMr: String) {
    DIRECT_CROP("DIRECT_CROP", "Direct (100% to single crop)", "थेट वाटणी (१००% एका पिकाला)"),
    SELECTED_CROPS("SELECTED_CROPS", "Equal Split Across Selected", "निवडलेल्या पिकांमध्ये समान"),
    AREA_WEIGHTED("AREA_WEIGHTED", "Area-Weighted Proportional", "क्षेत्रफळानुसार (एकरनिहाय)"),
    SOWING_RATIO("SOWING_RATIO", "Sowing Ratio (Intercrop)", "पेरणी गुणोत्तरानुसार (उदा. ६:१)"),
    MANUAL("MANUAL", "Manual Distribution", "स्वतः वाटणी ठरवा"),
    UNALLOCATED("UNALLOCATED", "Unallocated (Farm/Plot level)", "अद्याप वाटणी नाही");

    companion object {
        fun fromString(value: String): CropAllocationMethod =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNALLOCATED
    }
}

/**
 * Granular Crop Cost Allocation Breakdown (Exact Integer Paise)
 */
@IgnoreExtraProperties
data class CropAllocationDetail(
    val cropId: String = "",
    val cropName: String = "",
    val allocatedAmountPaise: Long = 0L,
    val percentage: Double = 0.0,
    val allocatedArea: Double = 0.0,
    val notes: String = ""
) {
    @get:Exclude val allocatedAmountRupees: Double get() = allocatedAmountPaise / 100.0
}

/**
 * Explicit Batai Responsibility Split Entry (used in Expense.allocatedResponsibility array)
 * Separates economic responsibility (e.g., 50% Owner / 50% Partner) from cash disbursement (`paidBy`).
 */
@IgnoreExtraProperties
data class ResponsibilityAllocation(
    val party: String = "OWNER", // "OWNER" or "PARTNER"
    val percentage: Double = 0.0,
    val amountPaise: Long = 0L
) {
    @get:Exclude val amountRupees: Double get() = amountPaise / 100.0
}

/**
 * Batai Responsibility and Actual Payer Breakdown
 */
@IgnoreExtraProperties
data class BataiResponsibilityBreakdown(
    val agreementId: String? = null,
    @get:PropertyName("isConfigured") @field:PropertyName("isConfigured") val isConfigured: Boolean = false,
    val ownerPercentage: Double = 0.0,
    val partnerPercentage: Double = 0.0,
    val ownerAmountPaise: Long = 0L,
    val partnerAmountPaise: Long = 0L,
    val actualPayer: String = "OWNER", // "OWNER", "PARTNER", "THIRD_PARTY"
    val actualAmountPaidPaise: Long = 0L,
    val settlementAdjustmentPaise: Long = 0L, // Amount owed by other party to actual payer
    val statusNote: String = ""
) {
    @get:Exclude val ownerAmountRupees: Double get() = ownerAmountPaise / 100.0
    @get:Exclude val partnerAmountRupees: Double get() = partnerAmountPaise / 100.0
    @get:Exclude val actualAmountPaidRupees: Double get() = actualAmountPaidPaise / 100.0
    @get:Exclude val settlementAdjustmentRupees: Double get() = settlementAdjustmentPaise / 100.0
}

/**
 * Production-Oriented Expense Record
 * Stored safely using integer paise (1 Rupee = 100 paise) to avoid floating-point rounding errors.
 * Explicitly separates `paidBy` (who disbursed the cash) from `allocatedResponsibility`
 * (the agreed Batai responsibility split array) to prevent double-counting on partner-paid shared expenses.
 */
@IgnoreExtraProperties
data class Expense(
    val id: String = "",
    val ownerUid: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val sessionName: String? = null,
    val description: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amountPaise: Long = 0L,
    val currency: String = "INR",
    val expenseDateMillis: Long = System.currentTimeMillis(),
    val expenseScope: String = ExpenseScope.FARM.name,
    val cropApplicability: String = CropApplicability.PRE_CROP_UNASSIGNED.name,
    val cropAllocationMethod: String = CropAllocationMethod.UNALLOCATED.name,
    val cropAllocations: List<CropAllocationDetail> = emptyList(),
    val bataiBreakdown: BataiResponsibilityBreakdown? = null,
    val actualPayer: String = "OWNER", // Kept for backward compatibility
    val paidBy: String = actualPayer,  // Who disbursed the cash ("OWNER" or "PARTNER")
    val allocatedResponsibility: List<ResponsibilityAllocation> = emptyList(), // Agreed split array (e.g. 50:50)
    val vendor: String = "",
    val receiptReference: String = "",
    val notes: String = "",
    val status: String = "ACTIVE", // "ACTIVE", "VOIDED"
    val isLabourPayout: Boolean = false,
    val linkedLabourPayoutId: String? = null,
    @get:PropertyName("isVoided") @field:PropertyName("isVoided") val isVoided: Boolean = false,
    val voidReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val amountRupees: Double get() = amountPaise / 100.0
    @get:Exclude val categoryEnum: ExpenseCategory get() = ExpenseCategory.fromString(category)
    @get:Exclude val scopeEnum: ExpenseScope get() = ExpenseScope.fromString(expenseScope)
    @get:Exclude val applicabilityEnum: CropApplicability get() = CropApplicability.fromString(cropApplicability)
    @get:Exclude val allocationMethodEnum: CropAllocationMethod get() = CropAllocationMethod.fromString(cropAllocationMethod)
    @get:Exclude val isActive: Boolean get() = status == "ACTIVE" && !isVoided
    @get:Exclude val effectivePaidBy: String get() = paidBy.ifBlank { actualPayer.ifBlank { "OWNER" } }
}
