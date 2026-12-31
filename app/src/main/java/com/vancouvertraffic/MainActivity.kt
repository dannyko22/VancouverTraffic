package com.vancouvertraffic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.vancouvertraffic.ui.TrafficMapScreen
import com.vancouvertraffic.ui.TrafficViewModel
import com.vancouvertraffic.ui.theme.VancouverTrafficTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TrafficViewModel by viewModels {
        TrafficViewModel.Factory((application as VancouverTrafficApp).cameraRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VancouverTrafficTheme {
                TrafficMapScreen(viewModel = viewModel)
            }
        }
    }
}
