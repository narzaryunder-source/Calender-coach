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
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.ArrayAdapter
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
    private lateinit var scrollView: ScrollView
    private var firstResume = true
    private val tabButtons = mutableMapOf<String, Button>()

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    // Draft for "+ Add your own routine" builder
    private var draftEvents = mutableListOf<RoutineEvent>()
    private var draftName = ""
    private var draftEventName = ""
    private var draftHour = 8
    private var draftMinute = 0
    private var draftCategoryIndex = 0
    private var draftRing = true
    private var draftNameInput: EditText? = null
    private var draftEventInput: EditText? = null

    // My voice alarm recording / preview state
    private var voiceRecorder: MediaRecorder? = null
    private var voicePreview: MediaPlayer? = null
    private var isRecordingVoice = false
    private val voiceHandler = Handler(Looper.getMainLooper())
    private val voiceAutoStop = Runnable { stopVoiceRecording() }

    private val green = Color.rgb(27, 122, 67)
    private val dark = Color.rgb(16, 35, 26)
    private val amber = Color.rgb(255, 213, 79)
    private val lightBg = Color.rgb(244, 248, 245)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // If Android killed/recreated us (low memory, rotation, dark mode),
        // come back on the same tab, same date, same scroll place.
        if (savedInstanceState != null) {
            tab = savedInstanceState.getString("tab") ?: "today"
            val savedTime = savedInstanceState.getLong("selectedDate", 0L)
            if (savedTime > 0L) {
                selectedDate = Calendar.getInstance().apply { timeInMillis = savedTime }
            }
        }
        requestNotificationPermission()
        AlarmScheduler.scheduleAll(this)
        buildUi()
        val savedScroll = savedInstanceState?.getInt("scrollY", 0) ?: 0
        if (savedScroll > 0 && ::scrollView.isInitialized) {
            scrollView.post { scrollView.scrollTo(0, savedScroll) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("tab", tab)
        outState.putLong("selectedDate", selectedDate.timeInMillis)
        if (::scrollView.isInitialized) outState.putInt("scrollY", scrollView.scrollY)
    }

    override fun onResume() {
        super.onResume()
        AlarmScheduler.scheduleAll(this)
        // onCreate already drew the screen. Drawing it again on the first
        // onResume made the whole screen blink right after opening.
        if (firstResume) {
            firstResume = false
            return
        }
        // Coming back from system Settings: refresh ON/OFF lines, but keep
        // the scroll place so the screen does not blink back to the top.
        if (::content.isInitialized) render(preserveScroll = true)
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
            text = "Food + exercise ring. Sleep never rings."
            textSize = 15f
            setTextColor(Color.GRAY)
        })
        root.addView(header)

        // Tab bar: 5 equal tabs, one line each. Small text, no ALL-CAPS and
        // no minimum button width, so "Routines" / "Settings" never wrap
        // onto two lines on a narrow phone.
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(4), dp(2), dp(4), dp(6))
        }
        for ((key, label) in listOf(
            "today" to "Today", "week" to "Week", "month" to "Month",
            "routines" to "Routines", "settings" to "Settings"
        )) {
            val tabButton = Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setSingleLine(true)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(2), dp(8), dp(2), dp(8))
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                ).apply { setMargins(dp(1), 0, dp(1), 0) }
                setOnClickListener { tab = key; render() }
            }
            tabButtons[key] = tabButton
            tabs.addView(tabButton)
        }
        root.addView(tabs)

        scrollView = ScrollView(this).apply {
            // Fixed height (weight 1) + same background as the page, so
            // scrolling never redraws a different-coloured empty area.
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
            )
            setBackgroundColor(lightBg)
            isFillViewport = true
            isFocusable = false
            isFocusableInTouchMode = false
        }
        root.addView(scrollView)
        setContentView(root)
        render()
    }

    /**
     * Draw the current screen.
     *
     * Blink fix: the new screen is built off-screen first, then swapped in
     * one step. The old code emptied the ScrollView first (removeAllViews),
     * so for a moment the page height was zero: the screen flashed blank
     * and the scroll position jumped back to the top and never returned.
     * preserveScroll = true keeps the exact scroll place (Settings return,
     * voice record, builder edits). Tab/date changes start at the top.
     */
    private fun render(preserveScroll: Boolean = false) {
        stopVoicePreview()
        val savedScrollY =
            if (preserveScroll && ::scrollView.isInitialized) scrollView.scrollY else 0
        val newContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 16, 40, 64)
            setBackgroundColor(lightBg)
        }
        content = newContent
        // Shopping / builder screens belong to no tab; keep Today lit there.
        val litTab = if (tab in tabButtons) tab else "today"
        for ((key, button) in tabButtons) {
            val selected = key == litTab
            button.setTypeface(
                button.typeface,
                if (selected) Typeface.BOLD else Typeface.NORMAL
            )
            button.setTextColor(if (selected) green else Color.GRAY)
            button.setBackgroundColor(
                if (selected) Color.rgb(232, 245, 236) else Color.WHITE
            )
        }
        when (tab) {
            "week" -> renderWeek()
            "month" -> renderMonth()
            "routines" -> renderRoutines()
            "builder" -> renderBuilder()
            "shopping" -> renderShopping()
            "settings" -> renderSettings()
            else -> renderDay(selectedDate, isTodayTab = true)
        }
        if (::scrollView.isInitialized) {
            scrollView.removeAllViews()
            scrollView.addView(newContent)
            if (savedScrollY > 0) {
                // Restore after the new page is measured, else Android
                // clamps the scroll to the old (shorter) height.
                newContent.addOnLayoutChangeListener(
                    object : android.view.View.OnLayoutChangeListener {
                        override fun onLayoutChange(
                            v: android.view.View?, left: Int, top: Int,
                            right: Int, bottom: Int, oldLeft: Int, oldTop: Int,
                            oldRight: Int, oldBottom: Int
                        ) {
                            newContent.removeOnLayoutChangeListener(this)
                            scrollView.scrollTo(0, savedScrollY)
                        }
                    }
                )
            } else {
                scrollView.post { scrollView.scrollTo(0, 0) }
            }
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
            content.addView(body("Tap event: when, what, how much."))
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
            val dateAndShopping = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            dateAndShopping.addView(Button(this).apply {
                text = "Pick date"
                textSize = 16f
                isAllCaps = false
                setSingleLine(true)
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(4), dp(10), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                ).apply { setMargins(0, dp(4), dp(4), dp(4)) }
                setOnClickListener { showDatePicker() }
            })
            dateAndShopping.addView(Button(this).apply {
                text = "Buy list"
                textSize = 16f
                isAllCaps = false
                setSingleLine(true)
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(4), dp(10), dp(4), dp(10))
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                ).apply { setMargins(dp(4), dp(4), 0, dp(4)) }
                setOnClickListener { tab = "shopping"; render() }
            })
            content.addView(dateAndShopping)
        }

        val events = Prefs.applyEditedTimes(
            this, Prefs.eventsForDate(this, date)
        )
        var lastSection = ""
        for (event in events) {
            val section = when {
                event.hour < 12 -> "Morning"
                event.hour < 17 -> "Afternoon"
                event.hour < 21 -> "Evening"
                else -> "Night"
            }
            if (section != lastSection) {
                lastSection = section
                content.addView(sectionHeading(section))
            }
            content.addView(eventRow(date, event))
        }
    }

    private fun sectionHeading(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(green)
        setPadding(0, 28, 0, 2)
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
        val ringLabel = if (event.ring) "  -  Alarm rings" else "  -  No ring"
        texts.addView(TextView(this).apply {
            text = event.rangeLabel() + ringLabel
            textSize = 14f
            setTextColor(if (event.ring) green else Color.GRAY)
        })
        // One clear line: what to eat, or what to do. Tap the row for the
        // full recipe / plan for that weekday.
        val whatLine = event.what.ifEmpty { "What: tap to see" }
        texts.addView(TextView(this).apply {
            text = whatLine
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(0, 4, 0, 0)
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
        val isEasyDay = date.get(Calendar.YEAR) == 2026 &&
            date.get(Calendar.MONTH) == Calendar.DECEMBER &&
            date.get(Calendar.DAY_OF_MONTH) == 31
        return when {
            isEasyDay && dayNumber < 1 -> "31 Dec: easy day, wake 7:15 AM."
            dayNumber < 1 -> {
                val startFmt = SimpleDateFormat("d MMM yyyy", Locale.US)
                "Starts ${startFmt.format(Prefs.startDate(this).time)}."
            }
            dayNumber <= 30 -> "Day $dayNumber of 30"
            else -> "30 days done."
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
                render(preserveScroll = true)
                val fmt = SimpleDateFormat("d MMMM yyyy", Locale.US)
                val label = fmt.format(Prefs.startDate(this).time)
                toast("Start: $label.")
            },
            start.get(Calendar.YEAR),
            start.get(Calendar.MONTH),
            start.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showDetail(event: RoutineEvent) {
        var message = "When: ${event.rangeLabel()}\n" + event.detail
        if (Prefs.editedStartMinutes(this, event.id) != null) {
            message += "\nTime edited by you."
        }
        AlertDialog.Builder(this)
            .setTitle(event.title)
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
                render(preserveScroll = true)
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


    // ---- Routines picker ----

    private fun selectRoutine(id: String, name: String) {
        Prefs.setSelectedRoutineId(this, id)
        AlarmScheduler.cancelAll(this)
        AlarmScheduler.scheduleAll(this)
        toast("$name selected.")
        tab = "today"
        render()
    }

    private fun routineCard(
        title: String, badge: String, desc: String,
        selected: Boolean, onUse: () -> Unit, onDelete: (() -> Unit)? = null
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(36, 28, 36, 28)
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            )
            lp.setMargins(0, 8, 0, 8)
            layoutParams = lp
        }
        card.addView(TextView(this).apply {
            text = title
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(dark)
        })
        if (badge.isNotEmpty()) {
            card.addView(TextView(this).apply {
                text = badge
                textSize = 14f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(green)
                setPadding(0, 4, 0, 4)
            })
        }
        card.addView(body(desc))
        card.addView(Button(this).apply {
            text = if (selected) "SELECTED" else "Use this routine"
            textSize = 17f
            setPadding(36, 28, 36, 28)
            isEnabled = !selected
            setOnClickListener { onUse() }
        })
        if (onDelete != null) {
            card.addView(Button(this).apply {
                text = "Delete this routine"
                setOnClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Delete routine?")
                        .setMessage("Delete \"$title\"?")
                        .setPositiveButton("Yes, delete") { d, _ ->
                            d.dismiss()
                            onDelete()
                        }
                        .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
                        .show()
                }
            })
        }
        content.addView(card)
    }

    private fun renderRoutines() {
        content.addView(heading("Routines"))
        content.addView(body("Pick one. Alarms change auto."))
        val selectedId = Prefs.selectedRoutineId(this)

        routineCard(
            "Mohan Scientific Gain System",
            "SPECIAL - Coach default",
            "What + when + how much. Starts 1 Jan.",
            selectedId == Prefs.ROUTINE_SCIENTIFIC,
            onUse = { selectRoutine(Prefs.ROUTINE_SCIENTIFIC, "Mohan Scientific Gain System") }
        )
        content.addView(bigButton("Buy list") {
            tab = "shopping"
            render()
        })

        routineCard(
            "Random Good Routine",
            "Changes by day",
            "Different food + training each day.",
            selectedId == Prefs.ROUTINE_RANDOM,
            onUse = { selectRoutine(Prefs.ROUTINE_RANDOM, "Random Good Routine") }
        )

        for (routine in Prefs.customRoutines(this)) {
            routineCard(
                routine.name,
                "Your routine",
                "${routine.events.size} events, same daily.",
                selectedId == routine.id,
                onUse = { selectRoutine(routine.id, routine.name) },
                onDelete = {
                    Prefs.deleteCustomRoutine(this, routine.id)
                    AlarmScheduler.cancelAll(this)
                    AlarmScheduler.scheduleAll(this)
                    toast("Routine deleted.")
                    render(preserveScroll = true)
                }
            )
        }

        content.addView(bigButton("+ Add your own routine") {
            draftEvents = mutableListOf()
            draftName = ""
            draftEventName = ""
            draftHour = 8
            draftMinute = 0
            draftCategoryIndex = 0
            draftRing = true
            tab = "builder"
            render()
        })
    }

    // ---- Build your own routine ----

    private fun renderBuilder() {
        content.addView(heading("+ Add your own routine"))
        content.addView(body("1. Routine name"))
        val nameInput = EditText(this).apply {
            hint = "My routine name"
            setText(draftName)
            textSize = 18f
            setPadding(28, 24, 28, 24)
            setBackgroundColor(Color.WHITE)
        }
        draftNameInput = nameInput
        content.addView(nameInput)

        content.addView(heading("2. Add events"))
        val eventInput = EditText(this).apply {
            hint = "Event name"
            setText(draftEventName)
            textSize = 18f
            setPadding(28, 24, 28, 24)
            setBackgroundColor(Color.WHITE)
        }
        draftEventInput = eventInput
        content.addView(eventInput)

        content.addView(bigButton(
            "Time: " + RoutineEvent.formatTime(draftHour, draftMinute) + "  (tap to change)"
        ) {
            draftName = nameInput.text.toString()
            draftEventName = eventInput.text.toString()
            TimePickerDialog(this, { _, h, m ->
                draftHour = h
                draftMinute = m
                render(preserveScroll = true)
            }, draftHour, draftMinute, false).show()
        })

        content.addView(body("Type:"))
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Food", "Exercise", "Other")
        )
        spinner.setSelection(draftCategoryIndex)
        content.addView(spinner)

        val ringCheck = CheckBox(this).apply {
            text = "Alarm rings (food/exercise)"
            textSize = 17f
            isChecked = draftRing
        }
        content.addView(ringCheck)

        content.addView(bigButton("Add this event") {
            draftName = nameInput.text.toString().trim()
            val eventName = eventInput.text.toString().trim()
            draftCategoryIndex = spinner.selectedItemPosition
            draftRing = ringCheck.isChecked
            if (eventName.isEmpty()) {
                toast("Write event name.")
                return@bigButton
            }
            val category = when (draftCategoryIndex) {
                0 -> Category.FOOD
                1 -> Category.EXERCISE
                else -> Category.LIFE
            }
            val end = (draftHour * 60 + draftMinute + 30) % 1440
            draftEvents.add(
                RoutineEvent(
                    id = "custom_" + System.currentTimeMillis(),
                    title = eventName,
                    hour = draftHour, minute = draftMinute,
                    endHour = end / 60, endMinute = end % 60,
                    category = category,
                    // Other never rings, same rule as sleep/study.
                    ring = draftRing && category != Category.LIFE,
detail = "What: $eventName.\nHow much: your choice.",
                    what = "What: $eventName"
                )
            )
            draftEvents.sortBy { it.hour * 60 + it.minute }
            draftEventName = ""
            render(preserveScroll = true)
            toast("Event added: $eventName")
        })

        content.addView(heading("3. Your events (${draftEvents.size})"))
        if (draftEvents.isEmpty()) {
            content.addView(body("No events yet."))
        }
        for (event in draftEvents.toList()) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(28, 20, 28, 20)
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 6, 0, 6)
                layoutParams = lp
            }
            row.addView(TextView(this).apply {
                text = "${event.timeLabel()}  ${event.title}" +
                    (if (event.ring) "  (rings)" else "  (no ring)")
                textSize = 17f
                setTextColor(dark)
                layoutParams = LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
                )
            })
            row.addView(Button(this).apply {
                text = "Delete"
                setOnClickListener {
                    draftName = nameInput.text.toString()
                    draftEvents.remove(event)
                    render(preserveScroll = true)
                }
            })
            content.addView(row)
        }

        content.addView(bigButton("Save routine and use it") {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                toast("Write routine name.")
                return@bigButton
            }
            if (draftEvents.isEmpty()) {
                toast("Add one event.")
                return@bigButton
            }
            val routine = CustomRoutine(
                id = "custom_routine_" + System.currentTimeMillis(),
                name = name,
                events = draftEvents.toList()
            )
            Prefs.saveCustomRoutine(this, routine)
            draftEvents = mutableListOf()
            draftName = ""
            selectRoutine(routine.id, name)
        })
        content.addView(bigButton("Cancel") {
            tab = "routines"
            render()
        })
    }


    // ---- Buy list ----

    private fun shoppingLine(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 16f
        setTextColor(Color.DKGRAY)
        setBackgroundColor(Color.WHITE)
        setPadding(32, 20, 32, 20)
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        )
        lp.setMargins(0, 6, 0, 6)
        layoutParams = lp
    }

    private fun renderShopping() {
        content.addView(heading("Buy list"))
        for (line in listOf(
            "Soya 1kg, local Rs120 or less",
            "Peanuts 1kg",
            "Oats 1kg",
            "Sattu 1 chhota pack",
            "Dalchini 1 chhota pack",
            "Banana 4 at a time",
            "Orange 1 pack/week",
            "Eggs 6, 2 times/week"
        )) {
            content.addView(shoppingLine(line))
        }
        content.addView(body("Home free: rice, roti, dal, veg, oil, spices."))
        content.addView(body("No fridge: cook fresh, eat fresh."))
        content.addView(body("No cocoa. No sugar, honey, jaggery."))
        content.addView(bigButton("Back to Today") {
            tab = "today"
            render()
        })
    }

    private fun renderWeek() {
        content.addView(heading("This week"))
        content.addView(body("Tap a day."))
        val monday = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }
        val dayFmt = SimpleDateFormat("EEE d MMM", Locale.US)
        for (i in 0..6) {
            val day = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
            val training = Prefs.eventsForDate(this, day)
                .firstOrNull { it.category == Category.EXERCISE }?.title
                ?: Prefs.selectedRoutineName(this)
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
        content.addView(body("Routine: " + Prefs.selectedRoutineName(this)))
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
        content.addView(body("* = today. Tap date."))
    }

    private fun renderSettings() {
        content.addView(heading("Alarm settings"))
        content.addView(body("Food + exercise ring. Sleep never rings."))

        content.addView(CheckBox(this).apply {
            text = "Ring for FOOD"
            textSize = 17f
            isChecked = Prefs.ringFood(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setRingFood(this@MainActivity, checked)
                AlarmScheduler.scheduleAll(this@MainActivity)
                toast(if (checked) "Food alarms ON" else "Food alarms OFF")
            }
        })
        content.addView(CheckBox(this).apply {
            text = "Ring for EXERCISE"
            textSize = 17f
            isChecked = Prefs.ringExercise(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setRingExercise(this@MainActivity, checked)
                AlarmScheduler.scheduleAll(this@MainActivity)
                toast(if (checked) "Exercise alarms ON" else "Exercise alarms OFF")
            }
        })

        content.addView(heading("My voice alarm"))
        content.addView(body(
            if (isRecordingVoice) "Recording... bolo, phir Stop dabao."
            else if (Prefs.hasVoiceAlarm(this)) "Voice saved. Alarm me yehi bajega."
            else "Apni voice record karo. Alarm me bajegi."
        ))
        content.addView(CheckBox(this).apply {
            text = "Use my voice"
            textSize = 17f
            isChecked = Prefs.useVoiceAlarm(this@MainActivity)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setUseVoiceAlarm(this@MainActivity, checked)
                toast(if (checked) "My voice ON" else "My voice OFF, normal alarm")
            }
        })
        if (isRecordingVoice) {
            content.addView(bigButton("Stop recording") { stopVoiceRecording() })
        } else {
            content.addView(bigButton(
                if (Prefs.hasVoiceAlarm(this)) "Record voice again" else "Record voice"
            ) { startVoiceRecording() })
        }
        if (Prefs.hasVoiceAlarm(this) && !isRecordingVoice) {
            content.addView(bigButton("Play my voice") { playVoicePreview() })
            content.addView(bigButton("Delete voice") { deleteVoiceRecording() })
        }
        content.addView(body("Max 30 seconds. Test alarm se check karo."))

        content.addView(heading("Buy list"))
        content.addView(bigButton("See buy list") {
            tab = "shopping"
            render()
        })

        content.addView(heading("Routine start date"))
        val startFmt = SimpleDateFormat("d MMMM yyyy", Locale.US)
        val startLabel = startFmt.format(Prefs.startDate(this).time)
