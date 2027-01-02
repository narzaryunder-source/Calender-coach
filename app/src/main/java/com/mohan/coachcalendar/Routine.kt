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
    /** One short line for the Today list. */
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
 * Mohan Scientific Gain System. Starts 1 Jan 2027.
 * Every detail is short: What / How much / Make 1-4.
 * No cocoa. No sugar, honey or jaggery. Cinnamon = taste only.
 * Event ids stay the same, so edited times and alarms keep working.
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

    fun lunchProtein(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Dal"
        Calendar.TUESDAY -> "Rajma"
        Calendar.WEDNESDAY -> "Chana"
        Calendar.THURSDAY -> "Soya"
        Calendar.FRIDAY -> "Egg (or dal)"
        Calendar.SATURDAY -> "Soya (or chicken/fish same day)"
        else -> "Dal"
    }

    fun dinnerProtein(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Soya curry"
        Calendar.TUESDAY -> "Egg curry"
        Calendar.WEDNESDAY -> "Dal"
        Calendar.THURSDAY -> "Chana"
        Calendar.FRIDAY -> "Soya curry"
        Calendar.SATURDAY -> "Dal"
        else -> "Egg curry"
    }

    /** Orange with dinner: Tuesday, Thursday, Saturday. */
    fun isOrangeDay(dayOfWeek: Int): Boolean =
        dayOfWeek == Calendar.TUESDAY ||
            dayOfWeek == Calendar.THURSDAY ||
            dayOfWeek == Calendar.SATURDAY

    /** Title to detail. Detail = What / How much / Do 1-3. */
    fun trainingFor(dayOfWeek: Int): Pair<String, String> = when (dayOfWeek) {
        Calendar.MONDAY -> "Training: Push + Squat" to
            "What: Push + Squat strength.\n" +
            "How much: 60 min. Week 1 easy, 60-70% hard.\n" +
            "Do: 1. Warm up 5 min. 2. Push-ups 3 sets, press 2 sets.\n" +
            "3. Squats 4 sets, calf raises 2 sets."
        Calendar.TUESDAY -> "Training: Zone 2 cardio" to
            "What: Zone 2 steady cardio.\n" +
            "How much: 30-40 min + 5 min easy walk.\n" +
            "Do: 1. Brisk walk / cycle / easy run.\n" +
            "2. Talk test: short sentences OK, singing no."
        Calendar.WEDNESDAY -> "Training: Mobility + stretch" to
            "What: Mobility + flexibility.\n" +
            "How much: 30-45 min, slow, no pain.\n" +
            "Do: 1. Neck, shoulders, spine, hips.\n" +
            "2. Hamstrings, ankles. Slow breathing."
        Calendar.THURSDAY -> "Training: Pull + Squat" to
            "What: Pull + Squat strength.\n" +
            "How much: 60 min. Week 1 easy, 60-70% hard.\n" +
            "Do: 1. Warm up 5 min. 2. Rows 3 sets, pull-up practice 3 sets.\n" +
            "3. Squats 3-4 sets, biceps 2 sets."
        Calendar.FRIDAY -> "Training: HIIT cardio" to
            "What: HIIT intervals, slow start.\n" +
            "How much: Week 1-2: 4 x 2 min hard, 3 min easy.\n" +
            "Do: 1. Warm up 8 min easy. 2. Hard but controlled.\n" +
            "3. Cool down easy. Dizzy = stop."
        Calendar.SATURDAY -> "Training: Mobility + walk" to
            "What: Mobility + Zone 1 walk.\n" +
            "How much: 30-45 min, light only.\n" +
            "Do: 1. Stretch slow. 2. Easy walk, tall posture."
        else -> "Rest day" to
            "What: Sunday rest + photo check.\n" +
            "How much: Same t-shirt, front + side photo.\n" +
            "Do: 1. Rest, family time, light walk.\n" +
            "2. Check buy list: banana, orange, eggs."
    }

    private fun lunchDetail(dayOfWeek: Int): String {
        val proteinQty = when (dayOfWeek) {
            Calendar.THURSDAY -> "Soya 1 mutthi dry, paka 1.5 katori"
            Calendar.FRIDAY -> "Eggs 2 + dal 1 katori (or dal 1.5 katori)"
            Calendar.SATURDAY -> "Soya 1 mutthi dry, or chicken/fish 1 hatheli piece, same-day buy"
            Calendar.TUESDAY -> "Rajma 1 mutthi dry, paka 1.5 katori"
            Calendar.WEDNESDAY -> "Chana 1 mutthi dry, paka 1.5 katori"
            else -> "Dal 1 mutthi dry, paka 1.5 katori"
        }
        val proteinStep = when (dayOfWeek) {
            Calendar.THURSDAY, Calendar.SATURDAY ->
                "Soya: soak hot water 10 min, squeeze, cook with spices."
            Calendar.FRIDAY -> "Boil eggs or make egg curry. No eggs? Dal."
            else -> "Cook ${lunchProtein(dayOfWeek).lowercase()} soft with home spices."
        }
        return "What: Super Veggie + ${lunchProtein(dayOfWeek)} + rice/roti.\n" +
            "How much: Sabzi 2 katori + rice 2.5 katori or roti 4.\n" +
            "Protein: $proteinQty.\n" +
            "Make: 1. Cook home veg in little oil, garlic, jeera.\n" +
            "2. $proteinStep\n" +
            "3. Eat full plate. 4. Walk slow 5 min after."
    }

    private fun dinnerDetail(dayOfWeek: Int): String {
        val proteinQty = when (dayOfWeek) {
            Calendar.MONDAY, Calendar.FRIDAY -> "Soya 1 badi mutthi dry, paka 1.5 katori"
            Calendar.TUESDAY, Calendar.SUNDAY -> "Eggs 2 + dal 1 katori"
            Calendar.THURSDAY -> "Chana 1 mutthi dry, paka 1.5 katori"
            else -> "Dal 1 mutthi dry, paka 1.5 katori"
        }
        val proteinStep = when (dayOfWeek) {
            Calendar.MONDAY, Calendar.FRIDAY ->
                "Soya: soak hot water 10 min, squeeze, cook with spices."
            Calendar.TUESDAY, Calendar.SUNDAY ->
                "Egg curry: eggs + onion, tomato, home spices."
            else -> "Cook soft with garlic, jeera, home spices."
        }
        val fruit = if (isOrangeDay(dayOfWeek)) " + 1 orange" else ""
        return "What: ${dinnerProtein(dayOfWeek)} + rice/roti + veg$fruit.\n" +
            "How much: Sabzi 2 katori + rice 2.5 katori or roti 4.\n" +
            "Protein: $proteinQty.\n" +
            "Make: 1. $proteinStep\n" +
            "2. Eat full plate, slow.\n" +
            "3. No sugar, honey or jaggery."
    }

    /** Full day. Ring = food/exercise only. Wake/study/sleep never ring. */
    fun eventsFor(dayOfWeek: Int): List<RoutineEvent> {
        val (trainingTitle, trainingDetail) = trainingFor(dayOfWeek)
        val isSunday = dayOfWeek == Calendar.SUNDAY
        val events = mutableListOf<RoutineEvent>()

        events += RoutineEvent(
            "wake", "Wake up + sunlight", 6, 30, 6, 45, Category.LIFE, ring = false,
            detail = "What: Wake up + sunlight.\n" +
                "How much: Water 1 glass, sunlight 5-10 min.\n" +
                "Do: 1. Brush teeth. 2. Make bed.",
            what = "What: water + sunlight 5-10 min"
        )
        if (!isSunday) {
            events += RoutineEvent(
                "banana", "Peanuts + water", 6, 45, 7, 0, Category.FOOD, ring = true,
                detail = "What: Peanuts + water before training.\n" +
                    "How much: Peanuts 1 small handful + water 1 glass.\n" +
                    "Do: 1. Eat slow. 2. Train at 7:00 AM.",
                what = "What: peanuts handful + water 1 glass"
            )
        }
        events += RoutineEvent(
            "training", trainingTitle, 7, 0, 8, 0, Category.EXERCISE, ring = !isSunday,
            detail = trainingDetail,
            what = if (isSunday) "What: rest + photo, same t-shirt"
            else "What: train 60 min, tap for plan"
        )
        events += RoutineEvent(
            "breakfast", "Breakfast: Nutty Pudding", 8, 15, 8, 45, Category.FOOD, ring = true,
            detail = "What: Nutty Pudding.\n" +
                "How much: Oats 6 bade chammach + peanuts 1 mutthi + banana 1.\n" +
                "Make: 1. Oats + warm water, wait 5 min.\n" +
                "2. Mix ground peanuts. 3. Cut banana on top.\n" +
                "4. Eat full bowl. No sugar.",
            what = "What: oats 6 chammach + peanuts 1 mutthi + banana 1"
        )
        events += RoutineEvent(
            "lunch", "Lunch: Super Veggie + " +
                if (dayOfWeek == Calendar.SATURDAY) "Soya"
                else lunchProtein(dayOfWeek),
            13, 0, 13, 45, Category.FOOD, ring = true,
            detail = lunchDetail(dayOfWeek),
            what = "What: sabzi 2 katori + ${lunchProtein(dayOfWeek).lowercase()} + rice/roti"
        )
        events += RoutineEvent(
            "snack", "Peanut cinnamon shake", 16, 0, 16, 20, Category.FOOD, ring = true,
            detail = "What: Peanut cinnamon shake.\n" +
                "How much: Peanuts 2 bade chammach + water 1 glass + dalchini 2 chutki.\n" +
                "Make: 1. Blend peanuts + water + cinnamon.\n" +
                "2. Drink fresh. Banana only if extra.\n" +
                "Some days: sattu 4 bade chammach + water 1 glass instead.",
            what = "What: peanuts 2 chammach + dalchini 2 chutki shake"
        )
        events += RoutineEvent(
            "walk", "Zone 1 walk", 17, 30, 18, 0, Category.EXERCISE, ring = true,
            detail = "What: Zone 1 easy walk.\n" +
                "How much: 30 min, talk easily.\n" +
                "Do: 1. Tall posture. 2. No phone scrolling.",
            what = "What: easy walk 30 min"
        )
        events += RoutineEvent(
            "dinner",
            "Dinner: ${dinnerProtein(dayOfWeek)} + rice/roti" +
                (if (isOrangeDay(dayOfWeek)) " + orange" else ""),
            18, 45, 19, 15, Category.FOOD, ring = true,
            detail = dinnerDetail(dayOfWeek),
            what = "What: ${dinnerProtein(dayOfWeek).lowercase()} + rice/roti + veg" +
                (if (isOrangeDay(dayOfWeek)) " + orange 1" else "")
        )
        events += RoutineEvent(
            "study", "Study: Economics", 19, 30, 20, 30, Category.LIFE, ring = false,
            detail = "What: AHSEC Economics study.\n" +
                "How much: 60 min, phone away.\n" +
                "Do: 1. One topic. 2. Write key points.",
            what = "What: Economics 60 min, phone away"
        )
        events += RoutineEvent(
            "winddown", "Wind down", 21, 30, 22, 15, Category.LIFE, ring = false,
            detail = "What: Wind down.\n" +
                "How much: Phone down, brush teeth.\n" +
                "Do: 1. Room cool + dark. 2. Tomorrow clothes ready.",
            what = "What: phone down + brush teeth"
        )
        events += RoutineEvent(
            "sleep", "Sleep", 22, 15, 6, 30, Category.LIFE, ring = false,
            detail = "What: Sleep.\n" +
                "How much: 10:15 PM - 6:30 AM.\n" +
                "Do: 1. Lights off. Muscle grows in sleep.",
            what = "What: sleep 10:15 PM - 6:30 AM"
        )
        return events
    }

    fun ringEventsFor(dayOfWeek: Int): List<RoutineEvent> =
        eventsFor(dayOfWeek).filter { it.ring }
}

