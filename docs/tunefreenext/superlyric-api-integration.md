# 为 TuneFreeNext 接入 SuperLyricApi，让 SuperLyricPro / SuperLyric / HyperLyric 显示其歌词

你好，TuneFreeNext 作者：

我们在用 TuneFreeNext 和 SuperLyricPro（基于 SuperLyric 的 LSPosed 歌词模块，当前 4.2-pro.1；上游 SuperLyric 4.2），并希望通过 HyperLyric 等客户端在系统层面显示 TuneFreeNext 的歌词。SuperLyric 系列只适配固定的一批音乐应用，TuneFreeNext 不在其中；不过 SuperLyric 提供了官方的 Binder 歌词接口 **SuperLyricApi**，音乐 App 自己接入后就能直接发布歌词，不需要 SuperLyric 再为它写应用适配。想请问 TuneFreeNext 是否考虑接入？

## 现状

- TuneFreeNext 5.0.0-beta.1（`com.sayqz.tunefreenext.app`）是 Flutter 应用；APK 的 AndroidManifest 里没有 `superlyricapi` 元数据，二进制里也没有 SuperLyricApi 调用。因此它目前既不在 SuperLyric 的支持列表里，也无法凭自身提交歌词。
- 当前测试环境中的 SuperLyric 4.2 系统服务是 **API 40**。按 SuperLyricApi 的兼容表，**5.0 客户端连接 4.0 服务端功能完整**（只缺少快照时间字段，`positionAt()` 会自动回退）。
- TuneFreeNext 播放时，系统 MediaSession 的包名就是 `com.sayqz.tunefreenext.app`。只要由它自己调用 API 发布，SuperLyric 就会把它当作当前发布者，并沿用该 MediaSession 的播放状态与进度；不需要给 TuneFreeNext 勾 LSPosed 作用域，也不需要改包名。
- 观察到的 `MediaMetadata.METADATA_KEY_MEDIA_ID` 形如 `wy:<网易云歌曲数字ID>`、`qq:<14位songmid>`、`kw:<酷我rid>`、`qs:<汽水track_id>`（实测到 `wy:1805077132`、`qq:004eVRxZ3U8xC0`、`kw:317511307`、`qs:7284443920741058562`）。开启“蓝牙歌词”时，`METADATA_KEY_TITLE` 会被当前歌词行不断改写。较新的 SuperLyric / SuperLyricPro 源码已针对这种宿主把标题视为不稳定、跳过标题核对（`MediaFacts`），但发布内容仍应使用真实歌名；建议以 `publish()` 的实际返回值为准。

## 接入方式

Gradle（JitPack）：

~~~groovy
// settings.gradle
maven { url 'https://jitpack.io' }

// app/build.gradle
implementation 'com.github.HChenX:SuperLyricApi:5.0'
~~~

AAR 会自动向宿主 Manifest 写入以下元数据，SuperLyric 据此把 TuneFreeNext 识别为官方 API 发布方（无需加入 SuperLyric 系列的 `SupportedApps` 或 LSPosed 作用域）：

~~~xml
<meta-data android:name="superlyricapi" android:value="true" />
<meta-data android:name="superlyricapi_version_name" android:value="5.0" />
<meta-data android:name="superlyricapi_version_code" android:value="50" />
~~~

### Flutter 侧的桥接

TuneFreeNext 的歌词解析在 Dart 层，需要用 MethodChannel（或自写 Android 插件）把**整首歌词解析结果**交给 Android 侧，再由 Kotlin/Java 调用 SuperLyricApi。不必逐行回传当前位置——位置和播放状态由系统 MediaSession 驱动；只有整首歌词变化（加载完成/切歌）时需要重新发布。

### 发布调用

~~~kotlin
// 在后台线程调用；不要在主线程做 Binder 调用
val doc = Lyric(
    id = mediaId,            // 稳定标识，建议直接用现有媒体 ID，如 "wy:1805077132" / "qq:004eVRxZ3U8xC0" / "kw:317511307" / "qs:7284443920741058562"
    title = track.title,     // 真实歌名，不能是当前歌词行
    artist = track.artist,
    album = track.album,
    duration = track.durationMs,
    lines = lines            // List<Line>
)

when (SuperLyric.publisher().publish(doc)) {
    Publisher.PublishResult.OK -> {
        // 服务端已接收
    }
    Publisher.PublishResult.SERVICE_UNAVAILABLE -> {
        // 用户没装/没启用 SuperLyric，忽略即可
    }
    Publisher.PublishResult.REJECTED_TRACK_MISMATCH -> {
        // title 或 duration 与系统 MediaSession 不一致，见下方说明
    }
    Publisher.PublishResult.PAYLOAD_TOO_LARGE -> {
        // 单帧超过 512 KiB，需要检查歌词/翻译/逐字数据大小
    }
    else -> {
        // REJECTED、REJECTED_MALFORMED、REJECTED_NOT_REGISTERED、REJECTED_QUOTA 等
    }
}
~~~

