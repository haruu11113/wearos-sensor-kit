package com.haruu11113.wearossensorkit.pipeline

import android.content.Context
import android.util.Log
import com.haruu11113.wearossensorkit.network.DataSender
import com.haruu11113.wearossensorkit.sensing.SensorCollector
import com.haruu11113.wearossensorkit.storage.SensorDataStore
import com.haruu11113.wearossensorkit.storage.SQLiteStore

/**
 * Pipeline と SyncJob を組み立てる手助け（任意）。保存先を 1 つにして、
 * `StoreConsumer` と `SyncJob` に同じものを渡すために使う。
 *
 * 2.0 からは各モジュールをアプリ側で直接組み立ててもよい。
 */
class SensorPipelineFactory(
    context: Context,
    val store: SensorDataStore = SQLiteStore(context),
    val serializer: SensorDataSerializer = JsonSerializer()
) {
    fun storeConsumer(): StoreConsumer = StoreConsumer(store, serializer)
    fun senderConsumer(sender: DataSender): SenderConsumer = SenderConsumer(sender, serializer)

    fun buildPipeline(
        collectors: List<SensorCollector>,
        consumers: List<SensorConsumer>
    ): SensorPipeline = SensorPipeline(collectors, consumers)

    fun buildSyncJob(sender: DataSender): SyncJob =
        SyncJob(store, sender, onError = { Log.e(TAG, "送信失敗。次回リトライ", it) })

    private companion object {
        const val TAG = "SyncJob"
    }
}
