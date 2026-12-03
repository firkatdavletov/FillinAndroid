package com.firkat.fillin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.firkat.fillin.feature.launch.presentation.LaunchViewModel
import com.firkat.fillin.ui.navigation.FillinNavHost
import com.firkat.fillin.ui.theme.FillinTheme
import com.firkat.fillin.ui.theme.saldomiDesignColors
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    private val launch: LaunchViewModel by viewModel()

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        var routeComposed = false
        splashScreen.setKeepOnScreenCondition { !routeComposed }
        launch.start()

        setContent {
            FillinTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.saldomiDesignColors.background
                ) {
                    FillinNavHost(launch = launch, onRouteComposed = { routeComposed = true })
                }
            }
        }
    }
}
