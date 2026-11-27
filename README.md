# W3 Engine for Apple Silicon
**Warcraft III macOS Native Engine Port**

**当前版本：v0.0.1（早期预览版）**

让经典《魔兽争霸 III》在 Apple Silicon Mac 上原生运行。

本项目基于开源项目 [nikoltu/W3AndroidEngine](https://github.com/nikoltu/W3AndroidEngine) 进行二次开发，针对 macOS 和 Apple Silicon 进行了平台适配、图形后端迁移及桌面交互优化。

## 项目特点
- Apple Silicon ARM64 原生运行，无需 Wine 或 Rosetta 2。
- 基于 LWJGL3 的 macOS 桌面运行环境。
- 支持经典 Warcraft III MPQ 游戏资源加载。
- 针对鼠标、键盘等桌面交互进行了适配。
- 支持现代 macOS 窗口及显示环境。

## 当前状态
这是一个持续开发中的早期版本，仅验证 1.27 版本

已验证：
- Apple Silicon 原生启动。
- 主菜单正常显示。
- 简体中文界面正常运行。
- 指定 MPQ 资源组合能够正常识别。
- 普通地图能够加载。
- 部分触屏交互问题已针对桌面环境修复。

尚未保证：
- 所有版本的游戏资源兼容性。
- 所有地图及触发器正常运行。
- 完整联机功能。
- 全部游戏逻辑和特殊地图兼容性。

## 安装与使用
1. 将 `W3AndroidEngine.app` 拖入「应用程序」文件夹。
2. 首次运行时，如果 macOS 提示无法验证开发者，可以通过右键菜单选择「打开」。
3. 首次启动会自动创建游戏数据目录：
`~/Library/Application Support/W3AndroidEngine/`
4. 将自己合法拥有的 Warcraft III 游戏资源放入其中的 `Warcraft III` 文件夹。
5. 重新启动程序，等待引擎识别游戏资源。

### 已验证的经典版资源组合
当前测试使用以下四个 MPQ 文件：
- `WAR3.MPQ`
- `War3x.mpq`
- `War3xlocal.mpq`
- `War3Patch.mpq`

不同游戏版本可能需要不同的资源组合，其他版本尚需进一步测试。请复制文件本身，不要使用替身或软链接。程序只读取该目录，不会扫描下载目录或其他位置。

## 系统要求
- Apple Silicon Mac
- macOS 11 或更高版本（以实际测试的构建环境为准）
- 无需单独安装 Java

## 版权与免责声明
本项目是独立的社区开发项目，与 Blizzard Entertainment 没有任何隶属、授权、赞助或官方合作关系。

本项目不包含、不提供，也不分发任何 Warcraft III 专有游戏资源，包括但不限于地图、模型、贴图、音效、音乐及 MPQ 文件。

用户需要自行提供其合法拥有的游戏资源，并遵守相关法律及软件许可协议。

Warcraft III 及其相关商标归 Blizzard Entertainment 所有。

本项目基于 W3AndroidEngine 二次开发，遵循 GNU AGPL-3.0 许可证。请参阅仓库中的 LICENSE 文件及相关第三方依赖许可证。

## 开源协议
GNU AGPL-3.0

## 项目目标
本项目致力于为 Apple Silicon Mac 提供一个独立、开放、可持续维护的 Warcraft III 桌面运行环境。

欢迎开发者和玩家参与测试、反馈问题及贡献代码。

## 从源码构建

本仓库**只包含项目与源码，不提供、也不分发 DMG / `.app` 等打包好的安装包**。请在本地从源码自行构建后使用，游戏资源仍需你自己合法拥有。

需要 arm64 的 JDK 17（例如 Amazon Corretto 17）：

```bash
export JAVA_HOME=/path/to/arm64-jdk-17
./gradlew --no-daemon -PskipAndroid desktop:dist core:test
```

`scripts/package-macos.sh` 作为构建脚本保留在仓库中，仅供本地参考；它生成的产物不属于本仓库，也不会随 Release 发布。Java 17 引擎单元测试约 1245 项。Android 与 Windows 构建仍保持可用，本移植不改动其运行方式。

## 上游署名与许可详情

- **[nikoltu](https://github.com/nikoltu)** 的 [W3AndroidEngine](https://github.com/nikoltu/W3AndroidEngine) 是本项目的基础，原作者 nikoltu 与上游仓库是这些代码的来源。Apple Silicon 原生桌面构建、LWJGL3 后端、GLSL 兼容层和 Windows 风格输入修复均是在其基础上的**衍生作品，本项目并非原创项目**。相关资源提取工具上游为 [nikoltu/W3AndroidEngine_Extractor_toolkit](https://github.com/nikoltu/W3AndroidEngine_Extractor_toolkit)。
- 引擎本身延续 [Retera](https://github.com/Retera) 的 [Warsmash](https://github.com/Retera/WarsmashModEngine) 及其贡献者的工作。
- 第三方组件：[libGDX](https://libgdx.com/)（含 `gdx-freetype`）、**LWJGL**、**ANTLR 4**、**Gson**、**Guava**、**Apache Commons Compress / IO**、**FFmpeg**（JavaCPP）、**Lua 5.3.6 / Eris / musl** 数学例程，各自遵循其原有许可证。
- 本项目与上游同样采用 **GNU AGPL-3.0**（见 [`LICENSE`](LICENSE)）；上游版权与许可声明原样保留，不对上游工作主张所有权。游戏资源不属于本仓库、也不属于任何构建产物，请勿在 Issues / Discussions 中索取或发布游戏数据。
