# MobileIDE — 项目约定

## 形态
原生 Android 单模块应用（`:app`），Kotlin + Jetpack Compose + Material 3 + MVVM，手写 DI（`di/AppContainer`，无 Hilt）。禁止 WebView/HTML/RN 实现界面。

## 版本矩阵（已本机验证，勿擅自升级）
AGP 8.7.2 · Gradle 8.10.2 · Kotlin 2.0.21 · KSP 2.0.21-1.0.28 · Compose BOM 2024.10.01 · compileSdk 35 · **targetSdk 28（刻意）** · minSdk 26 · JVM 17 · Room 2.6.1 · Sora Editor 0.23.5 · NDK 27.2.12479018（PTY 唯一原生代码）。
- targetSdk 28 原因：≥29 的 SELinux W^X 禁止 execve app 私有目录，PRoot/Debian 依赖该能力；只走 GitHub 分发。lint 已禁用 ExpiredTargetSdkVersion。
- **不要升 Sora 0.23.6**（用 Kotlin 2.1.21 编译，元数据不兼容）；**不要升 JDT LS 1.63**（要 Java 21，Debian 12 只有 17）。

## 构建
```
JAVA_HOME=/home/Tsuki/tools/jdk-21.0.13.1+2 ANDROID_HOME=/home/Tsuki/tools/android-sdk \
LD_PRELOAD=/tmp/shim3.so ./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon
```
`LD_PRELOAD` 只绕过本机沙箱 utimes EPERM，不是项目依赖。`org.gradle.caching=false`（曾复用过期产物致 aapt 报资源缺失）。当前 **311 个 JVM 测试**。

## 关键不变量
- 存储只用 `NativeFileSystem`（绝对路径）；禁 SAF/`content://`/DocumentFile。项目根固定 `/storage/emulated/0/AndroidProjects`；权限 `MANAGE_EXTERNAL_STORAGE`（26–29 用 legacy WRITE）。DB v2 + `MIGRATION_1_2` 必须保留数据，禁破坏性迁移。
- 文件读写一律经 `ProjectRepository`（2 MB 上限、二进制拒绝、canonicalFile 防越界），UI 不直接读文件；扩展名映射唯一来源 `domain/files/FileType`。
- 多标签唯一真相源 `data/editor/EditorTabManager`（标签 id = 绝对路径）；`EditorController` 缓存每个标签的 Sora `Content`；VM 不碰 Sora 类型；会话恢复写 `filesDir/editor_sessions/`。
- 路由参数用 Base64 URL-safe 编码（`Routes.editor`）。MainActivity 声明 `configChanges`，避免旋转/深色重建丢未保存内容。
- 主题/语言：`core/settings/AppSettings(Store)`（Properties + 原子替换 + StateFlow），`core/i18n/LocalizedApp` 只换 Resources/Assets 的 ContextWrapper，切语言不重建 Activity。默认语言 English。
- 分层：`data/{local,repository,build,runtime,terminal,lsp,git,editor}`、`domain/{...同名}`、`core/{filesystem,storage,process,designsystem,ui,util,i18n,settings}`、`feature/*`、`navigation`。
- `feature/<name>`：`XxxScreen.kt` + `XxxViewModel.kt` + `model/` + `components/`；图标用手绘 24dp stroke vector（不引 material-icons-extended）；文案进 `strings.xml`（plurals 表数量）；内容最大宽度 640dp。

