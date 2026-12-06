package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.DevouementApp
import com.example.ui.DevouementViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DevouementViewModel by viewModels {
        val app = application as DevouementApplication
        DevouementViewModel.Factory(
            repository = app.repository,
            preferencesRepository = app.preferencesRepository,
            alarmScheduler = app.alarmScheduler
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DevouementApp(viewModel = viewModel)
        }
    }
}
