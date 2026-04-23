package com.pixcuts

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.pixcuts.ui.MainScreen
import com.pixcuts.ui.theme.PixcutsTheme

private const val ACTIVITY_LOG = "PixcutsApp"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(ACTIVITY_LOG, "Uncaught in thread ${thread.name}", throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixcutsTheme {
                MainScreen()
            }
        }
    }
}
