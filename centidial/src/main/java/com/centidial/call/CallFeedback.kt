package com.centidial.call

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.TelecomManager
import com.centidial.data.DialSettings

/** Small call extras driven by settings: connect / end vibrations and flip-to-silence. */
class CallFeedback(private val context: Context) : SensorEventListener {
    private val sensors = context.getSystemService(SensorManager::class.java)
    private var listening = false
    private var faceDownSince = 0L

    private fun vibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    private fun buzz(ms: Long) {
        runCatching { vibrator()?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    fun onConnected() {
        if (DialSettings.current(context).vibrateOnConnect) buzz(60)
    }

    fun onEnded() {
        if (DialSettings.current(context).vibrateOnEnd) buzz(120)
    }

    /** Listens for the phone being turned face down while a call rings. */
    fun setRinging(ringing: Boolean) {
        val want = ringing && DialSettings.current(context).flipToSilence
        if (want == listening) return
        val sm = sensors ?: return
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        if (want) {
            faceDownSince = 0L
            sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_NORMAL)
        } else {
            sm.unregisterListener(this)
        }
        listening = want
    }

    // The default phone app may silence the ringer without MODIFY_PHONE_STATE.
    @SuppressLint("MissingPermission")
    override fun onSensorChanged(event: SensorEvent) {
        val z = event.values.getOrNull(2) ?: return
        if (z < -8.5f) {
            val now = System.currentTimeMillis()
            if (faceDownSince == 0L) faceDownSince = now
            if (now - faceDownSince > 600) {
                runCatching { context.getSystemService(TelecomManager::class.java)?.silenceRinger() }
                setRinging(false)
            }
        } else {
            faceDownSince = 0L
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
