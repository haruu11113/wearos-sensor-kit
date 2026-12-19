package com.haruu11113.wearossensorkit.pipeline

import com.haruu11113.wearossensorkit.sensing.SensorData

/**
 * `SensorData` を 1 行の JSON にする。
 *
 * 例: `{"type":"accelerometer","values":[0.12,-9.8,0.05],"timestamp_ns":123456789}`
 *
 * 1.x は Android の `org.json` で書いていたが、iOS でも使えるよう標準ライブラリだけで書いている。
 * 数値の書き方は `org.json` に合わせている（`9.0` は `9`）。
 */
class JsonSerializer : SensorDataSerializer {
    override fun serialize(data: SensorData): String = buildString {
        append("{\"type\":")
        appendJsonString(data.type)
        append(",\"values\":[")
        data.values.forEachIndexed { i, v ->
            if (i > 0) append(',')
            append(formatNumber(v.toDouble()))
        }
        append("],\"timestamp_ns\":")
        append(data.timestampNs)
        append('}')
    }

    private fun StringBuilder.appendJsonString(s: String) {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') {
                    append("\\u")
                    append(c.code.toString(16).padStart(4, '0'))
                } else {
                    append(c)
                }
            }
        }
        append('"')
    }

    /** JSON は NaN と無限大を表せないので null にする */
    private fun formatNumber(d: Double): String {
        if (d.isNaN() || d.isInfinite()) return "null"
        val s = d.toString()
        if ('.' in s && 'E' !in s && 'e' !in s) {
            return s.trimEnd('0').trimEnd('.')
        }
        return s
    }
}
