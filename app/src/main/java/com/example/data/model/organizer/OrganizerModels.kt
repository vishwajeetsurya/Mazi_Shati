package com.example.data.model.organizer

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class FarmNote(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "General",
    val farmId: String? = null,
    val farmName: String = "",
    val plotId: String? = null,
    val plotName: String? = null,
    val sessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val archived: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object NoteAssociationValidator {
    fun validate(farmId: String?, plotId: String?, sessionId: String?, cropId: String?): String? = when {
        plotId != null && farmId.isNullOrBlank() -> "Select a farm before linking a plot."
        sessionId != null && farmId.isNullOrBlank() -> "Select a farm before linking a crop session."
        cropId != null && sessionId.isNullOrBlank() -> "Select a crop session before linking a crop."
        else -> null
    }
}

@IgnoreExtraProperties
data class FarmActivityReminder(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val dueAtMillis: Long = System.currentTimeMillis(),
    val notifyAtMillis: Long = 0L,
    val windowStartMillis: Long = 0L,
    val windowEndMillis: Long = 0L,
    val sowingDateMillis: Long = 0L,
    val templateId: String? = null,
    val templateName: String? = null,
    val farmId: String? = null,
    val farmName: String? = null,
    val plotId: String? = null,
    val plotName: String? = null,
    val sessionId: String? = null,
    val sessionName: String? = null,
    val cropId: String? = null,
    val cropName: String? = null,
    val notes: String = "",
    val status: String = "PENDING"
)

@IgnoreExtraProperties
data class FarmActivityTemplate(
    val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val details: String = "",
    val windowStartDay: Int = 0,
    val windowEndDay: Int = 0,
    val reminderLeadDays: Int = 0,
    val notificationHour: Int = 9,
    val archived: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object ActivityTemplateValidator {
    fun validate(template: FarmActivityTemplate): String? = when {
        template.title.isBlank() -> "Activity name is required."
        template.windowStartDay < 0 -> "Start day cannot be negative."
        template.windowEndDay < template.windowStartDay -> "The activity window must end on or after it starts."
        template.reminderLeadDays < 0 -> "Reminder lead time cannot be negative."
        template.notificationHour !in 0..23 -> "Notification hour must be between 0 and 23."
        else -> null
    }
}

@IgnoreExtraProperties
data class GiveTakeRecord(
    val id: String = "",
    val ownerUid: String = "",
    val personName: String = "",
    val phoneNumber: String = "",
    val item: String = "",
    val quantity: Double = 1.0,
    val unit: String = "piece",
    val direction: String = "TOOK",
    val transactionAtMillis: Long = System.currentTimeMillis(),
    val expectedReturnAtMillis: Long = 0L,
    val returnedQuantity: Double = 0.0,
    val notes: String = "",
    val status: String = "PENDING"
)
