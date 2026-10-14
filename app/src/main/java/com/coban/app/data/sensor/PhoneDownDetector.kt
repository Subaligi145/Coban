package com.coban.app.data.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.coban.app.domain.model.SofraRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject
import javax.inject.Singleton

// Yeni bir duruş ancak bu kadar süre korunursa kabul edilir; masaya çarpma, telefonu
// hafifçe kaydırma gibi anlık hareketler "kaldırdı" sayılmasın.
private const val STABLE_MILLIS = 1_000L

@Singleton
class PhoneDownDetector @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val sensorManager = context.getSystemService(SensorManager::class.java)

    val isAvailable: Boolean
        get() = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

    // Telefonun ekranı aşağı bakacak şekilde masada durup durmadığını yayar.
    fun observeFaceDown(): Flow<Boolean> = callbackFlow {
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            trySend(false)
            awaitClose { }
            return@callbackFlow
        }

        var stableState: Boolean? = null
        var candidateState: Boolean? = null
        var candidateSince = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val faceDown = SofraRules.isFaceDown(event.values[0], event.values[1], event.values[2])
                val now = SystemClock.elapsedRealtime()
                if (faceDown != candidateState) {
                    candidateState = faceDown
                    candidateSince = now
                }
                if (stableState == null || (faceDown != stableState && now - candidateSince >= STABLE_MILLIS)) {
                    stableState = faceDown
                    trySend(faceDown)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }.distinctUntilChanged()
}
