package com.haruu11113.wearossensorkit.sensing

/**
 * センサー値 1 件。
 *
 * @param type        センサーの種類（`TYPE_*` の定数）
 * @param values      値。意味は種類ごとに違う
 * @param timestampNs 端末の起動からの経過時間（ナノ秒）。Android の `SensorEvent.timestamp` と同じ基準。
 *                    実際の時刻への変換は Android では `SensorTime`（sensor-core）を使う
 */
data class SensorData(
    val type: String,
    val values: FloatArray,
    val timestampNs: Long
) {
    companion object {
        const val TYPE_ACCELEROMETER         = "accelerometer"
        const val TYPE_HEART_RATE            = "heart_rate"
        const val TYPE_LIGHT                 = "light"

        const val TYPE_GYROSCOPE             = "gyroscope"
        const val TYPE_MAGNETIC_FIELD        = "magnetic_field"
        const val TYPE_ROTATION_VECTOR       = "rotation_vector"
        const val TYPE_STEP_COUNTER          = "step_counter"
        const val TYPE_STEP_DETECTOR         = "step_detector"
        const val TYPE_GRAVITY               = "gravity"
        const val TYPE_LINEAR_ACCELERATION   = "linear_acceleration"
        const val TYPE_PRESSURE              = "pressure"
        const val TYPE_HEART_BEAT            = "heart_beat"
        const val TYPE_OXYGEN_SATURATION     = "oxygen_saturation"
        const val TYPE_SKIN_TEMPERATURE      = "skin_temperature"
        const val TYPE_OFF_BODY_DETECT       = "off_body_detect"

        /** 利用者の状態（眠っている、運動中など）。値の意味は sensor-wear-health の `UserActivityStates` */
        const val TYPE_USER_ACTIVITY_STATE   = "user_activity_state"
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SensorData) return false
        return type == other.type &&
            values.contentEquals(other.values) &&
            timestampNs == other.timestampNs
    }

    override fun hashCode(): Int {
        var result = type.hashCode()
        result = 31 * result + values.contentHashCode()
        result = 31 * result + timestampNs.hashCode()
        return result
    }
}