content.addView(body("Start: $startLabel."))
        content.addView(bigButton("Pick start date") { pickStartDate() })

        content.addView(heading("Event times"))
        val editedCount = Prefs.editedTimeCount(this)
        content.addView(body(
            "Long-press event to change time." +
                if (editedCount > 0) " Edited: $editedCount." else ""
        ))
        content.addView(bigButton("Reset times to coach default") {
            AlertDialog.Builder(this)
                .setTitle("Reset times?")
                .setMessage("Back to coach times?")
                .setPositiveButton("Yes, reset") { d, _ ->
                    d.dismiss()
                    Prefs.clearAllEditedTimes(this)
                    AlarmScheduler.cancelAll(this)
                    AlarmScheduler.scheduleAll(this)
                    render(preserveScroll = true)
                    toast("Coach times back.")
                }
                .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
                .show()
        })

        content.addView(heading("Test it"))
        content.addView(Button(this).apply {
            text = "TEST ALARM (10 seconds)"
            setPadding(36, 32, 36, 32)
            setOnClickListener {
                AlarmScheduler.scheduleTest(this@MainActivity)
                toast("Lock phone. Alarm in 10 seconds.")
            }
        })

        content.addView(heading("Special access (do once)"))
        content.addView(body("Turn all ON, one by one."))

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
            content.addView(body("3. Full-screen alarm: ON"))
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
        content.addView(body("6. Auto-start: ON if shown."))
        content.addView(bigButton("Open app settings") { openAppDetails() })

        content.addView(body("All ON? Tap TEST ALARM, lock phone."))
        content.addView(body("Version 1.3 - Scroll blink fix"))
    }

    // ---- My voice alarm: record / play / delete ----

    private fun startVoiceRecording() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
            return
        }
        stopVoicePreview()
        val file = Prefs.voiceAlarmFile(this)
        try {
            @Suppress("DEPRECATION")
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setMaxDuration(30_000)
                setOutputFile(file.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        stopVoiceRecording()
                    }
                }
                prepare()
                start()
            }
            voiceRecorder = recorder
            isRecordingVoice = true
            voiceHandler.removeCallbacks(voiceAutoStop)
            voiceHandler.postDelayed(voiceAutoStop, 30_500)
            render(preserveScroll = true)
            toast("Recording... bolo, phir Stop dabao.")
        } catch (e: Exception) {
            try { voiceRecorder?.release() } catch (ignored: Exception) { }
            voiceRecorder = null
            isRecordingVoice = false
            toast("Record nahi hua. Mic allow karo, phir try karo.")
            render(preserveScroll = true)
        }
    }

    private fun stopVoiceRecording() {
        if (!isRecordingVoice) return
        voiceHandler.removeCallbacks(voiceAutoStop)
        var saved = false
        try {
            voiceRecorder?.stop()
            saved = Prefs.hasVoiceAlarm(this)
        } catch (e: Exception) {
            // Max-duration auto-stop already stopped it: keep a real file.
            // Too short / no audio: remove the bad file.
            if (Prefs.voiceAlarmFile(this).length() > 10_000) {
                saved = true
            } else {
                try { Prefs.voiceAlarmFile(this).delete() } catch (ignored: Exception) { }
            }
        }
        try { voiceRecorder?.release() } catch (ignored: Exception) { }
        voiceRecorder = null
        isRecordingVoice = false
        if (saved) {
            Prefs.setUseVoiceAlarm(this, true)
            toast("Voice saved. TEST ALARM dabakar check karo.")
        } else {
            toast("Bahut chhoti recording. Phir record karo.")
        }
        render(preserveScroll = true)
    }

    private fun playVoicePreview() {
        if (!Prefs.hasVoiceAlarm(this)) {
            toast("Pehle voice record karo.")
            return
        }
        stopVoicePreview()
        try {
            voicePreview = MediaPlayer().apply {
                setDataSource(Prefs.voiceAlarmFile(this@MainActivity).absolutePath)
                setOnCompletionListener { stopVoicePreview() }
                prepare()
                start()
            }
        } catch (e: Exception) {
            stopVoicePreview()
            toast("Voice play nahi hua. Phir record karo.")
        }
    }

    private fun stopVoicePreview() {
        try { voicePreview?.stop() } catch (e: Exception) { }
        try { voicePreview?.release() } catch (e: Exception) { }
        voicePreview = null
    }

    private fun deleteVoiceRecording() {
        AlertDialog.Builder(this)
            .setTitle("Delete voice?")
            .setMessage("Normal alarm bajega.")
            .setPositiveButton("Yes, delete") { d, _ ->
                d.dismiss()
                stopVoicePreview()
                try { Prefs.voiceAlarmFile(this).delete() } catch (e: Exception) { }
                render(preserveScroll = true)
                toast("Voice deleted.")
            }
            .setNegativeButton("Cancel") { d, _ -> d.dismiss() }
            .show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 101) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                startVoiceRecording()
            } else {
                toast("Mic allow karo, tabhi voice record hogi.")
            }
        }
    }

    override fun onDestroy() {
        voiceHandler.removeCallbacks(voiceAutoStop)
        if (isRecordingVoice) {
            try { voiceRecorder?.stop() } catch (e: Exception) { }
        }
        try { voiceRecorder?.release() } catch (e: Exception) { }
        voiceRecorder = null
        stopVoicePreview()
        super.onDestroy()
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
            toast("Settings > Apps > Coach Calendar.")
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
