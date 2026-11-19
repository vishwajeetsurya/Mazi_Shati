package com.example.data.model.inventory

import com.google.firebase.Timestamp
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Inventory Item Category (including Fuel/Diesel)
 */
enum class InventoryCategory(val code: String, val labelEn: String, val labelMr: String) {
    FERTILIZERS("FERTILIZERS", "Fertilizers & NPK", "रासायनिक व सेंद्रिय खते"),
    SEEDS("SEEDS", "Seeds & Hybrids", "बियाणे व बेणे"),
    CHEMICALS("CHEMICALS", "Sprays & Plant Protection", "कीटकनाशके व औषधे"),
    DIESEL_FUEL("DIESEL_FUEL", "Diesel & Fuel", "डिझेल व इंधन"),
    TOOLS("TOOLS", "Tools & Equipment", "अवजारे व साधने"),
    OTHER("OTHER", "Other Farm Inventory", "इतर साठा साहित्‍य");

    companion object {
        fun fromString(value: String): InventoryCategory =
            values().firstOrNull { it.name.equals(value, ignoreCase = true) || it.code.equals(value, ignoreCase = true) }
                ?: OTHER
    }
}

/**
 * Inventory Item Master Record
 */
@IgnoreExtraProperties
data class InventoryItem(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val category: String = InventoryCategory.FERTILIZERS.name,
    val totalPurchasedQuantity: Double = 0.0,
    val remainingQuantity: Double = 0.0,
    val unit: String = "Bags", // "Bags", "Kg", "Liters", "Packets"
    val unitPricePaise: Long = 0L,
    val lowStockThreshold: Double = 2.0,
    val supplierName: String = "",
    val linkedExpenseId: String? = null,
    val linkedCashLedgerId: String? = null,
    val invoiceUrl: String? = null,
    val notes: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude val unitPriceRupees: Double get() = unitPricePaise / 100.0
    @get:Exclude val totalValuePaise: Long get() = (remainingQuantity * unitPricePaise).toLong()
    @get:Exclude val totalValueRupees: Double get() = totalValuePaise / 100.0
    @get:Exclude val categoryEnum: InventoryCategory get() = InventoryCategory.fromString(category)
    @get:Exclude val isLowStock: Boolean get() = remainingQuantity <= lowStockThreshold && status == "ACTIVE"
}

/**
 * Inventory Transaction Ledger (Purchase, Usage, or Adjustment)
 */
@IgnoreExtraProperties
data class InventoryTransaction(
    val id: String = "",
    val ownerUid: String = "",
    val inventoryItemId: String = "",
    val itemName: String = "",
    val transactionType: String = "USAGE", // "PURCHASE", "USAGE", "ADJUSTMENT"
    val quantity: Double = 0.0,
    val unit: String = "",
    val unitPricePaise: Long = 0L,
    val totalCostPaise: Long = 0L,
    val farmId: String? = null,
    val farmName: String? = null,
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val linkedExpenseId: String? = null,
    val linkedCashLedgerId: String? = null,
    val linkedCropCostAllocationId: String? = null,
    val invoiceUrl: String? = null,
    val transactionDateMillis: Long = System.currentTimeMillis(),
    val purpose: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * CashLedger Entry:
 * Recorded ONLY when cash is actually disbursed (e.g., purchasing diesel, fertilizer, or seeds).
 * Inventory consumption (`USAGE`) NEVER creates a CashLedger entry.
 */
@IgnoreExtraProperties
data class CashLedgerEntry(
    val id: String = "",
    val ownerUid: String = "",
    val farmId: String = "",
    val farmName: String = "",
    val entryType: String = "OUTFLOW", // "OUTFLOW" or "INFLOW"
    val sourceModule: String = "INVENTORY_PURCHASE",
    val referenceId: String = "",
    val linkedExpenseId: String? = null,
    val description: String = "",
    val amountPaise: Long = 0L,
    val paidBy: String = "OWNER",
    val transactionDateMillis: Long = System.currentTimeMillis(),
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude val amountRupees: Double get() = amountPaise / 100.0
}

/**
 * CropCostAllocation:
 * Created when stocked inventory (such as diesel, fertilizer, or seeds) is consumed on a farm/plot/crop.
 * Reduces inventory stock and allocates the consumed cost to the crop for P&L analysis
 * WITHOUT triggering a second cash outflow in the CashLedger or Expense collection.
 */
@IgnoreExtraProperties
data class CropCostAllocation(
    val id: String = "",
    val ownerUid: String = "",
    val inventoryItemId: String = "",
    val inventoryTransactionId: String = "",
    val itemName: String = "",
    val category: String = "",
    val quantityConsumed: Double = 0.0,
    val unit: String = "",
    val unitPricePaise: Long = 0L,
    val allocatedCostPaise: Long = 0L,
    val farmId: String? = null,
    val farmName: String? = null,
    val plotId: String? = null,
    val plotName: String? = null,
    val farmSessionId: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val allocationDateMillis: Long = System.currentTimeMillis(),
    val purpose: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    @get:Exclude val allocatedCostRupees: Double get() = allocatedCostPaise / 100.0
}