/** A routine Mohan made himself. Events repeat every day. */
data class CustomRoutine(
    val id: String,
    val name: String,
    val events: List<RoutineEvent>
)

/**
 * Random Good Routine: varied day, fixed for each date (seed = date).
 * Same short What / How much style, same buy list, no cocoa/sugar.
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
    val wake = slot(6 * 60 + 30, 2)
    val trainingStart = wake + 30
    val training = if (isSunday) "Rest + photo check" else pick(listOf(
        "Push + Squat", "Pull + Squat", "Zone 2 cardio",
        "Mobility + stretch", "Full body strength", "HIIT, easy level",
        "Legs + core", "Zone 1 long walk"
    ))
    val breakfastFood = pick(listOf(
        "Nutty Pudding", "Oats + peanuts + banana", "Oats bowl + peanuts + banana"
    ))
    val lunchFood = pick(listOf(
        "Super Veggie + dal", "Rajma + sabzi", "Chana + salad",
        "Dal + sabzi", "Soya + veg", "Egg curry + sabzi"
    ))
    val shakeFood = pick(listOf(
        "Peanut cinnamon shake", "Peanut shake", "Sattu drink"
    ))
    val dinnerFood = pick(listOf(
        "Soya curry + sabzi", "Dal + sabzi", "Egg curry + veg",
        "Chana + salad", "Rajma + sabzi"
    ))
    val lunch = slot(13 * 60, 2)
    val snack = slot(16 * 60, 2)
    val walk = slot(17 * 60 + 30, 2)
    val dinner = slot(18 * 60 + 45, 1)
    val sleep = slot(22 * 60 + 15, 1)

    val events = mutableListOf<RoutineEvent>()
    events += event("wake", "Wake up + sunlight", wake, 15, Category.LIFE, false,
        "What: Wake up + sunlight.\nHow much: Water 1 glass, sunlight 5-10 min.",
        "What: water + sunlight 5-10 min")
    if (!isSunday) {
        events += event("banana", "Peanuts + water", trainingStart - 15, 15,
            Category.FOOD, true,
            "What: Peanuts + water.\nHow much: Handful + water 1 glass.",
            "What: peanuts handful + water 1 glass")
    }
    events += event("training", "Training: $training", trainingStart, 60,
        Category.EXERCISE, !isSunday,
        "What: $training.\nHow much: 60 min, warm up 5 min. Dizzy = stop.",
        "What: $training, 60 min")
    events += event("breakfast", "Breakfast: $breakfastFood", trainingStart + 75, 30,
        Category.FOOD, true,
        "What: $breakfastFood.\nHow much: Oats 6 bade chammach + peanuts 1 mutthi + banana 1. No sugar.",
        "What: oats 6 chammach + peanuts 1 mutthi + banana 1")
    events += event("lunch", "Lunch: $lunchFood", lunch, 45,
        Category.FOOD, true,
        "What: $lunchFood + rice/roti.\n" +
            "How much: Sabzi 2 katori + rice 2.5 katori or roti 4 + protein 1.5 katori.",
        "What: $lunchFood + rice/roti")
    events += event("snack", shakeFood, snack, 20,
        Category.FOOD, true,
        "What: $shakeFood.\n" +
            "How much: Peanuts 2 bade chammach + dalchini 2 chutki, or sattu 4 bade chammach. No sugar.",
        "What: $shakeFood, no sugar")
    events += event("walk", "Zone 1 walk", walk, 30,
        Category.EXERCISE, true,
        "What: Zone 1 easy walk.\nHow much: 30 min, talk easily.",
        "What: easy walk 30 min")
    events += event("dinner", "Dinner: $dinnerFood", dinner, 30,
        Category.FOOD, true,
        "What: $dinnerFood + rice/roti.\n" +
            "How much: Sabzi 2 katori + rice 2.5 katori or roti 4 + protein 1.5 katori.",
        "What: $dinnerFood + rice/roti")
    events += event("study", "Study: Economics", dinner + 45, 60, Category.LIFE, false,
        "What: Economics study.\nHow much: 60 min, phone away.",
        "What: Economics 60 min, phone away")
    events += event("winddown", "Wind down", sleep - 45, 45, Category.LIFE, false,
        "What: Wind down.\nHow much: Phone down, brush teeth.",
        "What: phone down + brush teeth")
    events += event("sleep", "Sleep", sleep, (wake + 1440 - sleep) % 1440,
        Category.LIFE, false,
        "What: Sleep.\nHow much: About 8 hours. Sleep never rings.",
        "What: sleep about 8 hours")
    return events.sortedBy { it.hour * 60 + it.minute }
}
