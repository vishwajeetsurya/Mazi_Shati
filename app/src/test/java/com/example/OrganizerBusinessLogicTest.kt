package com.example

import com.example.data.model.organizer.ActivityTemplateValidator
import com.example.data.model.organizer.DocumentMetadataValidator
import com.example.data.model.organizer.FarmActivityTemplate
import com.example.data.model.organizer.FarmDocument
import com.example.data.model.organizer.NoteAssociationValidator
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.getAppStrings
import com.example.ui.inventory.InventoryUiState
import com.example.ui.inventory.InventoryViewModel
import com.example.ui.labour.LabourUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizerBusinessLogicTest {
    private val devanagariRegex = Regex("[\\u0900-\\u097F]")

    @Test
    fun documentMetadataValidationAcceptsSupportedFilesAndRejectsUnsafeMetadata() {
        assertNull(DocumentMetadataValidator.validate("soil-report.pdf", "application/pdf", 1024L))
        assertNull(DocumentMetadataValidator.validate("farm-photo.jpg", "image/jpeg", 1024L))
        assertNull(DocumentMetadataValidator.validate("agreement.doc", "application/msword", 1024L))
        assertEquals("The selected file is empty or could not be read.", DocumentMetadataValidator.validate("empty.pdf", "application/pdf", 0L))
        assertEquals("Files must be 15 MB or smaller.", DocumentMetadataValidator.validate("large.pdf", "application/pdf", DocumentMetadataValidator.MAX_FILE_BYTES + 1))
        assertEquals("Choose a PDF, image, or Office document.", DocumentMetadataValidator.validate("payload.exe", "application/x-msdownload", 1024L))
    }

    @Test
    fun noteAssociationRequiresParentEntitiesAndAllowsAnyValidScope() {
        assertEquals("Select a farm before linking a plot.", NoteAssociationValidator.validate(null, "plot-1", null, null))
        assertEquals("Select a farm before linking a crop session.", NoteAssociationValidator.validate(null, null, "session-1", null))
        assertEquals("Select a crop session before linking a crop.", NoteAssociationValidator.validate("farm-1", null, null, "crop-1"))
        assertNull(NoteAssociationValidator.validate("farm-1", "plot-1", "session-1", "crop-1"))
        assertNull(NoteAssociationValidator.validate(null, null, null, null))
    }

    @Test
    fun activityTemplateValidatorRejectsInvalidWindowAndReminderTime() {
        assertNull(ActivityTemplateValidator.validate(FarmActivityTemplate(title = "Spray", windowStartDay = 5, windowEndDay = 7, reminderLeadDays = 2, notificationHour = 8)))
        assertEquals("The activity window must end on or after it starts.", ActivityTemplateValidator.validate(FarmActivityTemplate(title = "Spray", windowStartDay = 8, windowEndDay = 7)))
        assertEquals("Reminder lead time cannot be negative.", ActivityTemplateValidator.validate(FarmActivityTemplate(title = "Spray", reminderLeadDays = -1)))
        assertEquals("Notification hour must be between 0 and 23.", ActivityTemplateValidator.validate(FarmActivityTemplate(title = "Spray", notificationHour = 24)))
    }

    @Test
    fun englishStringsAndDefaultsContainNoDevanagariLeaks() {
        val englishStrings = getAppStrings(AppLanguage.ENGLISH)
        val allowedNativeLanguageToggleFields = setOf("switchLanguageText")
        val leakyFields = EnglishStrings::class.java.declaredFields
            .filter { it.type == String::class.java && it.name !in allowedNativeLanguageToggleFields }
            .mapNotNull { field ->
                field.isAccessible = true
                val value = field.get(englishStrings) as? String ?: return@mapNotNull null
                if (devanagariRegex.containsMatchIn(value)) "${field.name}=$value" else null
            }
        assertTrue("Unexpected Devanagari characters in EnglishStrings: $leakyFields", leakyFields.isEmpty())

        assertTrue(InventoryViewModel.quickPurchaseSuggestionsEnglish.none { devanagariRegex.containsMatchIn(it) })
        assertEquals(AppLanguage.ENGLISH, LabourUiState().language)
        assertEquals(AppLanguage.ENGLISH, InventoryUiState().language)
        assertFalse(devanagariRegex.containsMatchIn(InventoryUiState().purchaseForm.unit))
        assertFalse(devanagariRegex.containsMatchIn(InventoryUiState().usageForm.purpose))
    }

    @Test
    fun farmDocumentPreservesLocalFilePathAndDownloadUrl() {
        val doc = FarmDocument(
            id = "doc-1",
            ownerUid = "owner-1",
            fileName = "satbara.pdf",
            mimeType = "application/pdf",
            sizeBytes = 2048L,
            storagePath = "users/owner-1/documents/doc-1/satbara.pdf",
            localFilePath = "/data/user/0/app/files/vault_docs/doc-1_satbara.pdf",
            downloadUrl = "https://res.cloudinary.com/demo/raw/upload/satbara.pdf",
            category = "Land Record"
        )
        assertEquals("/data/user/0/app/files/vault_docs/doc-1_satbara.pdf", doc.localFilePath)
        assertEquals("https://res.cloudinary.com/demo/raw/upload/satbara.pdf", doc.downloadUrl)
    }
}

