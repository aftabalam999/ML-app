package org.navgurukul.mllab

import kotlin.random.Random

/** The world of the reinforcement learning lessons, with the same rules as `chalo` in runner/bootstrap.py. */
class Maze(val map: List<String>) {
    val rows = map.size
    val columns = map.first().length
    val cells = (0 until rows).flatMap { r -> (0 until columns).map { r to it } }.filter { (r, c) -> map[r][c] !in "GX#" }
    val start = cells.firstOrNull { (r, c) -> map[r][c] == 'S' } ?: cells.first()

    data class Step(val to: Pair<Int, Int>, val reward: Double, val end: Boolean)

    /** One move, 0 to 3 as in [ARROWS]. Into a wall or the edge: stay, and still pay for the step. */
    fun step(from: Pair<Int, Int>, move: Int): Step {
        var (r, c) = from.first + DOWN[move] to from.second + RIGHT[move]
        if (r !in 0 until rows || c !in 0 until columns || map[r][c] == '#') { r = from.first; c = from.second }
        return Step(r to c, when (map[r][c]) { 'G' -> 10.0; 'X' -> -10.0; else -> -1.0 }, map[r][c] in "GX")
    }

    /** Value of each cell after [sweeps] rounds of value iteration. */
    fun values(sweeps: Int, gamma: Double = GAMMA): Map<Pair<Int, Int>, Double> {
        var v = cells.associateWith { 0.0 }
        repeat(sweeps) { v = cells.associateWith { cell -> (0..3).maxOf { worth(v, cell, it, gamma) } } }
        return v
    }

    fun worth(v: Map<Pair<Int, Int>, Double>, cell: Pair<Int, Int>, move: Int, gamma: Double = GAMMA) =
        step(cell, move).let { it.reward + if (it.end) 0.0 else gamma * v.getValue(it.to) }

    /** What Q-learning knows after some games. [last] is the way the last game went. */
    class Learned(val q: Map<Pair<Int, Int>, DoubleArray>, val last: List<Pair<Int, Int>>, val won: Boolean)

    fun learn(games: Int, seed: Int = 0): Learned {
        val random = Random(seed)
        val q = cells.associateWith { DoubleArray(4) }
        var way = emptyList<Pair<Int, Int>>()
        var won = false
        repeat(games) {
            var at = start
            val steps = mutableListOf(at)
            while (steps.size < 200) {
                val mine = q.getValue(at)
                val move = if (random.nextDouble() < 0.1) random.nextInt(4) else best(mine)
                val s = step(at, move)
                mine[move] += 0.5 * (s.reward + (if (s.end) 0.0 else GAMMA * q.getValue(s.to).max()) - mine[move])
                at = s.to
                steps += at
                if (s.end) { won = s.reward > 0; break } else won = false
            }
            way = steps
        }
        return Learned(q, way, won)
    }

    companion object {
        const val GAMMA = 0.9
        const val ARROWS = "^v<>"
        private val DOWN = intArrayOf(-1, 1, 0, 0)
        private val RIGHT = intArrayOf(0, 0, -1, 1)
        fun best(q: DoubleArray) = q.indices.maxByOrNull { q[it] }!!
    }
}
