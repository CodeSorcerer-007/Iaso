package com.iaso.app.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.iaso.app.IasoApplication
import com.iaso.app.core.designsystem.IasoTheme
import com.iaso.app.core.notifications.NotificationHelper
import com.iaso.app.ui.lock.AppLockScreen
import com.iaso.app.ui.navigation.AppNavigation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val pendingNavDestination = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureIntentNavigation(intent)

        val app = application as IasoApplication

        setContent {
            IasoTheme {
                val prefs by app.preferencesRepository.userPreferencesFlow.collectAsState(initial = null)
                val navDest by pendingNavDestination.collectAsState()
                val scope = rememberCoroutineScope()

                val loadedPrefs = prefs
                if (loadedPrefs == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                    return@IasoTheme
                }

                var isUnlocked by rememberSaveable { mutableStateOf(!loadedPrefs.appLockEnabled) }
                var wasBackgrounded by rememberSaveable { mutableStateOf(false) }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner, loadedPrefs.appLockEnabled) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_STOP -> {
                                if (loadedPrefs.appLockEnabled && !isChangingConfigurations) {
                                    wasBackgrounded = true
                                }
                            }
                            Lifecycle.Event.ON_START -> {
                                if (loadedPrefs.appLockEnabled && wasBackgrounded) {
                                    isUnlocked = false
                                    wasBackgrounded = false
                                } else if (!loadedPrefs.appLockEnabled) {
                                    isUnlocked = true
                                }
                            }
                            else -> {}
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val pinHash = loadedPrefs.appLockPinHash
                if (loadedPrefs.appLockEnabled && !pinHash.isNullOrBlank() && !isUnlocked) {
                    val canBiometric = loadedPrefs.biometricLockEnabled && isBiometricReady()
                    AppLockScreen(
                        expectedPinHash = pinHash,
                        biometricAvailable = canBiometric,
                        hapticsEnabled = loadedPrefs.hapticsEnabled,
                        onUnlockSuccess = { isUnlocked = true },
                        onRequestBiometric = {
                            triggerBiometricPrompt(
                                onSuccess = { isUnlocked = true }
                            )
                        }
                    )
                } else {
                    AppNavigation(
                        app = app,
                        hasCompletedOnboarding = loadedPrefs.hasCompletedOnboarding,
                        pendingDestination = navDest,
                        onConsumePendingDestination = { pendingNavDestination.value = null },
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureIntentNavigation(intent)
    }

    private fun captureIntentNavigation(intent: Intent?) {
        val dest = intent?.getStringExtra(NotificationHelper.EXTRA_NAV_DESTINATION)
        if (!dest.isNullOrBlank()) {
            pendingNavDestination.value = dest
            intent.removeExtra(NotificationHelper.EXTRA_NAV_DESTINATION)
        }
    }

    private fun isBiometricReady(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = getSystemService(BiometricManager::class.java)
            @Suppress("DEPRECATION")
            manager?.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        } else {
            false
        }
    }

    private fun triggerBiometricPrompt(onSuccess: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        val cancellationSignal = CancellationSignal()
        val prompt = BiometricPrompt.Builder(this)
            .setTitle("Unlock Iaso")
            .setSubtitle("Verify your identity to view your medicines")
            .setNegativeButton("Use PIN", mainExecutor) { _, _ -> }
            .build()

        prompt.authenticate(
            cancellationSignal,
            mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    runOnUiThread { onSuccess() }
                }
            }
        )
    }
}
