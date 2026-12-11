package com.kanjiforge.app.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class StudyReminderSchedulerTest {

    private val utc: ZoneId = ZoneId.of("UTC")

    @Test
    fun nextTrigger_usesSameDayWhenTargetTimeIsInFuture() {
        val now = ZonedDateTime.of(2026, 12, 11, 14, 30, 0, 0, utc).toInstant().toEpochMilli()
        val trigger = StudyReminderScheduler.nextReminderTriggerMillis(now, hour = 20, minute = 0, zone = utc)
        val expected = ZonedDateTime.of(2026, 12, 11, 20, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(expected, trigger)
    }

    @Test
    fun nextTrigger_rollsToTomorrowWhenTargetTimeHasPassedOrMatchesNow() {
        val after = ZonedDateTime.of(2026, 12, 11, 21, 15, 0, 0, utc).toInstant().toEpochMilli()
        val triggerAfter = StudyReminderScheduler.nextReminderTriggerMillis(after, hour = 20, minute = 0, zone = utc)
        val expectedTomorrow = ZonedDateTime.of(2026, 12, 12, 20, 0, 0, 0, utc).toInstant().toEpochMilli()
        assertEquals(expectedTomorrow, triggerAfter)

        val exact = ZonedDateTime.of(2026, 12, 11, 20, 0, 0, 0, utc).toInstant().toEpochMilli()
        val triggerExact = StudyReminderScheduler.nextReminderTriggerMillis(exact, hour = 20, minute = 0, zone = utc)
        assertEquals(expectedTomorrow, triggerExact)
        assertEquals(20, Instant.ofEpochMilli(triggerExact).atZone(utc).hour)
    }
}
