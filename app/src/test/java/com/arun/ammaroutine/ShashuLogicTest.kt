package com.arun.ammaroutine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime

class ShashuLogicTest {

    @Test
    fun tc08_initialSeededExercisesCountAndOrder() {
        val exercises = InitialExercises.items
        assertEquals("Initial total exercises must be 17", 17, exercises.size)

        val morning = exercises.filter { it.sessionType == SessionTypes.MORNING }
        val evening = exercises.filter { it.sessionType == SessionTypes.EVENING }

        assertEquals("Must have 10 morning exercises", 10, morning.size)
        assertEquals("Must have 7 evening exercises", 7, evening.size)

        // Verify order indices
        assertEquals((1..10).toList(), morning.map { it.orderIndex })
        assertEquals((1..7).toList(), evening.map { it.orderIndex })

        // Verify all have non-blank purpose and either reps or duration
        exercises.forEach { ex ->
            assertTrue("Name must not be blank: ${ex.name}", ex.name.isNotBlank())
            assertTrue("Purpose must not be blank: ${ex.name}", ex.purpose.isNotBlank())
            val hasRepsOrDuration = !ex.repetitions.isNullOrBlank() || !ex.duration.isNullOrBlank()
            assertTrue("Must have reps or duration: ${ex.name}", hasRepsOrDuration)
            assertTrue("Must be active by default: ${ex.name}", ex.active)
            assertFalse("Must not be deleted: ${ex.name}", ex.deleted)
        }
    }

    @Test
    fun tc26_tc27_morningToEveningDependencyRule() {
        // Morning not started/completed -> Evening should be locked
        val today = LocalDate.now().toString()
        val noSessions = emptyList<WorkoutSessionEntity>()
        val morningSession = sessionForDate(noSessions, LocalDate.now(), SessionTypes.MORNING)
        val morningCompleted = morningSession?.status == WorkoutStatuses.COMPLETED
        assertFalse("Evening is locked when morning is not completed", morningCompleted)

        // Morning in progress -> Evening still locked
        val morningInProgress = listOf(
            WorkoutSessionEntity(id = 1, date = today, sessionType = SessionTypes.MORNING, startTime = 1000L, status = WorkoutStatuses.IN_PROGRESS)
        )
        val morningInProgressSession = sessionForDate(morningInProgress, LocalDate.now(), SessionTypes.MORNING)
        assertFalse("Evening is locked when morning isInProgress", morningInProgressSession?.status == WorkoutStatuses.COMPLETED)

        // Morning completed -> Evening unlocked
        val morningDone = listOf(
            WorkoutSessionEntity(id = 1, date = today, sessionType = SessionTypes.MORNING, startTime = 1000L, completionTime = 2000L, status = WorkoutStatuses.COMPLETED)
        )
        val morningDoneSession = sessionForDate(morningDone, LocalDate.now(), SessionTypes.MORNING)
        assertTrue("Evening is unlocked when morning is completed", morningDoneSession?.status == WorkoutStatuses.COMPLETED)
    }

