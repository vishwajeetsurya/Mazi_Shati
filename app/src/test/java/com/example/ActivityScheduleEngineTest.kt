package com.example

import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.FarmActivityTemplate
import com.example.domain.organizer.ActivityCalendarEngine
import com.example.domain.organizer.ActivityScheduleEngine
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActivityScheduleEngineTest {
    private val zone = ZoneOffset.UTC
    private val sowing = LocalDate.of(2026, 6, 1).atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun activityWindowAndAlertDatesAreCalculatedFromSowingDate() {
        val template = FarmActivityTemplate(
            id = "template-1",
            title = "First spray",
            windowStartDay = 10,
            windowEndDay = 12,
            reminderLeadDays = 3,
            notificationHour = 9
        )
        val window = ActivityScheduleEngine.calculateWindow(sowing, template, zone)
        assertEquals(LocalDate.of(2026, 6, 11).atTime(9, 0).toInstant(zone).toEpochMilli(), window.startMillis)
        assertEquals(LocalDate.of(2026, 6, 13).atTime(9, 0).toInstant(zone).toEpochMilli(), window.endMillis)
        assertEquals(LocalDate.of(2026, 6, 8).atTime(9, 0).toInstant(zone).toEpochMilli(), window.notifyAtMillis)
    }

    @Test
    fun generatedReminderKeepsCropAssociationsAndCalendarUsesWindow() {
        val template = FarmActivityTemplate(title = "Weeding", windowStartDay = 5, windowEndDay = 8, reminderLeadDays = 2)
        val reminder = ActivityScheduleEngine.buildReminder(
            ownerUid = "user-1",
            template = template,
            cropId = "crop-1",
            cropName = "Soybean",
            farmId = "farm-1",
            farmName = "North farm",
            sessionId = "session-1",
            sessionName = "Kharif",
            plotId = "plot-1",
            plotName = "Plot A",
            sowingDateMillis = sowing,
            zoneId = zone
        )
        assertEquals("crop-1", reminder.cropId)
        assertEquals("farm-1", reminder.farmId)
        assertEquals("plot-1", reminder.plotId)
        assertEquals("session-1", reminder.sessionId)
        assertEquals(1, ActivityCalendarEngine.remindersOnDate(listOf(reminder), LocalDate.of(2026, 6, 8), zone).size)
        assertTrue(ActivityCalendarEngine.remindersOnDate(listOf(reminder), LocalDate.of(2026, 6, 10), zone).isEmpty())
        assertTrue(ActivityCalendarEngine.remindersOnDate(listOf(reminder.copy(status = "CANCELLED")), LocalDate.of(2026, 6, 8), zone).isEmpty())
    }

    @Test
    fun reminderLeadDoesNotScheduleBeforeSowingAndMonthGridHasCompleteWeeks() {
        val template = FarmActivityTemplate(title = "Inspect", windowStartDay = 1, windowEndDay = 1, reminderLeadDays = 10)
        val window = ActivityScheduleEngine.calculateWindow(sowing, template, zone)
        assertEquals(LocalDate.of(2026, 6, 1).atTime(9, 0).toInstant(zone).toEpochMilli(), window.notifyAtMillis)
        val cells = ActivityCalendarEngine.monthGrid(YearMonth.of(2026, 6))
        assertEquals(35, cells.size)
        assertEquals(LocalDate.of(2026, 6, 1), cells.first())
        assertFalse(cells.filterNotNull().any { it.monthValue != 6 })
    }

    @Test
    fun postponementMovesDueWindowAndNotificationTogether() {
        val template = FarmActivityTemplate(title = "Inspect", windowStartDay = 5, windowEndDay = 8, reminderLeadDays = 2)
        val reminder = ActivityScheduleEngine.buildReminder(
            ownerUid = "user-1", template = template, cropId = "crop-1", cropName = "Soybean",
            farmId = "farm-1", farmName = "Farm", sessionId = "session-1", sessionName = "Kharif",
            plotId = null, plotName = null, sowingDateMillis = sowing, zoneId = zone
        )
        val postponed = ActivityScheduleEngine.postpone(reminder, days = 2, zoneId = zone)
        assertEquals(LocalDate.of(2026, 6, 8).atTime(9, 0).toInstant(zone).toEpochMilli(), postponed.dueAtMillis)
        assertEquals(reminder.windowStartMillis + 2L * 86_400_000L, postponed.windowStartMillis)
        assertEquals(reminder.windowEndMillis + 2L * 86_400_000L, postponed.windowEndMillis)
        assertEquals(reminder.notifyAtMillis + 2L * 86_400_000L, postponed.notifyAtMillis)
    }
}
