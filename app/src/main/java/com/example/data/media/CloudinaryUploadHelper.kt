package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.R
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Handles optional Invoice / Bill image upload:
 * 1. Primary: Unsigned Cloudinary upload (`https://api.cloudinary.com/v1_1/{cloud_name}/image/upload`)
 *    configured via `cloudinary_cloud_name` and `cloudinary_upload_preset` in `strings.xml`.
 * 2. Fallback 1: Firebase Storage (`users/{uid}/invoices/{uuid}.jpg`) when Cloudinary is unconfigured or unreachable.
 * 3. Fallback 2: Persistent local file URI inside app filesDir so saving an Expense/Inventory record never fails offline.
 */
object CloudinaryUploadHelper {

    private const val TAG = "CloudinaryUploadHelper"
    private const val MAX_BYTES = 5 * 1024 * 1024 // 5 MB limit

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    data class UploadResult(
        val url: String,
        val source: String // "CLOUDINARY", "FIREBASE_STORAGE", or "LOCAL"
    )

    suspend fun uploadInvoiceImage(
        context: Context,
        ownerUid: String,
        imageUri: Uri
    ): Result<UploadResult> = withContext(Dispatchers.IO) {
        try {
            val imageBytes = readAndCompressImage(context, imageUri)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            // 1. Try Cloudinary unsigned upload if configured in strings.xml
            val cloudName = runCatching { context.getString(R.string.cloudinary_cloud_name).trim() }.getOrDefault("")
            val uploadPreset = runCatching { context.getString(R.string.cloudinary_upload_preset).trim() }.getOrDefault("")

            if (cloudName.isNotBlank() && uploadPreset.isNotBlank()) {
                val cloudinaryUrl = uploadToCloudinary(cloudName, uploadPreset, imageBytes)
                if (!cloudinaryUrl.isNullOrBlank()) {
                    return@withContext Result.success(UploadResult(cloudinaryUrl, "CLOUDINARY"))
                }
            }

            // 2. Fallback to Firebase Storage (short timeout so UI stays responsive if offline)
            val firebaseUrl = uploadToFirebaseStorage(ownerUid, imageBytes)
            if (!firebaseUrl.isNullOrBlank()) {
                return@withContext Result.success(UploadResult(firebaseUrl, "FIREBASE_STORAGE"))
            }

            // 3. Final fallback: persist compressed image inside app-private filesDir
            val localFileUri = persistLocally(context, imageBytes)
            Result.success(UploadResult(localFileUri, "LOCAL"))
        } catch (e: Exception) {
            Log.e(TAG, "Invoice upload failed, falling back to original URI", e)
            Result.success(UploadResult(imageUri.toString(), "LOCAL"))
        }
    }

    private fun readAndCompressImage(context: Context, uri: Uri): ByteArray? {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (rawBytes.size <= MAX_BYTES) {
            return rawBytes
        }

        // Downscale & compress JPEG to fit cleanly under 5MB
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > 1600 || boundsOpts.outHeight / sampleSize > 1600) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts) ?: return rawBytes
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    private fun uploadToCloudinary(
        cloudName: String,
        uploadPreset: String,
        imageBytes: ByteArray
    ): String? {
        return try {
            val fileName = "invoice_${System.currentTimeMillis()}.jpg"
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", uploadPreset)
                .addFormDataPart("folder", "smart_krushi_invoices")
                .addFormDataPart(
                    "file",
                    fileName,
                    imageBytes.toRequestBody("image/jpeg".toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
                .post(requestBody)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.w(TAG, "Cloudinary upload HTTP ${response.code}: $bodyStr")
                    return null
                }
                val json = JSONObject(bodyStr)
                json.optString("secure_url").takeIf { it.isNotBlank() }
                    ?: json.optString("url").takeIf { it.isNotBlank() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cloudinary upload exception: ${e.message}")
            null
        }
    }

    private suspend fun uploadToFirebaseStorage(
        ownerUid: String,
        imageBytes: ByteArray
    ): String? {
        if (ownerUid.isBlank()) return null
        return try {
            withTimeoutOrNull(6000L) {
                val safeUid = ownerUid.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                val ref = FirebaseStorage.getInstance().reference
                    .child("users/$safeUid/invoices/${UUID.randomUUID()}.jpg")
                ref.putBytes(imageBytes).await()
                ref.downloadUrl.await().toString()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firebase Storage fallback skipped: ${e.message}")
            null
        }
    }

    private fun persistLocally(context: Context, imageBytes: ByteArray): String {
        val dir = File(context.filesDir, "invoices").apply { mkdirs() }
        val file = File(dir, "invoice_${UUID.randomUUID()}.jpg")
        file.writeBytes(imageBytes)
        return Uri.fromFile(file).toString()
    }

    /**
     * Uploads a local vault document (PDF, image, or Office file) using:
     * 1. Unsigned Cloudinary `/auto/upload` (if `cloudinary_cloud_name` & `cloudinary_upload_preset` are configured)
     * 2. Firebase Storage (`storagePath`) with a short timeout
     * 3. Local app-private file fallback so saving to the Field Documents Vault never fails.
     */
    suspend fun uploadDocumentFile(
        context: Context,
        localFile: File,
        mimeType: String,
        storagePath: String
    ): UploadResult = withContext(Dispatchers.IO) {
        val cloudName = runCatching { context.getString(R.string.cloudinary_cloud_name).trim() }.getOrDefault("")
        val uploadPreset = runCatching { context.getString(R.string.cloudinary_upload_preset).trim() }.getOrDefault("")

        if (cloudName.isNotBlank() && uploadPreset.isNotBlank()) {
            val cloudinaryUrl = uploadFileToCloudinaryAuto(cloudName, uploadPreset, localFile, mimeType)
            if (!cloudinaryUrl.isNullOrBlank()) {
                return@withContext UploadResult(cloudinaryUrl, "CLOUDINARY")
            }
        }

        val firebaseUrl = try {
            withTimeoutOrNull(8000L) {
                val ref = FirebaseStorage.getInstance().reference.child(storagePath)
                val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                    .setContentType(mimeType)
                    .build()
                localFile.inputStream().use { stream ->
                    ref.putStream(stream, metadata).await()
                }
                ref.downloadUrl.await().toString()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Firebase Storage document upload skipped, keeping local copy: ${e.message}")
            null
        }
        if (!firebaseUrl.isNullOrBlank()) {
            return@withContext UploadResult(firebaseUrl, "FIREBASE_STORAGE")
        }

        UploadResult(localFile.absolutePath, "LOCAL")
    }

    private fun uploadFileToCloudinaryAuto(
        cloudName: String,
        uploadPreset: String,
        localFile: File,
        mimeType: String
    ): String? {
        return try {
            val bytes = localFile.readBytes()
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("upload_preset", uploadPreset)
                .addFormDataPart("folder", "smart_krushi_documents")
                .addFormDataPart(
                    "file",
                    localFile.name,
                    bytes.toRequestBody(mimeType.toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.cloudinary.com/v1_1/$cloudName/auto/upload")
                .post(requestBody)
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.w(TAG, "Cloudinary document upload HTTP ${response.code}: $bodyStr")
                    return null
                }
                val json = JSONObject(bodyStr)
                json.optString("secure_url").takeIf { it.isNotBlank() }
                    ?: json.optString("url").takeIf { it.isNotBlank() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cloudinary document upload exception: ${e.message}")
            null
        }
    }
}
