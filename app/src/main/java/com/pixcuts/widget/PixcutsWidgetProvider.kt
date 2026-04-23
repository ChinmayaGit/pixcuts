package com.pixcuts.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import com.pixcuts.R

private const val TAG = "PixcutsWidget"

class PixcutsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        Log.d(TAG, "onUpdate: ids=${ids.toList()}")
        ids.forEach { updateWidget(context, manager, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        Log.d(TAG, "onDeleted: ids=${ids.toList()}")
        ids.forEach { WidgetStorage.delete(context, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        Log.d(TAG, "onReceive: action=${intent.action}")
        if (intent.action == ACTION_PINNED) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            Log.d(TAG, "onReceive: WIDGET_PINNED id=$id")
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                WidgetStorage.commitPending(context, id)
                updateWidget(context, AppWidgetManager.getInstance(context), id)
            } else {
                Log.w(TAG, "onReceive: WIDGET_PINNED had invalid widget id")
            }
        }
    }

    companion object {
        const val ACTION_PINNED = "com.pixcuts.WIDGET_PINNED"

        fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val config = WidgetStorage.getConfig(context, id) ?: run {
                Log.w(TAG, "updateWidget: no config found for widgetId=$id")
                return
            }
            Log.d(TAG, "updateWidget: id=$id app=${config.packageName} icon=${if (config.icon != null) "ok" else "null"}")
            val views = RemoteViews(context.packageName, R.layout.widget_app_icon)

            config.icon?.let { views.setImageViewBitmap(R.id.widget_icon, it) }
            views.setTextViewText(R.id.widget_label, config.label)

            val launchIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                setClassName(config.packageName, config.activityName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val pi = PendingIntent.getActivity(context, id, launchIntent, piFlags)
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            manager.updateAppWidget(id, views)
            Log.d(TAG, "updateWidget: done for id=$id")
        }
    }
}
