# CC Names: Diffusion

CC Names: Diffusion 是 CC Names 的移植版本，为附近的 CC:Tweaked 电脑、海龟和有线调制解调器显示编号、外设名称与供电状态。

## 当前分支

| 分支 | 游戏版本 | 加载器 | CC:Tweaked | Java |
| --- | --- | --- | --- | --- |
| `main` | Minecraft 1.20.1 | Forge | 1.120.0 或 1.120.2 | 17 |
| `mc/1.18.2-forge` | Minecraft 1.18.2 | Forge 40.3.0 | 1.101.3 | 17 |

本工作树对应 `mc/1.18.2-forge`。每个版本使用独立的 Git worktree，共用同一个仓库和对象库。这样可以同时打开不同版本的源码，提交仍各自落在当前分支。

```powershell
git worktree list
git worktree add "..\Work-1.18.2-Forge" -b mc/1.18.2-forge main
```

以上创建命令从 `Work-1.20.1-Forge` 工作树执行。如果分支已存在，省略 `-b` 并直接指定分支。移除工作树前请先提交或妥善保存未提交改动，然后运行 `git worktree remove <路径>`。不要在两个工作树中同时检出同一个分支。

## 功能

- F8 在附近标签、仅准星详情和关闭之间切换。
- 显示电脑和海龟的编号及供电状态。
- 显示已连接有线外设的本地名称，并支持准星查看完整名称。
- 只扫描玩家附近已加载区块，不为显示标签加载新区块。
- 单人和多人环境使用同一频道同步附近的有线外设名称与海龟状态。

## 构建与验证

需要 JDK 17 或兼容版本。首次构建需要网络以下载 Minecraft Forge、Gradle 插件及 CC:Tweaked 依赖。CC:Tweaked 从其官方 Maven 仓库取得，仓库不保存第三方 JAR。

```powershell
.\gradlew.bat build
.\gradlew.bat selfTest
```

构建产物位于 `build/libs/cc-names-diffusion-1.0.2+1.18.2-1.101.3.jar`，文件名末尾标注其适配的 CC:Tweaked 版本。JAR 包含 MIT 许可证文本。可用以下任务启动 Forge 开发客户端或服务端：

```powershell
.\gradlew.bat runClient
.\gradlew.bat runServer
```

`selfTest` 覆盖标签投影与布局、电源状态、六面有线调制解调器、网络封包往返、旧快照读取和输入边界。构建及自动化测试通过不代表标签已在真实世界中完成完整的视觉与多人游戏验收，详细记录见 [DEVELOPMENT.md](DEVELOPMENT.md)。

## 目录

- `src/main/java/ccnames` 保存 1.18.2 移植源码。
- `src/main/resources` 保存 Forge 元数据和语言资源。
- `tests/ccnames` 保存自动化检查。
- `docs/PROTOCOL.md` 说明客户端与服务端使用的快照格式。
- `DEVELOPMENT.md` 记录开发环境、验证状态和发布流程。
- `LICENSE` 保存 MIT 许可证文本。README 中的来源说明及原项目链接记录移植来源。

## 来源与许可证

项目名称为 **CC Names: Diffusion**。此分支移植自原项目 **CC Names**。仓库所有者说明，开始移植前已取得原作者的明确同意。原 MIT 许可证及版权声明保留在 [LICENSE](LICENSE) 中，分发时也应一并保留。

本项目与 Minecraft、Forge、CC:Tweaked 没有隶属或官方背书关系。依赖项受其各自许可证约束。

仓库地址为 [HsMourait/CC-Names-Diffusion](https://github.com/HsMourait/CC-Names-Diffusion)。原仓库地址为 [xiaofuwill/CC-Names](https://github.com/xiaofuwill/CC-Names)。
