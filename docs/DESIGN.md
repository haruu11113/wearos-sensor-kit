# 設計ドキュメント

ライブラリのアーキテクチャと、なぜそういう構造にしたかをまとめます。
**コード例・使い方は [USAGE.md](USAGE.md) 参照。**

---

## 設計原則

**「センシング・保存・同期・送信を責務ごとに分け、組み合わせ自由にする」**

- 上位レイヤーは下位の実装クラスを直接 import しない
- 差し替えはすべてインターフェース経由
- モジュールは「変わる理由」と「依存する OS・ライブラリ」が違うところで分ける。いつも一緒に変わるものは分けない
- OS に依存しない部分は Kotlin Multiplatform の共通コード（`commonMain`）に置き、iOS からも使えるようにする

---

## モジュール依存関係

```
sensor-core          ───▶ (なし)                 共通: 型・取得のインターフェース・配る・JSON
sensor-android       ───▶ sensor-core            Android の SensorManager
sensor-wear-health   ───▶ sensor-core            Wear OS の Health Services
store                ───▶ (なし)                 共通: 溜める（中身は文字列）
sync                 ───▶ store                  共通: 溜めた分を送って消す
transport-net        ───▶ sync                   Android: UDP / HTTP / Firestore
pipeline             ───▶ 上の全部（sensor-wear-health 以外）   1.x 互換と組み立ての手助け
app                  ───▶ pipeline               動作確認用のサンプル
```

`pipeline` モジュールが他を `api` で再エクスポートしているため、
利用側は `pipeline` への依存だけで 1.x と同じ機能が使えます。

---

## モジュール詳細

### sensor-core — 型と配り方（共通）

**責務**: センサー値の型を決め、Collector から届いた値を Consumer に配る。取り方・保存・送信は知らない。

| クラス | 役割 |
|--------|------|
| `SensorData` | データクラス `(type, values, timestampNs)` |
| `SensorCollector` | 取得の共通インターフェース `start(listener)` / `stop()` |
| `SensorCollectorListener` | コールバックインターフェース |
| `SensorConsumer` | データ消費の統一インターフェース `onData(SensorData)` |
| `SensorPipeline` | Collector から Consumer へ配る。start/stop でフロー全体を制御 |
| `SensorDataSerializer` / `JsonSerializer` | `SensorData → String` 変換（標準ライブラリだけで書いている） |
| `SensorTime`（Android のみ） | `timestampNs`（起動からの経過ナノ秒）と実際の時刻の変換 |

```kotlin
data class SensorData(
    val type: String,        // "accelerometer" 等
    val values: FloatArray,
    val timestampNs: Long    // 端末の起動からの経過ナノ秒（SensorEvent.timestamp と同じ基準）
)
```

---

### sensor-android — Android のセンサー

**責務**: Android の `SensorManager` から値を取る。ウォッチでもスマホでも同じ API なので 1 つで両方に使える。

| クラス | 役割 |
|--------|------|
| `BaseSensorCollector` | `SensorCollector` の抽象基底。SensorManager 登録/解除 |
| `*Collector`（15種類） | 各センサーの実装 |

サブクラスは `sensorType`・`samplingRate`・`formatData()` の 3 つを実装するだけ。

---

### sensor-wear-health — Wear OS の Health Services

**責務**: Health Services が判定した利用者の状態（眠っている、運動中など）を取る。Wear OS だけの API なので分けている。

| クラス | 役割 |
|--------|------|
| `UserActivityStateCollector` | 状態が変わるたびに `type = "user_activity_state"` の値を 1 件渡す |
| `UserActivityStates` | 状態の番号（0=不明 / 1=運動中 / 2=ふだんの活動 / 3=眠っている） |

---

### store — ローカル保存

**責務**: シリアライズ済み文字列をローカルに保存する。何のデータか、送信方法は知らない。

| クラス | 役割 |
|--------|------|
| `SensorDataStore`（共通） | `save(String): Long` / `readAll(): List<Pair<Long, String>>` / `delete(ids)` |
| `LocalFileStore`（Android） | JSONL を追記。シンプルだが行番号 ID なので並行書き込みに弱い |
| `SQLiteStore`（Android） | デフォルト実装。AUTOINCREMENT で安全な部分削除が可能 |

**`save()` が ID を返すのは store-and-forward の安全な削除のため。**
`readAll()` の途中で新データが書き込まれても、ID 指定の `delete()` なら未送信データを誤って消さない。

---

### sync — 溜めた分を送る

**責務**: 溜めたデータを送り、送れた分だけ消す（store-and-forward）。

| クラス | 役割 |
|--------|------|
| `DataSender`（共通） | `send(payload: String)` + ライフサイクル用 `onStop()`。失敗したら例外を投げる |
| `SyncJob`（共通） | Store 蓄積データを Sender へ一括転送。失敗したら消さずに次回リトライ |

---

### transport-net — ネットワークで送る

**責務**: 文字列ペイロードをネットワークで外へ送る。

| クラス | 役割 |
|--------|------|
| `UdpSender` | UDP 送信（DatagramSocket） |
| `HttpSender` | HTTP POST 送信 |
| `FirestoreSender` | Cloud Firestore バッチ書き込み |

