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
