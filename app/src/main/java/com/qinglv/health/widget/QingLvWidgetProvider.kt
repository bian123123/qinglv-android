package com.qinglv.health.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.qinglv.health.MainActivity
import com.qinglv.health.R
import com.qinglv.health.data.*
import java.time.LocalDate
import java.util.concurrent.Executors

/**
 * Small, local-only home screen widget. The launcher never receives health data
 * while the application lock is enabled.
 */
class QingLvWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_WATER_INCREMENT) {
            val pending = goAsync()
            val app = context.applicationContext
            worker.execute {
                try {
                    if (!PrivacySettings.isEnabled(app)) {
                        val repo = HealthRepository(app)
                        try {
                            val goals = repo.getGoals()
                            val today = effectiveLogDate(dayStartHour = goals.dayStartHour).toString()
                            repo.adjustWaterCups(today, 1)
                        } finally {
                            repo.close()
                        }
                    }
                    renderAll(app)
                } finally {
                    pending.finish()
                }
            }
        } else {
            super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        worker.execute {
            try {
                renderAll(app)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_ACTION = "com.qinglv.health.extra.WIDGET_ACTION"
        const val ACTION_QUICK_ADD = "quick_add"
        const val ACTION_WEIGHT = "weight"
        private const val ACTION_WATER_INCREMENT = "com.qinglv.health.widget.INCREMENT_WATER"
        private val worker = Executors.newSingleThreadExecutor()

        /**
         * Call after persisted writes or on opening the app to keep all placed
         * widgets in sync. All SQLite work and RemoteViews updates are off the UI thread.
         */
        fun refreshAll(context: Context) {
            val app = context.applicationContext
            worker.execute { renderAll(app) }
        }

        private fun launchIntent(context: Context, action: String?, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (action != null) intent.putExtra(EXTRA_ACTION, action)
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private data class WidgetSnapshot(
            val weightLabel: String, val weight: String, val cups: Int, val goal: Int
        )

        private fun renderAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QingLvWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val isLocked = PrivacySettings.isEnabled(context)
            val views = RemoteViews(context.packageName, R.layout.qinglv_widget)
            views.setOnClickPendingIntent(R.id.qinglv_widget_root, launchIntent(context, null, 6200))
            views.setOnClickPendingIntent(R.id.qinglv_widget_add, launchIntent(context, ACTION_QUICK_ADD, 6201))
            views.setOnClickPendingIntent(R.id.qinglv_widget_weight, launchIntent(context, ACTION_WEIGHT, 6202))
            if (isLocked) {
                views.setViewVisibility(R.id.qinglv_widget_private, View.VISIBLE)
                views.setViewVisibility(R.id.qinglv_widget_metrics, View.GONE)
                // Clear the RemoteViews payload as well as hiding the row.
                views.setTextViewText(R.id.qinglv_widget_weight_value, "—")
                views.setTextViewText(R.id.qinglv_widget_weight_label, "最近体重")
                views.setTextViewText(R.id.qinglv_widget_water_value, "—")
                views.setTextViewText(R.id.qinglv_widget_water_plus, "打开")
                views.setOnClickPendingIntent(R.id.qinglv_widget_water_plus, launchIntent(context, null, 6203))
            } else {
                views.setViewVisibility(R.id.qinglv_widget_private, View.GONE)
                views.setViewVisibility(R.id.qinglv_widget_metrics, View.VISIBLE)
                val result = runCatching {
                    val repo = HealthRepository(context)
                    try {
                        val goals = repo.getGoals()
                        val today = effectiveLogDate(dayStartHour = goals.dayStartHour).toString()
                        val weight = repo.getAllWeights().lastOrNull()
                        val weightLabel = if (weight == null) "最近体重"
                            else if (weight.date == today) "今日体重"
                            else "体重 · ${weight.date.takeLast(5)}"
                        WidgetSnapshot(weightLabel,
                            weight?.let { WeightConverter.formatWithUnit(it.weightKg, goals.weightUnit) } ?: "未记录",
                            repo.getWaterCups(today), goals.dailyWaterCupsTarget)
                    } finally {
                        repo.close()
                    }
                }
                views.setTextViewText(R.id.qinglv_widget_weight_label, result.getOrNull()?.weightLabel ?: "最近体重")
                views.setTextViewText(R.id.qinglv_widget_weight_value, result.getOrNull()?.weight ?: "—")
                views.setTextViewText(
                    R.id.qinglv_widget_water_value,
                    result.getOrNull()?.let { "${it.cups}/${it.goal} 杯" } ?: "—"
                )
                views.setTextViewText(R.id.qinglv_widget_water_plus, "+1 杯")
                val waterIntent = Intent(context, QingLvWidgetProvider::class.java)
                    .setAction(ACTION_WATER_INCREMENT)
                views.setOnClickPendingIntent(
                    R.id.qinglv_widget_water_plus,
                    PendingIntent.getBroadcast(
                        context, 6204, waterIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                )
            }
            // If the user enabled the application lock while the database query
            // was running, immediately discard the readable snapshot.
            if (!isLocked && PrivacySettings.isEnabled(context)) {
                renderAll(context)
                return
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
