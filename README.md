# Coach Calendar — Android Alarm App for Mohan

A calendar that **rings like a clock** for exercise and food only.
Sleep, study, wind-down and wake-up never ring. Not just a notification:
a full-screen alarm screen with looping alarm tone, vibration, big
**DONE, COACH** button and optional 5-minute snooze.

Original code and design, inspired by calendar-app features (today / week /
month views, events). No Google code, assets or trademarks.

## Routine preloaded (January 2027 coach schedule)

| Time | Event | Rings? |
|---|---|---|
| 6:30 AM | Wake up + sunlight | No |
| 6:45 AM | Banana + water (pre-training, Mon–Sat) | **Yes — food** |
| 7:00–8:00 AM | Training (see weekly split) | **Yes — exercise** |
| 8:15 AM | Breakfast: Nutty Pudding (oats 50 g, peanuts 40 g, banana, milk powder 15 g, flax 5 g) | **Yes — food** |
| 1:00 PM | Lunch: Super Veggie + rotating dal/rajma/chana/egg + 4 roti / 2.5 cups rice | **Yes — food** |
| 4:00 PM | Skinny snack (sattu / peanuts / banana / chana rotation) | **Yes — food** |
| 5:30 PM | Zone 1 walk | **Yes — exercise** |
| 6:45 PM | Dinner (soya 50–60 g / egg / dal / chana / chicken-fish + roti/rice + veg) | **Yes — food** |
| 7:30 PM | Economics study | No |
| 9:30 PM | Wind down (brush + floss, phone down) | No |
| 10:15 PM | Sleep | **Never** |

Weekly training split: **Mon** Push+Squat, **Tue** Zone 2 cardio,
**Wed** mobility/flexibility, **Thu** Pull+Squat, **Fri** HIIT cardio
(VO2 intervals, gradual), **Sat** mobility+Zone 1, **Sun** rest + weigh-in.

Targets: 3,300–3,600 kcal/day, 115–130 g protein/day, gain 0.25–0.5 kg/week.
Budget ₹1,200/month special foods, home vegetables free, no fridge
(cook fresh, small same-day buys). Teen-safe: no supplements, no fasting.

## Features

- Today schedule with check-off boxes (saved per day)
- **Routines tab** (routine picker):
  - **Mohan Scientific Gain System** — SPECIAL, coach recommended, default.
    The original scientific routine above, unchanged
  - **Random Good Routine** — good healthy variety: different training and
    food each day, fixed for that date (seeded by date, so it never changes
    during the day), new variety tomorrow
  - **+ Add your own routine** — name your routine, add events one by one
    (name, time picker, Food / Exercise / Other, alarm rings yes/no),
    delete events, save and use it. Saved on the phone; you can make many
    own routines, pick any of them, or delete them. Food/Exercise events
    with rings ON ring like coach alarms; Other never rings
  - Selected routine name shows on the Today screen; Today, Week and alarms
    all follow the selected routine. Start date, date picker, edit
    time/reset and Special Access work the same for every routine
- Date picker: tap the date title or **Pick date** button to jump to any day
  (Prev / Next / Today buttons still there)
- Edit event times: long-press an event, or **Edit time** inside its detail,
  pick a new start time. It applies every day, duration stays the same, and
  the alarm reschedules to the new time. **Settings → Reset times to coach
  default** restores the original routine times
- Routine start date: **Settings → Routine start date → Pick start date**
  (default 1 January 2027). Alarms never ring before the start date; the
  first alarms are set for that day and then continue auto every day, even
  after day 30, until turned off in Settings. Today screen shows
  "Starts on … - X days to go", "Day X of 30", or "30 days complete"
- Week view and month calendar view, tap any day to open it
- Event detail: food quantities/recipes and training instructions
- Exact alarms (`AlarmManager.setAlarmClock`) for food + exercise only
- Full-screen `AlarmActivity`: looping alarm tone on alarm stream,
  vibration, big Done button, 5-minute snooze, back button does not dismiss
- Full-screen-intent notification for locked/background launch (Android 14+)
- `BootReceiver`: alarms reschedule after reboot, app update, time change
- Settings: ring on/off per category (food / exercise), test alarm
  (rings in 10 seconds), exact-alarm permission shortcut
- Kotlin, Android Views (no Compose), minSdk 26, targetSdk 34, no libraries
  beyond Kotlin stdlib

## Build and install

### Option A — Android Studio (easiest)
1. Install Android Studio, open this folder (`coach-calendar-android`).
2. Let Gradle sync (it downloads Gradle 8.7, Android Gradle Plugin 8.5.2,
   Kotlin 1.9.24 and SDK 34 if needed). If Android Studio asks about the
   Gradle wrapper, accept / let it generate `gradlew`.
3. Connect phone with USB debugging, press **Run**, or
   **Build → Build APK(s)** and install
   `app/build/outputs/apk/debug/app-debug.apk` on the phone.

### Option B — Command line
Needs JDK 17 and Android SDK (platform 34, build-tools 34) with
`ANDROID_HOME` set and `local.properties` containing `sdk.dir=...`:

```bash
gradle wrapper --gradle-version 8.7   # once, if gradlew is missing
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Release build: `./gradlew assembleRelease` (unsigned unless you add a
signing config; debug APK is fine for personal use).

## First-time permission setup on the phone (important)

Open app → **Settings** tab → **Special access (do once)**. Turn all ON:

1. **Exact alarms** — tap button, allow "Alarms & reminders" (Android 12+).
2. **Notifications** — ON, with sound.
3. **Full-screen alarm** — allowed (Android 14+; older Android does not need it).
4. **Battery unrestricted** — allow, so phone does not kill alarms
   (critical on Xiaomi, Vivo, Oppo, Realme, Samsung).
5. **Display over other apps** — allow, so alarm screen can open.
6. **Auto-start** — some phones need Auto-start ON; button opens app settings.

Each item shows simple **ON / OFF** status in the app. When all show ON,
tap **TEST ALARM**, lock the phone, confirm it rings full-screen.
Also set one phone Clock alarm for 6:30 AM wake-up (this app
intentionally does not ring for wake/sleep).

## Push to GitHub

Mohan's repository: **narzaryunder-source/Calender-coach**
(https://github.com/narzaryunder-source/Calender-coach — note the spelling
"Calender", public, currently empty).

```bash
cd coach-calendar-android
git init
git add .
git commit -m "Coach Calendar Android alarm app v1"
git branch -M main
git remote add origin https://github.com/narzaryunder-source/Calender-coach.git
git push -u origin main
```

Or in Android Studio: **VCS → Share Project on GitHub** and select the
`Calender-coach` repository.

## Project structure

```
app/src/main/java/com/mohan/coachcalendar/
  MainActivity.kt     Today / Week / Month / Routines / Settings UI (programmatic Views)
  Routine.kt          Scientific routine, training split, Random Good Routine, custom routine type
  AlarmScheduler.kt   Exact alarms, snooze, test alarm
  AlarmReceiver.kt    Full-screen intent notification + reschedule
  AlarmActivity.kt    Ringing screen: tone, vibration, Done/Snooze
  BootReceiver.kt     Reschedule after reboot/update/time change
  Prefs.kt            Check-off, ring toggles, selected + own routines (SharedPreferences JSON)
```
