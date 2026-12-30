package com.mohan.coachcalendar

import java.util.Calendar

enum class Category { FOOD, EXERCISE, LIFE }

data class RoutineEvent(
    val id: String,
    val title: String,
    val hour: Int,
    val minute: Int,
    val endHour: Int,
    val endMinute: Int,
    val category: Category,
    val ring: Boolean,
    val detail: String,
    /** One short line for the Today list, e.g. "What to eat: oats + peanuts + 1 banana". */
    val what: String = ""
) {
    fun timeLabel(): String = formatTime(hour, minute)
    fun rangeLabel(): String = "${formatTime(hour, minute)} - ${formatTime(endHour, endMinute)}"

    companion object {
        fun formatTime(hour: Int, minute: Int): String {
            val suffix = if (hour >= 12) "PM" else "AM"
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            return String.format("%d:%02d %s", h12, minute, suffix)
        }
    }
}

/**
 * Mohan Scientific Gain System.
 *
 * Simple food, about Rs 1,200/month. Shopping: soya 1 kg, peanuts 1 kg,
 * local plain oats 1 kg, sattu 500 g, small local cocoa (Rs 150 or less),
 * banana 4 at a time (1/day, only in Nutty Pudding), orange 1 pack/week,
 * eggs 6 at a time, 2 times/week. Home rice/roti/dal/vegetables/oil/spices
 * are free and not counted. No fridge: dry food in a closed box, fruit and
 * eggs bought small, cooked food made fresh.
 *
 * Event ids stay the same as before ("banana" = pre-training food,
 * "snack" = evening shake) so edited times, tick boxes and alarms that
 * Mohan already set keep working. Only the words changed.
 */
object Routine {

    fun dayName(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        else -> "Sunday"
    }

    /** Lunch protein rotation. Dal/rajma/chana come from home. */
    fun lunchProtein(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Dal"
        Calendar.TUESDAY -> "Rajma"
        Calendar.WEDNESDAY -> "Chana"
        Calendar.THURSDAY -> "Soya"
        Calendar.FRIDAY -> "Egg (or dal)"
        Calendar.SATURDAY -> "Soya (or chicken/fish, same-day buy)"
        else -> "Dal"
    }

    /** Dinner protein rotation. */
    fun dinnerProtein(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Soya curry"
        Calendar.TUESDAY -> "Egg curry"
        Calendar.WEDNESDAY -> "Dal"
        Calendar.THURSDAY -> "Chana"
        Calendar.FRIDAY -> "Soya curry"
        Calendar.SATURDAY -> "Dal"
        else -> "Egg curry"
    }

    /** Orange days: Tuesday, Thursday, Saturday, with dinner. */
    fun isOrangeDay(dayOfWeek: Int): Boolean =
        dayOfWeek == Calendar.TUESDAY ||
            dayOfWeek == Calendar.THURSDAY ||
            dayOfWeek == Calendar.SATURDAY

    fun trainingFor(dayOfWeek: Int): Pair<String, String> = when (dayOfWeek) {
        Calendar.MONDAY -> "Training: Push + Squat" to
            "What to do: Strength A, 7:00-8:00 AM. Warm up 5 min. Push-ups / bench press 3 sets, " +
            "overhead press 2 sets, squats 4 sets, calf raises 2 sets. Form first, log weight x reps, " +
            "add reps before weight. Week 1 only 60-70% hard."
        Calendar.TUESDAY -> "Training: Zone 2 cardio" to
            "What to do: Zone 2 steady cardio 30-40 min (brisk walk / cycle / easy run). Talk test: " +
            "you can talk in short sentences but not sing. Finish with 5 min easy Zone 1 walk."
        Calendar.WEDNESDAY -> "Training: Mobility + flexibility" to
            "What to do: Stretching and mobility 30-45 min. Neck, shoulders, spine, hips, hamstrings, " +
            "ankles. Slow breathing, no bouncing, no pain. Easy Zone 1 walk if time remains."
        Calendar.THURSDAY -> "Training: Pull + Squat" to
            "What to do: Strength B, 7:00-8:00 AM. Warm up 5 min. Rows 3 sets, lat pulldown / pull-up " +
            "progression 3 sets, squats or Romanian deadlift 3-4 sets, biceps 2 sets. " +
            "Log weight x reps, add a little each week."
        Calendar.FRIDAY -> "Training: HIIT cardio" to
            "What to do: Fast intervals, slow and safe. Warm up easy 8 min. Week 1-2: 4 x 2 min hard " +
            "but controlled, with 3 min easy between. Later weeks 4 x 3 min. Cool down easy. " +
            "Stop if dizzy, chest pain, wheezing or sharp pain."
        Calendar.SATURDAY -> "Training: Mobility + Zone 1" to
            "What to do: Stretching, mobility and an easy Zone 1 walk. Keep it light, recover for " +
            "Monday. Tall posture, slow nose breathing."
        else -> "Rest day" to
            "What to do: Sunday rest. Weigh yourself before breakfast and tell your coach the weight. " +
            "Family time, light walk if you like, check shopping (banana / orange / eggs small buy)."
    }

