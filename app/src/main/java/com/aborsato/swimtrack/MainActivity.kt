package com.aborsato.swimtrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.aborsato.swimtrack.ui.SwimTrackRoot
import com.aborsato.swimtrack.ui.theme.SwimTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SwimTrackTheme { SwimTrackRoot((application as SwimTrackApplication).container) }
        }
    }
}
