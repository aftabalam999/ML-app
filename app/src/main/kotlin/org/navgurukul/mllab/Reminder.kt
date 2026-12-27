package org.navgurukul.mllab

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.util.Calendar
import java.util.TimeZone

/**
 * A notification once a day, at a time the learner picks. Off until they turn it on. All of it happens on the phone.
 * Android may show it about ten minutes late, or up to an hour on a phone that is asleep: exact alarms need a special
 * permission, which a study reminder does not deserve.
 */
class Reminder(private val context: Context) {
    private val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)

    /** Minutes after midnight, or null when off. */
    var time by mutableStateOf(prefs.getInt("time", -1).takeIf { it in 0 until DAY_MINUTES })
        private set
    /** True once the learner answered the offer on the home screen, either way. */
    var answered by mutableStateOf(prefs.getBoolean("answered", false))
        private set

    /** Turns the reminder on at [minutes] after midnight, or off with null. A new time later today still comes today. */
    fun set(minutes: Int?, now: Long = System.currentTimeMillis()) {
        time = minutes
        answered = true
        prefs.edit().putInt("time", minutes ?: -1).putBoolean("answered", true).putInt("since", dayOf(now)).remove("shown").apply()
        schedule(now)
        if (minutes == null) hide()
    }

    fun decline() {
        answered = true
        prefs.edit().putBoolean("answered", true).apply()
    }

    /** Sets the next alarm, replacing the one before. Phones forget alarms when they restart or stop the app. */
    fun schedule(now: Long = System.currentTimeMillis()) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        // Two alarms for the same time. The first is prompt but waits while the phone sleeps; the second wakes a sleeping
        // phone but may come an hour late. Whichever rings first sets both for the next day.
        val (prompt, wakes) = List(2) { PendingIntent.getBroadcast(context, it, Intent(context, ReminderReceiver::class.java).setAction(ACTION), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE) }
        // Near midnight a late alarm would come on the wrong day, so it starts early enough for the first window.
        val next = time?.let { nextTime(it.coerceAtMost(LATEST), now) }
        prefs.edit().putLong("due", next ?: 0).apply()
        if (next == null) {
            alarms.cancel(prompt)
            alarms.cancel(wakes)
        } else {
            alarms.setWindow(AlarmManager.RTC_WAKEUP, next, WINDOW_MS, prompt)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, wakes)
        }
    }

    /** After a restart, an update or a change of the clock: a reminder missed earlier today still comes, then the next is set. */
    fun catchUp(now: Long = System.currentTimeMillis()) {
        val due = prefs.getLong("due", 0)
        if (due in 1..now && dayOf(due) == dayOf(now)) ring(now) else schedule(now)
    }

    /** The alarm rang: remind, unless there is a reason not to. */
    fun ring(now: Long = System.currentTimeMillis()) {
        val due = prefs.getLong("due", 0)
        if (time == null || due == 0L || now < due) return // the other alarm of the pair was first
        schedule(now)
        val today = dayOf(now)
        val signedIn = !Account.NEEDED || context.getSharedPreferences("account", Context.MODE_PRIVATE).contains("name")
        // Its day may be over when a sleeping phone wakes; and a learner who has the app open needs no reminder.
        if (!signedIn || inFront || dayOf(due) != today || prefs.getInt("shown", -1) == today) return
        val days = context.getSharedPreferences("progress", Context.MODE_PRIVATE).getStringSet("days", emptySet())!!.mapNotNull { it.toIntOrNull() }.toSet()
        if (!isWanted(days, today, prefs.getInt("since", today), prefs.getInt("shown", -1))) return
        if (!isAllowed()) return
        prefs.edit().putInt("shown", today).apply()
        show(Streak(days, today).current, nextTime(0, now) - now)
    }

    /** [lasts]: until midnight, when what it says about the streak is no longer true (Android 8 and later). */
    private fun show(streak: Int, lasts: Long) {
        val manager = NotificationManagerCompat.from(context)
        createChannel()
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        // As the launcher does it. With a package, Android 7 opens a second copy of the app over the lesson.
        open.setPackage(null)
        val (title, text) = words(streak)
        val note = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_reminder).setColor(0xFF2F62E8.toInt())
            .setContentTitle(title).setContentText(text)
            .setContentIntent(PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true).setTimeoutAfter(lasts).setCategory(NotificationCompat.CATEGORY_REMINDER).build()
        try {
            manager.notify(ID, note)
        } catch (_: SecurityException) { // refused between the check and here
        }
    }

    /** Takes the reminder off the screen: the learner is here, or has turned it off. */
    fun hide() = NotificationManagerCompat.from(context).cancel(ID)

    /** False if the learner refused notifications, or switched this kind off in the phone's settings. */
    fun isAllowed(): Boolean {
        val manager = NotificationManagerCompat.from(context)
        return manager.areNotificationsEnabled() && manager.getNotificationChannelCompat(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) context.getSystemService(NotificationManager::class.java)
            ?.createNotificationChannel(NotificationChannel(CHANNEL, "Roz ka reminder", NotificationManager.IMPORTANCE_DEFAULT))
    }

    companion object {
        const val DAY_MINUTES = 24 * 60
        private const val ACTION = "org.navgurukul.mllab.REMIND"
        private const val CHANNEL = "reminder"
        const val ID = 1
        /** The shortest Android allows without that permission. */
        private const val WINDOW_MS = 10 * 60_000L

        /** The next [minutes] after midnight that is later than [now]. */
        fun nextTime(minutes: Int, now: Long, zone: TimeZone = TimeZone.getDefault()): Long = Calendar.getInstance(zone).run {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, minutes / 60); set(Calendar.MINUTE, minutes % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_MONTH, 1)
            timeInMillis
        }

        /** The last minute of the day at which an alarm can start and still come before midnight. */
        private const val LATEST = DAY_MINUTES - 11

        /** True while the app is on the screen. */
        var inFront = false

        /** Not on a day already studied. After a week away, once a week is enough: a daily nag only gets the app removed. */
        fun isWanted(days: Set<Int>, today: Int, since: Int, shown: Int): Boolean {
            if (today in days) return false
            val away = today - maxOf(since, days.filter { it < today }.maxOrNull() ?: 0)
            return away <= 7 || today - shown >= 7
        }

        fun words(streak: Int): Pair<String, String> =
            if (streak > 0) "$streak din ki streak bachao!" to "Aaj ek quiz, challenge ya $CARDS_A_DAY cards baaki hain."
            else "Aaj thoda seekhein?" to "Ek chhota quiz karo aur nayi streak shuru karo."

        /** [by] minutes later or earlier: a change of hour goes round the day, a change of minutes stays in its hour. */
        fun step(time: Int, by: Int): Int = if (by % 60 == 0) Math.floorMod(time + by, DAY_MINUTES) else time / 60 * 60 + Math.floorMod(time % 60 + by, 60)

        /** 19:05 as "7:05 PM", in the same digits on every phone. */
        fun clock(minutes: Int): String {
            val hour = minutes / 60
            return "${if (hour % 12 == 0) 12 else hour % 12}:${(minutes % 60).toString().padStart(2, '0')} ${if (hour < 12) "AM" else "PM"}"
        }
    }
}

/** Rings the reminder, and sets it again after a restart, an update of the app, or a change of the phone's clock. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = Reminder(context.applicationContext)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> reminder.catchUp()
            else -> reminder.ring()
        }
    }
}
