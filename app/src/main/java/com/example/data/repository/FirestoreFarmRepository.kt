package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import com.google.firebase.firestore.SetOptions
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun isAuthenticatedForUser(userId: String): Boolean {
    if (userId.isBlank()) return false
    val currentUid = try {
        FirebaseAuth.getInstance().currentUser?.uid
    } catch (_: Exception) {
        null
    }
    return !currentUid.isNullOrBlank() && currentUid == userId
}

fun handleFirestoreError(exception: Exception, operationType: OperationType, path: String?): String {
    val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
    val currentUser = auth?.currentUser ?: return ""

    val providerInfoList = currentUser.providerData.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    }

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser.uid)
        put("email", currentUser.email)
        put("emailVerified", currentUser.isEmailVerified)
        put("tenantId", currentUser.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", exception.message ?: exception.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreFarmRepository(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "FirestoreFarmRepo"

        fun create(context: Context): FirestoreFarmRepository {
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
            return FirestoreFarmRepository(db)
        }
    }

    // ---------------------------------------------------------
    // 1. FARMS
    // ---------------------------------------------------------

    fun observeFarms(userId: String): Flow<List<Farm>> = callbackFlow {
        if (!isAuthenticatedForUser(userId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/farms"
        val registration = firestore.collection("users")
            .document(userId)
            .collection("farms")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                        else doc.toObject(Farm::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    fun observeAllFarmsIncludingArchived(userId: String): Flow<List<Farm>> = callbackFlow {
        if (!isAuthenticatedForUser(userId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/farms"
        val registration = firestore.collection("users")
            .document(userId)
            .collection("farms")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                        else doc.toObject(Farm::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    fun getFarm(userId: String, farmId: String): Flow<Farm?> = callbackFlow {
        if (!isAuthenticatedForUser(userId) || farmId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val path = "users/$userId/farms/$farmId"
        val registration = firestore.collection("users")
            .document(userId)
            .collection("farms")
            .document(farmId)
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(null)
                    return@addSnapshotListener
                }
                val farm = if (doc != null && doc.exists()) {
                    doc.toObject(Farm::class.java)?.copy(id = doc.id)
                } else null
                trySend(farm)
            }
        awaitClose { registration.remove() }
    }

    suspend fun createFarm(userId: String, farm: Farm): String {
        require(userId.isNotBlank()) { "User ID required" }
        require(farm.farmName.isNotBlank()) { "Farm name is required" }
        require(farm.totalArea > 0) { "Total farm area must be greater than zero" }

        val path = "users/$userId/farms"
        try {
            val farmsRef = firestore.collection("users").document(userId).collection("farms")
            val newDocRef = farmsRef.document()
            val payload = mapOf(
                "ownerId" to userId,
                "farmName" to farm.farmName.trim(),
                "totalArea" to farm.totalArea,
                "areaUnit" to farm.areaUnit,
                "plotCount" to farm.plotCount,
                "location" to farm.location.trim(),
                "notes" to farm.notes.trim(),
                "managementType" to farm.managementType,
                "isArchived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { newDocRef.set(payload).await() }
            return newDocRef.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun updateFarm(userId: String, farm: Farm) {
        require(userId.isNotBlank() && farm.id.isNotBlank()) { "Farm ID and User ID required for update" }
        require(farm.farmName.isNotBlank()) { "Farm name is required" }
        require(farm.totalArea > 0) { "Total farm area must be greater than zero" }

        val path = "users/$userId/farms/${farm.id}"
        try {
            val docRef = firestore.collection("users").document(userId).collection("farms").document(farm.id)
            val payload = mapOf(
                "farmName" to farm.farmName.trim(),
                "totalArea" to farm.totalArea,
                "areaUnit" to farm.areaUnit,
                "plotCount" to farm.plotCount,
                "location" to farm.location.trim(),
                "notes" to farm.notes.trim(),
                "managementType" to farm.managementType,
                "isArchived" to farm.isArchived,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { docRef.update(payload).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun archiveFarm(userId: String, farmId: String) {
        require(userId.isNotBlank() && farmId.isNotBlank()) { "Invalid IDs for archive" }
        val path = "users/$userId/farms/$farmId"
        try {
            val docRef = firestore.collection("users").document(userId).collection("farms").document(farmId)
            docRef.update(
                mapOf(
                    "isArchived" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    // ---------------------------------------------------------
    // 2. PLOTS
    // ---------------------------------------------------------

    fun observePlots(userId: String, farmId: String): Flow<List<Plot>> = callbackFlow {
        if (!isAuthenticatedForUser(userId) || farmId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/farms/$farmId/plots"
        val registration = firestore.collection("users")
            .document(userId)
            .collection("farms")
            .document(farmId)
            .collection("plots")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                        else doc.toObject(Plot::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun syncExactFarmPlotCount(userId: String, farmId: String) {
        if (userId.isBlank() || farmId.isBlank()) return
        try {
            val snap = firestore.collection("users")
                .document(userId)
                .collection("farms")
                .document(farmId)
                .collection("plots")
                .get()
                .await()
            val exactCount = snap.documents
                .filter { doc -> doc.getBoolean("isArchived") != true && doc.getBoolean("archived") != true }
                .distinctBy { it.id }
                .size
            withTimeoutOrNull(2500L) {
                firestore.collection("users")
                    .document(userId)
                    .collection("farms")
                    .document(farmId)
                    .update(
                        mapOf(
                            "plotCount" to exactCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "syncExactFarmPlotCount warning: ${e.message}")
        }
    }

    suspend fun createPlot(
        userId: String,
        farmId: String,
        plot: Plot,
        farmTotalAreaInAcres: Double,
        existingPlotsAreaInAcres: Double
    ): String {
        require(userId.isNotBlank() && farmId.isNotBlank()) { "Invalid IDs for plot creation" }
        require(plot.name.isNotBlank()) { "Plot name is required" }
        require(plot.area > 0) { "Plot area must be greater than zero" }

        val newPlotAreaInAcres = plot.unitEnum.toAcres(plot.area)
        val projectedTotal = existingPlotsAreaInAcres + newPlotAreaInAcres
        if (projectedTotal > farmTotalAreaInAcres + 0.001) {
            throw IllegalArgumentException(
                "Total plots area (${String.format("%.2f", projectedTotal)} acres) exceeds farm area (${String.format("%.2f", farmTotalAreaInAcres)} acres)"
            )
        }

        val path = "users/$userId/farms/$farmId/plots"
        try {
            val plotsRef = firestore.collection("users")
                .document(userId)
                .collection("farms")
                .document(farmId)
                .collection("plots")

            val newDocRef = plotsRef.document()
            val payload = mapOf(
                "ownerId" to userId,
                "farmId" to farmId,
                "name" to plot.name.trim(),
                "area" to plot.area,
                "unit" to plot.unit,
                "notes" to plot.notes.trim(),
                "isArchived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { newDocRef.set(payload).await() }

            // Recompute exact unique non-archived plot count on parent farm document
            syncExactFarmPlotCount(userId, farmId)

            return newDocRef.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun updatePlot(
        userId: String,
        farmId: String,
        plot: Plot,
        farmTotalAreaInAcres: Double,
        existingOtherPlotsAreaInAcres: Double
    ) {
        require(userId.isNotBlank() && farmId.isNotBlank() && plot.id.isNotBlank()) { "Invalid IDs" }
        require(plot.name.isNotBlank()) { "Plot name is required" }
        require(plot.area > 0) { "Plot area must be greater than zero" }

        val updatedPlotAreaInAcres = plot.unitEnum.toAcres(plot.area)
        val projectedTotal = existingOtherPlotsAreaInAcres + updatedPlotAreaInAcres
        if (projectedTotal > farmTotalAreaInAcres + 0.001) {
            throw IllegalArgumentException(
                "Total plots area (${String.format("%.2f", projectedTotal)} acres) exceeds farm area (${String.format("%.2f", farmTotalAreaInAcres)} acres)"
            )
        }

        val path = "users/$userId/farms/$farmId/plots/${plot.id}"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("farms")
                .document(farmId)
                .collection("plots")
                .document(plot.id)

            val payload = mapOf(
                "name" to plot.name.trim(),
                "area" to plot.area,
                "unit" to plot.unit,
                "notes" to plot.notes.trim(),
                "isArchived" to plot.isArchived,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { docRef.update(payload).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun archivePlot(userId: String, farmId: String, plotId: String) {
        require(userId.isNotBlank() && farmId.isNotBlank() && plotId.isNotBlank()) { "Invalid IDs" }
        val path = "users/$userId/farms/$farmId/plots/$plotId"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("farms")
                .document(farmId)
                .collection("plots")
                .document(plotId)

            docRef.update(
                mapOf(
                    "isArchived" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            syncExactFarmPlotCount(userId, farmId)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    // ---------------------------------------------------------
    // 3. SESSIONS & CROPS
    // ---------------------------------------------------------

    fun observeSessions(userId: String, farmId: String? = null): Flow<List<FarmSession>> = callbackFlow {
        if (!isAuthenticatedForUser(userId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/sessions"
        val query = firestore.collection("users")
            .document(userId)
            .collection("sessions")

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, path)
                trySend(emptyList())
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val list = snapshot.documents.mapNotNull { doc ->
                    if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                    else doc.toObject(FarmSession::class.java)?.copy(id = doc.id)
                }.distinctBy { it.id }.filter { farmId.isNullOrBlank() || it.farmId == farmId }
                trySend(list)
            }
        }
        awaitClose { registration.remove() }
    }

    fun observeSessionCrops(userId: String, sessionId: String): Flow<List<SessionCrop>> = callbackFlow {
        if (!isAuthenticatedForUser(userId) || sessionId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/sessionCrops"
        val registration = firestore.collection("users")
            .document(userId)
            .collection("sessionCrops")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                        else doc.toObject(SessionCrop::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }.filter { it.sessionId == sessionId }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    suspend fun getSessionCropsOnce(userId: String, sessionId: String): List<SessionCrop> {
        if (!isAuthenticatedForUser(userId) || sessionId.isBlank()) return emptyList()
        val snap = firestore.collection("users")
            .document(userId)
            .collection("sessionCrops")
            .whereEqualTo("sessionId", sessionId)
            .whereEqualTo("isArchived", false)
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            doc.toObject(SessionCrop::class.java)?.copy(id = doc.id)
        }.distinctBy { it.id }
    }

    fun observeAllSessionCrops(userId: String): Flow<List<SessionCrop>> = callbackFlow {
        if (!isAuthenticatedForUser(userId)) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val path = "users/$userId/sessionCrops"
        val registration = firestore.collection("users")
            .document(userId)
            .collection("sessionCrops")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        if (doc.getBoolean("isArchived") == true || doc.getBoolean("archived") == true) null
                        else doc.toObject(SessionCrop::class.java)?.copy(id = doc.id)
                    }.distinctBy { it.id }
                    trySend(list)
                }
            }
        awaitClose { registration.remove() }
    }

    /**
     * Atomically creates a FarmSession and its associated SessionCrop records.
     * Supports both Single-Crop and Intercrop allocations with separate crop records.
     */
    suspend fun createSessionWithCrops(
        userId: String,
        session: FarmSession,
        crops: List<SessionCrop>,
        maxApplicableAreaInAcres: Double
    ): String {
        require(userId.isNotBlank()) { "User ID required" }
        require(session.farmId.isNotBlank()) { "Farm ID required" }
        require(session.sessionName.isNotBlank()) { "Session name required" }
        require(crops.isNotEmpty()) { "At least one crop must be planned in the session" }

        // Validate individual crops and sum of allocated area
        var totalAllocatedAcres = 0.0
        crops.forEach { crop ->
            require(crop.cropName.isNotBlank()) { "Crop name is required" }
            require(crop.allocatedArea > 0) { "Crop allocated area must be greater than zero" }
            val unit = AreaUnit.fromString(crop.unit)
            totalAllocatedAcres += unit.toAcres(crop.allocatedArea)
        }

        if (totalAllocatedAcres > maxApplicableAreaInAcres + 0.001) {
            throw IllegalArgumentException(
                "Total allocated crop area (${String.format("%.2f", totalAllocatedAcres)} acres) exceeds available area (${String.format("%.2f", maxApplicableAreaInAcres)} acres)"
            )
        }

        val path = "users/$userId/sessions"
        try {
            val batch = firestore.batch()

            // 1. Session Document
            val sessionDocRef = firestore.collection("users")
                .document(userId)
                .collection("sessions")
                .document()
            val sessionId = sessionDocRef.id

            val sessionPayload = mapOf(
                "ownerId" to userId,
                "farmId" to session.farmId,
                "plotId" to session.plotId,
                "sessionName" to session.sessionName.trim(),
                "season" to session.season,
                "sowingDateMillis" to session.sowingDateMillis,
                "cropMode" to session.cropMode,
                "status" to session.status,
                "intercropRatio" to session.intercropRatio,
                "notes" to session.notes.trim(),
                "isArchived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(sessionDocRef, sessionPayload)

            // 2. Individual SessionCrop Documents
            val cropsCollection = firestore.collection("users")
                .document(userId)
                .collection("sessionCrops")

            crops.forEach { crop ->
                val cropDocRef = cropsCollection.document()
                val harvestDate = if (crop.expectedHarvestDateMillis > 0) {
                    crop.expectedHarvestDateMillis
                } else {
                    crop.sowingDateMillis + (crop.expectedDurationDays.toLong() * 24 * 60 * 60 * 1000)
                }

                val cropPayload = mapOf(
                    "ownerId" to userId,
                    "sessionId" to sessionId,
                    "farmId" to session.farmId,
                    "plotId" to session.plotId,
                    "cropId" to crop.cropId.ifBlank { crop.cropName.lowercase().replace(" ", "_") },
                    "cropName" to crop.cropName.trim(),
                    "variety" to crop.variety.trim(),
                    "allocatedArea" to crop.allocatedArea,
                    "unit" to crop.unit,
                    "sowingDateMillis" to crop.sowingDateMillis,
                    "expectedDurationDays" to crop.expectedDurationDays,
                    "expectedHarvestDateMillis" to harvestDate,
                    "actualHarvestDateMillis" to crop.actualHarvestDateMillis,
                    "status" to crop.status,
                    "notes" to crop.notes.trim(),
                    "isLocked" to crop.isLocked,
                    "isArchived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(cropDocRef, cropPayload)
            }

            withTimeoutOrNull(2500L) { batch.commit().await() }
            return sessionId
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            throw e
        }
    }

    suspend fun updateSessionCrop(userId: String, crop: SessionCrop) {
        require(userId.isNotBlank() && crop.id.isNotBlank()) { "Invalid IDs for crop update" }
        val path = "users/$userId/sessionCrops/${crop.id}"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("sessionCrops")
                .document(crop.id)

            val payload = mapOf(
                "cropId" to crop.cropId.ifBlank { crop.cropName.lowercase().replace(" ", "_") },
                "cropName" to crop.cropName.trim(),
                "variety" to crop.variety.trim(),
                "allocatedArea" to crop.allocatedArea,
                "unit" to crop.unit,
                "sowingDateMillis" to crop.sowingDateMillis,
                "expectedDurationDays" to crop.expectedDurationDays,
                "expectedHarvestDateMillis" to crop.expectedHarvestDateMillis,
                "actualHarvestDateMillis" to crop.actualHarvestDateMillis,
                "status" to crop.status,
                "notes" to crop.notes.trim(),
                "isLocked" to crop.isLocked,
                "isArchived" to crop.isArchived,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { docRef.update(payload).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun updateSession(userId: String, session: FarmSession) {
        require(userId.isNotBlank() && session.id.isNotBlank()) { "Invalid IDs for session update" }
        val path = "users/$userId/sessions/${session.id}"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("sessions")
                .document(session.id)
            val payload = mapOf(
                "sessionName" to session.sessionName.trim(),
                "season" to session.season,
                "plotId" to session.plotId,
                "sowingDateMillis" to session.sowingDateMillis,
                "cropMode" to session.cropMode,
                "status" to session.status,
                "intercropRatio" to session.intercropRatio,
                "notes" to session.notes.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { docRef.update(payload).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun addSessionCrop(userId: String, crop: SessionCrop): String {
        require(userId.isNotBlank() && crop.sessionId.isNotBlank() && crop.farmId.isNotBlank()) {
            "Invalid IDs for adding session crop"
        }
        require(crop.cropName.isNotBlank()) { "Crop name is required" }
        require(crop.allocatedArea > 0) { "Crop allocated area must be greater than zero" }

        val path = "users/$userId/sessionCrops"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("sessionCrops")
                .document()
            val harvestDate = if (crop.expectedHarvestDateMillis > 0) {
                crop.expectedHarvestDateMillis
            } else {
                crop.sowingDateMillis + (crop.expectedDurationDays.toLong() * 86_400_000L)
            }
            val payload = mapOf(
                "ownerId" to userId,
                "sessionId" to crop.sessionId,
                "farmId" to crop.farmId,
                "plotId" to crop.plotId,
                "cropId" to crop.cropId.ifBlank { crop.cropName.lowercase().replace(" ", "_") },
                "cropName" to crop.cropName.trim(),
                "variety" to crop.variety.trim(),
                "allocatedArea" to crop.allocatedArea,
                "unit" to crop.unit,
                "sowingDateMillis" to crop.sowingDateMillis,
                "expectedDurationDays" to crop.expectedDurationDays,
                "expectedHarvestDateMillis" to harvestDate,
                "actualHarvestDateMillis" to crop.actualHarvestDateMillis,
                "status" to crop.status,
                "notes" to crop.notes.trim(),
                "isLocked" to crop.isLocked,
                "isArchived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            withTimeoutOrNull(2500L) { docRef.set(payload).await() }
            return docRef.id
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            throw e
        }
    }

    suspend fun archiveSession(userId: String, sessionId: String) {
        require(userId.isNotBlank() && sessionId.isNotBlank()) { "Invalid IDs" }
        val path = "users/$userId/sessions/$sessionId"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("sessions")
                .document(sessionId)

            docRef.update(
                mapOf(
                    "isArchived" to true,
                    "status" to SessionStatus.ARCHIVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    suspend fun archiveSessionCrop(userId: String, cropId: String) {
        require(userId.isNotBlank() && cropId.isNotBlank()) { "Invalid IDs" }
        val path = "users/$userId/sessionCrops/$cropId"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("sessionCrops")
                .document(cropId)

            val task = docRef.update(
                mapOf(
                    "isArchived" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            withTimeoutOrNull(2500L) { task.await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }

    /**
     * Locks or reopens a specific [SessionCrop].
     * When [locked] is true, marks status = COMPLETED and isLocked = true so no further
     * edits, expenses, irrigation, labour, or harvests can be added to the ended crop.
     * When [locked] is false (Reopen Session), restores status = GROWING and isLocked = false.
     */
    suspend fun setCropSessionLocked(userId: String, cropDocId: String, locked: Boolean) {
        require(userId.isNotBlank() && cropDocId.isNotBlank()) { "Invalid IDs for locking crop session" }
        val path = "users/$userId/sessionCrops/$cropDocId"
        try {
            val docRef = firestore.collection("users")
                .document(userId)
                .collection("sessionCrops")
                .document(cropDocId)

            val payload = mutableMapOf<String, Any>(
                "isLocked" to locked,
                "status" to if (locked) CropStatus.COMPLETED.name else CropStatus.GROWING.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (locked) {
                payload["actualHarvestDateMillis"] = System.currentTimeMillis()
            }
            withTimeoutOrNull(2500L) { docRef.update(payload).await() }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            throw e
        }
    }
}
