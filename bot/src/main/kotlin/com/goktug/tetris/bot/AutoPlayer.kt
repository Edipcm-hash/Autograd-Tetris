package com.goktug.tetris.bot

/**
 * In-app auto player: corrected El-Tetris evaluation with 2-ply lookahead and HOLD.
 * Board rows are bitmasks (bit c = column c filled).
 * Piece type indices match GameView: 0=I, 1=O, 2=T, 3=S, 4=Z, 5=J, 6=L.
 */
object AutoPlayer {
    const val COLS = 10
    const val ROWS = 20
    private const val FULL_ROW = (1 shl COLS) - 1

    class Move(
        val useHold: Boolean,
        val rot: Int,
        val tx: Int,
        val full: Int,
        val landingY: Int,
        val drop: Int,
        val nb: IntArray,
    )

    private class Placement(
        val rot: Int,
        val tx: Int,
        val px: Int,
        val full: Int,
        val landingY: Int,
        val drop: Int,
        val score: Double,
        val nb: IntArray,
    )

    private class Root(val useHold: Boolean, val piece: Int, val nc: Int, val nq: IntArray)

    // El-Tetris weights
    private const val W_LANDING = -4.500158825082766
    private const val W_LINES = 3.4181268101392694
    private const val W_ROW = -3.2178882868487753
    private const val W_COL = -9.348695305445199
    private const val W_HOLE = -7.899265427351652
    private const val W_WELL = -3.3855972247263626

    private val CELLS: Array<Array<Array<IntArray>>> = buildCells()

    private val KICKS_I: Array<Array<IntArray>> = arrayOf(
        arrayOf(intArrayOf(0, 0), intArrayOf(-2, 0), intArrayOf(1, 0), intArrayOf(-2, -1), intArrayOf(1, 2)),
        arrayOf(intArrayOf(0, 0), intArrayOf(-1, 0), intArrayOf(2, 0), intArrayOf(-1, 2), intArrayOf(2, -1)),
        arrayOf(intArrayOf(0, 0), intArrayOf(2, 0), intArrayOf(-1, 0), intArrayOf(2, 1), intArrayOf(-1, -2)),
        arrayOf(intArrayOf(0, 0), intArrayOf(1, 0), intArrayOf(-2, 0), intArrayOf(1, -2), intArrayOf(-2, 1)),
    )

    private val KICKS_JLSTZ: Array<Array<IntArray>> = arrayOf(
        arrayOf(intArrayOf(0, 0), intArrayOf(-1, 0), intArrayOf(-1, 1), intArrayOf(0, -2), intArrayOf(-1, -2)),
        arrayOf(intArrayOf(0, 0), intArrayOf(1, 0), intArrayOf(1, -1), intArrayOf(0, 2), intArrayOf(1, 2)),
        arrayOf(intArrayOf(0, 0), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(0, -2), intArrayOf(1, -2)),
        arrayOf(intArrayOf(0, 0), intArrayOf(-1, 0), intArrayOf(-1, -1), intArrayOf(0, 2), intArrayOf(-1, 2)),
    )

    private val KICKS_O: Array<Array<IntArray>> = arrayOf(
        arrayOf(intArrayOf(0, 0)),
    )

    private fun rotateMatrix(m: Array<IntArray>): Array<IntArray> {
        val n = m.size
        return Array(n) { r -> IntArray(n) { c -> m[n - 1 - c][r] } }
    }

    private fun toCells(m: Array<IntArray>): Array<IntArray> {
        val out = ArrayList<IntArray>()
        for (r in m.indices) {
            for (c in m[r].indices) {
                if (m[r][c] == 1) out.add(intArrayOf(r, c))
            }
        }
        return out.toTypedArray()
    }

