package com.iaso.app.core.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Provides clean Android OS-level tactile vibration waveforms for clinical confirmations and alerts.
 */
object HapticHelper {

    private fun vibrator(context: Context): Vibrator? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun vibrateDoseTaken(context: Context) {
        runCatching {
            val v = vibrator(context) ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 18L, 48L, 28L), intArrayOf(0, 140, 0, 210), -1))
        }
    }

    fun vibrateSoftTick(context: Context) {
        runCatching {
            val v = vibrator(context) ?: return
            if (!v.hasVibrator()) return
            v.vibrate(VibrationEffect.createOneShot(14L, 110))
        }
    }

    fun vibrateAlertPulse(context: Context) {
        runCatching {
            val v = vibrator(context) ?: return
            if (!v.hasVibrator()) return
            v.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 30L, 65L, 30L, 65L, 45L),
                    intArrayOf(0, 150, 0, 180, 0, 220),
                    -1
                )
            )
        }
    }
}
