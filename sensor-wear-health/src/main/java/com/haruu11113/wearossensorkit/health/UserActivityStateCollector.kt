package com.haruu11113.wearossensorkit.health

import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.PassiveListenerCallback
import androidx.health.services.client.PassiveMonitoringClient
import androidx.health.services.client.data.PassiveListenerConfig
import androidx.health.services.client.data.UserActivityInfo
import androidx.health.services.client.data.UserActivityState
import com.haruu11113.wearossensorkit.sensing.SensorCollector
import com.haruu11113.wearossensorkit.sensing.SensorCollectorListener
import com.haruu11113.wearossensorkit.sensing.SensorData
import com.haruu11113.wearossensorkit.sensing.SensorTime

/**
 * Wear OS の Health Services が判定した、利用者の状態（眠っている、運動中、ふだんの活動）を受け取る。
 *
 * 状態が変わるたびに、`type = SensorData.TYPE_USER_ACTIVITY_STATE`、`values[0]` = [UserActivityStates] の番号、
 * `timestampNs` = 状態が変わった時刻（端末の起動からの経過ナノ秒。ほかのセンサーと同じ基準）の値を 1 件渡す。
 * 眠り始めは `ASLEEP` に変わったとき、起きたのは `ASLEEP` からほかの状態に変わったとき。
 *
 * - 値はまとめて届くことがあり、状態が変わった時刻は受け取った時刻より前のことがある。
 * - 受け取れるのは、アプリのプロセスが動いている間だけ（前面サービスの中で使う）。
 * - `ACTIVITY_RECOGNITION` の実行時の許可が要る。
 * - この端末が「眠っている」状態に対応していないときは何もせず、[onUnsupported] を呼ぶ。
 */
class UserActivityStateCollector(
    context: Context,
    private val onUnsupported: () -> Unit = {}
) : SensorCollector {

    private val client: PassiveMonitoringClient =
        HealthServices.getClient(context).passiveMonitoringClient
    private val executor = ContextCompat.getMainExecutor(context)

    @Volatile
    private var listener: SensorCollectorListener? = null

    private val callback = object : PassiveListenerCallback {
        override fun onUserActivityInfoReceived(info: UserActivityInfo) {
            listener?.onSensorData(toSensorData(info))
        }

        override fun onRegistrationFailed(throwable: Throwable) {
            Log.e(TAG, "Health Services への登録に失敗", throwable)
        }

        override fun onPermissionLost() {
            Log.w(TAG, "ACTIVITY_RECOGNITION の許可が取り消された")
        }
    }

    override fun start(listener: SensorCollectorListener) {
        this.listener = listener
        val future = client.getCapabilitiesAsync()
        future.addListener({
            val supported = runCatching { future.get() }
                .onFailure { Log.e(TAG, "対応状況を取得できない", it) }
                .getOrNull()
                ?.supportedUserActivityStates
                ?.contains(UserActivityState.USER_ACTIVITY_ASLEEP) == true
            when {
                this.listener == null -> Unit // 確認の間に stop() された
                !supported -> onUnsupported()
                else -> client.setPassiveListenerCallback(CONFIG, executor, callback)
            }
        }, executor)
    }

    override fun stop() {
        if (listener == null) return
        listener = null
        client.clearPassiveListenerCallbackAsync()
    }

    private fun toSensorData(info: UserActivityInfo) = SensorData(
        type = SensorData.TYPE_USER_ACTIVITY_STATE,
        values = floatArrayOf(UserActivityStates.from(info.userActivityState).toFloat()),
        timestampNs = SensorTime.epochMillisToBootNanos(info.stateChangeTime.toEpochMilli())
    )

    private companion object {
        const val TAG = "UserActivityState"
        val CONFIG: PassiveListenerConfig = PassiveListenerConfig.builder()
            .setShouldUserActivityInfoBeRequested(true)
            .build()
    }
}
