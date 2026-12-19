package com.haruu11113.wearossensorkit.pipeline

import com.haruu11113.wearossensorkit.network.DataSender
import com.haruu11113.wearossensorkit.storage.SensorDataStore

/**
 * 溜めたデータを送り、送れた分だけ消す（store-and-forward）。
 *
 * `chunkSize` 件ずつ JSON の配列にまとめて送る。送信で例外が出たら、その回はそこで止め、
 * 残りは消さずに次の `execute()` で送り直す。
 *
 * @param onError 送信に失敗したときに呼ぶ（ログを書くなど）。1.x では Android の `Log` に書いていた
 */
class SyncJob(
    private val store: SensorDataStore,
    private val sender: DataSender,
    private val chunkSize: Int = DEFAULT_CHUNK_SIZE,
    private val onError: (Throwable) -> Unit = {}
) {
    fun execute() {
        val items = store.readAll()
        if (items.isEmpty()) return

        items.chunked(chunkSize).forEach { chunk ->
            val ids = chunk.map { it.first }
            val payload = aggregate(chunk.map { it.second })
            try {
                sender.send(payload)
                store.delete(ids)
            } catch (e: Exception) {
                onError(e)
                return
            }
        }
    }

    private fun aggregate(items: List<String>): String =
        "[${items.joinToString(",")}]"

    companion object {
        const val DEFAULT_CHUNK_SIZE = 100
    }
}
