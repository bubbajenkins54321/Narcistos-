package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.firebase.configureAppCheck
import com.example.ui.ChatScreen
import com.example.ui.SparringViewModel
import com.example.ui.theme.NarcistosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(applicationContext, intent)

        enableEdgeToEdge()
        setContent {
            NarcistosTheme {
                val viewModel: SparringViewModel = viewModel(
                    factory = SparringViewModel.factory(applicationContext)
                )
                ChatScreen(viewModel = viewModel)
            }
        }
    }
}
