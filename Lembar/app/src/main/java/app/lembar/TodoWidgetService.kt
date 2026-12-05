package app.lembar

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class TodoWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

    private class Factory(private val ctx: Context) : RemoteViewsFactory {
        private var items: List<Store.Task> = emptyList()

        override fun onCreate() {}
        override fun onDataSetChanged() { items = Store.all(ctx) }
        override fun onDestroy() { items = emptyList() }

        override fun getCount() = items.size

        override fun getViewAt(position: Int): RemoteViews {
            val t = items[position]
            val rv = RemoteViews(ctx.packageName, R.layout.widget_item)
            rv.setTextViewText(R.id.wText, t.title)
            rv.setImageViewResource(R.id.wCheck, if (t.done) R.drawable.ic_check_on else R.drawable.ic_check_off)
            rv.setTextColor(R.id.wText, ctx.getColor(if (t.done) R.color.muted else R.color.ink))
            rv.setInt(
                R.id.wText, "setPaintFlags",
                if (t.done) Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG else Paint.ANTI_ALIAS_FLAG
            )
            rv.setOnClickFillInIntent(R.id.wItem, Intent().putExtra(TodoWidget.EXTRA_TASK_ID, t.id))
            return rv
        }

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(position: Int) = items[position].id
        override fun hasStableIds() = true
    }
}
