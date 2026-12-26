package dev.abdulsamad.unbutton.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

/** Shows the rescue guide. A separate activity, so Back works without a navigation library. */
class GuideActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        drawBehindSystemBars()
        setContent { UnbuttonTheme { GuideScreen() } }
    }
}
