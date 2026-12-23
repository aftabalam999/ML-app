package org.navgurukul.mllab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.random.Random

/** One question. In the lesson file the right option comes first; the app shuffles them. */
data class Question(val text: String, val options: List<String>, val why: String) {
    val right get() = options.first()
}

/** One go at a lesson's quiz: a question at a time, one tap each. */
class QuizRun(val questions: List<Question>, random: Random = Random.Default) {
    private val shuffled = questions.map { it.options.shuffled(random) }
    var index by mutableIntStateOf(0)
        private set
    /** The option tapped for this question, or null while it is open. */
    var picked by mutableStateOf<String?>(null)
        private set
    var score by mutableIntStateOf(0)
        private set
    val finished get() = index >= questions.size
    val question get() = questions[index]
    val options get() = shuffled[index]

    fun pick(option: String) {
        if (finished || picked != null) return // the first tap counts
        picked = option
        if (option == question.right) score++
    }

    fun next() {
        if (finished || picked == null) return
        index++
        picked = null
    }
}
