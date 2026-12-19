# 更新日志

## 1.0.2+1.18.2-cc-tweaked-1.101.3 — 移植分支

- 移植目标为 Minecraft 1.18.2、Forge 40.3.0、CC:Tweaked 1.101.3 和 Java 17。
- 将 1.20.1 源码使用的游戏、Forge 与 CC:Tweaked API 替换为 1.18.2 对应实现。
- 保留附近标签、准星详情、有线外设名称同步、电脑与海龟供电状态以及 F8 显示模式。
- 改用 Gradle Wrapper 与 LegacyForge 开发插件构建，并从 CC:Tweaked 官方 Maven 仓库解析依赖。
- 增加针对布局、电源状态、封包往返、旧快照兼容和边界条件的 `selfTest`。
- 运行 Forge 开发客户端加载检查。完整构建及服务端验证状态见 [DEVELOPMENT.md](DEVELOPMENT.md)。

原 1.20.1 Forge 分支的发行历史与文件保留在 `main` 分支。
