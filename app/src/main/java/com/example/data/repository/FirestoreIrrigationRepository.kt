package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.data.model.irrigation.IrrigationRecord
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirestoreIrrigationRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreIrrigationRepo"

        fun create(context: Context): FirestoreIrrigationRepository {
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
            return FirestoreIrrigationRepository(db)
        }
    }

    fun observeIrrigationRecords(
        ownerUid: String,
        farmId: String? = null,
        sessionId: String? = null
    ): Flow<List<IrrigationRecord>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/irrigationRecords"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("irrigationRecords")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(IrrigationRecord::class.java)?.copy(id = doc.id)
                }.filter { rec ->
                    rec.status == "ACTIVE" &&
                    (farmId.isNullOrBlank() || rec.farmId == farmId) &&
                    (sessionId.isNullOrBlank() || rec.farmSessionId == sessionId)
                }.sortedByDescending { it.irrigationDateMillis }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun addIrrigationRecord(
        record: IrrigationRecord,
        createAssociatedExpense: Boolean = false,
        expenseRepo: FirestoreExpenseRepository? = null
    ): Result<String> {
        return try {
            require(record.ownerUid.isNotBlank()) { "Owner UID is required" }
            require(record.farmId.isNotBlank()) { "Farm ID is required" }

            val docRef = firestore.collection("users")
                .document(record.ownerUid)
                .collection("irrigationRecords")
                .document()

            var linkedExpId: String? = null

            if (createAssociatedExpense && record.costAmountPaise > 0 && expenseRepo != null) {
                val description = "Irrigation cost: ${record.methodEnum.labelEn} (${record.duration} ${record.durationUnitEnum.labelEn})"
                val newExpense = Expense(
                    ownerUid = record.ownerUid,
                    farmId = record.farmId,
                    farmName = record.farmName,
                    plotId = record.plotId,
                    plotName = record.plotName,
                    farmSessionId = record.farmSessionId,
                    sessionName = record.sessionName,
                    description = description,
                    category = ExpenseCategory.IRRIGATION.name,
                    amountPaise = record.costAmountPaise,
                    expenseDateMillis = record.irrigationDateMillis,
                    expenseScope = if (!record.plotId.isNullOrBlank()) ExpenseScope.PLOT.name else ExpenseScope.FARM.name,
                    actualPayer = record.costPayer,
                    notes = record.notes
                )
                val id = expenseRepo.createExpense(record.ownerUid, newExpense)
                linkedExpId = id
            }

            val finalRecord = record.copy(
                id = docRef.id,
                linkedExpenseId = linkedExpId ?: record.linkedExpenseId
            )

            val map = hashMapOf<String, Any?>(
                "ownerUid" to finalRecord.ownerUid,
                "farmId" to finalRecord.farmId,
                "farmName" to finalRecord.farmName,
                "plotId" to finalRecord.plotId,
                "plotName" to finalRecord.plotName,
                "farmSessionId" to finalRecord.farmSessionId,
                "sessionName" to finalRecord.sessionName,
                "cropId" to finalRecord.cropId,
                "cropName" to finalRecord.cropName,
                "irrigationDateMillis" to finalRecord.irrigationDateMillis,
                "method" to finalRecord.method,
                "waterSource" to finalRecord.waterSource,
                "duration" to finalRecord.duration,
                "durationUnit" to finalRecord.durationUnit,
                "waterQuantity" to finalRecord.waterQuantity,
                "quantityUnit" to finalRecord.quantityUnit,
                "isQuantityMeasured" to finalRecord.isQuantityMeasured,
                "pumpEquipment" to finalRecord.pumpEquipment,
                "costAmountPaise" to finalRecord.costAmountPaise,
                "costPayer" to finalRecord.costPayer,
                "linkedExpenseId" to finalRecord.linkedExpenseId,
                "notes" to finalRecord.notes,
                "status" to finalRecord.status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            withTimeoutOrNull(2500L) { docRef.set(map).await() }
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error adding irrigation record: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun voidIrrigationRecord(ownerUid: String, recordId: String): Result<Unit> {
        return try {
            require(ownerUid.isNotBlank() && recordId.isNotBlank()) { "Owner UID and Record ID required" }
            firestore.collection("users")
                .document(ownerUid)
                .collection("irrigationRecords")
                .document(recordId)
                .update(
                    mapOf(
                        "status" to "VOIDED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).let { task -> withTimeoutOrNull(2500L) { task.await() } }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error voiding irrigation record: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun linkIrrigationRecordToSessionOrCrop(
        ownerUid: String,
        recordId: String,
        farmSessionId: String?,
        sessionName: String?,
        cropId: String?,
        cropName: String?,
        plotId: String? = null,
        plotName: String? = null
    ): Result<Unit> {
        return try {
            require(ownerUid.isNotBlank() && recordId.isNotBlank()) { "Owner UID and Record ID required" }
            val updates = mutableMapOf<String, Any?>(
                "farmSessionId" to farmSessionId,
                "sessionName" to sessionName,
                "cropId" to cropId,
                "cropName" to cropName,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (plotId != null) {
                updates["plotId"] = plotId
                updates["plotName"] = plotName
            }
            firestore.collection("users")
                .document(ownerUid)
                .collection("irrigationRecords")
                .document(recordId)
                .update(updates)
                .let { task -> withTimeoutOrNull(2500L) { task.await() } }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error linking irrigation record: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun updateIrrigationRecord(record: IrrigationRecord): Result<Unit> {
        return try {
            require(record.ownerUid.isNotBlank() && record.id.isNotBlank()) { "Owner UID and Record ID required" }
            val docRef = firestore.collection("users")
                .document(record.ownerUid)
                .collection("irrigationRecords")
                .document(record.id)

            val map = hashMapOf<String, Any?>(
                "ownerUid" to record.ownerUid,
                "farmId" to record.farmId,
                "farmName" to record.farmName,
                "plotId" to record.plotId,
                "plotName" to record.plotName,
                "farmSessionId" to record.farmSessionId,
                "sessionName" to record.sessionName,
                "cropId" to record.cropId,
                "cropName" to record.cropName,
                "irrigationDateMillis" to record.irrigationDateMillis,
                "method" to record.method,
                "waterSource" to record.waterSource,
                "duration" to record.duration,
                "durationUnit" to record.durationUnit,
                "waterQuantity" to record.waterQuantity,
                "quantityUnit" to record.quantityUnit,
                "isQuantityMeasured" to record.isQuantityMeasured,
                "pumpEquipment" to record.pumpEquipment,
                "costAmountPaise" to record.costAmountPaise,
                "costPayer" to record.costPayer,
                "linkedExpenseId" to record.linkedExpenseId,
                "notes" to record.notes,
                "status" to "ACTIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val task = docRef.update(map)
            withTimeoutOrNull(2500L) { task.await() }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating irrigation record: ${e.message}", e)
            Result.failure(e)
        }
    }
}
