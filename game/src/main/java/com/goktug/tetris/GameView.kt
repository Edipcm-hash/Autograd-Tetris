package com.goktug.tetris

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.SystemClock
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowInsets
import com.goktug.tetris.bot.AutoPlayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class GameView(context: Context, attrs: AttributeSet?) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    private data class PieceDef(
        val type: Int,
        val color: Int,
        val cells: Array<Array<IntArray>>, // [rotation][cell] = [row, col]
    )

    private data class RectBox(val l: Float, val t: Float, val r: Float, val b: Float) {
        fun contains(x: Float, y: Float): Boolean = x >= l && x <= r && y >= t && y <= b
    }

    private data class BoardLayout(
        val safeTopPx: Int,
        val headerH: Int,
        val cell: Int,
        val bx: Int,
        val by: Int,
        val boardW: Int,
        val boardH: Int,
        val cardX: Float,
        val cardY: Float,
        val cardW: Float,
        val cardH: Float,
        val langBtn: RectBox,
        val speedBtn: RectBox,
        val pauseBtn: RectBox,
        val buttons: Array<RectBox>,
    )

    companion object {
        const val COLS = 10
        const val ROWS = 20
        private const val PREFS_NAME = "goktug_prefs"
        private const val KEY_HIGH = "high_score"
        private const val KEY_SPEED = "game_speed"
        private const val KEY_LANG = "lang"
        private val SPEED_FACTORS = floatArrayOf(0.5f, 1f, 2f, 3f, 5f)
        private val SPEED_NAMES_TR = arrayOf("YAVAŞ", "NORMAL", "HIZLI", "ÇOK HIZLI", "TURBO")
        private val SPEED_NAMES_EN = arrayOf("SLOW", "NORMAL", "FAST", "VERY FAST", "TURBO")
        private val SPEED_TEXTS = arrayOf("0.5x", "1x", "2x", "3x", "5x")
        private const val CLEAR_MS = 150L
        private const val AUTO_CLEAR_MS = 18L
        private const val AUTO_STEP_MS = 28L
        private const val LOCK_DELAY_MS = 480L
        private const val MAX_LOCK_RESETS = 15
        private const val REPEAT_DELAY_MS = 220L
        private const val REPEAT_MS = 55L

        private const val MODE_NONE = 0
        private const val MODE_BUTTON = 1
        private const val MODE_GESTURE = 2
        private const val MODE_OVER = 3
        private const val MODE_PAUSED = 4

        private val BUTTON_LABELS_TR = arrayOf("SAKLA", "SOL", "DÖN", "SAĞ", "İN", "BIRAK", "AUTO")
        private val BUTTON_LABELS_EN = arrayOf("HOLD", "LEFT", "ROTATE", "RIGHT", "DOWN", "DROP", "AUTO")

        // SRS duvar-tekmesi tabloları: [fromRotation][testIndex] = [dx, dyUp]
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
    }

    // ---------- Renkler / çizim nesneleri ----------
    private val colBg = Color.rgb(12, 14, 24)
    private val colBoardBg = Color.rgb(19, 22, 38)
    private val colBoardBorder = Color.rgb(46, 52, 82)
    private val colGrid = Color.rgb(30, 34, 56)
    private val colCard = Color.rgb(23, 27, 45)
    private val colCardBorder = Color.rgb(46, 52, 82)
    private val colAccent = Color.rgb(124, 92, 255)
    private val colText = Color.rgb(238, 240, 250)
    private val colTextDim = Color.rgb(138, 144, 168)
    private val colBtn = Color.rgb(26, 31, 52)
    private val colBtnPressed = Color.rgb(54, 46, 120)

    private val typeBold: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
    private val typeMedium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ghostStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val boardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val btnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val btnBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val iconFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val iconStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val iconPath = Path()

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = typeMedium; textAlign = Paint.Align.LEFT }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = typeBold; textAlign = Paint.Align.LEFT }
    private val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = typeMedium; textAlign = Paint.Align.LEFT }
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = typeBold; textAlign = Paint.Align.CENTER }
    private val overlayTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val overlayDimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(220, 9, 11, 20)
    }
    private val btnLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = typeMedium; textAlign = Paint.Align.CENTER }

    // ---------- Cihaz / tercihler ----------
    private val boardHolder: SurfaceHolder = holder
    private val density: Float = context.resources.displayMetrics.density
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ---------- Parça tanımları ----------
    private val pieces: Array<PieceDef> = buildPieces()

    // ---------- Oyun durumu ----------
    private val grid = Array(ROWS) { IntArray(COLS) }
    private val bag = ArrayDeque<Int>()
    private val nextQueue = ArrayDeque<Int>()

    private var currentType = 0
    private var rotation = 0
    private var pieceX = 3
    private var pieceY = 0
    private var holdType = -1
    private var canHold = true

    private var score = 0L
    private var lines = 0
    private var level = 1
    private var highScore: Long = loadHighScore()
    private var savedHighScore = highScore

    private var paused = false
    private var gameOver = false
    private var clearing = false
    private var clearRows: IntArray = IntArray(0)
    private var clearStartMs = 0L
    private var lastDropMs = 0L
    private var grounded = false
    private var groundStartMs = 0L
    private var lockResets = 0

    // ---------- Oto-oyun (AI) ----------
    private var autoPlay = false
    private var autoTarget = 10_000_000L
    private var autoNextAt = 0L
    private var autoGameOverAt = 0L
    private var autoGames = 1
    private var autoMoves = 0
    private var autoStartMs = 0L

    // ---------- Hız seçimi ----------
    private var speedIdx = loadSpeedIndex()
    private var speedMenuOpen = false

    // ---------- Dil (0 = Türkçe, 1 = English) ----------
    private var lang = loadLang()

    private val iconTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = typeBold
        textAlign = Paint.Align.CENTER
    }

    private fun loadHighScore(): Long {
        return try {
            prefs.getLong(KEY_HIGH, 0L)
        } catch (e: ClassCastException) {
            try {
                prefs.getInt(KEY_HIGH, 0).toLong()
            } catch (e2: Exception) {
                0L
            }
        }
    }

    private fun loadSpeedIndex(): Int {
        return prefs.getInt(KEY_SPEED, 1).coerceIn(0, SPEED_FACTORS.size - 1)
    }

    private fun loadLang(): Int = prefs.getInt(KEY_LANG, 0).coerceIn(0, 1)

    private fun t(tr: String, en: String): String = if (lang == 1) en else tr

    private fun buttonLabel(index: Int): String =
        if (lang == 1) BUTTON_LABELS_EN[index] else BUTTON_LABELS_TR[index]

    private fun speedName(index: Int): String =
        if (lang == 1) SPEED_NAMES_EN[index] else SPEED_NAMES_TR[index]

    fun setLanguage(l: Int) {
        synchronized(this@GameView) {
            lang = if (l == 1) 1 else 0
            prefs.edit().putInt(KEY_LANG, lang).apply()
        }
    }

    private fun toggleLanguage() {
        lang = 1 - lang
        prefs.edit().putInt(KEY_LANG, lang).apply()
        android.util.Log.i("GoktugLang", if (lang == 1) "language = English" else "language = Türkçe")
    }

    private fun speedFactor(): Float = SPEED_FACTORS[speedIdx.coerceIn(0, SPEED_FACTORS.size - 1)]

    private fun autoStepMs(): Long = (AUTO_STEP_MS / speedFactor()).toLong().coerceAtLeast(8L)

    private fun autoClearMs(): Long = (AUTO_CLEAR_MS / speedFactor()).toLong().coerceAtLeast(6L)

    fun setSpeedIndex(index: Int) {
        synchronized(this@GameView) {
            speedIdx = index.coerceIn(0, SPEED_FACTORS.size - 1)
            prefs.edit().putInt(KEY_SPEED, speedIdx).apply()
        }
    }

    private fun openSpeedMenu() {
        if (gameOver) return
        speedMenuOpen = true
        paused = true
        repeatButton = -1
    }

    private fun resumeAfterSpeedMenu() {
        speedMenuOpen = false
        if (!gameOver) {
            paused = false
            lastDropMs = SystemClock.elapsedRealtime()
            if (autoPlay) autoNextAt = lastDropMs
        }
    }

    private fun selectSpeed(index: Int) {
        val i = index.coerceIn(0, SPEED_FACTORS.size - 1)
        speedIdx = i
        prefs.edit().putInt(KEY_SPEED, i).apply()
        android.util.Log.i("GoktugSpeed", "speed selected idx=$i ${speedName(i)} ${SPEED_TEXTS[i]} factor=${SPEED_FACTORS[i]}")
        resumeAfterSpeedMenu()
    }

    private fun speedMenuRects(): Array<RectBox> {
        val w = width
        val h = height
        val bw = min(w * 0.72f, 320f * density)
        val bh = 58f * density
        val gap = 12f * density
        val total = 5 * bh + 4 * gap
        val top = h * 0.5f - total / 2f + 46f * density
        val l = (w - bw) / 2f
        return Array(5) { i ->
            RectBox(l, top + i * (bh + gap), l + bw, top + i * (bh + gap) + bh)
        }
    }

    private fun handleSpeedMenuTap(x: Float, y: Float) {
        val rects = speedMenuRects()
        for (i in rects.indices) {
            if (rects[i].contains(x, y)) {
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                selectSpeed(i)
                return
            }
        }
        resumeAfterSpeedMenu()
    }

    @Volatile private var running = true
    private var gameThread: Thread? = null

    private var safeTop = 0
    private var safeBottom = 0

    // ---------- Dokunmatik durum ----------
    private var pressMode = MODE_NONE
    private var pressedButton = -1
    private var repeatButton = -1
    private var nextRepeatAt = 0L
    private var downX = 0f
    private var downY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var downTimeMs = 0L

    constructor(context: Context) : this(context, null)

    init {
        boardHolder.addCallback(this)
        setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cutout = insets.getInsets(WindowInsets.Type.displayCutout())
                safeTop = cutout.top
                safeBottom = cutout.bottom
            } else {
                @Suppress("DEPRECATION")
                safeTop = 0
                @Suppress("DEPRECATION")
                safeBottom = 0
            }
            insets
        }
        isFocusable = true
        resetGame()
    }

    fun pauseFromHost() {
        synchronized(this@GameView) {
            if (!gameOver) paused = true
            commitHighScore()
        }
    }

    /** Etkinleştirildiğinde oyun kendi kendine (AI ile) hızlıca oynar. */
    fun setAutoPlay(on: Boolean, target: Long) {
        synchronized(this@GameView) {
            autoTarget = target
            autoPlay = on
            if (on) {
                resetGame()
                autoStartMs = SystemClock.elapsedRealtime()
                autoMoves = 0
                autoGames = 1
                autoGameOverAt = 0L
                autoNextAt = autoStartMs
                paused = false
                android.util.Log.i(
                    "GoktugAuto",
                    if (autoTarget <= 0L) "ENDLESS autoplay started" else "autoplay started target=$autoTarget"
                )
            }
        }
    }

    private fun toggleAuto() {
        val now = SystemClock.elapsedRealtime()
        if (autoPlay) {
            autoPlay = false
            lastDropMs = now
            android.util.Log.i("GoktugAuto", "autoplay stopped by user at score=$score lines=$lines level=$level")
        } else {
            autoPlay = true
            autoTarget = 0L
            autoStartMs = now
            autoMoves = 0
            autoGames = 1
            autoGameOverAt = 0L
            autoNextAt = now
            paused = false
            repeatButton = -1
            android.util.Log.i("GoktugAuto", "ENDLESS autoplay started by button score=$score lines=$lines level=$level")
        }
    }

    private fun autoOneMove(now: Long) {
        val occ = IntArray(ROWS)
        for (r in 0 until ROWS) {
            var bits = 0
            for (c in 0 until COLS) {
                if (grid[r][c] != 0) bits = bits or (1 shl c)
            }
            occ[r] = bits
        }
        val q = nextQueue.toIntArray()
        val mv = AutoPlayer.plan(occ, currentType, q, holdType, canHold) ?: return
        if (mv.useHold) {
            holdPiece()
        }
        rotation = mv.rot
        pieceX = mv.tx
        pieceY = mv.landingY
        grounded = false
        score += mv.drop * 2L
        if (score > highScore) highScore = score
        autoMoves++
        lockPiece()
        lastDropMs = now
        if (autoPlay && autoTarget > 0 && score >= autoTarget) {
            autoPlay = false
            commitHighScore()
            val el = (now - autoStartMs) / 1000
            android.util.Log.i("GoktugAuto", "TARGET reached score=$score lines=$lines level=$level moves=$autoMoves elapsed=${el}s")
        }
        if (autoMoves % 500 == 0) {
            commitHighScore()
            val el = (now - autoStartMs) / 1000
            android.util.Log.i("GoktugAuto", "moves=$autoMoves score=$score lines=$lines level=$level games=$autoGames elapsed=${el}s")
        }
    }

    // ---------- Parça inşası ----------
    private fun rotateMatrix(m: Array<IntArray>): Array<IntArray> {
        val n = m.size
        return Array(n) { r -> IntArray(n) { c -> m[n - 1 - c][r] } }
    }

    private fun matrixToCells(m: Array<IntArray>): Array<IntArray> {
        val out = ArrayList<IntArray>()
        for (r in m.indices) {
            for (c in m[r].indices) {
                if (m[r][c] == 1) out.add(intArrayOf(r, c))
            }
        }
        return out.toTypedArray()
    }

    private fun buildPieces(): Array<PieceDef> {
        val bases = arrayOf(
            // I
            arrayOf(
                intArrayOf(0, 0, 0, 0),
                intArrayOf(1, 1, 1, 1),
                intArrayOf(0, 0, 0, 0),
                intArrayOf(0, 0, 0, 0),
            ),
            // O
            arrayOf(
                intArrayOf(1, 1),
                intArrayOf(1, 1),
            ),
            // T
            arrayOf(
                intArrayOf(0, 1, 0),
                intArrayOf(1, 1, 1),
                intArrayOf(0, 0, 0),
            ),
            // S
            arrayOf(
                intArrayOf(0, 1, 1),
                intArrayOf(1, 1, 0),
                intArrayOf(0, 0, 0),
            ),
            // Z
            arrayOf(
                intArrayOf(1, 1, 0),
                intArrayOf(0, 1, 1),
                intArrayOf(0, 0, 0),
            ),
            // J
            arrayOf(
                intArrayOf(1, 0, 0),
                intArrayOf(1, 1, 1),
                intArrayOf(0, 0, 0),
            ),
            // L
            arrayOf(
                intArrayOf(0, 0, 1),
                intArrayOf(1, 1, 1),
                intArrayOf(0, 0, 0),
            ),
        )
        val colors = intArrayOf(
            Color.rgb(0, 210, 225),   // I
            Color.rgb(245, 205, 45),  // O
            Color.rgb(170, 95, 240),  // T
            Color.rgb(65, 215, 120),  // S
            Color.rgb(240, 75, 95),   // Z
            Color.rgb(66, 130, 250),  // J
            Color.rgb(250, 150, 55),  // L
        )
        return Array(7) { t ->
            var m = bases[t]
            val rots = Array(4) {
                val cells = matrixToCells(m)
                m = rotateMatrix(m)
                cells
            }
            PieceDef(t, colors[t], rots)
        }
    }

    // ---------- Rastgelelik (7-bag) ----------
    private fun nextFromBag(): Int {
        if (bag.isEmpty()) {
            bag.addAll((0..6).toList().shuffled())
        }
        return bag.removeFirst()
    }

    // ---------- Yerleşim ----------
    private fun computeLayout(): BoardLayout {
        val w = width
        val h = height
        val top = safeTop
        val pad = 16f * density
        val headerH = min((h - top) * 0.15f, w * 0.32f).toInt().coerceAtLeast((140f * density).toInt())
        val controlsH = 68f * density
        val gap = 10f * density
        val bottomPad = max(safeBottom, (8f * density).toInt())
        val btnTop = h - bottomPad - controlsH
        val boardTop = top + headerH + gap
        val boardBottom = btnTop - gap
        val availH = (boardBottom - boardTop).coerceAtLeast(1f)
        val cell = min(((w - 2f * pad) / COLS).toInt(), (availH / ROWS).toInt()).coerceAtLeast(4)
        val boardW = cell * COLS
        val boardH = cell * ROWS
        val bx = (w - boardW) / 2
        val by = boardTop.toInt() + (availH.toInt() - boardH) / 2

        val cardW = min(w * 0.32f, 200f * density)
        val cardH = headerH - 12f * density
        val cardX = w - pad - cardW
        val cardY = top + 6f * density

        val pauseSize = 24f * density
        val pauseBtn = RectBox(
            cardX - 12f * density - pauseSize,
            top + 18f * density,
            cardX - 12f * density,
            top + 18f * density + pauseSize,
        )
        val speedW = 50f * density
        val speedGap = 6f * density
        val speedBtn = RectBox(
            pauseBtn.l - speedGap - speedW,
            pauseBtn.t,
            pauseBtn.l - speedGap,
            pauseBtn.b,
        )
        val langW = 32f * density
        val langBtn = RectBox(
            speedBtn.l - speedGap - langW,
            speedBtn.t,
            speedBtn.l - speedGap,
            speedBtn.b,
        )

        val btnGap = 5f * density
        val btnW = (w - 2f * pad - btnGap * 6f) / 7f
        val buttons = Array(7) { i ->
            val l = pad + i * (btnW + btnGap)
            RectBox(l, btnTop, l + btnW, btnTop + controlsH)
        }

        return BoardLayout(top, headerH, cell, bx, by, boardW, boardH, cardX, cardY, cardW, cardH, langBtn, speedBtn, pauseBtn, buttons)
    }

    // ---------- Oyun mantığı ----------
    private fun cellsOf(type: Int, rot: Int): Array<IntArray> = pieces[type].cells[rot]

    private fun collides(cells: Array<IntArray>, px: Int, py: Int): Boolean {
        for (c in cells) {
            val x = px + c[1]
            val y = py + c[0]
            if (x < 0 || x >= COLS || y >= ROWS) return true
            if (y >= 0 && grid[y][x] != 0) return true
        }
        return false
    }

    private fun spawn(type: Int) {
        currentType = type
        rotation = 0
        pieceX = if (type == 1) 4 else 3
        pieceY = if (type == 0) -1 else 0
        grounded = false
        groundStartMs = 0L
        lockResets = 0
        if (collides(cellsOf(currentType, 0), pieceX, pieceY)) {
            gameOver = true
            commitHighScore()
        }
    }

    private fun spawnNext() {
        canHold = true
        val t = nextQueue.removeFirst()
        nextQueue.addLast(nextFromBag())
        spawn(t)
    }

    private fun resetGame() {
        if (score > highScore) highScore = score
        commitHighScore()
        for (y in 0 until ROWS) grid[y].fill(0)
        score = 0L
        lines = 0
        level = 1
        holdType = -1
        canHold = true
        gameOver = false
        paused = false
        clearing = false
        clearRows = IntArray(0)
        pressMode = MODE_NONE
        pressedButton = -1
        repeatButton = -1
        bag.clear()
        nextQueue.clear()
        repeat(3) { nextQueue.addLast(nextFromBag()) }
        spawnNext()
        lastDropMs = SystemClock.elapsedRealtime()
    }

    private fun commitHighScore() {
        if (highScore > savedHighScore) {
            savedHighScore = highScore
            prefs.edit().putLong(KEY_HIGH, highScore).apply()
        }
    }

    private fun moveLeft() {
        if (collides(cellsOf(currentType, rotation), pieceX - 1, pieceY)) return
        pieceX--
        onPieceMoved()
    }

    private fun moveRight() {
        if (collides(cellsOf(currentType, rotation), pieceX + 1, pieceY)) return
        pieceX++
        onPieceMoved()
    }

    /** Parça yerdeyken yapılan başarılı hareket/dönüş kilitleme süresini sıfırlar (SRS lock delay). */
    private fun onPieceMoved() {
        if (grounded && lockResets < MAX_LOCK_RESETS) {
            lockResets++
            groundStartMs = SystemClock.elapsedRealtime()
        }
    }

    private fun rotateCW() {
        if (clearing || paused || gameOver) return
        val from = rotation
        val to = (from + 1) % 4
        val tests = when (currentType) {
            0 -> KICKS_I[from]
            1 -> KICKS_O[0]
            else -> KICKS_JLSTZ[from]
        }
        val target = cellsOf(currentType, to)
        for (k in tests) {
            val nx = pieceX + k[0]
            val ny = pieceY - k[1]
            if (!collides(target, nx, ny)) {
                pieceX = nx
                pieceY = ny
                rotation = to
                onPieceMoved()
                return
            }
        }
    }

    private fun softDropStep() {
        if (paused || gameOver || clearing) return
        val cells = cellsOf(currentType, rotation)
        if (!collides(cells, pieceX, pieceY + 1)) {
            pieceY++
            score++
            grounded = false
            lastDropMs = SystemClock.elapsedRealtime()
            if (score > highScore) highScore = score
        } else {
            if (!grounded) {
                grounded = true
                groundStartMs = SystemClock.elapsedRealtime()
                lockResets = 0
            }
        }
    }

    private fun gravityStep() {
        val cells = cellsOf(currentType, rotation)
        if (!collides(cells, pieceX, pieceY + 1)) {
            pieceY++
            grounded = false
        }
    }

    private fun hardDrop() {
        if (paused || gameOver || clearing) return
        val cells = cellsOf(currentType, rotation)
        var dropped = 0
        while (!collides(cells, pieceX, pieceY + 1)) {
            pieceY++
            dropped++
        }
        score += dropped * 2L
        if (score > highScore) highScore = score
        lockPiece()
    }

    private fun lockPiece() {
        val color = pieces[currentType].color
        for (c in cellsOf(currentType, rotation)) {
            val x = pieceX + c[1]
            val y = pieceY + c[0]
            if (y in 0 until ROWS && x in 0 until COLS) {
                grid[y][x] = color
            }
        }
        val full = ArrayList<Int>()
        for (y in 0 until ROWS) {
            if (grid[y].all { it != 0 }) full.add(y)
        }
        if (full.isNotEmpty()) {
            clearing = true
            clearRows = full.toIntArray()
            clearStartMs = SystemClock.elapsedRealtime()
            repeatButton = -1
        } else {
            spawnNext()
            lastDropMs = SystemClock.elapsedRealtime()
        }
    }

    private fun finishClearing() {
        val n = clearRows.size
        removeRows(clearRows)
        val base = when (n) {
            1 -> 100
            2 -> 300
            3 -> 500
            else -> 800
        }
        score += base.toLong() * level.toLong()
        if (score > highScore) highScore = score
        lines += n
        level = lines / 10 + 1
        clearing = false
        clearRows = IntArray(0)
        spawnNext()
        lastDropMs = SystemClock.elapsedRealtime()
    }

    private fun removeRows(rows: IntArray) {
        val mark = BooleanArray(ROWS)
        for (r in rows) if (r in 0 until ROWS) mark[r] = true
        var dest = ROWS - 1
        for (src in ROWS - 1 downTo 0) {
            if (mark[src]) continue
            grid[dest] = grid[src].clone()
            dest--
        }
        while (dest >= 0) {
            grid[dest] = IntArray(COLS)
            dest--
        }
    }

    private fun gravityIntervalMs(): Long =
        ((800L - (level - 1) * 70L).coerceAtLeast(80L) / speedFactor()).toLong().coerceAtLeast(16L)

    private fun holdPiece() {
        if (paused || gameOver || clearing || !canHold) return
        canHold = false
        val cur = currentType
        if (holdType == -1) {
            holdType = cur
            spawnNext()
        } else {
            val h = holdType
            holdType = cur
            spawn(h)
        }
        canHold = false
        lastDropMs = SystemClock.elapsedRealtime()
    }

    private fun applyButtonAction(index: Int) {
        if (paused || gameOver || clearing) return
        when (index) {
            0 -> holdPiece()
            1 -> moveLeft()
            2 -> rotateCW()
            3 -> moveRight()
            4 -> softDropStep()
            5 -> hardDrop()
            6 -> toggleAuto()
        }
    }

    // ---------- Çizim ----------
    private fun drawBlock(canvas: Canvas, x: Float, y: Float, size: Float, color: Int, alpha: Int) {
        val inset = max(1.2f, size * 0.035f)
        val r = size * 0.18f
        val rr = RectF(x + inset, y + inset, x + size - inset, y + size - inset)
        cellPaint.color = if (alpha >= 255) color else Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawRoundRect(rr, r, r, cellPaint)
        if (alpha >= 200) {
            highlightPaint.color = Color.argb(42, 255, 255, 255)
            val hx = x + inset + size * 0.09f
            val hy = y + inset + size * 0.08f
            val hr = RectF(hx, hy, x + size - inset - size * 0.14f, y + size * 0.40f)
            canvas.drawRoundRect(hr, r * 0.65f, r * 0.65f, highlightPaint)
        }
    }

    private fun drawGhost(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
        val inset = max(1.2f, size * 0.035f)
        val r = size * 0.18f
        val rr = RectF(x + inset, y + inset, x + size - inset, y + size - inset)
        cellPaint.color = Color.argb(38, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawRoundRect(rr, r, r, cellPaint)
        ghostStrokePaint.color = Color.argb(120, Color.red(color), Color.green(color), Color.blue(color))
        ghostStrokePaint.strokeWidth = max(1.5f, size * 0.045f)
        canvas.drawRoundRect(rr, r, r, ghostStrokePaint)
    }

    private fun render(canvas: Canvas) {
        val lay = computeLayout()
        val w = width
        val h = height
        val cell = lay.cell
        val cellF = cell.toFloat()
        canvas.drawColor(colBg)

        // --- Tahta kartı ---
        val padB = 5f * density
        boardBgPaint.color = colBoardBg
        val boardCard = RectF(
            lay.bx - padB, lay.by - padB,
            lay.bx + lay.boardW + padB, lay.by + lay.boardH + padB,
        )
        val cardRad = 9f * density
        canvas.drawRoundRect(boardCard, cardRad, cardRad, boardBgPaint)
        borderPaint.color = colBoardBorder
        borderPaint.strokeWidth = 1.5f * density
        canvas.drawRoundRect(boardCard, cardRad, cardRad, borderPaint)

        // --- Izgara ---
        gridPaint.color = colGrid
        gridPaint.strokeWidth = 1f
        val bxF = lay.bx.toFloat()
        val byF = lay.by.toFloat()
        for (x in 1 until COLS) {
            val px = bxF + x * cellF
            canvas.drawLine(px, byF, px, byF + lay.boardH, gridPaint)
        }
        for (y in 1 until ROWS) {
            val py = byF + y * cellF
            canvas.drawLine(bxF, py, bxF + lay.boardW, py, gridPaint)
        }

        // --- Sabit bloklar ---
        for (y in 0 until ROWS) {
            for (x in 0 until COLS) {
                val c = grid[y][x]
                if (c != 0) drawBlock(canvas, bxF + x * cellF, byF + y * cellF, cellF, c, 255)
            }
        }

        // --- Satır silme parlaması ---
        if (clearing) {
            for (y in clearRows) {
                for (x in 0 until COLS) {
                    drawBlock(canvas, bxF + x * cellF, byF + y * cellF, cellF, Color.WHITE, 225)
                }
            }
        }

        // --- Hayalet ve aktif parça ---
        if (!gameOver && !clearing) {
            val color = pieces[currentType].color
            val cells = cellsOf(currentType, rotation)
            var gy = pieceY
            while (!collides(cells, pieceX, gy + 1)) gy++
            for (c in cells) {
                val x = pieceX + c[1]
                val y = gy + c[0]
                if (y in 0 until ROWS && x in 0 until COLS) {
                    drawGhost(canvas, bxF + x * cellF, byF + y * cellF, cellF, color)
                }
            }
            for (c in cells) {
                val x = pieceX + c[1]
                val y = pieceY + c[0]
                if (y in 0 until ROWS && x in 0 until COLS) {
                    drawBlock(canvas, bxF + x * cellF, byF + y * cellF, cellF, color, 255)
                }
            }
        }

        // --- Üst panel ---
        val top = lay.safeTopPx.toFloat()
        val padX = 18f * density
        val hsText = t("REKOR", "BEST") + " " + highScore
        val hdrSize = when {
            hsText.length <= 15 -> 12f
            hsText.length <= 19 -> 10.5f
            else -> 9f
        } * density
        labelPaint.color = colTextDim
        labelPaint.textSize = hdrSize
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(t("SKOR", "SCORE"), padX, top + 32f * density, labelPaint)

        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(hsText, lay.langBtn.l - 6f * density, top + 32f * density, labelPaint)
        labelPaint.textAlign = Paint.Align.LEFT
        labelPaint.textSize = 12f * density

        valuePaint.color = colText
        val scoreText = score.toString()
        valuePaint.textSize = when {
            scoreText.length <= 8 -> 30f
            scoreText.length <= 11 -> 24f
            scoreText.length <= 14 -> 19f
            scoreText.length <= 17 -> 15f
            else -> 13f
        } * density
        canvas.drawText(scoreText, padX, top + 66f * density, valuePaint)

        statPaint.color = colTextDim
        statPaint.textSize = 12f * density
        val statsText = "${t("SEVİYE", "LEVEL")} $level    ${t("SATIR", "LINES")} $lines" + when {
            autoPlay && autoTarget <= 0L -> "    AUTO ∞"
            autoPlay -> "    AUTO"
            else -> ""
        }
        canvas.drawText(statsText, padX, top + lay.headerH - 14f * density, statPaint)

        // --- Duraklat düğmesi ---
        if (!gameOver) {
            val lr = lay.langBtn
            cardPaint.color = colCard
            canvas.drawRoundRect(lr.l, lr.t, lr.r, lr.b, 10f * density, 10f * density, cardPaint)
            cardBorderPaint.color = colCardBorder
            cardBorderPaint.strokeWidth = 1.4f * density
            canvas.drawRoundRect(lr.l, lr.t, lr.r, lr.b, 10f * density, 10f * density, cardBorderPaint)
            btnLabelPaint.color = colText
            btnLabelPaint.textSize = 10f * density
            btnLabelPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(if (lang == 1) "EN" else "TR", (lr.l + lr.r) / 2f, (lr.t + lr.b) / 2f + 3.4f * density, btnLabelPaint)

            val sr = lay.speedBtn
            cardPaint.color = colCard
            canvas.drawRoundRect(sr.l, sr.t, sr.r, sr.b, 10f * density, 10f * density, cardPaint)
            cardBorderPaint.color = colCardBorder
            cardBorderPaint.strokeWidth = 1.4f * density
            canvas.drawRoundRect(sr.l, sr.t, sr.r, sr.b, 10f * density, 10f * density, cardBorderPaint)
            btnLabelPaint.color = colText
            btnLabelPaint.textSize = 9.5f * density
            btnLabelPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(
                t("HIZ", "SPD") + " " + SPEED_TEXTS[speedIdx.coerceIn(0, SPEED_TEXTS.size - 1)],
                (sr.l + sr.r) / 2f, (sr.t + sr.b) / 2f + 3.3f * density, btnLabelPaint
            )

            val pr = lay.pauseBtn
            cardPaint.color = colCard
            canvas.drawRoundRect(pr.l, pr.t, pr.r, pr.b, 10f * density, 10f * density, cardPaint)
            cardBorderPaint.color = colCardBorder
            cardBorderPaint.strokeWidth = 1.4f * density
            canvas.drawRoundRect(pr.l, pr.t, pr.r, pr.b, 10f * density, 10f * density, cardBorderPaint)
            val pcx = (pr.l + pr.r) / 2f
            val pcy = (pr.t + pr.b) / 2f
            iconFillPaint.color = colText
            val bw = 2.2f * density
            val bh = 8f * density
            canvas.drawRoundRect(pcx - 5.5f * density, pcy - bh, pcx - 5.5f * density + bw, pcy + bh, 1.2f * density, 1.2f * density, iconFillPaint)
            canvas.drawRoundRect(pcx + 5.5f * density - bw, pcy - bh, pcx + 5.5f * density, pcy + bh, 1.2f * density, 1.2f * density, iconFillPaint)
        }

        // --- Sonraki parçalar kartı ---
        val cx = lay.cardX
        val cy = lay.cardY
        val cw = lay.cardW
        val ch = lay.cardH
        cardPaint.color = colCard
        canvas.drawRoundRect(cx, cy, cx + cw, cy + ch, 12f * density, 12f * density, cardPaint)
        cardBorderPaint.color = colCardBorder
        cardBorderPaint.strokeWidth = 1.4f * density
        canvas.drawRoundRect(cx, cy, cx + cw, cy + ch, 12f * density, 12f * density, cardBorderPaint)

        labelPaint.color = colTextDim
        labelPaint.textSize = 11f * density
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(t("SONRAKİ", "NEXT"), cx + 12f * density, cy + 22f * density, labelPaint)

        val areaTop = cy + 30f * density
        val areaBottom = cy + ch - 8f * density
        val rowH = (areaBottom - areaTop) / 3f
        var rowIndex = 0
        for (t in nextQueue) {
            if (rowIndex >= 3) break
            val cells = cellsOf(t, 0)
            var minR = Int.MAX_VALUE
            var maxR = 0
            var minC = Int.MAX_VALUE
            var maxC = 0
            for (c in cells) {
                minR = min(minR, c[0]); maxR = max(maxR, c[0])
                minC = min(minC, c[1]); maxC = max(maxC, c[1])
            }
            val cols = maxC - minC + 1
            val rows = maxR - minR + 1
            val innerW = cw - 24f * density - 8f * density
            val mini = min(innerW / cols, rowH / rows).coerceAtMost(13f * density).coerceAtLeast(4f)
            val pw = cols * mini
            val ph = rows * mini
            val px0 = cx + (cw - pw) / 2f
            val py0 = areaTop + rowIndex * rowH + (rowH - ph) / 2f
            val color = pieces[t].color
            for (c in cells) {
                drawBlock(
                    canvas,
                    px0 + (c[1] - minC) * mini,
                    py0 + (c[0] - minR) * mini,
                    mini, color, 255,
                )
            }
            rowIndex++
        }

        // --- Alt kontrol düğmeleri ---
        for (i in 0 until 7) {
            drawButton(canvas, lay.buttons[i], i, pressedButton == i || (i == 6 && autoPlay))
        }

        // --- Oyun sonu / duraklatma katmanları ---
        if (gameOver) {
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), overlayDimPaint)
            titlePaint.color = colText
            titlePaint.textSize = 23f * density
            canvas.drawText(t("OYUN BİTTİ", "GAME OVER"), w / 2f, h * 0.40f, titlePaint)
            overlayTextPaint.color = colText
            overlayTextPaint.typeface = typeBold
            overlayTextPaint.textSize = 15f * density
            canvas.drawText(t("Skor: $score", "Score: $score"), w / 2f, h * 0.475f, overlayTextPaint)
            overlayTextPaint.typeface = typeMedium
            overlayTextPaint.color = colTextDim
            overlayTextPaint.textSize = 11f * density
            canvas.drawText(t("Rekor: $highScore", "Best: $highScore"), w / 2f, h * 0.525f, overlayTextPaint)
            overlayTextPaint.color = colText
            overlayTextPaint.textSize = 12f * density
            canvas.drawText(t("Yeniden başlamak için dokun", "Tap to restart"), w / 2f, h * 0.61f, overlayTextPaint)
        } else if (speedMenuOpen) {
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), overlayDimPaint)
            val rects = speedMenuRects()
            titlePaint.color = colText
            titlePaint.textSize = 20f * density
            canvas.drawText(t("OYUN HIZI", "GAME SPEED"), w / 2f, rects[0].t - 46f * density, titlePaint)
            for (i in rects.indices) {
                val r = rects[i]
                val sel = i == speedIdx
                val rad = (r.b - r.t) / 2f
                btnPaint.color = if (sel) colAccent else colBtn
                canvas.drawRoundRect(r.l, r.t, r.r, r.b, rad, rad, btnPaint)
                if (!sel) {
                    btnBorderPaint.color = colCardBorder
                    btnBorderPaint.strokeWidth = 1.4f * density
                    canvas.drawRoundRect(r.l, r.t, r.r, r.b, rad, rad, btnBorderPaint)
                }
                val cy = (r.t + r.b) / 2f + 4.6f * density
                btnLabelPaint.textSize = 13f * density
                btnLabelPaint.textAlign = Paint.Align.LEFT
                btnLabelPaint.color = if (sel) Color.WHITE else colText
                canvas.drawText(speedName(i), r.l + 26f * density, cy, btnLabelPaint)
                btnLabelPaint.textAlign = Paint.Align.RIGHT
                btnLabelPaint.color = if (sel) Color.WHITE else colAccent
                canvas.drawText(SPEED_TEXTS[i], r.r - 26f * density, cy, btnLabelPaint)
            }
            btnLabelPaint.textAlign = Paint.Align.CENTER
            overlayTextPaint.color = colTextDim
            overlayTextPaint.typeface = typeMedium
            overlayTextPaint.textSize = 11f * density
            canvas.drawText(t("Seçmek için bir hıza dokun", "Tap a speed to select"), w / 2f, rects[4].b + 46f * density, overlayTextPaint)
        } else if (paused) {
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), overlayDimPaint)
            titlePaint.color = colText
            titlePaint.textSize = 20f * density
            canvas.drawText(t("DURAKLATILDI", "PAUSED"), w / 2f, h * 0.44f, titlePaint)
            overlayTextPaint.color = colText
            overlayTextPaint.typeface = typeMedium
            overlayTextPaint.textSize = 12f * density
            canvas.drawText(t("Devam etmek için dokun", "Tap to resume"), w / 2f, h * 0.52f, overlayTextPaint)
        }
    }

    private fun drawButton(canvas: Canvas, r: RectBox, index: Int, pressed: Boolean) {
        val rad = 13f * density
        btnPaint.color = if (pressed) colBtnPressed else colBtn
        canvas.drawRoundRect(r.l, r.t, r.r, r.b, rad, rad, btnPaint)
        btnBorderPaint.color = if (pressed) colAccent else colCardBorder
        btnBorderPaint.strokeWidth = (if (pressed) 2.2f else 1.4f) * density
        canvas.drawRoundRect(r.l, r.t, r.r, r.b, rad, rad, btnBorderPaint)

        val cx = (r.l + r.r) / 2f
        val iconCy = r.t + (r.b - r.t) * 0.38f
        val icol = if (pressed) Color.WHITE else colText
        iconFillPaint.color = icol
        iconStrokePaint.color = icol
        iconStrokePaint.strokeWidth = 4f * density
        val s = 11f * density
        val p = iconPath
        when (index) {
            0 -> { // SAKLA: tutulan parça (yoksa kutu simgesi)
                if (holdType >= 0) {
                    val cells = cellsOf(holdType, 0)
                    var minR = Int.MAX_VALUE
                    var maxR = 0
                    var minC = Int.MAX_VALUE
                    var maxC = 0
                    for (c in cells) {
                        minR = min(minR, c[0]); maxR = max(maxR, c[0])
                        minC = min(minC, c[1]); maxC = max(maxC, c[1])
                    }
                    val cols = maxC - minC + 1
                    val rows = maxR - minR + 1
                    val boxW = 34f * density
                    val boxH = 24f * density
                    val mini = min(boxW / cols, boxH / rows).coerceAtMost(10f * density).coerceAtLeast(3f)
                    val pw = cols * mini
                    val ph = rows * mini
                    val px0 = cx - pw / 2f
                    val py0 = iconCy - ph / 2f
                    val alpha = if (canHold) 255 else 110
                    val color = pieces[holdType].color
                    for (c in cells) {
                        drawBlock(
                            canvas,
                            px0 + (c[1] - minC) * mini,
                            py0 + (c[0] - minR) * mini,
                            mini, color, alpha,
                        )
                    }
                } else {
                    val bw = 15f * density
                    val bh = 12f * density
                    val alpha = if (canHold) 255 else 110
                    iconStrokePaint.color = Color.argb(alpha, Color.red(icol), Color.green(icol), Color.blue(icol))
                    iconFillPaint.color = Color.argb(alpha, Color.red(icol), Color.green(icol), Color.blue(icol))
                    canvas.drawRoundRect(cx - bw, iconCy - bh + 2f * density, cx + bw, iconCy + bh, 5f * density, 5f * density, iconStrokePaint)
                    canvas.drawRoundRect(cx - 6f * density, iconCy - 5f * density, cx + 6f * density, iconCy + 5f * density, 2.5f * density, 2.5f * density, iconFillPaint)
                }
            }
            1 -> { // SOL
                p.reset()
                p.moveTo(cx - s, iconCy)
                p.lineTo(cx + s * 0.85f, iconCy - s)
                p.lineTo(cx + s * 0.85f, iconCy + s)
                p.close()
                canvas.drawPath(p, iconFillPaint)
            }
            2 -> { // DÖN
                val rad2 = 14f * density
                val rect = RectF(cx - rad2, iconCy - rad2, cx + rad2, iconCy + rad2)
                canvas.drawArc(rect, -50f, 285f, false, iconStrokePaint)
                val ang = 235.0 * PI / 180.0
                val ex = cx + rad2 * cos(ang).toFloat()
                val ey = iconCy + rad2 * sin(ang).toFloat()
                val tang = ang + PI / 2
                val tx = cos(tang).toFloat()
                val ty = sin(tang).toFloat()
                val nx = -ty
                val ny = tx
                val head = 7f * density
                p.reset()
                p.moveTo(ex + tx * head * 0.6f, ey + ty * head * 0.6f)
                p.lineTo(ex - tx * head + nx * head * 0.85f, ey - ty * head + ny * head * 0.85f)
                p.lineTo(ex - tx * head - nx * head * 0.85f, ey - ty * head - ny * head * 0.85f)
                p.close()
                canvas.drawPath(p, iconFillPaint)
            }
            3 -> { // SAĞ
                p.reset()
                p.moveTo(cx + s, iconCy)
                p.lineTo(cx - s * 0.85f, iconCy - s)
                p.lineTo(cx - s * 0.85f, iconCy + s)
                p.close()
                canvas.drawPath(p, iconFillPaint)
            }
            4 -> { // İN
                p.reset()
                p.moveTo(cx, iconCy + s)
                p.lineTo(cx - s, iconCy - s * 0.85f)
                p.lineTo(cx + s, iconCy - s * 0.85f)
                p.close()
                canvas.drawPath(p, iconFillPaint)
            }
            5 -> { // BIRAK
                val yy = iconCy - 4f * density
                p.reset()
                p.moveTo(cx, yy + s)
                p.lineTo(cx - s, yy - s * 0.75f)
                p.lineTo(cx + s, yy - s * 0.75f)
                p.close()
                canvas.drawPath(p, iconFillPaint)
                canvas.drawLine(cx - s, iconCy + s * 1.15f, cx + s, iconCy + s * 1.15f, iconStrokePaint)
            }
            else -> { // AUTO (∞)
                iconTextPaint.color = icol
                iconTextPaint.textSize = 26f * density
                canvas.drawText("∞", cx, iconCy + 9f * density, iconTextPaint)
            }
        }

        btnLabelPaint.color = if (pressed) Color.WHITE else colTextDim
        btnLabelPaint.textSize = 10.5f * density
        canvas.drawText(buttonLabel(index), cx, r.b - 11f * density, btnLabelPaint)
    }

    // ---------- Dokunmatik kontrol ----------
    override fun onTouchEvent(event: MotionEvent): Boolean {
        synchronized(this@GameView) {
            val lay = computeLayout()
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    lastX = event.x
                    lastY = event.y
                    downTimeMs = SystemClock.elapsedRealtime()
                    if (speedMenuOpen) {
                        handleSpeedMenuTap(event.x, event.y)
                        pressMode = MODE_NONE
                        return true
                    }
                    if (gameOver) {
                        pressMode = MODE_OVER
                        return true
                    }
                    if (paused) {
                        pressMode = MODE_PAUSED
                        return true
                    }
                    if (lay.langBtn.contains(event.x, event.y)) {
                        toggleLanguage()
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        pressMode = MODE_NONE
                        return true
                    }
                    if (lay.speedBtn.contains(event.x, event.y)) {
                        openSpeedMenu()
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        pressMode = MODE_NONE
                        return true
                    }
                    if (lay.pauseBtn.contains(event.x, event.y)) {
                        paused = true
                        commitHighScore()
                        pressMode = MODE_NONE
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        return true
                    }
                    var hit = -1
                    for (i in lay.buttons.indices) {
                        if (lay.buttons[i].contains(event.x, event.y)) {
                            hit = i
                            break
                        }
                    }
                    if (hit >= 0) {
                        pressedButton = hit
                        pressMode = MODE_BUTTON
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        applyButtonAction(hit)
                        if (hit == 1 || hit == 3 || hit == 4) {
                            repeatButton = hit
                            nextRepeatAt = SystemClock.elapsedRealtime() + REPEAT_DELAY_MS
                        } else {
                            repeatButton = -1
                        }
                    } else if (event.x >= lay.bx && event.x <= lay.bx + lay.boardW &&
                        event.y >= lay.by && event.y <= lay.by + lay.boardH
                    ) {
                        pressMode = MODE_GESTURE
                    } else {
                        pressMode = MODE_NONE
                    }
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (pressMode == MODE_GESTURE && !paused && !gameOver && !clearing) {
                        val c = lay.cell.toFloat().coerceAtLeast(1f)
                        var dx = event.x - lastX
                        while (dx >= c) {
                            moveRight()
                            lastX += c
                            dx -= c
                        }
                        while (dx <= -c) {
                            moveLeft()
                            lastX -= c
                            dx += c
                        }
                        var dy = event.y - lastY
                        while (dy >= c) {
                            softDropStep()
                            lastY += c
                            dy -= c
                        }
                        if (event.y < lastY) lastY = event.y
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    when (pressMode) {
                        MODE_OVER -> resetGame()
                        MODE_PAUSED -> {
                            paused = false
                            lastDropMs = SystemClock.elapsedRealtime()
                            if (grounded) groundStartMs = lastDropMs
                        }
                        MODE_GESTURE -> {
                            if (!paused && !gameOver && !clearing) {
                                // Parmak kalkarken kalan sürükleme mesafesini de uygula
                                // (son MOVE olayları hedefe ulaşmadan kesilebilir).
                                val c = lay.cell.toFloat().coerceAtLeast(1f)
                                var hx = event.x - lastX
                                while (hx >= c) {
                                    moveRight()
                                    lastX += c
                                    hx -= c
                                }
                                while (hx <= -c) {
                                    moveLeft()
                                    lastX -= c
                                    hx += c
                                }
                                var vy = event.y - lastY
                                while (vy >= c) {
                                    softDropStep()
                                    lastY += c
                                    vy -= c
                                }
                                val dx = abs(event.x - downX)
                                val dy = event.y - downY
                                val dt = SystemClock.elapsedRealtime() - downTimeMs
                                if (dy >= c * 2f && dt < 500L && dx < c * 1.5f) {
                                    hardDrop()
                                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                } else if (dx < c * 0.6f && abs(dy) < c * 0.6f && dt < 350L) {
                                    rotateCW()
                                }
                            }
                        }
                    }
                    pressedButton = -1
                    repeatButton = -1
                    pressMode = MODE_NONE
                    return true
                }

                MotionEvent.ACTION_CANCEL -> {
                    pressedButton = -1
                    repeatButton = -1
                    pressMode = MODE_NONE
                    return true
                }
            }
            return true
        }
    }

    // ---------- Yüzey döngüsü ----------
    override fun surfaceCreated(holder: SurfaceHolder) {
        running = true
        gameThread?.let { old ->
            running = false
            try {
                old.join(200)
            } catch (e: InterruptedException) {
                // yoksay
            }
        }
        running = true
        val thread = Thread { gameLoop(holder) }
        thread.name = "GoktugGameLoop"
        gameThread = thread
        thread.start()
    }

    private fun gameLoop(holder: SurfaceHolder) {
        lastDropMs = SystemClock.elapsedRealtime()
        if (grounded) groundStartMs = lastDropMs
        while (running) {
            synchronized(this@GameView) {
                val now = SystemClock.elapsedRealtime()
                if (gameOver && autoPlay) {
                    if (autoGameOverAt == 0L) {
                        autoGameOverAt = now
                        commitHighScore()
                        android.util.Log.i(
                            "GoktugAuto",
                            "game over attempt=$autoGames score=$score lines=$lines level=$level moves=$autoMoves elapsed=${(now - autoStartMs) / 1000}s"
                        )
                    } else if (now - autoGameOverAt >= 350L) {
                        autoGameOverAt = 0L
                        autoGames++
                        resetGame()
                        autoNextAt = now
                        lastDropMs = now
                    }
                }
                if (!paused && !gameOver) {
                    if (clearing) {
                        if (now - clearStartMs >= (if (autoPlay) autoClearMs() else CLEAR_MS)) finishClearing()
                    } else if (autoPlay) {
                        if (now >= autoNextAt) {
                            val spd = speedFactor()
                            val perTick = when {
                                spd >= 5f -> 5
                                spd >= 3f -> 4
                                spd >= 2f -> 3
                                else -> 1
                            }
                            for (i in 0 until perTick) {
                                if (gameOver || clearing || !autoPlay) break
                                autoOneMove(SystemClock.elapsedRealtime())
                            }
                            autoNextAt = now + autoStepMs()
                        }
                    } else {
                        if (repeatButton >= 0 && now >= nextRepeatAt) {
                            applyButtonAction(repeatButton)
                            nextRepeatAt = now + REPEAT_MS
                        }
                        if (!clearing && !gameOver && !paused && now - lastDropMs >= gravityIntervalMs()) {
                            lastDropMs = now
                            gravityStep()
                        }
                        if (!clearing && !gameOver && !paused) {
                            val cells = cellsOf(currentType, rotation)
                            if (!collides(cells, pieceX, pieceY + 1)) {
                                grounded = false
                            } else if (!grounded) {
                                grounded = true
                                groundStartMs = now
                                lockResets = 0
                            } else if (now - groundStartMs >= LOCK_DELAY_MS) {
                                lockPiece()
                            }
                        }
                    }
                } else {
                    lastDropMs = now
                    if (grounded) groundStartMs = now
                }
            }
            val canvas = try {
                holder.lockCanvas()
            } catch (e: Exception) {
                null
            }
            if (canvas != null) {
                try {
                    synchronized(this@GameView) { render(canvas) }
                } catch (e: Exception) {
                    // çizim hatasında döngüyü sürdür
                }
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (e: Exception) {
                    // yoksay
                }
            }
            try {
                val sleepMs = if (autoPlay && speedFactor() > 1f) 4L else 16L
                Thread.sleep(sleepMs)
            } catch (e: InterruptedException) {
                break
            }
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        running = false
        gameThread?.let {
            try {
                it.join()
            } catch (e: InterruptedException) {
                // yoksay
            }
        }
        gameThread = null
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        // boyut değişimi her karede computeLayout ile ele alınır
    }
}
