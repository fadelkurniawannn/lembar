package id.target.harian

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import java.time.LocalDate

class MainActivity : Activity() {
    private var period = Period.DAY
    private var anchor: LocalDate = LocalDate.now()
    private var due: LocalDate? = null
    private var calMode = false
    private var tasks: MutableList<Task> = mutableListOf()
    private var shown: List<Task> = emptyList()

    private lateinit var tabs: List<TextView>
    private lateinit var today: TextView
    private lateinit var label: TextView
    private lateinit var bar: ProgressBar
    private lateinit var progress: TextView
    private lateinit var input: EditText
    private lateinit var dateBtn: TextView
    private lateinit var calToggle: ImageView
    private lateinit var calBlock: View
    private lateinit var periodBlock: View
    private lateinit var grid: MonthView

    /** Mode kalender selalu menampilkan target harian tanggal terpilih. */
    private val activePeriod get() = if (calMode) Period.DAY else period

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        setContentView(R.layout.activity_main)
        today = findViewById(R.id.today)
        label = findViewById(R.id.periodLabel)
        bar = findViewById(R.id.bar)
        progress = findViewById(R.id.progressText)
        input = findViewById(R.id.input)
        dateBtn = findViewById(R.id.dateBtn)
        calToggle = findViewById(R.id.calToggle)
        calBlock = findViewById(R.id.calBlock)
        periodBlock = findViewById(R.id.periodBlock)
        grid = calBlock.bindCalendar(anchor) { anchor = it; refresh() }

        tabs = listOf(R.id.tabYear, R.id.tabMonth, R.id.tabWeek, R.id.tabDay).map { findViewById(it) }
        tabs.forEachIndexed { i, t -> t.setOnClickListener { period = Period.entries[i]; refresh() } }

        calToggle.setOnClickListener {
            calMode = !calMode
            if (calMode) grid = calBlock.bindCalendar(anchor) { anchor = it; refresh() }
            refresh()
        }
        findViewById<View>(R.id.prev).setOnClickListener { anchor = Periods.shift(period, anchor, -1); refresh() }
        findViewById<View>(R.id.next).setOnClickListener { anchor = Periods.shift(period, anchor, 1); refresh() }
        label.setOnClickListener { pickDate(anchor) { anchor = it; refresh() } }
        label.setOnLongClickListener { anchor = LocalDate.now(); refresh(); true }

        dateBtn.setOnClickListener { pickDate(due ?: anchor, onClear = { due = null; showDue() }) { due = it; showDue() } }
        dateBtn.setOnLongClickListener { due = null; showDue(); true }
        findViewById<View>(R.id.addBtn).setOnClickListener { add() }
        input.setOnEditorActionListener { _, id, _ -> (id == EditorInfo.IME_ACTION_DONE).also { if (it) add() } }

