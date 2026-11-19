package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.media.CloudinaryUploadHelper
import com.example.data.model.organizer.DocumentMetadataValidator
import com.example.data.model.organizer.FarmDocument
import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

class FirestoreDocumentRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    fun observe(uid: String, onListenerError: (String?) -> Unit = {}): Flow<List<FarmDocument>> = callbackFlow {
        val registration = firestore.collection("users").document(uid).collection("documents")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    onListenerError(error.localizedMessage ?: "Could not load saved documents.")
                    return@addSnapshotListener
                }
                onListenerError(null)
                trySend(
                    snapshot?.documents.orEmpty().mapNotNull { doc ->
                        doc.toObject(FarmDocument::class.java)?.copy(id = doc.id)
                    }.filterNot { it.archived }.sortedByDescending { it.createdAtMillis }
                )
            }
        awaitClose { registration.remove() }
    }

    suspend fun upload(
        context: Context,
        uid: String,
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
    ): FarmDocument = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver

        // Preserve read grant whenever the document provider supports persistable permissions
        try {
            resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
            // Non-persistable providers (e.g. GetContent / temporary caches) are handled by copying to vault_docs below.
        }

        val name = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
            }
        }.getOrNull()?.ifBlank { null } ?: "document-${System.currentTimeMillis()}"

        val mime = runCatching { resolver.getType(uri) }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: guessMimeFromFileName(name)

        val docRef = firestore.collection("users").document(uid).collection("documents").document()
        val safeFileName = name.replace(Regex("[^A-Za-z0-9._ -]"), "_").take(120).ifBlank { "document" }
        val vaultDir = File(appContext.filesDir, "vault_docs").apply { mkdirs() }
        val localFile = File(vaultDir, "${docRef.id}_$safeFileName")

        // Copy immediately into private app storage so SecurityException: Permission Denial can never occur later
        try {
            resolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Unable to open the selected file." }
                localFile.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        total += read
                        if (total > DocumentMetadataValidator.MAX_FILE_BYTES) {
                            throw IllegalArgumentException("Files must be 15 MB or smaller.")
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
        } catch (e: Exception) {
            runCatching { localFile.delete() }
            throw e
        }

        val actualSize = localFile.length()
        val validationError = DocumentMetadataValidator.validate(name, mime, actualSize)
        if (validationError != null) {
            runCatching { localFile.delete() }
            throw IllegalArgumentException(validationError)
        }

        val storagePath = "users/$uid/documents/${docRef.id}/$safeFileName"
        val uploadResult = CloudinaryUploadHelper.uploadDocumentFile(
            context = appContext,
            localFile = localFile,
            mimeType = mime,
            storagePath = storagePath
        )

        val now = System.currentTimeMillis()
        val model = FarmDocument(
            id = docRef.id,
            ownerUid = uid,
            fileName = name,
            mimeType = mime,
            sizeBytes = actualSize,
            storagePath = if (uploadResult.source == "FIREBASE_STORAGE") storagePath else "",
            localFilePath = localFile.absolutePath,
            downloadUrl = uploadResult.url.takeIf { it.startsWith("http", ignoreCase = true) },
            category = category.trim().ifBlank { "Other" },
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
        docRef.set(model).await()
        model
    }

    suspend fun resolveLocalFileForViewing(context: Context, document: FarmDocument): File = withContext(Dispatchers.IO) {
        val localPath = document.localFilePath
        if (!localPath.isNullOrBlank()) {
            val localFile = File(localPath)
            if (localFile.exists() && localFile.length() > 0L) {
                return@withContext localFile
            }
        }

        val cacheDir = File(context.applicationContext.cacheDir, "documents").apply { mkdirs() }
        val safeName = document.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "document" }
        val target = File(cacheDir, "${document.id}-$safeName")
        if (target.exists() && target.length() > 0L) {
            return@withContext target
        }

        val remoteUrl = document.downloadUrl
        if (!remoteUrl.isNullOrBlank() && remoteUrl.startsWith("http", ignoreCase = true)) {
            val request = Request.Builder().url(remoteUrl).get().build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Could not download document (HTTP ${response.code}).")
                }
                val body = response.body ?: throw IllegalStateException("Empty document response.")
                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            return@withContext target
        }

        if (document.storagePath.isNotBlank()) {
            storage.reference.child(document.storagePath).getFile(target).await()
            return@withContext target
        }

        throw IllegalStateException("Document file is unavailable on this device.")
    }

    suspend fun downloadToBytes(context: Context, document: FarmDocument): ByteArray = withContext(Dispatchers.IO) {
        val file = resolveLocalFileForViewing(context, document)
        require(file.length() in 1..DocumentMetadataValidator.MAX_FILE_BYTES) { "Document size is invalid." }
        file.readBytes()
    }

    suspend fun archive(uid: String, documentId: String) {
        firestore.collection("users").document(uid).collection("documents").document(documentId)
            .update(
                mapOf(
                    "archived" to true,
                    "updatedAtMillis" to System.currentTimeMillis(),
                    "archivedAt" to FieldValue.serverTimestamp()
                )
            ).await()
    }

    suspend fun rename(uid: String, documentId: String, newName: String, newCategory: String, notes: String) {
        require(newName.isNotBlank()) { "Document name is required." }
        firestore.collection("users").document(uid).collection("documents").document(documentId)
            .update(
                mapOf(
                    "fileName" to newName.trim(),
                    "category" to newCategory.trim(),
                    "notes" to notes.trim(),
                    "updatedAtMillis" to System.currentTimeMillis()
                )
            ).await()
    }

    private fun guessMimeFromFileName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "pdf" -> "application/pdf"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "rtf" -> "application/rtf"
            else -> "application/octet-stream"
        }
    }

    companion object {
        fun create(context: Context): FirestoreDocumentRepository {
            return FirestoreDocumentRepository(Firebase.firestore)
        }
    }
}
