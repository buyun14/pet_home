# Pet Home 26.3 开发说明

安装时只使用 `neoforge/build/libs/` 下的模组 JAR。当前分支支持 Minecraft 26.3 和 NeoForge 26.3.0.119。

## 模块边界

- `:common` 通过 NeoForm 26.3-1 独立编译，可以使用原版 Minecraft 类型。宠物身份、生命周期、存档、罗盘协议、召回、附魔、交互、实体、物品与方块都在此模块。共享代码不引用 NeoForge、Mixin、可选模组或 Minecraft 客户端类。
- `:neoforge` 负责模组入口、注册、事件订阅、配置文件、网络派发、附件序列化、Mixin、客户端渲染、模组兼容、数据生成与 GameTest。平台编译任务用 NeoForge 的游戏类重新编译同一份共享源码，开发运行和发布都只需加载一个模组。
- `common/src/main/resources` 存放通用资源，`common/src/generated/resources` 是数据生成器的统一输出目录。含 NeoForge 条件的 `data/*/loot_modifiers/` 只进入平台 JAR。模组元数据、访问转换器和 Mixin 配置保留在 `neoforge`。

### 平台调用约定

`PetHomeMod` 在注册前安装一次 `NeoForgePlatform`。平台服务无世界和实体引用，配置读取反映当前已加载的值。添加新加载器时需要实现以下接口，并在注册前完成安装。

| 接口 | 职责 |
| --- | --- |
| `PlatformServices` | 绑定平台实现、查询已加载的模组 |
| `PlatformRegistry` | 在注册完成后通过已有句柄获取对象，不在 Tick 中按字符串查询 |
| `PlatformConfig` | 读取生效配置。沿用 `pet_home-common.toml` 和原有键及默认值 |
| `PlatformPetData` | 读写宠物数据、计时器、运行期缓存和同步序列化器 |
| `PlatformNetwork` | 服务端向玩家发包。客户端上行由 `ClientHooks` 处理。四个罗盘载荷沿用原 ID 和字节格式 |
| `PlatformChunkTickets` | 续期 `pet_home:pet_recall` 短期票据，保留原半径与超时 |
| `PlatformEntityHooks` | 对接实体转化事件和兔子、箭矢访问器 |

平台事件调用 `pet/PetTicks` 推进实体与世界逻辑，停服时清理跟随队列、项圈窗口和放生确认。捕网掉落与巨泡骑乘由 NeoForge 子类接入对应回调。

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
| 附魔读写 | `enchantment/PetEnchantmentService`、`PetEnchantmentAttributes` | 整表替换一次，更新属性。旧调用仍可通过 `TameableUtils` 访问 |
| 实体交互 | `interaction/PetInteractionService` | 捕网优先，其次是喂食和装备、契约和铃铛、兔子、转化。返回 `PASS` 时保留原版处理 |
| 伤害 | `server/event/EntityHurtHandler`、`enchantment/combat/` | 友伤保护先于防御。防御取消事件后跳过攻击效果。伤害计算前后分别处理暴力和受击反馈 |
| 周期效果 | `enchantment/tick/PetTickPlan`、`ExperienceTransfer`、`TetheredTeleport` | 实体效果只遍历已装备的主动附魔。玩家附近的经验球按维度处理，跨维度跟随队列只由主世界处理 |
| 客户端 | `client/PetHomeModClient`、`client/ClientModEvents` | 通过 `ClientHooks` 处理共享代码的客户端调用。罗盘接收处理器只在客户端注册 |

## 存档约定

- `PetHomeData.StoredPetEnchantments` 的条目沿用字符串 `id` 和短整型 `lvl`。保留 `HasPetCollar`、`CollarSwapCooldown` 以及属性修饰符 ID。物品上的附魔书优先读取 `STORED_ENCHANTMENTS`，为空时兼容旧的 `ENCHANTMENTS`。
- 继续通过主世界的 `pet_home:pet_home_world_data` 保存 `PetRecords`、`RespawnList`、`LanternList`。各维度共用同一份数据。
- 宠物附件中的 `PetHomeData.PetId` 是永久 UUID 字符串。档案中的 `entityUuid` 用于定位当前实体，`ballUuid` 用于定位收存容器。不要把这些标识相互替换。
- 缺少 `inBall`、`ballUuid`、`ballKind` 时分别采用 `false`、空字符串、`recall`。旧灯笼请求缺少 `Dimension` 时使用主世界。宠物床同时接受维度 ID 与旧的 `ResourceKey.toString()`。
- 主人、床坐标和复活实体 UUID 索引由存档内容重建。临时召回队列仅属于当前主世界，读档时为空。只有宠物床和灯笼的持久请求会跨重启保留。

## 扩展附魔与事件

- 仅属性型附魔放在属性结算中。需要逐 Tick 运行时，在 `PetTickPlan.ORDER` 中按生存、辅助、战斗、控制顺序绑定效果。先检查端侧与触发间隔，再查找主人、实体或方块。
- `PetEnchantCache` 和执行清单仅存在于运行期。读取附件时不要原地改动 NBT。单个冷却更新通过 `PetDataSync.setTimer` 复用只读附魔列表，修改附魔必须整表替换。列表内容变化才重建清单。换项圈后暂停效果 5 Tick，罗盘档案仍每 20 Tick 错峰刷新。
- 经验转移每 10 Tick 按当前维度玩家附近的宠物去重。临时集合只用于本轮处理。不要为查找宠物主动加载区块。
- 物品处理器在服务端修改实体与物品。契约受让、野兔驯服各自校验资格。马匹转化保留永久 `PetId`，生成新的实体 UUID，成功加入世界后才移除原马。

## 本地验证

使用 JDK 25 编译。NeoForge 下载游戏资源的任务还会查找 JDK 21。如果 Gradle 没有识别本机已安装的 JDK 21，可在调用时传入 `"-Porg.gradle.java.installations.paths=<JDK 21 目录>"`。

```powershell
.\gradlew.bat :common:test
.\gradlew.bat :neoforge:runData
git status --short -- common/src/generated
.\gradlew.bat clean build :neoforge:runGameTestServer
```

`SaveCompatibilityTests` 使用独立编写的旧格式 NBT，验证缺省字段、未知实体数据、存档键和读写一致性。修改持久化格式时保留旧样本。服务端测试还覆盖实体收放、复活、转让和罗盘权限。改动界面或渲染后另用 `:neoforge:runClient` 检查。

`EnchantmentGameTests` 检查旧附魔条目、属性、冷却和攻防顺序。`InteractionGameTests` 通过模拟玩家手持物品验证附魔书、项圈、契约、二次放生，并在马匹转化时模拟其他模组取消新实体生成。

`PlatformGameTests` 检查旧计时器迁移、未知字段保留、缓存不落盘、掉落捕网保护、巨泡骑乘姿势和罗盘网络编解码。更改平台接口后同时运行共享模块测试与服务端回归测试。
