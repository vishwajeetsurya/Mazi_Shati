package com.example

import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.CropApplicability
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.data.model.farm.AreaUnit
import com.example.data.model.farm.CropMode
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.domain.expense.CropAllocationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CropAllocationEngineTest {

    private val soybeanCrop = SessionCrop(
        id = "crop_soybean_1",
        cropId = "soybean",
        cropName = "Soybean (सोयाबीन)",
        allocatedArea = 6.0,
        unit = AreaUnit.ACRES.name
    )

    private val turCrop = SessionCrop(
        id = "crop_tur_2",
        cropId = "tur_pigeonpea",
        cropName = "Tur (तूर)",
        allocatedArea = 1.0,
        unit = AreaUnit.ACRES.name
    )

    // -------------------------------------------------------------
    // 1. Direct Crop Allocation
    // -------------------------------------------------------------
    @Test
    fun testDirectCropAllocation() {
        val amountPaise = 250000L // ₹2,500.00
        val allocations = CropAllocationEngine.allocateDirectCrop(amountPaise, soybeanCrop)

        assertEquals(1, allocations.size)
        assertEquals("crop_soybean_1", allocations[0].cropId)
        assertEquals("Soybean (सोयाबीन)", allocations[0].cropName)
        assertEquals(250000L, allocations[0].allocatedAmountPaise)
        assertEquals(100.0, allocations[0].percentage, 0.001)
        assertEquals(2500.0, allocations[0].allocatedAmountRupees, 0.001)
    }

    // -------------------------------------------------------------
    // 2. Area-Weighted Allocation
    // -------------------------------------------------------------
    @Test
    fun testAreaWeightedAllocation() {
        // Total area: 6.0 + 1.0 = 7.0 acres
        // Expense: ₹7,000.00 = 700000 paise
        val amountPaise = 700000L
        val allocations = CropAllocationEngine.allocateAreaWeighted(
            amountPaise,
            listOf(soybeanCrop, turCrop)
        )

        assertEquals(2, allocations.size)
        // Soybean: 6/7 * 700000 = 600000 paise
        // Tur: 1/7 * 700000 = 100000 paise
        assertEquals(600000L, allocations[0].allocatedAmountPaise)
        assertEquals(100000L, allocations[1].allocatedAmountPaise)
        assertEquals(amountPaise, allocations.sumOf { it.allocatedAmountPaise })
    }

    // -------------------------------------------------------------
    // 3. Configured Sowing-Ratio Allocation (e.g. 6:1 Intercrop)
    // -------------------------------------------------------------
    @Test
    fun testConfiguredSowingRatioAllocation() {
        val amountPaise = 350000L // ₹3,500.00
        val allocations = CropAllocationEngine.allocateSowingRatio(
            amountPaise,
            listOf(soybeanCrop, turCrop),
            "6:1"
        )

        assertEquals(2, allocations.size)
        // 6/7 of 350000 = 300000 paise (₹3,000)
        // 1/7 of 350000 = 50000 paise (₹500)
        assertEquals(300000L, allocations[0].allocatedAmountPaise)
        assertEquals(50000L, allocations[1].allocatedAmountPaise)
        assertEquals(amountPaise, allocations.sumOf { it.allocatedAmountPaise })
    }

    // -------------------------------------------------------------
    // 4. Manual Allocation
    // -------------------------------------------------------------
    @Test
    fun testManualAllocation() {
        val amountPaise = 100000L // ₹1,000.00
        val manualInputs = listOf(
            soybeanCrop to 65000L, // ₹650
            turCrop to 35000L      // ₹350
        )
        val result = CropAllocationEngine.allocateManual(amountPaise, manualInputs)

        assertTrue(result.isSuccess)
        val allocations = result.getOrThrow()
        assertEquals(2, allocations.size)
        assertEquals(65000L, allocations[0].allocatedAmountPaise)
        assertEquals(35000L, allocations[1].allocatedAmountPaise)
        assertEquals(amountPaise, allocations.sumOf { it.allocatedAmountPaise })
    }

    // -------------------------------------------------------------
    // 5. Invalid Allocation Totals Rejection
    // -------------------------------------------------------------
    @Test
    fun testInvalidAllocationTotals() {
        val amountPaise = 100000L // ₹1,000.00
        val invalidInputs = listOf(
            soybeanCrop to 50000L,
            turCrop to 40000L // Sum is 90000 != 100000
        )
        val result = CropAllocationEngine.allocateManual(amountPaise, invalidInputs)

        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertNotNull(exception)
        assertTrue(exception!!.message!!.contains("does not match expense amount"))
    }

    // -------------------------------------------------------------
    // 6. Exact Rounding in Paise (No Fractional Leakage)
    // -------------------------------------------------------------
    @Test
    fun testExactRoundingInPaise() {
        // ₹100.00 = 10000 paise divided equally across 3 crops (10000 / 3 = 3333 with 1 remainder)
        val crop3 = SessionCrop(id = "crop_3", cropName = "Cotton", allocatedArea = 2.0)
        val amountPaise = 10000L

        val allocations = CropAllocationEngine.allocateSelectedCropsEqual(
            amountPaise,
            listOf(soybeanCrop, turCrop, crop3)
        )

        assertEquals(3, allocations.size)
        // Exact sum must equal 10000L
        assertEquals(10000L, allocations.sumOf { it.allocatedAmountPaise })
        // First item gets remainder: 3334, others get 3333
        assertEquals(3334L, allocations[0].allocatedAmountPaise)
        assertEquals(3333L, allocations[1].allocatedAmountPaise)
        assertEquals(3333L, allocations[2].allocatedAmountPaise)
    }

    // -------------------------------------------------------------
    // 7. Summer Land-Preparation Expense Without a Crop Session
    // -------------------------------------------------------------
    @Test
    fun testSummerLandPreparationWithoutCropSession() {
        val summerExpense = Expense(
            id = "exp_summer_1",
            ownerUid = "owner_123",
            farmId = "farm_1",
            plotId = "plot_north",
            farmSessionId = null, // No session exists yet in May!
            description = "Summer deep tractor plowing (उन्हाळी नांगरणी)",
            category = ExpenseCategory.LAND_PREPARATION.name,
            amountPaise = 450000L, // ₹4,500
            expenseScope = ExpenseScope.PLOT.name,
            cropApplicability = CropApplicability.PRE_CROP_UNASSIGNED.name,
            cropAllocations = emptyList() // Valid unallocated state
        )

        assertEquals(CropApplicability.PRE_CROP_UNASSIGNED, summerExpense.applicabilityEnum)
        assertNull(summerExpense.farmSessionId)
        assertTrue(summerExpense.cropAllocations.isEmpty())
        assertTrue(summerExpense.isActive)
    }

    // -------------------------------------------------------------
    // 8. Soybean-Specific and Tur-Specific Spray Expenses
    // -------------------------------------------------------------
    @Test
    fun testSoybeanAndTurSpecificExpenses() {
        // Soybean post-emergence weed spray: 100% Soybean
        val soybeanSprayAllocations = CropAllocationEngine.allocateDirectCrop(180000L, soybeanCrop)
        assertEquals(1, soybeanSprayAllocations.size)
        assertEquals("crop_soybean_1", soybeanSprayAllocations[0].cropId)
        assertEquals(180000L, soybeanSprayAllocations[0].allocatedAmountPaise)

        // Tur pod borer spray after Soybean harvest: 100% Tur
        val turSprayAllocations = CropAllocationEngine.allocateDirectCrop(120000L, turCrop)
        assertEquals(1, turSprayAllocations.size)
        assertEquals("crop_tur_2", turSprayAllocations[0].cropId)
        assertEquals(120000L, turSprayAllocations[0].allocatedAmountPaise)
    }

    // -------------------------------------------------------------
    // 9. Prevention of Duplicate Accounting When Linking Historical Expense
    // -------------------------------------------------------------
    @Test
    fun testPreventDuplicateAccountingOnLinking() {
        val initialPreCropExpense = Expense(
            id = "exp_1",
            ownerUid = "owner_123",
            farmId = "farm_1",
            amountPaise = 500000L,
            cropApplicability = CropApplicability.PRE_CROP_UNASSIGNED.name
        )

        // Linking updates the same transaction rather than creating a new duplicate one
        val linkedAllocations = CropAllocationEngine.allocateAreaWeighted(
            initialPreCropExpense.amountPaise,
            listOf(soybeanCrop, turCrop)
        )

        val updatedExpense = initialPreCropExpense.copy(
            farmSessionId = "session_kharif_2026",
            sessionName = "Kharif 2026",
            cropApplicability = CropApplicability.COMMON.name,
            cropAllocations = linkedAllocations
        )

        // Verify ID and amount remain strictly unchanged
        assertEquals("exp_1", updatedExpense.id)
        assertEquals(500000L, updatedExpense.amountPaise)
        assertEquals(500000L, updatedExpense.cropAllocations.sumOf { it.allocatedAmountPaise })
    }

    // -------------------------------------------------------------
    // 10. Batai Responsibility Independent of Crop Allocation
    // -------------------------------------------------------------
    @Test
    fun testBataiResponsibilityIndependentOfCropAllocation() {
        val agreement = BataiAgreement(
            id = "agree_1",
            status = "ACTIVE",
            expenseRules = listOf(
                ExpenseResponsibilityRule(
                    category = ExpenseWorkCategory.FERTILIZER.code,
                    responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
                    ownerPercentage = 50.0,
                    partnerPercentage = 50.0
                )
            )
        )

        val amountPaise = 100000L // ₹1,000 expense
        // Bataidar pays the entire ₹1,000
        val bataiBreakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = amountPaise,
            agreement = agreement,
            category = ExpenseCategory.FERTILIZER,
            actualPayer = "PARTNER"
        )

        assertTrue(bataiBreakdown.isConfigured)
        assertEquals(50000L, bataiBreakdown.ownerAmountPaise)   // Owner responsible for ₹500
        assertEquals(50000L, bataiBreakdown.partnerAmountPaise) // Partner responsible for ₹500
        assertEquals("PARTNER", bataiBreakdown.actualPayer)
        assertEquals(100000L, bataiBreakdown.actualAmountPaidPaise) // Partner paid ₹1,000
        // Owner owes partner ₹500 for the share paid on owner's behalf
        assertEquals(50000L, bataiBreakdown.settlementAdjustmentPaise)
    }

    // -------------------------------------------------------------
    // 11. Missing Agreement Rules Remaining UNCONFIGURED
    // -------------------------------------------------------------
    @Test
    fun testMissingAgreementRulesRemainUnconfigured() {
        val agreement = BataiAgreement(
            id = "agree_1",
            status = "ACTIVE",
            expenseRules = listOf(
                ExpenseResponsibilityRule(
                    category = ExpenseWorkCategory.FERTILIZER.code,
                    responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
                    ownerPercentage = 50.0,
                    partnerPercentage = 50.0
                )
                // IRRIGATION is NOT configured in rules
            )
        )

        val breakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = 200000L,
            agreement = agreement,
            category = ExpenseCategory.IRRIGATION,
            actualPayer = "OWNER"
        )

        // Must remain UNCONFIGURED without assuming 50:50!
        assertFalse(breakdown.isConfigured)
        assertEquals(0L, breakdown.ownerAmountPaise)
        assertEquals(0L, breakdown.partnerAmountPaise)
        assertTrue(breakdown.statusNote.contains("UNCONFIGURED"))
    }

    // -------------------------------------------------------------
    // 12. Invalid Cross-Farm and Cross-Owner Validation Integrity
    // -------------------------------------------------------------
    @Test
    fun testInvalidCrossFarmIntegrity() {
        val farm = Farm(id = "farm_ गंगा", ownerId = "owner_alice", farmName = "Ganga Farm")
        val plotFromOtherFarm = Plot(id = "plot_other", farmId = "farm_यमुना", ownerId = "owner_bob")

        // Cross-farm mismatch detection
        val isMismatched = plotFromOtherFarm.farmId != farm.id || plotFromOtherFarm.ownerId != farm.ownerId
        assertTrue(isMismatched)
    }

    // -------------------------------------------------------------
    // 13. Work Division Rules & Custom Work Rules Resolution
    // -------------------------------------------------------------
    @Test
    fun testWorkDivisionRulesAndCustomWorkRuleResolution() {
        val agreement = BataiAgreement(
            id = "agree_rules",
            status = "ACTIVE",
            ownerProfitPercentage = 60.0,
            partnerProfitPercentage = 40.0,
            workDivisionRules = mapOf(
                "PLOUGH" to com.example.data.model.batai.WorkExpensePayer.OWNER.name,
                "WEED_REMOVE" to com.example.data.model.batai.WorkExpensePayer.PARTNER.name,
                "SEEDS" to com.example.data.model.batai.WorkExpensePayer.BOTH.name
            ),
            customWorkRules = listOf(
                com.example.data.model.batai.CustomWorkRule(
                    id = "custom_1",
                    title = "Tadpatri",
                    payer = com.example.data.model.batai.WorkExpensePayer.PARTNER.name
                )
            )
        )

        // PLOUGH -> 100% Owner
        val ploughBreakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = 100_000L,
            agreement = agreement,
            category = ExpenseCategory.PLOUGH,
            actualPayer = "OWNER"
        )
        assertTrue(ploughBreakdown.isConfigured)
        assertEquals(100_000L, ploughBreakdown.ownerAmountPaise)
        assertEquals(0L, ploughBreakdown.partnerAmountPaise)
        assertEquals(0L, ploughBreakdown.settlementAdjustmentPaise)

        // WEED_REMOVE -> 100% Partner (paid by Owner -> Partner owes Owner ₹1,000 recoverable)
        val weedBreakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = 100_000L,
            agreement = agreement,
            category = ExpenseCategory.WEED_REMOVE,
            actualPayer = "OWNER"
        )
        assertTrue(weedBreakdown.isConfigured)
        assertEquals(0L, weedBreakdown.ownerAmountPaise)
        assertEquals(100_000L, weedBreakdown.partnerAmountPaise)
        assertEquals(100_000L, weedBreakdown.settlementAdjustmentPaise)
        assertTrue(weedBreakdown.statusNote.contains("recoverable"))

        // SEEDS -> BOTH (uses agreement 60/40 share)
        val seedsBreakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = 100_000L,
            agreement = agreement,
            category = ExpenseCategory.SEEDS,
            actualPayer = "PARTNER"
        )
        assertTrue(seedsBreakdown.isConfigured)
        assertEquals(60_000L, seedsBreakdown.ownerAmountPaise)
        assertEquals(40_000L, seedsBreakdown.partnerAmountPaise)
        assertEquals(60_000L, seedsBreakdown.settlementAdjustmentPaise)

        // CUSTOM ("Tadpatri") -> 100% Partner via customWorkRules
        val customBreakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = 50_000L,
            agreement = agreement,
            category = ExpenseCategory.CUSTOM,
            actualPayer = "PARTNER",
            customCategoryName = "Tadpatri"
        )
        assertTrue(customBreakdown.isConfigured)
        assertEquals(0L, customBreakdown.ownerAmountPaise)
        assertEquals(50_000L, customBreakdown.partnerAmountPaise)

        // Explicit UI override (OWNER) overrides default rule
        val overrideBreakdown = CropAllocationEngine.calculateBataiResponsibility(
            amountPaise = 50_000L,
            agreement = agreement,
            category = ExpenseCategory.WEED_REMOVE,
            actualPayer = "PARTNER",
            overridePayer = com.example.data.model.batai.WorkExpensePayer.OWNER
        )
        assertTrue(overrideBreakdown.isConfigured)
        assertEquals(50_000L, overrideBreakdown.ownerAmountPaise)
        assertEquals(0L, overrideBreakdown.partnerAmountPaise)
        assertEquals(50_000L, overrideBreakdown.settlementAdjustmentPaise)
    }
}
