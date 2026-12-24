package com.visentastudio.fichat.ui.tools

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object HapticFeedbackHelper {

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /**
     * Subtle click feedback when sending a message or tapping an interactive element.
     */
    fun performClick(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(20L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Light tick feedback when reacting with emoji or switching options.
     */
    fun performTick(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(10L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Heavy click feedback for emergency SOS activation or critical actions.
     */
    fun performHeavyClick(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Realistic walkie-talkie Push-to-Talk key-down haptic:
     * crisp mechanical switch latch immediately followed by a solid RF carrier lock thud.
     */
    fun performPttPress(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val supportsRich = vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_THUD
                )
                if (supportsRich) {
                    val composition = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.82f, 22)
                        .compose()
                    vibrator.vibrate(composition)
                    return
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 18L, 22L, 34L)
                val amplitudes = if (vibrator.hasAmplitudeControl()) {
                    intArrayOf(0, 235, 0, 145)
                } else {
                    intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 20L, 24L, 30L), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * Realistic walkie-talkie Push-to-Talk key-release haptic:
     * spring-back unlatch snap tapering into a crisp two-beat radio squelch / roger tail.
     */
    fun performPttRelease(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val supportsRich = vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                )
                if (supportsRich) {
                    val composition = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.75f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.50f, 34)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.30f, 24)
                        .compose()
                    vibrator.vibrate(composition)
                    return
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val supportsRich = vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
                if (supportsRich) {
                    val composition = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f, 36)
                        .compose()
                    vibrator.vibrate(composition)
                    return
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 14L, 28L, 12L, 22L, 10L)
                val amplitudes = if (vibrator.hasAmplitudeControl()) {
                    intArrayOf(0, 175, 0, 95, 0, 58)
                } else {
                    intArrayOf(
                        0,
                        VibrationEffect.DEFAULT_AMPLITUDE,
                        0,
                        VibrationEffect.DEFAULT_AMPLITUDE,
                        0,
                        VibrationEffect.DEFAULT_AMPLITUDE
                    )
                }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 14L, 28L, 14L), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * Subtle squelch-open double-tick when an incoming live walkie-talkie transmission begins.
     */
    fun performPttIncomingCarrier(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
                    val composition = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.42f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.62f, 32)
                        .compose()
                    vibrator.vibrate(composition)
                    return
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 10L, 32L, 14L)
                val amplitudes = if (vibrator.hasAmplitudeControl()) {
                    intArrayOf(0, 85, 0, 130)
                } else {
                    intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 10L, 32L, 14L), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * Crisp mechanical rotary-knob detent feedback when changing radio channels.
     */
    fun performChannelDetent(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val supportsRich = vibrator.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK
                )
                if (supportsRich) {
                    val composition = VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.68f, 0)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 16)
                        .compose()
                    vibrator.vibrate(composition)
                    return
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 12L, 14L, 8L)
                val amplitudes = if (vibrator.hasAmplitudeControl()) {
                    intArrayOf(0, 180, 0, 85)
                } else {
                    intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(14L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Short double-thud feedback when PTT transmission cannot start (e.g., locked or missing mic permission).
     */
    fun performPttDenied(context: Context) {
        try {
            val vibrator = getVibrator(context) ?: return
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 22L, 42L, 22L)
                val amplitudes = if (vibrator.hasAmplitudeControl()) {
                    intArrayOf(0, 160, 0, 160)
                } else {
                    intArrayOf(0, VibrationEffect.DEFAULT_AMPLITUDE, 0, VibrationEffect.DEFAULT_AMPLITUDE)
                }
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 22L, 42L, 22L), -1)
            }
        } catch (_: Exception) {}
    }
}
