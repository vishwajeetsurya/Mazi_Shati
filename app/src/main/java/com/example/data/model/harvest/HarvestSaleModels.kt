package com.example.data.model.harvest

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Standard measurement units for agricultural produce in India.
 */
enum class ProduceUnit(
    val code: String,
    val labelEn: String,
    val labelMr: String,
    val kgEquivalent: Double
) {
    QUINTAL("QUINTAL", "Quintal (100 kg)", "क्विंटल (१०० किग्रॅ)", 100.0),
    KG("KG", "Kilogram (kg)", "किलोग्राम (किग्रॅ)", 1.0),
    TON("TON", "Metric Ton (1000 kg)", "मेट्रिक टन (१००० किग्रॅ)", 1000.0),
    BAG("BAG", "Bag / Kattah (50 kg)", "पोते / कट्टा (५० किग्रॅ)", 50.0);

    companion object {
        fun fromString(value: String): ProduceUnit =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: QUINTAL

        /**
         * Converts quantity from one ProduceUnit to another cleanly.
         */
        fun convert(quantity: Double, fromUnit: ProduceUnit, toUnit: ProduceUnit): Double {
            if (fromUnit == toUnit) return quantity
            val inKg = quantity * fromUnit.kgEquivalent
            return inKg / toUnit.kgEquivalent
        }
    }
}

/**
 * Step 6: Harvest Record
 * Tracks individual harvest rounds for a crop/session.
 */
@IgnoreExtraProperties
data class Harvest(
    val id: String = "",
    val ownerUid: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String = "",
    val cropName: String = "",
    val cropVariety: String? = null,
    val harvestDateMillis: Long = System.currentTimeMillis(),
    val quantity: Double = 0.0,
    val unit: String = ProduceUnit.QUINTAL.name,
    val qualityGrade: String? = null, // e.g., "Grade A", "Standard FAQ", "Grade B"
    val notes: String = "",
    val harvestExpenseIds: List<String> = emptyList(),
    val status: String = "ACTIVE", // "ACTIVE", "VOIDED"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitEnum: ProduceUnit get() = ProduceUnit.fromString(unit)
    @get:Exclude val isActive: Boolean get() = status == "ACTIVE"
}

/**
 * Step 6: Harvest Lot (Produce Availability Ledger)
 * Tracks available stock derived from harvests.
 */
@IgnoreExtraProperties
data class HarvestLot(
    val id: String = "",
    val harvestId: String = "",
    val ownerUid: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String = "",
    val cropName: String = "",
    val unit: String = ProduceUnit.QUINTAL.name,
    val initialHarvestedQuantity: Double = 0.0,
    val quantitySold: Double = 0.0,
    val quantityRetained: Double = 0.0,
    val recordedLosses: Double = 0.0,
    val remainingAvailableQuantity: Double = 0.0,
    val status: String = "AVAILABLE", // "AVAILABLE", "DEPLETED", "ARCHIVED"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitEnum: ProduceUnit get() = ProduceUnit.fromString(unit)
    @get:Exclude val isAvailable: Boolean get() = remainingAvailableQuantity > 0.001 && status != "ARCHIVED"

    /**
     * Helper to compute remaining quantity mathematically:
     * remaining = initial + retained - sold - losses
     */
    fun calculateRemaining(): Double {
        val rem = initialHarvestedQuantity + quantityRetained - quantitySold - recordedLosses
        return if (rem < 0.0) 0.0 else rem
    }
}

/**
 * Step 6: Buyer Record
 * Stores buyer details for crops/produce sales.
 */
@IgnoreExtraProperties
data class Buyer(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val status: String = "ACTIVE", // "ACTIVE", "INACTIVE", "ARCHIVED"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val isActive: Boolean get() = status == "ACTIVE"
}

/**
 * Payment Status for Produce Sale
 */
enum class SalePaymentStatus(val code: String, val labelEn: String, val labelMr: String) {
    PAID("PAID", "Full Payment Received", "पूर्ण रक्कम मिळाली"),
    PARTIAL("PARTIAL", "Partial Payment Received", "अंशतः रक्कम मिळाली"),
    UNPAID("UNPAID", "Payment Pending", "रक्कम येणे बाकी");

    companion object {
        fun fromString(value: String): SalePaymentStatus =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PAID
    }
}

/**
 * Step 6: Sale Record
 * Represents a sale of produce to a buyer, linked to a HarvestLot and optional Batai Agreement.
 */
@IgnoreExtraProperties
data class Sale(
    val id: String = "",
    val ownerUid: String = "",
    val buyerId: String? = null,
    val buyerName: String = "",
    val saleDateMillis: Long = System.currentTimeMillis(),
    val farmId: String = "",
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String = "",
    val cropName: String = "",
    val lotId: String = "",
    val quantitySold: Double = 0.0,
    val unit: String = ProduceUnit.QUINTAL.name,
    val pricePerUnitPaise: Long = 0L,
    val totalAmountPaise: Long = 0L,
    val paymentStatus: String = SalePaymentStatus.PAID.name,
    val amountReceivedPaise: Long = 0L,
    val cashReceivedBy: String? = null, // OWNER or PARTNER; null means historical receipt party is unknown
    val balanceDuePaise: Long = 0L,
    val paymentMethodNotes: String = "",
    val bataiAgreementId: String? = null,
    val bataiOwnerSharePaise: Long = 0L,
    val bataiPartnerSharePaise: Long = 0L,
    val bataiNotes: String = "",
    val status: String = "ACTIVE", // "ACTIVE", "CANCELLED"
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitEnum: ProduceUnit get() = ProduceUnit.fromString(unit)
    @get:Exclude val paymentStatusEnum: SalePaymentStatus get() = SalePaymentStatus.fromString(paymentStatus)
    @get:Exclude val totalAmountRupees: Double get() = totalAmountPaise / 100.0
    @get:Exclude val pricePerUnitRupees: Double get() = pricePerUnitPaise / 100.0
    @get:Exclude val amountReceivedRupees: Double get() = amountReceivedPaise / 100.0
    @get:Exclude val balanceDueRupees: Double get() = balanceDuePaise / 100.0
    @get:Exclude val bataiOwnerShareRupees: Double get() = bataiOwnerSharePaise / 100.0
    @get:Exclude val bataiPartnerShareRupees: Double get() = bataiPartnerSharePaise / 100.0
}
