# SuperLyricPro 项目说明

本文说明 SuperLyricPro 的身份、版本、签名、构建与迁移；上游同步流程见 [upstream-sync.md](upstream-sync.md)，TuneFreeNext 适配见 [tunefreenext/README.md](tunefreenext/README.md)。

## 1. 项目定位

- SuperLyricPro 是基于上游 [HChenX/SuperLyric](https://github.com/HChenX/SuperLyric) 的衍生项目，由 [misuxu](https://github.com/misuxu) 维护。
- 默认分支 <code>pro</code> 是开发与发布主线；<code>master</code> 只作为上游镜像。
- 保留上游 GPLv3 许可、原作者与贡献者署名；对外发布与项目身份按 Pro 处理。

## 2. 身份与版本

| 项目 | 值 |
| :--- | :--- |
| 应用名 | SuperLyricPro |
| applicationId | <code>com.misuxu.superlyricpro</code> |
| 内部代码命名空间 | <code>com.hchen.superlyric</code>（保留，便于合并上游；不是 APK 的包名） |
| 当前版本 | <code>4.2-pro.3</code>（versionCode <code>2026122703</code>） |
| 上游基线 | SuperLyric 4.2（281e5cb082b70a0ebe2b3c9453dab43f4713d375） |
| 签名证书 | CN=SuperLyricPro, O=misuxu, C=CN；SHA-256 <code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code> |
| 发布产物 | <code>release/SuperLyricPro-v4.2-pro.3-2026122703-release.apk</code>（SHA-256 见 <code>release/SHA256SUMS.txt</code>） |
| 默认分支 | <code>pro</code> |
| 许可 | GPLv3（上游 LICENSE 保持不变） |

### 版本规则

- 格式 <code>X.Y-pro.N</code>：<code>X.Y</code> 跟随所基于的上游版本，<code>N</code> 是 Pro 自身修订号。
- 例：当前为 <code>4.2-pro.3</code>；将来合并上游 4.3 后从 <code>4.3-pro.1</code> 开始，Pro 自身修复递增 <code>N</code>。
- versionCode 使用日期式 <code>YYYYMMDDNN</code>（本次 <code>2026122703</code>），只增不减，保证 Android 覆盖安装。
- 发布 tag 使用 <code>vX.Y-pro.N</code>（如 <code>v4.2-pro.1</code>、<code>v4.2-pro.3</code>），与上游的 <code>4.2</code> 等 tag 区分。
- 修改 versionName/versionCode 时，同步更新本文件、README 与 <code>release/SHA256SUMS.txt</code>；并重打 APK。

## 3. 签名与发布

- Pro 使用独立发布密钥库；密钥库和口令不进入仓库、不进入 CI 日志。当前密钥库保存在维护者本地，备份与口令由维护者保管。
- 校验 APK：

~~~bash
apksigner verify --verbose --print-certs release/SuperLyricPro-v4.2-pro.3-2026122703-release.apk
sha256sum -c release/SHA256SUMS.txt
~~~

- 证书 SHA-256 应为 <code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>，Subject 为 <code>CN=SuperLyricPro, O=misuxu, C=CN</code>。
- 当前仓库的 Actions 尚未启用；上游 workflow 仍只监听 <code>master</code>。若将来启用 Pro 的 CI，应在 <code>pro</code> 分支上单独配置（触发分支 <code>pro</code>、Pro 的 tag 规则、Pro 的签名 secrets），不要依赖上游 master workflow。
- 发布 APK 直接提交在 <code>release/</code>（每个版本一个文件 + <code>SHA256SUMS.txt</code>），便于无需 Actions 也能下载。

## 4. 与旧包/上游的关系

- 旧包 <code>com.hchen.superlyric</code>（上游或早期适配 debug）与 Pro 包 <code>com.misuxu.superlyricpro</code> 是不同应用；Android 不会把 Pro 当作旧包的更新。
- 两者可以同时安装，但都启用 LSPosed 时会同时向系统发布歌词；请只启用其中一个。推荐先卸载或停用旧包，再安装 Pro：
  1. 卸载/停用旧 <code>com.hchen.superlyric</code>；
  2. 安装 Pro APK；
  3. 在 LSPosed 中启用 SuperLyricPro，作用域勾选 <code>system</code> 及需要的音乐应用（TuneFreeNext 等）；
  4. 重启设备。
- Pro 是全新包名，应用内设置与 LSPosed 作用域需要重新配置；SuperLyricApi、Binder 协议、目标应用包名与 scope.list 保持不变，HyperLyric 等客户端无需改动。
- 内部 Java/Kotlin 包名仍为 <code>com.hchen.superlyric</code>：用户不可见，且能让上游合并保持低成本；APK 身份已经是 Pro。

## 5. 构建

环境：JDK 21、Android SDK platform 37.1 / build-tools 37.0.0、Gradle 9.8.0（仓库自带 wrapper）。

1. 在仓库根目录创建 <code>local.properties</code>（已被 .gitignore 忽略）：

~~~properties
sdk.dir=/path/to/android-sdk
keyStoreFile=/path/to/superlyricpro-release.jks
keyStorePassword=...
keyAlias=superlyricpro
keyAliasPassword=...
~~~

2. 构建与测试：

~~~bash
./gradlew :lyric-kernel:test :shared:testDebugUnitTest :hook-anchors:testDebugUnitTest \
  :hooks-id:testDebugUnitTest :lyric-hook:testDebugUnitTest :lyric-network:testDebugUnitTest \
  :lyric-service:testDebugUnitTest :app:testDebugUnitTest
./gradlew :app:assembleRelease -PrequireReleaseSigning=true
./gradlew :app:lintDebug :app:lintRelease
~~~

3. 产物：<code>app/build/outputs/apk/release/SuperLyricPro-v4.2-pro.3-2026122703-release.apk</code>，复制到 <code>release/</code> 并更新 <code>SHA256SUMS.txt</code>。

- 仓库中不包含 <code>local.properties</code>、密钥库、口令或本地镜像配置。
- 本地构建如遇网络问题，可自行配置 Maven 镜像；不要把本机镜像/路径提交进仓库。

## 6. 验证状态

- 本次 Pro 构建 <code>4.2-pro.3</code> 完成全量 564 个单元测试、debug/release 构建、lint 与 APK 签名校验（结果见 [tunefreenext/build-log.md](tunefreenext/build-log.md)）。
- 真机与接口验证记录见 [tunefreenext/verification.md](tunefreenext/verification.md)：<code>4.2-pro.3</code> 已复制到手机 release 目录并通过 adb 安装成功；在 HyperOS 4.0.5 / Android 17 上完成网易云、QQ、酷我、汽水四音源真机取词与发布验证（均进入 ACTIVE 并发布），HyperLyric 状态栏可显示歌词。
- 后续回归建议补测：连续/快速切歌、暂停恢复、蓝牙歌词开关切换、重启后首次连接、与旧包同时启用时只保留一个模块。
