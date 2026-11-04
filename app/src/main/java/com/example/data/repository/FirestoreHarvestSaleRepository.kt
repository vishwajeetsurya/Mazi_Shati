package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.harvest.Buyer
import com.example.data.model.harvest.Harvest
import com.example.data.model.harvest.HarvestLot
import com.example.data.model.harvest.ProduceUnit
import com.example.data.model.harvest.Sale
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirestoreHarvestSaleRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreHarvestSaleRepo"

        fun create(context: Context): FirestoreHarvestSaleRepository {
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
            return FirestoreHarvestSaleRepository(db)
        }
    }

    // -------------------------------------------------------------
    // HARVESTS & LOTS
    // -------------------------------------------------------------

    fun observeHarvests(ownerUid: String, farmId: String? = null): Flow<List<Harvest>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/harvests"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("harvests")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Harvest::class.java)?.copy(id = doc.id)
                }.filter { h ->
                    h.status == "ACTIVE" && (farmId.isNullOrBlank() || h.farmId == farmId)
                }.sortedByDescending { it.harvestDateMillis }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    fun observeHarvestLots(ownerUid: String, farmId: String? = null): Flow<List<HarvestLot>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/harvest_lots"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("harvest_lots")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(HarvestLot::class.java)?.copy(id = doc.id)
                }.filter { lot ->
                    lot.status != "ARCHIVED" && (farmId.isNullOrBlank() || lot.farmId == farmId)
                }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun addHarvest(ownerUid: String, harvest: Harvest): String {
        require(ownerUid.isNotBlank()) { "Owner UID is required" }
        require(harvest.farmId.isNotBlank()) { "Farm ID is required" }
        require(harvest.cropId.isNotBlank()) { "Crop ID is required" }
        require(harvest.quantity > 0) { "Harvest quantity must be greater than zero" }

        val harvestsRef = firestore.collection("users").document(ownerUid).collection("harvests")
        val lotRef = firestore.collection("users").document(ownerUid).collection("harvest_lots")

        val newHarvestDoc = harvestsRef.document()
        val harvestId = newHarvestDoc.id

        val newHarvest = harvest.copy(
            id = harvestId,
            ownerUid = ownerUid,
            status = "ACTIVE"
        )

        val newLotDoc = lotRef.document()
        val newLot = HarvestLot(
            id = newLotDoc.id,
            harvestId = harvestId,
            ownerUid = ownerUid,
            farmId = harvest.farmId,
            farmName = harvest.farmName,
            plotId = harvest.plotId,
            plotName = harvest.plotName,
            farmSessionId = harvest.farmSessionId,
            sessionName = harvest.sessionName,
            cropId = harvest.cropId,
            cropName = harvest.cropName,
            unit = harvest.unit,
            initialHarvestedQuantity = harvest.quantity,
            quantitySold = 0.0,
            quantityRetained = 0.0,
            recordedLosses = 0.0,
            remainingAvailableQuantity = harvest.quantity,
            status = "AVAILABLE"
        )

        val batch = firestore.batch()
        batch.set(newHarvestDoc, newHarvest)
        batch.set(newLotDoc, newLot)
        val task = batch.commit()
        withTimeoutOrNull(2500L) { task.await() }

        return harvestId
    }

    suspend fun updateHarvest(ownerUid: String, harvest: Harvest) {
        require(ownerUid.isNotBlank() && harvest.id.isNotBlank()) { "Valid IDs required" }
        val harvestDoc = firestore.collection("users")
            .document(ownerUid)
            .collection("harvests")
            .document(harvest.id)
        val task = harvestDoc.set(harvest.copy(ownerUid = ownerUid, status = "ACTIVE", updatedAt = null))
        withTimeoutOrNull(2500L) { task.await() }
    }

    suspend fun deleteHarvest(ownerUid: String, harvestId: String) {
        if (ownerUid.isBlank() || harvestId.isBlank()) return
        val userDoc = firestore.collection("users").document(ownerUid)
        val harvestDoc = userDoc.collection("harvests").document(harvestId)
        val task = harvestDoc.update("status", "VOIDED")
        withTimeoutOrNull(2500L) { task.await() }
    }

    suspend fun updateHarvestLotAdjustment(
        ownerUid: String,
        lotId: String,
        additionalRetained: Double,
        additionalLosses: Double
    ) {
        val lotDocRef = firestore.collection("users")
            .document(ownerUid)
            .collection("harvest_lots")
            .document(lotId)

        val snapshot = withTimeoutOrNull(2000L) { lotDocRef.get().await() } ?: return
        if (!snapshot.exists()) return
        val lot = snapshot.toObject(HarvestLot::class.java)?.copy(id = snapshot.id) ?: return
        val newRetained = lot.quantityRetained + additionalRetained
        val newLosses = lot.recordedLosses + additionalLosses
        val newRemaining = (lot.initialHarvestedQuantity + newRetained - lot.quantitySold - newLosses).coerceAtLeast(0.0)
        val newStatus = if (newRemaining <= 0.001) "DEPLETED" else "AVAILABLE"

        val task = lotDocRef.update(
            mapOf(
                "quantityRetained" to newRetained,
                "recordedLosses" to newLosses,
                "remainingAvailableQuantity" to newRemaining,
                "status" to newStatus
            )
        )
        withTimeoutOrNull(2500L) { task.await() }
    }

    // -------------------------------------------------------------
    // BUYERS
    // -------------------------------------------------------------

    fun observeBuyers(ownerUid: String): Flow<List<Buyer>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/buyers"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("buyers")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Buyer::class.java)?.copy(id = doc.id)
                }.filter { it.status == "ACTIVE" }.sortedBy { it.name }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun saveBuyer(ownerUid: String, buyer: Buyer): String {
        require(ownerUid.isNotBlank()) { "Owner UID is required" }
        require(buyer.name.isNotBlank()) { "Buyer name is required" }

        val buyersRef = firestore.collection("users").document(ownerUid).collection("buyers")
        val docRef = if (buyer.id.isNotBlank()) buyersRef.document(buyer.id) else buyersRef.document()

        val itemToSave = buyer.copy(
            id = docRef.id,
            ownerUid = ownerUid,
            status = "ACTIVE"
        )
        val task = docRef.set(itemToSave)
        withTimeoutOrNull(2500L) { task.await() }
        return docRef.id
    }

    suspend fun archiveBuyer(ownerUid: String, buyerId: String) {
        if (ownerUid.isBlank() || buyerId.isBlank()) return
        val task = firestore.collection("users")
            .document(ownerUid)
            .collection("buyers")
            .document(buyerId)
            .update("status", "ARCHIVED")
        withTimeoutOrNull(2500L) { task.await() }
    }

    // -------------------------------------------------------------
    // SALES & PAYMENTS
    // -------------------------------------------------------------

    fun observeSales(ownerUid: String, farmId: String? = null): Flow<List<Sale>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/sales"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("sales")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Sale::class.java)?.copy(id = doc.id)
                }.filter { s ->
                    s.status == "ACTIVE" && (farmId.isNullOrBlank() || s.farmId == farmId)
                }.sortedByDescending { it.saleDateMillis }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    /**
     * Records a produce sale using a WriteBatch (works both online and offline with persistence):
     * 1. Decrements available stock from the specified HarvestLot.
     * 2. Writes the Sale document.
     */
    suspend fun recordSale(
        ownerUid: String,
        sale: Sale,
        lot: HarvestLot
    ): String {
        require(ownerUid.isNotBlank()) { "Owner UID is required" }
        require(sale.quantitySold > 0) { "Sale quantity must be greater than zero" }
        require(sale.pricePerUnitPaise >= 0) { "Price per unit cannot be negative" }
        require(lot.id.isNotBlank()) { "Lot ID is required" }

        val lotDocRef = firestore.collection("users")
            .document(ownerUid)
            .collection("harvest_lots")
            .document(lot.id)

        val salesRef = firestore.collection("users")
            .document(ownerUid)
            .collection("sales")

        val newSaleDoc = salesRef.document()
        val saleId = newSaleDoc.id

        val requestedQtyInLotUnit = ProduceUnit.convert(
            sale.quantitySold,
            sale.unitEnum,
            lot.unitEnum
        )

        require(lot.remainingAvailableQuantity >= requestedQtyInLotUnit - 0.001) {
            "Insufficient stock available in this harvest lot! Available: %.2f %s, Requested: %.2f %s"
                .format(lot.remainingAvailableQuantity, lot.unit, requestedQtyInLotUnit, lot.unit)
        }

        val updatedSold = lot.quantitySold + requestedQtyInLotUnit
        val updatedRemaining = (lot.initialHarvestedQuantity + lot.quantityRetained - updatedSold - lot.recordedLosses).coerceAtLeast(0.0)
        val updatedStatus = if (updatedRemaining <= 0.001) "DEPLETED" else "AVAILABLE"

        val saleToSave = sale.copy(
            id = saleId,
            ownerUid = ownerUid,
            lotId = lot.id,
            farmId = lot.farmId,
            farmName = lot.farmName,
            plotId = lot.plotId,
            plotName = lot.plotName,
            farmSessionId = lot.farmSessionId,
            sessionName = lot.sessionName,
            cropId = lot.cropId,
            cropName = lot.cropName,
            status = "ACTIVE"
        )

        val batch = firestore.batch()
        batch.update(
            lotDocRef,
            mapOf(
                "quantitySold" to updatedSold,
                "remainingAvailableQuantity" to updatedRemaining,
                "status" to updatedStatus
            )
        )
        batch.set(newSaleDoc, saleToSave)
        val task = batch.commit()
        withTimeoutOrNull(2500L) { task.await() }

        return saleId
    }

    suspend fun updateSale(ownerUid: String, sale: Sale) {
        require(ownerUid.isNotBlank() && sale.id.isNotBlank()) { "Valid IDs required" }
        val saleDocRef = firestore.collection("users")
            .document(ownerUid)
            .collection("sales")
            .document(sale.id)
        val task = saleDocRef.set(sale.copy(ownerUid = ownerUid, status = "ACTIVE", updatedAt = null))
        withTimeoutOrNull(2500L) { task.await() }
    }

    suspend fun cancelSale(ownerUid: String, sale: Sale) {
        if (ownerUid.isBlank() || sale.id.isBlank()) return

        val saleDocRef = firestore.collection("users")
            .document(ownerUid)
            .collection("sales")
            .document(sale.id)

        val batch = firestore.batch()
        batch.update(saleDocRef, "status", "CANCELLED")

        if (sale.lotId.isNotBlank()) {
            val lotDocRef = firestore.collection("users")
                .document(ownerUid)
                .collection("harvest_lots")
                .document(sale.lotId)
            val lotSnapshot = withTimeoutOrNull(1500L) { lotDocRef.get().await() }
            val currentLot = lotSnapshot?.toObject(HarvestLot::class.java)?.copy(id = lotSnapshot.id)
            if (currentLot != null) {
                val qtyInLotUnit = ProduceUnit.convert(sale.quantitySold, sale.unitEnum, currentLot.unitEnum)
                val updatedSold = (currentLot.quantitySold - qtyInLotUnit).coerceAtLeast(0.0)
                val updatedRemaining = (currentLot.initialHarvestedQuantity + currentLot.quantityRetained - updatedSold - currentLot.recordedLosses).coerceAtLeast(0.0)
                val updatedStatus = if (updatedRemaining <= 0.001) "DEPLETED" else "AVAILABLE"
                batch.update(
                    lotDocRef,
                    mapOf(
                        "quantitySold" to updatedSold,
                        "remainingAvailableQuantity" to updatedRemaining,
                        "status" to updatedStatus
                    )
                )
            }
        }
        val task = batch.commit()
        withTimeoutOrNull(2500L) { task.await() }
    }
}
