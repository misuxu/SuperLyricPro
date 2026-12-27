# TuneFreeNext 适配说明

TuneFreeNext（<code>com.sayqz.tunefreenext.app</code>，实测版本 5.0.0-beta.1）是 Flutter 应用，歌词在 Dart 侧；SuperLyricPro 通过读取系统 MediaSession 的媒体 ID，再直查对应在线曲库来获取歌词。

## 1. 四个音源

TuneFreeNext 的音源选择器用颜色表示四个在线曲库（实测映射）：

| 界面 | 音源 | mediaId | 取词接口 | 解析 / 能力 |
| :--- | :--- | :--- | :--- | :--- |
| 红源 | 网易云音乐 | <code>wy:&lt;数字歌曲ID&gt;</code> | <code>interface3.music.163.com/api/song/lyric/v1</code>（+ legacy） | LRC / YRC；修复 JSON 信用行 + 乱序 LRC |
| 绿源 | QQ 音乐 | <code>qq:&lt;14位songmid&gt;</code> | <code>c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg</code> | QRC 逐字 |
| 橙源 | 酷我音乐 | <code>kw:&lt;rid&gt;</code> | <code>m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=&lt;rid&gt;&amp;httpsStatus=1</code> | JSON 行级 LRC（无逐字） |
| 黑源 | 汽水音乐 | <code>qs:&lt;19位track_id&gt;</code> | <code>api.qishui.com/luna/h5/seo_track?track_id=&lt;id&gt;&amp;device_platform=web</code> | KRC 逐字（复用现有 KRC 解析器） |

实测媒体 ID 样例：<code>wy:1805077132</code>、<code>qq:004eVRxZ3U8xC0</code>、<code>kw:317511307</code>、<code>qs:7284443920741058562</code>。

### 为什么只认 mediaId

TuneFreeNext 开启“蓝牙歌词”时会把当前歌词行写进 <code>MediaMetadata.TITLE</code>，歌手写成“歌名 · 歌手”。因此本适配不使用标题/歌手做检索，只解析 <code>MEDIA_ID</code> 的前缀与 ID；取词返回后再用接口提供的真实歌名、歌手、时长构造歌词文档，避免界面显示被污染的标题。

- 未知前缀返回 <code>Unsupported</code>，不下发纯音乐占位。
- 接口失败/空载荷按可重试失败处理；只有平台明确表示无歌词才使用 <code>NoLyrics</code>（当前四个接口没有稳定的无歌词标记，因此不会误发占位）。
- 稳定性：同一曲目稳定 ID 为 <code>tunefree:&lt;mediaId&gt;</code>，切歌、标题变化、暂停恢复不会重取或串歌。

## 2. 实现位置

- Provider 壳：<code>app/src/main/java/com/hchen/superlyric/provider/tunefreenext/TuneFreeNextProvider.java</code>
- 身份解析：<code>hooks-id/src/main/java/com/hchen/superlyric/provider/tunefreenext/TuneFreeNextIdentitySource.kt</code>
- 组合取词源：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/tunefreenext/TuneFreeNextLyricSource.kt</code>
- 酷我：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/kuwo/KuwoApiSource.kt</code>、<code>KuwoLyricPayload.kt</code>
- 汽水：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/qishui/QishuiApiSource.kt</code>、<code>QishuiLyricPayload.kt</code>
- 网易云新格式修复：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/netease/NeteaseLyricText.kt</code>（由 <code>NeteaseApiSource</code> 调用）
- 曲库标识：<code>lyric-kernel/.../catalog/CatalogIds.kt</code> 新增 <code>LyricCatalog.KUWO</code>、<code>LyricCatalog.QISHUI</code>，以及 <code>kuwoRid</code>、<code>qishuiTrackId</code>
- 缓存：<code>shared/.../utils/LyricCacheStore.java</code> 新增 <code>Kuwo</code>、<code>Qishui</code> provider；沿用原有 TTL/损坏回落逻辑
- 注册：<code>scope.list</code>、<code>SupportApps</code>、<code>SupportedApps</code>、中英文字符串、README 支持表
- 测试：<code>hooks-id/.../IdentitySourcesTest.kt</code>、<code>lyric-kernel/.../CatalogIdsTest.kt</code>、<code>lyric-network/.../tunefreenext/TuneFreeNextLyricSourceTest.kt</code>、<code>kuwo/KuwoLyricPayloadTest.kt</code>、<code>qishui/QishuiLyricPayloadTest.kt</code>、<code>netease/NeteaseLyricTextTest.kt</code>

