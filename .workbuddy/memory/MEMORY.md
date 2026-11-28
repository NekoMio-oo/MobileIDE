# MobileIDE — 项目约定

## 形态与版本（已本机验证，勿擅自升级）
原生 Android 单模块（`:app`），Kotlin 2.0.21 + Compose（BOM 2024.10.01）+ M3 + MVVM，手写 DI（`di/AppContainer`）。禁止 WebView/HTML。
AGP 8.7.2 · Gradle 8.10.2 · KSP 2.0.21-1.0.28 · compileSdk 35 · **targetSdk 28（刻意，PRoot 需 execve）** · minSdk 26 · JVM 17 · Room 2.6.1 · Sora 0.23.5 · NDK 27.2.12479018。
**不要升 Sora 0.23.6**（Kotlin 2.1.21 编译）；**不要升 JDT LS 1.63**（要 Java 21，Debian 12 只有 17）。

## 构建
```
JAVA_HOME=/home/Tsuki/tools/jdk-21.0.13.1+2 ANDROID_HOME=/home/Tsuki/tools/android-sdk \
LD_PRELOAD=/tmp/shim3.so ./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon
```
`LD_PRELOAD` 只绕过本机沙箱 utimes EPERM，不是项目依赖。`org.gradle.caching=false`。当前 307 个 JVM 测试。

## 关键不变量
- 文件只用 `NativeFileSystem`（绝对路径，禁 SAF/content://）；项目根固定 `AndroidProjects`；读写一律经 `ProjectRepository`（2 MB 上限、二进制拒绝、canonicalFile 防越界）；DB v2 + `MIGRATION_1_2` 必须保留数据。
- 多标签唯一真相源 `data/editor/EditorTabManager`（id=绝对路径）；`EditorController` 缓存每标签 Sora Content；VM 不碰 Sora 类型。
- 路由参数 Base64 URL-safe（`Routes.encode`）。MainActivity 声明 `configChanges`。
- 设置：`core/settings/AppSettings(Store)`（Properties+原子替换+StateFlow）；`core/i18n/LocalizedApp` 只换 Resources/Assets，切语言不重建 Activity；默认 English。文案一律进 `strings.xml`（676 条，中英已对齐）。
- 分层：`data/{local,repository,build,runtime,terminal,lsp,git,editor}`、`domain/*`、`core/*`、`feature/*`、`navigation`。图标用手绘 24dp vector；内容最大宽度 640dp。
- 各子系统唯一入口：`BuildManager`、`LspRepository`、`GitRepository`、`TerminalSessionManager`（应用级会话）。运行时与 LSP/Git 都在 Debian PRoot 内，项目 bind 到 `/workspace`。终端唤醒 IME 必须对真实 EditText 调 `focusForInput()`。

## 版本控制与 CI（用户约定）
- 仓库 `https://github.com/NekoMio-oo/MobileIDE`；身份 `NekoMio-oo <89490849+NekoMio-oo@users.noreply.github.com>`。
- **每改一次代码就一个 commit，一个修复一个 commit**；token 只做一次性 `http.extraHeader` 推送，用完删除，绝不入库/入记忆。
- `.gitignore` 的 build 规则必须锚定 `/build/`、`/app/build/`（有源码包 `dev.mobileide.*.build`）。CI 在 `CI`/`GITHUB_ACTIONS` 下跳过 aliyun 镜像。

## 当前状态
- 功能：12 个阶段完成（项目/文件管理器、Sora 多标签、Python 高亮+本地补全、LSP、运行时、构建、终端、Git、发布）。
- UI 重构（2026-11-29，进行中）：①设置基础设施；②`feature/workspace/ProjectWorkspaceScreen`（顶栏 + 底部 Files/Search/Terminal/More；标签改为点文件名弹 TabsSheet；文件树按需加载；终端/构建为可收起面板，`embedded=true`）；③**无底部导航**，`home` 唯一入口，`project/{id}?path=&dir=` 工作区，`editor/`、`workspace/` 仅为深链别名；④中英文国际化 + 语言即时切换。
- 未做：宽屏侧栏、标签滑动切换、`FileType.displayName` 本地化、androidTest、R8、LICENSE。项目**无 Run 功能**，不要造假按钮。
