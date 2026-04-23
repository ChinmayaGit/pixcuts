package com.pixcuts.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream

data class WidgetConfig(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Bitmap?
)

object WidgetStorage {
    private const val PREFS = "pixcuts_widgets"
    private const val PENDING = "pending"

    fun savePending(context: Context, packageName: String, activityName: String, label: String, icon: Bitmap) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("pkg_$PENDING", packageName)
            .putString("act_$PENDING", activityName)
            .putString("lbl_$PENDING", label)
            .apply()
        FileOutputStream(iconFile(context, PENDING)).use {
            icon.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    fun commitPending(context: Context, widgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pkg = prefs.getString("pkg_$PENDING", null) ?: return
        val act = prefs.getString("act_$PENDING", null) ?: return
        val lbl = prefs.getString("lbl_$PENDING", null) ?: return
        prefs.edit()
            .putString("pkg_$widgetId", pkg)
            .putString("act_$widgetId", act)
            .putString("lbl_$widgetId", lbl)
            .remove("pkg_$PENDING").remove("act_$PENDING").remove("lbl_$PENDING")
            .apply()
        iconFile(context, PENDING).renameTo(iconFile(context, widgetId.toString()))
    }

    fun getConfig(context: Context, widgetId: Int): WidgetConfig? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pkg = prefs.getString("pkg_$widgetId", null) ?: return null
        val act = prefs.getString("act_$widgetId", null) ?: return null
        val lbl = prefs.getString("lbl_$widgetId", null) ?: return null
        val icon = iconFile(context, widgetId.toString())
            .takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
        return WidgetConfig(pkg, act, lbl, icon)
    }

    fun delete(context: Context, widgetId: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove("pkg_$widgetId").remove("act_$widgetId").remove("lbl_$widgetId")
            .apply()
        iconFile(context, widgetId.toString()).delete()
    }

    private fun iconFile(context: Context, id: String) =
        File(context.filesDir, "widget_icon_$id.png")
}
