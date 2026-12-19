package com.haruu11113.wearossensorkit.sensing

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * Android の `SensorManager` から値を取る Collector の土台。
 * サブクラスは `sensorType`・`samplingRate`・`formatData()` の 3 つを書くだけでよい。
 */
abstract class BaseSensorCollector(
    context: Context
) : SensorCollector, SensorEventListener {

    abstract val sensorType: Int
    abstract val samplingRate: Int
    abstract fun formatData(event: SensorEvent): SensorData

    private val sensorManager: SensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            ?: throw IllegalStateException("SensorManager is not available")

    private var listener: SensorCollectorListener? = null

    override fun start(listener: SensorCollectorListener) {
        this.listener = listener
        val sensor = sensorManager.getDefaultSensor(sensorType) ?: return
        sensorManager.registerListener(this, sensor, samplingRate)
    }

    override fun stop() {
        sensorManager.unregisterListener(this)
        listener = null
    }

    override fun onSensorChanged(event: SensorEvent) {
        val data = formatData(event)
        listener?.onSensorData(data)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {}
}
