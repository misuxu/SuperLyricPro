# TuneFreeNext 适配说明

TuneFreeNext（<code>com.sayqz.tunefreenext.app</code>，实测版本 5.0.0-beta.1）是 Flutter 应用，歌词在 Dart 侧；SuperLyricPro 通过读取系统 MediaSession 的媒体 ID，再直查对应在线曲库来获取歌词。

## 1. 四个音源

TuneFreeNext 的音源选择器用颜色表示四个在线曲库（实测映射）：

| 界面 | 音源 | mediaId | 取词接口 | 解析 / 能力 |
| :--- | :--- | :--- | :--- | :--- |
| 红源 | 网易云音乐 | <code>wy:&lt;数字歌曲ID&gt;</code> | <code>interface3.music.163.com/api/song/lyric/v1</code>（+ legacy）；<code>music.163.com/api/song/detail/</code> 取真实歌名/歌手/专辑 | LRC / YRC；修复 JSON 信用行 + 乱序 LRC |
| 绿源 | QQ 音乐 | <code>qq:&lt;14位songmid&gt;</code> | <code>c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg</code>；<code>c.y.qq.com/v8/fcg-bin/fcg_play_single_song.fcg</code> 取真实歌名/歌手/专辑 | QRC 逐字 |
| 橙源 | 酷我音乐 | <code>kw:&lt;rid&gt;</code> | <code>mlyric.kuwo.cn/mobi.s?f=web&amp;type=lyric&amp;lrcx=1&amp;rid=&lt;rid&gt;&amp;encode=utf8</code>（优先）；<code>m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=&lt;rid&gt;&amp;httpsStatus=1</code>（回落） | LRCX 逐字（zlib + Base64 + XOR），旧接口行级 LRC |
| 黑源 | 汽水音乐 | <code>qs:&lt;19位track_id&gt;</code> | <code>api.qishui.com/luna/h5/seo_track?track_id=&lt;id&gt;&amp;device_platform=web</code> | KRC 逐字（复用现有 KRC 解析器） |

实测媒体 ID 样例：<code>wy:1416555838</code>、<code>wy:1805077132</code>、<code>qq:0037sebg23jTFg</code>、<code>qq:004eVRxZ3U8xC0</code>、<code>kw:54737</code>、<code>kw:317511307</code>、<code>qs:6804667589449484289</code>、<code>qs:7284443920741058562</code>。

### 为什么只认 mediaId

TuneFreeNext 开启“蓝牙歌词”时会把当前歌词行写进 <code>MediaMetadata.TITLE</code>，歌手写成“歌名 · 歌手”。因此本适配不使用标题/歌手做检索，只解析 <code>MEDIA_ID</code> 的前缀与 ID。

- 发布前不把宿主当前歌词行当作标题/歌手：网易云、QQ 用歌曲详情接口的真实歌名、歌手、专辑覆盖；详情接口不可用时不会回退到宿主标题，仅用稳定 ID 作为非空标题兜底。酷我、汽水使用各自接口返回的真实字段。
- 发布器会丢弃标题为空的整份歌词；任何回退路径都必须保留非空标题，4.2-pro.2 清空标题导致全部歌词被丢弃的问题由此修复。
- 未知前缀返回 <code>Unsupported</code>，不下发纯音乐占位。
- 接口失败/空载荷按可重试失败处理；只有平台明确表示无歌词才使用 <code>NoLyrics</code>（当前四个接口没有稳定的无歌词标记，因此不会误发占位）。
- 稳定性：同一曲目稳定 ID 为 <code>tunefree:&lt;mediaId&gt;</code>，切歌、标题变化、暂停恢复不会重取或串歌。

## 2. 实现位置

