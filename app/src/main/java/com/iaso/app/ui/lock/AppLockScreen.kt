package com.iaso.app.ui.lock

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iaso.app.R
import com.iaso.app.core.designsystem.SwissPinPad
import com.iaso.app.core.security.AppLockCrypto
import com.iaso.app.core.util.HapticHelper

@Composable
fun AppLockScreen(
    expectedPinHash: String,
    biometricAvailable: Boolean,
    hapticsEnabled: Boolean,
    onUnlockSuccess: () -> Unit,
    onRequestBiometric: () -> Unit
) {
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    val wrongPinMsg = stringResource(R.string.app_lock_wrong_pin)

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            onRequestBiometric()
        }
    }

    val handleDigit: (Char) -> Unit = { digit ->
        if (enteredPin.length < 4) {
            if (hapticsEnabled) HapticHelper.vibrateSoftTick(context)
            errorText = null
            val next = enteredPin + digit
            enteredPin = next
            if (next.length == 4) {
                if (AppLockCrypto.verifyPin(next, expectedPinHash)) {
                    if (hapticsEnabled) HapticHelper.vibrateDoseTaken(context)
                    onUnlockSuccess()
                } else {
                    if (hapticsEnabled) HapticHelper.vibrateAlertPulse(context)
                    errorText = wrongPinMsg
                    enteredPin = ""
                }
            }
        }
    }

    val handleBackspace: () -> Unit = {
        if (enteredPin.isNotEmpty()) {
            if (hapticsEnabled) HapticHelper.vibrateSoftTick(context)
            enteredPin = enteredPin.dropLast(1)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LockHeader(
                            biometricAvailable = biometricAvailable,
                            onRequestBiometric = onRequestBiometric
                        )
                    }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        SwissPinPad(
                            enteredDigits = enteredPin,
                            onDigitPress = handleDigit,
                            onBackspace = handleBackspace,
                            keySize = 52.dp,
                            errorText = errorText
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LockHeader(
                        biometricAvailable = false,
                        onRequestBiometric = onRequestBiometric
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    SwissPinPad(
                        enteredDigits = enteredPin,
                        onDigitPress = handleDigit,
                        onBackspace = handleBackspace,
                        errorText = errorText
                    )
                    if (biometricAvailable) {
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(onClick = onRequestBiometric) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null)
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(stringResource(R.string.app_lock_use_biometric))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LockHeader(
    biometricAvailable: Boolean,
    onRequestBiometric: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(56.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = stringResource(R.string.app_lock_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.app_lock_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    if (biometricAvailable) {
        Spacer(modifier = Modifier.height(12.dp))
        TextButton(onClick = onRequestBiometric) {
            Icon(Icons.Default.Fingerprint, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.app_lock_use_biometric))
        }
    }
}
