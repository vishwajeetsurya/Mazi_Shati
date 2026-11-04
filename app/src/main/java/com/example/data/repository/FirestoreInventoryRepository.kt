package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.data.model.inventory.CashLedgerEntry
import com.example.data.model.inventory.CropCostAllocation
import com.example.data.model.inventory.InventoryCategory
import com.example.data.model.inventory.InventoryItem
import com.example.data.model.inventory.InventoryTransaction
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToLong

class FirestoreInventoryRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreInventoryRepo"

        fun create(context: Context): FirestoreInventoryRepository {
            com.example.SmartKrushiApp.ensureFirebaseInitialized(context)
            val db = try {
                val dbId = context.getString(R.string.firestore_database_id)
                if (dbId.isNotBlank() && dbId != "(default)") {
                    FirebaseFirestore.getInstance(dbId)
                } else {
                    FirebaseFirestore.getInstance()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to get custom firestore db, using default instance", e)
                FirebaseFirestore.getInstance()
            }
            return FirestoreInventoryRepository(db)
        }
    }

    // -------------------------------------------------------------
    // OBSERVE INVENTORY ITEMS, TRANSACTIONS, CASH LEDGER & CROP COST ALLOCATIONS
    // -------------------------------------------------------------

    fun observeInventoryItems(ownerUid: String): Flow<List<InventoryItem>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/inventory_items"
        val registration = firestore.collection("users")
            .document(ownerUid)
            .collection("inventory_items")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(InventoryItem::class.java)?.copy(id = doc.id)
                    }.filter { it.status == "ACTIVE" }.sortedBy { it.name }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    fun observeInventoryTransactions(ownerUid: String): Flow<List<InventoryTransaction>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/inventory_transactions"
        val registration = firestore.collection("users")
            .document(ownerUid)
            .collection("inventory_transactions")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(InventoryTransaction::class.java)?.copy(id = doc.id)
                    }.sortedByDescending { it.transactionDateMillis }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    fun observeCropCostAllocations(ownerUid: String): Flow<List<CropCostAllocation>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/cropCostAllocations"
        val registration = firestore.collection("users")
            .document(ownerUid)
            .collection("cropCostAllocations")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(CropCostAllocation::class.java)?.copy(id = doc.id)
                    }.sortedByDescending { it.allocationDateMillis }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    // -------------------------------------------------------------
    // ADD PURCHASE (INCREASES STOCK + ADDS TO CASH LEDGER)
    // -------------------------------------------------------------

    /**
     * Records an inventory purchase (e.g., diesel, fertilizer, seeds):
     * 1. Increases stock in `inventory_items`.
     * 2. Adds a cash outflow entry to `cashLedger` (and optionally `expenses` if `autoCreateExpense` is true).
     */
    suspend fun addInventoryPurchase(
        ownerUid: String,
        item: InventoryItem,
        autoCreateExpense: Boolean,
        farmId: String? = null,
        farmName: String? = null,
        cropId: String? = null,
        cropName: String? = null,
        actualPayer: String = "OWNER"
    ): String {
        require(ownerUid.isNotBlank()) { "Owner UID is required." }
        require(item.name.isNotBlank()) { "Inventory item name cannot be empty." }
        require(item.totalPurchasedQuantity > 0) { "Purchase quantity must be greater than zero." }

        val nowMillis = System.currentTimeMillis()
        val totalCostPaise = (item.totalPurchasedQuantity * item.unitPricePaise).roundToLong()
        val userDoc = firestore.collection("users").document(ownerUid)

        val itemRef = userDoc.collection("inventory_items").document()
        val cashLedgerRef = userDoc.collection("cashLedger").document()
        val txRef = userDoc.collection("inventory_transactions").document()
        var linkedExpenseId: String? = null

        val batch = firestore.batch()

        val expCat = when (item.categoryEnum) {
            InventoryCategory.FERTILIZERS -> ExpenseCategory.FERTILIZER.name
            InventoryCategory.SEEDS -> ExpenseCategory.SEEDS_TREATMENT.name
            InventoryCategory.CHEMICALS -> ExpenseCategory.INSECTICIDE.name
            InventoryCategory.DIESEL_FUEL -> ExpenseCategory.FUEL.name
            InventoryCategory.TOOLS -> ExpenseCategory.MACHINERY.name
            InventoryCategory.OTHER -> ExpenseCategory.OTHER.name
        }

        val desc = "Inventory Purchase: ${item.name} (${item.totalPurchasedQuantity} ${item.unit})"

        if (autoCreateExpense && totalCostPaise > 0) {
            val expenseRef = userDoc.collection("expenses").document()
            val expense = Expense(
                id = expenseRef.id,
                ownerUid = ownerUid,
                farmId = farmId ?: "",
                farmName = farmName ?: "",
                description = desc,
                category = expCat,
                amountPaise = totalCostPaise,
                currency = "INR",
                expenseDateMillis = nowMillis,
                expenseScope = ExpenseScope.FARM.name,
                actualPayer = actualPayer,
                paidBy = actualPayer,
                vendor = item.supplierName,
                notes = "Cash Outflow from Inventory Purchase",
                status = "ACTIVE"
            )
            batch.set(expenseRef, expense)
            linkedExpenseId = expenseRef.id
        }

        // Record Cash Outflow in CashLedger
        if (totalCostPaise > 0) {
            val cashEntry = CashLedgerEntry(
                id = cashLedgerRef.id,
                ownerUid = ownerUid,
                farmId = farmId ?: "",
                farmName = farmName ?: "",
                entryType = "OUTFLOW",
                sourceModule = "INVENTORY_PURCHASE",
                referenceId = itemRef.id,
                linkedExpenseId = linkedExpenseId,
                description = desc,
                amountPaise = totalCostPaise,
                paidBy = actualPayer,
                transactionDateMillis = nowMillis
            )
            batch.set(cashLedgerRef, cashEntry)
        }

        val doc = item.copy(
            id = itemRef.id,
            ownerUid = ownerUid,
            remainingQuantity = item.totalPurchasedQuantity,
            linkedExpenseId = linkedExpenseId,
            linkedCashLedgerId = if (totalCostPaise > 0) cashLedgerRef.id else null,
            status = "ACTIVE"
        )
        batch.set(itemRef, doc)

        val txDoc = InventoryTransaction(
            id = txRef.id,
            ownerUid = ownerUid,
            inventoryItemId = itemRef.id,
            itemName = item.name,
            transactionType = "PURCHASE",
            quantity = item.totalPurchasedQuantity,
            unit = item.unit,
            unitPricePaise = item.unitPricePaise,
            totalCostPaise = totalCostPaise,
            farmId = farmId,
            farmName = farmName,
            cropId = cropId,
            cropName = cropName,
            linkedCashLedgerId = if (totalCostPaise > 0) cashLedgerRef.id else null,
            transactionDateMillis = nowMillis,
            purpose = "Inventory Purchase",
            notes = item.notes
        )
        batch.set(txRef, txDoc)

        try {
            withTimeoutOrNull(2500L) { batch.commit().await() }
            return itemRef.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerUid/inventory_items/${itemRef.id}")
            throw e
        }
    }

    // -------------------------------------------------------------
    // DEDUCT USAGE / LOG CONSUMPTION (CREATES CROP COST ALLOCATION, NO CASH OUTFLOW)
    // -------------------------------------------------------------

    /**
     * Records consumption of stocked inventory (e.g., using diesel or fertilizer on a crop):
     * 1. Decrements `remainingQuantity` on the `InventoryItem`.
     * 2. Creates a `CropCostAllocation` document in `/users/{ownerUid}/cropCostAllocations`.
     * 3. Records an `InventoryTransaction` of type `USAGE`.
     * Strictly DOES NOT create a second cash outflow in `expenses` or `cashLedger`.
     */
    suspend fun recordItemUsage(
        ownerUid: String,
        itemId: String,
        quantityUsed: Double,
        farmId: String? = null,
        farmName: String? = null,
        plotId: String? = null,
        plotName: String? = null,
        farmSessionId: String? = null,
        cropId: String? = null,
        cropName: String? = null,
        purpose: String = "",
        notes: String = ""
    ): Boolean {
        require(ownerUid.isNotBlank() && itemId.isNotBlank()) { "Valid IDs required." }
        require(quantityUsed > 0) { "Quantity used must be greater than zero." }

        val userDoc = firestore.collection("users").document(ownerUid)
        val itemRef = userDoc.collection("inventory_items").document(itemId)

        try {
            val snap = withTimeoutOrNull(2000L) { itemRef.get().await() } ?: return false
            if (!snap.exists()) return false

            val item = snap.toObject(InventoryItem::class.java) ?: return false
            val actualConsumed = quantityUsed.coerceAtMost(item.remainingQuantity)
            if (actualConsumed <= 0.0) return false

            val updatedRemaining = (item.remainingQuantity - actualConsumed).coerceAtLeast(0.0)
            val allocatedCostPaise = (actualConsumed * item.unitPricePaise).roundToLong()
            val nowMillis = System.currentTimeMillis()

            val txRef = userDoc.collection("inventory_transactions").document()
            val allocationRef = userDoc.collection("cropCostAllocations").document()

            val batch = firestore.batch()

            // 1. Reduce Inventory Stock
            batch.update(
                itemRef,
                mapOf(
                    "remainingQuantity" to updatedRemaining,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // 2. Create CropCostAllocation (NO CashLedger / Expense cash outflow created!)
            val cropAllocation = CropCostAllocation(
                id = allocationRef.id,
                ownerUid = ownerUid,
                inventoryItemId = itemId,
                inventoryTransactionId = txRef.id,
                itemName = item.name,
                category = item.category,
                quantityConsumed = actualConsumed,
                unit = item.unit,
                unitPricePaise = item.unitPricePaise,
                allocatedCostPaise = allocatedCostPaise,
                farmId = farmId,
                farmName = farmName,
                plotId = plotId,
                plotName = plotName,
                farmSessionId = farmSessionId,
                cropId = cropId,
                cropName = cropName,
                allocationDateMillis = nowMillis,
                purpose = purpose,
                notes = notes
            )
            batch.set(allocationRef, cropAllocation)

            // 3. Record USAGE InventoryTransaction linked to the CropCostAllocation
            val txDoc = InventoryTransaction(
                id = txRef.id,
                ownerUid = ownerUid,
                inventoryItemId = itemId,
                itemName = item.name,
                transactionType = "USAGE",
                quantity = actualConsumed,
                unit = item.unit,
                unitPricePaise = item.unitPricePaise,
                totalCostPaise = allocatedCostPaise,
                farmId = farmId,
                farmName = farmName,
                plotId = plotId,
                plotName = plotName,
                farmSessionId = farmSessionId,
                cropId = cropId,
                cropName = cropName,
                linkedCropCostAllocationId = allocationRef.id,
                transactionDateMillis = nowMillis,
                purpose = purpose,
                notes = notes
            )
            batch.set(txRef, txDoc)

            withTimeoutOrNull(2500L) { batch.commit().await() }
            return true
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/inventory_items/$itemId")
            throw e
        }
    }

    // -------------------------------------------------------------
    // DELETE INVENTORY ITEM
    // -------------------------------------------------------------

    suspend fun deleteInventoryItem(ownerUid: String, itemId: String) {
        require(ownerUid.isNotBlank() && itemId.isNotBlank()) { "Valid IDs required." }
        val userDoc = firestore.collection("users").document(ownerUid)
        val itemRef = userDoc.collection("inventory_items").document(itemId)

        try {
            val snap = withTimeoutOrNull(1800L) { itemRef.get().await() }
            val item = snap?.toObject(InventoryItem::class.java)?.copy(id = snap.id)
            if (item?.linkedExpenseId != null) {
                val expTask = userDoc.collection("expenses").document(item.linkedExpenseId).delete()
                withTimeoutOrNull(1500L) { expTask.await() }
            }
            if (item?.linkedCashLedgerId != null) {
                val cashTask = userDoc.collection("cashLedger").document(item.linkedCashLedgerId).delete()
                withTimeoutOrNull(1500L) { cashTask.await() }
            }
            val delTask = itemRef.delete()
            withTimeoutOrNull(2500L) { delTask.await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerUid/inventory_items/$itemId")
            throw e
        }
    }

    // -------------------------------------------------------------
    // UPDATE INVENTORY ITEM & DELETE TRANSACTION
    // -------------------------------------------------------------

    suspend fun updateInventoryItem(ownerUid: String, item: InventoryItem) {
        require(ownerUid.isNotBlank() && item.id.isNotBlank()) { "Valid IDs required for update." }
        require(item.name.isNotBlank()) { "Inventory item name cannot be empty." }
        val itemRef = firestore.collection("users")
            .document(ownerUid)
            .collection("inventory_items")
            .document(item.id)

        try {
            val task = itemRef.set(item.copy(ownerUid = ownerUid, status = "ACTIVE", updatedAt = null))
            withTimeoutOrNull(2500L) { task.await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/inventory_items/${item.id}")
            throw e
        }
    }

    suspend fun deleteInventoryTransaction(ownerUid: String, transactionId: String) {
        require(ownerUid.isNotBlank() && transactionId.isNotBlank()) { "Valid IDs required." }
        val userDoc = firestore.collection("users").document(ownerUid)
        val txRef = userDoc.collection("inventory_transactions").document(transactionId)
        try {
            val snap = withTimeoutOrNull(1500L) { txRef.get().await() }
            val tx = snap?.toObject(InventoryTransaction::class.java)?.copy(id = snap.id)
            if (tx?.linkedCropCostAllocationId != null) {
                val allocTask = userDoc.collection("cropCostAllocations").document(tx.linkedCropCostAllocationId).delete()
                withTimeoutOrNull(1500L) { allocTask.await() }
            }
            val delTask = txRef.delete()
            withTimeoutOrNull(2500L) { delTask.await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerUid/inventory_transactions/$transactionId")
            throw e
        }
    }
}
