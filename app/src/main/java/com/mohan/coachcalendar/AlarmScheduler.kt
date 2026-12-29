package com.mohan.coachcalendar

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {

    const val EXTRA_ID = "event_id"
    const val EXTRA_TITLE = "event_title"
    const val EXTRA_DETAIL = "event_detail"
    const val EXTRA_CATEGORY = "event_category"

    private fun requestCode(eventId: String): Int = 1000 + (eventId.hashCode() and 0x3FFF)

    private fun pendingIntent(ctx: Context, event: RoutineEvent, codeOffset: Int = 0): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_ID, event.id)
            putExtra(EXTRA_TITLE, event.title)
            putExtra(EXTRA_DETAIL, event.detail)
            putExtra(EXTRA_CATEGORY, event.category.name)
        }
        return PendingIntent.getBroadcast(
            ctx,
            requestCode(event.id) + codeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun canScheduleExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    /**
     * Schedule the next occurrence of every ringing event (food + exercise
     * only, never sleep). No alarm is scheduled before the routine start
     * date: if the start date is in the future, the first alarms are set for
     * that day (however far away), and from then on each firing reschedules
     * the next day, so the system runs auto.
     */
    fun scheduleAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Clear old ring alarms first so nothing stale rings before the
        // start date or after a category is turned off. Snooze/test alarms
        // use different request codes and are left alone.
        cancelRingAlarms(ctx)
        // Collect unique ring events across the week (training title varies by weekday,
        // so schedule per weekday occurrence for the coming 7 days, then reschedule daily).
        val now = System.currentTimeMillis()
        val firstDayOffset = maxOf(0, Prefs.daysUntilStart(ctx))
        for (dayOffset in firstDayOffset..firstDayOffset + 7) {
            val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
            val dow = day.get(Calendar.DAY_OF_WEEK)
            // Edited times (Mohan's own start times) win over coach defaults.
            for (event in Prefs.applyEditedTimes(ctx, Routine.ringEventsFor(dow))) {
                if (!Prefs.categoryEnabled(ctx, event.category)) continue
                val trigger = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, event.hour)
                    set(Calendar.MINUTE, event.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (trigger.timeInMillis <= now) continue
                // One PendingIntent per event id: keep only the soonest future occurrence
                // by scheduling in order and skipping ids already scheduled in this pass.
                if (scheduledIds.contains(event.id)) continue
                scheduledIds.add(event.id)
                setExact(ctx, am, trigger.timeInMillis, pendingIntent(ctx, event))
            }
        }
        scheduledIds.clear()
    }

    private val scheduledIds = mutableSetOf<String>()

    private fun setExact(ctx: Context, am: AlarmManager, triggerAt: Long, pi: PendingIntent) {
        val showIntent = PendingIntent.getActivity(
            ctx, 42,
            Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (canScheduleExact(ctx)) {
                // setAlarmClock: shows alarm icon, fires even in Doze, true alarm-clock behaviour.
                am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun scheduleSnooze(ctx: Context, eventId: String, title: String, detail: String, category: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val event = RoutineEvent(eventId, title, 0, 0, 0, 0,
            runCatching { Category.valueOf(category) }.getOrDefault(Category.FOOD), true, detail)
        val trigger = System.currentTimeMillis() + 5 * 60 * 1000L
        setExact(ctx, am, trigger, pendingIntent(ctx, event, codeOffset = 5000))
    }

    fun scheduleTest(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val event = RoutineEvent(
            "test", "Test alarm - Coach Calendar rings!", 0, 0, 0, 0,
            Category.EXERCISE, true,
            "This is how exercise and food alarms ring. Sleep never rings. Tap Done, Mohan."
        )
        val trigger = System.currentTimeMillis() + 10 * 1000L
        setExact(ctx, am, trigger, pendingIntent(ctx, event, codeOffset = 9000))
    }

    /** Cancel one event's alarm (used before rescheduling after a time edit). */
    fun cancelEvent(ctx: Context, eventId: String) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val dummy = RoutineEvent(eventId, eventId, 0, 0, 0, 0, Category.FOOD, true, "")
        am.cancel(pendingIntent(ctx, dummy))
    }

    private val ringIds = listOf(
        "banana", "training", "breakfast", "lunch", "snack", "walk", "dinner"
    )

    /** Cancel only the daily ring alarms (not snooze or test). */
    fun cancelRingAlarms(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (id in ringIds) {
            val dummy = RoutineEvent(id, id, 0, 0, 0, 0, Category.FOOD, true, "")
            am.cancel(pendingIntent(ctx, dummy))
        }
    }

    fun cancelAll(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (id in ringIds + "test") {
            val dummy = RoutineEvent(id, id, 0, 0, 0, 0, Category.FOOD, true, "")
            am.cancel(pendingIntent(ctx, dummy))
            am.cancel(pendingIntent(ctx, dummy, codeOffset = 5000))
            am.cancel(pendingIntent(ctx, dummy, codeOffset = 9000))
        }
    }
}
