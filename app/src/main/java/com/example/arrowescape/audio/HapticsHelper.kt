package com.example.arrowescape.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsHelper(context: Context) {

    @Volatile var enabled: Boolean = true

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun tick() = pulse(14L, 90)
    fun error() = wave(longArrayOf(0L, 34L, 40L, 34L), intArrayOf(0, 190, 0, 160))
    fun success() = pulse(24L, 145)
    fun gameOver() = wave(longArrayOf(0L, 55L, 60L, 85L), intArrayOf(0, 170, 0, 120))
    fun complete() = wave(longArrayOf(0L, 28L, 40L, 36L, 40L, 60L), intArrayOf(0, 130, 0, 175, 0, 225))

    private fun pulse(ms: Long, amp: Int) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amp.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        }
    }

    private fun wave(timings: LongArray, amps: IntArray) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        }
    }
}
