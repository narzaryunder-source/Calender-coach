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
    val detail: String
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

object Routine {

    fun trainingFor(dayOfWeek: Int): Pair<String, String> = when (dayOfWeek) {
        Calendar.MONDAY -> "Training: Push + Squat" to
            "Strength A (7:00-8:00 AM). Warm up 5 min. Push-ups / bench press 3 sets, overhead press 2 sets, " +
            "squats 4 sets, calf raises 2 sets. Form first, log weight x reps, add reps before weight. " +
            "Week 1 only 60-70% hard."
        Calendar.TUESDAY -> "Training: Cardio Zone 2" to
            "Zone 2 steady cardio 30-40 min (brisk walk incline / cycle / easy run). Talk test: you can talk " +
            "in short sentences but not sing. Bryan Johnson style: lots of easy aerobic base. Finish with 5 min Zone 1."
        Calendar.WEDNESDAY -> "Training: Mobility + Flexibility" to
            "Stretching, mobility, flexibility 30-45 min. Neck, shoulders, spine, hips, hamstrings, ankles. " +
            "Slow breathing, no bouncing, no pain. Easy Zone 1 walk if time remains."
        Calendar.THURSDAY -> "Training: Pull + Squat" to
            "Strength B (7:00-8:00 AM). Warm up 5 min. Rows 3 sets, lat pulldown / pull-up progression 3 sets, " +
            "squats or Romanian deadlift 3-4 sets, biceps 2 sets. Log weight x reps, progressive overload."
        Calendar.FRIDAY -> "Training: HIIT Cardio (VO2)" to
            "High-intensity intervals, teen-safe gradual. Warm up Zone 1 8 min. Week 1-2: 4 x 2 min hard-controlled " +
            "(Zone 4, RPE 8/10) with 3 min easy between. Later weeks 4 x 3 min. Cool down Zone 1. " +
            "Stop if dizzy, chest pain, wheezing or sharp pain."
        Calendar.SATURDAY -> "Training: Mobility + Zone 1" to
            "Stretching, mobility, flexibility + easy Zone 1 walk. Keep it light, recover for Monday. " +
            "Posture work and slow nose breathing."
        else -> "Rest Day" to
            "Sunday rest. Weekly weigh-in before breakfast, family/social + learning time, grocery fresh-buy check " +
            "(no fridge: small fresh buys only). Tell your coach your weight."
    }

