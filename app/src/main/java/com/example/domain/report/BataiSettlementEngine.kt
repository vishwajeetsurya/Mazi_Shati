package com.example.domain.report

import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.BataiResponsibilityBreakdown
import com.example.data.model.expense.ResponsibilityAllocation
import kotlin.math.roundToLong

data class ResponsibilitySplit(val ownerPaise: Long, val partnerPaise: Long) {
    init { require(ownerPaise >= 0L && partnerPaise >= 0L) }
    val totalPaise: Long get() = ownerPaise + partnerPaise
}

data class RevenueReceiptSettlement(
    val ownerReceivedPaise: Long,
    val partnerReceivedPaise: Long,
    val ownerCollectedPartnerSharePaise: Long,
    val partnerCollectedOwnerSharePaise: Long
)

object BataiSettlementEngine {
    fun resolveExpenseResponsibilities(
        totalPaise: Long,
        allocated: List<ResponsibilityAllocation>,
        savedBreakdown: BataiResponsibilityBreakdown?,
        agreementRule: ExpenseResponsibilityRule?
    ): ResponsibilitySplit? {
        require(totalPaise >= 0L)
        if (allocated.isNotEmpty()) {
            if (allocated.any { allocation ->
                    !allocation.party.equals("OWNER", true) && !allocation.party.equals("PARTNER", true) ||
                        allocation.percentage < 0.0 || allocation.amountPaise < 0L
                }
            ) return null
            val percentages = allocated.sumOf { it.percentage }
            val ownerExplicit = allocated.filter { it.party.equals("OWNER", true) }.sumOf { it.amountPaise }
            val partnerExplicit = allocated.filter { it.party.equals("PARTNER", true) }.sumOf { it.amountPaise }
            if (ownerExplicit + partnerExplicit == totalPaise && (ownerExplicit > 0L || partnerExplicit > 0L || totalPaise == 0L)) {
                return ResponsibilitySplit(ownerExplicit, partnerExplicit)
            }
            if (kotlin.math.abs(percentages - 100.0) <= 0.01) {
                val ownerPercent = allocated.filter { it.party.equals("OWNER", true) }.sumOf { it.percentage }
                val owner = (totalPaise * ownerPercent / 100.0).roundToLong().coerceIn(0L, totalPaise)
                return ResponsibilitySplit(owner, totalPaise - owner)
            }
        }

        if (savedBreakdown?.isConfigured == true) {
            if (savedBreakdown.ownerAmountPaise < 0L || savedBreakdown.partnerAmountPaise < 0L ||
                savedBreakdown.ownerPercentage < 0.0 || savedBreakdown.partnerPercentage < 0.0
            ) return null
            if (savedBreakdown.ownerAmountPaise + savedBreakdown.partnerAmountPaise == totalPaise) {
                return ResponsibilitySplit(savedBreakdown.ownerAmountPaise, savedBreakdown.partnerAmountPaise)
            }
            val percentageTotal = savedBreakdown.ownerPercentage + savedBreakdown.partnerPercentage
            if (kotlin.math.abs(percentageTotal - 100.0) <= 0.01) {
                val owner = (totalPaise * savedBreakdown.ownerPercentage / 100.0).roundToLong().coerceIn(0L, totalPaise)
                return ResponsibilitySplit(owner, totalPaise - owner)
            }
        }

        if (agreementRule == null || agreementRule.respTypeEnum == ResponsibilityType.UNCONFIGURED) return null
        val ownerPercent = when (agreementRule.respTypeEnum) {
            ResponsibilityType.OWNER_FULL -> 100.0
            ResponsibilityType.PARTNER_FULL -> 0.0
            ResponsibilityType.SHARED_PERCENTAGE -> agreementRule.ownerPercentage
            ResponsibilityType.UNCONFIGURED -> return null
        }
        if (ownerPercent !in 0.0..100.0 || agreementRule.validate() != null) return null
        val owner = (totalPaise * ownerPercent / 100.0).roundToLong().coerceIn(0L, totalPaise)
        return ResponsibilitySplit(owner, totalPaise - owner)
    }

