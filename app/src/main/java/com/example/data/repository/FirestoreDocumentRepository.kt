package com.example.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.organizer.DocumentMetadataValidator
import com.example.data.model.organizer.FarmDocument
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.File

class FirestoreDocumentRepository(
    private val db: FirebaseFirestore,
    private val storage: FirebaseStorage
) {
    fun observe(uid: String, onListenerError: (String?) -> Unit = {}): Flow<List<FarmDocument>> = callbackFlow {
        val registration = db.collection("users").document(uid).collection("documents")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onListenerError(error.localizedMessage ?: "Could not load saved documents.")
                    return@addSnapshotListener
                }
                onListenerError(null)
                trySend(snapshot?.documents.orEmpty().mapNotNull { doc ->
                    doc.toObject(FarmDocument::class.java)?.copy(id = doc.id)
                }.filterNot { it.archived }.sortedByDescending { it.createdAtMillis })
            }
        awaitClose { registration.remove() }
    }

    suspend fun upload(
        uid: String,
        resolver: ContentResolver,
        uri: Uri,
        category: String,
        farmId: String? = null,
        farmName: String? = null,
        plotId: String? = null,
        plotName: String? = null,
        sessionId: String? = null,
        sessionName: String? = null,
        cropId: String? = null,
        cropName: String? = null,
        notes: String = ""
    ): FarmDocument {
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
        }?.ifBlank { null } ?: "document-${System.currentTimeMillis()}"
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val size = resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst() && index >= 0 && !cursor.isNull(index)) cursor.getLong(index) else -1L
        }?.takeIf { it > 0L } ?: (resolver.openFileDescriptor(uri, "r")?.use { it.statSize } ?: -1L)
        require(DocumentMetadataValidator.validate(name, mime, size) == null) {
            DocumentMetadataValidator.validate(name, mime, size) ?: "Invalid document."
        }

        val docRef = db.collection("users").document(uid).collection("documents").document()
        val safeFileName = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(120).ifBlank { "document" }
        val path = "users/$uid/documents/${docRef.id}/$safeFileName"
        val storageRef = storage.reference.child(path)
        resolver.openInputStream(uri).use { stream ->
            requireNotNull(stream) { "Unable to open the selected file." }
            val storageMetadata = StorageMetadata.Builder().setContentType(mime).build()
            storageRef.putStream(stream, storageMetadata).await()
        }
        val now = System.currentTimeMillis()
        val model = FarmDocument(
            id = docRef.id,
            ownerUid = uid,
            fileName = name,
            mimeType = mime,
            sizeBytes = size,
            storagePath = path,
            category = category,
            farmId = farmId,
            farmName = farmName,
            plotId = plotId,
            plotName = plotName,
            sessionId = sessionId,
            sessionName = sessionName,
            cropId = cropId,
            cropName = cropName,
            notes = notes,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        try {
            docRef.set(model).await()
        } catch (error: Exception) {
            runCatching { storageRef.delete().await() }
            throw error
        }
        return model
    }

    suspend fun downloadToFile(document: FarmDocument, output: File): File {
        storage.reference.child(document.storagePath).getFile(output).await()
        return output
    }

    suspend fun downloadToBytes(document: FarmDocument): ByteArray {
        require(document.sizeBytes in 1..DocumentMetadataValidator.MAX_FILE_BYTES) { "Document size is invalid." }
        return storage.reference.child(document.storagePath).getBytes(DocumentMetadataValidator.MAX_FILE_BYTES).await()
    }

    suspend fun archive(uid: String, documentId: String) {
        db.collection("users").document(uid).collection("documents").document(documentId)
            .update(mapOf("archived" to true, "updatedAtMillis" to System.currentTimeMillis(), "archivedAt" to FieldValue.serverTimestamp())).await()
    }

    suspend fun rename(uid: String, documentId: String, newName: String, newCategory: String, notes: String) {
        require(newName.isNotBlank()) { "Document name is required." }
        db.collection("users").document(uid).collection("documents").document(documentId)
            .update(mapOf("fileName" to newName.trim(), "category" to newCategory.trim(), "notes" to notes.trim(), "updatedAtMillis" to System.currentTimeMillis())).await()
    }
}
