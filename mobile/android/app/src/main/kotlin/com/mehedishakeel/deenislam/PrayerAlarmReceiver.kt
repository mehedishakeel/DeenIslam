package com.mehedishakeel.deenislam

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

class PrayerAlarmReceiver : BroadcastReceiver() {
    companion object {
        const val CHANNEL_ID = "deenislam_prayer_alarm_v2"
        const val PREFS_NAME = "DeenIslamAlarmPrefs"
        const val KEY_SAVED_ALARMS = "saved_alarms_json"

        const val EXTRA_ID = "alarm_id"
        const val EXTRA_TITLE = "alarm_title"
        const val EXTRA_BODY = "alarm_body"
        const val EXTRA_TRIGGER_MILLIS = "alarm_trigger_millis"
        const val EXTRA_REPEAT_DAILY = "alarm_repeat_daily"
        const val EXTRA_WAQT_KEY = "alarm_waqt_key"
        const val EXTRA_OFFSET_MINUTES = "alarm_offset_minutes"
        const val EXTRA_PRE_MINUTES = "alarm_pre_minutes"

        private const val ONE_DAY_MILLIS = 86_400_000L

        private fun dtr(deg: Double) = deg * Math.PI / 180.0
        private fun rtd(rad: Double) = rad * 180.0 / Math.PI
        private fun fixAngle(a: Double): Double {
            val res = a - 360.0 * floor(a / 360.0)
            return if (res < 0) res + 360.0 else res
        }
        private fun fixHour(a: Double): Double {
            val res = a - 24.0 * floor(a / 24.0)
            return if (res < 0) res + 24.0 else res
        }
        private fun julianDate(year: Int, month: Int, day: Int): Double {
            var y = year
            var m = month
            if (m <= 2) {
                y -= 1
                m += 12
            }
            val a = floor(y / 100.0)
            val b = 2.0 - a + floor(a / 4.0)
            return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
        }
        private fun sunPosition(jd: Double): Pair<Double, Double> {
            val d = jd - 2451545.0
            val g = fixAngle(357.529 + 0.98560028 * d)
            val q = fixAngle(280.459 + 0.98564736 * d)
            val l = fixAngle(q + 1.915 * sin(dtr(g)) + 0.020 * sin(dtr(2 * g)))
            val e = 23.439 - 0.00000036 * d
            val ra = rtd(atan2(cos(dtr(e)) * sin(dtr(l)), cos(dtr(l)))) / 15.0
            val eqt = q / 15.0 - fixHour(ra)
            val decl = rtd(asin(sin(dtr(e)) * sin(dtr(l))))
            return Pair(decl, eqt)
        }
        private fun midDay(jdBase: Double, timeHours: Double): Double {
            val (_, eqt) = sunPosition(jdBase + timeHours / 24.0)
            return fixHour(12.0 - eqt)
        }
        private fun sunAngleTime(jdBase: Double, lat: Double, angle: Double, timeHours: Double, ccw: Boolean): Double {
            val (decl, _) = sunPosition(jdBase + timeHours / 24.0)
            val noon = midDay(jdBase, timeHours)
            val num = -sin(dtr(angle)) - sin(dtr(decl)) * sin(dtr(lat))
            val den = cos(dtr(decl)) * cos(dtr(lat))
            val cosHa = (num / den).coerceIn(-1.0, 1.0)
            val ha = rtd(acos(cosHa)) / 15.0
            return noon + if (ccw) -ha else ha
        }
        private fun asrTime(jdBase: Double, lat: Double, factor: Double, timeHours: Double): Double {
            val (decl, _) = sunPosition(jdBase + timeHours / 24.0)
            val altRad = atan(1.0 / (factor + tan(dtr(abs(lat - decl)))))
            val noon = midDay(jdBase, timeHours)
            val num = sin(altRad) - sin(dtr(decl)) * sin(dtr(lat))
            val den = cos(dtr(decl)) * cos(dtr(lat))
            val cosHa = (num / den).coerceIn(-1.0, 1.0)
            val ha = rtd(acos(cosHa)) / 15.0
            return noon + ha
        }

        /** Compute exact seasonal solar trigger timestamp for a Bangladesh waqt on a calendar day. */
        fun computeSolarTriggerMillis(
            calDate: Calendar,
            waqtKey: String,
            offsetMinutes: Int,
            preMinutes: Int
        ): Long? {
            if (waqtKey.isEmpty()) return null
            val dhakaLat = 23.8103
            val dhakaLng = 90.4125
            val bdTz = 6.0
            val year = calDate.get(Calendar.YEAR)
            val month = calDate.get(Calendar.MONTH) + 1
            val day = calDate.get(Calendar.DAY_OF_MONTH)
            val jdBase = julianDate(year, month, day) - dhakaLng / 360.0

            val rawHours = when (waqtKey) {
                "imsak", "fajr" -> {
                    val h1 = sunAngleTime(jdBase, dhakaLat, 18.0, 5.0, true)
                    sunAngleTime(jdBase, dhakaLat, 18.0, h1, true)
                }
                "dhuhr" -> {
                    val h1 = midDay(jdBase, 12.0)
                    midDay(jdBase, h1)
                }
                "asr" -> {
                    val h1 = asrTime(jdBase, dhakaLat, 2.0, 15.0)
                    asrTime(jdBase, dhakaLat, 2.0, h1)
                }
                "maghrib" -> {
                    val h1 = sunAngleTime(jdBase, dhakaLat, 0.833, 18.0, false)
                    sunAngleTime(jdBase, dhakaLat, 0.833, h1, false)
                }
                "isha" -> {
                    val h1 = sunAngleTime(jdBase, dhakaLat, 18.0, 19.0, false)
                    sunAngleTime(jdBase, dhakaLat, 18.0, h1, false)
                }
                else -> return null
            }

            val extraOffset = when (waqtKey) {
                "imsak" -> offsetMinutes - 10
                "dhuhr" -> offsetMinutes + 1
                else -> offsetMinutes
            }

            val localHours = fixHour(rawHours + bdTz - dhakaLng / 15.0)
            var totalMins = Math.round(localHours * 60.0 + extraOffset - preMinutes).toInt() % (24 * 60)
            if (totalMins < 0) totalMins += 24 * 60

            val target = (calDate.clone() as Calendar).apply {
                timeZone = TimeZone.getTimeZone("Asia/Dhaka")
                set(Calendar.HOUR_OF_DAY, totalMins / 60)
                set(Calendar.MINUTE, totalMins % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return target.timeInMillis
        }

        fun nextSolarTriggerMillis(
            waqtKey: String,
            offsetMinutes: Int,
            preMinutes: Int,
            fallbackPrevTrigger: Long
        ): Long {
            val now = System.currentTimeMillis()
            if (waqtKey.isNotEmpty()) {
                val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka"))
                for (daysAhead in 0..2) {
                    val candidateCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, daysAhead) }
                    val candidate = computeSolarTriggerMillis(candidateCal, waqtKey, offsetMinutes, preMinutes)
                    if (candidate != null && candidate > now + 30_000L) {
                        return candidate
                    }
                }
            }
            var nextTrigger = fallbackPrevTrigger + ONE_DAY_MILLIS
            while (nextTrigger <= now) {
                nextTrigger += ONE_DAY_MILLIS
            }
            return nextTrigger
        }

        fun saveAlarmEntry(
            context: Context,
            id: Int,
            triggerAtMillis: Long,
            title: String,
            body: String,
            repeatDaily: Boolean,
            waqtKey: String = "",
            offsetMinutes: Int = 0,
            preMinutes: Int = 0
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                JSONArray(prefs.getString(KEY_SAVED_ALARMS, "[]") ?: "[]")
            } catch (_: Exception) {
                JSONArray()
            }

            val updated = JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optInt("id", -1) != id) {
                    updated.put(obj)
                }
            }

            updated.put(
                JSONObject().apply {
                    put("id", id)
                    put("triggerAtMillis", triggerAtMillis)
                    put("title", title)
                    put("body", body)
                    put("repeatDaily", repeatDaily)
                    put("waqtKey", waqtKey)
                    put("offsetMinutes", offsetMinutes)
                    put("preMinutes", preMinutes)
                }
            )
            prefs.edit().putString(KEY_SAVED_ALARMS, updated.toString()).apply()
        }

        fun removeAlarmEntries(context: Context, ids: List<Int>) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                JSONArray(prefs.getString(KEY_SAVED_ALARMS, "[]") ?: "[]")
            } catch (_: Exception) {
                return
            }

            val idSet = ids.toSet()
            val updated = JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (!idSet.contains(obj.optInt("id", -1))) {
                    updated.put(obj)
                }
            }
            prefs.edit().putString(KEY_SAVED_ALARMS, updated.toString()).apply()
        }

        fun scheduleAlarmExact(
            context: Context,
            id: Int,
            triggerAtMillis: Long,
            title: String,
            body: String,
            repeatDaily: Boolean,
            waqtKey: String = "",
            offsetMinutes: Int = 0,
            preMinutes: Int = 0
        ): Boolean {
            if (triggerAtMillis <= System.currentTimeMillis()) return false
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false

            val alarmIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                putExtra(EXTRA_ID, id)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_TRIGGER_MILLIS, triggerAtMillis)
                putExtra(EXTRA_REPEAT_DAILY, repeatDaily)
                putExtra(EXTRA_WAQT_KEY, waqtKey)
                putExtra(EXTRA_OFFSET_MINUTES, offsetMinutes)
                putExtra(EXTRA_PRE_MINUTES, preMinutes)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                id,
                alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val showIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }

            try {
                if (canExact) {
                    // setAlarmClock bypasses Doze and OEM background restrictions reliably
                    val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
                    alarmManager.setAlarmClock(info, pendingIntent)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
                if (repeatDaily) {
                    saveAlarmEntry(context, id, triggerAtMillis, title, body, true, waqtKey, offsetMinutes, preMinutes)
                }
                return true
            } catch (_: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
                return true
            } catch (_: Exception) {
                return false
            }
        }

        fun rescheduleAllSavedAlarms(context: Context) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                JSONArray(prefs.getString(KEY_SAVED_ALARMS, "[]") ?: "[]")
            } catch (_: Exception) {
                return
            }

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (!obj.optBoolean("repeatDaily", true)) continue

                val id = obj.optInt("id", -1)
                if (id < 0) continue
                val savedTrigger = obj.optLong("triggerAtMillis", 0L)
                if (savedTrigger <= 0L) continue

                val waqtKey = obj.optString("waqtKey", "")
                val offsetMinutes = obj.optInt("offsetMinutes", 0)
                val preMinutes = obj.optInt("preMinutes", 0)
                val nextTrigger = nextSolarTriggerMillis(waqtKey, offsetMinutes, preMinutes, savedTrigger)
                val title = obj.optString("title", "সালাতের সময় হয়েছে")
                val body = obj.optString("body", "হাইয়্যা আলাস সালাহ — নামাজের প্রস্তুতি নিন।")
                scheduleAlarmExact(context, id, nextTrigger, title, body, true, waqtKey, offsetMinutes, preMinutes)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val wakeLock = powerManager?.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "deenislam:PrayerAlarmWakeLock"
        )
        try {
            wakeLock?.acquire(15_000L)
            val id = intent.getIntExtra(EXTRA_ID, 1001)
            val title = intent.getStringExtra(EXTRA_TITLE) ?: "সালাতের সময় হয়েছে"
            val body = intent.getStringExtra(EXTRA_BODY) ?: "হাইয়্যা আলাস সালাহ — নামাজের প্রস্তুতি নিন।"
            val prevTrigger = intent.getLongExtra(EXTRA_TRIGGER_MILLIS, System.currentTimeMillis())
            val repeatDaily = intent.getBooleanExtra(EXTRA_REPEAT_DAILY, false)
            val waqtKey = intent.getStringExtra(EXTRA_WAQT_KEY) ?: ""
            val offsetMinutes = intent.getIntExtra(EXTRA_OFFSET_MINUTES, 0)
            val preMinutes = intent.getIntExtra(EXTRA_PRE_MINUTES, 0)

            showPrayerNotification(context, id, title, body)

            if (repeatDaily) {
                val nextTrigger = nextSolarTriggerMillis(waqtKey, offsetMinutes, preMinutes, prevTrigger)
                scheduleAlarmExact(context, id, nextTrigger, title, body, true, waqtKey, offsetMinutes, preMinutes)
            }
        } finally {
            try {
                if (wakeLock?.isHeld == true) {
                    wakeLock.release()
                }
            } catch (_: Exception) {}
        }
    }

    fun showPrayerNotification(context: Context, id: Int, title: String, body: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                "সালাত ও আজান অ্যালার্ম",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "দৈনিক ৫ ওয়াক্ত নামাজ এবং সেহরি-ইফতারের অ্যালার্ম নোটিফিকেশন"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 500L, 250L, 500L, 250L, 500L)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                if (alarmSoundUri != null) {
                    setSound(alarmSoundUri, audioAttrs)
                }
            }
            manager.createNotificationChannel(channel)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            id,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0L, 500L, 250L, 500L, 250L, 500L))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        if (alarmSoundUri != null) {
            builder.setSound(alarmSoundUri)
        }

        manager.notify(id, builder.build())
    }
}
