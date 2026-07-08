package com.symbl.app

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.Build

object Haptics {
    private var vibrator: Vibrator? = null

    fun init(context: Context) {
        if (vibrator != null) return
        vibrator = if (Build.VERSION.SDK_INT >= 31) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun buzz(ms: Long, amplitude: Int) {
        if (!Store.haptics) return
        try { vibrator?.vibrate(VibrationEffect.createOneShot(ms, amplitude)) } catch (_: Exception) {}
    }

    fun tick() = buzz(12, 90)
    fun light() = buzz(18, 130)
    fun success() {
        if (!Store.haptics) return
        try {
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 24, 60, 32), intArrayOf(0, 160, 0, 220), -1))
        } catch (_: Exception) {}
    }
    fun error() = buzz(140, 180)
}
