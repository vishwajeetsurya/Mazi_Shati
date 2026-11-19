package com.example.domain.expense

import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.BataiResponsibilityBreakdown
import com.example.data.model.expense.CropAllocationDetail
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ResponsibilityAllocation
import com.example.data.model.farm.SessionCrop
import kotlin.math.roundToLong

object CropAllocationEngine {

    /**
     * 1. DIRECT_CROP: 100% allocated to one selected crop.
     */
    fun allocateDirectCrop(
        amountPaise: Long,
        crop: SessionCrop
    ): List<CropAllocationDetail> {
        require(amountPaise > 0) { "Expense amount must be greater than zero." }
        return listOf(
            CropAllocationDetail(
                cropId = crop.id.ifBlank { crop.cropId },
                cropName = crop.cropName,
                allocatedAmountPaise = amountPaise,
                percentage = 100.0,
                allocatedArea = crop.allocatedArea,
                notes = "100% direct crop allocation"
            )
        )
    }

    /**
     * 2. SELECTED_CROPS: Equal split among explicitly selected crops with deterministic paise remainder.
     */
    fun allocateSelectedCropsEqual(
        amountPaise: Long,
        crops: List<SessionCrop>
    ): List<CropAllocationDetail> {
        require(amountPaise > 0) { "Expense amount must be greater than zero." }
        require(crops.isNotEmpty()) { "At least one crop must be selected." }

        val count = crops.size
        val baseShare = amountPaise / count
        var remainder = amountPaise % count

        return crops.map { crop ->
            val extraPaise = if (remainder > 0) {
                remainder--
                1L
            } else 0L

            val finalAmount = baseShare + extraPaise
            val percentage = (finalAmount.toDouble() / amountPaise.toDouble()) * 100.0

            CropAllocationDetail(
                cropId = crop.id.ifBlank { crop.cropId },
                cropName = crop.cropName,
                allocatedAmountPaise = finalAmount,
                percentage = percentage,
                allocatedArea = crop.allocatedArea,
                notes = "Split equally among selected crops"
            )
        }
    }

    /**
     * 3. AREA_WEIGHTED: Proportional to actual configured crop areas (in acres).
     */
    fun allocateAreaWeighted(
        amountPaise: Long,
        crops: List<SessionCrop>
    ): List<CropAllocationDetail> {
        require(amountPaise > 0) { "Expense amount must be greater than zero." }
        require(crops.isNotEmpty()) { "At least one crop must be selected for area-weighted allocation." }

        val totalArea = crops.sumOf { it.allocatedArea }
        if (totalArea <= 0.0) {
            return allocateSelectedCropsEqual(amountPaise, crops)
        }

        data class AreaAllocationIntermediary(
            val crop: SessionCrop,
            val area: Double,
            var rawPaise: Long,
            val fractionalRemainder: Double
        )

        val intermediaries = crops.map { crop ->
            val exactShare = (amountPaise.toDouble() * crop.allocatedArea) / totalArea
            val floorPaise = exactShare.toLong()
            val fraction = exactShare - floorPaise
            AreaAllocationIntermediary(crop, crop.allocatedArea, floorPaise, fraction)
        }

        val distributedTotal = intermediaries.sumOf { it.rawPaise }
        var remainder = amountPaise - distributedTotal

        val sortedByRemainder = intermediaries.sortedByDescending { it.fractionalRemainder }
        for (item in sortedByRemainder) {
            if (remainder <= 0) break
            item.rawPaise += 1L
            remainder -= 1L
        }

        return intermediaries.map { item ->
            val percentage = (item.rawPaise.toDouble() / amountPaise.toDouble()) * 100.0
            CropAllocationDetail(
                cropId = item.crop.id.ifBlank { item.crop.cropId },
                cropName = item.crop.cropName,
                allocatedAmountPaise = item.rawPaise,
                percentage = percentage,
                allocatedArea = item.area,
                notes = "Area weighted allocation (${item.area} / $totalArea acres)"
            )
        }
    }

    /**
     * 4. SOWING_RATIO: Proportional to explicit intercrop ratio (e.g. "6:1", "4:2", "3:1").
     */
    fun allocateSowingRatio(
        amountPaise: Long,
        crops: List<SessionCrop>,
        ratioString: String
    ): List<CropAllocationDetail> {
        require(amountPaise > 0) { "Expense amount must be greater than zero." }
        require(crops.isNotEmpty()) { "At least one crop required." }

        val parts = ratioString.split(":").mapNotNull { it.trim().toDoubleOrNull() }
        if (parts.size != crops.size || parts.sum() <= 0.0) {
            return allocateAreaWeighted(amountPaise, crops)
        }

        val totalWeight = parts.sum()

        data class RatioIntermediary(
            val crop: SessionCrop,
            val weight: Double,
            var rawPaise: Long,
            val fraction: Double
        )

        val intermediaries = crops.mapIndexed { index, crop ->
            val weight = parts[index]
            val exactShare = (amountPaise.toDouble() * weight) / totalWeight
            val floorPaise = exactShare.toLong()
            RatioIntermediary(crop, weight, floorPaise, exactShare - floorPaise)
        }

        var remainder = amountPaise - intermediaries.sumOf { it.rawPaise }
        val sorted = intermediaries.sortedByDescending { it.fraction }
        for (item in sorted) {
            if (remainder <= 0) break
            item.rawPaise += 1L
            remainder -= 1L
        }

        return intermediaries.mapIndexed { index, item ->
            val percentage = (item.rawPaise.toDouble() / amountPaise.toDouble()) * 100.0
            CropAllocationDetail(
                cropId = item.crop.id.ifBlank { item.crop.cropId },
                cropName = item.crop.cropName,
                allocatedAmountPaise = item.rawPaise,
                percentage = percentage,
                allocatedArea = item.crop.allocatedArea,
                notes = "Sowing ratio allocation (${parts[index]}:$totalWeight)"
            )
        }
    }