`DataSender` を実装するだけで MQTT・WebSocket・BLE など任意のプロトコルに対応できます。

---

### pipeline — 1.x 互換と組み立ての手助け

**責務**: 上のモジュールをまとめて取り込み、よく使う組み合わせを組み立てる。

| クラス | 役割 |
|--------|------|
| `StoreConsumer` | Consumer → SensorDataStore へ非同期保存 |
| `SenderConsumer` | Consumer → DataSender へ非同期送信 |
| `SensorPipelineFactory` | 上記を組み立てるファクトリ |

---

## 重要な設計判断

### 1. なぜ `SensorConsumer` を統一インターフェースにしたか

最初は Pipeline が `store` と `sender` を直接保持する設計だった。
しかし「リアルタイム ML 推論」「複数の送信先」など、利用ケースが Sender/Store の二分法に収まらないと気づき、
**「Pipeline は SensorData を Consumer に配るだけ」** に責務を絞った。

Pipeline は Store/Sender を知らない。
StoreConsumer / SenderConsumer はそれぞれ独立したただの Consumer 実装になっている。

```
Pipeline
   ↓ onData(SensorData)
[Consumer A] [Consumer B] [Consumer C]
   ↓             ↓            ↓
  Store        Sender        ML
```

利用者が独自の `SensorConsumer` を追加するのも自由（例: スライディングウィンドウで推論）。

### 2. なぜ `SyncJob` を分離したか

Pipeline はリアルタイム収集の責務。Store からデータを読み出して送る作業（Store-and-Forward）は別フローなので、
**Pipeline からも Sender からも独立**した `SyncJob` クラスにした。

ネット接続時・WorkManager・手動など任意のタイミングで `execute()` を呼ぶ。失敗時は `delete()` せずに次回リトライ。

### 3. なぜ `SensorDataStore.save()` は ID を返すか

```
store.readAll() で ids=[1,2,3] を取得
    ↓ 送信中... この間に新データ ids=[4,5] が書き込まれる
store.delete([1,2,3])  ← 送信成功した分だけ削除
```

`clear()` で全件削除すると、送信中に来た新データも消してしまう。
ID 指定の `delete()` ならこの競合を回避できる。

### 4. なぜ `SensorPipelineFactory` を用意したか

`store` を `StoreConsumer` と `SyncJob` の両方で共有する必要があるため。
利用側で手動で組み立てると、複数箇所で同じ store インスタンスを渡し忘れるバグを起こしやすい。
ファクトリが共有 store を保持することで、組み立てミスを防ぐ。

### 5. `Service` をライブラリに含めない理由

Service は UI レイヤーの責務であり、ライブラリのスコープ外。
利用側アプリで薄いラッパー Service を書いて Pipeline を内部で使う前提にしている。

### 6. `BaseSensorCollector` のリスナーは `start()` で渡す

コンストラクタではなく `start(listener)` で渡す設計。
Pipeline が listener を組み立ててから渡せるため、Collector 単体の再利用性が高まる。

### 7. `SensorPipeline.stop()` の順序

```kotlin
fun stop() {
    collectors.forEach { it.stop() }                  // ① 新規イベント停止
    consumers.filterIsInstance<SenderConsumer>()
        .forEach { it.onStop() }                       // ② キュー drain → flush
}
```

`SenderConsumer.onStop()` は内部の executor を shutdown → awaitTermination してから
`sender.onStop()` を呼ぶ。これにより
「フラッシュ後にキュー済み send() が走ってバッファが復活」する race condition を防ぐ。

### 8. なぜ 2.0 でモジュールを分け直したか

1.x の `sensing` / `storage` / `network` / `pipeline` は、「OS に依存しない部分」と「Android に依存する部分」が同じモジュールに入っていた。
iOS からも共通部分を使うため、また Wear OS だけの Health Services を足すために、責務（変わる理由）と依存する OS・ライブラリで分け直した。

- `storage` は `sensing` の型に依存していたが、中身は文字列しか扱っていないので依存を外し、`store` にした。センサー以外のデータ（アプリのイベントなど）も同じ仕組みで溜めて送れる。
- `SyncJob` は保存と送信をつなぐ別の責務なので、`pipeline` から `sync` に移した。
- `SensorPipeline` は `BaseSensorCollector`（Android の抽象クラス）ではなく `SensorCollector`（共通のインターフェース）を受け取る。Health Services や iOS の Collector も同じ Pipeline に流せる。
- パッケージ名とクラス名は 1.x と同じにして、`pipeline` だけに依存しているアプリはソースを変えずに上げられるようにした。

### 9. 言語の版を Kotlin 2.1 に合わせている理由

コンパイラは KMP と iOS 向けのビルドのために新しいもの（2.4）を使うが、出力するライブラリの言語の版と標準ライブラリの版は 2.1 に合わせている（ルートの `build.gradle.kts`）。
利用側のアプリ（`PomoTimerForWearOS` など）が Kotlin 2.1 のままでも読めるようにするため。新しい言語機能が必要になったら、利用側のアプリと一緒に上げる。

### 10. 利用者の状態の番号を自前で決めている理由

`UserActivityStates` の番号は Health Services の内部の番号を使わず、このライブラリで固定している。
保存したデータや送ったデータの意味が、Health Services の版で変わらないようにするため。
