package com.example

import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAdvance
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.ExpenseResponsibilityRule
import com.example.data.model.batai.ExpenseWorkCategory
import com.example.data.model.batai.LabourResponsibilityRule
import com.example.data.model.batai.ResponsibilityType
import com.example.data.model.batai.WorkExpensePayer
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
import com.example.data.model.labour.Worker
import com.example.data.model.labour.WorkerType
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

    @Test
    fun testPlotLevelSeparation16CategoryBreakdownWorkerEarningsAndSectionABSettlementWithAdvances() {
        // Farm with Plot 1 = Owned and Plot 2 = Assigned to Batai Partner
        val hybridFarm = Farm(id = "farm_hybrid", farmName = "Ganga Hybrid Farm", managementType = "PARTNER_MANAGED")
        val ownedPlot = Plot(id = "plot_owned", farmId = "farm_hybrid", name = "Plot 1 (Owned)", area = 4.0)
        val bataiPlot = Plot(id = "plot_batai", farmId = "farm_hybrid", name = "Plot 2 (Batai)", area = 6.0)

        val agreement = BataiAgreement(
            id = "ag_plot2",
            ownerId = "owner_1",
            farmId = "farm_hybrid",
            partnerId = "partner_ram",
            partnerName = "Ram Bataidar",
            scope = AssignmentScope.SELECTED_PLOTS.name,
            applicablePlotIds = listOf("plot_batai"),
            effectiveStartDateMillis = 0L,
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 50.0,
            workDivisionRules = mapOf(
                "SEEDS" to WorkExpensePayer.BOTH.name,
                "FERTILIZER" to WorkExpensePayer.PARTNER.name,
                "PLOUGH" to WorkExpensePayer.OWNER.name
            )
        )

        val workers = listOf(
            Worker(id = "w_daily", name = "Ajay Daily", workerType = WorkerType.DAILY.name),
            Worker(id = "w_fam", name = "Ram Wife", workerType = WorkerType.FAMILY_LABOUR.name, isBataiFamilyLabour = true, bataiPartnerId = "partner_ram")
        )

        // Owned Plot 1 expenses: Seeds ₹3,000 + Plough ₹1,000 + Daily Labour ₹1,000 = ₹5,000
        val ownedSeeds = Expense(
            id = "e_own_seeds", farmId = "farm_hybrid", plotId = "plot_owned",
            category = ExpenseCategory.SEEDS.name, amountPaise = 300_000L, expenseDateMillis = 100L
        )
        val ownedPlough = Expense(
            id = "e_own_plough", farmId = "farm_hybrid", plotId = "plot_owned",
            category = ExpenseCategory.PLOUGH.name, amountPaise = 100_000L, expenseDateMillis = 100L
        )
        val ownedSale = Sale(
            id = "s_own", farmId = "farm_hybrid", plotId = "plot_owned",
            totalAmountPaise = 2_000_000L, amountReceivedPaise = 2_000_000L, balanceDuePaise = 0L, saleDateMillis = 200L
        )

        // Batai Plot 2 expenses:
        // 1) Seeds ₹4,000 (BOTH 50/50 -> ₹2,000 Owner, ₹2,000 Partner), paid by OWNER upfront -> Owner paid ₹2,000 on behalf of Partner
        val bataiSeeds = Expense(
            id = "e_bat_seeds", farmId = "farm_hybrid", plotId = "plot_batai",
            category = ExpenseCategory.SEEDS.name, amountPaise = 400_000L, paidBy = "OWNER", expenseDateMillis = 100L
        )
        // 2) Fertilizer ₹2,000 (100% PARTNER), paid by OWNER upfront -> Owner paid ₹2,000 on behalf of Partner
        val bataiFertilizer = Expense(
            id = "e_bat_fert", farmId = "farm_hybrid", plotId = "plot_batai",
            category = ExpenseCategory.FERTILIZER.name, amountPaise = 200_000L, paidBy = "OWNER", expenseDateMillis = 100L
        )
        // 3) Plough ₹1,000 (100% OWNER), paid by PARTNER upfront -> Partner paid ₹1,000 on behalf of Owner
        val bataiPlough = Expense(
            id = "e_bat_plough", farmId = "farm_hybrid", plotId = "plot_batai",
            category = ExpenseCategory.PLOUGH.name, amountPaise = 100_000L, paidBy = "PARTNER", expenseDateMillis = 100L
        )

        // Batai Plot 2 Crop Sale: ₹20,000 (50/50 -> ₹10,000 Owner share, ₹10,000 Partner share), Owner collected cash
        val bataiSale = Sale(
            id = "s_bat", farmId = "farm_hybrid", plotId = "plot_batai", bataiAgreementId = "ag_plot2",
            totalAmountPaise = 2_000_000L, amountReceivedPaise = 2_000_000L, balanceDuePaise = 0L,
            cashReceivedBy = "OWNER", saleDateMillis = 200L
        )

        // Workers across Owned Plot 1 and Batai Plot 2:
        val attendances = listOf(
            // Daily worker works on Owned Plot (₹600) AND Batai Plot (₹400) -> Total ₹1,000
            LabourAttendance(
                id = "a_d1", farmId = "farm_hybrid", plotId = "plot_owned",
                workerId = "w_daily", workerName = "Ajay Daily", workerType = WorkerType.DAILY.name,
                workDateMillis = 120L, earnedAmountPaise = 60_000L
            ),
            LabourAttendance(
                id = "a_d2", farmId = "farm_hybrid", plotId = "plot_batai",
                workerId = "w_daily", workerName = "Ajay Daily", workerType = WorkerType.DAILY.name,
                workDateMillis = 125L, earnedAmountPaise = 40_000L
            ),
            // Bataidar family member works on Owned Plot (₹400) AND Batai Plot (₹500) -> Total ₹900
            LabourAttendance(
                id = "a_f1", farmId = "farm_hybrid", plotId = "plot_owned",
                workerId = "w_fam", workerName = "Ram Wife", workerType = WorkerType.FAMILY_LABOUR.name,
                workDateMillis = 130L, earnedAmountPaise = 40_000L,
                isFamilyLabour = true, isPartnerFamilyLabour = true, isBataiFamilyMember = true,
                bataiPartnerId = "partner_ram", bataiAgreementId = "ag_plot2"
            ),
            LabourAttendance(
                id = "a_f2", farmId = "farm_hybrid", plotId = "plot_batai",
                workerId = "w_fam", workerName = "Ram Wife", workerType = WorkerType.FAMILY_LABOUR.name,
                workDateMillis = 135L, earnedAmountPaise = 50_000L,
                isFamilyLabour = true, isPartnerFamilyLabour = true, isBataiFamilyMember = true,
                bataiPartnerId = "partner_ram", bataiAgreementId = "ag_plot2"
            )
        )

        // Payouts: Daily worker paid ₹700 (₹300 due), Family member paid ₹200 (₹700 unpaid due)
        val payouts = listOf(
            LabourPayout(id = "p_d1", workerId = "w_daily", workerName = "Ajay Daily", farmId = "farm_hybrid", amountPaise = 70_000L, payoutDateMillis = 150L),
            LabourPayout(id = "p_f1", workerId = "w_fam", workerName = "Ram Wife", farmId = "farm_hybrid", amountPaise = 20_000L, payoutDateMillis = 150L, isPartnerFamilyLabour = true)
        )

        // Owner Cash Advance to Bataidar: ₹3,000
        val advances = listOf(
            BataiAdvance(
                id = "adv_1", ownerId = "owner_1", agreementId = "ag_plot2",
                partnerId = "partner_ram", partnerName = "Ram Bataidar",
                farmId = "farm_hybrid", farmName = "Ganga Hybrid Farm",
                amountPaise = 300_000L, advanceDateMillis = 140L, note = "Mid-season cash advance"
            )
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(),
            farms = listOf(hybridFarm),
            plots = listOf(ownedPlot, bataiPlot),
            sessionCrops = emptyList(),
            expenses = listOf(ownedSeeds, ownedPlough, bataiSeeds, bataiFertilizer, bataiPlough),
            attendances = attendances,
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = listOf(ownedSale, bataiSale),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = listOf(agreement),
            labourPayouts = payouts,
            bataiAdvances = advances,
            workers = workers
        )

        // 1. Owned Farm P&L strictly captures ONLY Plot 1 (Owned)
        assertEquals(2_000_000L, report.ownerFarmsIncomePaise)
        // Owned Expenses = Seeds ₹3,000 + Plough ₹1,000 + Labour (₹600 + ₹400) = ₹5,000
        assertEquals(500_000L, report.ownerFarmsExpensePaise)
        assertEquals(1_500_000L, report.ownerFarmsNetProfitPaise)

        // 2. Owned 16-Category Spending Breakdown
        assertEquals(16, report.ownedCategoryBreakdown.size)
        val seedsCat = report.ownedCategoryBreakdown.first { it.categoryCode == ExpenseCategory.SEEDS.code }
        val ploughCat = report.ownedCategoryBreakdown.first { it.categoryCode == ExpenseCategory.PLOUGH.code }
        val labourCat = report.ownedCategoryBreakdown.first { it.categoryCode == ExpenseCategory.LABOUR.code }
        assertEquals(300_000L, seedsCat.amountPaise)
        assertEquals(60.0, seedsCat.percentageOfTotal, 0.01)
        assertEquals(100_000L, ploughCat.amountPaise)
        assertEquals(20.0, ploughCat.percentageOfTotal, 0.01)
        assertEquals(100_000L, labourCat.amountPaise)
        assertEquals(20.0, labourCat.percentageOfTotal, 0.01)
        assertEquals(100.0, report.ownedCategoryBreakdown.sumOf { it.percentageOfTotal }, 0.01)

        // 3. Worker Earnings Breakdown across Owned & Batai farms
        assertEquals(2, report.workerEarningsBreakdown.size)
        val dailySummary = report.workerEarningsBreakdown.first { it.workerId == "w_daily" }
        assertEquals(60_000L, dailySummary.ownedFarmsEarnedPaise)
        assertEquals(40_000L, dailySummary.bataiFarmsEarnedPaise)
        assertEquals(100_000L, dailySummary.totalEarnedPaise)
        assertEquals(70_000L, dailySummary.amountPaidPaise)
        assertEquals(30_000L, dailySummary.balanceDuePaise)

        val familySummary = report.workerEarningsBreakdown.first { it.workerId == "w_fam" }
        assertTrue(familySummary.isBataiFamilyMember)
        assertEquals(40_000L, familySummary.ownedFarmsEarnedPaise)
        assertEquals(50_000L, familySummary.bataiFarmsEarnedPaise)
        assertEquals(90_000L, familySummary.totalEarnedPaise)
        assertEquals(20_000L, familySummary.amountPaidPaise)
        assertEquals(70_000L, familySummary.balanceDuePaise)

        // 4. Batai Section A & Section B Settlement
        val batai = report.bataiSummaries.single()
        assertEquals(listOf("Plot 2 (Batai)"), batai.applicablePlotNames)
        assertEquals(1_000_000L, batai.partnerRevenueSharePaise) // ₹10,000 gross crop share
        assertEquals(400_000L, batai.partnerExpenseResponsibilityPaise) // ₹2,000 seeds + ₹2,000 fertilizer
        assertEquals(400_000L, batai.ownerPaidOnBehalfOfPartnerPaise)   // Owner paid both upfront
        assertEquals(100_000L, batai.partnerPaidOnBehalfOfOwnerPaise)   // Partner paid ₹1,000 plough upfront
        assertEquals(40_000L, batai.partnerFamilyLabourOnOwnerFarmsPaise)
        assertEquals(50_000L, batai.partnerFamilyLabourOnBataiFarmsPaise)
        assertEquals(90_000L, batai.partnerFamilyLabourIncomePaise)
        assertEquals(70_000L, batai.partnerFamilyLabourOutstandingPaise)
        assertEquals(300_000L, batai.ownerAdvancesToPartnerPaise)

        // Section A:
        // Net Crop Profit = ₹10,000 - ₹4,000 = ₹6,000 (600,000 paise)
        assertEquals(600_000L, batai.partnerNetCropProfitPaise)
        // Combined Profit = ₹6,000 + ₹900 family labour = ₹6,900 (690,000 paise)
        assertEquals(690_000L, batai.partnerTotalCombinedProfitPaise)

        // Section B:
        // Final Settlement Payable to Partner = ₹10,000 - ₹4,000 + ₹1,000 + ₹700 - ₹3,000 = ₹4,700 (470,000 paise)
        assertEquals(470_000L, batai.finalStockSaleSettlementPayableToPartnerPaise)
    }

    @Test
    fun testStrictOwnedVsBataiCropBreakdownSeparationAndBataiCategories() {
        val farm = Farm(id = "farm_1", farmName = "Hybrid Farm", managementType = "OWNER_MANAGED")
        val ownedPlot = Plot(id = "plot_own", farmId = "farm_1", name = "North Plot (Owned)", area = 5.0)
        val bataiPlot = Plot(id = "plot_bat", farmId = "farm_1", name = "South Plot (Batai)", area = 5.0)

        val agreement = BataiAgreement(
            id = "ag_south",
            farmId = "farm_1",
            partnerId = "partner_1",
            partnerName = "Ramesh",
            scope = AssignmentScope.SELECTED_PLOTS.name,
            applicablePlotIds = listOf("plot_bat"),
            effectiveStartDateMillis = 0L,
            ownerProfitPercentage = 50.0,
            partnerProfitPercentage = 50.0
        )

        val ownedSoybean = SessionCrop(
            id = "crop_own_soy",
            farmId = "farm_1",
            plotId = "plot_own",
            cropId = "soybean",
            cropName = "Soybean (Owned)",
            allocatedArea = 5.0
        )
        val bataiCotton = SessionCrop(
            id = "crop_bat_cot",
            farmId = "farm_1",
            plotId = "plot_bat",
            cropId = "cotton",
            cropName = "Cotton (Batai)",
            allocatedArea = 5.0
        )

        val ownedExpense = Expense(
            id = "exp_own",
            farmId = "farm_1",
            plotId = "plot_own",
            category = ExpenseCategory.SEEDS.name,
            amountPaise = 200_000L, // ₹2,000
            cropAllocationMethod = CropAllocationMethod.DIRECT_CROP.name,
            cropAllocations = listOf(
                CropAllocationDetail(cropId = "crop_own_soy", cropName = "Soybean (Owned)", allocatedAmountPaise = 200_000L, percentage = 100.0)
            )
        )
        val bataiExpense = Expense(
            id = "exp_bat",
            farmId = "farm_1",
            plotId = "plot_bat",
            category = ExpenseCategory.FERTILIZER.name,
            amountPaise = 350_000L, // ₹3,500
            cropAllocationMethod = CropAllocationMethod.DIRECT_CROP.name,
            cropAllocations = listOf(
                CropAllocationDetail(cropId = "crop_bat_cot", cropName = "Cotton (Batai)", allocatedAmountPaise = 350_000L, percentage = 100.0)
            )
        )

        val ownedSale = Sale(
            id = "sale_own",
            farmId = "farm_1",
            plotId = "plot_own",
            cropId = "crop_own_soy",
            totalAmountPaise = 1_500_000L,
            amountReceivedPaise = 1_500_000L
        )
        val bataiSale = Sale(
            id = "sale_bat",
            farmId = "farm_1",
            plotId = "plot_bat",
            cropId = "crop_bat_cot",
            bataiAgreementId = "ag_south",
            totalAmountPaise = 2_000_000L,
            amountReceivedPaise = 2_000_000L,
            cashReceivedBy = "OWNER"
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "farm_1"),
            farms = listOf(farm),
            plots = listOf(ownedPlot, bataiPlot),
            sessionCrops = listOf(ownedSoybean, bataiCotton),
            expenses = listOf(ownedExpense, bataiExpense),
            attendances = emptyList(),
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = listOf(ownedSale, bataiSale),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = listOf(agreement)
        )

        // Strict Owned vs Batai Crop Summaries separation
        assertEquals(1, report.ownedCropSummaries.size)
        assertEquals("crop_own_soy", report.ownedCropSummaries.single().cropId)
        assertEquals(false, report.ownedCropSummaries.single().isBataiManaged)
        assertEquals(200_000L, report.ownedCropSummaries.single().totalCostPaise)
        assertEquals(1_500_000L, report.ownedCropSummaries.single().grossRevenuePaise)

        assertEquals(1, report.bataiCropSummaries.size)
        assertEquals("crop_bat_cot", report.bataiCropSummaries.single().cropId)
        assertEquals(true, report.bataiCropSummaries.single().isBataiManaged)
        assertEquals(350_000L, report.bataiCropSummaries.single().totalCostPaise)
        assertEquals(2_000_000L, report.bataiCropSummaries.single().grossRevenuePaise)

        // Strict Owned vs Batai Plot Summaries separation
        assertEquals(1, report.ownedPlotSummaries.size)
        assertEquals("plot_own", report.ownedPlotSummaries.single().plotId)
        assertEquals(1, report.bataiPlotSummaries.size)
        assertEquals("plot_bat", report.bataiPlotSummaries.single().plotId)

        // Strict Owned vs Batai Category Breakdown separation
        assertEquals(200_000L, report.ownedCategoryBreakdown.first { it.categoryCode == ExpenseCategory.SEEDS.code }.amountPaise)
        assertEquals(0L, report.ownedCategoryBreakdown.first { it.categoryCode == ExpenseCategory.FERTILIZER.code }.amountPaise)
        assertEquals(350_000L, report.bataiCategoryBreakdown.first { it.categoryCode == ExpenseCategory.FERTILIZER.code }.amountPaise)
        assertEquals(0L, report.bataiCategoryBreakdown.first { it.categoryCode == ExpenseCategory.SEEDS.code }.amountPaise)
    }
}

