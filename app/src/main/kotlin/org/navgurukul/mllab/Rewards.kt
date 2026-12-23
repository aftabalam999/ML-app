package org.navgurukul.mllab

import java.util.TimeZone

/** The number of the local day at [millis]. Plain arithmetic, as java.time is missing on Android 7. */
fun dayOf(millis: Long, zone: TimeZone = TimeZone.getDefault()): Int = Math.floorDiv(millis + zone.getOffset(millis), 86_400_000L).toInt()

/** The days on which the learner finished a quiz or solved a challenge. Opening the app alone does not count. */
data class Streak(val days: Set<Int>, val today: Int) {
    val doneToday get() = today in days

    /** Days in a row up to today. Until today is over, yesterday's streak still stands. */
    val current: Int
        get() {
            var day = if (doneToday) today else today - 1
            var count = 0
            while (day in days) { count++; day-- }
            return count
        }

    val best: Int get() = days.filter { it - 1 !in days }.maxOfOrNull { start -> generateSequence(start) { it + 1 }.takeWhile { it in days }.count() } ?: 0

    /** The last seven days, today last: day number and whether it counted. */
    val week get() = (today - 6..today).map { it to (it in days) }
}

/** What badges are given for. */
data class Work(val done: Set<Int>, val fullQuizzes: Int, val bestStreak: Int)

/** [id] is saved on phones, so it never changes. [symbol] is drawn on the medal. */
data class Badge(val id: String, val title: String, val text: String, val symbol: String, val color: Int, val goal: Int, val count: (Work) -> Int) {
    fun progress(work: Work) = count(work).coerceAtMost(goal)
    fun isEarned(work: Work) = count(work) >= goal
}

/** Every badge, in the order they are shown. A new section or track gets its badge by itself. */
fun badgesFor(catalog: Catalog): List<Badge> {
    fun part(id: String, title: String, text: String, symbol: String, color: Int, lessons: List<Lesson>) =
        Badge(id, title, text, symbol, color, lessons.size) { work -> lessons.count { it.id in work.done } }
    val all = catalog.tracks.flatMap { it.lessons }
    return buildList {
        add(Badge("first-lesson", "Pehla kadam", "Pehla lesson poora karo", "1", 0, 1) { it.done.size })
        add(Badge("streak-3", "3 din lagataar", "3 din roz ek quiz ya challenge", "3", 3, 3) { it.bestStreak })
        add(Badge("streak-7", "Poora hafta", "7 din lagataar", "7", 3, 7) { it.bestStreak })
        add(Badge("streak-30", "Poora mahina", "30 din lagataar", "30", 3, 30) { it.bestStreak })
        add(Badge("quiz-1", "Full marks", "Ek quiz mein sab sahi", "4/4", 4, 1) { it.fullQuizzes })
        add(Badge("quiz-10", "Quiz ustaad", "10 quiz mein sab sahi", "10", 4, 10) { it.fullQuizzes })
        catalog.tracks.forEach { track ->
            if (track.sections.size == 1) add(part("track-${track.id}", "${track.title} pakka", "${track.title} ke saare lessons", track.title.take(2), 1, track.lessons))
            // Named after its first lesson's id: section titles may change, lesson ids may not.
            else track.sections.forEachIndexed { i, s -> add(part("section-${s.lessons.first().id}", s.title, "Is hisse ke saare lessons", "${i + 1}", i, s.lessons)) }
        }
        add(part("all", "ML Lab champion", "Saare lessons", "ML", 2, all))
    }
}

/** The badge the learner is closest to, or null when all are earned. Between equals, the first in the list. */
fun nextBadge(badges: List<Badge>, earned: Set<String>, work: Work): Badge? =
    badges.filter { it.id !in earned }.maxByOrNull { it.progress(work).toFloat() / it.goal }

/** What one finished quiz or solved challenge brought: shown once, below the result. */
data class Reward(val streak: Int?, val badges: List<Badge>)