    fun resolveRevenueShares(totalPaise: Long, storedOwnerPaise: Long, storedPartnerPaise: Long, ownerPercent: Double): ResponsibilitySplit? {
        require(totalPaise >= 0L)
        if (storedOwnerPaise >= 0L && storedPartnerPaise >= 0L && storedOwnerPaise + storedPartnerPaise == totalPaise) {
            return ResponsibilitySplit(storedOwnerPaise, storedPartnerPaise)
        }
        if (ownerPercent !in 0.0..100.0) return null
        val owner = (totalPaise * ownerPercent / 100.0).roundToLong().coerceIn(0L, totalPaise)
        return ResponsibilitySplit(owner, totalPaise - owner)
    }

    fun allocateReceipt(amountReceivedPaise: Long, shares: ResponsibilitySplit, receivedBy: String?): RevenueReceiptSettlement? {
        require(amountReceivedPaise >= 0L)
        if (amountReceivedPaise == 0L) return RevenueReceiptSettlement(0L, 0L, 0L, 0L)
        val totalShare = shares.totalPaise
        if (totalShare <= 0L || amountReceivedPaise > totalShare) return null
        val received = amountReceivedPaise
        val ownerEntitlement = (received * shares.ownerPaise.toDouble() / totalShare).roundToLong().coerceIn(0L, received)
        val partnerEntitlement = received - ownerEntitlement
        return when (receivedBy?.uppercase()) {
            "OWNER" -> RevenueReceiptSettlement(
                ownerReceivedPaise = received,
                partnerReceivedPaise = 0L,
                ownerCollectedPartnerSharePaise = partnerEntitlement,
                partnerCollectedOwnerSharePaise = 0L
            )
            "PARTNER", "BATAIDAR" -> RevenueReceiptSettlement(
                ownerReceivedPaise = 0L,
                partnerReceivedPaise = received,
                ownerCollectedPartnerSharePaise = 0L,
                partnerCollectedOwnerSharePaise = ownerEntitlement
            )
            else -> null
        }
    }

    /** Positive means the partner owes the owner; negative means the owner owes the partner. */
    fun signedBalancePaise(
        ownerPaidPartnerExpensePaise: Long,
        partnerPaidOwnerExpensePaise: Long,
        ownerCollectedPartnerRevenuePaise: Long,
        partnerCollectedOwnerRevenuePaise: Long,
        unpaidPartnerFamilyLabourCreditPaise: Long = 0L,
        ownerAdvancesToPartnerPaise: Long = 0L
    ): Long = ownerPaidPartnerExpensePaise + partnerCollectedOwnerRevenuePaise + ownerAdvancesToPartnerPaise -
        partnerPaidOwnerExpensePaise - ownerCollectedPartnerRevenuePaise -
        unpaidPartnerFamilyLabourCreditPaise

    /**
     * Section B — Final Cash Settlement After Stock Sales (from Partner's perspective):
     *   Bataidar Gross Crop Share
     *   - Bataidar Expenses Paid by Owner on His Behalf
     *   + Owner Expenses Paid by Bataidar on His Behalf
     *   + Unpaid Bataidar Family Labour Wages (Batai + Owned Farm)
     *   - Cash Advances Given by Owner
     *
     * Positive means Owner pays Bataidar; negative means Bataidar owes Owner.
     */
    fun computeStockSaleSettlementPayableToPartnerPaise(
        partnerGrossCropSharePaise: Long,
        ownerPaidOnBehalfOfPartnerPaise: Long,
        partnerPaidOnBehalfOfOwnerPaise: Long,
        unpaidPartnerFamilyLabourPaise: Long,
        ownerAdvancesToPartnerPaise: Long
    ): Long = partnerGrossCropSharePaise -
        ownerPaidOnBehalfOfPartnerPaise +
        partnerPaidOnBehalfOfOwnerPaise +
        unpaidPartnerFamilyLabourPaise -
        ownerAdvancesToPartnerPaise
}