    /** Full routine for a given day. Ring = alarm rings. Sleep/study/wake never ring. */
    fun eventsFor(dayOfWeek: Int): List<RoutineEvent> {
        val (trainingTitle, trainingDetail) = trainingFor(dayOfWeek)
        val isSunday = dayOfWeek == Calendar.SUNDAY
        val events = mutableListOf<RoutineEvent>()

        events += RoutineEvent(
            "wake", "Wake up + sunlight", 6, 30, 6, 45, Category.LIFE, ring = false,
            detail = "Water, brush teeth, morning sunlight 5-10 minutes, make bed. Same wake time every day, even Sunday. " +
                "No alarm ring for wake in this app - set one phone Clock alarm for 6:30 AM."
        )
        if (!isSunday) {
            events += RoutineEvent(
                "banana", "Banana + water (pre-training)", 6, 45, 7, 0, Category.FOOD, ring = true,
                detail = "1 banana + 1 glass water before training. Keep banana ready at night. " +
                    "If dizzy during training, stop, sit, eat, tell a parent."
            )
        }
        events += RoutineEvent(
            "training", trainingTitle, 7, 0, 8, 0, Category.EXERCISE, ring = !isSunday,
            detail = trainingDetail
        )
        events += RoutineEvent(
            "breakfast", "Breakfast: Nutty Pudding", 8, 15, 8, 45, Category.FOOD, ring = true,
            detail = "Budget Nutty Pudding, big skinny portion (~650 kcal): oats 50 g, ground peanuts 40 g, " +
                "1 banana, milk powder 15 g mixed fresh in water (or fresh milk bought same day), flax seeds 5 g, " +
                "cocoa/cinnamon if at home. Mix oats + milk, stir in peanut powder, seeds, sliced banana. Eat full portion."
        )
        events += RoutineEvent(
            "lunch", "Lunch: Super Veggie", 13, 0, 13, 45, Category.FOOD, ring = true,
            detail = "Budget Super Veggie: gobhi/broccoli if at home, palak/methi, carrot, garlic, ginger, lemon, jeera, " +
                "home oil, cooked dal 45 g dry + soya 30 g dry for protein. Plus rotating side: dal/rajma/chana/egg + " +
                "4 roti or 2.5 cups cooked rice. Vegetables from home are free in budget. 5-minute walk after lunch, " +
                "sun protection if going out in strong sun."
        )
        events += RoutineEvent(
            "snack", "Skinny snack", 16, 0, 16, 20, Category.FOOD, ring = true,
            detail = "Rotating skinny snack, made fresh (no fridge): sattu 50 g drink + peanuts 20 g + banana, OR " +
                "milk-peanut shake, OR peanut-banana, OR chana 1.5 cups + peanuts. Water + posture/eye break."
        )
        events += RoutineEvent(
            "walk", "Zone 1 walk", 17, 30, 18, 0, Category.EXERCISE, ring = true,
            detail = "Easy Zone 1 walk 20-30 min. You can talk easily. Tall posture, slow nose breathing, no phone scrolling. " +
                "Daily easy movement is the Bryan Johnson longevity base."
        )
        events += RoutineEvent(
            "dinner", "Dinner (early)", 18, 45, 19, 15, Category.FOOD, ring = true,
            detail = "Big dinner, rotating: soya curry 50-60 g dry soya, OR egg curry/omelette, OR dal/chana/rajma, " +
                "OR chicken/fish 120 g raw bought and cooked same day. Plus 4 roti or 2.5 cups cooked rice + vegetables/salad. " +
                "Eat slowly, full portion. No smoking/vaping/alcohol, less junk and sugary drinks. " +
                "Dinner finishes about 3 hours before sleep."
        )
        events += RoutineEvent(
            "study", "Economics study", 19, 30, 20, 30, Category.LIFE, ring = false,
            detail = "AHSEC Class XII Economics study session. Phone away, one topic, write key points."
        )
        events += RoutineEvent(
            "winddown", "Wind down", 21, 30, 22, 15, Category.LIFE, ring = false,
            detail = "Phone down, brush + floss, room cool and dark, lay out tomorrow's clothes and banana. No ring for wind-down."
        )
        events += RoutineEvent(
            "sleep", "Sleep", 22, 15, 6, 30, Category.LIFE, ring = false,
            detail = "Sleep 10:15 PM to 6:30 AM (8h 15m). Muscle grows in sleep. No alarm ring for sleep - coach order."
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
 * Random Good Routine: healthy varied day, but fixed for each date.
 * Seed is the date, so opening the app again never changes today's plan.
 * Event ids match the scientific routine, so edited times still apply.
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
        category: Category, ring: Boolean, detail: String
    ): RoutineEvent {
        val end = (startMin + durationMin) % 1440
        return RoutineEvent(
            id, title, startMin / 60, startMin % 60,
            end / 60, end % 60, category, ring, detail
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
        "Nutty Pudding (oats, peanuts, banana)",
        "Egg omelette + roti + banana",
        "Sattu shake + peanuts + fruit",
        "Oats porridge + milk + peanuts",
        "Boiled eggs + oats + seasonal fruit"
    ))
    val lunchFood = pick(listOf(
        "Super Veggie + dal + rice",
        "Rajma + sabzi + roti",
        "Chana curry + salad + rice",
        "Dal + mixed sabzi + roti",
        "Soya curry + vegetables + rice",
        "Egg curry + sabzi + roti"
    ))
    val snackFood = pick(listOf(
        "Sattu drink + banana", "Peanuts + seasonal fruit",
        "Roasted chana + peanuts", "Peanut-banana shake",
        "Boiled egg + fruit"
    ))
    val dinnerFood = pick(listOf(
        "Soya curry + roti + sabzi", "Dal + sabzi + rice",
        "Chicken curry + roti (cooked fresh)",
        "Egg curry + vegetables + roti",
        "Rajma + salad + rice", "Fish curry + rice (cooked fresh)"
    ))
    val lunch = slot(13 * 60, 2)                 // 12:30 - 1:30 PM
    val snack = slot(16 * 60, 2)                 // 3:30 - 4:30 PM
    val walk = slot(17 * 60 + 30, 2)             // 5:00 - 6:00 PM
    val dinner = slot(18 * 60 + 45, 1)           // 6:30 - 7:00 PM
    val sleep = slot(22 * 60 + 15, 1)            // 10:00 - 10:30 PM

    val events = mutableListOf<RoutineEvent>()
    events += event("wake", "Wake up + sunlight", wake, 15, Category.LIFE, false,
        "Water, brush teeth, morning sunlight 5-10 minutes, make bed.")
    if (!isSunday) {
        events += event("banana", "Banana + water (pre-training)", trainingStart - 15, 15,
            Category.FOOD, true, "1 banana + 1 glass water before training.")
    }
    events += event("training", "Training: $training", trainingStart, 60,
        Category.EXERCISE, !isSunday,
        "Random Good Routine training for today: $training. Warm up 5 minutes, " +
            "form first, stop if dizzy or sharp pain. Week 1 keep it easy.")
    events += event("breakfast", "Breakfast: $breakfastFood", trainingStart + 75, 30,
        Category.FOOD, true,
        "Big breakfast for healthy gain: $breakfastFood. Eat full portion, made fresh (no fridge).")
    events += event("lunch", "Lunch: $lunchFood", lunch, 45,
        Category.FOOD, true,
        "Big lunch: $lunchFood. Add salad/vegetables from home. 5-minute walk after lunch.")
    events += event("snack", "Snack: $snackFood", snack, 20,
        Category.FOOD, true, "Skinny snack: $snackFood. Water + posture break.")
    events += event("walk", "Zone 1 walk", walk, 30,
        Category.EXERCISE, true,
        "Easy walk 20-30 minutes. You can talk easily. Tall posture, slow breathing.")
    events += event("dinner", "Dinner: $dinnerFood", dinner, 30,
        Category.FOOD, true,
        "Early big dinner: $dinnerFood. Eat slowly, full portion. " +
            "No junk or sugary drinks. Dinner finishes well before sleep.")
    events += event("study", "Study", dinner + 45, 60, Category.LIFE, false,
        "Study session. Phone away, one topic, write key points.")
    events += event("winddown", "Wind down", sleep - 45, 45, Category.LIFE, false,
        "Phone down, brush + floss, room cool and dark, lay out tomorrow's clothes.")
    events += event("sleep", "Sleep", sleep, (wake + 1440 - sleep) % 1440,
        Category.LIFE, false, "Sleep well. Muscle grows in sleep. Sleep never rings.")
    return events.sortedBy { it.hour * 60 + it.minute }
}
