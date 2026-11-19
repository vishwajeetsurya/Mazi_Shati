package com.example.data.model.organizer

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class FarmDocument(
    val id: String = "",
    val ownerUid: String = "",
    val fileName: String = "",
    val mimeType: String = "application/octet-stream",
    val sizeBytes: Long = 0L,
    val storagePath: String = "",
    val localFilePath: String? = null,
    val downloadUrl: String? = null,
    val category: String = "Other",
    val farmId: String? = null,
    val farmName: String? = null,
    val plotId: String? = null,
    val plotName: String? = null,
    val sessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val notes: String = "",
    val archived: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

object DocumentMetadataValidator {
    const val MAX_FILE_BYTES: Long = 15L * 1024L * 1024L
    private val allowedMimePrefixes = listOf("image/", "application/pdf", "application/vnd.openxmlformats-officedocument")
    private val allowedOfficeMimeTypes = setOf(
        "application/msword",
        "application/vnd.ms-excel",
        "application/vnd.ms-powerpoint",
        "application/rtf"
    )

    fun validate(fileName: String, mimeType: String, sizeBytes: Long): String? = when {
        fileName.isBlank() -> "Choose a file with a name."
        sizeBytes <= 0L -> "The selected file is empty or could not be read."
        sizeBytes > MAX_FILE_BYTES -> "Files must be 15 MB or smaller."
        allowedMimePrefixes.none { mimeType.startsWith(it, ignoreCase = true) } &&
            allowedOfficeMimeTypes.none { mimeType.equals(it, ignoreCase = true) } -> "Choose a PDF, image, or Office document."
        else -> null
    }
}
