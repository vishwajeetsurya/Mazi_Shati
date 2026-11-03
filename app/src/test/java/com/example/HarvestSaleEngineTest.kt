package com.example

import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.example.data.model.harvest.SalePaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HarvestSaleEngineTest {

    @Test
    fun testHarvestLotStockCalculation() {
        val lot = HarvestLot(
            initialHarvestedQuantity = 50.0,
            quantitySold = 15.0,
            quantityRetained = 5.0,
            recordedLosses = 2.0
        )

        val remaining = lot.calculateRemaining()
        // 50 + 5 - 15 - 2 = 38
        assertEquals(38.0, remaining, 0.001)
    }

    @Test
    fun testProduceUnitConversions() {
        // 1 Quintal = 100 kg
        val inKg = ProduceUnit.convert(1.0, ProduceUnit.QUINTAL, ProduceUnit.KG)
        assertEquals(100.0, inKg, 0.001)

        // 500 kg = 5 Quintals
        val inQuintal = ProduceUnit.convert(500.0, ProduceUnit.KG, ProduceUnit.QUINTAL)
        assertEquals(5.0, inQuintal, 0.001)

        // 1 Metric Ton = 10 Quintals
        val tonInQuintals = ProduceUnit.convert(1.0, ProduceUnit.TON, ProduceUnit.QUINTAL)
        assertEquals(10.0, tonInQuintals, 0.001)

        // 2 Bags (50kg each) = 1 Quintal
        val bagsInQuintals = ProduceUnit.convert(2.0, ProduceUnit.BAG, ProduceUnit.QUINTAL)
        assertEquals(1.0, bagsInQuintals, 0.001)
    }

    @Test
    fun testSaleTotalAndBalanceCalculationsInPaise() {
        val quantitySold = 10.0 // 10 Quintals
        val pricePerUnitRupees = 4800.0 // ₹4,800 / Quintal
        val totalRupees = quantitySold * pricePerUnitRupees // ₹48,000
        val totalPaise = (totalRupees * 100).toLong() // 4800000 paise

        val amountReceivedRupees = 30000.0 // ₹30,000 received
        val amountReceivedPaise = (amountReceivedRupees * 100).toLong()
        val balanceDuePaise = totalPaise - amountReceivedPaise

        val sale = Sale(
            quantitySold = quantitySold,
            pricePerUnitPaise = (pricePerUnitRupees * 100).toLong(),
            totalAmountPaise = totalPaise,
            paymentStatus = SalePaymentStatus.PARTIAL.name,
            amountReceivedPaise = amountReceivedPaise,
            balanceDuePaise = balanceDuePaise
        )

        assertEquals(48000.0, sale.totalAmountRupees, 0.001)
        assertEquals(30000.0, sale.amountReceivedRupees, 0.001)
        assertEquals(18000.0, sale.balanceDueRupees, 0.001)
    }

    @Test
    fun testBataiRevenueSharingSplit() {
        val totalAmountPaise = 10000000L // ₹100,000.00
        val ownerSharePercentage = 50.0 // 50-50 split

        val ownerSharePaise = (totalAmountPaise * (ownerSharePercentage / 100.0)).toLong()
        val partnerSharePaise = totalAmountPaise - ownerSharePaise

        assertEquals(5000000L, ownerSharePaise)
        assertEquals(5000000L, partnerSharePaise)
        assertEquals(totalAmountPaise, ownerSharePaise + partnerSharePaise)
    }
}
