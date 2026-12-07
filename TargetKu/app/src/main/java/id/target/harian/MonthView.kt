package id.target.harian

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/** Grid bulan ala Google Calendar: Senin di kiri, 6 baris tetap, titik = ada target. */
// shortcut: sel tanggal belum terbaca TalkBack per sel (butuh ExploreByTouchHelper/AndroidX); tombol ‹ › dan daftar tetap terbaca.
class MonthView(ctx: Context, attrs: AttributeSet? = null) : View(ctx, attrs) {
    var month: YearMonth = YearMonth.now(); set(v) { field = v; contentDescription = Periods.label(Period.MONTH, v.atDay(1)); invalidate() }
    var selected: LocalDate? = null; set(v) { field = v; invalidate() }
    /** tanggal -> true kalau masih ada target belum selesai, false kalau semua selesai */
    var marks: Map<LocalDate, Boolean> = emptyMap(); set(v) { field = v; invalidate() }
    var onPick: ((LocalDate) -> Unit)? = null
    var onSwipe: ((Int) -> Unit)? = null

    private val dp = resources.displayMetrics.density
    private val sp = resources.displayMetrics.scaledDensity
    private val headH = 28 * dp
    private val rowH = 42 * dp
    private val cText = ctx.getColor(R.color.text)
    private val cMuted = ctx.getColor(R.color.muted)
    private val cOut = ctx.getColor(R.color.out)
    private val cAccent = ctx.getColor(R.color.accent)
    private val cBg = ctx.getColor(R.color.bg)
    private val num = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 14 * sp }
    private val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = 11 * sp; color = cMuted }
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.5f * dp; color = cAccent }
    private val days = arrayOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    private val gestures = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapUp(e: MotionEvent): Boolean {
            if (e.y < headH) return false
            val col = (e.x / (width / 7f)).toInt().coerceIn(0, 6)
            val row = ((e.y - headH) / rowH).toInt().coerceIn(0, 5)
            playSoundEffect(android.view.SoundEffectConstants.CLICK)
            onPick?.invoke(first().plusDays((row * 7 + col).toLong()))
            return true
        }
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
            if (abs(vx) < abs(vy) || abs(vx) < 400) return false
            onSwipe?.invoke(if (vx < 0) 1 else -1)
            return true
        }
    })

    init { isClickable = true; month = month }

    private fun first(): LocalDate = month.atDay(1).let { it.minusDays((it.dayOfWeek.value - 1).toLong()) }

    override fun onMeasure(w: Int, h: Int) =
        setMeasuredDimension(MeasureSpec.getSize(w), (headH + rowH * 6).toInt())

    override fun onDraw(c: Canvas) {
        val cw = width / 7f
        val today = LocalDate.now()
        days.forEachIndexed { i, d -> c.drawText(d, cw * (i + .5f), headH * .6f, head) }
        val start = first()
        for (i in 0 until 42) {
            val d = start.plusDays(i.toLong())
            val cx = cw * (i % 7 + .5f)
            val cy = headH + rowH * (i / 7 + .5f)
            val inMonth = d.monthValue == month.monthValue
            val isSel = d == selected
            when {
                isSel -> { dot.color = cAccent; c.drawCircle(cx, cy, 15 * dp, dot) }
                d == today -> c.drawCircle(cx, cy, 15 * dp, ring)
            }
            num.color = when { isSel -> cBg; d == today -> cAccent; inMonth -> cText; else -> cOut }
            num.typeface = if (isSel || d == today) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            c.drawText(d.dayOfMonth.toString(), cx, cy - (num.descent() + num.ascent()) / 2, num)
            marks[d]?.let { open ->
                dot.color = if (open) cAccent else cMuted
                c.drawCircle(cx, cy + 18.5f * dp, 2 * dp, dot)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent) = gestures.onTouchEvent(e) || super.onTouchEvent(e)
}

/** Pasang header bulan + ‹ › + swipe pada layout calendar_block. */
fun View.bindCalendar(start: LocalDate, onPick: (LocalDate) -> Unit): MonthView {
    val grid = findViewById<MonthView>(R.id.calGrid)
    val title = findViewById<TextView>(R.id.calTitle)
    fun show(m: YearMonth) { grid.month = m; title.text = Periods.label(Period.MONTH, m.atDay(1)) }
    grid.selected = start
    show(YearMonth.from(start))
    grid.onSwipe = { show(grid.month.plusMonths(it.toLong())) }
    findViewById<View>(R.id.calPrev).setOnClickListener { show(grid.month.minusMonths(1)) }
    findViewById<View>(R.id.calNext).setOnClickListener { show(grid.month.plusMonths(1)) }
    title.setOnClickListener { val t = LocalDate.now(); grid.selected = t; show(YearMonth.from(t)); onPick(t) }
    grid.onPick = {
        grid.selected = it
        if (YearMonth.from(it) != grid.month) show(YearMonth.from(it))
        onPick(it)
    }
    return grid
}

/** Tanggal yang punya target harian atau tenggat. */
fun calendarMarks(tasks: List<Task>): Map<LocalDate, Boolean> {
    val m = HashMap<LocalDate, Boolean>()
    tasks.forEach { t ->
        listOfNotNull(if (t.period == Period.DAY) t.key else null, t.due).distinct().forEach {
            val d = LocalDate.parse(it)
            m[d] = (m[d] ?: false) || !t.done
        }
    }
    return m
}
