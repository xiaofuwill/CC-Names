# 开发、构建与验证

## 目标环境

- Minecraft 1.18.2
- Minecraft Forge 40.3.0
- CC:Tweaked 1.101.3
- JDK 17

依赖版本在 `gradle.properties` 和 `src/main/resources/META-INF/mods.toml` 中声明。源码使用 CC:Tweaked 的内部实现类，因此当前仅声明并验证 CC:Tweaked 1.101.3。

## 构建

在本工作树根目录运行：

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

Gradle Wrapper 会下载项目构建所需组件。CC:Tweaked 依赖来自官方 Maven 仓库 `https://squiddev.cc/maven`，不需要把 JAR 复制到仓库。

产物路径为 `build/libs/cc-names-diffusion-1.0.2+1.18.2-cc-tweaked-1.101.3.jar`。版本号末尾注明适配的 CC:Tweaked 版本。可用 `runClient` 和 `runServer` 启动 Forge 开发环境。运行数据和配置位于被 Git 忽略的 `run/` 目录。

## 自动化检查

`selfTest` 检查以下内容：

- 屏幕投影、边界裁剪、标签放置、重叠和简写。
- 电脑与海龟开关机状态的映射。
- 六个调制解调器方向及连接方块位置。
- 快照封包往返、旧格式快照读取和最大数量限制。

这些检查不替代真实游戏中的视觉、多区块移动、专用服务器连接或多人兼容性测试。

## 当前验证记录

- `compileJava`：通过，JDK 17，目标 Forge 40.3.0 与 CC:Tweaked 1.101.3。
- `clean build selfTest`：通过，布局、电源、封包和边界检查全部通过。检查代码采用独立断言程序，Gradle 默认 JUnit `test` 任务停用，检查由 `selfTest` 执行。
- JAR 检查：已生成 33,130 字节的 `cc-names-diffusion-1.0.2+1.18.2-cc-tweaked-1.101.3.jar`。内含 1.18.2 资源格式、语言文件、三项主类、匹配的 Forge、Minecraft 和 CC:Tweaked 依赖范围，以及 MIT `LICENSE` 和来源 `NOTICE.md`。
- `runClient`：更新版本号后重新运行。开发客户端进入资源加载和纹理初始化阶段，随后手动关闭，未进入世界做交互测试。
- `runServer`：Forge 发现目标模组和依赖后，因开发目录尚未接受 Minecraft EULA 而在服务器初始化前停止。没有修改 `eula.txt`。接受该协议后才能继续服务器启动测试。
- 实际游戏世界中的标签渲染、按键切换、远程联机行为仍需验收，不在上述自动化结果之内。

## 分支与工作树

仓库使用版本分支隔离 Minecraft 和加载器 API。`main` 保存 1.20.1 Forge，`mc/1.18.2-forge` 保存本移植版本。推荐将工作树并列放在仓库目录下，避免把一个版本的构建输出混入另一个版本。以下检查命令从 `Work-1.20.1-Forge` 工作树运行。

```powershell
git worktree list
git -C "..\Work-1.18.2-Forge" status
```

从 `Work-1.20.1-Forge` 工作树创建此分支的并列工作树时，先确认分支不存在：

```powershell
git worktree add "..\Work-1.18.2-Forge" -b mc/1.18.2-forge main
```

对于已存在的分支，使用 `git worktree add <路径> <分支名>`。在工作树内执行 Git 命令只会操作该工作树当前分支。提交前确认 `git branch --show-current` 和 `git status`。

## 发布检查

1. 确认分支、游戏版本、Forge 与 CC:Tweaked 版本。
2. 更新 `gradle.properties`、`mods.toml`、README 和更新日志中的版本号。
3. 运行 `build` 与 `selfTest`，再按需要启动客户端和服务端。
4. 检查 `build/libs` 中产物的 `META-INF/mods.toml`、依赖范围和 JAR 内容。
5. 将对应 JAR 与源码发布到项目的发行页，并保留 MIT 许可证及版权声明。

## 许可证

项目采用 MIT License，见 [LICENSE](LICENSE)。来源和第三方依赖说明见 [NOTICE.md](NOTICE.md)。
