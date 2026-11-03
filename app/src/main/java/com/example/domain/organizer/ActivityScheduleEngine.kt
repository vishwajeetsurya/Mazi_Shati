package com.example.domain.organizer

import com.example.data.model.organizer.FarmActivityReminder
import com.example.data.model.organizer.FarmActivityTemplate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

data class ActivityScheduleWindow(
    val startMillis: Long,
    val endMillis: Long,
    val notifyAtMillis: Long
)

object ActivityScheduleEngine {
    fun moveDueDate(
        reminder: FarmActivityReminder,
        newDueAtMillis: Long
    ): FarmActivityReminder {
        require(newDueAtMillis > 0L) { "Activity due date is required." }
        val delta = newDueAtMillis - reminder.dueAtMillis
        return reminder.copy(
            dueAtMillis = newDueAtMillis,
            notifyAtMillis = (reminder.notifyAtMillis.takeIf { it > 0L } ?: reminder.dueAtMillis) + delta,
            windowStartMillis = reminder.windowStartMillis.takeIf { it > 0L }?.plus(delta) ?: 0L,
            windowEndMillis = reminder.windowEndMillis.takeIf { it > 0L }?.plus(delta) ?: 0L
        )
    }

    fun postpone(
        reminder: FarmActivityReminder,
        days: Long = 1L,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FarmActivityReminder {
        require(days > 0L) { "Postponement must be at least one day." }
        val newDue = Instant.ofEpochMilli(reminder.dueAtMillis).atZone(zoneId).plusDays(days).toInstant().toEpochMilli()
        return moveDueDate(reminder, newDue)
    }

    fun calculateWindow(
        sowingDateMillis: Long,
        template: FarmActivityTemplate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ActivityScheduleWindow {
        require(sowingDateMillis > 0L) { "Sowing date is required." }
        require(template.windowStartDay >= 0) { "Activity start day cannot be negative." }
        require(template.windowEndDay >= template.windowStartDay) { "Activity window end must not precede its start." }
        require(template.reminderLeadDays >= 0) { "Reminder lead time cannot be negative." }
        require(template.notificationHour in 0..23) { "Notification hour must be between 0 and 23." }
        val sowingDate = Instant.ofEpochMilli(sowingDateMillis).atZone(zoneId).toLocalDate()
        val startDate = sowingDate.plusDays(template.windowStartDay.toLong())
        val endDate = sowingDate.plusDays(template.windowEndDay.toLong())
        val notifyDate = startDate.minusDays(template.reminderLeadDays.toLong()).coerceAtLeast(sowingDate)
        fun atHour(date: LocalDate) = date.atTime(LocalTime.of(template.notificationHour, 0)).atZone(zoneId).toInstant().toEpochMilli()
        return ActivityScheduleWindow(atHour(startDate), atHour(endDate), atHour(notifyDate))
    }

    fun buildReminder(
        ownerUid: String,
        template: FarmActivityTemplate,
        cropId: String,
        cropName: String,
        farmId: String,
        farmName: String,
        sessionId: String,
        sessionName: String,
        plotId: String?,
        plotName: String?,
        sowingDateMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FarmActivityReminder {
        val window = calculateWindow(sowingDateMillis, template, zoneId)
        val summary = listOf(template.details, "$cropName · $farmName").filter(String::isNotBlank).joinToString("\n")
        return FarmActivityReminder(
            ownerUid = ownerUid,
            title = template.title,
            dueAtMillis = window.startMillis,
            notifyAtMillis = window.notifyAtMillis,
            windowStartMillis = window.startMillis,
            windowEndMillis = window.endMillis,
            sowingDateMillis = sowingDateMillis,
            templateId = template.id,
            templateName = template.title,
            farmId = farmId,
            farmName = farmName,
            plotId = plotId,
            plotName = plotName,
            sessionId = sessionId,
            sessionName = sessionName,
            cropId = cropId,
            cropName = cropName,
            notes = summary
        )
    }
}

object ActivityCalendarEngine {
    fun remindersOnDate(reminders: List<FarmActivityReminder>, date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): List<FarmActivityReminder> =
        reminders.filter { reminder ->
            if (reminder.status == "CANCELLED") return@filter false
            val start = if (reminder.windowStartMillis > 0L) reminder.windowStartMillis else reminder.dueAtMillis
            val end = if (reminder.windowEndMillis > 0L) reminder.windowEndMillis else reminder.dueAtMillis
            val first = Instant.ofEpochMilli(start).atZone(zoneId).toLocalDate()
            val last = Instant.ofEpochMilli(end).atZone(zoneId).toLocalDate()
            date >= first && date <= last
        }.sortedBy { it.dueAtMillis }

    fun monthGrid(month: YearMonth, weekStartsOnMonday: Boolean = true): List<LocalDate?> {
        val firstDay = month.atDay(1)
        val offset = if (weekStartsOnMonday) firstDay.dayOfWeek.value - 1 else firstDay.dayOfWeek.value % 7
        val cells = (MutableList<LocalDate?>(offset) { null } + (1..month.lengthOfMonth()).map(month::atDay)).toMutableList()
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }
}
