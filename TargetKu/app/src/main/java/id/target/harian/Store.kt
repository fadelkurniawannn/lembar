package id.target.harian

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Period(val label: String) { YEAR("Tahun"), MONTH("Bulan"), WEEK("Minggu"), DAY("Hari") }

data class Task(
    val id: Long,
    val title: String,
    val period: Period,
    val key: String,   // periode milik target: "2026", "2026-12", Senin minggu itu, atau tanggal
    val due: String?,  // tenggat opsional, yyyy-MM-dd
    var done: Boolean,
)

object Periods {
    private val ID = Locale("id", "ID")
    private val dMy = DateTimeFormatter.ofPattern("d MMM yyyy", ID)
    private val dM = DateTimeFormatter.ofPattern("d MMM", ID)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", ID)
    private val full = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", ID)
    val short: DateTimeFormatter = dM

    fun key(p: Period, d: LocalDate): String = when (p) {
        Period.YEAR -> d.year.toString()
        Period.MONTH -> String.format(Locale.ROOT, "%d-%02d", d.year, d.monthValue)
        Period.WEEK -> d.with(DayOfWeek.MONDAY).toString()
        Period.DAY -> d.toString()
    }

    fun label(p: Period, d: LocalDate): String = when (p) {
        Period.YEAR -> d.year.toString()
        Period.MONTH -> d.format(monthYear).cap()
        Period.WEEK -> {
            val s = d.with(DayOfWeek.MONDAY)
            val e = s.plusDays(6)
            "${s.format(if (s.year == e.year) dM else dMy)} – ${e.format(dMy)}"
        }
        Period.DAY -> d.format(full).cap()
    }

    fun shift(p: Period, d: LocalDate, n: Long): LocalDate = when (p) {
        Period.YEAR -> d.plusYears(n)
        Period.MONTH -> d.plusMonths(n)
        Period.WEEK -> d.plusWeeks(n)
        Period.DAY -> d.plusDays(n)
    }

    private fun String.cap() = replaceFirstChar { it.titlecase(ID) }
}

object Store {
    private const val PREFS = "target"
    private const val KEY = "tasks"

    fun load(ctx: Context): MutableList<Task> {
        val arr = JSONArray(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]"))
        return MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Task(
                o.getLong("id"),
                o.getString("title"),
                Period.valueOf(o.getString("period")),
                o.getString("key"),
                o.optString("due").ifEmpty { null },
                o.getBoolean("done"),
            )
        }
    }

    fun save(ctx: Context, list: List<Task>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id).put("title", it.title).put("period", it.period.name)
                    .put("key", it.key).put("due", it.due ?: "").put("done", it.done)
            )
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun today(ctx: Context): List<Task> {
        val k = Periods.key(Period.DAY, LocalDate.now())
        return load(ctx).filter { it.period == Period.DAY && it.key == k }.sortedBy { it.done }
    }
}
