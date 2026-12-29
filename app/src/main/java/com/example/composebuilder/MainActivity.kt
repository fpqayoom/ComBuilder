package com.example.composebuilder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.composebuilder.ui.AppTheme
import com.example.composebuilder.ui.BuilderApp
import com.example.composebuilder.ui.BuilderViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                val vm: BuilderViewModel = viewModel()
                BuilderApp(vm)
            }
        }
    }
}
