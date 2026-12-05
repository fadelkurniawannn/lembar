package app.lembar

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Penyimpanan tugas: satu berkas JSON kecil di filesDir.
 * Tanpa database/ORM; data dimuat sesuai kebutuhan dan ditulis atomik (tmp -> rename).
 */
object Store {

    data class Task(val id: Long, val title: String, val done: Boolean)

    private const val FILE = "tasks.json"
    private var cache: MutableList<Task>? = null

    /** Belum selesai di atas, selesai di bawah; urutan pembuatan dipertahankan. */
    @Synchronized
    fun all(ctx: Context): List<Task> = load(ctx).sortedBy { it.done }

    @Synchronized
    fun add(ctx: Context, title: String) {
        val t = title.trim()
        if (t.isEmpty()) return
        val list = load(ctx)
        list.add(Task(System.currentTimeMillis(), t, false))
        commit(ctx, list)
    }

    @Synchronized
    fun toggle(ctx: Context, id: Long) {
        val list = load(ctx)
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        list[i] = list[i].copy(done = !list[i].done)
        commit(ctx, list)
    }

    @Synchronized
    fun delete(ctx: Context, id: Long) {
        val list = load(ctx)
        if (list.removeAll { it.id == id }) commit(ctx, list)
    }

    @Synchronized
    fun clearDone(ctx: Context) {
        val list = load(ctx)
        if (list.removeAll { it.done }) commit(ctx, list)
    }

    private fun load(ctx: Context): MutableList<Task> {
        cache?.let { return it }
        val out = ArrayList<Task>()
        val f = File(ctx.applicationContext.filesDir, FILE)
        if (f.exists()) {
            try {
                val arr = JSONArray(f.readText())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    out.add(Task(o.getLong("id"), o.getString("t"), o.optBoolean("d")))
                }
            } catch (_: Exception) {
                // berkas rusak: mulai dari kosong
            }
        }
        cache = out
        return out
    }

    private fun commit(ctx: Context, list: MutableList<Task>) {
        cache = list
        val app = ctx.applicationContext
        val arr = JSONArray()
        for (t in list) {
            arr.put(JSONObject().put("id", t.id).put("t", t.title).put("d", t.done))
        }
        val dir = app.filesDir
        val tmp = File(dir, "$FILE.tmp")
        tmp.writeText(arr.toString())
        tmp.renameTo(File(dir, FILE))
        TodoWidget.refresh(app)
    }
}
