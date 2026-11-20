package com.example

import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.ResponsibilityAllocation
import com.example.domain.report.BataiSettlementEngine
import com.example.domain.report.ResponsibilitySplit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BataiSettlementEngineTest {
    @Test
    fun categoryRuleResolvesResponsibilityAndUnknownRuleStaysUnconfigured() {
        val rule = ExpenseResponsibilityRule(
            category = ExpenseWorkCategory.FERTILIZER.code,
            responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
            ownerPercentage = 30.0,
            partnerPercentage = 70.0
        )
        val split = BataiSettlementEngine.resolveExpenseResponsibilities(10_001L, emptyList(), null, rule)
        assertEquals(3_000L, split?.ownerPaise)
        assertEquals(7_001L, split?.partnerPaise)
        assertNull(BataiSettlementEngine.resolveExpenseResponsibilities(10_001L, emptyList(), null, null))
        assertNull(BataiSettlementEngine.resolveExpenseResponsibilities(
            10_001L,
            listOf(ResponsibilityAllocation(party = "THIRD_PARTY", percentage = 100.0, amountPaise = 10_001L)),
            null,
            rule
        ))
    }

    @Test
    fun receiptsAreAllocatedByEconomicSharesAndCollector() {
        val shares = ResponsibilitySplit(ownerPaise = 6_000L, partnerPaise = 4_000L)
        val ownerCollected = BataiSettlementEngine.allocateReceipt(5_000L, shares, "OWNER")
        assertEquals(5_000L, ownerCollected?.ownerReceivedPaise)
        assertEquals(2_000L, ownerCollected?.ownerCollectedPartnerSharePaise)
        val partnerCollected = BataiSettlementEngine.allocateReceipt(5_000L, shares, "PARTNER")
        assertEquals(5_000L, partnerCollected?.partnerReceivedPaise)
        assertEquals(3_000L, partnerCollected?.partnerCollectedOwnerSharePaise)
        assertNull(BataiSettlementEngine.allocateReceipt(5_000L, shares, null))
        assertNull(BataiSettlementEngine.allocateReceipt(10_001L, shares, "OWNER"))
    }

    @Test
    fun settlementBalanceCombinesExpenseAndRevenueAmountsWithDocumentedSign() {
        val balance = BataiSettlementEngine.signedBalancePaise(
            ownerPaidPartnerExpensePaise = 2_000L,
            partnerPaidOwnerExpensePaise = 500L,
            ownerCollectedPartnerRevenuePaise = 1_000L,
            partnerCollectedOwnerRevenuePaise = 200L
        )
        assertEquals(700L, balance)
        assertTrue(balance > 0L) // Partner owes owner.
        assertTrue(BataiSettlementEngine.signedBalancePaise(0, 1_000, 0, 0) < 0) // Owner owes partner.
    }

    @Test
    fun signedBalanceIncludesOwnerAdvancesAndUnpaidFamilyLabourCredit() {
        val balance = BataiSettlementEngine.signedBalancePaise(
            ownerPaidPartnerExpensePaise = 50_000L,   // ₹500
            partnerPaidOwnerExpensePaise = 10_000L,   // ₹100
            ownerCollectedPartnerRevenuePaise = 0L,
            partnerCollectedOwnerRevenuePaise = 0L,
            unpaidPartnerFamilyLabourCreditPaise = 30_000L, // ₹300 credit to Bataidar
            ownerAdvancesToPartnerPaise = 100_000L          // ₹1,000 advance given by Owner
        )
        // +500 + 1000 - 100 - 300 = +₹1,100 (Partner owes Owner)
        assertEquals(110_000L, balance)
    }

    @Test
    fun sectionBStockSaleSettlementComputesOwnerPayableAndPartnerOwing() {
        // Partner Gross Share ₹50,000
        // - Owner paid partner expenses ₹12,000
        // + Partner paid owner expenses ₹2,000
        // + Unpaid family labour ₹4,000
        // - Cash advances by Owner ₹10,000
        // = ₹34,000 payable by Owner to Bataidar (positive)
        val payableToPartner = BataiSettlementEngine.computeStockSaleSettlementPayableToPartnerPaise(
            partnerGrossCropSharePaise = 5_000_000L,
            ownerPaidOnBehalfOfPartnerPaise = 1_200_000L,
            partnerPaidOnBehalfOfOwnerPaise = 200_000L,
            unpaidPartnerFamilyLabourPaise = 400_000L,
            ownerAdvancesToPartnerPaise = 1_000_000L
        )
        assertEquals(3_400_000L, payableToPartner)

        // When advances + owner-paid expenses exceed gross crop share + credits -> negative (Bataidar owes Owner)
        val partnerOwesOwner = BataiSettlementEngine.computeStockSaleSettlementPayableToPartnerPaise(
            partnerGrossCropSharePaise = 1_000_000L,
            ownerPaidOnBehalfOfPartnerPaise = 800_000L,
            partnerPaidOnBehalfOfOwnerPaise = 0L,
            unpaidPartnerFamilyLabourPaise = 100_000L,
            ownerAdvancesToPartnerPaise = 500_000L
        )
        assertEquals(-200_000L, partnerOwesOwner)
        assertTrue(partnerOwesOwner < 0L)
    }
}

