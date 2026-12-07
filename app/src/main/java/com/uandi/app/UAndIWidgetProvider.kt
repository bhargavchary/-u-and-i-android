package com.uandi.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import org.json.JSONArray

open class UAndIWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> updateOne(context, manager, id, this::class.java) }
    }

    companion object {
        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            listOf(PaperStackWidgetProvider::class.java, SinglePaperWidgetProvider::class.java).forEach { provider ->
                val ids = manager.getAppWidgetIds(ComponentName(context, provider))
                ids.forEach { id -> updateOne(context, manager, id, provider) }
            }
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int, provider: Class<*>) {
            val prefs = context.getSharedPreferences("uandi", Context.MODE_PRIVATE)
            val raw = prefs.getString("papers", "[]") ?: "[]"
            val papers = runCatching {
                val array = JSONArray(raw)
                (0 until array.length()).map { i -> array.getJSONObject(i) }
            }.getOrDefault(emptyList())
            val latest = papers.sortedByDescending { it.optLong("updated") }
            val isStack = provider == PaperStackWidgetProvider::class.java
            val layout = if (isStack) R.layout.widget_paper_stack else R.layout.widget_single_paper
            val views = RemoteViews(context.packageName, layout)
            if (isStack) {
                val titles = latest.take(3).map { it.optString("title").ifBlank { "Untitled paper" } }
                val bodies = latest.take(3).map { it.optString("body").ifBlank { "A shared blank page" }.take(70) }
                views.setTextViewText(R.id.widget_title, "U & I  ·  PAPERS")
                views.setTextViewText(R.id.widget_line_1, if (titles.isNotEmpty()) titles[0] + "\n" + bodies[0] else "No papers yet")
                views.setTextViewText(R.id.widget_line_2, if (titles.size > 1) titles[1] + "\n" + bodies[1] else "")
                views.setTextViewText(R.id.widget_line_3, if (titles.size > 2) titles[2] + "\n" + bodies[2] else "")
            } else {
                val paper = latest.firstOrNull()
                views.setTextViewText(R.id.widget_title, paper?.optString("title")?.ifBlank { "Untitled paper" } ?: "U & I")
                views.setTextViewText(R.id.widget_body, paper?.optString("body")?.ifBlank { "Your shared paper" }?.take(180) ?: "Your shared papers will appear here")
            }
            val intent = Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP }
            val pending = PendingIntent.getActivity(context, if (isStack) 7101 else 7102, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(id, views)
        }
    }
}

class PaperStackWidgetProvider : UAndIWidgetProvider()
class SinglePaperWidgetProvider : UAndIWidgetProvider()
