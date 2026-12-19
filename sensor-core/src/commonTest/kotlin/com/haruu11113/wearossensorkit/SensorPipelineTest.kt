package com.haruu11113.wearossensorkit

import com.haruu11113.wearossensorkit.pipeline.SensorConsumer
import com.haruu11113.wearossensorkit.pipeline.SensorPipeline
import com.haruu11113.wearossensorkit.sensing.SensorCollector
import com.haruu11113.wearossensorkit.sensing.SensorCollectorListener
import com.haruu11113.wearossensorkit.sensing.SensorData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SensorPipelineTest {
    private class FakeCollector : SensorCollector {
        var listener: SensorCollectorListener? = null
        override fun start(listener: SensorCollectorListener) { this.listener = listener }
        override fun stop() { listener = null }
        fun emit(data: SensorData) = listener?.onSensorData(data)
    }

    private class RecordingConsumer(private val log: MutableList<String>, private val name: String) : SensorConsumer {
        val received = mutableListOf<SensorData>()
        override fun onData(data: SensorData) { received += data }
        override fun onStop() { log += "stop:$name" }
    }

    /** すべての Consumer に配る */
    @Test
    fun deliversToAllConsumers() {
        val collector = FakeCollector()
        val log = mutableListOf<String>()
        val a = RecordingConsumer(log, "a")
        val b = RecordingConsumer(log, "b")
        val pipeline = SensorPipeline(listOf(collector), listOf(a, b))

        pipeline.start()
        val data = SensorData("x", floatArrayOf(1f), 1L)
        collector.emit(data)

        assertEquals(listOf(data), a.received)
        assertEquals(listOf(data), b.received)
    }

    /** 止めると Collector を止めてから Consumer を止める */
    @Test
    fun stopsCollectorsThenConsumers() {
        val collector = FakeCollector()
        val log = mutableListOf<String>()
        val pipeline = SensorPipeline(listOf(collector), listOf(RecordingConsumer(log, "a")))

        pipeline.start()
        pipeline.stop()

        assertTrue(collector.listener == null)
        assertEquals(listOf("stop:a"), log)
    }
}
