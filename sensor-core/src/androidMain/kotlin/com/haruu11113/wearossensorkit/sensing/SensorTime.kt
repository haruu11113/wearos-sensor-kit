package com.haruu11113.wearossensorkit.sensing

import android.os.SystemClock

/**
 * `SensorData.timestampNs`（端末の起動からの経過ナノ秒）と、実際の時刻（エポックミリ秒）の変換。
 *
 * 端末を再起動すると基準が変わるので、再起動をまたいだ値は変換できない。
 */
object SensorTime {
    fun bootNanosToEpochMillis(timestampNs: Long): Long =
        System.currentTimeMillis() - (SystemClock.elapsedRealtimeNanos() - timestampNs) / 1_000_000

    fun epochMillisToBootNanos(epochMillis: Long): Long =
        SystemClock.elapsedRealtimeNanos() - (System.currentTimeMillis() - epochMillis) * 1_000_000
}
