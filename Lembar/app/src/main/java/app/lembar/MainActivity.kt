package app.lembar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Activity framework murni (bukan AppCompat) + ListView: footprint RAM sangat kecil. */
class MainActivity : Activity() {

    private lateinit var list: ListView
    private lateinit var input: EditText
    private lateinit var summary: TextView
    private lateinit var clear: TextView
    private lateinit var empty: TextView
    private val adapter = TaskAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupSystemBars()

        list = findViewById(R.id.list)
        input = findViewById(R.id.input)
        summary = findViewById(R.id.tvSummary)
        clear = findViewById(R.id.btnClear)
        empty = findViewById(R.id.empty)

        findViewById<TextView>(R.id.tvDate).text =
            SimpleDateFormat("EEEE, d MMM", Locale("id", "ID")).format(Date())

        list.adapter = adapter
        list.setOnItemClickListener { _, _, pos, _ ->
            Store.toggle(this, adapter.getItemId(pos))
            reload()
        }

        findViewById<View>(R.id.btnAdd).setOnClickListener { addTask() }
        input.setOnEditorActionListener { _, action, _ ->
            if (action == EditorInfo.IME_ACTION_DONE) { addTask(); true } else false
        }
        clear.setOnClickListener {
            Store.clearDone(this)
            reload()
        }

        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_FOCUS_INPUT, false) == true) {
            intent.removeExtra(EXTRA_FOCUS_INPUT)
            input.post {
                input.requestFocus()
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    private fun addTask() {
        val text = input.text.toString()
        if (text.isBlank()) return
        Store.add(this, text)
        input.setText("")
        reload()
        list.post { list.setSelection(adapter.count - 1) }
    }

    private fun reload() {
        val items = Store.all(this)
        adapter.submit(items)
        val left = items.count { !it.done }
        summary.text = when {
            items.isEmpty() -> ""
            left == 0 -> getString(R.string.all_done)
            else -> getString(R.string.remaining, left)
        }
        clear.visibility = if (items.any { it.done }) View.VISIBLE else View.GONE
        empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
    }

    // ---- Tepi-ke-tepi + ikon status bar sesuai tema ------------------------------------------

    private fun setupSystemBars() {
        val root = findViewById<View>(R.id.root)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (night) 0 else mask, mask)
            root.setOnApplyWindowInsetsListener { v, insets ->
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(i.left, i.top, i.right, i.bottom)
                insets
            }
        } else if (!night) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
    }

    // ---- Adapter ---------------------------------------------------------------------------------

    private inner class TaskAdapter : BaseAdapter() {
        private var items: List<Store.Task> = emptyList()

        fun submit(new: List<Store.Task>) {
            items = new
            notifyDataSetChanged()
        }

        override fun getCount() = items.size
        override fun getItem(position: Int) = items[position]
        override fun getItemId(position: Int) = items[position].id
        override fun hasStableIds() = true

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = convertView
                ?: LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
            val check = v.findViewById<ImageView>(R.id.check)
            val title = v.findViewById<TextView>(R.id.title)
            val delete = v.findViewById<View>(R.id.delete)

            val t = items[position]
            title.text = t.title
            title.setTextColor(getColor(if (t.done) R.color.muted else R.color.ink))
            title.paintFlags = if (t.done) {
                title.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                title.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            check.setImageResource(if (t.done) R.drawable.ic_check_on else R.drawable.ic_check_off)
            delete.setOnClickListener {
                Store.delete(this@MainActivity, t.id)
                reload()
            }
            return v
        }
    }

    companion object {
        const val EXTRA_FOCUS_INPUT = "focus_input"
    }
}
