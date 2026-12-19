package com.haruu11113.wearossensorkit.health

import androidx.health.services.client.data.UserActivityState

/**
 * `SensorData.TYPE_USER_ACTIVITY_STATE` の値（`values[0]`）の意味。
 *
 * Health Services の内部の番号は使わず、このライブラリで固定した番号にしている。
 * 保存したデータや BLE で送ったデータの意味が、Health Services の版で変わらないようにするため。
 */
object UserActivityStates {
    const val UNKNOWN = 0
    const val EXERCISE = 1
    const val PASSIVE = 2
    const val ASLEEP = 3

    fun from(state: UserActivityState): Int = when (state) {
        UserActivityState.USER_ACTIVITY_EXERCISE -> EXERCISE
        UserActivityState.USER_ACTIVITY_PASSIVE -> PASSIVE
        UserActivityState.USER_ACTIVITY_ASLEEP -> ASLEEP
        else -> UNKNOWN
    }
}