    private fun lunchRecipe(dayOfWeek: Int): String {
        val proteinLine = when (dayOfWeek) {
            Calendar.THURSDAY ->
                "Soya 40 g dry. Soak in hot water 10 min, squeeze water out, cook with onion, " +
                    "tomato, garlic, ginger and home spices."
            Calendar.FRIDAY ->
                "2-3 eggs, boiled or egg curry. No eggs at home today? Eat dal instead, same portion."
            Calendar.SATURDAY ->
                "Soya 40 g dry (soak, squeeze, cook with home spices). Or chicken/fish about 120 g " +
                    "raw, only if bought and cooked the same day. Never keep it for tomorrow (no fridge)."
            Calendar.TUESDAY ->
                "Rajma from home, about 1.5 cups cooked (about 45 g dry). Cook soft with home spices."
            Calendar.WEDNESDAY ->
                "Chana from home, about 1.5 cups cooked (about 45 g dry). Cook soft with home spices."
            else ->
                "Dal from home, about 1.5 cups cooked (about 45 g dry), with garlic and jeera tadka."
        }
        return "What to eat (${dayName(dayOfWeek)} lunch): Super Veggie + ${lunchProtein(dayOfWeek)} " +
            "+ big rice/roti from home.\n\n" +
            "How to make:\n" +
            "1. Super Veggie: cook home vegetables (gobhi/broccoli if at home, palak/methi, carrot, " +
            "any sabzi) in a little home oil with garlic, ginger and jeera. Add lemon at the end.\n" +
            "2. Protein today: $proteinLine\n" +
            "3. Eat with 4 roti or about 2.5 cups cooked rice. Eat the full portion.\n\n" +
            "After lunch: 5-minute slow walk. Vegetables, rice/roti, dal and spices from home are free."
    }

    private fun dinnerRecipe(dayOfWeek: Int): String {
        val proteinLine = when (dayOfWeek) {
            Calendar.MONDAY, Calendar.FRIDAY ->
                "Soya curry: soya 50 g dry. Soak in hot water 10 min, squeeze water out, cook with " +
                    "onion, tomato, garlic, ginger and home spices."
            Calendar.TUESDAY, Calendar.SUNDAY ->
                "Egg curry or omelette: 3 eggs with onion, tomato and home spices. " +
                    "Buy eggs 6 at a time, 2 times/week, cook fresh."
            Calendar.THURSDAY ->
                "Chana from home, about 1.5 cups cooked (about 45 g dry), cooked soft with home spices."
            else ->
                "Dal from home, about 1.5 cups cooked (about 45 g dry), with garlic and jeera tadka."
        }
        val fruitLine = if (isOrangeDay(dayOfWeek)) {
            "Fruit today: eat 1 orange with or just after dinner. Orange days are Tuesday, Thursday, Saturday."
        } else {
            "Fruit today: no orange today. Orange days are Tuesday, Thursday, Saturday (1 orange with dinner)."
        }
        return "What to eat (${dayName(dayOfWeek)} dinner): ${dinnerProtein(dayOfWeek)} " +
            "+ rice/roti + vegetables from home" +
            (if (isOrangeDay(dayOfWeek)) " + 1 orange" else "") + ".\n\n" +
            "How to make:\n" +
            "1. $proteinLine\n" +
            "2. Eat with 4 roti or about 2.5 cups cooked rice, plus home vegetables or salad.\n" +
            "3. $fruitLine\n\n" +
            "Eat slowly, full portion. Early dinner finishes about 3 hours before sleep. " +
            "No junk food or sugary drinks."
    }

