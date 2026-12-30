package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Low-pass filtered gentle device tilt offset in [-1f, 1f] for subtle depth parallax.
 * Requires zero permissions, pauses automatically when leaving RESUMED, and stays completely flat
 * when motion is disabled or reduced-motion is active.
 */
@Composable
fun rememberTiltParallax(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val offsetState = remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(enabled, context, lifecycleOwner) {
        if (!enabled) {
            offsetState.value = Offset.Zero
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose { }
        }

        var smoothX = 0f
        var smoothY = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = (event.values.getOrNull(0) ?: 0f) / 6.5f
                val rawY = ((event.values.getOrNull(1) ?: 0f) - 4.5f) / 6.5f
                val targetX = (-rawX).coerceIn(-1f, 1f)
                val targetY = rawY.coerceIn(-1f, 1f)
                // Very heavy low-pass filter so parallax feels like floating through water
                smoothX += (targetX - smoothX) * 0.08f
                smoothY += (targetY - smoothY) * 0.08f
                offsetState.value = Offset(smoothX, smoothY)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun register() {
            try {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            } catch (_: Exception) {
            }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> sensorManager.unregisterListener(listener)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
            offsetState.value = Offset.Zero
        }
    }
    return offsetState
}

/**
 * Optional opt-in ambient light reading (lux) strictly local on-device.
 * Never uploaded and never registered unless Eric explicitly enables it.
 */
@Composable
fun rememberAmbientLightLux(enabled: Boolean): State<Float> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val luxState = remember { mutableFloatStateOf(-1f) }

    DisposableEffect(enabled, context, lifecycleOwner) {
        if (!enabled) {
            luxState.floatValue = -1f
            return@DisposableEffect onDispose { }
        }
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (sensorManager == null || lightSensor == null) {
            return@DisposableEffect onDispose { }
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val lux = event.values.getOrNull(0) ?: return
                if (luxState.floatValue < 0f) {
                    luxState.floatValue = lux
                } else {
                    luxState.floatValue += (lux - luxState.floatValue) * 0.15f
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        fun register() {
            try {
                sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
            } catch (_: Exception) {
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> register()
                Lifecycle.Event.ON_PAUSE -> sensorManager.unregisterListener(listener)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            register()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
        }
    }
    return luxState
}

/**
 * Chamber-instrument haptic choreography: delicate, reassuring tactile pulses
 * replacing harsh buzzer vibrations. Honors the user's haptic preference everywhere.
 */
object RemansoHaptics {

    private fun vibrator(context: Context): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun compassTick(context: Context, enabled: Boolean) {
        if (!enabled) return
        val v = vibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_TICK)) {
                v.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f)
                        .compose()
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(14L, 55))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(14L)
            }
        } catch (_: Exception) {
        }
    }

    fun anchorSaved(context: Context, enabled: Boolean) {
        if (!enabled) return
        val v = vibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, VibrationEffect.Composition.PRIMITIVE_CLICK)
            ) {
                v.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.38f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.25f, 85)
                        .compose()
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 14, 70, 18), intArrayOf(0, 48, 0, 72), -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(24L)
            }
        } catch (_: Exception) {
        }
    }

    fun penumbraToggle(context: Context, enabled: Boolean) {
        if (!enabled) return
        val v = vibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) {
                v.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.28f)
                        .compose()
                )
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(26L, 38))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(22L)
            }
        } catch (_: Exception) {
        }
    }
}
