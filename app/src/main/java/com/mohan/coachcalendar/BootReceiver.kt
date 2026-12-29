package com.mohan.coachcalendar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // After reboot / app update / time change, restore all ringing alarms.
        AlarmScheduler.scheduleAll(context)
    }
}
