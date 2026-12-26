package ru.home.air

import android.app.PendingIntent
import android.app.job.*
import android.appwidget.*
import android.content.*
import android.util.SizeF
import android.widget.RemoteViews
import java.util.concurrent.Executors
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Future

private const val UPDATE = "ru.home.air.REFRESH"
private const val PERIODIC = 101
private const val MANUAL = 102
val io = Executors.newSingleThreadExecutor()

class ClimateWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        draw(c)
        schedule(c)
        if (Store(c).connected) sync(c)
    }
    override fun onDisabled(c: Context) { cancel(c) }
    override fun onReceive(c: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_LOCALE_CHANGED) draw(c)
        else if (intent.action == UPDATE) sync(c) else super.onReceive(c,intent)
    }
    companion object {
        private fun jobs(c: Context) = c.getSystemService(JobScheduler::class.java)
        private fun ids(c: Context) = AppWidgetManager.getInstance(c)
            .getAppWidgetIds(ComponentName(c, ClimateWidget::class.java))
        fun cancel(c: Context) {
            jobs(c).cancel(PERIODIC)
            jobs(c).cancel(MANUAL)
        }
        fun schedule(c: Context) {
            if (Store(c).connected && ids(c).isNotEmpty() && jobs(c).getPendingJob(PERIODIC)==null) {
                jobs(c).schedule(JobInfo.Builder(PERIODIC, ComponentName(c, SyncJob::class.java))
                    .setPeriodic(900000L).setPersisted(true).build())
            }
        }
        private fun sync(c: Context) {
            if (!Store(c).connected || jobs(c).getPendingJob(MANUAL) != null) return
            jobs(c).schedule(JobInfo.Builder(MANUAL, ComponentName(c, SyncJob::class.java))
                .setOverrideDeadline(0).build())
        }
        fun draw(c: Context, busy: Boolean = false) {
            val store = Store(c)
            val reading = store.current
            val air = reading?.air()
            val error = store.error
            val status = when {
                !store.connected -> c.getString(R.string.setup)
                busy -> c.getString(R.string.updating)
                error != null -> c.getString(R.string.sync_fail)
                else -> air?.let { c.getString(it.title) } ?: c.getString(R.string.no_data)
            }
            val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            val setup = PendingIntent.getActivity(c,0,Intent(c, Setup::class.java),flags)
            val refresh = PendingIntent.getBroadcast(c,1,Intent(c, ClimateWidget::class.java).setAction(UPDATE),flags)
            fun view(layout: Int) = RemoteViews(c.packageName,layout).apply {
                setTextViewText(R.id.temp,reading?.temperature(c.resources.configuration.locales[0]) ?: "—")
                setTextViewText(R.id.rh,reading?.rh ?: "—")
                setTextViewText(R.id.ppm,reading?.co2?.toString() ?: "—")
                setTextViewText(R.id.charge,reading?.charge ?: "—")
                setTextViewText(R.id.status,status)
                setTextColor(R.id.dot, if (busy || error!=null || air==null) Air.STALE.color else air.color)
                setOnClickPendingIntent(android.R.id.background,setup)
                setOnClickPendingIntent(R.id.update,if (store.connected) refresh else setup)
            }
            val views = RemoteViews(mapOf(
                SizeF(200f,90f) to view(R.layout.mini),
                SizeF(225f,132f) to view(R.layout.compact),
                SizeF(275f,166f) to view(R.layout.widget)
            ))
            val widgetIds = ids(c)
            if (widgetIds.isNotEmpty()) AppWidgetManager.getInstance(c).updateAppWidget(widgetIds,views)
        }
    }
}

class SyncJob : JobService() {
    private val pending = ConcurrentHashMap<JobParameters,Future<*>>()
    override fun onStartJob(params: JobParameters): Boolean {
        val c = applicationContext
        pending[params] = io.submit {
            val store = Store(c)
            try {
                ClimateWidget.draw(c,true)
                store.refresh()
            } catch (e: Exception) {
                store.fail(message(e))
            } finally {
                mainExecutor.execute {
                    ClimateWidget.draw(c)
                    if (pending.remove(params) != null) jobFinished(params,false)
                }
            }
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean {
        pending.remove(params)?.cancel(true)
        ClimateWidget.draw(this)
        return false
    }
}