## 3. 各接口要点

### 网易云（wy）

接口返回的正文在标准 LRC 前可能带 JSON 信用行（如 <code>{"t":0,"c":[{"tx":"作词: "},...]}</code>），并夹带片尾 OP/版权行导致时间乱序；通用解析器要求有序 LRC，原先会失败。现在 <code>NeteaseLyricText</code> 将 JSON 行转成带时间戳的 LRC 行、按时间排序后再交给解析器；翻译/注音通道同样处理。

### QQ（qq）

沿用既有的 <code>QQApiSource</code>，返回 QRC 逐字，实测 62 / 39 行均可解析并发布；无需改动取词逻辑。

### 酷我（kw）

- 接口：<code>https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=&lt;rid&gt;&amp;httpsStatus=1</code>
- 需要 HTTPS 与 <code>httpsStatus=1</code>；用浏览器式 UA 与 <code>Referer: https://www.kuwo.cn/</code>。
- <code>data.lrclist[]</code> 的 <code>time</code> 是秒字符串（可带两位小数），<code>lineLyric</code> 是行文本；转为 LRC 后按时间排序交给通用解析管线。
- <code>data.songinfo</code> 提供真实 <code>songName</code> / <code>artist</code> / <code>album</code> / <code>duration</code>（秒），用于覆盖被歌词行污染的标题。
- 只有行级歌词，没有逐字数据。

### 汽水（qs）

- 接口：<code>https://api.qishui.com/luna/h5/seo_track?track_id=&lt;id&gt;&amp;device_platform=web</code>；需桌面浏览器 UA 与 <code>Referer: https://music.douyin.com/</code>。
- 裸请求会返回 <code>status_code=1000062</code>（应用版本有风险）；加 <code>device_platform=web</code> 后正常返回。
- <code>lyric.content</code> 是 KRC 形态逐字歌词（<code>[行起点,行时长]&lt;字偏移,字时长,0&gt;文本</code>），复用现有 KRC 解析器即可得到行级 + 字级时间。
- <code>seo_track.track</code> 提供真实 <code>name</code> / <code>artists[]</code> / <code>duration</code>（毫秒），用于覆盖标题与时长。
- 当前 H5 接口未发现翻译/罗马音通道，因此只发布主歌词与逐字。

## 4. 验证摘要

- 单元测试覆盖：四个 catalog 分发、取消逻辑、酷我 JSON 转 LRC 与排序、汽水 KRC 逐字解析、错误响应拒绝、新曲库 ID 规则。
- 真实接口：酷我 rid 317511307 返回 74 行；汽水 track 7284443920741058562 返回 24 行 KRC 逐字。
- 真机：网易云 / QQ 已在旧包名 debug 构建上通过 SuperLyric → HyperLyric 链路验证；酷我 / 汽水尚未在真机模块链路验证；Pro 包尚未安装。
- 详细记录见 [verification.md](verification.md)，构建与测试见 [build-log.md](build-log.md)。

## 5. 已知限制

- 酷我仅行级；QQ、汽水为逐字；网易云当前实测为行级（接口可带 YRC，取决于曲目）。
- 汽水只发布主歌词（无翻译/罗马音）。
- 酷我/汽水使用免登录的第三方接口或 H5 接口，可能随服务端变更失效；失败时按可重试失败处理，不误发纯音乐占位；日志标签为 <code>KuwoApi</code> / <code>QishuiApi</code>。
- 只覆盖 TuneFreeNext 的四个在线音源；本地音乐/下载文件不在本次范围。
- 与旧包名 <code>com.hchen.superlyric</code> 的模块同时启用会重复发布，只保留一个。
- 重启后 HyperLyric 若比 SuperLyric 服务先启动，可能先报“服务暂不可用”；重开 HyperLyric 或点“重启系统界面”即可重连。
- TuneFreeNext 开启“蓝牙歌词”时界面标题仍可能显示当前歌词行，这是宿主行为；歌词发布不受影响。

## 6. 让 TuneFreeNext 原生接入（可选）

如果 TuneFreeNext 愿意直接接入 SuperLyricApi，可不再依赖本适配；接入说明见 [superlyric-api-integration.md](superlyric-api-integration.md)。
