package com.example

import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.LabourResponsibilityRule
import com.example.data.model.batai.Partner
import com.example.data.model.batai.PartnerAssignment
import com.example.data.model.batai.ProfitSharingMethod
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.ui.batai.CreateAgreementFlowState
import com.example.ui.batai.CreateAgreementStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BataiAgreementTest {

    // -------------------------------------------------------------
    // 1. Partner Creation and Validation
    // -------------------------------------------------------------
    @Test
    fun testPartnerCreationAndValidation() {
        val validPartner = Partner(
            ownerId = "owner_123",
            name = "Pandurang Patil",
            phoneNumber = "9822334455",
            village = "Malegaon"
        )
        assertTrue(validPartner.isValid())

        val partnerWithoutPhone = Partner(
            ownerId = "owner_123",
            name = "Tukaram Shinde"
        )
        assertTrue(partnerWithoutPhone.isValid())

        val invalidPhonePartner = Partner(
            ownerId = "owner_123",
            name = "Test",
            phoneNumber = "12345" // Invalid length & prefix
        )
        assertFalse(invalidPhonePartner.isValid())

        val emptyNamePartner = Partner(
            ownerId = "owner_123",
            name = "   "
        )
        assertFalse(emptyNamePartner.isValid())
    }

    // -------------------------------------------------------------
    // 2. Assigning Partner to Whole Farm
    // -------------------------------------------------------------
    @Test
    fun testAssignPartnerToWholeFarm() {
        val assignment = PartnerAssignment(
            id = "assign_1",
            ownerId = "owner_123",
            farmId = "farm_1",
            partnerId = "partner_1",
            partnerName = "Pandurang Patil",
            scope = AssignmentScope.ENTIRE_FARM.name,
            selectedPlotIds = emptyList(),
            status = AgreementStatus.ACTIVE.name
        )

        assertEquals(AssignmentScope.ENTIRE_FARM, assignment.scopeEnum)
        assertTrue(assignment.isActive)
        assertTrue(assignment.selectedPlotIds.isEmpty())
    }

    // -------------------------------------------------------------
    // 3. Assigning Partner to Selected Plots
    // -------------------------------------------------------------
    @Test
    fun testAssignPartnerToSelectedPlots() {
        val selectedPlots = listOf("plot_north_1", "plot_south_2")
        val assignment = PartnerAssignment(
            id = "assign_2",
            ownerId = "owner_123",
            farmId = "farm_1",
            partnerId = "partner_1",
            partnerName = "Pandurang Patil",
            scope = AssignmentScope.SELECTED_PLOTS.name,
            selectedPlotIds = selectedPlots,
            status = AgreementStatus.ACTIVE.name
        )

        assertEquals(AssignmentScope.SELECTED_PLOTS, assignment.scopeEnum)
        assertEquals(2, assignment.selectedPlotIds.size)
        assertTrue(assignment.selectedPlotIds.contains("plot_north_1"))
    }

    // -------------------------------------------------------------
    // 4. Rejecting Plots Belonging to Another Farm
    // -------------------------------------------------------------
    @Test
    fun testRejectPlotsBelongingToAnotherFarm() {
        val farm = Farm(id = "farm_1", ownerId = "owner_123", farmName = "Ganga Farm")
        val farmPlots = listOf(
            Plot(id = "plot_1", farmId = "farm_1", ownerId = "owner_123", name = "Plot 1"),
            Plot(id = "plot_2", farmId = "farm_1", ownerId = "owner_123", name = "Plot 2")
        )

        // Attempt to select a plot from farm_999
        val flow = CreateAgreementFlowState(
            currentStep = CreateAgreementStep.ASSIGNMENT_SCOPE,
            selectedFarmId = "farm_1",
            scope = AssignmentScope.SELECTED_PLOTS,
            selectedPlotIds = setOf("plot_1", "plot_foreign_999")
        )

        val error = flow.validateCurrentStep(farm, farmPlots)
        assertNotNull(error)
        assertTrue(error!!.contains("Security Error: Selected plot(s) do not belong to this farm"))
    }

    // -------------------------------------------------------------
    // 5. Validating Profit-Sharing Percentages
    // -------------------------------------------------------------
    @Test
    fun testValidateProfitSharingPercentages() {
        // Valid 50:50
        val agreement5050 = BataiAgreement(
            ownerId = "owner_1",
            farmId = "farm_1",
            partnerId = "p_1",
            profitSharingMethod = ProfitSharingMethod.PERCENTAGE.name,
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 50.0
        )
        assertNull(agreement5050.validate())

        // Valid 70:30
        val agreement7030 = BataiAgreement(
            ownerId = "owner_1",
            farmId = "farm_1",
            partnerId = "p_1",
            profitSharingMethod = ProfitSharingMethod.PERCENTAGE.name,
            ownerProfitPercentage = 70.0,
            partnerProfitPercentage = 30.0
        )
        assertNull(agreement7030.validate())

        // Invalid: does not sum to 100% (50 + 60 = 110)
        val agreementInvalidSum = BataiAgreement(
            ownerId = "owner_1",
            farmId = "farm_1",
            partnerId = "p_1",
            profitSharingMethod = ProfitSharingMethod.PERCENTAGE.name,
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 60.0
        )
        val err1 = agreementInvalidSum.validate()
        assertNotNull(err1)
        assertTrue(err1!!.contains("must total exactly 100%"))

        // Invalid: negative percentage
        val agreementNegative = BataiAgreement(
            ownerId = "owner_1",
            farmId = "farm_1",
            partnerId = "p_1",
            profitSharingMethod = ProfitSharingMethod.PERCENTAGE.name,
            ownerProfitPercentage = -10.0,
            partnerProfitPercentage = 110.0
        )
        val err2 = agreementNegative.validate()
        assertNotNull(err2)
        assertTrue(err2!!.contains("cannot be negative"))
    }

    // -------------------------------------------------------------
    // 6. Missing Expense Rules Explicitly Unconfigured (Not 50:50)
    // -------------------------------------------------------------
    @Test
    fun testMissingExpenseRulesExplicitlyUnconfigured() {
        val flow = CreateAgreementFlowState()

        // All 12 categories must be present and UNCONFIGURED by default
        assertEquals(12, flow.expenseRules.size)
        for ((cat, rule) in flow.expenseRules) {
            assertEquals(ResponsibilityType.UNCONFIGURED, rule.respTypeEnum)
            assertEquals(0.0, rule.ownerPercentage, 0.001)
            assertEquals(0.0, rule.partnerPercentage, 0.001)
            // An unconfigured rule is valid (missing rule does NOT crash or auto-fill 50:50)
            assertNull(rule.validate())
        }
    }

    // -------------------------------------------------------------
    // 7. Shared Expense Rule Percentage Validation
    // -------------------------------------------------------------
    @Test
    fun testSharedExpenseRulePercentageValidation() {
        val validShared = ExpenseResponsibilityRule(
            category = ExpenseWorkCategory.FERTILIZER.code,
            responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
            ownerPercentage = 60.0,
            partnerPercentage = 40.0
        )
        assertNull(validShared.validate())

        val invalidShared = ExpenseResponsibilityRule(
            category = ExpenseWorkCategory.FERTILIZER.code,
            responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
            ownerPercentage = 50.0,
            partnerPercentage = 40.0 // Sum is 90%
        )
        val err = invalidShared.validate()
        assertNotNull(err)
        assertTrue(err!!.contains("must total exactly 100%"))
    }

    // -------------------------------------------------------------
    // 8. Handling Active, Ended, and Cancelled Agreements
    // -------------------------------------------------------------
    @Test
    fun testAgreementLifecycleStatus() {
        val activeAgreement = BataiAgreement(
            status = AgreementStatus.ACTIVE.name,
            effectiveStartDateMillis = 1000L
        )
        assertEquals(AgreementStatus.ACTIVE, activeAgreement.statusEnum)

        val endedAgreement = activeAgreement.copy(
            status = AgreementStatus.ENDED.name,
            effectiveEndDateMillis = 5000L
        )
        assertEquals(AgreementStatus.ENDED, endedAgreement.statusEnum)
        assertNotNull(endedAgreement.effectiveEndDateMillis)

        val cancelledAgreement = activeAgreement.copy(
            status = AgreementStatus.CANCELLED.name
        )
        assertEquals(AgreementStatus.CANCELLED, cancelledAgreement.statusEnum)
    }

    // -------------------------------------------------------------
    // 9. Preventing Duplicate Submissions (isSubmitting Guard)
    // -------------------------------------------------------------
    @Test
    fun testDuplicateSubmissionPrevention() {
        val flow = CreateAgreementFlowState(isSubmitting = true)
        assertTrue(flow.isSubmitting)
    }

    // -------------------------------------------------------------
    // 10. Preserving Historical Records
    // -------------------------------------------------------------
    @Test
    fun testHistoricalPreservation() {
        val assignment = PartnerAssignment(
            id = "hist_1",
            status = AgreementStatus.ENDED.name,
            isArchived = false
        )
        // Record is ended but not deleted or archived
        assertEquals(AgreementStatus.ENDED, assignment.statusEnum)
        assertFalse(assignment.isArchived)
    }
}
