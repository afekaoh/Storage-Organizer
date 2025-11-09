package com.adam.storageorganizer

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.adam.storageorganizer.ui.theme.StorageOrganizerTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mgr = getSystemService(NotificationManager::class.java)
        mgr?.createNotificationChannel(
            NotificationChannel(
                "import_channel",
                "Imports",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "CSV item imports" }
        )
        setContent {
            StorageOrganizerTheme {
                AppRoot()
            }
        }
    }
}