- **发布时机**：一首歌的完整歌词解析完成后调用 `publish()`；切歌后重新调用；同一首歌无需按行重复发布。
- **清除**：播放停止/清空时调用 `clear()`。暂停、拖动进度不需要重新发布；播放状态由现有 MediaSession 提供。
- **线程**：`publish()`、`clear()`、`status()` 等均为 `@WorkerThread`，请放在后台线程。
- **结果**：`publish()` 返回 `Publisher.PublishResult`，可用 `SuperLyric.status()` / `SuperLyric.serverApiVersion()` 自检（4.2 服务端应返回 V4 / 40）。如果用户未安装 SuperLyric，`isAvailable()` 为 false 或返回 `SERVICE_UNAVAILABLE`，按普通失败处理即可，不要影响播放。

### 数据模型与约束（来自 SuperLyricApi 5.0 源码）

- `Lyric(id, title, artist, album, duration, lines)`：
  - `id` 不能为空白；同一个曲目保持稳定，跨曲目不能碰撞。建议直接使用现有 `wy:` / `qq:` / `kw:` / `qs:` 媒体 ID。
  - `title` 不能为空白，必须是真实歌名；不要传被“蓝牙歌词”覆盖的当前歌词行。
  - `artist`、`album` 可为空串；`duration` 为毫秒，0 表示未知，不能为负。
  - `lines` 不能为空，必须按 `start` 升序。
- `Line(text, start, end, words?, translation?, phonetic?)`：
  - `start >= 0`，`end >= start`，单位为毫秒；`words` 非空时必须按 `start` 升序。
  - 翻译放 `translation`，罗马音/注音放 `phonetic`，没有就传 `null`，不要混入主歌词行。
- `Word(text, start, end)`：逐字文本；`start >= 0`，`end >= start`，按时间升序。
- 单帧上限 512 KiB；超长翻译+逐字+多语言内容需要确认不超过上限。
- 服务端会用系统 MediaSession 的当前曲目标题/时长核验发布内容（`PublishGuard`）：
  - 时长两侧都已知时，偏差超过 2 秒会被拒绝（`REJECTED_TRACK_MISMATCH`）；
  - 较新的 SuperLyric 服务端只在系统标题稳定时核对标题；TuneFreeNext 开启“蓝牙歌词”时标题不断变化，服务端会跳过标题校验。发布仍应传真实歌名，关闭蓝牙歌词后即可正常匹配；如果某个旧版服务端仍返回 `REJECTED_TRACK_MISMATCH`，请以实际返回值为准；
  - 因此 `duration` 请使用与当前播放媒体一致的时长，发布前确保 MediaSession 的 metadata/duration 已更新为当前曲目。

## 为什么值得接

- 一次接入后，所有装有 SuperLyric / SuperLyricPro 的用户都能在 HyperLyric、系统状态栏/车机等客户端看到 TuneFreeNext 的完整歌词（行级、逐字、翻译、注音），无需 SuperLyric 系列为 TuneFreeNext 逐个版本做 Hook，也不受 Flutter 内部结构变化影响。
- 不需要改包名、不需要用户额外勾 LSPosed 作用域，也不会影响 TuneFreeNext 现有蓝牙歌词/悬浮歌词功能；两者可以同时使用。

## 验证建议

1. 安装 SuperLyricPro 4.2-pro.1（或 SuperLyric 4.2；LSPosed，系统作用域），再用 HyperLyric 或 SuperLyric 自带客户端订阅；播放一首带逐字/翻译歌词的曲目。
2. 在 TuneFreeNext 中检查 `SuperLyric.status()` 为 V4（API 40）、`publish()` 返回 OK；客户端应收到完整歌词并随播放进度前进。
3. 覆盖：切歌、暂停/继续、拖动进度、播放到结尾/停止、开启与关闭“蓝牙歌词”、仅有行级歌词的曲目、超长歌词、无歌词曲目（不发布或 clear，不要发布空行）。
4. 可查看 LSPosed 中 `SuperLyricPro`（或 `SuperLyric`）的日志确认 `publish rejected` 原因（如 TRACK_MISMATCH / PAYLOAD_TOO_LARGE）。

如果愿意接入，我们可以提供实测反馈和日志；如果暂时没有时间，也可以把这份说明转给负责客户端的同事。感谢！

参考：
- SuperLyricApi：https://github.com/HChenX/SuperLyricApi
- SuperLyricPro：https://github.com/misuxu/SuperLyricPro
- 上游 SuperLyric：https://github.com/HChenX/SuperLyric
