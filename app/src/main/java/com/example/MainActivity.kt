package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.ApexVisionRoot
import com.example.ui.viewmodel.ApexVisionViewModel
import com.example.ui.viewmodel.ApexVisionViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ApexVisionApplication).container
        setContent {
            val vm: ApexVisionViewModel = viewModel(
                factory = ApexVisionViewModelFactory(container.repository, container.ttsPlayer)
            )
            ApexVisionRoot(viewModel = vm)
        }
    }
}
