package com.example.data.model.batai

import com.example.data.model.farm.AreaUnit
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Section B: Partner Management
 * Bataidar / Farm Partner profile managed by the authenticated farm owner.
 * Note: A Bataidar is a farm manager/partner, not the legal land owner.
 */
@IgnoreExtraProperties
data class Partner(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val phoneNumber: String = "",
    val village: String = "",
    val notes: String = "",
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isValid(): Boolean {
        if (name.trim().isEmpty() || name.length > 100) return false
        if (phoneNumber.isNotBlank() && !isValidPhoneNumber(phoneNumber)) return false
        return true
    }

    companion object {
        fun isValidPhoneNumber(phone: String): Boolean {
            val cleaned = phone.replace(Regex("[\\s\\-\\(\\)]"), "")
            return cleaned.matches(Regex("^[6-9]\\d{9}$")) || cleaned.matches(Regex("^\\+91[6-9]\\d{9}$"))
        }
    }
}

/**
 * Section C: Assignment Scope
 */
enum class AssignmentScope(val code: String, val labelEn: String, val labelMr: String) {
    ENTIRE_FARM("ENTIRE_FARM", "Entire Farm", "संपूर्ण शेत"),
    SELECTED_PLOTS("SELECTED_PLOTS", "Selected Plots", "निवडक प्लॉट / गट");

    companion object {
        fun fromString(value: String): AssignmentScope =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ENTIRE_FARM
    }
}

/**
 * Agreement & Assignment Lifecycle Status
 */
enum class AgreementStatus(val code: String, val labelEn: String, val labelMr: String) {
    DRAFT("DRAFT", "Draft", "मसुदा"),
    ACTIVE("ACTIVE", "Active", "सक्रिय"),
    ENDED("ENDED", "Ended", "समाप्त"),
    CANCELLED("CANCELLED", "Cancelled", "रद्द");

