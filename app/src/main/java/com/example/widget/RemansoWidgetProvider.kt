package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.PreferencesStore

class RemansoWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "remanso_open_tab"
        const val TAB_CHAT = "chat"
        const val TAB_CALM = "calm"

        fun requestUpdate(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, RemansoWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                for (id in ids) {
                    updateSingleWidget(appContext, manager, id)
                }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PreferencesStore.PREFS_NAME, Context.MODE_PRIVATE)
            val goal = prefs.getString(PreferencesStore.KEY_W_GOAL, null)
                ?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.widget_default_goal)
            val cue = prefs.getString(PreferencesStore.KEY_W_CUE, null)
                ?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.widget_quiet_cue)

            val views = RemoteViews(context.packageName, R.layout.widget_remanso).apply {
                setTextViewText(R.id.widget_cue_text, cue)
                setTextViewText(R.id.widget_goal_text, goal)

                setOnClickPendingIntent(R.id.widget_root, createOpenIntent(context, TAB_CHAT, 100))
                setOnClickPendingIntent(R.id.widget_btn_chat, createOpenIntent(context, TAB_CHAT, 101))
                setOnClickPendingIntent(R.id.widget_btn_calm, createOpenIntent(context, TAB_CALM, 103))
            }

            manager.updateAppWidget(widgetId, views)
        }

        private fun createOpenIntent(context: Context, tab: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_TAB, tab)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
