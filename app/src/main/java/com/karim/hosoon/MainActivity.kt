package com.karim.hosoon

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.karim.hosoon.ui.AppRoot
import com.karim.hosoon.ui.HosoonTheme

class MainActivity : ComponentActivity() {
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        val open = intent?.getStringExtra("open")
        setContent { HosoonTheme { AppRoot(open) } }
    }

    override fun onStop() {
        super.onStop()
        com.karim.hosoon.widget.HosoonWidget.refresh(this)
    }
}
