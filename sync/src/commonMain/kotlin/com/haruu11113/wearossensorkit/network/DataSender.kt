package com.haruu11113.wearossensorkit.network

/**
 * 文字列のデータを外へ送る。送り方（UDP、HTTP、BLE など）は実装ごとに違う。
 *
 * `SyncJob` で使う実装は、送れなかったときに例外を投げること。
 * 例外が出なければ、`SyncJob` は送れたものとして保存先から消す。
 */
interface DataSender {
    fun send(payload: String)

    /** バッファを持つ実装が、残りを送り切るためのライフサイクルフック */
    fun onStop() {}
}
