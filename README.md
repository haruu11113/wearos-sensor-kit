# wearos-sensor-kit

[![JitPack](https://jitpack.io/v/haruu11113/wearos-sensor-kit.svg)](https://jitpack.io/#haruu11113/wearos-sensor-kit)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

Wear OS デバイス向けセンサーデータ収集ライブラリ。15 種類のセンサーと、Health Services の睡眠などの状態から値を取得し、
JSON 形式でローカル保存・UDP / HTTP / Firestore 送信ができます。
センシング・保存・同期・送信が責務ごとのモジュールに分かれており、組み合わせ自由です。

2.0.0 から Kotlin Multiplatform に対応しました。OS に依存しない部分（データの型、配り方、保存と同期のインターフェース）は
iOS からも使えます（iOS のセンサー取得はまだありません）。

---

## 対応範囲

| プラットフォーム | 対応 |
|----------------|------|
| Wear OS 3.x 以降（API 30+） | ✅ 主対象（動作確認: Pixel Watch 2） |
| Wear OS 4 (API 34+) | ✅ `health.READ_HEART_RATE` 対応済み |
| Android スマートフォン | ⚠️ 心拍・SpO2・皮膚温度等のセンサーは動作不可（ハードウェア非搭載） |
| iOS | ⚠️ `sensor-core` / `store` / `sync` の共通部分だけ。センサー取得はまだない |

| センサー | Pixel Watch 2 | 他 Wear OS |
|---------|---------------|-----------|
| 加速度・ジャイロ・地磁気・回転ベクトル | ✅ | ✅ |
| 重力・線形加速度・歩数・歩行検出・気圧・照度 | ✅ | ✅ |
| 心拍数・心拍ビート | ✅ | ✅（要 `BODY_SENSORS`） |
| SpO2（血中酸素飽和度） | ✅ | デバイス次第 |
| 皮膚温度 | ✅ | Pixel Watch 2 固有想定 |
| 装着検出（off-body） | ✅ | ✅ |

センサーが存在しないデバイスでは黙ってスキップされるので、安全に部分利用できます。

---

## インストール

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

// app/build.gradle.kts
dependencies {
    implementation("com.github.haruu11113.wearos-sensor-kit:pipeline:2.0.0")
}
```

`pipeline` への依存だけで、`sensor-core` / `sensor-android` / `store` / `sync` / `transport-net` も自動で取得されます（1.x と同じ使い方）。
必要なモジュールだけを個別に指定することもできます。睡眠などの状態を取る `sensor-wear-health` は `pipeline` に含まれないので、使うときは別に追加します。

利用側のアプリの Kotlin は 2.1 以上が必要です。

詳細は [docs/USAGE.md](docs/USAGE.md) 参照。

---

## 最小コード例

```kotlin
class MySensingService : Service() {
    private lateinit var pipeline: SensorPipeline

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val factory = SensorPipelineFactory(this)
        pipeline = factory.buildPipeline(
            collectors = listOf(AccelerometerCollector(this), HeartRateCollector(this)),
            consumers  = listOf(factory.senderConsumer(UdpSender("192.168.1.100", 6666)))
        )
        pipeline.start()
        return START_STICKY
    }

    override fun onDestroy() {
        pipeline.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null
}
```

`AndroidManifest.xml` に必要なパーミッション:

```xml
<uses-permission android:name="android.permission.BODY_SENSORS" />
<uses-permission android:name="android.permission.health.READ_HEART_RATE" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
```

Store-and-Forward・Firestore・独自 Consumer など → [docs/USAGE.md](docs/USAGE.md)

---

## モジュール構成

責務（変わる理由）と、依存する OS・ライブラリが違うものを、別のモジュールにしています。

| モジュール | 責務 | 動く OS |
|---|---|---|
| `sensor-core` | センサー値の型、取得のインターフェース（`SensorCollector`）、受け取り口（`SensorConsumer`）、配る（`SensorPipeline`）、JSON への変換 | Android / iOS |
| `sensor-android` | Android の `SensorManager` から取る（15 種類の Collector） | Android（ウォッチとスマホ） |
| `sensor-wear-health` | Wear OS の Health Services から、睡眠などの利用者の状態を取る | Wear OS |
| `store` | 送る前のデータを溜める（ID 付きで保存し、ID を指定して消す。SQLite / JSONL） | Android / iOS（インターフェースのみ） |
| `sync` | 溜めた分を送り、送れた分だけ消す（`SyncJob`、`DataSender`） | Android / iOS |
| `transport-net` | ネットワークで送る（UDP / HTTP / Firestore） | Android |
| `pipeline` | 1.x との互換用。上のモジュール（`sensor-wear-health` 以外）をまとめて取り込み、組み立ての手助け（`SensorPipelineFactory` など）を持つ | Android |

設計判断の詳細 → [docs/DESIGN.md](docs/DESIGN.md)

---

## 1.x からの移行

- 依存を `pipeline:2.0.0` に変えるだけで、パッケージ名とクラス名は 1.x と同じまま使えます。
- 利用側のアプリの Kotlin を 2.1 以上にしてください。
- `sensing` / `storage` / `network` のモジュールは、`sensor-core` + `sensor-android` / `store` / `sync` + `transport-net` に分かれました。これらを個別に指定していた場合は書き換えてください。
- `SensorPipeline` と `SensorPipelineFactory.buildPipeline()` は、`BaseSensorCollector` の代わりに `SensorCollector`（インターフェース）のリストを受け取ります。今までの Collector はそのまま渡せます。
- `SyncJob` は送信の失敗を Android の `Log` に書かなくなりました。必要なら `onError` を渡してください（`SensorPipelineFactory.buildSyncJob()` は今までどおり `Log` に書きます）。
- JSON の数値の書き方は 1.x（`org.json`）と同じです。`NaN` と無限大は `null` になります。

---

## ドキュメント

- [使い方ガイド](docs/USAGE.md) — インストール・コード例・パーミッション
- [設計ドキュメント](docs/DESIGN.md) — アーキテクチャ・設計判断
- [ライセンス](LICENSE) — MIT License

---

## ライセンス

MIT License. 詳細は [LICENSE](LICENSE) を参照。
