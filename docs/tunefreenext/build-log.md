# 构建与测试记录

## 1. 环境

- 日期：2026-12-27
- 基线：上游 SuperLyric 4.2（<code>281e5cb082b70a0ebe2b3c9453dab43f4713d375</code>）
- JDK 21（OpenJDK 21.0.13.1）、Gradle 9.8.0、AGP 9.5.2
- Android SDK platform 37.1、build-tools 37.0.0
- 构建在 Android 设备的 Ubuntu 24.04（proot）环境完成；本机 Maven 网络受限，临时使用镜像/本地仓库，相关配置未提交。

## 2. 测试

总计 546 个单元测试，0 失败、0 错误：

| 模块 | 测试数 |
| :--- | ---: |
| app | 8 |
| hook-anchors | 8 |
| hooks-id | 24 |
| lyric-hook | 23 |
| lyric-kernel | 270 |
| lyric-network | 91 |
| lyric-service | 52 |
| shared | 70 |

## 3. Pro 身份改动

- <code>applicationId</code>：<code>com.hchen.superlyric</code> → <code>com.misuxu.superlyricpro</code>
- 应用名：SuperLyric → SuperLyricPro（中英文字符串、关于页）
- 版本：<code>4.2</code> / <code>2026111400</code> → <code>4.2-pro.1</code> / <code>2026122701</code>
- 输出文件名：<code>SuperLyricPro-v&lt;versionName&gt;-&lt;versionCode&gt;-&lt;buildType&gt;.apk</code>
- 内部命名空间保留 <code>com.hchen.superlyric</code>（便于上游同步；不是 APK 的 applicationId）
- 关于页：新增维护者 misuxu，保留上游作者/贡献者；项目链接改为 SuperLyricPro，并保留上游项目入口
- 文档：README 中英改为 SuperLyricPro；新增 <code>docs/superlyricpro.md</code>、<code>docs/upstream-sync.md</code>、<code>docs/tunefreenext/</code>
- <code>.gitignore</code> 增加签名与本地凭据忽略项

## 4. Release 构建

~~~bash
./gradlew --no-daemon --console=plain :app:assembleRelease -PrequireReleaseSigning=true
~~~

- 结果：**BUILD SUCCESSFUL**
- 产物：<code>release/SuperLyricPro-v4.2-pro.1-2026122701-release.apk</code>（5.1 MB）
- SHA-256：<code>d63728fbf72149134c123ceb016a06f017c922bb5cbdaf54a6a869e4ef09e7e4</code>
- 签名：APK Signature Scheme v3；Subject <code>CN=SuperLyricPro, O=misuxu, C=CN</code>；证书 SHA-256 <code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>
- 密钥库：维护者本地 <code>superlyricpro-release.jks</code>（未提交）；口令不记录在仓库或日志中
- Lint：`./gradlew :app:lintDebug :app:lintRelease` — BUILD SUCCESSFUL

## 5. 静态核对

- 包名：<code>com.misuxu.superlyricpro</code>；版本 <code>4.2-pro.1</code>（2026122701）
- <code>META-INF/xposed/scope.list</code> 含 <code>com.sayqz.tunefreenext.app</code>
- R8 混淆后 <code>TuneFreeNextProvider</code> 保留（HookMaps 反射入口）；内部取词源类可被安全混淆（直接构造）
- 无调试签名文件；APK 由 Pro 密钥库签名
- 仓库不包含 <code>local.properties</code>、密钥库、口令或构建镜像配置

## 6. 验证状态

- 单元测试与构建在本机通过；Pro APK 未安装到手机。
- 真机与接口验证历史见 [verification.md](verification.md)；安装 Pro 后应补做真机验证并更新本记录。

## 7. 4.2-pro.2（2026-12-27）

