package com.mohan.coachcalendar

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

object Prefs {
    private const val NAME = "coach_calendar"

    fun ringFood(ctx: Context): Boolean =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean("ring_food", true)

    fun ringExercise(ctx: Context): Boolean =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean("ring_exercise", true)

    fun setRingFood(ctx: Context, value: Boolean) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean("ring_food", value).apply()
    }

    fun setRingExercise(ctx: Context, value: Boolean) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit().putBoolean("ring_exercise", value).apply()
    }

    fun categoryEnabled(ctx: Context, category: Category): Boolean = when (category) {
        Category.FOOD -> ringFood(ctx)
        Category.EXERCISE -> ringExercise(ctx)
        Category.LIFE -> false
    }

    private fun dayKey(date: Calendar, eventId: String): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return "done_${fmt.format(date.time)}_$eventId"
    }

    fun isDone(ctx: Context, date: Calendar, eventId: String): Boolean =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).getBoolean(dayKey(date, eventId), false)

    fun setDone(ctx: Context, date: Calendar, eventId: String, done: Boolean) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(dayKey(date, eventId), done).apply()
    }

    // ---- Routine start date (alarms stay silent before this day) ----

    private const val KEY_START_DATE = "start_date"
    private const val DEFAULT_START_DATE = "2027-01-01"

    /** Routine start date at midnight local time. Default 1 January 2027. */
    fun startDate(ctx: Context): Calendar {
        val stored = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getString(KEY_START_DATE, DEFAULT_START_DATE) ?: DEFAULT_START_DATE
        val parts = stored.split("-").mapNotNull { it.toIntOrNull() }
        val cal = Calendar.getInstance()
        cal.clear()
        if (parts.size == 3) {
            cal.set(parts[0], parts[1] - 1, parts[2])
        } else {
            cal.set(2027, Calendar.JANUARY, 1)
        }
        return cal
    }

    fun setStartDate(ctx: Context, year: Int, month: Int, dayOfMonth: Int) {
        val value = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_START_DATE, value).apply()
    }

    /** Whole days from [from] to [to] by calendar date (time of day ignored). */
    fun daysBetween(from: Calendar, to: Calendar): Int {
        fun utcMidnight(cal: Calendar): Long {
            val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            utc.clear()
            utc.set(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
            return utc.timeInMillis
        }
        return ((utcMidnight(to) - utcMidnight(from)) / 86_400_000L).toInt()
    }

    /** Days from today until the start date. 0 = starts today, negative = already started. */
    fun daysUntilStart(ctx: Context): Int =
        daysBetween(Calendar.getInstance(), startDate(ctx))

    /**
     * Routine day number for [date]: 1 on the start date, 30 on the last day
     * of the 30-day routine, 0 or less before the start date.
     */
    fun routineDayNumber(ctx: Context, date: Calendar): Int =
        daysBetween(startDate(ctx), date) + 1

    // ---- Edited event start times (per event id, applies every day) ----

    private fun timeKey(eventId: String): String = "time_$eventId"

    /** Edited start time as minutes since midnight, or null if coach default. */
    fun editedStartMinutes(ctx: Context, eventId: String): Int? {
        val value = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getInt(timeKey(eventId), -1)
        return if (value in 0..1439) value else null
    }

    fun setEditedStart(ctx: Context, eventId: String, hour: Int, minute: Int) {
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
            .putInt(timeKey(eventId), hour * 60 + minute).apply()
    }

    fun editedTimeCount(ctx: Context): Int =
        ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE).all.keys
            .count { it.startsWith("time_") }

    fun clearAllEditedTimes(ctx: Context) {
        val prefs = ctx.getSharedPreferences(NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith("time_")) editor.remove(key)
        }
        editor.apply()
    }

    /**
     * Apply Mohan's edited start times to a day's events. Duration stays the
     * same (end = new start + original duration, wrapping past midnight for
     * sleep). List is sorted by start time so the day reads top to bottom.
     */
    fun applyEditedTimes(ctx: Context, events: List<RoutineEvent>): List<RoutineEvent> {
        val adjusted = events.map { event ->
            val edited = editedStartMinutes(ctx, event.id) ?: return@map event
            val start = event.hour * 60 + event.minute
            val end = event.endHour * 60 + event.endMinute
            val duration = (end - start + 1440) % 1440
            val newEnd = (edited + duration) % 1440
            event.copy(
                hour = edited / 60,
                minute = edited % 60,
                endHour = newEnd / 60,
                endMinute = newEnd % 60
            )
        }
        return adjusted.sortedBy { it.hour * 60 + it.minute }
    }
}