## 已有实现（12 阶段全部完成）
- 项目/文件：11 类模板、完整文件管理器（浏览/搜索/新建/重命名/删除/详情）、旧 SAF 记录重新定位。
- 编辑器：Sora + 多标签 + 会话恢复。高亮：C/CPP/Java/Kotlin/JS/TS 用 `JavaLanguage`；Python 用 `domain/editor/PythonHighlighter`（流式）+ `feature/editor/components/PythonLanguage`（继承 `SimpleAnalyzeManager<Unit>` + `MappedSpans.Builder`）。Go/Rust/HTML/CSS 纯文本。
- 补全：`LspLanguage` 先调 delegate（内置词法层）再异步追加 LSP 结果；Python 另有 `domain/editor/PythonCompletion` 纯本地兜底（不依赖 pylsp）。防抖/最新优先在 `data/lsp/LatestRequestRunner`（150ms + 12s 上限）；补全请求带 `text`，先 `changeDocument` 再请求；`validateAccess()` 守卫过期结果。clangd 14 不认 `--clangd-indexing-threads`。
- 运行时：Debian 12 arm64 PRoot rootfs（`domain/runtime`+`data/runtime`+`feature/runtimes`）；容器内写 `/etc/apt/apt.conf.d/99mobileide` 关闭 `Check-Valid-Until`。
- 构建：`BuildManager` 唯一入口（全局单任务），argv 经 PRoot，项目 bind 到 `/workspace`；配置/日志/产物在 `.mobileide/` 与 `build/<mode>/`；provider：C/C++、Java、Go、Rust、TS（无 Kotlin）。
- 终端：`jni/mobileide_pty.c`（forkpty）+ VT100 子集，application 级会话最多 3 个。点击唤起 IME 必须对真实 EditText 调 `focusForInput()`（requestFocus + showSoftInput + post 重试），对 AndroidView wrapper 无效。
- LSP：`LspRepository` 唯一入口；自有 JSON-RPC 帧；会话按 (项目,服务器) 复用、最多 2 个、空闲 10 分钟回收。服务器：clangd 14、pylsp 1.7、JDT LS 1.31。
- Git：`GitRepository` 唯一入口，执行 PRoot 内 `/usr/bin/git`（`ProotGitRunner`），凭据 Android Keystore AES/GCM 加密。UI 五 tab（概览/变更/历史/分支/远程）+ Diff/提交详情。
- 发布：versionName 1.0.0；Release 签名读环境变量或未跟踪 `keystore.properties`，密钥在 `~/.mobileide/mobileide-release.jks`（绝不入库）。`dist/` 已 gitignore。
- 未实现：Tree-sitter、rename/CodeAction/SignatureHelp/折叠、npm 通道、HTML/CSS 预览、Kotlin 工具链、Go/Rust/JS/TS 的 LSP、androidTest。

## 版本控制与 CI（用户约定）
- 仓库 `https://github.com/NekoMio-oo/MobileIDE`（公开）。身份 `NekoMio-oo <89490849+NekoMio-oo@users.noreply.github.com>`（仓库本地配置）。
- **每次改代码就生成 commit，一个修复一个 commit**（便于单独 revert）；用户提供的 token 只用一次性 `http.extraHeader` 推送，用完删除，绝不写入仓库/配置/记忆。
- `.gitignore` 的 build 规则必须锚定为 `/build/` 与 `/app/build/`：源码包 `dev.mobileide.{data,domain,feature}.build` 存在，写 `build/` 会被一起忽略（本地能编译、CI 报 `Unresolved reference 'build'`）。`.workbuddy/*` 忽略但保留 `!.workbuddy/memory/`。
- CI（`.github/workflows/build-apk.yml`）：JDK 21 + platforms/build-tools 35 + NDK 27.2.12479018，跑 testDebugUnitTest + assembleDebug，产物推 `apk-output` 分支。`settings.gradle.kts` 在 `CI`/`GITHUB_ACTIONS` 下跳过 aliyun 镜像（runner 上解析不到 KSP marker）。

## 当前进行中
UI/UX 移动端重构 + 中英文国际化（用户 2026-11-29 任务）。已完成阶段 1（设置基础设施/主题/本地化包装，commit f0c747e）；下一步：工作区骨架（Home 唯一入口、去底部四栏、`ProjectWorkspaceScreen` + Files/Search/Terminal/More 面板、点文件名弹 TabsSheet）。要点：保留全部现有实现与路由兼容，不造假按钮（项目**无 Run 功能**），中文资源在 UI 定稿后一次性补齐（624 string + 11 plurals）。
