package com.pixcuts.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import org.xmlpull.v1.XmlPullParser

private const val TAG = "PixcutsParser"

class IconPackParser(private val context: Context) {

    fun parseAppFilter(iconPackPackage: String): Map<String, String> {
        Log.d(TAG, "parseAppFilter: start for $iconPackPackage")
        val mapping = mutableMapOf<String, String>()
        try {
            val res = context.packageManager.getResourcesForApplication(iconPackPackage)
            val resId = res.getIdentifier("appfilter", "xml", iconPackPackage)
            if (resId == 0) {
                Log.w(TAG, "parseAppFilter: no appfilter.xml found in $iconPackPackage")
                return mapping
            }

            val parser = res.getXml(resId)
            var event = parser.eventType
            var itemCount = 0
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    itemCount++
                    val drawable = parser.getAttributeValue(null, "drawable")
                    if (drawable != null) {
                        val component = parser.getAttributeValue(null, "component")
                        if (component != null) {
                            val inner = component.substringAfter("{").substringBefore("}")
                            val pkg = inner.substringBefore("/")
                            if (pkg.isNotEmpty()) mapping[pkg] = drawable
                        } else {
                            val pkg = parser.getAttributeValue(null, "package")
                            if (pkg != null) mapping[pkg] = drawable
                        }
                    }
                }
                event = parser.next()
            }
            Log.d(TAG, "parseAppFilter: $iconPackPackage — $itemCount items in XML, ${mapping.size} unique packages mapped")
        } catch (e: Exception) {
            Log.e(TAG, "parseAppFilter: failed to parse $iconPackPackage", e)
        }
        return mapping
    }

    fun getIconBitmap(iconPackPackage: String, drawableName: String): Bitmap? {
        return try {
            val res = context.packageManager.getResourcesForApplication(iconPackPackage)
            val resId = res.getIdentifier(drawableName, "drawable", iconPackPackage)
            if (resId == 0) {
                Log.v(TAG, "getIconBitmap: drawable '$drawableName' not found in $iconPackPackage")
                return null
            }
            @Suppress("DEPRECATION")
            val drawable = res.getDrawable(resId, null) ?: run {
                Log.w(TAG, "getIconBitmap: getDrawable returned null for '$drawableName'")
                return null
            }
            drawable.toBitmap(AppRepository.ICON_SIZE, AppRepository.ICON_SIZE)
        } catch (e: OutOfMemoryError) {
            Log.e(TAG, "getIconBitmap: OOM loading '$drawableName' from $iconPackPackage", e)
            null
        } catch (e: Exception) {
            Log.w(TAG, "getIconBitmap: failed '$drawableName' from $iconPackPackage", e)
            null
        }
    }
}
