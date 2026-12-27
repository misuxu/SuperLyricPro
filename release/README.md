# SuperLyricPro release

| 文件 | 版本 | 说明 |
| :--- | :--- | :--- |
| SuperLyricPro-v4.2-pro.3-2026122703-release.apk | 4.2-pro.3（2026122703） | 当前版本：修复标题为空导致整份歌词被丢弃；酷我切换 LRCX 逐字通道并保留旧接口回退；网易/QQ 使用歌曲详情接口的真实元数据 |
| SuperLyricPro-v4.2-pro.2-2026122702-release.apk | 4.2-pro.2（2026122702） | 存在缺陷：清空标题导致发布器丢弃歌词，请升级到 4.2-pro.3 |
| SuperLyricPro-v4.2-pro.1-2026122701-release.apk | 4.2-pro.1（2026122701） | SuperLyricPro release APK（含 TuneFreeNext 四音源适配） |

## 校验

- SHA-256：<code>1186bd957a9794855b1276a53eda39576cf8e7fc640e6e391c0b7d19bd1c58f0</code>（4.2-pro.3，见 [SHA256SUMS.txt](SHA256SUMS.txt)）
- 应用包名：<code>com.misuxu.superlyricpro</code>
- 签名证书：<code>CN=SuperLyricPro, O=misuxu, C=CN</code>；证书 SHA-256：<code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>
- 构建与测试记录：[../docs/tunefreenext/build-log.md](../docs/tunefreenext/build-log.md)

## 安装

1. 先卸载或停用旧包 <code>com.hchen.superlyric</code>（避免两个模块同时发布）。
2. 安装本 APK。
3. 在 LSPosed 中启用 SuperLyricPro，勾选 <code>system</code> 与所需音乐应用（TuneFreeNext 需勾选）。
4. 重启设备。

当前校验：4.2-pro.3 全量 564 个单测、release 构建与 lint 通过，APK 签名校验通过；已复制到手机 release 目录并通过 adb 安装成功（versionName 4.2-pro.3 / versionCode 2026122703），四音源取词真机验证通过（详见 [验证记录](../docs/tunefreenext/verification.md)）。
