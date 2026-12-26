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