- 变更：TuneFreeNext 分发前清空被宿主歌词行污染的 title/artist；酷我过滤无效条目并剥离行内时间标签；网易、酷我、汽水、QQ 统一经 <code>parseOnlineLyric</code> 解析（严格解析失败时回退无时长解析）；汽水无效 track 状态码分类为 Unsupported；缓存判定与解析结果保持一致，避免失败载荷被长期缓存；TuneFreeNextIdentitySource 同步 currentFacts。
- 测试：新增 6 个属性/分类测试文件，总计 560 个单元测试，0 失败（lyric-kernel 270、shared 70、hook-anchors 8、hooks-id 25、lyric-hook 23、lyric-network 104、lyric-service 52、app 8）。
- 构建命令：<code>./gradlew --no-daemon --console=plain :lyric-kernel:test :shared:testDebugUnitTest :hook-anchors:testDebugUnitTest :hooks-id:testDebugUnitTest :lyric-hook:testDebugUnitTest :lyric-network:testDebugUnitTest :lyric-service:testDebugUnitTest :app:testDebugUnitTest :app:assembleRelease :app:lintDebug :app:lintRelease -PrequireReleaseSigning=true</code>
- 结果：BUILD SUCCESSFUL；release 构建与 lint 通过。
- 产物：<code>release/SuperLyricPro-v4.2-pro.2-2026122702-release.apk</code>（5,277,376 bytes）
- SHA-256：<code>c92312be5966b64c0251ff405e3174795a9781aa614af0ba9eaaf9fd6ef03d3c</code>
- 签名：APK Signature Scheme v3 校验通过；证书 Subject <code>CN=SuperLyricPro, O=misuxu, C=CN</code>，证书 SHA-256 <code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>。
- 版本：<code>com.misuxu.superlyricpro</code>，versionName <code>4.2-pro.2</code>，versionCode <code>2026122702</code>；APK 内含 scope.list 与 TuneFreeNextProvider。
- 状态：APK 已复制到手机 release 目录并通过 adb 安装成功（versionName <code>4.2-pro.2</code> / versionCode <code>2026122702</code>）。该版本存在标题为空导致歌词被丢弃的缺陷，已由 4.2-pro.3 取代。

## 8. 4.2-pro.3（2026-12-27）

- 变更：修复 4.2-pro.2 清空 TuneFreeNext 标题导致 <code>AbsPublisher</code> 丢弃整份歌词；TuneFreeNext 保留非空标题。酷我优先走 mlyric LRCX 逐字通道（<code>KuwoWordLyricCodec</code>：zlib + 严格 Base64 + XOR <code>yeelion</code>），不可用时回落旧的 songinfoandlrc 接口；网易云、QQ 通过歌曲详情接口覆盖真实歌名/歌手/专辑，详情不可用时用稳定 ID 兜底，宿主歌词行不再进入发布文档或 3.x 载荷；酷我旧接口载荷过滤无效条目并清洗时间标签与换行；汽水无效状态码分类、缓存判定与解析结果一致；在线解析统一走 <code>parseOnlineLyric</code>。
- 测试：新增酷我 LRCX 编解码测试（随机往返、畸形响应、合成 LRCX 解析），更新分发与元数据回退测试；总计 564 个单元测试，0 失败、0 错误（lyric-kernel 270、shared 70、hook-anchors 8、hooks-id 25、lyric-hook 23、lyric-network 108、lyric-service 52、app 8）。
- 构建命令：<code>./gradlew --no-daemon --console=plain :lyric-kernel:test :shared:testDebugUnitTest :hook-anchors:testDebugUnitTest :hooks-id:testDebugUnitTest :lyric-hook:testDebugUnitTest :lyric-network:testDebugUnitTest :lyric-service:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:lintDebug :app:lintRelease</code>
- 结果：BUILD SUCCESSFUL；debug/release 构建与 lint 通过。
- 产物：<code>release/SuperLyricPro-v4.2-pro.3-2026122703-release.apk</code>（5,293,764 bytes）
- SHA-256：<code>1186bd957a9794855b1276a53eda39576cf8e7fc640e6e391c0b7d19bd1c58f0</code>
- 签名：APK Signature Scheme v3 校验通过；证书 Subject <code>CN=SuperLyricPro, O=misuxu, C=CN</code>，证书 SHA-256 <code>15f47825f63aa23d222e6f5b0a97ee438014df4be52fea7174fec3ae75a91c69</code>。
- 版本：<code>com.misuxu.superlyricpro</code>，versionName <code>4.2-pro.3</code>，versionCode <code>2026122703</code>；APK 内含 scope.list 与 TuneFreeNextProvider。
- 状态：已复制到手机 release 目录并通过 adb 安装成功；真机四音源取词通过，详见 [verification.md](verification.md)。
