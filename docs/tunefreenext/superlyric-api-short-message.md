你好，TuneFreeNext 用户反馈：SuperLyricPro 4.2-pro.1 / SuperLyric 4.2 / HyperLyric 无法获取 TuneFreeNext 的歌词——SuperLyric 只适配固定包名，而 TuneFreeNext 是 Flutter 应用，模块无法 Hook；但 SuperLyric 有官方 Binder 接口 SuperLyricApi，音乐 App 自己接入后即可直接发布歌词，不需要 SuperLyric 再写适配，也不用给 TuneFreeNext 勾 LSPosed 作用域。

接入只需：加依赖 `com.github.HChenX:SuperLyricApi:5.0`，在整首歌词解析完成后调用 `SuperLyric.publisher().publish(Lyric(...))`，切歌重发、停止时 `clear()`；id 用现有 `wy:` / `qq:` / `kw:` / `qs:` 媒体 ID，title 用真实歌名（不要用蓝牙歌词覆盖后的标题），duration 与 MediaSession 一致，lines/words 用毫秒时间戳并按序。5.0 客户端兼容 SuperLyricPro 4.2-pro.1 / SuperLyric 4.2 服务端（API 40）。

完整接入说明与字段约束见 GitHub：https://github.com/HChenX/SuperLyricApi 。方便的话能否考虑接入？我可以协助测试。
