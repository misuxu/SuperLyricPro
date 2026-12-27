# SuperLyricPro

[English](README-en.md) | 简体中文

SuperLyricPro 是基于上游 [SuperLyric](https://github.com/HChenX/SuperLyric) 的 LSPosed 歌词模块衍生项目，由 [misuxu](https://github.com/misuxu) 维护。它保留上游的 Hook / 在线取词能力，并加入 TuneFreeNext 适配与 Pro 的构建、发布流程。

- 项目仓库：https://github.com/misuxu/SuperLyricPro
- 上游仓库：https://github.com/HChenX/SuperLyric
- 默认分支：<code>pro</code>（开发与发布）；<code>master</code> 仅作为上游镜像
- 应用包名：<code>com.misuxu.superlyricpro</code>
- 当前版本：<code>4.2-pro.2</code>（基于上游 4.2；修复 TuneFreeNext 取词与缓存边界问题，见 [构建与测试记录](docs/tunefreenext/build-log.md)）
- 上游同步与冲突处理：[docs/upstream-sync.md](docs/upstream-sync.md)

## 与上游的关系

- <code>master</code> 只同步上游，不包含 Pro 的提交；Pro 的开发、版本和发布都在默认分支 <code>pro</code>。
- 保留上游的 GPL 许可、原作者署名与贡献者信息；SuperLyric API 仍由 [HChenX/SuperLyricApi](https://github.com/HChenX/SuperLyricApi) 提供。
- Pro 的身份（包名、签名、版本、应用名、README/关于页链接）属于本项目；同步上游时保留 Pro 身份，吸收上游功能与测试。详见 [docs/superlyricpro.md](docs/superlyricpro.md)。

## 功能

- 从宿主 Hook 或在线接口获取歌词，按应用选择获取路径。
- 通过 super_lyric.v4 帧接口向 4.0 客户端发布歌词，同时保留 3.x 的 super_lyric 接口。
- 播放状态和进度由系统 MediaSession 驱动；模块只发布全量歌词。
- TuneFreeNext：按 <code>mediaId</code> 直查四个在线音源（网易云 / QQ / 酷我 / 汽水），不依赖会被蓝牙歌词改写的标题。

## 支持的应用

| 应用 | 包名 | 获取方式 |
| :--- | :--- | :--- |
| Apple Music | com.apple.android.music | Hook 获取 |
| 波点音乐 | cn.wenyu.bodian | Hook 获取 + 酷狗兜底 |
| 酷狗音乐 | com.kugou.android | Hook 获取 |
| 酷狗概念版 | com.kugou.android.lite | Hook 获取 |
| 酷我音乐 | cn.kuwo.player | Hook 获取 + 酷狗兜底 |
| 酷我音乐车机版 | cn.kuwo.kwmusiccar | Hook 获取 + 酷狗兜底 |
| 咪咕音乐 | cmccwm.mobilemusic | Hook 获取 + 酷狗兜底 |
| 小米音乐 | com.miui.player | Hook 获取 |
| 网易云音乐 | com.netease.cloudmusic | 网络获取 |
| Poweramp | com.maxmpz.audioplayer | Hook 获取（本地 LRC / 歌词缓存）+ 酷狗兜底 |
| QQ 音乐 | com.tencent.qqmusic | Hook 获取 |
| 椒盐音乐 | com.salt.music | Hook 获取 + 酷狗兜底 |
| 汽水音乐 | com.luna.music | Hook 获取 + 酷狗兜底 |
| TuneFreeNext | com.sayqz.tunefreenext.app | 网络获取（媒体 ID 直查：wy / qq / kw / qs） |
| Spotify | com.spotify.music | 网络获取 |
| Flamingo | 无固定包名 | API 原生支持 |
| [光锥音乐](https://coneplayer.trantor.ink) | ink.trantor.coneplayer | API 原生支持 |
| [BreezyMusic](https://github.com/BlueEve04/BreezyMusic) | com.breezy.music | API 原生支持 |

## 获取方式

- Hook 获取：读取宿主内部的歌词模型，不依赖网络。
- Hook 获取 + 酷狗兜底：优先读宿主歌词；Hook 拿不到或超时后，按曲名、歌手与时长检索酷狗曲库。
- 网络获取：通过宿主的媒体信息和在线接口获取，使用本地缓存。
- API 原生支持：宿主已集成 SuperLyric API。

TuneFreeNext 的四个音源映射与接口说明见 [docs/tunefreenext/README.md](docs/tunefreenext/README.md)。

## 安装与发布

- 发布 APK 位于 [release/](release/)，SHA-256 见 [release/SHA256SUMS.txt](release/SHA256SUMS.txt)。
- Pro 的包名 <code>com.misuxu.superlyricpro</code> 与上游 <code>com.hchen.superlyric</code> 相互独立。安装 Pro 前请卸载或停用旧包，避免两个模块同时向系统发布歌词。
- 在 LSPosed 中启用 SuperLyricPro，勾选 <code>system</code> 与需要的音乐应用（TuneFreeNext 需要勾选，另加网易云音乐等按需），然后重启设备。
- 签名、版本规则、迁移与构建说明见 [docs/superlyricpro.md](docs/superlyricpro.md)。
- 当前验证状态：网易云 / QQ 已在旧包名 debug 构建上真机验证；酷我 / 汽水已通过真实接口与单元测试，Pro 包尚未在真机安装验证。详见 [docs/tunefreenext/verification.md](docs/tunefreenext/verification.md)。

## 文档

- [docs/superlyricpro.md](docs/superlyricpro.md)：Pro 身份、签名、版本、构建与迁移
- [docs/tunefreenext/README.md](docs/tunefreenext/README.md)：TuneFreeNext 四音源适配
- [docs/tunefreenext/verification.md](docs/tunefreenext/verification.md)：验证记录
- [docs/tunefreenext/build-log.md](docs/tunefreenext/build-log.md)：构建与测试记录
- [docs/tunefreenext/superlyric-api-integration.md](docs/tunefreenext/superlyric-api-integration.md)：给 TuneFreeNext 作者的 SuperLyricApi 接入说明
- [docs/upstream-sync.md](docs/upstream-sync.md)：上游同步流程与冲突处理

## API 项目

[SuperLyricApi](https://github.com/HChenX/SuperLyricApi)

## 项目声明

- 本项目基于 [HChenX/SuperLyric](https://github.com/HChenX/SuperLyric)，遵循 GPLv3；上游版权归 HChenX 及贡献者所有。
- 使用本模块产生的后果由使用者承担；本项目不对其他衍生项目负责。
- 使用本项目代码时请注明原作者与本项目。
