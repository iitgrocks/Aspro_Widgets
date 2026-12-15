package com.aryan.goalwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import java.util.Locale

class GoalWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_ADD) {
            val delta = intent.getFloatExtra(EXTRA_DELTA, 0f)
            if (delta != 0f) {
                GoalStorage.addValue(context, GoalStorage.todayIndex(), delta)
                refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_ADD = "com.aryan.goalwidget.ACTION_ADD"
        const val EXTRA_DELTA = "delta"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, GoalWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, manager, id)
            }
        }

        fun updateAppWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val s = GoalStorage.computeSnapshot(context)
            val views = RemoteViews(context.packageName, R.layout.widget_goal)

            views.setTextViewText(R.id.tv_goal_name, s.name.uppercase(Locale.ENGLISH))
            views.setTextViewText(R.id.tv_day_no, "DAY ${s.todayIndex + 1} / ${GoalStorage.TOTAL_DAYS}")
            views.setTextViewText(R.id.tv_days_left, s.daysLeft.toString())
            views.setTextViewText(R.id.tv_days_label, if (s.daysLeft == 0) "FINAL DAY" else "DAYS LEFT")
            views.setProgressBar(R.id.pb_days, GoalStorage.TOTAL_DAYS, s.todayIndex + 1, false)

            views.setTextViewText(R.id.tv_status_chip, s.statusChip)
            views.setInt(
                R.id.tv_status_chip,
                "setBackgroundResource",
                if (s.isBehind) R.drawable.bg_pill_orange else R.drawable.bg_pill_lime
            )
            views.setTextColor(R.id.tv_status_chip, Color.parseColor("#0C0C0C"))

            views.setTextViewText(
                R.id.tv_done_main,
                "${GoalStorage.fmt(s.done)} / ${GoalStorage.fmt(s.target)} ${s.unit.uppercase(Locale.ENGLISH)}"
            )
            val oddsStr = s.oddsPercent?.let { " · ODDS $it%" } ?: ""
            views.setTextViewText(
                R.id.tv_pace_need,
                "NEED ${GoalStorage.fmt(s.needPerDay)}/D · PACE ${GoalStorage.fmt(s.pace)}/D · STREAK ${s.streak}$oddsStr"
            )

            val openIntent = Intent(context, MainActivity::class.java)
            val openPending = PendingIntent.getActivity(
                context, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            views.setOnClickPendingIntent(R.id.btn_plus_1, makeAddPendingIntent(context, 1, 1f))
            views.setOnClickPendingIntent(R.id.btn_plus_5, makeAddPendingIntent(context, 5, 5f))
            views.setOnClickPendingIntent(R.id.btn_plus_10, makeAddPendingIntent(context, 10, 10f))

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun makeAddPendingIntent(context: Context, reqCode: Int, delta: Float): PendingIntent {
            val intent = Intent(context, GoalWidgetProvider::class.java).apply {
                action = ACTION_ADD
                putExtra(EXTRA_DELTA, delta)
            }
            return PendingIntent.getBroadcast(
                context, reqCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
