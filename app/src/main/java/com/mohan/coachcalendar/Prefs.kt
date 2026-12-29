package com.mohan.coachcalendar

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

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
}
