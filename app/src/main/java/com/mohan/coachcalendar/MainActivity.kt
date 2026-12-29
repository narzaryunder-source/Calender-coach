package com.mohan.coachcalendar

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainActivity : Activity() {

    private var selectedDate: Calendar = Calendar.getInstance()
    private var tab: String = "today"
    private lateinit var content: LinearLayout

    private val green = Color.rgb(27, 122, 67)
    private val dark = Color.rgb(16, 35, 26)
    private val amber = Color.rgb(255, 213, 79)
    private val lightBg = Color.rgb(244, 248, 245)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermission()
        AlarmScheduler.scheduleAll(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        AlarmScheduler.scheduleAll(this)
        if (::content.isInitialized) render()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
            }
        }
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(lightBg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(48, 56, 48, 24)
        }
        header.addView(TextView(this).apply {
            text = "Coach Calendar"
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(dark)
        })
        header.addView(TextView(this).apply {
            text = "Rings for exercise + food only. Sleep never rings."
            textSize = 15f
            setTextColor(Color.GRAY)
        })
        root.addView(header)

        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(24, 20, 24, 8)
        }
        for ((key, label) in listOf(
            "today" to "Today", "week" to "Week",
            "month" to "Month", "settings" to "Settings"
        )) {
            tabs.addView(Button(this).apply {
                text = label
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { tab = key; render() }
            })
        }
        root.addView(tabs)

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 16, 40, 64)
        }
        root.addView(ScrollView(this).apply { addView(content) })
        setContentView(root)
        render()
    }

    private fun render() {
        content.removeAllViews()
        when (tab) {
            "week" -> renderWeek()
            "month" -> renderMonth()
            "settings" -> renderSettings()
            else -> renderDay(selectedDate, isTodayTab = true)
        }
    }

    private fun heading(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 21f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(dark)
        setPadding(0, 24, 0, 12)
    }

    private fun body(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(Color.DKGRAY)
        setPadding(0, 6, 0, 6)
    }

    private fun renderDay(date: Calendar, isTodayTab: Boolean) {
        val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US)
        val dateHeading = heading(fmt.format(date.time))
        if (isTodayTab) {
            dateHeading.setOnClickListener { showDatePicker() }
        }
        content.addView(dateHeading)
        if (isTodayTab) {
            content.addView(TextView(this).apply {
                text = routineStatusLine(date)
                textSize = 17f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(green)
                setPadding(0, 4, 0, 4)
            })
            content.addView(body(
                "Coach order: eat full portions, train with form, sleep 10:15 PM. " +
                    "Tap the date to pick a day. Tap any event for detail, " +
                    "long-press an event to edit its time. Tick the box when done."
            ))
            val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            nav.addView(Button(this).apply {
                text = "< Prev day"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    selectedDate = (selectedDate.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, -1)
                    }
                    render()
                }
            })
            nav.addView(Button(this).apply {
                text = "Today"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { selectedDate = Calendar.getInstance(); render() }
            })
            nav.addView(Button(this).apply {
                text = "Next day >"
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    selectedDate = (selectedDate.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                    render()
                }
            })
            content.addView(nav)
            content.addView(Button(this).apply {
                text = "Pick date"
                textSize = 17f
                setPadding(36, 28, 36, 28)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 8, 0, 8)
                layoutParams = lp
                setOnClickListener { showDatePicker() }
            })
        }

        val events = Prefs.applyEditedTimes(
            this, Routine.eventsFor(date.get(Calendar.DAY_OF_WEEK))
        )
        for (event in events) {
            content.addView(eventRow(date, event))
        }
    }

    private fun eventRow(date: Calendar, event: RoutineEvent): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(28, 24, 28, 24)
            setBackgroundColor(Color.WHITE)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 8, 0, 8)
            layoutParams = lp
        }
        val check = CheckBox(this).apply {
            isChecked = Prefs.isDone(this@MainActivity, date, event.id)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setDone(this@MainActivity, date, event.id, checked)
            }
        }
        row.addView(check)
        row.addView(TextView(this).apply {
            text = "\u25CF"
            textSize = 18f
            setTextColor(when (event.category) {
                Category.EXERCISE -> Color.rgb(27, 122, 67)
                Category.FOOD -> Color.rgb(230, 126, 34)
                Category.LIFE -> Color.rgb(120, 130, 140)
            })
            setPadding(16, 0, 0, 0)
        })

        val texts = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setPadding(20, 0, 12, 0)
        }
        texts.addView(TextView(this).apply {
            text = event.title
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(dark)
        })
        val ringLabel = when {
            event.ring && event.category == Category.FOOD -> "  -  ALARM RINGS (food)"
            event.ring && event.category == Category.EXERCISE -> "  -  ALARM RINGS (exercise)"
            else -> "  -  no ring"
        }
        texts.addView(TextView(this).apply {
            text = event.rangeLabel() + ringLabel
            textSize = 14f
            setTextColor(if (event.ring) green else Color.GRAY)
        })
        // Small note when Mohan changed this event's time himself.
        if (Prefs.editedStartMinutes(this, event.id) != null) {
            texts.addView(TextView(this).apply {
                text = "Time edited by you"
                textSize = 13f
                setTextColor(Color.GRAY)
            })
        }
        row.addView(texts)
        row.setOnClickListener { showDetail(event) }
        row.setOnLongClickListener {
            editEventTime(event)
            true
        }
        return row
    }

    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate = (selectedDate.clone() as Calendar).apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                render()
            },
            selectedDate.get(Calendar.YEAR),
            selectedDate.get(Calendar.MONTH),
            selectedDate.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    /** Simple status for the day being viewed, based on the routine start date. */
    private fun routineStatusLine(date: Calendar): String {
        val dayNumber = Prefs.routineDayNumber(this, date)
        return when {
            dayNumber < 1 -> {
                val startFmt = SimpleDateFormat("d MMMM yyyy", Locale.US)
                val daysToGo = 1 - dayNumber
                val dayWord = if (daysToGo == 1) "day" else "days"
                "Starts on ${startFmt.format(Prefs.startDate(this).time)} - " +
                    "$daysToGo $dayWord to go. Alarms will start auto."
            }
            dayNumber <= 30 -> "Day $dayNumber of 30"
            else -> "30 days complete. Alarms continue until you turn off."
        }
    }

    /** Pick the routine start date. Alarms stay silent before it, then run auto. */
    private fun pickStartDate() {
        val start = Prefs.startDate(this)
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                Prefs.setStartDate(this, year, month, dayOfMonth)
                // Cancel everything old, then schedule from the new start date.
                AlarmScheduler.cancelAll(this)
                AlarmScheduler.scheduleAll(this)
                render()
                val fmt = SimpleDateFormat("d MMMM yyyy", Locale.US)
                val label = fmt.format(Prefs.startDate(this).time)
                toast(
                    if (Prefs.daysUntilStart(this) > 0)
                        "Start date set to $label. Alarms will start auto that day."
                    else
                        "Start date set to $label. Alarms continue daily."
                )
            },
            start.get(Calendar.YEAR),
            start.get(Calendar.MONTH),
            start.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showDetail(event: RoutineEvent) {
        var message = event.detail
        if (Prefs.editedStartMinutes(this, event.id) != null) {
            val coachDefault = Routine.eventsFor(selectedDate.get(Calendar.DAY_OF_WEEK))
                .firstOrNull { it.id == event.id }
            if (coachDefault != null) {
                message += "\n\nTime edited by you. Coach default: " +
                    coachDefault.rangeLabel() + "."
            }
        }
        AlertDialog.Builder(this)
            .setTitle("${event.title}\n${event.rangeLabel()}")
            .setMessage(message)
            .setPositiveButton("Got it, coach") { d, _ -> d.dismiss() }
            .setNeutralButton("Edit time") { d, _ ->
                d.dismiss()
                editEventTime(event)
            }
            .show()
    }

    /** Edit one event's start time. Applies every day; alarm reschedules. */
    private fun editEventTime(event: RoutineEvent) {
        TimePickerDialog(
            this,
            { _, hourOfDay, minute ->
                Prefs.setEditedStart(this, event.id, hourOfDay, minute)
                // Clear the old alarm first, then schedule with the new time.
                AlarmScheduler.cancelEvent(this, event.id)
                AlarmScheduler.scheduleAll(this)
                render()
                val label = RoutineEvent.formatTime(hourOfDay, minute)
                toast(
                    if (event.ring) "${event.title} set to $label. Alarm updated."
                    else "${event.title} set to $label."
                )
            },
            event.hour,
            event.minute,
            false
        ).show()
    }

    private fun renderWeek() {
        content.addView(heading("This week"))
        content.addView(body("Tap a day to see its full routine."))
        val monday = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        val dayFmt = SimpleDateFormat("EEE d MMM", Locale.US)
        for (i in 0..6) {
            val day = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            val (training, _) = Routine.trainingFor(day.get(Calendar.DAY_OF_WEEK))
            val isToday = isSameDay(day, Calendar.getInstance())
            content.addView(Button(this).apply {
                text = (if (isToday) "TODAY  " else "") +
                    "${dayFmt.format(day.time)}  -  $training"
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                setPadding(36, 28, 36, 28)
                setOnClickListener {
                    selectedDate = day
                    tab = "today"
                    render()
                }
            })
        }
        content.addView(body(
            "\nWeekly split: Mon Push+Squat, Tue Zone 2, Wed mobility, Thu Pull+Squat, " +
                "Fri HIIT cardio, Sat mobility+Zone 1, Sun rest + weigh-in."
        ))
    }

    private fun renderMonth() {
        val monthCal = (selectedDate.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val fmt = SimpleDateFormat("MMMM yyyy", Locale.US)
        content.addView(heading(fmt.format(monthCal.time)))

        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        nav.addView(Button(this).apply {
            text = "< Prev month"
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                selectedDate = (selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                render()
            }
        })
        nav.addView(Button(this).apply {
            text = "Next month >"
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                selectedDate = (selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                render()
            }
        })
        content.addView(nav)

        val grid = GridLayout(this).apply {
            columnCount = 7
            setPadding(0, 20, 0, 20)
        }
        for (label in listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")) {
            grid.addView(TextView(this).apply {
                text = label
                gravity = Gravity.CENTER
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            })
        }
        // Blank cells before the 1st (Monday-first)
        val firstDow = monthCal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
        val blanks = (firstDow + 5) % 7
        repeat(blanks) {
            grid.addView(TextView(this).apply {
                text = ""
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
            })
        }
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = Calendar.getInstance()
        for (d in 1..daysInMonth) {
            val day = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, d) }
            val isToday = isSameDay(day, today)
            val isSelected = isSameDay(day, selectedDate)
            grid.addView(Button(this).apply {
                text = if (isToday) "$d*" else "$d"
                if (isSelected) setBackgroundColor(Color.rgb(200, 230, 210))
                layoutParams = GridLayout.LayoutParams().apply {
                    width = 0
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                }
                setOnClickListener {
                    selectedDate = day
                    tab = "today"
                    render()
                }
            })
        }
        content.addView(grid)
        content.addView(body("* = today. Tap any date to open that day's routine, meals and training."))
    }

    private fun renderSettings() {
        content.addView(heading("Alarm settings"))
        content.addView(body(
            "Alarms ring like a clock ONLY for exercise and food. " +
                "Wake, study, wind-down and sleep never ring."
        ))

        content.addView(CheckBox(this).apply {
            text = "Ring for FOOD (banana, breakfast, lunch, snack, dinner)"
            textSize = 17f
            isChecked = Prefs.ringFood(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setRingFood(this@MainActivity, checked)
                AlarmScheduler.scheduleAll(this@MainActivity)
                toast(if (checked) "Food alarms ON" else "Food alarms OFF")
            }
        })
        content.addView(CheckBox(this).apply {
            text = "Ring for EXERCISE (training, Zone 1 walk)"
            textSize = 17f
            isChecked = Prefs.ringExercise(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setRingExercise(this@MainActivity, checked)
                AlarmScheduler.scheduleAll(this@MainActivity)
                toast(if (checked) "Exercise alarms ON" else "Exercise alarms OFF")
            }
        })

        content.addView(heading("Routine start date"))
        val startFmt = SimpleDateFormat("d MMMM yyyy", Locale.US)
        val startLabel = startFmt.format(Prefs.startDate(this).time)
        val daysUntil = Prefs.daysUntilStart(this)
        content.addView(body(
            "Start date: $startLabel\n" +
                when {
                    daysUntil > 0 ->
                        "Alarms will not ring before this date. From this day, " +
                            "alarms start auto and continue every day."
                    daysUntil == 0 ->
                        "Routine starts today. Alarms run auto every day."
                    else ->
                        "Routine already started. Alarms run auto every day " +
                            "until you turn them off."
                }
        ))
        content.addView(bigButton("Pick start date") { pickStartDate() })

        content.addView(heading("Event times"))
        val editedCount = Prefs.editedTimeCount(this)
        content.addView(body(
            "Long-press any event (or tap Edit time inside it) to change its start time. " +
                "New time applies every day and the alarm moves with it." +
                if (editedCount > 0) "\nYou edited $editedCount event time(s)." else ""
        ))
        content.addView(bigButton("Reset times to coach default") {
            AlertDialog.Builder(this)
                .setTitle("Reset times?")
                .setMessage("All event times go back to coach default. Alarms will move back too.")
                .setPositiveButton("Yes, reset") { d, _ ->
                    d.dismiss()
                    Prefs.clearAllEditedTimes(this)
                    AlarmScheduler.cancelAll(this)
                    AlarmScheduler.scheduleAll(this)
                    render()
                    toast("Times reset to coach default.")
                }
                .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
                .show()
        })

        content.addView(heading("Test it"))
        content.addView(Button(this).apply {
            text = "TEST ALARM (rings in 10 seconds)"
            setPadding(36, 32, 36, 32)
            setOnClickListener {
                AlarmScheduler.scheduleTest(this@MainActivity)
                toast("Test alarm in 10 seconds. Lock your phone and wait, Mohan.")
            }
        })

        content.addView(heading("Special access (do once)"))
        content.addView(body(
            "Turn these ON so alarm rings on time, even when phone is locked. " +
                "Tap a button, turn it ON, then come back. Status updates by itself."
        ))

        // 1. Exact alarms
        val exactOk = AlarmScheduler.canScheduleExact(this)
        content.addView(body("1. Exact alarms: " + (if (exactOk) "ON" else "OFF")))
        content.addView(bigButton("Allow exact alarms") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                openSettings(Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:$packageName")
                ))
            } else {
                openAppDetails()
            }
        })

        // 2. Notifications
        val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notifOk = notifManager.areNotificationsEnabled()
        content.addView(body("2. Notifications: " + (if (notifOk) "ON" else "OFF")))
        content.addView(bigButton("Allow notifications") { openNotificationSettings() })

        // 3. Full-screen alarm notifications (Android 14+)
        if (Build.VERSION.SDK_INT >= 34) {
            val fullOk = notifManager.canUseFullScreenIntent()
            content.addView(body("3. Full-screen alarm: " + (if (fullOk) "ON" else "OFF")))
        } else {
            content.addView(body("3. Full-screen alarm: ON (not needed on this Android)"))
        }
        content.addView(bigButton("Allow full-screen alarm") {
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    startActivity(Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:$packageName")
                    ))
                } catch (e: Exception) {
                    openNotificationSettings()
                }
            } else {
                openNotificationSettings()
            }
        })

        // 4. Battery unrestricted
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = powerManager.isIgnoringBatteryOptimizations(packageName)
        content.addView(body("4. Battery unrestricted: " + (if (batteryOk) "ON" else "OFF")))
        content.addView(bigButton("Allow battery unrestricted") {
            try {
                startActivity(Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:$packageName")
                ))
            } catch (e: Exception) {
                openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        })

        // 5. Display over other apps
        val overlayOk = Settings.canDrawOverlays(this)
        content.addView(body("5. Display over other apps: " + (if (overlayOk) "ON" else "OFF")))
        content.addView(bigButton("Allow display over other apps") {
            openSettings(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ))
        })

        // 6. Auto-start help (some phones only)
        content.addView(body(
            "6. Auto-start: some phones (Xiaomi, Vivo, Oppo, Realme) need Auto-start ON, " +
                "otherwise alarm may not ring. Tap below and look for Auto-start."
        ))
        content.addView(bigButton("Open app settings for auto-start") { openAppDetails() })

        content.addView(body(
            "\nCoach check: all 5 above should show ON. Then tap TEST ALARM and lock phone.\n\n" +
                "Targets: 3,300-3,600 kcal/day, 115-130 g protein/day, gain 0.25-0.5 kg/week. " +
                "Budget Rs 1,200/month special foods, home vegetables free, no fridge: cook fresh, small same-day buys."
        ))
    }

    private fun bigButton(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        textSize = 17f
        setPadding(36, 30, 36, 30)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 6, 0, 14)
        layoutParams = lp
        setOnClickListener { action() }
    }

    private fun openSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            openAppDetails()
        }
    }

    private fun openAppDetails() {
        try {
            startActivity(Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:$packageName")
            ))
        } catch (e: Exception) {
            toast("Open phone Settings, then Apps, then Coach Calendar.")
        }
    }

    private fun openNotificationSettings() {
        try {
            startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            })
        } catch (e: Exception) {
            openAppDetails()
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
}
