package org.navgurukul.mllab

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

private const val DAY = 86_400_000L

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 35])
class ReminderTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val notes = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
    private val progress = app.getSharedPreferences("progress", 0)

    private fun at(day: Int, hour: Int, minute: Int = 0) = Calendar.getInstance().run { clear(); set(2026, Calendar.MARCH, day, hour, minute); timeInMillis }
    private fun studied(vararg at: Long) = progress.edit().putStringSet("days", at.map { "${dayOf(it)}" }.toSet()).commit()

    @Before fun aLearnerWhoSaidYes() {
        Reminder.inFront = false
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        app.getSharedPreferences("account", 0).edit().putString("name", "Asha").commit()
        progress.edit().clear().commit()
    }

    @Test fun theNextTimeIsLaterTodayOrTomorrow() {
        val india = TimeZone.getTimeZone("Asia/Kolkata")
        val sevenPm = 20_000 * DAY + (19 * 60 - 330) * 60_000L
        assertEquals(sevenPm, Reminder.nextTime(19 * 60, sevenPm - 1, india))
        assertEquals("ringing now means tomorrow next", sevenPm + DAY, Reminder.nextTime(19 * 60, sevenPm, india))
        // The clocks go forward in New York on 8 March 2026: that day has 23 hours.
        val york = TimeZone.getTimeZone("America/New_York")
        val before = Calendar.getInstance(york).run { clear(); set(2026, Calendar.MARCH, 7, 19, 0); timeInMillis }
        assertEquals(before + DAY - 3_600_000, Reminder.nextTime(19 * 60, before, york))
    }

    @Test fun alarmsAtTheChosenTimeAndNoneWhenOff() {
        val reminder = Reminder(app)
        reminder.set(8 * 60, at(2, 10))
        reminder.set(19 * 60, at(2, 10))
        assertEquals("the new time replaces the old one", listOf(at(2, 19), at(2, 19)), alarms.scheduledAlarms.map { it.triggerAtMs })
        assertEquals(19 * 60, Reminder(app).time)
        reminder.set(null, at(2, 11))
        assertTrue(alarms.scheduledAlarms.isEmpty())
        assertNull(Reminder(app).time)
    }

    @Test fun itRemindsOnceADayAndNotAfterStudying() {
        val reminder = Reminder(app)
        reminder.set(19 * 60, at(2, 10))
        studied(at(1, 12), at(2, 12))
        reminder.ring(at(2, 19))
        assertEquals("already studied", 0, notes.size())
        assertEquals("tomorrow's alarm is set all the same", setOf(at(3, 19)), alarms.scheduledAlarms.map { it.triggerAtMs }.toSet())
        reminder.ring(at(3, 19, 4))
        val note = notes.getNotification(Reminder.ID)
        assertEquals("2 din ki streak bachao!", note.extras.getString("android.title"))
        reminder.hide()
        reminder.ring(at(3, 23))
        assertEquals("once a day", 0, notes.size())
        reminder.ring(at(4, 19))
        assertEquals("Aaj thoda seekhein?", notes.getNotification(Reminder.ID).extras.getString("android.title"))
    }

    @Test fun itStaysQuietWhenOffLoggedOutOrRefused() {
        val reminder = Reminder(app)
        reminder.ring(at(2, 19))
        assertEquals("never turned on", 0, notes.size())
        reminder.set(19 * 60, at(2, 10))
        app.getSharedPreferences("account", 0).edit().clear().commit()
        if (BuildConfig.LOGIN) {
            reminder.ring(at(2, 19))
            assertEquals("logged out", 0, notes.size())
        }
        app.getSharedPreferences("account", 0).edit().putString("name", "Asha").commit()
        notes.setNotificationsEnabled(false)
        reminder.ring(at(3, 19))
        assertEquals("refused", 0, notes.size())
        assertFalse(reminder.isAllowed())
    }

    @Test fun aLateAlarmNeverSpeaksForTheWrongDay() {
        val reminder = Reminder(app)
        reminder.set(23 * 60 + 55, at(2, 10))
        assertEquals("early enough for a ten-minute window", setOf(at(2, 23, 49)), alarms.scheduledAlarms.map { it.triggerAtMs }.toSet())
        reminder.ring(at(3, 0, 3))
        assertEquals("yesterday is over", 0, notes.size())
        reminder.ring(at(3, 23, 50))
        assertEquals("and today's still comes", 1, notes.size())
    }

    @Test fun aReminderMissedWhileThePhoneWasOffComesTheSameDay() {
        val reminder = Reminder(app)
        reminder.set(19 * 60, at(2, 10))
        Reminder(app).catchUp(at(2, 18))
        assertEquals("not due yet", 0, notes.size())
        Reminder(app).catchUp(at(2, 19, 20))
        assertEquals(1, notes.size())
        reminder.hide()
        Reminder(app).catchUp(at(2, 21))
        assertEquals("only once", 0, notes.size())
        Reminder(app).catchUp(at(5, 9))
        assertEquals("not for a day that is over", 0, notes.size())
        assertEquals(setOf(at(5, 19)), alarms.scheduledAlarms.map { it.triggerAtMs }.toSet())
    }

    @Test fun theSecondAlarmOfThePairIsSilentAndANewTimeTodayCounts() {
        val reminder = Reminder(app)
        reminder.set(19 * 60, at(2, 10))
        assertEquals("they do not replace each other", 2, alarms.scheduledAlarms.map { shadowOf(it.operation!!).requestCode }.toSet().size)
        reminder.ring(at(2, 19, 1))
        reminder.hide()
        reminder.ring(at(2, 19, 40))
        assertEquals(0, notes.size())
        reminder.set(21 * 60, at(2, 20))
        reminder.ring(at(2, 21))
        assertEquals("the learner asked for this time", 1, notes.size())
    }

    @Test fun itGoesAwayOnceTheWorkIsDoneAndStaysAwayFromAnOpenApp() {
        val vm = LessonViewModel(app)
        vm.clock = { at(2, 18) }
        vm.setReminder(19 * 60)
        vm.reminder.ring(at(2, 19))
        assertEquals(1, notes.size())
        assertNull("tapping it returns to the open lesson, as the launcher does", shadowOf(notes.getNotification(Reminder.ID).contentIntent).savedIntent.`package`)
        vm.clock = { at(2, 19, 5) }
        vm.open(vm.catalog.lessons.first())
        vm.restartQuiz()
        repeat(vm.quiz.questions.size) { vm.quiz.pick(vm.quiz.question.right); vm.nextQuestion() }
        assertEquals("quiz done", 0, notes.size())
        Reminder.inFront = true
        vm.reminder.ring(at(4, 19))
        assertEquals("the learner is already here", 0, notes.size())
    }

    @Test fun afterAWeekAwayItComesOnceAWeek() {
        var shown = -1
        val wanted = (100..130).filter { day -> Reminder.isWanted(setOf(99, 100), day, since = 90, shown).also { if (it) shown = day } }
        assertEquals((101..107).toList() + listOf(114, 121, 128), wanted)
        assertTrue("turning it on starts the count again", Reminder.isWanted(setOf(10), 104, since = 100, shown = 103))
        assertTrue("never studied: from the day it was turned on", Reminder.isWanted(emptySet(), 100, since = 100, shown = -1))
        assertTrue("a missed weekly one comes the next day", Reminder.isWanted(setOf(100), 115, since = 90, shown = 107))
    }

    @Test fun restartUpdateAndClockChangeSetItAgain() {
        Reminder(app).set(0) // midnight: always ahead
        for (action in listOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) {
            alarms.scheduledAlarms.clear()
            app.sendBroadcast(Intent(action).setPackage(app.packageName))
            shadowOf(android.os.Looper.getMainLooper()).idle()
            assertEquals(action, 2, alarms.scheduledAlarms.size)
            assertEquals("setting it is not ringing", 0, notes.size())
        }
        // Robolectric does not deliver a broadcast to a receiver named directly; Android does.
        val alarm = shadowOf(alarms.scheduledAlarms.first().operation!!).savedIntent
        assertEquals(ReminderReceiver::class.java.name, alarm.component!!.className)
        app.getSharedPreferences("reminder", 0).edit().putLong("due", System.currentTimeMillis()).commit()
        ReminderReceiver().onReceive(app, alarm)
        assertEquals("the alarm itself rings", 1, notes.size())
    }

    @Test fun stepsGoRoundTheDayAndTheHour() =
        assertEquals(listOf(30, 23 * 60, 19 * 60 + 55, 19 * 60), listOf(Reminder.step(23 * 60 + 30, 60), Reminder.step(0, -60), Reminder.step(19 * 60, -5), Reminder.step(19 * 60 + 55, 5)))

    @Test fun timesReadTheSameOnEveryPhone() =
        assertEquals(listOf("12:00 AM", "8:05 AM", "12:30 PM", "7:00 PM"), listOf(0, 8 * 60 + 5, 12 * 60 + 30, 19 * 60).map(Reminder::clock))
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
class ReminderCardTest {
    @get:Rule(order = 0) val clean = NewLearner()
    @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