    /**
     * 5. MANUAL: User enters explicit paise allocations.
     */
    fun allocateManual(
        amountPaise: Long,
        allocations: List<Pair<SessionCrop, Long>>
    ): Result<List<CropAllocationDetail>> {
        if (amountPaise <= 0) {
            return Result.failure(IllegalArgumentException("Expense amount must be greater than zero."))
        }
        for ((_, paise) in allocations) {
            if (paise < 0) {
                return Result.failure(IllegalArgumentException("Allocated amounts cannot be negative."))
            }
        }
        val totalAllocated = allocations.sumOf { it.second }
        if (totalAllocated != amountPaise) {
            val diff = amountPaise - totalAllocated
            return Result.failure(
                IllegalArgumentException(
                    "Allocated total (₹${totalAllocated / 100.0}) does not match expense amount (₹${amountPaise / 100.0}). Difference: ₹${diff / 100.0}"
                )
            )
        }

        val details = allocations.map { (crop, paise) ->
            val percentage = (paise.toDouble() / amountPaise.toDouble()) * 100.0
            CropAllocationDetail(
                cropId = crop.id.ifBlank { crop.cropId },
                cropName = crop.cropName,
                allocatedAmountPaise = paise,
                percentage = percentage,
                allocatedArea = crop.allocatedArea,
                notes = "Manual crop allocation"
            )
        }
        return Result.success(details)
    }

    /**
     * Builds the `allocatedResponsibility` array from a calculated `BataiResponsibilityBreakdown`.
     */
    fun buildAllocatedResponsibilityList(
        breakdown: BataiResponsibilityBreakdown
    ): List<ResponsibilityAllocation> {
        if (!breakdown.isConfigured) return emptyList()
        return listOf(
            ResponsibilityAllocation(
                party = "OWNER",
                percentage = breakdown.ownerPercentage,
                amountPaise = breakdown.ownerAmountPaise
            ),
            ResponsibilityAllocation(
                party = "PARTNER",
                percentage = breakdown.partnerPercentage,
                amountPaise = breakdown.partnerAmountPaise
            )
        )
    }

    /**
     * Resolves economic responsibility (`allocatedResponsibility`) and actual cash disbursement (`paidBy`).
     * Supports explicit 3-way `WorkExpensePayer` overrides (`OWNER` | `PARTNER` | `BOTH`),
     * Batai Agreement `workDivisionRules` & `customWorkRules`, and legacy `expenseRules`.
     * If a Bataidar (`PARTNER`) pays ₹1,000 for a 50:50 shared expense, `settlementAdjustmentPaise`
     * records the Owner's ₹500 share to reimburse the Bataidar without creating a duplicate expense record.
     */
    fun calculateBataiResponsibility(
        amountPaise: Long,
        agreement: BataiAgreement?,
        category: ExpenseCategory,
        actualPayer: String, // "OWNER" or "PARTNER"
        customCategoryName: String = "",
        overridePayer: com.example.data.model.batai.WorkExpensePayer? = null
    ): BataiResponsibilityBreakdown {
        val normalizedPayer = actualPayer.uppercase()
        if (agreement == null || agreement.status != "ACTIVE") {
            if (overridePayer != null) {
                val syntheticAgreement = BataiAgreement(
                    id = agreement?.id ?: "",
                    status = "ACTIVE",
                    ownerProfitPercentage = agreement?.ownerProfitPercentage ?: 50.0,
                    partnerProfitPercentage = agreement?.partnerProfitPercentage ?: 50.0
                )
                return computeFromRule(
                    amountPaise = amountPaise,
                    agreementId = agreement?.id,
                    rule = syntheticAgreement.payerToResponsibilityRule(category.code, overridePayer),
                    categoryLabel = customCategoryName.ifBlank { category.labelEn },
                    normalizedPayer = normalizedPayer
                )
            }
            return BataiResponsibilityBreakdown(
                agreementId = null,
                isConfigured = false,
                ownerPercentage = 0.0,
                partnerPercentage = 0.0,
                ownerAmountPaise = 0L,
                partnerAmountPaise = 0L,
                actualPayer = normalizedPayer,
                actualAmountPaidPaise = amountPaise,
                settlementAdjustmentPaise = 0L,
                statusNote = "No active Batai agreement. Pending configuration."
            )
        }

        val rule = when {
            overridePayer != null -> agreement.payerToResponsibilityRule(category.code, overridePayer)
            customCategoryName.isNotBlank() && agreement.customWorkRules.any {
                it.title.equals(customCategoryName.trim(), ignoreCase = true)
            } -> {
                val customRule = agreement.customWorkRules.first {
                    it.title.equals(customCategoryName.trim(), ignoreCase = true)
                }
                agreement.payerToResponsibilityRule(category.code, customRule.payerEnum)
            }
            category.workRuleCode != null && agreement.workDivisionRules.containsKey(category.workRuleCode) -> {
                val payer = com.example.data.model.batai.WorkExpensePayer.fromString(
                    agreement.workDivisionRules[category.workRuleCode]
                )
                agreement.payerToResponsibilityRule(category.code, payer)
            }
            else -> agreement.getRuleForCategory(category.bataiWorkCategory)
        }

        return computeFromRule(
            amountPaise = amountPaise,
            agreementId = agreement.id,
            rule = rule,
            categoryLabel = customCategoryName.ifBlank { category.labelEn },
            normalizedPayer = normalizedPayer
        )
    }

