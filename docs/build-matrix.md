# 分支与构建矩阵

26.3 在 `26.3-neoforge` 统一开发，沿用现有默认分支名。两个加载器的功能和资源在同一提交中验证。新功能优先落到共享层。仅对受影响的旧版本回移修复，在对应维护分支单独提交并验证，避免跨版本整体合并注册表或存档代码。

| Minecraft | 分支 | 加载器 | Java 目标 | Gradle 任务 |
| --- | --- | --- | --- | --- |
| 26.3 | `26.3-neoforge` | NeoForge | 25 | `clean build :neoforge:runGameTestServer` |
| 26.3 | `26.3-neoforge` | Fabric | 25 | `-PenableFabric=true :common:test :fabric:build :fabric:runGameTest` |
| 26.1.2 | `26.1.2-neoforge` | NeoForge | 25 | `:pet-home:build` |
| 26.1.2 | `26.1.2-fabric` | Fabric | 25 | `:pet-home:build` |
| 1.21.1 | `1.21.1-neoforge` | NeoForge | 21 | `:pet-home:build` |
| 1.21.1 | `1.21.1-fabric` | Fabric | 21 | `:pet-home:build` |
| 1.20.1 | `1.20.1-forge` | Forge | 17 | `:pet-home:build` |
| 1.20.1 | `1.20.1-fabric` | Fabric | 17 | `:pet-home:build` |

## 运行方式

- 主线推送和针对主线的 PR 自动并行构建两个 26.3 安装包。NeoForge 额外检查重新生成数据后工作树是否干净。两端都运行专服回归，核对玩家图鉴和生物球候选列表，并通过 `scripts/verify_mod.py` 检查元数据、共享资源、各语言的翻译键与占位符、Mixin 类、测试代码泄漏和加载器隔离。
- 在主线的 GitHub Actions 中选择 **Build → Run workflow**，勾选 `maintenance` 可额外检出六条远端维护分支的最新提交。各任务使用自己的 Wrapper 和独立工作区，产物按版本与加载器归档。先推送各维护分支的构建修复，远端任务才能使用这些提交。工作流只构建和上传 Actions 产物，不发布版本。
- 本机可用 `git worktree add ../pet-home-121-fabric 1.21.1-fabric` 在单独目录验证某条维护分支。进入目录后使用 JDK 25 运行 `.\gradlew.bat --no-configuration-cache :pet-home:build`，按需安装 JDK 17、21 供工具链选择。产物位于 `pet-home/build/libs/`，跳过源码包。代理配置放在用户级 Gradle 配置中。
- 26.3 的客户端测试需要图形环境，命令和同加载器升级注意事项见 [架构说明](architecture.md)。