    @Test fun offeredAfterTheFirstLessonAndChangedBelow() {
        shadowOf(RuntimeEnvironment.getApplication().getSystemService(NotificationManager::class.java)).setNotificationsEnabled(false)
        if (BuildConfig.LOGIN) rule.onNodeWithText("Bina login ke aage badho").performClick()
        rule.onNodeWithText("Bilkul nahi").performScrollTo().performClick()
        rule.onNodeWithText("Pehle app dekho").performScrollTo().performClick()
        assertEquals("not before they have begun", 0, rule.onAllNodesWithText("Roz yaad dila doon?").fetchSemanticsNodes().size)
        rule.onNodeWithText("Shuru karo").performScrollTo().performClick()
        repeat(2) { rule.waitForIdle(); rule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() } }
        rule.onNodeWithText("Roz yaad dila doon?").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Shaam 6:00 PM").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Roz 6:00 PM ke aas-paas").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Settings mein allow karo").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Theek hai").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("the offer is gone", 0, rule.onAllNodesWithText("Theek hai").fetchSemanticsNodes().size)
        rule.onNodeWithText("Roz 6:00 PM ke aas-paas.", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Reminder band karo").performScrollTo().performClick()
        rule.onNodeWithText("Abhi band hai.", substring = true).performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Apna time").performScrollTo().performClick()
        rule.onNodeWithContentDescription("Ghanta zyada").performClick()
        rule.onNodeWithContentDescription("Minute kam").performClick()
        rule.onNodeWithText("8:55 PM").assertIsDisplayed()
        rule.onNodeWithText("Yeh time rakho").performClick()
        rule.onNodeWithText("Roz 8:55 PM ke aas-paas.", substring = true).performScrollTo().assertIsDisplayed()
    }
}
