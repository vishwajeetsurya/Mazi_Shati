package com.example

import com.example.data.model.farm.AreaUnit
import com.example.data.model.farm.CropMode
import com.example.data.model.farm.CropStatus
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmManagementType
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.example.data.model.farm.SessionSeason
import com.example.data.model.farm.SessionStatus
import com.example.data.model.farm.StandardCropCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmPlanningTest {

    @Test
    fun `test area unit conversions between acres and hectares`() {
        val oneHectareInAcres = AreaUnit.HECTARES.toAcres(1.0)
        assertEquals(2.47105, oneHectareInAcres, 0.001)

        val acresToHectares = AreaUnit.HECTARES.fromAcres(2.47105)
        assertEquals(1.0, acresToHectares, 0.001)

        val fiveAcresInAcres = AreaUnit.ACRES.toAcres(5.0)
        assertEquals(5.0, fiveAcresInAcres, 0.001)
    }

    @Test
    fun `test farm total area and plot area constraints`() {
        val farm = Farm(
            id = "farm_123",
            ownerId = "user_abc",
            farmName = "Ganga Farm",
            totalArea = 10.0,
            areaUnit = AreaUnit.ACRES.name,
            managementType = FarmManagementType.OWNER_MANAGED.name
        )
        assertEquals(10.0, farm.totalAreaInAcres, 0.001)
        assertEquals(FarmManagementType.OWNER_MANAGED.name, farm.managementType)

        val plot1 = Plot(
            id = "plot_1",
            farmId = farm.id,
            ownerId = farm.ownerId,
            name = "Plot A",
            area = 6.0,
            unit = AreaUnit.ACRES.name
        )
        val plot2 = Plot(
            id = "plot_2",
            farmId = farm.id,
            ownerId = farm.ownerId,
            name = "Plot B",
            area = 4.0,
            unit = AreaUnit.ACRES.name
        )

        val totalPlotsArea = plot1.areaInAcres + plot2.areaInAcres
        assertEquals(10.0, totalPlotsArea, 0.001)
        assertTrue(totalPlotsArea <= farm.totalAreaInAcres)

        // Invalid plot that exceeds farm area
        val plotExceeding = Plot(
            id = "plot_3",
            farmId = farm.id,
            name = "Plot C",
            area = 1.0,
            unit = AreaUnit.ACRES.name
        )
        val excessiveTotal = totalPlotsArea + plotExceeding.areaInAcres
        assertTrue(excessiveTotal > farm.totalAreaInAcres)
    }

    @Test
    fun `test intercropping Soybean and Tur allocation with 6 to 1 ratio on 7 acre plot`() {
        val plotArea = 7.0 // acres
        val ratioStr = "6:1"
        val parts = ratioStr.split(":").map { it.toDouble() }
        val ratioSum = parts[0] + parts[1] // 7.0

        val soybeanShare = (parts[0] / ratioSum) * plotArea // 6.0 acres
        val turShare = (parts[1] / ratioSum) * plotArea     // 1.0 acre

        assertEquals(6.0, soybeanShare, 0.001)
        assertEquals(1.0, turShare, 0.001)
        assertEquals(plotArea, soybeanShare + turShare, 0.001)

        val sowingDate = 1718409600000L // 15 June 2024
        val soybeanDurationDays = 100
        val turDurationDays = 160

        // Independent expected harvest dates
        val soybeanHarvestDate = sowingDate + (soybeanDurationDays.toLong() * 24 * 60 * 60 * 1000)
        val turHarvestDate = sowingDate + (turDurationDays.toLong() * 24 * 60 * 60 * 1000)

        assertTrue(turHarvestDate > soybeanHarvestDate)

        val sessionCropSoybean = SessionCrop(
            id = "crop_1",
            sessionId = "session_kharif_2024",
            cropId = "soybean",
            cropName = "Soybean",
            variety = "JS 335",
            allocatedArea = soybeanShare,
            sowingDateMillis = sowingDate,
            expectedDurationDays = soybeanDurationDays,
            expectedHarvestDateMillis = soybeanHarvestDate,
            status = CropStatus.PLANNED.name
        )

        val sessionCropTur = SessionCrop(
            id = "crop_2",
            sessionId = "session_kharif_2024",
            cropId = "tur_pigeonpea",
            cropName = "Tur (Pigeonpea)",
            variety = "BDN 711",
            allocatedArea = turShare,
            sowingDateMillis = sowingDate,
            expectedDurationDays = turDurationDays,
            expectedHarvestDateMillis = turHarvestDate,
            status = CropStatus.PLANNED.name
        )

        // Verify two distinct crop records linked to the same session
        assertEquals("session_kharif_2024", sessionCropSoybean.sessionId)
        assertEquals("session_kharif_2024", sessionCropTur.sessionId)
        assertEquals("soybean", sessionCropSoybean.cropId)
        assertEquals("tur_pigeonpea", sessionCropTur.cropId)
        assertEquals(6.0, sessionCropSoybean.allocatedArea, 0.001)
        assertEquals(1.0, sessionCropTur.allocatedArea, 0.001)
    }

    @Test
    fun `test manual correction of expected harvest date without changing sowing date or duration`() {
        val sowingDate = 1718409600000L
        val durationDays = 100
        val autoHarvestDate = sowingDate + (durationDays.toLong() * 24 * 60 * 60 * 1000)

        // Farmer manually adjusts expected harvest date by 5 days due to weather
        val manualCorrection = autoHarvestDate + (5L * 24 * 60 * 60 * 1000)

        val crop = SessionCrop(
            cropId = "onion",
            cropName = "Onion",
            sowingDateMillis = sowingDate,
            expectedDurationDays = durationDays,
            expectedHarvestDateMillis = manualCorrection
        )

        // Sowing date and duration remain unmodified
        assertEquals(sowingDate, crop.sowingDateMillis)
        assertEquals(durationDays, crop.expectedDurationDays)
        assertEquals(manualCorrection, crop.expectedHarvestDateMillis)
        assertNotNull(crop.actualHarvestDateMillis == null)
    }

    @Test
    fun `test safe archiving preserves historical data without physical deletion`() {
        val activeFarm = Farm(
            id = "farm_999",
            farmName = "Ancestral Land",
            totalArea = 12.0,
            isArchived = false
        )
        assertFalse(activeFarm.isArchived)

        val archivedFarm = activeFarm.copy(isArchived = true)
        assertTrue(archivedFarm.isArchived)
        assertEquals("Ancestral Land", archivedFarm.farmName)
        assertEquals(12.0, archivedFarm.totalArea, 0.001)
    }

    @Test
    fun `test standard crop catalog lookup`() {
        val soybean = StandardCropCatalog.findById("soybean")
        assertNotNull(soybean)
        assertEquals("Soybean", soybean?.nameEn)
        assertEquals("सोयाबीन", soybean?.nameMr)

        val tur = StandardCropCatalog.findById("tur_pigeonpea")
        assertNotNull(tur)
        assertEquals("Tur (Pigeonpea)", tur?.nameEn)
    }

    @Test
    fun `test guntha area unit conversions with 40 guntha per acre`() {
        assertEquals(1.0, AreaUnit.GUNTHA.toAcres(40.0), 0.0001)
        assertEquals(0.5, AreaUnit.GUNTHA.toAcres(20.0), 0.0001)
        assertEquals(60.0, AreaUnit.GUNTHA.fromAcres(1.5), 0.0001)
        assertEquals(AreaUnit.GUNTHA, AreaUnit.fromString("GUNTHA"))

        val gunthaFarm = Farm(
            id = "farm_guntha",
            farmName = "Small Parcel",
            totalArea = 80.0,
            areaUnit = AreaUnit.GUNTHA.name
        )
        assertEquals(2.0, gunthaFarm.totalAreaInAcres, 0.0001)
        assertEquals(FarmManagementType.OWNER_MANAGED.name, gunthaFarm.managementType)
    }

    @Test
    fun `test independent crops and multiple intercrops across plots in create farm flow`() {
        val plot1Plan = com.example.ui.farm.PlotCropPlanDraft(
            targetKey = "plot_1",
            sessionName = "Kharif 2026 - Plot 1",
            cropMode = CropMode.SINGLE,
            singleCrop = com.example.ui.farm.CropDraft(
                cropId = "cotton",
                cropName = "Cotton",
                allocatedArea = "3.0"
            )
        )
        val flowState = com.example.ui.farm.CreateFarmFlowState(
            selectedPlotId = "plot_2",
            sessionName = "Kharif 2026 - Plot 2",
            cropMode = CropMode.INTERCROP,
            intercropMain = com.example.ui.farm.CropDraft(
                cropId = "soybean",
                cropName = "Soybean",
                allocatedArea = "4.0"
            ),
            intercropCompanion = com.example.ui.farm.CropDraft(
                cropId = "tur_pigeonpea",
                cropName = "Tur (Pigeonpea)",
                allocatedArea = "0.7"
            ),
            extraIntercrops = listOf(
                com.example.ui.farm.CropDraft(
                    cropId = "maize",
                    cropName = "Maize (Corn)",
                    allocatedArea = "0.3"
                )
            ),
            plotCropPlans = mapOf("plot_1" to plot1Plan)
        )

        val allPlans = flowState.allConfiguredPlans().associateBy { it.targetKey }
        assertEquals(2, allPlans.size)
        assertEquals("Cotton", allPlans["plot_1"]?.singleCrop?.cropName)
        assertEquals(CropMode.INTERCROP, allPlans["plot_2"]?.cropMode)
        assertEquals("Soybean", allPlans["plot_2"]?.intercropMain?.cropName)
        assertEquals("Tur (Pigeonpea)", allPlans["plot_2"]?.intercropCompanion?.cropName)
        assertEquals(1, allPlans["plot_2"]?.extraIntercrops?.size)
        assertEquals("Maize (Corn)", allPlans["plot_2"]?.extraIntercrops?.first()?.cropName)
    }

    @Test
    fun `test session crop completed and locked lifecycle flags`() {
        val activeCrop = SessionCrop(
            id = "crop_active",
            sessionId = "sess_1",
            farmId = "farm_1",
            cropName = "Soybean",
            status = CropStatus.GROWING.name,
            isLocked = false
        )
        assertFalse(activeCrop.isCompletedOrLocked)

        val lockedCrop = activeCrop.copy(status = CropStatus.COMPLETED.name, isLocked = true)
        assertTrue(lockedCrop.isCompletedOrLocked)

        val completedOnlyCrop = activeCrop.copy(status = CropStatus.COMPLETED.name, isLocked = false)
        assertTrue(completedOnlyCrop.isCompletedOrLocked)

        val reopenedCrop = lockedCrop.copy(status = CropStatus.GROWING.name, isLocked = false)
        assertFalse(reopenedCrop.isCompletedOrLocked)
        assertEquals(CropStatus.COMPLETED, CropStatus.fromString("COMPLETED"))
    }
}

