package com.iboard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.iboard.keyboard.IBoardInputMethodService
import com.iboard.settings.IBoardSettingsApp

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val requestMic = intent?.getStringExtra(IBoardInputMethodService.EXTRA_ACTION) ==
            IBoardInputMethodService.ACTION_REQUEST_MIC_PERMISSION

        setContent {
            IBoardSettingsApp(requestMicPermissionOnLaunch = requestMic)
        }
    }
}
