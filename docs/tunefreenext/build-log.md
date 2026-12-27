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
