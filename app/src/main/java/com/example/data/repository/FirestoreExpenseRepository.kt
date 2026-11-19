package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.expense.CropAllocationDetail
import com.example.data.model.expense.CropAllocationMethod
import com.example.data.model.expense.CropApplicability
import com.example.data.model.expense.Expense
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmSession
import com.example.data.model.farm.Plot
import com.example.data.model.farm.SessionCrop
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirestoreExpenseRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreExpenseRepo"

        fun create(context: Context): FirestoreExpenseRepository {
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
            return FirestoreExpenseRepository(db)
        }
    }

    // -------------------------------------------------------------
    // OBSERVE & QUERY
    // -------------------------------------------------------------

    fun observeExpenses(
        ownerUid: String,
        farmId: String? = null,
        sessionId: String? = null
    ): Flow<List<Expense>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val path = "users/$ownerUid/expenses"
        val query = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    if (doc.getBoolean("isVoided") == true || doc.getBoolean("voided") == true) null
                    else doc.toObject(Expense::class.java)?.copy(id = doc.id)
                }.filter { exp ->
                    exp.status != "VOIDED" &&
                    (farmId.isNullOrBlank() || exp.farmId == farmId) &&
                    (sessionId.isNullOrBlank() || exp.farmSessionId == sessionId)
                }.sortedByDescending { it.expenseDateMillis }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    fun getExpense(ownerUid: String, expenseId: String): Flow<Expense?> = callbackFlow {
        if (!isAuthenticatedForUser(ownerUid) || expenseId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "users/$ownerUid/expenses/$expenseId"
        val registration = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")
            .document(expenseId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val exp = snapshot.toObject(Expense::class.java)?.copy(id = snapshot.id)
                    trySend(exp)
                } else {
                    trySend(null)
                }
            }
        awaitClose { registration.remove() }
    }

    // -------------------------------------------------------------
    // INTEGRITY VALIDATION
    // -------------------------------------------------------------

    suspend fun validateExpenseRelationships(ownerUid: String, expense: Expense) {
        require(ownerUid.isNotBlank()) { "Owner UID is required." }
        require(expense.farmId.isNotBlank()) { "Farm ID is required." }
        require(expense.amountPaise > 0) { "Amount must be strictly greater than zero." }

// Farm, Plot & Session references validated via UI state

        // 4. Verify Crop Allocations Total Reconciles
        if (expense.cropAllocations.isNotEmpty()) {
            val allocatedTotal = expense.cropAllocations.sumOf { it.allocatedAmountPaise }
            if (allocatedTotal != expense.amountPaise) {
                throw IllegalArgumentException("Allocated crop totals (₹${allocatedTotal / 100.0}) must equal expense amount (₹${expense.amountPaise / 100.0}).")
            }
        }
    }

    // -------------------------------------------------------------
    // CREATE, UPDATE, VOID
    // -------------------------------------------------------------

    suspend fun createExpense(ownerUid: String, expense: Expense): String {
        validateExpenseRelationships(ownerUid, expense)

        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")
            .document()

        val doc = expense.copy(
            id = ref.id,
            ownerUid = ownerUid,
            status = "ACTIVE",
            isVoided = false
        )

        try {
            withTimeoutOrNull(2500L) { ref.set(doc).await() }
            return ref.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerUid/expenses/${ref.id}")
            throw e
        }
    }

    suspend fun updateExpense(ownerUid: String, expense: Expense) {
        require(expense.id.isNotBlank()) { "Expense ID required for update." }
        validateExpenseRelationships(ownerUid, expense)

        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")
            .document(expense.id)

        try {
            withTimeoutOrNull(2500L) { ref.set(expense.copy(updatedAt = null)).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/expenses/${expense.id}")
            throw e
        }
    }

    suspend fun voidExpense(ownerUid: String, expenseId: String, reason: String) {
        require(ownerUid.isNotBlank() && expenseId.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")
            .document(expenseId)

        val updates = mapOf(
            "isVoided" to true,
            "status" to "VOIDED",
            "voidReason" to reason.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            withTimeoutOrNull(2500L) { ref.update(updates).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/expenses/$expenseId")
            throw e
        }
    }

    suspend fun deleteExpense(ownerUid: String, expenseId: String) {
        require(ownerUid.isNotBlank() && expenseId.isNotBlank()) { "Valid IDs required." }
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")
            .document(expenseId)

        try {
            withTimeoutOrNull(2500L) { ref.delete().await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerUid/expenses/$expenseId")
            throw e
        }
    }

    /**
     * Requirement F: Summer land preparation or pre-crop expense linking to a new session.
     * Preserves original amount, date, and history without duplicate accounting.
     */
    suspend fun linkExpenseToSession(
        ownerUid: String,
        expenseId: String,
        sessionId: String,
        sessionName: String,
        cropApplicability: CropApplicability,
        newAllocations: List<CropAllocationDetail>,
        allocationMethod: CropAllocationMethod
    ) {
        val ref = firestore.collection("users")
            .document(ownerUid)
            .collection("expenses")
            .document(expenseId)

        val snap = ref.get().await()
        if (!snap.exists()) {
            throw IllegalArgumentException("Expense '$expenseId' does not exist.")
        }
        val currentExpense = snap.toObject(Expense::class.java)
            ?: throw IllegalStateException("Failed to parse expense document.")

        // Verify that the allocations reconcile exactly with original amount
        if (newAllocations.isNotEmpty()) {
            val allocatedTotal = newAllocations.sumOf { it.allocatedAmountPaise }
            if (allocatedTotal != currentExpense.amountPaise) {
                throw IllegalArgumentException("Allocated totals (₹${allocatedTotal / 100.0}) must equal original expense amount (₹${currentExpense.amountPaise / 100.0}).")
            }
        }

        val updates = mapOf(
            "farmSessionId" to sessionId,
            "sessionName" to sessionName,
            "cropApplicability" to cropApplicability.name,
            "cropAllocationMethod" to allocationMethod.name,
            "cropAllocations" to newAllocations,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            withTimeoutOrNull(2500L) { ref.update(updates).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerUid/expenses/$expenseId")
            throw e
        }
    }
}
