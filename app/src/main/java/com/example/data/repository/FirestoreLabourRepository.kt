package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.expense.Expense
import com.example.data.model.expense.ExpenseCategory
import com.example.data.model.expense.ExpenseScope
import com.example.data.model.labour.LabourAttendance
import com.example.data.model.labour.LabourPayout
import com.example.data.model.labour.PayoutType
import com.example.data.model.labour.Worker
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class FirestoreLabourRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreLabourRepo"

        fun create(context: Context): FirestoreLabourRepository {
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
            return FirestoreLabourRepository(db)
        }

        /**
         * Computes the exact start-of-day epoch milliseconds using `java.time.LocalDate`
         * and `java.time.ZoneId.systemDefault()` to prevent timezone logging drift.
         */
        fun getStartOfDay(
            timeMillis: Long? = null,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): Long {
            val localDate = if (timeMillis != null) {
                Instant.ofEpochMilli(timeMillis).atZone(zoneId).toLocalDate()
            } else {
                LocalDate.now(zoneId)
            }
            return localDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        }
    }

    // -------------------------------------------------------------
    // WORKERS
    // -------------------------------------------------------------

    fun observeWorkers(ownerUid: String): Flow<List<Worker>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/workers"
        val registration = firestore.collection("users")
            .document(ownerUid)
            .collection("workers")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Worker::class.java)?.copy(id = doc.id)
                    }.filter { it.status == "ACTIVE" }.sortedBy { it.name }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun addWorker(ownerUid: String, worker: Worker): String {
        require(ownerUid.isNotBlank()) { "Owner UID is required." }
        require(worker.name.isNotBlank()) { "Worker name cannot be blank." }

        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("workers")
            .document()

        val doc = worker.copy(
            id = ref.id,
            ownerUid = ownerUid,
            status = "ACTIVE"
        )

        try {
            withTimeoutOrNull(2500L) { ref.set(doc).await() }
            return ref.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerUid/workers/${ref.id}")
            throw e
        }
    }

    suspend fun updateWorker(ownerUid: String, worker: Worker) {
        require(ownerUid.isNotBlank() && worker.id.isNotBlank()) { "Valid IDs required for worker update." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("workers")
            .document(worker.id)

        try {
            withTimeoutOrNull(2500L) { ref.set(worker.copy(updatedAt = null)).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/workers/${worker.id}")
            throw e
        }
    }

    suspend fun archiveWorker(ownerUid: String, workerId: String) {
        require(ownerUid.isNotBlank() && workerId.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("workers")
            .document(workerId)

        val updates = mapOf(
            "status" to "INACTIVE",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            withTimeoutOrNull(2500L) { ref.update(updates).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/workers/$workerId")
            throw e
        }
    }

    // -------------------------------------------------------------
    // ATTENDANCE & LABOUR RECORDS
    // -------------------------------------------------------------

    fun observeAttendances(ownerUid: String, farmId: String? = null): Flow<List<LabourAttendance>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/labour_attendances"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_attendances")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(LabourAttendance::class.java)?.copy(id = doc.id)
                }.filter { farmId.isNullOrBlank() || it.farmId == farmId }
                 .sortedByDescending { it.workDateMillis }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    suspend fun recordAttendance(ownerUid: String, attendance: LabourAttendance): String {
        require(ownerUid.isNotBlank()) { "Owner UID required." }
        require(attendance.workerId.isNotBlank()) { "Worker ID required." }

        val normalizedDate = getStartOfDay(attendance.workDateMillis)

        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_attendances")
            .document()

        val doc = attendance.copy(
            id = ref.id,
            ownerUid = ownerUid,
            workDateMillis = normalizedDate
        )

        try {
            withTimeoutOrNull(2500L) { ref.set(doc).await() }
            return ref.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerUid/labour_attendances/${ref.id}")
            throw e
        }
    }

    suspend fun batchRecordAttendance(ownerUid: String, attendances: List<LabourAttendance>) {
        if (attendances.isEmpty()) return
        val batch = firestore.batch()
        attendances.forEach { att ->
            val ref = firestore.collection("users")
                .document(ownerUid)
                .collection("labour_attendances")
                .document()

            val doc = att.copy(
                id = ref.id,
                ownerUid = ownerUid,
                workDateMillis = getStartOfDay(att.workDateMillis)
            )
            batch.set(ref, doc)
        }
        try {
            withTimeoutOrNull(2500L) { batch.commit().await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$ownerUid/labour_attendances")
            throw e
        }
    }

    suspend fun deleteAttendance(ownerUid: String, attendanceId: String) {
        require(ownerUid.isNotBlank() && attendanceId.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_attendances")
            .document(attendanceId)
        try {
            withTimeoutOrNull(2500L) { ref.delete().await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerUid/labour_attendances/$attendanceId")
            throw e
        }
    }

    // -------------------------------------------------------------
    // ADVANCES & PAYOUTS
    // -------------------------------------------------------------

    fun observePayouts(ownerUid: String): Flow<List<LabourPayout>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/labour_payouts"
        val registration = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_payouts")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(LabourPayout::class.java)
                            ?.takeUnless { it.isVoided }
                            ?.copy(id = doc.id)
                    }.sortedByDescending { it.payoutDateMillis }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun recordPayout(
        ownerUid: String,
        payout: LabourPayout,
        autoCreateExpense: Boolean,
        farmId: String? = null,
        farmName: String? = null
    ): String {
        require(ownerUid.isNotBlank()) { "Owner UID required." }
        require(payout.workerId.isNotBlank()) { "Worker ID required." }
        require(payout.amountPaise > 0) { "Payout amount must be greater than zero." }

        val userRef = firestore.collection("users").document(ownerUid)
        val payoutRef = userRef.collection("labour_payouts").document()
        val batch = firestore.batch()
        var linkedExpenseId: String? = null

        if (autoCreateExpense) {
            val expenseRef = userRef.collection("expenses").document()
            val category = ExpenseCategory.LABOUR.name
            val noteText = if (payout.typeEnum == PayoutType.ADVANCE) {
                "Labour Advance: ${payout.workerName}"
            } else {
                "Wage Settlement: ${payout.workerName}"
            }

            val expense = Expense(
                id = expenseRef.id,
                ownerUid = ownerUid,
                farmId = farmId ?: "",
                farmName = farmName ?: "",
                description = noteText,
                category = category,
                amountPaise = payout.amountPaise,
                currency = "INR",
                expenseDateMillis = payout.payoutDateMillis,
                expenseScope = ExpenseScope.FARM.name,
                actualPayer = payout.payerType,
                paidBy = payout.payerType,
                notes = payout.notes,
                status = "ACTIVE",
                isLabourPayout = true,
                linkedLabourPayoutId = payoutRef.id
            )
            batch.set(expenseRef, expense)
            linkedExpenseId = expenseRef.id
        }

        val doc = payout.copy(
            id = payoutRef.id,
            ownerUid = ownerUid,
            linkedExpenseId = linkedExpenseId
        )
        batch.set(payoutRef, doc)

        try {
            batch.commit().await()
            return payoutRef.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerUid/labour_payouts/${payoutRef.id}")
            throw e
        }
    }

    suspend fun deletePayout(ownerUid: String, payoutId: String) {
        require(ownerUid.isNotBlank() && payoutId.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_payouts")
            .document(payoutId)

        try {
            val snap = ref.get().await()
            if (!snap.exists()) return
            val payout = snap.toObject(LabourPayout::class.java)?.copy(id = snap.id)
            val batch = firestore.batch()
            batch.update(ref, mapOf("isVoided" to true, "updatedAt" to FieldValue.serverTimestamp()))
            payout?.linkedExpenseId?.let { expenseId ->
                val expenseRef = firestore.collection("users")
                    .document(ownerUid)
                    .collection("expenses")
                    .document(expenseId)
                batch.update(
                    expenseRef,
                    mapOf(
                        "status" to "VOIDED",
                        "isVoided" to true,
                        "voidReason" to "Linked labour payout voided",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerUid/labour_payouts/$payoutId")
            throw e
        }
    }

    suspend fun updateAttendance(ownerUid: String, attendance: LabourAttendance) {
        require(ownerUid.isNotBlank() && attendance.id.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_attendances")
            .document(attendance.id)
        try {
            val task = ref.set(attendance.copy(ownerUid = ownerUid, workDateMillis = getStartOfDay(attendance.workDateMillis), updatedAt = null))
            withTimeoutOrNull(2500L) { task.await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/labour_attendances/${attendance.id}")
            throw e
        }
    }

    suspend fun updatePayout(ownerUid: String, payout: LabourPayout) {
        require(ownerUid.isNotBlank() && payout.id.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("labour_payouts")
            .document(payout.id)
        try {
            val task = ref.set(payout.copy(ownerUid = ownerUid, updatedAt = null))
            withTimeoutOrNull(2500L) { task.await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/labour_payouts/${payout.id}")
            throw e
        }
    }
}
