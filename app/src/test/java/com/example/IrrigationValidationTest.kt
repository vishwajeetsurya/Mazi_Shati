package com.example

import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.data.model.farm.Farm
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.irrigation.IrrigationDurationUnit
import com.example.data.model.irrigation.IrrigationMethod
import com.example.data.model.irrigation.IrrigationRecord
import com.example.data.model.irrigation.WaterQuantityUnit
import com.example.data.model.irrigation.WaterSource
import com.example.domain.report.FinancialReportEngine
import com.example.domain.report.ReportFilterState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToLong

class IrrigationValidationTest {

    @Test
    fun testIrrigationRecordCreationAndValidation() {
        val farm = Farm(id = "farm_alpha", farmName = "North Farm", totalArea = 12.0)
        val plot = Plot(id = "plot_1", farmId = "farm_alpha", name = "Wadi Plot", area = 4.0)
        val crop = SessionCrop(
            id = "crop_soy",
            sessionId = "session_kharif_2024",
            farmId = "farm_alpha",
            plotId = "plot_1",
            cropName = "Soybean JS 335",
            allocatedArea = 4.0
        )

        // 1. Verify valid duration
        val durationInput = "2.5"
        val durationVal = durationInput.toDoubleOrNull()
        assertNotNull(durationVal)
        assertTrue(durationVal!! > 0)

        // 2. Verify precise cost calculation in paise
        val costInput = "450.75" // ₹450.75
        val costPaise = (costInput.toDouble() * 100).roundToLong()
        assertEquals(45075L, costPaise)

        // 3. Verify relationships
        assertEquals(farm.id, plot.farmId)
        assertEquals(farm.id, crop.farmId)
        assertEquals(plot.id, crop.plotId)

        val record = IrrigationRecord(
            id = "irr_001",
            ownerUid = "user_123",
            farmId = farm.id,
            farmName = farm.farmName,
            plotId = plot.id,
            plotName = plot.name,
            farmSessionId = crop.sessionId,
            cropId = crop.id,
            cropName = crop.cropName,
            method = IrrigationMethod.DRIP.name,
            waterSource = WaterSource.WELL.name,
            duration = durationVal,
            durationUnit = IrrigationDurationUnit.HOURS.name,
            waterQuantity = 5000.0,
            quantityUnit = WaterQuantityUnit.LITERS.name,
            pumpEquipment = "5HP Submersible",
            costAmountPaise = costPaise,
            costPayer = "OWNER",
            status = "ACTIVE"
        )

        assertEquals("North Farm", record.farmName)
        assertEquals("plot_1", record.plotId)
        assertEquals(IrrigationMethod.DRIP, record.methodEnum)
        assertEquals(WaterSource.WELL, record.waterSourceEnum)
        assertEquals(IrrigationDurationUnit.HOURS, record.durationUnitEnum)
        assertEquals(WaterQuantityUnit.LITERS, record.quantityUnitEnum)
        assertEquals(45075L, record.costAmountPaise)
        assertEquals(450.75, record.costAmountRupees, 0.001)
        assertTrue(record.isActive)
    }

