package com.pixcuts.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.drawable.toBitmap

private const val TAG = "PixcutsRepo"

class AppRepository(private val context: Context) {

    private val pm = context.packageManager

    fun getInstalledApps(): List<AppInfo> {
        Log.d(TAG, "getInstalledApps: start")
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveList = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
        Log.d(TAG, "getInstalledApps: found ${resolveList.size} launcher activities")

        var loaded = 0
        var failed = 0
        val result = resolveList.mapNotNull { resolve ->
            val pkg = resolve.activityInfo.packageName
            runCatching {
                val bitmap = try {
                    resolve.loadIcon(pm).toBitmap(ICON_SIZE, ICON_SIZE)
                } catch (e: OutOfMemoryError) {
                    Log.e(TAG, "OOM loading default icon for $pkg — using blank", e)
                    Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
                }
                loaded++
                AppInfo(
                    label = resolve.loadLabel(pm).toString(),
                    packageName = pkg,
                    activityName = resolve.activityInfo.name,
                    defaultIcon = bitmap
                )
            }.onFailure { e ->
                failed++
                Log.w(TAG, "getInstalledApps: failed to load $pkg", e)
            }.getOrNull()
        }
            .sortedBy { it.label.lowercase() }
            // One entry per package: a single app can expose several launcher activities (same key
            // would crash LazyColumn/LazyGrid using packageName as item key).
            .distinctBy { it.packageName }

        Log.d(TAG, "getInstalledApps: done — loaded=$loaded failed=$failed total=${result.size} (deduped by package)")
        return result
    }

    fun getInstalledIconPacks(): List<IconPackInfo> {
        Log.d(TAG, "getInstalledIconPacks: start")
        val packs = mutableSetOf<String>()

        listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.teslacoilsw.launcher.THEME"
        ).forEach { action ->
            val found = pm.queryIntentActivities(Intent(action), PackageManager.GET_META_DATA)
            Log.d(TAG, "getInstalledIconPacks: action=$action found=${found.size}")
            found.forEach { packs.add(it.activityInfo.packageName) }
        }

        Log.d(TAG, "getInstalledIconPacks: unique packs=${packs.size} — $packs")

        val result = packs.mapNotNull { pkg ->
            runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                IconPackInfo(
                    label = pm.getApplicationLabel(appInfo).toString(),
                    packageName = pkg,
                    icon = pm.getApplicationIcon(pkg).toBitmap(ICON_SIZE, ICON_SIZE)
                )
            }.onFailure { e ->
                Log.w(TAG, "getInstalledIconPacks: failed to load pack $pkg", e)
            }.getOrNull()
        }.sortedBy { it.label.lowercase() }

        Log.d(TAG, "getInstalledIconPacks: done — ${result.map { it.label }}")
        return result
    }

    companion object {
        const val ICON_SIZE = 72
    }
}