    private fun buildCells(): Array<Array<Array<IntArray>>> {
        val bases = arrayOf(
            arrayOf(
                intArrayOf(0, 0, 0, 0),
                intArrayOf(1, 1, 1, 1),
                intArrayOf(0, 0, 0, 0),
                intArrayOf(0, 0, 0, 0),
            ),
            arrayOf(
                intArrayOf(1, 1),
                intArrayOf(1, 1),
            ),
            arrayOf(
                intArrayOf(0, 1, 0),
                intArrayOf(1, 1, 1),
                intArrayOf(0, 0, 0),
            ),
            arrayOf(
                intArrayOf(0, 1, 1),
                intArrayOf(1, 1, 0),
                intArrayOf(0, 0, 0),
            ),
            arrayOf(
                intArrayOf(1, 1, 0),
                intArrayOf(0, 1, 1),
                intArrayOf(0, 0, 0),
            ),
            arrayOf(
                intArrayOf(1, 0, 0),
                intArrayOf(1, 1, 1),
                intArrayOf(0, 0, 0),
            ),
            arrayOf(
                intArrayOf(0, 0, 1),
                intArrayOf(1, 1, 1),
                intArrayOf(0, 0, 0),
            ),
        )
        return Array(7) { t ->
            var m = bases[t]
            Array(4) {
                val cells = toCells(m)
                m = rotateMatrix(m)
                cells
            }
        }
    }

    private fun collides(board: IntArray, cells: Array<IntArray>, px: Int, py: Int): Boolean {
        for (c in cells) {
            val x = px + c[1]
            val y = py + c[0]
            if (x < 0 || x >= COLS || y >= ROWS) return true
            if (y >= 0 && ((board[y] ushr x) and 1) != 0) return true
        }
        return false
    }

    /** True when the piece would overlap at its spawn position (i.e. game over). */
    fun spawnCollides(board: IntArray, type: Int): Boolean {
        val sx = if (type == 1) 4 else 3
        val sy = if (type == 0) -1 else 0
        return collides(board, CELLS[type][0], sx, sy)
    }

    private fun evaluate(board: IntArray, landingH: Double, cleared: Int): Double {
        var rowTrans = 0
        for (r in 0 until ROWS) {
            val bits = board[r]
            var prev = 1
            for (c in 0 until COLS) {
                val cur = (bits ushr c) and 1
                if (cur != prev) rowTrans++
                prev = cur
            }
            if (prev != 1) rowTrans++
        }
        var colTrans = 0
        var holes = 0
        for (c in 0 until COLS) {
            var prev = 1
            for (r in ROWS - 1 downTo 0) {
                val cur = (board[r] ushr c) and 1
                if (cur != prev) colTrans++
                prev = cur
            }
            var seen = false
            for (r in 0 until ROWS) {
                if (((board[r] ushr c) and 1) != 0) {
                    seen = true
                } else if (seen) {
                    holes++
                }
            }
        }
        var wells = 0
        for (c in 0 until COLS) {
            for (r in 0 until ROWS) {
                if (((board[r] ushr c) and 1) != 0) continue
                val leftFilled = c == 0 || (((board[r] ushr (c - 1)) and 1) != 0)
                val rightFilled = c == COLS - 1 || (((board[r] ushr (c + 1)) and 1) != 0)
                if (leftFilled && rightFilled) {
                    wells++
                    var k = r + 1
                    while (k < ROWS && ((board[k] ushr c) and 1) == 0) {
                        wells++
                        k++
                    }
                }
            }
        }
        return landingH * W_LANDING + cleared * W_LINES + rowTrans * W_ROW +
            colTrans * W_COL + holes * W_HOLE + wells * W_WELL
    }

