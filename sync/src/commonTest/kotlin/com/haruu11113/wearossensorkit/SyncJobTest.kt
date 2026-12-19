package com.haruu11113.wearossensorkit

import com.haruu11113.wearossensorkit.network.DataSender
import com.haruu11113.wearossensorkit.pipeline.SyncJob
import com.haruu11113.wearossensorkit.storage.SensorDataStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncJobTest {
    /** テスト用の、メモリの上だけの保存先 */
    private class InMemoryStore : SensorDataStore {
        private val items = LinkedHashMap<Long, String>()
        private var nextId = 1L
        override fun save(data: String): Long = nextId++.also { items[it] = data }
        override fun readAll(): List<Pair<Long, String>> = items.map { (id, data) -> id to data }
        override fun delete(ids: List<Long>) { ids.forEach { items.remove(it) } }
    }

    private class FakeSender(private val failOnCall: Int? = null) : DataSender {
        val sent = mutableListOf<String>()
        private var calls = 0
        override fun send(payload: String) {
            calls++
            if (calls == failOnCall) throw IllegalStateException("送信失敗")
            sent += payload
        }
    }

    /** まとめて送り、送れた分を消す */
    @Test
    fun sendsInChunksAndDeletesSent() {
        val store = InMemoryStore()
        store.save("{\"a\":1}"); store.save("{\"a\":2}"); store.save("{\"a\":3}")
        val sender = FakeSender()

        SyncJob(store, sender, chunkSize = 2).execute()

        assertEquals(listOf("[{\"a\":1},{\"a\":2}]", "[{\"a\":3}]"), sender.sent)
        assertTrue(store.readAll().isEmpty())
    }

    /** 失敗したら残りを消さずに止める */
    @Test
    fun stopsWithoutDeletingOnFailure() {
        val store = InMemoryStore()
        store.save("1"); store.save("2"); store.save("3")
        val sender = FakeSender(failOnCall = 2)
        val errors = mutableListOf<Throwable>()

        SyncJob(store, sender, chunkSize = 1, onError = { errors += it }).execute()

        assertEquals(listOf("[1]"), sender.sent)
        assertEquals(listOf("2", "3"), store.readAll().map { it.second })
        assertEquals(1, errors.size)
    }

    /** 送信中に保存されたものは消さない */
    @Test
    fun keepsItemsSavedDuringSend() {
        val store = InMemoryStore()
        store.save("1")
        val sender = object : DataSender {
            override fun send(payload: String) { store.save("新しい") }
        }

        SyncJob(store, sender).execute()

        assertEquals(listOf("新しい"), store.readAll().map { it.second })
    }
}
