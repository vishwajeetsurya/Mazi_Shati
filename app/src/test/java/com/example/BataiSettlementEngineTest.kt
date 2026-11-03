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
}
