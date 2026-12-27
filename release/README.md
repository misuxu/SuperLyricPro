# SuperLyricPro release

| 文件 | 版本 | 说明 |
| :--- | :--- | :--- |
| SuperLyricPro-v4.2-pro.2-2026122702-release.apk | 4.2-pro.2（2026122702） | 当前版本：修复 TuneFreeNext 取词、缓存判定与标题污染问题，补充属性测试 |
| SuperLyricPro-v4.2-pro.1-2026122701-release.apk | 4.2-pro.1（2026122701） | SuperLyricPro release APK（含 TuneFreeNext 四音源适配） |

## 校验

- SHA-256：<code>c92312be5966b64c0251ff405e3174795a9781aa614af0ba9eaaf9fd6ef03d3c</code>（4.2-pro.2，见 [SHA256SUMS.txt](SHA256SUMS.txt)）
- 应用包名：<code>com.misuxu.superlyricpro</code>
- 签名证书：<code>CN=SuperLyricPro, O=misuxu, C=CN</code>；证书 SHA-256：<code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>
- 构建与测试记录：[../docs/tunefreenext/build-log.md](../docs/tunefreenext/build-log.md)

## 安装

1. 先卸载或停用旧包 <code>com.hchen.superlyric</code>（避免两个模块同时发布）。
2. 安装本 APK。
3. 在 LSPosed 中启用 SuperLyricPro，勾选 <code>system</code> 与所需音乐应用（TuneFreeNext 需勾选）。
4. 重启设备。

当前校验：4.2-pro.2 全量 560 个单测、release 构建与 lint 通过，APK 签名校验通过；已复制到手机 release 目录并通过 adb 安装成功（versionName 4.2-pro.2 / versionCode 2026122702），真机取词与状态栏验证待用户完成。历史真机与接口记录见 [验证记录](../docs/tunefreenext/verification.md)。
