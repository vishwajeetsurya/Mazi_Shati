package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.batai.AgreementStatus
import com.example.data.model.batai.AssignmentScope
import com.example.data.model.batai.BataiAdvance
import com.example.data.model.batai.BataiAgreement
import com.example.data.model.batai.Partner
import com.example.data.model.batai.PartnerAssignment
import com.example.data.model.farm.Farm
import com.example.data.model.farm.FarmManagementType
import com.example.data.model.farm.Plot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import com.google.firebase.firestore.SetOptions

class FirestoreBataiRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreBataiRepo"

        fun create(context: Context): FirestoreBataiRepository {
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
            return FirestoreBataiRepository(db)
        }
    }

    // -------------------------------------------------------------
    // PARTNER MANAGEMENT
    // -------------------------------------------------------------

    fun observePartners(ownerId: String): Flow<List<Partner>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$ownerId/partners"
        val registration = firestore.collection("users")
            .document(ownerId)
            .collection("partners")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val partners = snapshot.documents.mapNotNull { doc ->
                        if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                        else doc.toObject(Partner::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }.sortedBy { it.name.lowercase() }
                    trySend(partners)
                }
            }
        awaitClose { registration.remove() }
    }

    fun getPartner(ownerId: String, partnerId: String): Flow<Partner?> = callbackFlow {
        if (!isAuthenticatedForUser(ownerId) || partnerId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "users/$ownerId/partners/$partnerId"
        val registration = firestore.collection("users")
            .document(ownerId)
            .collection("partners")
            .document(partnerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val partner = snapshot.toObject(Partner::class.java)?.copy(id = snapshot.id)
                    trySend(partner)
                } else {
                    trySend(null)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun createPartner(ownerId: String, partner: Partner): String {
        require(ownerId.isNotBlank()) { "Owner ID is required" }
        require(partner.name.isNotBlank()) { "Partner name cannot be empty" }
        if (partner.phoneNumber.isNotBlank()) {
            require(Partner.isValidPhoneNumber(partner.phoneNumber)) { "Invalid phone number format" }
        }

        val ref = firestore.collection("users")
            .document(ownerId)
            .collection("partners")
            .document()

        val docData = hashMapOf(
            "ownerId" to ownerId,
            "name" to partner.name.trim(),
            "phoneNumber" to partner.phoneNumber.trim(),
            "village" to partner.village.trim(),
            "notes" to partner.notes.trim(),
            "isArchived" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            withTimeoutOrNull(2500L) { ref.set(docData).await() }
            return ref.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerId/partners/${ref.id}")
            throw e
        }
    }

    suspend fun updatePartner(ownerId: String, partner: Partner) {
        require(ownerId.isNotBlank() && partner.id.isNotBlank()) { "Valid IDs required" }
        require(partner.name.isNotBlank()) { "Partner name cannot be empty" }
        if (partner.phoneNumber.isNotBlank()) {
            require(Partner.isValidPhoneNumber(partner.phoneNumber)) { "Invalid phone number format" }
        }

        val ref = firestore.collection("users")
            .document(ownerId)
            .collection("partners")
            .document(partner.id)

        val updates = hashMapOf<String, Any>(
            "name" to partner.name.trim(),
            "phoneNumber" to partner.phoneNumber.trim(),
            "village" to partner.village.trim(),
            "notes" to partner.notes.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            withTimeoutOrNull(2500L) { ref.update(updates).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerId/partners/${partner.id}")
            throw e
        }
    }

    suspend fun archivePartner(ownerId: String, partnerId: String) {
        require(ownerId.isNotBlank() && partnerId.isNotBlank()) { "Valid IDs required" }
        val ref = firestore.collection("users")
            .document(ownerId)
            .collection("partners")
            .document(partnerId)

        try {
            withTimeoutOrNull(2500L) { ref.update("isArchived", true, "updatedAt", FieldValue.serverTimestamp()).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerId/partners/$partnerId")
            throw e
        }
    }

    // -------------------------------------------------------------
    // ASSIGNMENTS & AGREEMENTS
    // -------------------------------------------------------------

    fun observeAssignments(ownerId: String, farmId: String? = null): Flow<List<PartnerAssignment>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$ownerId/assignments"
        val query = firestore.collection("users")
            .document(ownerId)
            .collection("assignments")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                    else doc.toObject(PartnerAssignment::class.java)?.copy(id = doc.id)
                }.distinctBy { it.id }.filter { farmId.isNullOrBlank() || it.farmId == farmId }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    fun observeAgreements(ownerId: String, farmId: String? = null): Flow<List<BataiAgreement>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$ownerId/agreements"
        val query = firestore.collection("users")
            .document(ownerId)
            .collection("agreements")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                    else doc.toObject(BataiAgreement::class.java)?.copy(id = doc.id)
                }.distinctBy { it.id }.filter { farmId.isNullOrBlank() || it.farmId == farmId }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    fun getAgreement(ownerId: String, agreementId: String): Flow<BataiAgreement?> = callbackFlow {
        if (!isAuthenticatedForUser(ownerId) || agreementId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "users/$ownerId/agreements/$agreementId"
        val registration = firestore.collection("users")
            .document(ownerId)
            .collection("agreements")
            .document(agreementId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val agreement = snapshot.toObject(BataiAgreement::class.java)?.copy(id = snapshot.id)
                    trySend(agreement)
                } else {
                    trySend(null)
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * Requirement G: Validation of farm ownership and plot relationships.
     * Requirement C: Prevent overlapping active assignments.
     */
    suspend fun validateAssignmentIntegrity(
        ownerId: String,
        farmId: String,
        scope: AssignmentScope,
        selectedPlotIds: List<String>,
        excludeAssignmentId: String? = null
    ) {
        if (scope == AssignmentScope.SELECTED_PLOTS && selectedPlotIds.isEmpty()) {
            throw IllegalArgumentException("Please select at least one plot for plot-scoped assignment.")
        }

        // Check overlapping active assignments with timeout resilience
        val activeAssignmentsSnap = withTimeoutOrNull(1800L) {
            firestore.collection("users")
                .document(ownerId)
                .collection("assignments")
                .get()
                .await()
        }

        val activeAssignments = activeAssignmentsSnap?.documents?.mapNotNull { doc ->
            if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
            else doc.toObject(PartnerAssignment::class.java)?.copy(id = doc.id)
        }?.filter {
            it.farmId == farmId &&
                it.status == AgreementStatus.ACTIVE.name &&
                (excludeAssignmentId.isNullOrBlank() || it.id != excludeAssignmentId)
        } ?: emptyList()

        for (active in activeAssignments) {
            if (active.scopeEnum == AssignmentScope.ENTIRE_FARM) {
                throw IllegalStateException("Selected farm already has an active whole-farm Bataidar assignment (Partner: ${active.partnerName}). You must end or cancel that agreement before creating a new one.")
            } else if (scope == AssignmentScope.ENTIRE_FARM) {
                throw IllegalStateException("Cannot create a whole-farm assignment because plot-level active assignments already exist on selected farm (Partner: ${active.partnerName}).")
            } else {
                // Both are plot-scoped: check for overlapping plots
                val overlap = active.selectedPlotIds.intersect(selectedPlotIds.toSet())
                if (overlap.isNotEmpty()) {
                    throw IllegalStateException("Conflicting Assignment: Plot(s) ${overlap.joinToString()} already have an active partner assignment with ${active.partnerName}.")
                }
            }
        }
    }

    /**
     * Atomic creation of Assignment + Agreement with integrity checks.
     */
    suspend fun createAssignmentWithAgreement(
        ownerId: String,
        assignment: PartnerAssignment,
        agreement: BataiAgreement
    ): Pair<String, String> {
        val validationErr = agreement.validate()
        if (validationErr != null) {
            throw IllegalArgumentException(validationErr)
        }

        val scopeEnum = AssignmentScope.fromString(assignment.scope)
        validateAssignmentIntegrity(
            ownerId = ownerId,
            farmId = assignment.farmId,
            scope = scopeEnum,
            selectedPlotIds = assignment.selectedPlotIds
        )

        val batch = firestore.batch()

        val assignmentRef = firestore.collection("users")
            .document(ownerId)
            .collection("assignments")
            .document()

        val agreementRef = firestore.collection("users")
            .document(ownerId)
            .collection("agreements")
            .document()

        val finalAssignment = assignment.copy(
            id = assignmentRef.id,
            ownerId = ownerId
        )

        val finalAgreement = agreement.copy(
            id = agreementRef.id,
            ownerId = ownerId,
            assignmentId = assignmentRef.id,
            farmId = assignment.farmId,
            partnerId = assignment.partnerId,
            partnerName = assignment.partnerName,
            scope = assignment.scope,
            applicablePlotIds = assignment.selectedPlotIds
        )

        batch.set(assignmentRef, finalAssignment)
        batch.set(agreementRef, finalAgreement)

        // Ensure Farm managementType is set to PARTNER_MANAGED
        val farmRef = firestore.collection("users")
            .document(ownerId)
            .collection("farms")
            .document(assignment.farmId)
        batch.set(farmRef, mapOf("managementType" to FarmManagementType.PARTNER_MANAGED.name, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())

        try {
            withTimeoutOrNull(2500L) { batch.commit().await() }
            return Pair(assignmentRef.id, agreementRef.id)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$ownerId/assignments/${assignmentRef.id}")
            throw e
        }
    }

    /**
     * Automatically synchronizes Farm.managementType based on active Batai agreements for that farm:
     * - If at least one non-archived ACTIVE agreement exists -> PARTNER_MANAGED
     * - Otherwise -> reverts cleanly to OWNER_MANAGED
     */
    suspend fun syncFarmManagementType(ownerId: String, farmId: String) {
        if (ownerId.isBlank() || farmId.isBlank()) return
        try {
            val snap = withTimeoutOrNull(2500L) {
                firestore.collection("users")
                    .document(ownerId)
                    .collection("agreements")
                    .get()
                    .await()
            } ?: return

            val hasActiveAgreement = snap.documents.any { doc ->
                val archived = doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true
                val docFarmId = doc.getString("farmId")
                val status = doc.getString("status")
                !archived && docFarmId == farmId && status == AgreementStatus.ACTIVE.name
            }

            val targetType = if (hasActiveAgreement) {
                FarmManagementType.PARTNER_MANAGED.name
            } else {
                FarmManagementType.OWNER_MANAGED.name
            }

            val farmRef = firestore.collection("users")
                .document(ownerId)
                .collection("farms")
                .document(farmId)

            withTimeoutOrNull(2500L) {
                farmRef.set(
                    mapOf("managementType" to targetType, "updatedAt" to FieldValue.serverTimestamp()),
                    SetOptions.merge()
                ).await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync managementType for farm $farmId: ${e.message}")
        }
    }

    suspend fun updateAssignmentWithAgreement(
        ownerId: String,
        assignmentId: String,
        agreementId: String,
        assignment: PartnerAssignment,
        agreement: BataiAgreement,
        previousFarmId: String? = null
    ) {
        require(ownerId.isNotBlank() && agreementId.isNotBlank()) { "Valid IDs required" }
        val validationErr = agreement.validate()
        if (validationErr != null) {
            throw IllegalArgumentException(validationErr)
        }

        val scopeEnum = AssignmentScope.fromString(assignment.scope)
        validateAssignmentIntegrity(
            ownerId = ownerId,
            farmId = assignment.farmId,
            scope = scopeEnum,
            selectedPlotIds = assignment.selectedPlotIds,
            excludeAssignmentId = assignmentId.ifBlank { null }
        )

        val batch = firestore.batch()
        val effectiveAssignmentId = if (assignmentId.isNotBlank()) {
            assignmentId
        } else {
            firestore.collection("users").document(ownerId).collection("assignments").document().id
        }

        val assignmentRef = firestore.collection("users")
            .document(ownerId)
            .collection("assignments")
            .document(effectiveAssignmentId)

        val agreementRef = firestore.collection("users")
            .document(ownerId)
            .collection("agreements")
            .document(agreementId)

        val finalAssignment = assignment.copy(
            id = effectiveAssignmentId,
            ownerId = ownerId,
            updatedAt = null
        )

        val finalAgreement = agreement.copy(
            id = agreementId,
            ownerId = ownerId,
            assignmentId = effectiveAssignmentId,
            farmId = assignment.farmId,
            partnerId = assignment.partnerId,
            partnerName = assignment.partnerName,
            scope = assignment.scope,
            applicablePlotIds = assignment.selectedPlotIds,
            updatedAt = null
        )

        batch.set(assignmentRef, finalAssignment)
        batch.set(agreementRef, finalAgreement)

        val farmRef = firestore.collection("users")
            .document(ownerId)
            .collection("farms")
            .document(assignment.farmId)
        batch.set(
            farmRef,
            mapOf("managementType" to FarmManagementType.PARTNER_MANAGED.name, "updatedAt" to FieldValue.serverTimestamp()),
            SetOptions.merge()
        )

        try {
            withTimeoutOrNull(2500L) { batch.commit().await() }
            if (!previousFarmId.isNullOrBlank() && previousFarmId != assignment.farmId) {
                syncFarmManagementType(ownerId, previousFarmId)
            }
            syncFarmManagementType(ownerId, assignment.farmId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerId/agreements/$agreementId")
            throw e
        }
    }

    suspend fun updateAgreementStatus(
        ownerId: String,
        agreementId: String,
        assignmentId: String,
        newStatus: AgreementStatus,
        endDateMillis: Long? = null,
        farmId: String? = null
    ) {
        require(ownerId.isNotBlank() && agreementId.isNotBlank()) { "Valid IDs required" }

        val batch = firestore.batch()
        val agreementRef = firestore.collection("users")
            .document(ownerId)
            .collection("agreements")
            .document(agreementId)

        val resolvedFarmId = farmId?.takeIf { it.isNotBlank() } ?: runCatching {
            withTimeoutOrNull(1800L) { agreementRef.get().await().getString("farmId") }
        }.getOrNull()

        val agreementUpdates = mutableMapOf<String, Any>(
            "status" to newStatus.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (endDateMillis != null) {
            agreementUpdates["effectiveEndDateMillis"] = endDateMillis
        }
        batch.update(agreementRef, agreementUpdates)

        if (assignmentId.isNotBlank()) {
            val assignmentRef = firestore.collection("users")
                .document(ownerId)
                .collection("assignments")
                .document(assignmentId)

            val assignmentUpdates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (endDateMillis != null) {
                assignmentUpdates["endDateMillis"] = endDateMillis
            }
            batch.update(assignmentRef, assignmentUpdates)
        }

        try {
            withTimeoutOrNull(2500L) { batch.commit().await() }
            if (!resolvedFarmId.isNullOrBlank()) {
                syncFarmManagementType(ownerId, resolvedFarmId)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerId/agreements/$agreementId")
            throw e
        }
    }

    suspend fun updateAgreement(ownerId: String, agreement: BataiAgreement) {
        require(ownerId.isNotBlank() && agreement.id.isNotBlank()) { "Valid IDs required" }
        val agreementRef = firestore.collection("users")
            .document(ownerId)
            .collection("agreements")
            .document(agreement.id)
        try {
            val task = agreementRef.set(agreement.copy(ownerId = ownerId, updatedAt = null))
            withTimeoutOrNull(2500L) { task.await() }
            syncFarmManagementType(ownerId, agreement.farmId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerId/agreements/${agreement.id}")
            throw e
        }
    }

    suspend fun deleteAgreement(ownerId: String, agreementId: String, assignmentId: String = "", farmId: String? = null) {
        require(ownerId.isNotBlank() && agreementId.isNotBlank()) { "Valid IDs required" }
        val agreementRef = firestore.collection("users").document(ownerId).collection("agreements").document(agreementId)
        val resolvedFarmId = farmId?.takeIf { it.isNotBlank() } ?: runCatching {
            withTimeoutOrNull(1800L) { agreementRef.get().await().getString("farmId") }
        }.getOrNull()

        val batch = firestore.batch()
        batch.update(agreementRef, mapOf("isArchived" to true, "status" to AgreementStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp()))
        if (assignmentId.isNotBlank()) {
            val assignmentRef = firestore.collection("users").document(ownerId).collection("assignments").document(assignmentId)
            batch.update(assignmentRef, mapOf("isArchived" to true, "status" to AgreementStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp()))
        }
        try {
            val task = batch.commit()
            withTimeoutOrNull(2500L) { task.await() }
            if (!resolvedFarmId.isNullOrBlank()) {
                syncFarmManagementType(ownerId, resolvedFarmId)
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerId/agreements/$agreementId")
            throw e
        }
    }

    // -------------------------------------------------------------
    // OWNER CASH ADVANCES TO BATAIDAR (users/{ownerId}/bataiAdvances)
    // -------------------------------------------------------------

    fun observeAdvances(ownerId: String): Flow<List<BataiAdvance>> = callbackFlow {
        if (!isAuthenticatedForUser(ownerId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$ownerId/bataiAdvances"
        val registration = firestore.collection("users")
            .document(ownerId)
            .collection("bataiAdvances")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        val voided = doc.getBoolean("isVoided") == true || doc.getBoolean("voided") == true
                        if (voided) null
                        else doc.toObject(BataiAdvance::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }.sortedByDescending { it.advanceDateMillis }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun createAdvance(ownerId: String, advance: BataiAdvance): String {
        require(ownerId.isNotBlank()) { "Owner ID is required" }
        require(advance.partnerId.isNotBlank()) { "Bataidar partner is required" }
        require(advance.amountPaise > 0L) { "Advance amount must be greater than zero" }

        val ref = firestore.collection("users")
            .document(ownerId)
            .collection("bataiAdvances")
            .document()

        val payload = hashMapOf(
            "id" to ref.id,
            "ownerId" to ownerId,
            "agreementId" to advance.agreementId,
            "partnerId" to advance.partnerId,
            "partnerName" to advance.partnerName.trim(),
            "farmId" to advance.farmId,
            "farmName" to advance.farmName.trim(),
            "amountPaise" to advance.amountPaise,
            "advanceDateMillis" to advance.advanceDateMillis,
            "note" to advance.note.trim(),
            "isVoided" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            withTimeoutOrNull(2500L) { ref.set(payload).await() }
            return ref.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$ownerId/bataiAdvances/${ref.id}")
            throw e
        }
    }

    suspend fun updateAdvance(ownerId: String, advance: BataiAdvance) {
        require(ownerId.isNotBlank() && advance.id.isNotBlank()) { "Valid advance ID required" }
        require(advance.amountPaise > 0L) { "Advance amount must be greater than zero" }

        val ref = firestore.collection("users")
            .document(ownerId)
            .collection("bataiAdvances")
            .document(advance.id)

        val updates = hashMapOf<String, Any>(
            "ownerId" to ownerId,
            "agreementId" to advance.agreementId,
            "partnerId" to advance.partnerId,
            "partnerName" to advance.partnerName.trim(),
            "farmId" to advance.farmId,
            "farmName" to advance.farmName.trim(),
            "amountPaise" to advance.amountPaise,
            "advanceDateMillis" to advance.advanceDateMillis,
            "note" to advance.note.trim(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            withTimeoutOrNull(2500L) { ref.update(updates).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$ownerId/bataiAdvances/${advance.id}")
            throw e
        }
    }

    suspend fun deleteAdvance(ownerId: String, advanceId: String) {
        require(ownerId.isNotBlank() && advanceId.isNotBlank()) { "Valid advance ID required" }
        val ref = firestore.collection("users")
            .document(ownerId)
            .collection("bataiAdvances")
            .document(advanceId)
        try {
            withTimeoutOrNull(2500L) {
                ref.update("isVoided", true, "updatedAt", FieldValue.serverTimestamp()).await()
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$ownerId/bataiAdvances/$advanceId")
            throw e
        }
    }
}