        val list = findViewById<ListView>(R.id.list)
        list.adapter = adapter
        list.emptyView = findViewById(R.id.empty)
        list.setOnItemClickListener { _, _, pos, _ -> shown[pos].done = !shown[pos].done; persist() }
        list.setOnItemLongClickListener { _, _, pos, _ -> confirmDelete(shown[pos]); true }
    }

    override fun onResume() {
        super.onResume()
        tasks = Store.load(this) // widget mungkin mengubah data
        refresh()
    }

    private fun refresh() {
        today.text = Periods.label(Period.DAY, LocalDate.now()).uppercase()
        calBlock.visibility = if (calMode) View.VISIBLE else View.GONE
        periodBlock.visibility = if (calMode) View.GONE else View.VISIBLE
        calToggle.setColorFilter(getColor(if (calMode) R.color.accent else R.color.muted))
        tabs.forEachIndexed { i, t ->
            val on = i == period.ordinal
            t.setTextColor(getColor(if (on) R.color.accent else R.color.muted))
            t.setTypeface(null, if (on) Typeface.BOLD else Typeface.NORMAL)
        }
        label.text = Periods.label(period, anchor)

        val key = Periods.key(activePeriod, anchor)
        val day = anchor.toString()
        shown = tasks.filter {
            (it.period == activePeriod && it.key == key) || (calMode && it.due == day)
        }.sortedWith(compareBy<Task>({ it.done }, { it.due ?: "9999" }))
        if (calMode) { grid.selected = anchor; grid.marks = calendarMarks(tasks) }

        val done = shown.count { it.done }
        bar.max = maxOf(1, shown.size)
        bar.progress = done
        val head = if (calMode) Periods.label(Period.DAY, anchor) else ""
        val count = if (shown.isEmpty()) "" else "$done / ${shown.size} selesai"
        progress.text = listOf(head, count).filter { it.isNotEmpty() }.joinToString("  ·  ")
        adapter.notifyDataSetChanged()
    }

    private fun add() {
        val title = input.text.toString().trim()
        if (title.isEmpty()) return
        tasks.add(Task(System.currentTimeMillis(), title, activePeriod, Periods.key(activePeriod, anchor), due?.toString(), false))
        input.text.clear()
        due = null
        showDue()
        persist()
    }

    private fun persist() {
        Store.save(this, tasks)
        TaskWidget.refreshAll(this)
        refresh()
    }

    private fun showDue() {
        dateBtn.text = due?.format(Periods.short) ?: getString(R.string.date)
        dateBtn.setTextColor(getColor(if (due == null) R.color.muted else R.color.accent))
    }

    /** Pemilih tanggal memakai grid kalender yang sama (titik = hari yang sudah ada target). */
    private fun pickDate(start: LocalDate, onClear: (() -> Unit)? = null, cb: (LocalDate) -> Unit) {
        val v = layoutInflater.inflate(R.layout.calendar_block, null)
        val pad = (16 * resources.displayMetrics.density).toInt()
        v.setPadding(pad, pad, pad, 0)
        val b = AlertDialog.Builder(this).setView(v).setNegativeButton(R.string.cancel, null)
        if (onClear != null) b.setNeutralButton(R.string.no_date) { _, _ -> onClear() }
        val dlg = b.create()
        v.bindCalendar(start) { cb(it); dlg.dismiss() }.marks = calendarMarks(tasks)
        dlg.window?.setBackgroundDrawableResource(R.drawable.bg_dialog)
        dlg.show()
    }

    private fun confirmDelete(t: Task) {
        val dlg = AlertDialog.Builder(this)
            .setMessage("Hapus \"${t.title}\"?")
            .setPositiveButton("Hapus") { _, _ -> tasks.remove(t); persist() }
            .setNegativeButton(R.string.cancel, null)
            .create()
        dlg.window?.setBackgroundDrawableResource(R.drawable.bg_dialog)
        dlg.show()
    }

    private val adapter = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(p: Int) = shown[p]
        override fun getItemId(p: Int) = shown[p].id

        override fun getView(p: Int, v: View?, parent: ViewGroup): View {
            val row = v ?: layoutInflater.inflate(R.layout.item_task, parent, false)
            val t = shown[p]
            val check = row.findViewById<ImageView>(R.id.check)
            val title = row.findViewById<TextView>(R.id.title)
            val dueV = row.findViewById<TextView>(R.id.due)

            check.setImageResource(if (t.done) R.drawable.ic_check_on else R.drawable.ic_check_off)
            row.contentDescription = t.title + if (t.done) ", selesai" else ", belum selesai"
            title.text = t.title
            title.paintFlags = if (t.done) title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            else title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            title.setTextColor(getColor(if (t.done) R.color.muted else R.color.text))

            // Di mode kalender, target non-harian muncul karena tenggatnya: tampilkan asal periodenya.
            val parts = mutableListOf<String>()
            if (t.period != activePeriod) parts += "Target ${t.period.label.lowercase()}"
            t.due?.let { parts += "Tenggat ${LocalDate.parse(it).format(Periods.short)}" }
            if (parts.isEmpty()) dueV.visibility = View.GONE else {
                dueV.visibility = View.VISIBLE
                dueV.text = parts.joinToString(" · ")
                val late = !t.done && t.due != null && LocalDate.parse(t.due).isBefore(LocalDate.now())
                dueV.setTextColor(getColor(if (late) R.color.danger else R.color.muted))
            }
            return row
        }
    }
}