    private fun computeFromRule(
        amountPaise: Long,
        agreementId: String?,
        rule: com.example.data.model.batai.ExpenseResponsibilityRule,
        categoryLabel: String,
        normalizedPayer: String
    ): BataiResponsibilityBreakdown {
        return when (rule.respTypeEnum) {
            ResponsibilityType.UNCONFIGURED -> {
                BataiResponsibilityBreakdown(
                    agreementId = agreementId,
                    isConfigured = false,
                    ownerPercentage = 0.0,
                    partnerPercentage = 0.0,
                    ownerAmountPaise = 0L,
                    partnerAmountPaise = 0L,
                    actualPayer = normalizedPayer,
                    actualAmountPaidPaise = amountPaise,
                    settlementAdjustmentPaise = 0L,
                    statusNote = "Expense category '$categoryLabel' is marked UNCONFIGURED in Batai agreement. Settlement pending."
                )
            }
            ResponsibilityType.OWNER_FULL -> {
                val ownerAmount = amountPaise
                val partnerAmount = 0L
                val adjustment = if (normalizedPayer == "PARTNER") {
                    // Partner paid on owner's behalf: owner owes partner the full amount
                    amountPaise
                } else 0L

                BataiResponsibilityBreakdown(
                    agreementId = agreementId,
                    isConfigured = true,
                    ownerPercentage = 100.0,
                    partnerPercentage = 0.0,
                    ownerAmountPaise = ownerAmount,
                    partnerAmountPaise = partnerAmount,
                    actualPayer = normalizedPayer,
                    actualAmountPaidPaise = amountPaise,
                    settlementAdjustmentPaise = adjustment,
                    statusNote = if (adjustment > 0) "100% Owner responsible; paid by Bataidar (reimbursable in settlement)" else "100% Owner responsible"
                )
            }
            ResponsibilityType.PARTNER_FULL -> {
                val ownerAmount = 0L
                val partnerAmount = amountPaise
                val adjustment = if (normalizedPayer == "OWNER") {
                    // Owner paid on partner's behalf: partner owes owner the full amount
                    amountPaise
                } else 0L

                BataiResponsibilityBreakdown(
                    agreementId = agreementId,
                    isConfigured = true,
                    ownerPercentage = 0.0,
                    partnerPercentage = 100.0,
                    ownerAmountPaise = ownerAmount,
                    partnerAmountPaise = partnerAmount,
                    actualPayer = normalizedPayer,
                    actualAmountPaidPaise = amountPaise,
                    settlementAdjustmentPaise = adjustment,
                    statusNote = if (adjustment > 0) "100% Bataidar responsible; paid by Owner (recoverable in settlement)" else "100% Bataidar responsible"
                )
            }
            ResponsibilityType.SHARED_PERCENTAGE -> {
                val ownerPct = rule.ownerPercentage
                val partnerPct = rule.partnerPercentage
                val ownerShare = ((amountPaise.toDouble() * ownerPct) / 100.0).roundToLong()
                val partnerShare = amountPaise - ownerShare

                val adjustment = if (normalizedPayer == "PARTNER") {
                    // Partner paid ₹1,000; responsible for ₹500 -> Owner reimburses partner ₹500
                    ownerShare
                } else {
                    // Owner paid ₹1,000; responsible for ₹500 -> Partner reimburses owner ₹500
                    partnerShare
                }

                BataiResponsibilityBreakdown(
                    agreementId = agreementId,
                    isConfigured = true,
                    ownerPercentage = ownerPct,
                    partnerPercentage = partnerPct,
                    ownerAmountPaise = ownerShare,
                    partnerAmountPaise = partnerShare,
                    actualPayer = normalizedPayer,
                    actualAmountPaidPaise = amountPaise,
                    settlementAdjustmentPaise = adjustment,
                    statusNote = "Shared responsibility: Owner ${ownerPct.toInt()}% (₹${ownerShare / 100.0}), Partner ${partnerPct.toInt()}% (₹${partnerShare / 100.0}). Paid by $normalizedPayer."
                )
            }
        }
    }
}
