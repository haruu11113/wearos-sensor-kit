package com.haruu11113.wearossensorkit.storage

/**
 * 送る前のデータを端末に溜める場所。中身は文字列として扱い、何のデータかは知らない。
 *
 * `save()` が ID を返すのは、送れた分だけを `delete(ids)` で安全に消すため（store-and-forward）。
 * `readAll()` から `delete()` までの間に新しく保存されたものを、誤って消さない。
 */
interface SensorDataStore {
    /** 保存して ID を返す */
    fun save(data: String): Long

    /** 保存されているものを、古い順に ID 付きで返す */
    fun readAll(): List<Pair<Long, String>>

    /** 指定した ID だけを消す */
    fun delete(ids: List<Long>)
}