- Provider 壳：<code>app/src/main/java/com/hchen/superlyric/provider/tunefreenext/TuneFreeNextProvider.java</code>
- 身份解析：<code>hooks-id/src/main/java/com/hchen/superlyric/provider/tunefreenext/TuneFreeNextIdentitySource.kt</code>
- 组合取词源：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/tunefreenext/TuneFreeNextLyricSource.kt</code>
- 酷我：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/kuwo/KuwoApiSource.kt</code>、<code>KuwoWordLyricCodec.kt</code>、<code>KuwoLyricPayload.kt</code>
- 汽水：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/qishui/QishuiApiSource.kt</code>、<code>QishuiLyricPayload.kt</code>
- 网易云新格式修复：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/netease/NeteaseLyricText.kt</code>、<code>NeteaseApiSource.kt</code>
- QQ：<code>lyric-network/src/main/java/com/hchen/superlyric/provider/qq/QQNetwork.kt</code>
- 在线解析统一回退：<code>lyric-network/src/main/java/com/hchen/superlyric/network/LyricDocumentParser.kt</code>
- 曲库标识：<code>lyric-kernel/.../catalog/CatalogIds.kt</code> 新增 <code>LyricCatalog.KUWO</code>、<code>LyricCatalog.QISHUI</code>，以及 <code>kuwoRid</code>、<code>qishuiTrackId</code>
- 缓存：<code>shared/.../utils/LyricCacheStore.java</code> 新增 <code>Kuwo</code>、<code>Qishui</code> provider；沿用原有 TTL/损坏回落逻辑
- 注册：<code>scope.list</code>、<code>SupportApps</code>、<code>SupportedApps</code>、中英文字符串、README 支持表
- 测试：<code>hooks-id/.../IdentitySourcesTest.kt</code>、<code>lyric-kernel/.../CatalogIdsTest.kt</code>、<code>lyric-network/.../tunefreenext/TuneFreeNextLyricSourceTest.kt</code>、<code>kuwo/KuwoWordLyricCodecTest.kt</code>、<code>kuwo/KuwoLyricPayloadTest.kt</code>、<code>kuwo/KuwoLyricPayloadPropertyTest.kt</code>、<code>qishui/QishuiLyricPayloadTest.kt</code>、<code>qishui/QishuiLyricSourcePropertyTest.kt</code>、<code>netease/NeteaseLyricTextTest.kt</code>、<code>netease/NeteaseApiSourceParsingTest.kt</code>、<code>network/OnlineLyricFallbackPropertyTest.kt</code>

## 3. 各接口要点

### 网易云（wy）

接口返回的正文在标准 LRC 前可能带 JSON 信用行（如 <code>{"t":0,"c":[{"tx":"作词: "},...]}</code>），并夹带片尾 OP/版权行导致时间乱序；通用解析器要求有序 LRC，原先会失败。现在 <code>NeteaseLyricText</code> 将 JSON 行转成带时间戳的 LRC 行、按时间排序后再交给解析器；翻译/注音通道同样处理。歌词解析完成后用歌曲详情接口覆盖歌名/歌手/专辑，避免宿主标题污染。

### QQ（qq）

沿用既有的 <code>QQApiSource</code>，返回 QRC 逐字；解析完成后用歌曲详情接口覆盖歌名/歌手/专辑。

### 酷我（kw）

- 优先请求 <code>https://mlyric.kuwo.cn/mobi.s?f=web&amp;type=lyric&amp;lrcx=1&amp;rid=&lt;rid&gt;&amp;encode=utf8</code>，使用浏览器式 UA 与 <code>Referer: https://www.kuwo.cn/</code>。
- 响应头含 <code>TP=content</code> 与 <code>lrcx=1</code>，正文是 zlib 流；解压后 ASCII Base64 解码，再逐字节 XOR 密钥 <code>yeelion</code> 得到 UTF-8 的 LRCX 逐字歌词（带 <code>[ti:]</code>、<code>[ar:]</code>、<code>[al:]</code> 真实元数据）。<code>lrcx=0</code> 时解压后直接是普通 LRC。
- 新通道不可用或解码/解析失败时回落到旧接口 <code>https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=&lt;rid&gt;&amp;httpsStatus=1</code>（行级 LRC，需 HTTPS 与 <code>httpsStatus=1</code>）。旧接口在 2026-12-27 实测会返回 <code>status=301</code>，因此不能作为唯一通道。
- <code>data.lrclist[]</code> 的 <code>time</code> 是秒字符串（可带两位小数），<code>lineLyric</code> 是行文本；过滤无效条目、清洗内嵌时间标签与换行后转为 LRC，按时间排序交给通用解析管线。
- <code>data.songinfo</code> 提供真实 <code>songName</code> / <code>artist</code> / <code>album</code> / <code>duration</code>（秒），用于覆盖被歌词行污染的标题。

