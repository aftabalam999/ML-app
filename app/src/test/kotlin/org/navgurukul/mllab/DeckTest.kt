package org.navgurukul.mllab

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DeckTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm = LessonViewModel(app)
    private val decks = vm.catalog.decks

    @Test fun everyCardIsWhole() {
        assertEquals(listOf("interview" to 126, "errors" to 100), decks.map { it.id to it.cards.size })
        val cards = decks.flatMap { it.cards }
        assertEquals("ids are never reused", cards.size, cards.map { it.id }.toSet().size)
        cards.forEach { c ->
            assertTrue("${c.title}: icon ${c.icon}", c.icon in PICTURES)
            assertTrue(c.title, c.lines.size >= 3 && c.lines.all { it.first.isNotBlank() && it.second.isNotBlank() })
            assertTrue("${c.title} is in Roman letters", (c.lines.joinToString { it.second } + c.title).none { it in 'ऀ'..'ॿ' })
        }
        assertTrue("every interview question has a full answer", decks[0].cards.all { c -> c.lines.single { it.first == "Detail mein samjho" }.second.split(Regex("\\s+")).size >= 100 })
        assertTrue("a group's title is its key in the list", decks.all { d -> d.groups.map { it.title }.toSet().size == d.groups.size })
    }

    @Test fun searchFindsByAnyWord() {
        val errors = decks.last().cards
        assertTrue(errors.filter { it.matches("keyerror") }.any { it.title == "KeyError" })
        assertTrue("words from the answer count too", errors.any { it.matches("429") })
        assertTrue(errors.none { it.matches("zzzz") })
        assertEquals("nothing typed: all", errors.size, errors.count { it.matches("") })
    }

    @Test fun knownCardsAreKeptAndComeBackFromABackup() {
        val card = decks.first().cards.first()
        vm.know(card, true)
        assertTrue(card.id in LessonViewModel(app).known)
        val file = vm.backup()
        vm.know(card, false)
        assertFalse(card.id in LessonViewModel(app).known)
        assertTrue(vm.restore(file))
        assertTrue(card.id in vm.known && card.id in LessonViewModel(app).known)
        assertEquals("a file from anywhere adds no unknown card", setOf(card.id), Backup.parse(file.replace("${card.id}", "${card.id},99999"), vm.catalog, 0)!!.known)
        assertEquals("a file from before", emptySet<Int>(), Backup.parse("{\"app\":\"ml-lab\"}", vm.catalog, 0)!!.known)
    }

    private val day = 86_400_000L
    private var now = 20_000 * day + day / 2
    private fun at(vm: LessonViewModel) { vm.clock = { now }; vm.refreshDay() }

    @Test fun fiveCardsMakeADayAndTheyComeBack() {
        at(vm)
        val cards = decks.first().cards
        repeat(3) { vm.know(cards[0], true) }
        cards.subList(1, 4).forEach { vm.know(it, true) }
        assertEquals("the same card counts once", 4, vm.cardsToday)
        assertFalse(vm.streak.doneToday)
        vm.know(cards[4], true)
        assertTrue("five are a day's work", vm.streak.doneToday)
        assertEquals(1, vm.newStreak)
        assertEquals(0, vm.again(decks.first()))
        now += 3 * day; vm.refreshDay()
        assertEquals("a new day starts at none", 0, vm.cardsToday)
        assertEquals("after three days they come back", 5, vm.again(decks.first()))
        assertFalse(vm.isKnown(cards[0]))
        vm.know(cards[0], true)
        vm.know(cards[1], false)
        assertTrue(vm.isKnown(cards[0]))
        assertFalse("forgotten: to learn again, not to look at again", vm.isAgain(cards[1]) || vm.isKnown(cards[1]))
        now += 3 * day; vm.refreshDay()
        assertTrue("the second wait is longer", vm.isKnown(cards[0]))
        assertTrue("cards are not mixed into the quiz questions' revision", vm.due.isEmpty())
        assertTrue(vm.backup().contains("card\\/${cards[0].id}"))
        val again = LessonViewModel(app).also(::at)
        assertTrue("kept", again.isKnown(cards[0]))
    }

    @Test fun cardsMarkedBeforeTheyCameBackAreKeptAndSpread() {
        val old = decks[0].cards.take(30)
        app.getSharedPreferences("progress", 0).edit().putStringSet("known", old.map { "${it.id}" }.toSet()).commit()
        now = System.currentTimeMillis()
        val vm = LessonViewModel(app).also(::at)
        assertTrue(old.all(vm::isKnown) && vm.cardsToday == 0 && !vm.streak.doneToday)
        now += 3 * day; vm.refreshDay()
        assertTrue("some come back, not all at once: ${vm.again(decks[0])}", vm.again(decks[0]) in 1..5)
        now += 14 * day; vm.refreshDay()
        assertEquals(30, vm.again(decks[0]))
    }

    @Test fun aCardsNextLookSurvivesABackup() {
        at(vm)
        val card = decks[0].cards[0]
        vm.know(card, true)
        val file = vm.backup()
        now += 2 * day
        app.getSharedPreferences("progress", 0).edit().clear().commit()
        val other = LessonViewModel(app).also(::at)
        assertTrue(other.restore(file) && other.isKnown(card))
        now += day; other.refreshDay()
        assertTrue("due on the day it was due before", other.isAgain(card))
    }

    @Test fun yesterdaysRewardIsNotShownToday() {
        at(vm)
        vm.show(decks[0])
        decks[0].cards.take(5).forEach { vm.know(it, true) }
        assertEquals(1, vm.newStreak)
        now += day; vm.refreshDay()
        assertEquals(null, vm.newStreak)
        assertFalse(vm.streak.doneToday)
    }

    @Test fun aLookFromACardKeepsTheLearnersPlace() {
        val mine = vm.catalog.tracks[1].lessons[2]
        vm.open(mine)
        vm.show(decks.first())
        val other = decks.first().cards.first { it.lesson != null && vm.catalog.trackOf(it.lesson!!) != vm.catalog.tracks[1] }.lesson!!
        vm.open(other)
        assertEquals(other, vm.lesson)
        assertEquals("home still suggests the learner's own lesson", mine, vm.suggested)
        assertEquals(mine, LessonViewModel(app).suggested)
        vm.open(vm.next!!)
        assertEquals("going on from there is a choice", vm.lesson, vm.suggested)
        vm.back()
        assertTrue(vm.screen is Screen.Lessons)
    }

    @Test fun backFromALessonOpenedOnACardGoesToTheCards() {
        val deck = decks.first()
        vm.show(deck)
        vm.open(deck.cards.first { it.lesson != null }.lesson!!)
        vm.back()
        assertEquals(Screen.Cards(deck), vm.screen)
        vm.back()
        assertEquals(Screen.Home, vm.screen)
        vm.open(vm.catalog.lessons.first())
        vm.back()
        assertTrue("from elsewhere, the lesson list as before", vm.screen is Screen.Lessons)
    }
}
