package com.team5.movieguide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.team5.movieguide.ui.navigation.MovieNavHost
import com.team5.movieguide.ui.theme.MovieGuideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MovieGuideTheme {
                MovieNavHost()
            }
        }
    }
}
