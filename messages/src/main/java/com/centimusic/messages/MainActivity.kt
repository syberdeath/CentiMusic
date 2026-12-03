package com.centimusic.messages

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.centimusic.messages.ui.MessagesApp
import com.centimusic.messages.ui.theme.CentiMessagesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { CentiMessagesTheme { MessagesApp() } }
    }
}
