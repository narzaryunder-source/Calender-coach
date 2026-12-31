package com.mohan.coachcalendar

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmActivity : Activity() {

    private var ringtone: Ringtone? = null
    private var voicePlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "CoachCalendar:AlarmWakeLock"
        ).apply { acquire(10 * 60 * 1000L) }

        val eventId = intent.getStringExtra(AlarmScheduler.EXTRA_ID) ?: "alarm"
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE) ?: "Coach alarm"
        val detail = intent.getStringExtra(AlarmScheduler.EXTRA_DETAIL) ?: ""
        val category = intent.getStringExtra(AlarmScheduler.EXTRA_CATEGORY) ?: Category.FOOD.name

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(64, 96, 64, 64)
            setBackgroundColor(Color.WHITE)
        }

        val clock = TextView(this).apply {
            text = SimpleDateFormat("h:mm a", Locale.US).format(Date())
            textSize = 56f
            setTextColor(Color.rgb(16, 35, 26))
            gravity = Gravity.CENTER
        }
        val titleView = TextView(this).apply {
            text = title
            textSize = 30f
            setTextColor(Color.rgb(27, 122, 67))
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 16)
        }
        val detailView = TextView(this).apply {
            text = detail
            textSize = 17f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 40)
        }
        val doneButton = Button(this).apply {
            text = "DONE, COACH"
            textSize = 24f
            setPadding(48, 36, 48, 36)
            setOnClickListener {
                stopAlarm()
                AlarmReceiver.cancelNotification(this@AlarmActivity)
                AlarmScheduler.scheduleAll(this@AlarmActivity)
                finish()
            }
        }
        val snoozeButton = Button(this).apply {
            text = "Snooze 5 minutes"
            textSize = 17f
            setPadding(40, 24, 40, 24)
            setOnClickListener {
                stopAlarm()
                AlarmReceiver.cancelNotification(this@AlarmActivity)
                AlarmScheduler.scheduleSnooze(this@AlarmActivity, eventId, title, detail, category)
                AlarmScheduler.scheduleAll(this@AlarmActivity)
                finish()
            }
        }

        root.addView(clock)
        root.addView(titleView)
        root.addView(detailView)
        root.addView(doneButton)
        root.addView(snoozeButton)
        setContentView(ScrollView(this).apply { addView(root) })

        startRinging()
    }

    private fun startRinging() {
        // His own voice first (looping, alarm stream). Default tone if no
        // recording, toggle OFF, or playback fails for any reason.
        if (Prefs.useVoiceAlarm(this) && Prefs.hasVoiceAlarm(this)) {
            try {
                voicePlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setDataSource(Prefs.voiceAlarmFile(this@AlarmActivity).absolutePath)
                    isLooping = true
                    setVolume(1f, 1f)
                    prepare()
                    start()
                }
                startVibration()
                return
            } catch (e: Exception) {
                try { voicePlayer?.release() } catch (ignored: Exception) { }
                voicePlayer = null
            }
        }
        // Alarm tone, looping, on the alarm audio stream (rings even if media volume is low).
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                isLooping = true
            }
            play()
        }
        startVibration()
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 700, 400, 700, 400, 1000, 600)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    private fun stopAlarm() {
        try { voicePlayer?.stop() } catch (e: Exception) { /* already stopped */ }
        try { voicePlayer?.release() } catch (e: Exception) { /* already released */ }
        voicePlayer = null
        try { ringtone?.stop() } catch (e: Exception) { /* already stopped */ }
        try { vibrator?.cancel() } catch (e: Exception) { /* already cancelled */ }
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (e: Exception) { /* already released */ }
    }

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Alarm screen: back button does not dismiss. Use Done or Snooze.
    }
}
