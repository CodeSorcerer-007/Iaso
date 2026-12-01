package com.iaso.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import com.iaso.app.IasoApplication
import com.iaso.app.core.designsystem.IasoTheme
import com.iaso.app.ui.navigation.AppNavigation
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Result handled gracefully without blocking user
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Contextual notification permission check on Android 13+ (API 33+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val app = application as IasoApplication

        setContent {
            IasoTheme {
                val prefs by app.preferencesRepository.userPreferencesFlow.collectAsState(initial = null)
                val scope = rememberCoroutineScope()

                AppNavigation(
                    app = app,
                    hasCompletedOnboarding = prefs?.hasCompletedOnboarding ?: true,
                    onCompleteOnboarding = {
                        scope.launch {
                            app.preferencesRepository.setCompletedOnboarding(true)
                        }
                    }
                )
            }
        }
    }
}
