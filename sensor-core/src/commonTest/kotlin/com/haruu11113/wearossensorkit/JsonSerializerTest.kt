package com.haruu11113.wearossensorkit

import com.haruu11113.wearossensorkit.pipeline.JsonSerializer
import com.haruu11113.wearossensorkit.sensing.SensorData
import kotlin.test.Test
import kotlin.test.assertEquals

class JsonSerializerTest {
    private val serializer = JsonSerializer()

    /** 整数になる値は小数点を付けない */
    @Test
    fun wholeNumberHasNoDecimalPoint() {
        val data = SensorData("step_detector", floatArrayOf(1f), 42L)
        assertEquals("""{"type":"step_detector","values":[1],"timestamp_ns":42}""", serializer.serialize(data))
    }

    /** 複数の値と負の値 */
    @Test
    fun multipleAndNegativeValues() {
        val data = SensorData("accelerometer", floatArrayOf(0.5f, -9.75f, 0f), 123456789L)
        assertEquals(
            """{"type":"accelerometer","values":[0.5,-9.75,0],"timestamp_ns":123456789}""",
            serializer.serialize(data)
        )
    }

    /** 値が空でも書ける */
    @Test
    fun emptyValues() {
        val data = SensorData("x", floatArrayOf(), 0L)
        assertEquals("""{"type":"x","values":[],"timestamp_ns":0}""", serializer.serialize(data))
    }

    /** 文字列はエスケープする */
    @Test
    fun escapesStrings() {
        val data = SensorData("a\"b\\c\n", floatArrayOf(), 0L)
        assertEquals("""{"type":"a\"b\\c\n","values":[],"timestamp_ns":0}""", serializer.serialize(data))
    }

    /** NaN は null にする */
    @Test
    fun nanBecomesNull() {
        val data = SensorData("x", floatArrayOf(Float.NaN), 0L)
        assertEquals("""{"type":"x","values":[null],"timestamp_ns":0}""", serializer.serialize(data))
    }
}
