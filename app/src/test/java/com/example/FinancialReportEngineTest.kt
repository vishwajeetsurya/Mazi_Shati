package com.example

import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.LabourResponsibilityRule
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.expense.BataiResponsibilityBreakdown
import com.example.data.model.expense.CropAllocationDetail
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ResponsibilityAllocation
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.example.data.model.inventory.CropCostAllocation
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.report.FinancialReportEngine
import com.example.domain.report.ReportFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialReportEngineTest {

    @Test
    fun testPseudoEmailConversion() {
        assertEquals(
            "9876543210@smartkrushi.app",
            UserPreferencesRepository.toPseudoEmail("9876543210")
        )
        assertEquals(
            "9876543210@smartkrushi.app",
            UserPreferencesRepository.toPseudoEmail("+91 98765-43210")
        )
    }

    @Test
    fun savedBataiRulesAndSaleCollectorDriveSettlementWithoutGuessingHistoricalCash() {
        val farm = Farm(id = "farm1", farmName = "Shared Farm")
        val agreement = BataiAgreement(
            id = "ag1",
            partnerId = "partner1",
            partnerName = "Ramesh",
            farmId = "farm1",
            effectiveStartDateMillis = 0L,
            expenseRules = listOf(
                ExpenseResponsibilityRule(
                    category = ExpenseWorkCategory.FERTILIZER.code,
                    responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
                    ownerPercentage = 50.0,
                    partnerPercentage = 50.0
                )
            )
        )
        val expense = Expense(
            id = "fertilizer-1", farmId = "farm1", category = ExpenseCategory.FERTILIZER.name,
            amountPaise = 10_000L, paidBy = "PARTNER"
        )
        val sale = Sale(
            id = "sale-1", farmId = "farm1", totalAmountPaise = 100_000L,
            amountReceivedPaise = 50_000L, balanceDuePaise = 50_000L,
            cashReceivedBy = "OWNER", bataiAgreementId = "ag1", saleDateMillis = 10L
        )
        fun reportFor(saleRecord: Sale) = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "farm1"), farms = listOf(farm), plots = emptyList(),
            sessionCrops = emptyList(), expenses = listOf(expense), attendances = emptyList(), inventoryItems = emptyList(),
            harvests = emptyList(), harvestLots = emptyList(), sales = listOf(saleRecord), buyers = emptyList(),
            irrigationRecords = emptyList(), bataiAgreements = listOf(agreement)
        )

        val report = reportFor(sale)
        val settlement = report.bataiSummaries.single()
        assertEquals(5_000L, settlement.ownerExpenseResponsibilityPaise)
        assertEquals(5_000L, settlement.partnerExpenseResponsibilityPaise)
        assertEquals(25_000L, settlement.ownerCollectedPartnerRevenuePaise)
        assertEquals(50_000L, settlement.ownerRevenueCashReceivedPaise)
        assertEquals(-30_000L, settlement.settlementBalancePaise)
        assertTrue(settlement.isRuleConfigured)

        val historicalWithoutCollector = reportFor(sale.copy(cashReceivedBy = null)).bataiSummaries.single()
        assertTrue(!historicalWithoutCollector.isRuleConfigured)
        assertEquals(1, historicalWithoutCollector.unconfiguredExpensesCount)
    }

    @Test
    fun testPaidByAndAllocatedResponsibilityNoDoubleCounting() {
        val farm = Farm(id = "farm1", farmName = "Ganga Sheti")
        val agreement = BataiAgreement(
            id = "ag1",
            partnerId = "partner1",
            partnerName = "Ramesh Bataidar",
            farmId = "farm1",
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 50.0
        )

        // Single ₹1,000 expense where Bataidar (`paidBy = "PARTNER"`) paid cash for a 50:50 shared expense
        val expense = Expense(
            id = "exp_batai_1000",
            farmId = "farm1",
            amountPaise = 100000L, // ₹1,000
            paidBy = "PARTNER",
            actualPayer = "PARTNER",
            allocatedResponsibility = listOf(
                ResponsibilityAllocation(party = "OWNER", percentage = 50.0, amountPaise = 50000L),
                ResponsibilityAllocation(party = "PARTNER", percentage = 50.0, amountPaise = 50000L)
            )
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "farm1"),
            farms = listOf(farm),
            plots = emptyList(),
            sessionCrops = emptyList(),
            expenses = listOf(expense),
            attendances = emptyList(),
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = emptyList(),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = listOf(agreement)
        )

        // Total expense in ledger is strictly ₹1,000 (no duplicate second expense)
        assertEquals(100000L, report.totalExpensesPaise)

        val bataiSummary = report.bataiSummaries.single()
        assertEquals(50000L, bataiSummary.ownerExpenseResponsibilityPaise)
        assertEquals(50000L, bataiSummary.partnerExpenseResponsibilityPaise)
        assertEquals(0L, bataiSummary.ownerActualPaidPaise)
        assertEquals(100000L, bataiSummary.partnerActualPaidPaise)
        assertEquals(50000L, bataiSummary.partnerPaidOnBehalfOfOwnerPaise) // ₹500 reimbursable to Bataidar
        assertEquals(-50000L, bataiSummary.settlementBalancePaise)          // Owner owes Bataidar ₹500
    }

    @Test
    fun partnerFamilyWagesAreReportedSeparatelyAndPayoutsAreNotCountedAgain() {
        val farm = Farm(id = "farm1", farmName = "Shared Farm")
        val agreement = BataiAgreement(
            id = "ag1",
            partnerId = "partner1",
            partnerName = "Ramesh",
            farmId = "farm1",
            effectiveStartDateMillis = 0L,
            labourRule = LabourResponsibilityRule(
                responsibilityType = ResponsibilityType.SHARED_PERCENTAGE.name,
                ownerPercentage = 50.0,
                partnerPercentage = 50.0
            )
        )
        val attendance = listOf(
            LabourAttendance(
                id = "family-work",
                farmId = "farm1",
                workerId = "partner-family",
                workerType = "FAMILY_LABOUR",
                workDateMillis = System.currentTimeMillis(),
                earnedAmountPaise = 30000L,
                payerType = "PARTNER_FAMILY",
                isPartnerFamilyLabour = true
            ),
            LabourAttendance(
                id = "hired-work",
                farmId = "farm1",
                workerId = "hired-worker",
                workDateMillis = System.currentTimeMillis(),
                earnedAmountPaise = 30000L
            )
        )
        val payouts = listOf(
            LabourPayout(
                id = "partner-family-pay",
                farmId = "farm1",
                workerId = "partner-family",
                amountPaise = 30000L,
                isPartnerFamilyLabour = true
            ),
            LabourPayout(
                id = "hired-pay",
                farmId = "farm1",
                workerId = "hired-worker",
                amountPaise = 30000L,
                payerType = "OWNER"
            )
        )
        val linkedPayoutExpense = Expense(
            id = "payout-expense",
            farmId = "farm1",
            category = ExpenseCategory.LABOUR.name,
            description = "Wage Settlement: Ramesh's family",
            amountPaise = 30000L,
            isLabourPayout = true
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "farm1"),
            farms = listOf(farm),
            plots = emptyList(),
            sessionCrops = emptyList(),
            expenses = listOf(linkedPayoutExpense),
            attendances = attendance,
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = emptyList(),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = listOf(agreement),
            labourPayouts = payouts
        )

        assertEquals(0L, report.totalExpensesPaise)
        assertEquals(60000L, report.totalLabourCostPaise)
        assertEquals(60000L, report.totalCostPaise)
        assertEquals(60000L, report.labourCashPayoutPaise)
        assertEquals(30000L, report.partnerFamilyLabourEarningsPaise)
        assertEquals(30000L, report.partnerFamilyLabourPaidPaise)

        val summary = report.bataiSummaries.single()
        assertEquals(15000L, summary.ownerExpenseResponsibilityPaise)
        assertEquals(15000L, summary.partnerExpenseResponsibilityPaise)
        assertEquals(30000L, summary.partnerFamilyLabourIncomePaise)
        assertEquals(30000L, summary.partnerFamilyLabourPaidPaise)
        assertEquals(0L, summary.partnerFamilyLabourOutstandingPaise)
        assertEquals(15000L, summary.ownerPaidOnBehalfOfPartnerPaise)
    }

    @Test
    fun testInventoryDieselPurchaseVsConsumptionNoSecondCashOutflow() {
        val farm = Farm(id = "farm1", farmName = "Ganga Sheti", totalArea = 5.0)
        val crop = SessionCrop(id = "crop1", cropId = "soybean", cropName = "Soybean", farmId = "farm1", allocatedArea = 5.0)

        // 1. Purchase 50 Liters of Diesel @ ₹95/L = ₹4,750 (recorded once as Cash Outflow Expense)
        val dieselPurchaseExpense = Expense(
            id = "exp_diesel_purchase",
            farmId = "farm1",
            category = ExpenseCategory.FUEL.name,
            amountPaise = 475000L, // ₹4,750 cash outflow
            cropAllocationMethod = CropAllocationMethod.UNALLOCATED.name
        )

        val dieselStock = InventoryItem(
            id = "inv_diesel",
            name = "Diesel Fuel",
            category = "DIESEL_FUEL",
            totalPurchasedQuantity = 50.0,
            remainingQuantity = 30.0, // 20 Liters consumed
            unit = "Liters",
            unitPricePaise = 9500L,
            linkedExpenseId = "exp_diesel_purchase"
        )

        // 2. Using 20 Liters of Diesel on Soybean creates a CropCostAllocation (₹1,900), NOT a second Expense
        val dieselCropAllocation = CropCostAllocation(
            id = "alloc_diesel_1",
            inventoryItemId = "inv_diesel",
            itemName = "Diesel Fuel",
            category = "DIESEL_FUEL",
            quantityConsumed = 20.0,
            unit = "Liters",
            unitPricePaise = 9500L,
            allocatedCostPaise = 190000L, // ₹1,900 allocated to Soybean
            farmId = "farm1",
            cropId = "crop1",
            cropName = "Soybean"
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "farm1"),
            farms = listOf(farm),
            plots = emptyList(),
            sessionCrops = listOf(crop),
            expenses = listOf(dieselPurchaseExpense),
            attendances = emptyList(),
            inventoryItems = listOf(dieselStock),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = emptyList(),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = emptyList(),
            cropCostAllocations = listOf(dieselCropAllocation)
        )

        // Total cash outflow remains ₹4,750 (no second cash outflow triggered by diesel usage!)
        assertEquals(475000L, report.totalExpensesPaise)
        assertEquals(475000L, report.totalCostPaise)

        // Meanwhile, Soybean's crop cost breakdown accurately reflects the ₹1,900 of consumed diesel
        val cropSummary = report.cropSummaries.single()
        assertEquals(190000L, cropSummary.allocatedExpensePaise)
        assertEquals(190000L, cropSummary.totalCostPaise)
    }

    @Test
    fun testFinancialReportAggregationAndNoDoubleCounting() {
        val farm = Farm(id = "farm1", farmName = "Ganga Sheti", totalArea = 10.0)
        val plot = Plot(id = "plot1", farmId = "farm1", name = "Plot 1", area = 5.0)
        val crop = SessionCrop(
            id = "crop1",
            cropId = "soybean",
            cropName = "Soybean",
            farmId = "farm1",
            plotId = "plot1",
            allocatedArea = 5.0
        )

        val expense1 = Expense(
            id = "exp1",
            farmId = "farm1",
            plotId = "plot1",
            amountPaise = 500000L,
            category = ExpenseCategory.SEEDS_TREATMENT.name,
            cropAllocationMethod = CropAllocationMethod.DIRECT_CROP.name,
            cropAllocations = listOf(
                CropAllocationDetail(
                    cropId = "crop1",
                    cropName = "Soybean",
                    allocatedAmountPaise = 500000L,
                    percentage = 100.0,
                    allocatedArea = 5.0
                )
            )
        )

        val expense2 = Expense(
            id = "exp2",
            farmId = "farm1",
            amountPaise = 200000L,
            category = ExpenseCategory.OTHER.name,
            cropAllocationMethod = CropAllocationMethod.UNALLOCATED.name
        )

        val labour = LabourAttendance(
            id = "lab1",
            farmId = "farm1",
            plotId = "plot1",
            cropId = "crop1",
            earnedAmountPaise = 150000L
        )

        val harvest = Harvest(
            id = "har1",
            farmId = "farm1",
            plotId = "plot1",
            cropId = "crop1",
            quantity = 20.0,
            unit = ProduceUnit.QUINTAL.name
        )

        val sale = Sale(
            id = "sale1",
            farmId = "farm1",
            plotId = "plot1",
            cropId = "crop1",
            buyerName = "Mandi Trader",
            quantitySold = 15.0,
            unit = ProduceUnit.QUINTAL.name,
            totalAmountPaise = 7500000L,
            amountReceivedPaise = 5000000L,
            balanceDuePaise = 2500000L
        )

        val filter = ReportFilterState(selectedFarmId = "farm1")

        val report = FinancialReportEngine.generateReport(
            filter = filter,
            farms = listOf(farm),
            plots = listOf(plot),
            sessionCrops = listOf(crop),
            expenses = listOf(expense1, expense2),
            attendances = listOf(labour),
            inventoryItems = emptyList(),
            harvests = listOf(harvest),
            harvestLots = emptyList(),
            sales = listOf(sale),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = emptyList()
        )

        assertEquals(700000L, report.totalExpensesPaise)
        assertEquals(500000L, report.allocatedCropExpensesPaise)
        assertEquals(200000L, report.unallocatedExpensesPaise)
        assertEquals(150000L, report.totalLabourCostPaise)
        assertEquals(850000L, report.totalCostPaise)
        assertEquals(7500000L, report.grossSalesPaise)
        assertEquals(5000000L, report.cashReceivedPaise)
        assertEquals(2500000L, report.outstandingReceivablesPaise)

        val netProfit = 7500000L - 850000L
        assertEquals(netProfit, report.netProfitPaise)

        assertNotNull(report.overallRoiPercentage)
        assertTrue(report.overallRoiPercentage!! > 0.0)

        assertEquals(1, report.cropSummaries.size)
        val cropSummary = report.cropSummaries[0]
        assertEquals("crop1", cropSummary.cropId)
        assertEquals(650000L, cropSummary.totalCostPaise)
        assertEquals(7500000L, cropSummary.grossRevenuePaise)
        assertEquals(6850000L, cropSummary.netProfitPaise)
        assertEquals(13700.0, cropSummary.profitPerAcreRupees!!, 0.01)
    }

    @Test
    fun testBataiSettlementReconciliation() {
        val farm = Farm(id = "farm1", farmName = "Ganga Sheti")
        val agreement = BataiAgreement(
            id = "ag1",
            partnerId = "partner1",
            partnerName = "Ramesh Bataidar",
            farmId = "farm1",
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 50.0
        )

        val expense = Expense(
            id = "exp1",
            farmId = "farm1",
            amountPaise = 100000L,
            actualPayer = "PARTNER",
            paidBy = "PARTNER",
            bataiBreakdown = BataiResponsibilityBreakdown(
                agreementId = "ag1",
                isConfigured = true,
                ownerPercentage = 50.0,
                partnerPercentage = 50.0,
                ownerAmountPaise = 50000L,
                partnerAmountPaise = 50000L,
                actualPayer = "PARTNER",
                actualAmountPaidPaise = 100000L
            )
        )

        val sale = Sale(
            id = "sale1",
            farmId = "farm1",
            bataiAgreementId = "ag1",
            totalAmountPaise = 1000000L,
            bataiOwnerSharePaise = 500000L,
            bataiPartnerSharePaise = 500000L
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "farm1"),
            farms = listOf(farm),
            plots = emptyList(),
            sessionCrops = emptyList(),
            expenses = listOf(expense),
            attendances = emptyList(),
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = listOf(sale),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = listOf(agreement)
        )

        assertEquals(1, report.bataiSummaries.size)
        val bataiSummary = report.bataiSummaries[0]
        assertEquals("partner1", agreement.partnerId)
        assertEquals(500000L, bataiSummary.ownerRevenueSharePaise)
        assertEquals(500000L, bataiSummary.partnerRevenueSharePaise)
        assertEquals(50000L, bataiSummary.ownerExpenseResponsibilityPaise)
        assertEquals(50000L, bataiSummary.partnerExpenseResponsibilityPaise)
        assertEquals(0L, bataiSummary.ownerActualPaidPaise)
        assertEquals(100000L, bataiSummary.partnerActualPaidPaise)
        assertEquals(-50000L, bataiSummary.settlementBalancePaise)
        assertTrue(bataiSummary.isRuleConfigured)
    }

    @Test
    fun testBataidarFamilyLabourCreditAcrossOwnerAndBataiFarmsAndStrictSeparation() {
        val ownerFarm = Farm(id = "owner_farm", farmName = "Owner Farm", managementType = "OWNER_MANAGED")
        val bataiFarm = Farm(id = "batai_farm", farmName = "Batai Farm", managementType = "PARTNER_MANAGED")

        val agreement = BataiAgreement(
            id = "ag_batai",
            partnerId = "partner_1",
            partnerName = "Suresh Bataidar",
            farmId = "batai_farm",
            effectiveStartDateMillis = 0L,
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 50.0
        )

        // Owner farm sale ₹10,000 & expense ₹2,000
        val ownerSale = Sale(
            id = "sale_owner",
            farmId = "owner_farm",
            totalAmountPaise = 1_000_000L,
            amountReceivedPaise = 1_000_000L,
            balanceDuePaise = 0L,
            saleDateMillis = 100L
        )
        val ownerExpense = Expense(
            id = "exp_owner",
            farmId = "owner_farm",
            amountPaise = 200_000L,
            expenseDateMillis = 100L
        )

        // Batai farm sale ₹6,000 (received by Partner -> Partner collected Owner's ₹3,000 share)
        val bataiSale = Sale(
            id = "sale_batai",
            farmId = "batai_farm",
            bataiAgreementId = "ag_batai",
            totalAmountPaise = 600_000L,
            amountReceivedPaise = 600_000L,
            balanceDuePaise = 0L,
            cashReceivedBy = "PARTNER",
            saleDateMillis = 100L
        )

        // Bataidar family member works on Owner's farm (₹400 via LabourAttendance) AND on Batai farm (₹300 via LABOUR Expense)
        val familyAttendanceOnOwnerFarm = LabourAttendance(
            id = "att_family_owner_farm",
            farmId = "owner_farm",
            workerId = "worker_family_1",
            workerName = "Suresh Wife",
            workerType = "FAMILY_LABOUR",
            workDateMillis = 100L,
            earnedAmountPaise = 40_000L, // ₹400
            isFamilyLabour = true,
            isPartnerFamilyLabour = true,
            isBataiFamilyMember = true,
            bataiPartnerId = "partner_1",
            bataiAgreementId = "ag_batai"
        )
        val familyExpenseOnBataiFarm = Expense(
            id = "exp_family_batai_farm",
            farmId = "batai_farm",
            category = ExpenseCategory.LABOUR.name,
            amountPaise = 30_000L, // ₹300
            expenseDateMillis = 100L,
            isBataiFamilyMember = true,
            bataiFamilyWorkerId = "worker_family_2",
            bataiPartnerId = "partner_1",
            bataiAgreementId = "ag_batai"
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(managementType = "OWNER_MANAGED"),
            farms = listOf(ownerFarm, bataiFarm),
            plots = emptyList(),
            sessionCrops = emptyList(),
            expenses = listOf(ownerExpense, familyExpenseOnBataiFarm),
            attendances = listOf(familyAttendanceOnOwnerFarm),
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = listOf(ownerSale, bataiSale),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = listOf(agreement)
        )

        // Strict Owner Farms separation: only Owner farm sale (₹10,000) and Owner farm cost (₹2,000 + ₹400 labour)
        assertEquals(1_000_000L, report.ownerFarmsIncomePaise)
        assertEquals(240_000L, report.ownerFarmsExpensePaise)
        assertEquals(760_000L, report.ownerFarmsNetProfitPaise)

        // Strict Batai Farms separation: only Batai farm sale (₹6,000) and Batai farm expense (₹300)
        assertEquals(600_000L, report.bataiFarmsIncomePaise)
        assertEquals(30_000L, report.bataiFarmsExpensePaise)

        // Bataidar Family Labour Earnings credited to settlement:
        // Partner collected Owner's ₹3,000 revenue share (+300,000 paise)
        // Minus ₹400 (Owner Farm family labour) + ₹300 (Batai Farm family labour) = ₹700 credit (-70,000 paise)
        // Net settlement = +230,000 paise (Partner owes Owner ₹2,300)
        val summary = report.bataiSummaries.single()
        assertEquals(40_000L, summary.partnerFamilyLabourOnOwnerFarmsPaise)
        assertEquals(30_000L, summary.partnerFamilyLabourOnBataiFarmsPaise)
        assertEquals(70_000L, summary.partnerFamilyLabourIncomePaise)
        assertEquals(70_000L, summary.partnerFamilyLabourOutstandingPaise)
        assertEquals(230_000L, summary.settlementBalancePaise)
        assertEquals(70_000L, report.bataiFarmsFamilyLabourCreditPaise)
        assertEquals(230_000L, report.bataiFarmsNetSettlementPaise)
    }
}
