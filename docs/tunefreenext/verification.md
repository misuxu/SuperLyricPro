# TuneFreeNext 适配验证记录

## 4.2-pro.3

- 2026-12-27：全量 564 个单元测试、release 构建、lint 与 APK v3 签名校验通过；APK 已复制到手机 <code>Download/DSH-Go/SuperLyricPro/release/</code>，并通过 adb 安装成功（versionName <code>4.2-pro.3</code> / versionCode <code>2026122703</code>）。
- 真机（Android 17 / HyperOS 4.0.5，TuneFreeNext 5.0.0-beta.1，HyperLyric 8.1）四音源取词结果：
  - 网易云 <code>wy:1416555838</code>：<code>Fetched lyric for id=1416555838, lines=20, wordTimed=true, translation=true</code> → <code>State -&gt; ACTIVE</code> → <code>Publishing full lyric: lyricId=tunefree:wy:1416555838, lines=20, span=[8950ms..78790ms], hasWords=true, hasTranslation=true</code>。
  - QQ <code>qq:0037sebg23jTFg</code>：<code>Fetched QRC: lines=58</code> → ACTIVE → 发布 58 行，<code>span=[0ms..246754ms]</code>，hasWords=true；<code>qq:0013lagX15bEtg</code> 50 行，<code>span=[0ms..210038ms]</code>；<code>qq:002Il7Ya1tZ6UZ</code> 47 行，hasTranslation=true，<code>span=[0ms..280964ms]</code>。
  - 酷我 <code>kw:54737</code>：<code>Fetched word lyric for rid=54737, lines=31, wordTimed=true</code> → ACTIVE → 发布 31 行，<code>span=[0ms..245553ms]</code>，hasWords=true；<code>kw:6686351</code> 49 行，wordTimed=true，hasTranslation=true。
  - 汽水 <code>qs:7418076054097119249</code> 35 行、<code>qs:6804667589449484289</code> 39 行、<code>qs:6917793199789213697</code> 57 行，全部 KRC 逐字、ACTIVE 并发布。
  - HyperLyric 状态栏随播放显示当前歌词行。手机网络实测网易云歌曲详情接口返回真实歌名/歌手/专辑（<code>wy:1416555838</code> → Hello Hello / 贝乐虎儿歌），QQ 歌曲详情接口返回真实歌名/歌手/专辑（<code>qq:0037sebg23jTFg</code> → 舍得 / 王唯旖 / 舍得）。
  - 已知无害现象：<code>wy:20189570</code>（N.W.A - Hello）两个歌词端点均无主歌词通道，重试 3 次后进入 UNAVAILABLE，未下发占位；属于该曲目无可用歌词，不是解析失败。
- 修复说明：4.2-pro.2 清空 TuneFreeNext 标题导致 <code>AbsPublisher</code> 以 <code>title is blank</code> 丢弃整份歌词，4.2-pro.3 已恢复非空标题并用接口真实元数据覆盖；酷我旧接口返回 <code>status=301</code>，4.2-pro.3 改走 mlyric LRCX 逐字通道成功。

## 4.2-pro.2

- 2026-12-27：全量 560 个单元测试、release 构建、lint 与 APK v3 签名校验通过；APK 已复制到手机 <code>Download/DSH-Go/SuperLyricPro/release/</code>，并通过 adb 安装成功（versionName <code>4.2-pro.2</code> / versionCode <code>2026122702</code>）。
- LSPosed 作用域、四音源取词与状态栏显示由用户验证；完成后在此补充结果。

## 1. 环境

- 测试设备：Android 17 / HyperOS 4.0.5（arm64）
- TuneFreeNext 5.0.0-beta.1（<code>com.sayqz.tunefreenext.app</code>）
- HyperLyric 8.1
- 初始真机验证使用**旧包名 debug 构建**：<code>com.hchen.superlyric</code>（pre-Pro；仅 wy/qq 适配，后扩展到 kw/qs 逻辑）。Pro 包 <code>com.misuxu.superlyricpro</code> 尚未安装到设备，因此本记录中的真机结果不等同于 Pro 构建的安装验证。
- 日期：2026-12-27

## 2. 真机验证（pre-Pro debug 构建）

### 网易云