    /** Full routine for a given day. Ring = alarm rings. Sleep/study/wake never ring. */
    fun eventsFor(dayOfWeek: Int): List<RoutineEvent> {
        val (trainingTitle, trainingDetail) = trainingFor(dayOfWeek)
        val isSunday = dayOfWeek == Calendar.SUNDAY
        val events = mutableListOf<RoutineEvent>()

        events += RoutineEvent(
            "wake", "Wake up + sunlight", 6, 30, 6, 45, Category.LIFE, ring = false,
            detail = "What to do: drink water, brush teeth, morning sunlight 5-10 minutes, make bed. " +
                "Same wake time every day, even Sunday. No alarm ring for wake in this app - " +
                "set one phone Clock alarm for 6:30 AM.",
            what = "What to do: water, sunlight, make bed"
        )
        if (!isSunday) {
            events += RoutineEvent(
                "banana", "Peanuts + water (pre-training)", 6, 45, 7, 0, Category.FOOD, ring = true,
                detail = "What to eat: small handful of peanuts (about 10 g) + 1 glass water, " +
                    "15 minutes before training.\n\n" +
                    "How: eat slowly, drink the water, then start training at 7:00 AM.\n\n" +
                    "Note: no banana now. Banana is only 1 per day, in the Nutty Pudding after training. " +
                    "If dizzy during training, stop, sit, eat, tell a parent.",
                what = "What to eat: small peanuts + 1 glass water"
            )
        }
        events += RoutineEvent(
            "training", trainingTitle, 7, 0, 8, 0, Category.EXERCISE, ring = !isSunday,
            detail = trainingDetail,
            what = if (isSunday) "What to do: rest + weigh-in"
            else "What to do: train 7:00-8:00 AM, tap for plan"
        )
        events += RoutineEvent(
            "breakfast", "Breakfast: Nutty Pudding", 8, 15, 8, 45, Category.FOOD, ring = true,
            detail = "What to eat: Nutty Pudding - oats + peanuts + sattu + 1 banana. " +
                "This is your only banana of the day.\n\n" +
                "How to make:\n" +
                "1. Put oats 30 g (about 4 spoons) and sattu 15 g (2 spoons) in a bowl.\n" +
                "2. Add warm water, mix well, wait 5 minutes so it becomes soft like pudding.\n" +
                "3. Mix in ground peanuts 10 g (1 spoon). Grind peanuts dry in a mixer, keep in a closed jar.\n" +
                "4. Cut 1 banana on top. Eat the full bowl.\n\n" +
                "Buy banana 4 at a time, buy again when finishing. No fridge needed.",
            what = "What to eat: oats + peanuts + sattu + 1 banana"
        )
        events += RoutineEvent(
            "lunch", "Lunch: Super Veggie + " +
                if (dayOfWeek == Calendar.SATURDAY) "Soya / chicken-fish"
                else lunchProtein(dayOfWeek),
            13, 0, 13, 45, Category.FOOD, ring = true,
            detail = lunchRecipe(dayOfWeek),
            what = "What to eat: home veg + ${lunchProtein(dayOfWeek).lowercase()} + rice/roti"
        )
        events += RoutineEvent(
            "snack", "Cocoa peanut shake", 16, 0, 16, 20, Category.FOOD, ring = true,
            detail = "What to drink: cocoa peanut shake - peanuts blended with water + cocoa.\n\n" +
                "How to make:\n" +
                "1. Put peanuts 15 g (about 1.5 spoons) in a mixer with 1 big glass water.\n" +
                "2. Add cocoa powder 1 teaspoon. Blend till smooth.\n" +
                "3. Drink it fresh. Do not keep it for later (no fridge).\n\n" +
                "Cocoa: buy only a small local pack, Rs 150 or less. No cocoa at home? " +
                "Drink plain peanut shake, it is still good. Take a posture and eye break too.",
            what = "What to drink: peanuts + water + cocoa 1 tsp, blended"
        )
        events += RoutineEvent(
            "walk", "Zone 1 walk", 17, 30, 18, 0, Category.EXERCISE, ring = true,
            detail = "What to do: easy Zone 1 walk 20-30 minutes. You can talk easily. " +
                "Tall posture, slow nose breathing, no phone scrolling. Easy daily movement " +
                "is the base of this routine.",
            what = "What to do: easy walk 20-30 min"
        )
        events += RoutineEvent(
            "dinner",
            "Dinner: ${dinnerProtein(dayOfWeek)} + rice/roti" +
                (if (isOrangeDay(dayOfWeek)) " + orange" else ""),
            18, 45, 19, 15, Category.FOOD, ring = true,
            detail = dinnerRecipe(dayOfWeek),
            what = "What to eat: ${dinnerProtein(dayOfWeek).lowercase()} + rice/roti + veg" +
                (if (isOrangeDay(dayOfWeek)) " + 1 orange" else "")
        )
        events += RoutineEvent(
            "study", "Study", 19, 30, 20, 30, Category.LIFE, ring = false,
            detail = "What to do: study 1 hour. Phone away, one topic, write key points. No ring for study.",
            what = "What to do: study 1 hour, phone away"
        )
        events += RoutineEvent(
            "winddown", "Wind down", 21, 30, 22, 15, Category.LIFE, ring = false,
            detail = "What to do: phone down, brush + floss, room cool and dark, lay out tomorrow's " +
                "clothes. Keep peanuts and water ready for morning. No ring for wind-down.",
            what = "What to do: phone down, brush, get ready for sleep"
        )
        events += RoutineEvent(
            "sleep", "Sleep", 22, 15, 6, 30, Category.LIFE, ring = false,
            detail = "What to do: sleep 10:15 PM to 6:30 AM (8h 15m). Muscle grows in sleep. " +
                "No alarm ring for sleep - coach order.",
            what = "What to do: sleep 10:15 PM - 6:30 AM"
        )
        return events
    }

