package com.goktug.tetris.bot

import java.util.Collections
import java.util.Random

/**
 * Autograd Tetris - offline simulation harness for the bot.
 *
 * The exact same [AutoPlayer] AI that powers the in-game AUTO / AUTO∞ mode is
 * used here with a 7-bag randomizer and the game's scoring rules.
 *
 * Usage:
 *   ./gradlew :bot:run --args="5000 4"
 *     -> 5000 pieces per seed, 4 seeds
 */
fun main(args: Array<String>) {
    val piecesPerSeed = args.getOrNull(0)?.toIntOrNull() ?: 5000
    val seeds = (args.getOrNull(1)?.toIntOrNull() ?: 4).coerceAtLeast(1)
    println("Autograd Tetris bot - offline simulation")
    println("pieces/seed = $piecesPerSeed, seeds = $seeds")
    var deaths = 0
    var totalScore = 0L
    var totalLines = 0
    var totalPieces = 0
    val t0 = System.currentTimeMillis()
    for (seed in 0 until seeds) {
        val r = simulate(seed.toLong(), piecesPerSeed)
        if (r.over) deaths++
        totalScore += r.score
        totalLines += r.lines
        totalPieces += r.pieces
        println(
            "  seed %2d: %s  pieces=%d  lines=%d  level=%d  score=%d".format(
                seed, if (r.over) "OVER" else " OK ", r.pieces, r.lines, r.level, r.score
            )
        )
    }
    val sec = (System.currentTimeMillis() - t0) / 1000.0
    println(
        "Summary: deaths=%d/%d  pieces=%d  lines=%d  avgScore=%d  time=%.1fs".format(
            deaths, seeds, totalPieces, totalLines, totalScore / seeds, sec
        )
    )
}

private class SimResult(
    val over: Boolean,
    val pieces: Int,
    val lines: Int,
    val level: Int,
    val score: Long,
)

private fun simulate(seed: Long, maxPieces: Int): SimResult {
    val rng = Random(seed)
    val bag = ArrayList<Int>()
    fun draw(): Int {
        if (bag.isEmpty()) {
            for (i in 0 until 7) bag.add(i)
            Collections.shuffle(bag, rng)
        }
        return bag.removeAt(bag.size - 1)
    }

    var board = IntArray(AutoPlayer.ROWS)
    val queue = intArrayOf(draw(), draw(), draw())
    var active = draw()
    var hold = -1
    var canHold = true
    var score = 0L
    var lines = 0
    var level = 1
    var pieces = 0

    while (pieces < maxPieces) {
        if (AutoPlayer.spawnCollides(board, active)) {
            return SimResult(true, pieces, lines, level, score)
        }
        val mv = AutoPlayer.plan(board, active, queue, hold, canHold)
            ?: return SimResult(true, pieces, lines, level, score)
        if (mv.useHold) {
            if (hold == -1) {
                hold = active
                active = queue[0]
                queue[0] = queue[1]
                queue[1] = queue[2]
                queue[2] = draw()
            } else {
                val tmp = hold
                hold = active
                active = tmp
            }
            canHold = false
        }
        board = mv.nb
        score += mv.drop * 2L
        if (mv.full > 0) {
            val base = when (mv.full) {
                1 -> 100L
                2 -> 300L
                3 -> 500L
                else -> 800L
            }
            score += base * level
            lines += mv.full
            level = lines / 10 + 1
        }
        active = queue[0]
        queue[0] = queue[1]
        queue[1] = queue[2]
        queue[2] = draw()
        canHold = true
        pieces++
    }
    return SimResult(false, pieces, lines, level, score)
}
