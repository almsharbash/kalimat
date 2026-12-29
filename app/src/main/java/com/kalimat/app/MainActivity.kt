package com.kalimat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.kalimat.app.ui.AppRoot
import com.kalimat.app.ui.common.ToastHost
import com.kalimat.app.ui.theme.KalimatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KalimatTheme {
                Box(Modifier.fillMaxSize()) {
                    AppRoot()
                    ToastHost()
                }
            }
        }
    }
}
