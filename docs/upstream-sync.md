# 上游同步与分支约定

## 1. 分支模型

- <code>origin</code>：<code>https://github.com/misuxu/SuperLyricPro.git</code>
- <code>upstream</code>：<code>https://github.com/HChenX/SuperLyric.git</code>
- <code>master</code>：只做上游镜像，内容始终等于（或落后于）<code>upstream/master</code>；禁止把 Pro 提交放进 master。
- <code>pro</code>：Pro 的开发与发布分支，GitHub 默认分支；所有 Pro 代码、文档、APK 在这里。
- 初始状态：master = 上游 281e5cb（SuperLyric 4.2）；pro 从该提交起步，叠加 Pro 改动。

> 上游只作为上游：上游 README、docs、版本线、发布流程留在 master；Pro 的 README、版本、签名、包名、文档与发布以 pro 为准。

## 2. 首次配置（维护者本地）

~~~bash
git clone https://github.com/misuxu/SuperLyricPro.git
cd SuperLyricPro
git remote add upstream https://github.com/HChenX/SuperLyric.git
# 防止误推上游
git remote set-url --push upstream DISABLED
git fetch upstream --tags
~~~

将默认分支切到 <code>pro</code>：在 GitHub 仓库 Settings → General → Default branch 选择 <code>pro</code>；或在具备相应权限时通过 API 设置。初始推送 pro 后完成这一步。

## 3. 同步上游

~~~bash
git fetch upstream --tags

# 1) 更新本地/远端 master 镜像（只 fast-forward）
git switch master
git merge --ff-only upstream/master
git push origin master        # 可选；见下方 CI 说明

# 2) 合入 Pro
git switch pro
git merge master              # 或 git merge upstream/master
# 解决冲突（见下），跑测试
git push origin pro
~~~

- 只使用 merge，不使用 rebase，不 force-push；保留上游历史。
- 同步前先看上游改了什么：<code>git log --oneline master..upstream/master</code>。
- 同步后至少跑全量单测 + <code>:app:assembleDebug</code>、<code>:app:assembleRelease</code> 和 lint；行为变化再补真机验证。
- 上游版本变化时（如 4.3）：把 Pro 版本更新为 <code>4.3-pro.1</code>，重打 release APK，更新文档与 <code>SHA256SUMS.txt</code>。

## 4. 冲突处理约定

同步时预期可能冲突的共享文件：

- <code>README.md</code> / <code>README-en.md</code>（Pro 文案 vs 上游新增应用/功能）
- <code>app/build.gradle</code>（applicationId / 版本 / 输出文件名 vs 上游依赖或配置）
- <code>app/src/main/res/values*/strings.xml</code>（Pro 应用名、TuneFreeNext 文案 vs 上游新增字符串）
- <code>app/src/main/java/com/hchen/superlyric/ui/screen/AboutLayout.kt</code>（Pro 维护者/链接 vs 上游贡献者）
- <code>app/src/main/java/com/hchen/superlyric/data/SupportApps.java</code>、<code>lyric-service/.../SupportedApps.java</code>
- <code>app/src/main/resources/META-INF/xposed/scope.list</code>
- <code>lyric-kernel/.../catalog/CatalogIds.kt</code>、<code>shared/.../utils/LyricCacheStore.java</code>
- <code>.gitignore</code>（Pro 的签名/密钥忽略项）

处理规则：

1. **Pro 身份必须保留**：applicationId <code>com.misuxu.superlyricpro</code>、应用名 SuperLyricPro、Pro 版本 <code>X.Y-pro.N</code>、Pro 签名配置、README/About 的 Pro 链接与上游署名、Pro 文档。
2. **上游功能全收**：上游新增应用、解析修复、接口更新、测试与文档尽量完整保留；共享注册表两边都加。
3. **新目录不冲突**：<code>provider/tunefreenext/</code>、<code>provider/kuwo/</code>、<code>provider/qishui/</code>、<code>provider/netease/NeteaseLyricText.kt</code> 与对应测试是独立文件，尽量不改上游已有文件。
4. 不重命名内部 Java/Kotlin 包（<code>com.hchen.superlyric</code>）与 SuperLyricApi/Binder 标识，除非有明确迁移计划。
5. 解决后检查：<code>git diff --check</code>、全量测试、release 签名、scope.list 与 HookMaps/Provider 保留。
6. 提交同步记录：merge commit 自带上游 SHA；在 PR/提交说明或 <code>docs/tunefreenext/verification.md</code> 里注明同步到的上游提交。

## 5. CI 与发布

- 仓库当前未启用 Actions（workflow 列表为空、无运行记录）；<code>master</code> 上的 <code>.github/workflows/android_ci.yml</code> 是上游流程，监听 <code>master</code> 并按 versionName 自动创建 Release。我们默认不改它。
- 如果以后启用 Actions：
  - 推送 <code>master</code>（上游镜像）可能触发上游 workflow；需要 secrets 才能过 release 签名，且可能创建上游版本的 tag/release，不建议直接启用；
  - Pro 的 CI 建议新增/调整到 <code>pro</code> 分支：监听 <code>pro</code> 的 push/PR，按 <code>vX.Y-pro.N</code> 发 Release，并使用 Pro keystore 的 secrets（<code>SIGNING_KEY</code> / <code>ALIAS</code> / <code>KEY_STORE_PASSWORD</code>）。
- 未启用 CI 时的发布：本地构建并测试 → 复制 APK 到 <code>release/</code> → 更新 <code>SHA256SUMS.txt</code> → 提交并推 <code>pro</code> → 手动打 tag <code>vX.Y-pro.N</code> 并创建 GitHub Release（可选）。

## 6. 给贡献者

- 新功能从最新 <code>pro</code> 开分支，合并前先同步上游；不要直接向 <code>master</code> 提 PR。
- 上游通用修复可以另开分支基于 <code>master</code>，向 <code>HChenX/SuperLyric</code> 提 PR；Pro 独有内容留在 <code>pro</code>。