    fun ringEventsFor(dayOfWeek: Int): List<RoutineEvent> =
        eventsFor(dayOfWeek).filter { it.ring }

    /** Weekly lunch / dinner / orange rotation, for the shopping screen. */
    fun weeklyRotationLines(): List<String> =
        listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
            Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        ).map { day ->
            "${dayName(day)}: lunch ${lunchProtein(day)}, dinner ${dinnerProtein(day)}" +
                if (isOrangeDay(day)) ", 1 orange with dinner" else ""
        }
}

/** A routine Mohan made himself. Events repeat every day. */
data class CustomRoutine(
    val id: String,
    val name: String,
    val events: List<RoutineEvent>
)

/**
 * Random Good Routine: healthy varied day, but fixed for each date.
 * Seed is the date, so opening the app again never changes today's plan.
 * Event ids match the scientific routine, so edited times still apply.
 * Food stays inside the same simple shopping list.
 */
fun randomEventsFor(date: Calendar): List<RoutineEvent> {
    val seed = date.get(Calendar.YEAR) * 10000L +
        (date.get(Calendar.MONTH) + 1) * 100L +
        date.get(Calendar.DAY_OF_MONTH)
    val rnd = kotlin.random.Random(seed)
    fun pick(options: List<String>): String = options[rnd.nextInt(options.size)]
    fun slot(baseMinutes: Int, spreadSteps: Int): Int =
        baseMinutes + rnd.nextInt(-spreadSteps, spreadSteps + 1) * 15
    fun event(
        id: String, title: String, startMin: Int, durationMin: Int,
        category: Category, ring: Boolean, detail: String, what: String
    ): RoutineEvent {
        val end = (startMin + durationMin) % 1440
        return RoutineEvent(
            id, title, startMin / 60, startMin % 60,
            end / 60, end % 60, category, ring, detail, what
        )
    }

    val isSunday = date.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
    val wake = slot(6 * 60 + 30, 2)              // 6:00 - 7:00 AM
    val trainingStart = wake + 30
    val training = if (isSunday) "Rest + easy walk" else pick(listOf(
        "Push + Squat strength", "Pull + Squat strength", "Zone 2 cardio",
        "Mobility + flexibility", "Full body strength", "HIIT cardio (easy level)",
        "Legs + core strength", "Zone 1 long walk"
    ))
    val breakfastFood = pick(listOf(
        "Nutty Pudding (oats, peanuts, sattu, 1 banana)",
        "Oats porridge + peanuts + 1 banana",
        "Sattu + oats bowl + peanuts + 1 banana"
    ))
    val lunchFood = pick(listOf(
        "Super Veggie + dal + rice",
        "Rajma + sabzi + roti",
        "Chana curry + salad + rice",
        "Dal + mixed sabzi + roti",
        "Soya curry + vegetables + rice",
        "Egg curry + sabzi + roti"
    ))
    val shakeFood = pick(listOf(
        "Cocoa peanut shake", "Plain peanut shake",
        "Sattu drink + small peanuts"
    ))
    val dinnerFood = pick(listOf(
        "Soya curry + roti + sabzi", "Dal + sabzi + rice",
        "Egg curry + vegetables + roti",
        "Chana + salad + rice", "Rajma + sabzi + roti"
    ))
    val lunch = slot(13 * 60, 2)                 // 12:30 - 1:30 PM
    val snack = slot(16 * 60, 2)                 // 3:30 - 4:30 PM
    val walk = slot(17 * 60 + 30, 2)             // 5:00 - 6:00 PM
    val dinner = slot(18 * 60 + 45, 1)           // 6:30 - 7:00 PM
    val sleep = slot(22 * 60 + 15, 1)            // 10:00 - 10:30 PM

    val events = mutableListOf<RoutineEvent>()
    events += event("wake", "Wake up + sunlight", wake, 15, Category.LIFE, false,
        "What to do: water, brush teeth, morning sunlight 5-10 minutes, make bed.",
        "What to do: water, sunlight, make bed")
    if (!isSunday) {
        events += event("banana", "Peanuts + water (pre-training)", trainingStart - 15, 15,
            Category.FOOD, true,
            "What to eat: small handful of peanuts (about 10 g) + 1 glass water before training. " +
                "Banana is only in breakfast, 1 per day.",
            "What to eat: small peanuts + 1 glass water")
    }
    events += event("training", "Training: $training", trainingStart, 60,
        Category.EXERCISE, !isSunday,
        "What to do: $training. Warm up 5 minutes, form first, stop if dizzy or sharp pain. " +
            "Week 1 keep it easy.",
        "What to do: $training")
    events += event("breakfast", "Breakfast: $breakfastFood", trainingStart + 75, 30,
        Category.FOOD, true,
        "What to eat: $breakfastFood. Eat full portion, made fresh (no fridge). " +
            "Only 1 banana today, in this breakfast.",
        "What to eat: $breakfastFood")
    events += event("lunch", "Lunch: $lunchFood", lunch, 45,
        Category.FOOD, true,
        "What to eat: $lunchFood. Add salad/vegetables from home. 5-minute walk after lunch.",
        "What to eat: $lunchFood")
    events += event("snack", shakeFood, snack, 20,
        Category.FOOD, true,
        "What to drink: $shakeFood, made fresh. Peanuts blended with water, " +
            "cocoa 1 teaspoon if you have it. Water + posture break.",
        "What to drink: $shakeFood")
    events += event("walk", "Zone 1 walk", walk, 30,
        Category.EXERCISE, true,
        "What to do: easy walk 20-30 minutes. You can talk easily. Tall posture, slow breathing.",
        "What to do: easy walk 20-30 min")
    events += event("dinner", "Dinner: $dinnerFood", dinner, 30,
        Category.FOOD, true,
        "What to eat: $dinnerFood. Eat slowly, full portion. " +
            "No junk or sugary drinks. Dinner finishes well before sleep.",
        "What to eat: $dinnerFood")
    events += event("study", "Study", dinner + 45, 60, Category.LIFE, false,
        "What to do: study session. Phone away, one topic, write key points.",
        "What to do: study, phone away")
    events += event("winddown", "Wind down", sleep - 45, 45, Category.LIFE, false,
        "What to do: phone down, brush + floss, room cool and dark, lay out tomorrow's clothes.",
        "What to do: phone down, brush, get ready for sleep")
    events += event("sleep", "Sleep", sleep, (wake + 1440 - sleep) % 1440,
        Category.LIFE, false,
        "What to do: sleep well. Muscle grows in sleep. Sleep never rings.",
        "What to do: sleep well")
    return events.sortedBy { it.hour * 60 + it.minute }
}
