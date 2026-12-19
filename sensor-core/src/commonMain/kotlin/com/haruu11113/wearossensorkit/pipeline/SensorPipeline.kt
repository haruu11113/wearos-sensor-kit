package com.haruu11113.wearossensorkit.pipeline

import com.haruu11113.wearossensorkit.sensing.SensorCollector
import com.haruu11113.wearossensorkit.sensing.SensorCollectorListener
import com.haruu11113.wearossensorkit.sensing.SensorData

/** Collector から届いた値を、すべての Consumer に配る。保存や送信の中身は知らない */
class SensorPipeline(
    private val collectors: List<SensorCollector>,
    private val consumers: List<SensorConsumer>
) {
    fun start() {
        val listener = object : SensorCollectorListener {
            override fun onSensorData(data: SensorData) {
                consumers.forEach { it.onData(data) }
            }
        }
        collectors.forEach { it.start(listener) }
    }

    fun stop() {
        collectors.forEach { it.stop() }                  // ① 新しい値を止める
        consumers.forEach { it.onStop() }                 // ② 溜まっている処理を流し切る
    }
}
