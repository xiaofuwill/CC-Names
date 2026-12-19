# 更新日志

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/) 的格式。

## [Unreleased]

### Added

- 移植到 Minecraft 1.18.2、Forge 40.3.0、CC:Tweaked 1.101.3 和 Java 17。
- 保留附近标签、准星详情、有线外设名称同步、电脑与海龟供电状态以及 F8 显示模式。
- 添加覆盖布局、电源状态、封包往返、旧快照兼容和边界条件的 `selfTest`。

### Changed

- 当前开发版本标记为 `1.0.2+1.18.2-1.101.3`，末尾版本号对应 CC:Tweaked。
- 使用 Gradle Wrapper 与 LegacyForge 插件构建，并从 CC:Tweaked Maven 仓库解析依赖。
- 更新 README、构建说明与分支工作树说明。

### Removed

- 从 1.18.2 分支移除仅适用于 1.20.1 的旧发布文件和开发脚本，这些内容仍保留在 `main` 分支。
