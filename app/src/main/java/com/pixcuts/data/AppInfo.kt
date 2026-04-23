package com.pixcuts.data

import android.graphics.Bitmap

data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val defaultIcon: Bitmap
)