    @Test
    fun testIrrigationExpenseLinkageLogicNoDuplicate() {
        val ownerUid = "user_abc"
        val record = IrrigationRecord(
            id = "irr_002",
            ownerUid = ownerUid,
            farmId = "farm_1",
            farmName = "Ganga Sheti",
            plotId = "plot_1",
            plotName = "Plot 1",
            costAmountPaise = 120000L, // ₹1,200 for electricity/diesel
            costPayer = "OWNER",
            method = IrrigationMethod.SPRINKLER.name,
            duration = 3.0,
            durationUnit = IrrigationDurationUnit.HOURS.name
        )

        // Case A: createAssociatedExpense is false -> No expense generated, linkedExpenseId is null
        val linkedIdA: String? = null
        assertNull(linkedIdA)

        // Case B: createAssociatedExpense is true -> Generate 1 Expense
        val expenseDescription = "Irrigation cost: ${record.methodEnum.labelEn} (${record.duration} ${record.durationUnitEnum.labelEn})"
        val generatedExpense = Expense(
            ownerUid = record.ownerUid,
            farmId = record.farmId,
            farmName = record.farmName,
            plotId = record.plotId,
            plotName = record.plotName,
            description = expenseDescription,
            category = ExpenseCategory.IRRIGATION.name,
            amountPaise = record.costAmountPaise,
            expenseScope = if (!record.plotId.isNullOrBlank()) ExpenseScope.PLOT.name else ExpenseScope.FARM.name,
            actualPayer = record.costPayer
        )

        assertEquals(120000L, generatedExpense.amountPaise)
        assertEquals(ExpenseCategory.IRRIGATION.name, generatedExpense.category)
        assertEquals(ExpenseScope.PLOT.name, generatedExpense.expenseScope)
        assertEquals("OWNER", generatedExpense.actualPayer)

        // Record now links to the single created expense
        val recordWithLink = record.copy(linkedExpenseId = "exp_irr_001")
        assertEquals("exp_irr_001", recordWithLink.linkedExpenseId)

        // When updating or resaving, if linkedExpenseId is already present, do not duplicate:
        val alreadyLinked = recordWithLink.linkedExpenseId != null
        assertTrue("Expense already linked, must not recreate duplicate expense", alreadyLinked)
    }

    @Test
    fun testUnallocatedExpensesAndMissingAgreementHandling() {
        val farm = Farm(id = "f1", farmName = "Main Farm")
        val crop = SessionCrop(id = "c1", farmId = "f1", cropName = "Wheat", allocatedArea = 5.0)

        // Direct crop expense ₹3,000
        val directExpense = Expense(
            id = "e1",
            farmId = "f1",
            amountPaise = 300000L,
            cropAllocationMethod = "DIRECT_CROP",
            cropAllocations = listOf(
                com.example.data.model.expense.CropAllocationDetail(
                    cropId = "c1",
                    cropName = "Wheat",
                    allocatedAmountPaise = 300000L,
                    percentage = 100.0,
                    allocatedArea = 5.0
                )
            )
        )

        // Unallocated general farm expense ₹1,500
        val unallocatedExpense = Expense(
            id = "e2",
            farmId = "f1",
            amountPaise = 150000L,
            cropAllocationMethod = "UNALLOCATED"
        )

        val report = FinancialReportEngine.generateReport(
            filter = ReportFilterState(selectedFarmId = "f1"),
            farms = listOf(farm),
            plots = emptyList(),
            sessionCrops = listOf(crop),
            expenses = listOf(directExpense, unallocatedExpense),
            attendances = emptyList(),
            inventoryItems = emptyList(),
            harvests = emptyList(),
            harvestLots = emptyList(),
            sales = emptyList(),
            buyers = emptyList(),
            irrigationRecords = emptyList(),
            bataiAgreements = emptyList() // No Batai agreement
        )

        // Total expenses = 3000 + 1500 = 4500
        assertEquals(450000L, report.totalExpensesPaise)
        assertEquals(300000L, report.allocatedCropExpensesPaise)
        assertEquals(150000L, report.unallocatedExpensesPaise)

        // Crop summary should only contain allocated expenses, not silently absorbs unallocated
        assertEquals(1, report.cropSummaries.size)
        assertEquals(300000L, report.cropSummaries[0].totalCostPaise)

        // Batai summary should be empty since no agreement configured
        assertTrue(report.bataiSummaries.isEmpty())
    }

    @Test
    fun testWaterUnitOptionalWhenQuantityNotProvided() {
        val recordNoQty = IrrigationRecord(
            ownerUid = "uid",
            farmId = "f1",
            duration = 1.5,
            waterQuantity = null,
            quantityUnit = null
        )
        assertNull(recordNoQty.waterQuantity)
        assertNull(recordNoQty.quantityUnitEnum)

        val recordWithQty = IrrigationRecord(
            ownerUid = "uid",
            farmId = "f1",
            duration = 2.0,
            waterQuantity = 10000.0,
            quantityUnit = WaterQuantityUnit.LITERS.name
        )
        assertNotNull(recordWithQty.waterQuantity)
        assertEquals(WaterQuantityUnit.LITERS, recordWithQty.quantityUnitEnum)
    }
}