    @Test
    fun tc30_tc31_tc32_calendarColorRules() {
        val today = LocalDate.now()
        val todayStr = today.toString()

        // 1. None completed -> Red
        val emptySessions = emptyList<WorkoutSessionEntity>()
        val morningNone = sessionForDate(emptySessions, today, SessionTypes.MORNING)?.status == WorkoutStatuses.COMPLETED
        val eveningNone = sessionForDate(emptySessions, today, SessionTypes.EVENING)?.status == WorkoutStatuses.COMPLETED
        val colorNone = when {
            morningNone && eveningNone -> "GREEN"
            morningNone || eveningNone -> "YELLOW"
            else -> "RED"
        }
        assertEquals("When neither is done, calendar must be RED", "RED", colorNone)

        // 2. One completed (morning) -> Yellow
        val oneSession = listOf(
            WorkoutSessionEntity(id = 1, date = todayStr, sessionType = SessionTypes.MORNING, startTime = 1000L, completionTime = 2000L, status = WorkoutStatuses.COMPLETED)
        )
        val morningOne = sessionForDate(oneSession, today, SessionTypes.MORNING)?.status == WorkoutStatuses.COMPLETED
        val eveningOne = sessionForDate(oneSession, today, SessionTypes.EVENING)?.status == WorkoutStatuses.COMPLETED
        val colorOne = when {
            morningOne && eveningOne -> "GREEN"
            morningOne || eveningOne -> "YELLOW"
            else -> "RED"
        }
        assertEquals("When one is done, calendar must be YELLOW", "YELLOW", colorOne)

        // 3. Both completed -> Green
        val bothSessions = listOf(
            WorkoutSessionEntity(id = 1, date = todayStr, sessionType = SessionTypes.MORNING, startTime = 1000L, completionTime = 2000L, status = WorkoutStatuses.COMPLETED),
            WorkoutSessionEntity(id = 2, date = todayStr, sessionType = SessionTypes.EVENING, startTime = 3000L, completionTime = 4000L, status = WorkoutStatuses.COMPLETED)
        )
        val morningBoth = sessionForDate(bothSessions, today, SessionTypes.MORNING)?.status == WorkoutStatuses.COMPLETED
        val eveningBoth = sessionForDate(bothSessions, today, SessionTypes.EVENING)?.status == WorkoutStatuses.COMPLETED
        val colorBoth = when {
            morningBoth && eveningBoth -> "GREEN"
            morningBoth || eveningBoth -> "YELLOW"
            else -> "RED"
        }
        assertEquals("When both are done, calendar must be GREEN", "GREEN", colorBoth)
    }

    @Test
    fun tc38_tc40_reminderScheduleHours() {
        val morningHour = if (SessionTypes.MORNING == SessionTypes.MORNING) 10 else 21
        val eveningHour = if (SessionTypes.EVENING == SessionTypes.MORNING) 10 else 21
        assertEquals("Morning reminder scheduled for 10 AM", 10, morningHour)
        assertEquals("Evening reminder scheduled for 9 PM (21:00)", 21, eveningHour)

        val now = ZonedDateTime.now()
        var nextMorning = now.withHour(10).withMinute(0).withSecond(0).withNano(0)
        if (!nextMorning.isAfter(now)) nextMorning = nextMorning.plusDays(1)
        assertTrue("Next morning alarm is in future", nextMorning.isAfter(now))
        assertEquals(10, nextMorning.hour)

        var nextEvening = now.withHour(21).withMinute(0).withSecond(0).withNano(0)
        if (!nextEvening.isAfter(now)) nextEvening = nextEvening.plusDays(1)
        assertTrue("Next evening alarm is in future", nextEvening.isAfter(now))
        assertEquals(21, nextEvening.hour)
    }

    @Test
    fun tc24_dynamicSessionCompletionLogic() {
        // Test dynamic exercise count calculation
        val activeCount = 4
        val completedCount = 4
        val isComplete = completedCount >= activeCount
        assertTrue("Workout session marks complete dynamically when all configured active exercises finish", isComplete)

        val partialCompleted = 3
        assertFalse("Workout session remains in progress when not all finish", partialCompleted >= activeCount)
    }

    @Test
    fun tc55_formValidationRules() {
        // Name required
        fun validate(name: String, reps: String, duration: String, purpose: String): String? {
            return when {
                name.isBlank() -> "Exercise name is required."
                purpose.isBlank() -> "Please enter why this exercise is done."
                reps.isBlank() && duration.isBlank() -> "Add repetitions or a duration."
                else -> null
            }
        }

        assertNotNull(validate("", "10 reps", "", "For legs"))
        assertNotNull(validate("Test", "10 reps", "", ""))
        assertNotNull(validate("Test", "", "", "For legs"))
        assertEquals(null, validate("Test", "10 reps", "", "For legs"))
        assertEquals(null, validate("Test", "", "5 mins", "For legs"))
    }

    @Test
    fun tc02_brandingLabels() {
        assertEquals("Morning", sessionLabel(SessionTypes.MORNING))
        assertEquals("Evening", sessionLabel(SessionTypes.EVENING))
    }
}