### 汽水（qs）

- 接口：<code>https://api.qishui.com/luna/h5/seo_track?track_id=&lt;id&gt;&amp;device_platform=web</code>；需桌面浏览器 UA 与 <code>Referer: https://music.douyin.com/</code>。
- 裸请求会返回 <code>status_code=1000062</code>（应用版本有风险）；加 <code>device_platform=web</code> 后正常返回。
- <code>lyric.content</code> 是 KRC 形态逐字歌词（<code>[行起点,行时长]&lt;字偏移,字时长,0&gt;文本</code>），复用现有 KRC 解析器即可得到行级 + 字级时间。
- <code>seo_track.track</code> 提供真实 <code>name</code> / <code>artists[]</code> / <code>duration</code>（毫秒），用于覆盖标题与时长。
- 当前 H5 接口未发现翻译/罗马音通道，因此只发布主歌词与逐字。

## 4. 验证摘要

- 单元测试覆盖：四个 catalog 分发、取消逻辑、酷我 LRCX 编解码/旧接口载荷清洗与排序、汽水 KRC 逐字解析与状态码分类、新曲库 ID 规则、在线解析回退属性测试。
- 真机 4.2-pro.3（Android 17 / HyperOS 4.0.5，TuneFreeNext 5.0.0-beta.1，HyperLyric 8.1）：
  - 网易云 <code>wy:1416555838</code>：20 行，wordTimed=true，translation=true，ACTIVE 并发布。
  - QQ <code>qq:0037sebg23jTFg</code> 58 行、<code>qq:0013lagX15bEtg</code> 50 行、<code>qq:002Il7Ya1tZ6UZ</code> 47 行（含翻译），全部 QRC 逐字 ACTIVE 并发布。
  - 酷我 <code>kw:54737</code>：新 LRCX 通道 31 行逐字，ACTIVE 并发布；<code>kw:6686351</code>：49 行逐字（含翻译），ACTIVE 并发布。
  - 汽水 <code>qs:7418076054097119249</code> 35 行、<code>qs:6804667589449484289</code> 39 行、<code>qs:6917793199789213697</code> 57 行，全部 KRC 逐字 ACTIVE 并发布。
  - 状态栏 HyperLyric 随播放显示当前歌词行。
- 详细记录见 [verification.md](verification.md)，构建与测试见 [build-log.md](build-log.md)。

## 5. 已知限制

- 酷我优先使用 LRCX 逐字通道，旧接口仅作回落；QQ、汽水为逐字；网易云当前实测为行级（接口可带 YRC，取决于曲目）。
- 汽水只发布主歌词（无翻译/罗马音）。
- 酷我/汽水使用免登录的第三方接口或 H5 接口，可能随服务端变更失效；失败时按可重试失败处理，不误发纯音乐占位；日志标签为 <code>KuwoApi</code> / <code>QishuiApi</code>。
- 网易云/QQ 的歌曲详情接口不可用时，发布标题以稳定 ID 兜底，不会回退到宿主歌词行。
- 只覆盖 TuneFreeNext 的四个在线音源；本地音乐/下载文件不在本次范围。
- 与旧包名 <code>com.hchen.superlyric</code> 的模块同时启用会重复发布，只保留一个。
- 重启后 HyperLyric 若比 SuperLyric 服务先启动，可能先报“服务暂不可用”；重开 HyperLyric 或点“重启系统界面”即可重连。
- TuneFreeNext 开启“蓝牙歌词”时界面标题仍可能显示当前歌词行，这是宿主行为；歌词发布不受影响。
