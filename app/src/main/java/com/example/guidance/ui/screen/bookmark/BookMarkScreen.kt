package com.example.guidance.ui.screen.bookmark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.guidance.BookMark
import com.example.guidance.ui.theme.GuidanceTheme
import java.io.File

class BookMarkScreen: ComponentActivity() {
    private var examName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        this.examName = intent.getStringExtra("examName") ?: ""
        if (this.examName.isEmpty()) {
            finish()
        }

        enableEdgeToEdge()
        setContent {
            GuidanceTheme() {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                }
            }
        }
    }
}