    companion object {
        fun fromString(value: String): AgreementStatus =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

/**
 * Section C: Partner Assignment
 * Binds a partner to a farm or specific plots under owner authority.
 */
@IgnoreExtraProperties
data class PartnerAssignment(
    val id: String = "",
    val ownerId: String = "",
    val farmId: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val partnerPhone: String = "",
    val scope: String = AssignmentScope.ENTIRE_FARM.name,
    val selectedPlotIds: List<String> = emptyList(),
    val startDateMillis: Long = System.currentTimeMillis(),
    val endDateMillis: Long? = null,
    val status: String = AgreementStatus.ACTIVE.name,
    val notes: String = "",
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val scopeEnum: AssignmentScope get() = AssignmentScope.fromString(scope)
    @get:Exclude val statusEnum: AgreementStatus get() = AgreementStatus.fromString(status)
    @get:Exclude val isActive: Boolean get() = statusEnum == AgreementStatus.ACTIVE
}

/**
 * Section D: Profit Sharing Method
 */
enum class ProfitSharingMethod(val code: String, val labelEn: String, val labelMr: String) {
    PERCENTAGE("PERCENTAGE", "Percentage Split", "टक्केवारी वाटणी"),
    FIXED_RENT("FIXED_RENT", "Fixed Cash / Khand (Contract)", "ठराविक खंड / रक्कम"),
    CUSTOM("CUSTOM", "Custom Terms", "इतर ठराव");

    companion object {
        fun fromString(value: String): ProfitSharingMethod =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PERCENTAGE
    }
}

/**
 * Section E: Expense Categories
 * Distinct work categories for customizable Batai accounting rules.
 */
enum class ExpenseWorkCategory(val code: String, val labelEn: String, val labelMr: String) {
    LAND_PREPARATION("LAND_PREPARATION", "Land Preparation", "नांगरणी व मशागत"),
    SEEDS("SEEDS", "Seeds", "बियाणे"),
    FERTILIZER("FERTILIZER", "Fertilizer", "खते"),
    HERBICIDE("HERBICIDE", "Herbicide / Weeding", "तणनाशक व निंदणी"),
    INSECTICIDE_FUNGICIDE("INSECTICIDE_FUNGICIDE", "Insecticide & Fungicide", "कीटकनाशक व बुरशीनाशक"),
    OTHER_SPRAYS_NUTRIENTS("OTHER_SPRAYS_NUTRIENTS", "Other Sprays & Micro-Nutrients", "इतर फवारणी व टॉनिक"),
    IRRIGATION("IRRIGATION", "Irrigation & Electricity", "पाणी व्यवस्थापन व वीज"),
    LABOUR("LABOUR", "Labour / Wages", "मजुरी व कामगार"),
    MACHINERY_FUEL("MACHINERY_FUEL", "Machinery & Fuel", "ट्रॅक्टर व डिझेल"),
    HARVESTING("HARVESTING", "Harvesting & Threshing", "काढणी व मळणी"),
    TRANSPORT("TRANSPORT", "Transport & Market", "वाहतूक व बाजार"),
    OTHER("OTHER", "Other Miscellaneous", "इतर संकीर्ण खर्च");

    companion object {
        fun fromCode(code: String): ExpenseWorkCategory =
            values().firstOrNull { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

/**
 * Section E: Responsibility Type
 * Explicit responsibility for each category. Missing rules are UNCONFIGURED (not 50:50).
 */
enum class ResponsibilityType(val code: String, val labelEn: String, val labelMr: String) {
    UNCONFIGURED("UNCONFIGURED", "Not Configured", "निश्चित नाही"),
    OWNER_FULL("OWNER_FULL", "100% Owner", "१००% मालक"),
    PARTNER_FULL("PARTNER_FULL", "100% Bataidar", "१००% बटाईदार"),
    SHARED_PERCENTAGE("SHARED_PERCENTAGE", "Shared Percentage", "टक्केवारी वाटणी");

    companion object {
        fun fromString(value: String): ResponsibilityType =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: UNCONFIGURED
    }
}

/**
 * Section E: Structured Expense Responsibility Rule
 */
@IgnoreExtraProperties
data class ExpenseResponsibilityRule(
    val category: String = "",
    val responsibilityType: String = ResponsibilityType.UNCONFIGURED.name,
    val ownerPercentage: Double = 0.0,
    val partnerPercentage: Double = 0.0,
    val notes: String = ""
) {
    @get:Exclude val categoryEnum: ExpenseWorkCategory get() = ExpenseWorkCategory.fromCode(category)
    @get:Exclude val respTypeEnum: ResponsibilityType get() = ResponsibilityType.fromString(responsibilityType)

    fun validate(): String? {
        return when (respTypeEnum) {
            ResponsibilityType.UNCONFIGURED -> null // Valid unconfigured state
            ResponsibilityType.OWNER_FULL -> {
                if (ownerPercentage != 100.0 || partnerPercentage != 0.0) {
                    "Owner full responsibility must be 100% owner, 0% partner"
                } else null
            }
            ResponsibilityType.PARTNER_FULL -> {
                if (ownerPercentage != 0.0 || partnerPercentage != 100.0) {
                    "Partner full responsibility must be 0% owner, 100% partner"
                } else null
            }
            ResponsibilityType.SHARED_PERCENTAGE -> {
                if (ownerPercentage < 0.0 || partnerPercentage < 0.0) {
                    "Percentages cannot be negative"
                } else if (kotlin.math.abs((ownerPercentage + partnerPercentage) - 100.0) > 0.01) {
                    "Shared responsibility percentages must total exactly 100% (currently ${ownerPercentage + partnerPercentage}%)"
                } else null
            }
        }
    }
}

/**
 * Section E: Labour Responsibility Rule
 */
@IgnoreExtraProperties
data class LabourResponsibilityRule(
    val responsibilityType: String = ResponsibilityType.UNCONFIGURED.name,
    val ownerPercentage: Double = 0.0,
    val partnerPercentage: Double = 0.0,
    val notes: String = ""
) {
    @get:Exclude val respTypeEnum: ResponsibilityType get() = ResponsibilityType.fromString(responsibilityType)

    fun validate(): String? {
        return when (respTypeEnum) {
            ResponsibilityType.UNCONFIGURED -> null
            ResponsibilityType.OWNER_FULL -> {
                if (ownerPercentage != 100.0 || partnerPercentage != 0.0) {
                    "Owner full labour must be 100% owner, 0% partner"
                } else null
            }
            ResponsibilityType.PARTNER_FULL -> {
                if (ownerPercentage != 0.0 || partnerPercentage != 100.0) {
                    "Partner full labour must be 0% owner, 100% partner"
                } else null
            }
            ResponsibilityType.SHARED_PERCENTAGE -> {
                if (ownerPercentage < 0.0 || partnerPercentage < 0.0) {
                    "Labour percentages cannot be negative"
                } else if (kotlin.math.abs((ownerPercentage + partnerPercentage) - 100.0) > 0.01) {
                    "Shared labour percentages must total 100%"
                } else null
            }
        }
    }
}

/**
 * Work Division Rules Payer (3-way toggle: OWNER | PARTNER | BOTH)
 * OWNER = 100% Owner pays
 * PARTNER = 100% Bataidar pays
 * BOTH = Shared according to agreement's share percentage (e.g., 50/50)
 */
enum class WorkExpensePayer(val code: String, val labelEn: String, val labelMr: String) {
    OWNER("OWNER", "OWNER", "मालक (OWNER)"),
    PARTNER("PARTNER", "PARTNER", "बटाईदार (PARTNER)"),
    BOTH("BOTH", "BOTH", "दोघे (BOTH)");

    companion object {
        fun fromString(value: String?): WorkExpensePayer =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: BOTH
    }
}

/**
 * 15 Standard Agricultural Work Categories for Work Division Rules & Add Expense Activity Grid
 */
enum class StandardWorkRuleCategory(
    val code: String,
    val emoji: String,
    val titleEn: String,
    val titleMr: String,
    val legacyWorkCategory: ExpenseWorkCategory,
    val defaultPayer: WorkExpensePayer = WorkExpensePayer.BOTH
) {
    PLOUGH("PLOUGH", "🚜", "PLOUGH", "नांगरणी (PLOUGH)", ExpenseWorkCategory.LAND_PREPARATION, WorkExpensePayer.OWNER),
    TRACTOR_PALLI("TRACTOR_PALLI", "🚜", "TRACTOR PALLI", "ट्रॅक्टर पाळी", ExpenseWorkCategory.LAND_PREPARATION, WorkExpensePayer.OWNER),
    ROTAVATOR("ROTAVATOR", "🚜", "ROTAVATOR", "रोटाव्हेटर", ExpenseWorkCategory.LAND_PREPARATION, WorkExpensePayer.OWNER),
    CULTIVATOR("CULTIVATOR", "🚜", "CULTIVATOR", "कल्टिव्हेटर", ExpenseWorkCategory.LAND_PREPARATION, WorkExpensePayer.BOTH),
    WEED_REMOVE("WEED_REMOVE", "🌱", "WEED REMOVE", "तण काढणे / निंदणी", ExpenseWorkCategory.HERBICIDE, WorkExpensePayer.PARTNER),
    SEEDS("SEEDS", "🌾", "SEEDS", "बियाणे", ExpenseWorkCategory.SEEDS, WorkExpensePayer.BOTH),
    SOWING("SOWING", "🚜", "SOWING", "पेरणी", ExpenseWorkCategory.LAND_PREPARATION, WorkExpensePayer.BOTH),
    IRRIGATION("IRRIGATION", "💧", "IRRIGATION", "पाणी व्यवस्थापन", ExpenseWorkCategory.IRRIGATION, WorkExpensePayer.PARTNER),
    SPRAYING("SPRAYING", "🎽", "SPRAYING", "फवारणी", ExpenseWorkCategory.INSECTICIDE_FUNGICIDE, WorkExpensePayer.BOTH),
    FERTILIZER("FERTILIZER", "🧪", "FERTILIZER", "खते", ExpenseWorkCategory.FERTILIZER, WorkExpensePayer.BOTH),
    TRACTOR("TRACTOR", "🚜", "TRACTOR", "ट्रॅक्टर काम", ExpenseWorkCategory.MACHINERY_FUEL, WorkExpensePayer.BOTH),
    HARVESTING("HARVESTING", "🌾", "HARVESTING", "काढणी व मळणी", ExpenseWorkCategory.HARVESTING, WorkExpensePayer.BOTH),
    LABOUR("LABOUR", "👷", "LABOUR", "मजुरी", ExpenseWorkCategory.LABOUR, WorkExpensePayer.PARTNER),
    TRANSPORT("TRANSPORT", "🚛", "TRANSPORT", "वाहतूक", ExpenseWorkCategory.TRANSPORT, WorkExpensePayer.BOTH),
    ELECTRICITY("ELECTRICITY", "⚡", "ELECTRICITY", "वीज बिल", ExpenseWorkCategory.IRRIGATION, WorkExpensePayer.OWNER);

    companion object {
        fun fromCode(code: String?): StandardWorkRuleCategory? =
            values().firstOrNull {
                it.code.equals(code, ignoreCase = true) ||
                    it.titleEn.equals(code, ignoreCase = true)
            }

        fun defaultRulesMap(): Map<StandardWorkRuleCategory, WorkExpensePayer> =
            values().associateWith { it.defaultPayer }
    }
}

/**
 * Dynamic Custom Work Rule for Batai Agreements (e.g., "BAGGS FOR STORAGES", "TADPATRI", "COTTEN COLLECTION")
 */
@IgnoreExtraProperties
data class CustomWorkRule(
    val id: String = "",
    val title: String = "",
    val payer: String = WorkExpensePayer.BOTH.name
) {
    @get:Exclude val payerEnum: WorkExpensePayer get() = WorkExpensePayer.fromString(payer)
}

/**
 * Section D: Batai Agreement Record
 */
@IgnoreExtraProperties
data class BataiAgreement(
    val id: String = "",
    val ownerId: String = "",
    val farmId: String = "",
    val assignmentId: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val scope: String = AssignmentScope.ENTIRE_FARM.name,
    val applicablePlotIds: List<String> = emptyList(),
    val effectiveStartDateMillis: Long = System.currentTimeMillis(),
    val effectiveEndDateMillis: Long? = null,
    val status: String = AgreementStatus.ACTIVE.name,
    val profitSharingMethod: String = ProfitSharingMethod.PERCENTAGE.name,
    val ownerProfitPercentage: Double = 50.0,
    val partnerProfitPercentage: Double = 50.0,
    val expenseRules: List<ExpenseResponsibilityRule> = emptyList(),
    val labourRule: LabourResponsibilityRule = LabourResponsibilityRule(),
    val workDivisionRules: Map<String, String> = emptyMap(),
    val customWorkRules: List<CustomWorkRule> = emptyList(),
    val notes: String = "",
    @get:PropertyName("isArchived") @field:PropertyName("isArchived") val isArchived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val scopeEnum: AssignmentScope get() = AssignmentScope.fromString(scope)
    @get:Exclude val statusEnum: AgreementStatus get() = AgreementStatus.fromString(status)
    @get:Exclude val profitMethodEnum: ProfitSharingMethod get() = ProfitSharingMethod.fromString(profitSharingMethod)

    fun validate(): String? {
        if (ownerId.isBlank()) return "Owner ID is required"
        if (farmId.isBlank()) return "Farm ID is required"
        if (partnerId.isBlank()) return "Partner ID is required"
        if (profitMethodEnum == ProfitSharingMethod.PERCENTAGE) {
            if (ownerProfitPercentage < 0.0 || partnerProfitPercentage < 0.0) {
                return "Profit sharing percentages cannot be negative"
            }
            val totalProfit = ownerProfitPercentage + partnerProfitPercentage
            if (kotlin.math.abs(totalProfit - 100.0) > 0.01) {
                return "Profit sharing percentages must total exactly 100% (currently ${totalProfit}%)"
            }
        }
        for (rule in expenseRules) {
            val ruleErr = rule.validate()
            if (ruleErr != null) return "Expense rule error (${rule.categoryEnum.labelEn}): $ruleErr"
        }
        val labourErr = labourRule.validate()
        if (labourErr != null) return "Labour rule error: $labourErr"
        return null
    }

    fun getRuleForCategory(category: ExpenseWorkCategory): ExpenseResponsibilityRule {
        val explicit = expenseRules.firstOrNull { it.category == category.code }
        if (explicit != null && explicit.respTypeEnum != ResponsibilityType.UNCONFIGURED) {
            return explicit
        }
        // Fallback to workDivisionRules if mapped
        val matchingWorkCat = StandardWorkRuleCategory.values().firstOrNull { it.legacyWorkCategory == category }
        val payerCode = matchingWorkCat?.let { workDivisionRules[it.code] }
        if (payerCode != null) {
            return payerToResponsibilityRule(category.code, WorkExpensePayer.fromString(payerCode))
        }
        return explicit ?: ExpenseResponsibilityRule(category = category.code, responsibilityType = ResponsibilityType.UNCONFIGURED.name)
    }

    fun resolvePayerForActivity(activityCodeOrTitle: String): WorkExpensePayer? {
        if (activityCodeOrTitle.isBlank()) return null
        val direct = workDivisionRules[activityCodeOrTitle.uppercase()]
            ?: workDivisionRules.entries.firstOrNull { it.key.equals(activityCodeOrTitle, ignoreCase = true) }?.value
        if (direct != null) return WorkExpensePayer.fromString(direct)

        val customMatch = customWorkRules.firstOrNull {
            it.id.equals(activityCodeOrTitle, ignoreCase = true) ||
                it.title.equals(activityCodeOrTitle, ignoreCase = true)
        }
        if (customMatch != null) return customMatch.payerEnum

        val stdCat = StandardWorkRuleCategory.fromCode(activityCodeOrTitle)
        if (stdCat != null) {
            val rule = expenseRules.firstOrNull { it.category == stdCat.legacyWorkCategory.code }
            if (rule != null && rule.respTypeEnum != ResponsibilityType.UNCONFIGURED) {
                return when (rule.respTypeEnum) {
                    ResponsibilityType.OWNER_FULL -> WorkExpensePayer.OWNER
                    ResponsibilityType.PARTNER_FULL -> WorkExpensePayer.PARTNER
                    ResponsibilityType.SHARED_PERCENTAGE -> WorkExpensePayer.BOTH
                    ResponsibilityType.UNCONFIGURED -> null
                }
            }
            return stdCat.defaultPayer
        }
        return null
    }

    fun payerToResponsibilityRule(categoryCode: String, payer: WorkExpensePayer): ExpenseResponsibilityRule {
        return when (payer) {
            WorkExpensePayer.OWNER -> ExpenseResponsibilityRule(
                category = categoryCode,
                responsibilityType = ResponsibilityType.OWNER_FULL.name,
                ownerPercentage = 100.0,
                partnerPercentage = 0.0
            )
            WorkExpensePayer.PARTNER -> ExpenseResponsibilityRule(
                category = categoryCode,
                responsibilityType = ResponsibilityType.PARTNER_FULL.name,
                ownerPercentage = 0.0,
                partnerPercentage = 100.0
            )
            WorkExpensePayer.BOTH -> ExpenseResponsibilityRule(
                category = categoryCode,
                responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
                ownerPercentage = ownerProfitPercentage,
                partnerPercentage = partnerProfitPercentage
            )
        }
    }
}

/**
 * Section F: Accounting Separation Model (Designed for future expense & settlement engines)
 * Distinguishes economic responsibility from actual cash outlay.
 */
data class ExpenseAccountingAllocation(
    val expenseId: String = "",
    val agreementId: String = "",
    val farmId: String = "",
    val plotId: String? = null,
    val totalExpenseAmount: Double = 0.0,
    val category: String = ExpenseWorkCategory.OTHER.code,
    // 3 & 4. Economic responsibilities
    val ownerResponsibilityAmount: Double = 0.0,
    val partnerResponsibilityAmount: Double = 0.0,
    // 5 & 6. Actual payment details
    val actualPayer: String = "OWNER", // "OWNER" or "PARTNER"
    val amountActuallyPaid: Double = 0.0,
    // 7 & 8. Settlement adjustments
    val settlementAdjustment: Double = 0.0, // Difference between paid and responsible amount
    val advancesOrPreviousBalances: Double = 0.0,
    val remainingBalance: Double = 0.0
)

/**
 * Cash Advance given by the Farm Owner to a Bataidar partner (e.g., mid-season cash advance / uchal).
 * Tracked per agreement/partner and deducted in Section B Final Cash Settlement After Stock Sales.
 */
@IgnoreExtraProperties
data class BataiAdvance(
    val id: String = "",
    val ownerId: String = "",
    val agreementId: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val amountPaise: Long = 0L,
    val advanceDateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    @get:PropertyName("isVoided") @field:PropertyName("isVoided") val isVoided: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val amountRupees: Double get() = amountPaise / 100.0
}

