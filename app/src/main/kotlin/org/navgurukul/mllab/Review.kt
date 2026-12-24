package org.navgurukul.mllab

/**
 * When a quiz question comes back for revision. [box] grows with every right answer, and with it the wait; a wrong
 * answer starts again. All of it is worked out on the phone.
 */
data class Review(val box: Int, val due: Int) {
    override fun toString() = "$box:$due"

    /** A wait longer than any we give was written while the phone's clock was wrong. */
    fun isDue(today: Int) = due <= today || due > today + WAIT.last()
    /** The day of the answer behind this. */
    val answered get() = due - WAIT[box]

    companion object {
        /** Days to wait, by box: a wrong answer is asked again tomorrow, a first right one after three days. */
        val WAIT = listOf(1, 3, 7, 16, 35)
        /** Questions in one sitting. */
        const val SITTING = 8

        fun parse(text: String): Review? = text.split(':').mapNotNull { it.toIntOrNull() }
            .takeIf { it.size == 2 && it[0] in WAIT.indices }?.let { Review(it[0], it[1]) }

        fun after(old: Review?, right: Boolean, today: Int): Review {
            // Playing a quiz again and again in one day must not count as remembering it for weeks.
            if (right && old != null && !old.isDue(today)) return old
            val box = if (right) ((old?.box ?: 0) + 1).coerceAtMost(WAIT.lastIndex) else 0
            return Review(box, today + WAIT[box])
        }
    }
}

/** A question waiting for revision. [key] is "lesson id/place in its quiz". */
data class ReviewItem(val key: String, val lesson: Lesson, val question: Question)
