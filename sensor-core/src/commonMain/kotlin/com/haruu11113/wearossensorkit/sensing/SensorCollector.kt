package com.haruu11113.wearossensorkit.sensing

/**
 * センサー値を取る部品の共通の窓口。
 *
 * OS ごと・取り方ごとの実装（Android の `SensorManager`、Wear OS の Health Services、iOS の CoreMotion など）は
 * これを実装する。`SensorPipeline` はこのインターフェースだけを知っている。
 */
interface SensorCollector {
    /** 取得を始め、値が取れるたびに [listener] に渡す。センサーがない端末では何もしない */
    fun start(listener: SensorCollectorListener)

    /** 取得を止める。止めたあとは [SensorCollectorListener] を呼ばない */
    fun stop()
}
