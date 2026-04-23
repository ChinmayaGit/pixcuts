package com.pixcuts.shortcut

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.pixcuts.data.AppInfo
import com.pixcuts.widget.PixcutsWidgetProvider
import com.pixcuts.widget.WidgetStorage

object ShortcutCreator {

    fun createShortcut(context: Context, app: AppInfo, icon: Bitmap) {
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        // Do not use setActivity() with the *target* app: requestPinShortcut may only
        // reference an activity in this app’s package; OEMs (e.g. ColorOS) enforce this
        // and will crash with "does not belong to package com.pixcuts".
        val shortcut = ShortcutInfoCompat.Builder(context, "pixcuts_${app.packageName}")
            .setShortLabel(app.label)
            .setLongLabel(app.label)
            .setIcon(IconCompat.createWithAdaptiveBitmap(toAdaptiveBitmap(icon)))
            .setIntent(launchIntent)
            .build()
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun createWidget(context: Context, app: AppInfo, icon: Bitmap) {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) {
            createShortcut(context, app, icon)
            return
        }
        WidgetStorage.savePending(context, app.packageName, app.activityName, app.label, icon)
        val provider = ComponentName(context, PixcutsWidgetProvider::class.java)
        val callbackIntent = Intent(context, PixcutsWidgetProvider::class.java).apply {
            action = PixcutsWidgetProvider.ACTION_PINNED
        }
        val piFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val callback = PendingIntent.getBroadcast(context, 0, callbackIntent, piFlags)
        manager.requestPinAppWidget(provider, null, callback)
    }

    private fun toAdaptiveBitmap(src: Bitmap): Bitmap {
        val size = 108
        val inset = 18
        val dst = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(dst)
        val scaled = Bitmap.createScaledBitmap(src, size - inset * 2, size - inset * 2, true)
        canvas.drawBitmap(scaled, inset.toFloat(), inset.toFloat(), null)
        scaled.recycle()
        return dst
    }
}
