# Pet Home 26.3 开发说明

当前分支保留 `:pet-home` 单模块。共享代码可以依赖 Minecraft，客户端类和 NeoForge 事件各有明确入口。

## 修改功能时从哪里开始

| 功能 | 主要入口 | 约束 |
| --- | --- | --- |
| 注册对象和资源键 | `registry/`、`lang/`、`loot/` | 运行时不导入 `datagen`。附魔、交易生成分别在 `EnchantmentBootstrap` 和 `VillagerTradeBootstrap` |
| 实体身份 | `pet/identity/PetIdentity` | 只读查询用 `getPetId`。收存前调用 `PetLifecycleService.beforeCapture`，保证序列化结果包含永久身份 |
| 转让、放生、死亡及收存 | `pet/lifecycle/PetLifecycleService` | 事件和物品负责交互、确认与物品消耗。档案变更由服务端执行 |
| 宠物床 | `pet/lifecycle/PetRespawnService` | 复活成功才消费请求。拆床走取消路径，仅清理已无请求的死亡档案 |
| 存档与索引 | `storage/PHWorldData` | 通过写入方法替换不可变的 `PetRecord` 快照，同时维护索引和脏标记 |
| 罗盘 | `compass/CompassService` | 检查手持物品、归属和配置。先由 `PetRecordMaintenance` 核实旧档及容器位置，再由 `CompassQuery` 只读生成列表 |
| 召回 | `recall/PetRecallService`、`RecallQueue`、`ChunkLoader` | 罗盘与哨子共享移动逻辑。执行前重新校验目标与主人，哨子保留独立开关语义 |
| 客户端 | `client/PetHomeModClient`、`client/ClientModEvents` | 通过 `ClientHooks` 处理共享代码的客户端调用。罗盘接收处理器只在客户端注册 |

## 存档约定

- 继续通过主世界的 `pet_home:pet_home_world_data` 保存 `PetRecords`、`RespawnList`、`LanternList`。各维度共用同一份数据。
- 宠物附件中的 `PetHomeData.PetId` 是永久 UUID 字符串。档案中的 `entityUuid` 用于定位当前实体，`ballUuid` 用于定位收存容器。不要把这些标识相互替换。
- 缺少 `inBall`、`ballUuid`、`ballKind` 时分别采用 `false`、空字符串、`recall`。旧灯笼请求缺少 `Dimension` 时使用主世界。宠物床同时接受维度 ID 与旧的 `ResourceKey.toString()`。
- 主人、床坐标和复活实体 UUID 索引由存档内容重建。临时召回队列仅属于当前主世界，读档时为空。只有宠物床和灯笼的持久请求会跨重启保留。

## 本地验证

使用 JDK 25 编译。NeoForge 下载游戏资源的任务还会查找 JDK 21。如果 Gradle 没有识别本机已安装的 JDK 21，可在调用时传入 `"-Porg.gradle.java.installations.paths=<JDK 21 目录>"`。

```powershell
.\gradlew.bat :pet-home:test
.\gradlew.bat :pet-home:runData
git status --short -- pet-home/src/generated
.\gradlew.bat clean build :pet-home:runGameTestServer
```

`SaveCompatibilityTests` 使用独立编写的旧格式 NBT，验证缺省字段、未知实体数据、存档键和读写一致性。修改持久化格式时保留旧样本。服务端测试还覆盖实体收放、复活、转让和罗盘权限。改动界面或渲染后另用 `:pet-home:runClient` 检查。