    private fun placements(board: IntArray, t: Int): List<Placement> {
        val out = ArrayList<Placement>(40)
        val spawnX = if (t == 1) 4 else 3
        val spawnY = if (t == 0) -1 else 0
        for (rot in 0 until 4) {
            var px = spawnX
            var py = spawnY
            var r = 0
            var ok = true
            while (r < rot) {
                val to = (r + 1) % 4
                val tests = when (t) {
                    0 -> KICKS_I[r]
                    1 -> KICKS_O[0]
                    else -> KICKS_JLSTZ[r]
                }
                val target = CELLS[t][to]
                var placed = false
                for (k in tests) {
                    val nx = px + k[0]
                    val ny = py - k[1]
                    if (!collides(board, target, nx, ny)) {
                        px = nx
                        py = ny
                        placed = true
                        break
                    }
                }
                if (!placed) {
                    ok = false
                    break
                }
                r = to
            }
            if (!ok) continue
            val cells = CELLS[t][rot]
            for (tx in 0 until COLS) {
                var cx = px
                var valid = true
                while (cx != tx) {
                    cx += if (tx > cx) 1 else -1
                    if (collides(board, cells, cx, py)) {
                        valid = false
                        break
                    }
                }
                if (!valid) continue
                var y = py
                while (!collides(board, cells, tx, y + 1)) y++
                val nb = board.copyOf()
                var bad = false
                var minR = Int.MAX_VALUE
                var maxR = Int.MIN_VALUE
                for (c in cells) {
                    val yy = y + c[0]
                    val xx = tx + c[1]
                    if (yy >= ROWS) {
                        bad = true
                        break
                    }
                    if (yy >= 0) nb[yy] = nb[yy] or (1 shl xx)
                    if (yy < minR) minR = yy
                    if (yy > maxR) maxR = yy
                }
                if (bad) continue
                var full = 0
                for (rr in 0 until ROWS) {
                    if (nb[rr] == FULL_ROW) full++
                }
                val nb2: IntArray
                if (full > 0) {
                    nb2 = IntArray(ROWS)
                    var dest = ROWS - 1
                    for (rr in ROWS - 1 downTo 0) {
                        if (nb[rr] != FULL_ROW) {
                            nb2[dest] = nb[rr]
                            dest--
                        }
                    }
                } else {
                    nb2 = nb
                }
                val centerRow = (minR + maxR) / 2.0
                val landingH = ROWS - centerRow
                val sc = evaluate(nb2, landingH, full)
                out.add(Placement(rot, tx, px, full, y, y - py, sc, nb2))
            }
        }
        return out
    }

    /**
     * Plans the best move for `active` with 2-ply lookahead (placing `active`, then
     * the next piece) and HOLD. `queue` holds the next pieces (types).
     */
    fun plan(board: IntArray, active: Int, queue: IntArray, hold: Int, canHold: Boolean): Move? {
        val roots = ArrayList<Root>(3)
        val nc0 = if (queue.isNotEmpty()) queue[0] else -1
        val nq0 = if (queue.size > 1) queue.copyOfRange(1, queue.size) else IntArray(0)
        roots.add(Root(false, active, nc0, nq0))
        if (canHold) {
            if (hold == -1) {
                if (queue.isNotEmpty()) {
                    val nc2 = if (queue.size > 1) queue[1] else -1
                    val nq2 = if (queue.size > 2) queue.copyOfRange(2, queue.size) else IntArray(0)
                    roots.add(Root(true, queue[0], nc2, nq2))
                }
            } else if (queue.isNotEmpty()) {
                roots.add(Root(true, hold, queue[0], nq0))
            }
        }
        var bestTotal = Double.NEGATIVE_INFINITY
        var bestMove: Move? = null
        for (root in roots) {
            val opts = placements(board, root.piece)
            for (m in opts) {
                var total = m.score
                if (root.nc >= 0) {
                    val opts2 = placements(m.nb, root.nc)
                    var best2 = Double.NEGATIVE_INFINITY
                    for (m2 in opts2) {
                        if (m2.score > best2) best2 = m2.score
                    }
                    if (best2 > Double.NEGATIVE_INFINITY) total += best2
                }
                if (total > bestTotal) {
                    bestTotal = total
                    bestMove = Move(root.useHold, m.rot, m.tx, m.full, m.landingY, m.drop, m.nb)
                }
            }
        }
        return bestMove
    }
}
