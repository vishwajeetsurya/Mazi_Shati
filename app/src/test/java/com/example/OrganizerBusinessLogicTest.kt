package com.example

import com.example.data.model.organizer.ActivityTemplateValidator
import com.example.data.model.organizer.DocumentMetadataValidator
import com.example.data.model.organizer.FarmActivityTemplate
import com.example.data.model.organizer.NoteAssociationValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OrganizerBusinessLogicTest {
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
}
