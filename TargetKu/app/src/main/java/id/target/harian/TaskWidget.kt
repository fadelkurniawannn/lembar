package id.target.harian

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.net.Uri
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import java.time.LocalDate

// shortcut: tanggal widget diperbarui tiap 1 jam (updatePeriodMillis) atau saat app/checklist dipakai;
// pakai AlarmManager tengah malam kalau perlu ganti hari tepat 00:00.
class TaskWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { mgr.updateAppWidget(it, build(ctx, it)) }
        mgr.notifyAppWidgetViewDataChanged(ids, R.id.wList)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        if (intent.action != TOGGLE) return
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val list = Store.load(ctx)
        list.find { it.id == id }?.let { it.done = !it.done; Store.save(ctx, list) }
        refreshAll(ctx)
    }

    companion object {
        const val TOGGLE = "id.target.harian.TOGGLE"
        const val EXTRA_ID = "task_id"

        fun refreshAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, TaskWidget::class.java))
            if (ids.isNotEmpty()) TaskWidget().onUpdate(ctx, mgr, ids)
        }

        private fun build(ctx: Context, widgetId: Int): RemoteViews {
            val today = LocalDate.now()
            val tasks = Store.today(ctx)
            val rv = RemoteViews(ctx.packageName, R.layout.widget)
            rv.setTextViewText(R.id.wDate, Periods.label(Period.DAY, today).uppercase())
            rv.setTextViewText(R.id.wCount, if (tasks.isEmpty()) "" else "${tasks.count { it.done }}/${tasks.size}")

            val svc = Intent(ctx, WidgetService::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
            @Suppress("DEPRECATION")
            rv.setRemoteAdapter(R.id.wList, svc)
            rv.setEmptyView(R.id.wList, R.id.wEmpty)

            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            rv.setOnClickPendingIntent(R.id.wHeader, open)
            rv.setOnClickPendingIntent(R.id.wEmpty, open)

            val toggle = PendingIntent.getBroadcast(
                ctx, 1, Intent(ctx, TaskWidget::class.java).setAction(TOGGLE),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            rv.setPendingIntentTemplate(R.id.wList, toggle)
            return rv
        }
    }
}

class WidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = Factory(applicationContext)

    class Factory(private val ctx: Context) : RemoteViewsFactory {
        private var items: List<Task> = emptyList()

        override fun onCreate() {}
        override fun onDataSetChanged() { items = Store.today(ctx) }
        override fun onDestroy() {}
        override fun getCount() = items.size
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount() = 1
        override fun getItemId(p: Int) = items[p].id
        override fun hasStableIds() = true

        override fun getViewAt(p: Int): RemoteViews {
            val t = items[p]
            return RemoteViews(ctx.packageName, R.layout.widget_item).apply {
                setImageViewResource(R.id.wiCheck, if (t.done) R.drawable.ic_check_on else R.drawable.ic_check_off)
                setTextViewText(R.id.wiTitle, t.title)
                setTextColor(R.id.wiTitle, ctx.getColor(if (t.done) R.color.muted else R.color.text))
                setInt(R.id.wiTitle, "setPaintFlags",
                    Paint.ANTI_ALIAS_FLAG or if (t.done) Paint.STRIKE_THRU_TEXT_FLAG else 0)
                setOnClickFillInIntent(R.id.wiRow, Intent().putExtra(TaskWidget.EXTRA_ID, t.id))
            }
        }
    }
}