- 曲目《想》：<code>wy:1805077132</code>。
  - 首次失败：网易云返回新版混合歌词（JSON 信用行 + 乱序 LRC），通用解析器报 <code>no document</code>，状态 UNAVAILABLE。
  - 加 <code>NeteaseLyricText</code> 规范化后：<code>PARSE parser=library accepted=true lines=56</code> → <code>State -&gt; ACTIVE</code> → <code>Publishing full lyric: lyricId=tunefree:wy:1805077132, lines=56, span=[0ms..231200ms]</code>；系统 <code>PlaybackTracker</code> 随进度逐行推进。
- 切歌《世界上的另一个我》：<code>wy:514765154</code>，解析 86 行，<code>Active publisher switched to playing com.sayqz.tunefreenext.app</code>。
- 播放中 <code>MediaMetadata.TITLE</code> 被替换为当前歌词行（如“可是连一句再见也没有说”），稳定 ID 仍为 <code>tunefree:wy:1805077132</code>，未重取或串歌；切歌后标题恢复为歌名。
- HyperLyric 首次启动时 SuperLyric 服务尚未就绪（<code>SERVICE_UNAVAILABLE</code>）；触发 SystemUI 重连后 <code>SuperLyric 注册成功: apiVersion=40, attempt=0</code>，系统侧出现 <code>Register listener</code> / <code>Register receiver</code>；用户确认状态栏显示歌词。

### QQ

- 绿源播放《说好了》：<code>qq:004eVRxZ3U8xC0</code>。
  - <code>QQNetwork PARSE parser=qrc accepted=true lines=62</code>；<code>Publishing full lyric: lyricId=tunefree:qq:004eVRxZ3U8xC0, lines=62, ... hasWords=true</code>；<code>State -&gt; ACTIVE</code>。
- 切到《感觉我的爱》：<code>qq:002M7mC04FbAaj</code>，39 行 QRC，<code>hasWords=true</code>，发布成功。
- 播放中标题同样被歌词行改写，稳定 ID 不变。

### 酷我 / 汽水（旧构建）

- 橙源《我期待的不是雪》：<code>kw:317511307</code>；媒体元数据 <code>source=kw</code>、<code>sourceTrackId=317511307</code>。
- 黑源《唯一》：<code>qs:7284443920741058562</code>；媒体元数据 <code>source=qs</code>、<code>sourceTrackId=7284443920741058562</code>。
- 当时旧构建未支持这两个 catalog，均返回 <code>State -&gt; UNAVAILABLE</code>；本次新增对应取词源，待 Pro 构建真机复测。

## 3. 接口级验证

- 酷我：<code>GET https://m.kuwo.cn/newh5/singles/songinfoandlrc?musicId=317511307&amp;httpsStatus=1</code> → HTTP 200，<code>data.lrclist</code> 74 行，时间范围 0.0–150.0 秒；转换 LRC 后由 <code>LyricPipeline</code> 解析通过。
- 汽水：<code>GET https://api.qishui.com/luna/h5/seo_track?track_id=7284443920741058562&amp;device_platform=web</code> → HTTP 200，<code>lyric.content</code> 24 行 KRC 逐字；单测验证解析出 24 行且首行含字级时间；<code>seo_track.track</code> 返回“唯一 / G.E.M. 邓紫棋 / 253735ms”。
- 说明：汽水裸请求返回 <code>status_code=1000062</code>，补 <code>device_platform=web</code> 与桌面 UA 后正常；酷我需 HTTPS + <code>httpsStatus=1</code>。

## 4. Pro 构建验证

- 全量单元测试、release 构建、lint 结果见 [build-log.md](build-log.md)。
- 4.2-pro.3 已完成：Pro APK 安装、LSPosed 作用域（system / 网易云音乐 / TuneFreeNext 已勾选）、Pro 包下四音源真机取词、HyperLyric 状态栏显示；详细结果见本文件顶部 4.2-pro.3 一节。
- 后续回归建议补测：
  1. 冷启动与 LSPosed 启用；
  2. wy / qq / kw / qs 各播放一首，确认解析行数、逐字标记、发布状态；
  3. 连续切歌、快速切歌、暂停/继续；
  4. 蓝牙歌词开启/关闭时的标题表现；
  5. HyperLyric 状态栏歌词显示；
  6. 与旧包同时启用时只保留一个模块。
