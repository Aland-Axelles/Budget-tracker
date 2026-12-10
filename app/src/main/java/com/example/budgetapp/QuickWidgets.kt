package com.example.budgetapp

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

private fun quickAction(context: Context, widgetId: Int, income: Boolean): PendingIntent {
    val intent = QuickEntryActivity.intent(context, income).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
        data = android.net.Uri.parse("folio://widget/" + widgetId + "/" + if (income) "income" else "expense")
    }
    return PendingIntent.getActivity(context, widgetId, intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
class QuickActionsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_quick_actions)
            views.setOnClickPendingIntent(R.id.widget_expense_button, quickAction(context,id,false))
            views.setOnClickPendingIntent(R.id.widget_income_button, quickAction(context,id,true))
            manager.updateAppWidget(id, views)
        }
    }
}
class ExpenseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_expense)
            views.setOnClickPendingIntent(R.id.widget_expense_button, quickAction(context,id,false))
            manager.updateAppWidget(id, views)
        }
    }
}
