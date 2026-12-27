# SuperLyricPro release

| 文件 | 版本 | 说明 |
| :--- | :--- | :--- |
| SuperLyricPro-v4.2-pro.1-2026122701-release.apk | 4.2-pro.1（2026122701） | SuperLyricPro release APK（含 TuneFreeNext 四音源适配） |

## 校验

- SHA-256：<code>d63728fbf72149134c123ceb016a06f017c922bb5cbdaf54a6a869e4ef09e7e4</code>（见 [SHA256SUMS.txt](SHA256SUMS.txt)）
- 应用包名：<code>com.misuxu.superlyricpro</code>
- 签名证书：<code>CN=SuperLyricPro, O=misuxu, C=CN</code>；证书 SHA-256：<code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>
- 构建与测试记录：[../docs/tunefreenext/build-log.md](../docs/tunefreenext/build-log.md)

## 安装

1. 先卸载或停用旧包 <code>com.hchen.superlyric</code>（避免两个模块同时发布）。
2. 安装本 APK。
3. 在 LSPosed 中启用 SuperLyricPro，勾选 <code>system</code> 与所需音乐应用（TuneFreeNext 需勾选）。
4. 重启设备。

当前校验：网易云 / QQ 在旧包名 debug 构建上真机通过；酷我 / 汽水接口级与单测通过；Pro 包尚未真机安装验证。详见 [验证记录](../docs/tunefreenext/verification.md)。
