# Pet Home 26.3 开发说明

26.3 的两个加载器共用当前分支。按加载器从 `neoforge/build/libs/` 或 `fabric/build/libs/` 选择一个 JAR，客户端与服务器保持一致。Fabric 需要 Fabric Loader 0.20.1 和 Fabric API 0.169.4+26.3，NeoForge 构建基于 26.3.0.119。多版本维护规则见 [构建矩阵](build-matrix.md)。

## 模块边界

- `common/src/main/java` 通过 NeoForm 26.3-1 独立编译，包含宠物身份、生命周期、存档、罗盘协议、召回、附魔、交互、实体、物品与方块。这里不引用加载器、Mixin、可选模组或 Minecraft 客户端类。
- `common/src/loader/java` 由两端各自编译，存放共用的 Mixin、渲染、村庄结构、战利品类型和可选联动。依赖平台类路径的代码留在这一层。各端的 Mixin 清单分别维护。横扫判定在 NeoForge 五参重载和 Fabric 原版四参方法中各自注入。
- `:neoforge` 和 `:fabric` 各自提供注册、事件、配置、网络、附件、客户端入口和 GameTest。两端分别将上述源码编入单个安装包。`-PenableFabric=true` 启用 Loom，普通 NeoForge 构建不解析 Fabric 依赖。
- `common/src/main/resources` 和 `common/src/generated/resources` 是两端共用的资源目录。数据生成统一运行 `:neoforge:runData`，含 NeoForge 条件的 `data/*/loot_modifiers/` 只进入 NeoForge 包。Fabric 使用原生战利品表回调。

### 平台调用约定

`PetHomeMod` 在注册前安装一次 `NeoForgePlatform` 或 `FabricPlatform`。平台服务无世界和实体引用，配置读取反映当前已加载的值。添加新加载器时需要实现以下接口，并在注册前完成安装。

| 接口 | 职责 |
| --- | --- |
| `PlatformServices` | 绑定平台实现、查询已加载的模组 |
| `PlatformRegistry` | 在注册完成后通过已有句柄获取对象，不在 Tick 中按字符串查询 |
| `PlatformConfig` | 读取生效配置。NeoForge 使用 `pet_home-common.toml`，Fabric 沿用 `pet_home.toml` |
| `PlatformPetData` | 读写宠物数据、计时器、运行期缓存和同步序列化器 |
| `PlatformNetwork` | 服务端向玩家发包。客户端上行由 `ClientHooks` 处理。四个罗盘载荷沿用原 ID 和字节格式 |
| `PlatformChunkTickets` | 续期 `pet_home:pet_recall` 短期票据，保留原半径与超时 |
| `PlatformEntityHooks` | 对接实体转化事件和兔子、箭矢访问器 |

平台事件调用 `pet/PetTicks` 推进实体与世界逻辑，停服时清理跟随队列、项圈窗口和放生确认。Fabric 通过 `Mob.tick` 处理正在更新的生物，按实体 ID 错峰刷新宠物档案。世界队列只在对应的 `END_LEVEL_TICK` 回调推进。捕网保护走掉落物自身回调，无需另行收集全世界的实体。

### 旧存档边界

保留 `pet_home:pet_home_world_data` 和三个列表字段。Fabric 保留历史的 `pet_home:pet_compass_target` 组件、捕网数据和 `fabric:attachments` 内的附件 ID。实体进入服务端世界后，旧 `PetHealingAuraTime` 和 `PetFrozenTime` 迁入各自的整数附件。已有的整数值优先。未知字段保留，附魔缓存不写盘。NeoForge 继续使用原有 `neoforge:attachments` 包装和 `PetHomeData` 子键。

兼容目标为同加载器升级。两端附件外层格式不同，直接更换加载器可能丢失实体附件。升级前保留整份世界和配置备份，用副本核对宠物归属、捕网、床与罗盘。回退时恢复成套备份。

## 修改功能时从哪里开始

| 功能 | 主要入口 | 约束 |
| --- | --- | --- |
| 注册对象和资源键 | `registry/`、`lang/`、`loot/` | 运行时不导入 `datagen`。附魔、交易生成分别在 `EnchantmentBootstrap` 和 `VillagerTradeBootstrap` |
| 实体身份 | `pet/identity/PetIdentity` | 只读查询用 `getPetId`。收存前调用 `PetLifecycleService.beforeCapture`，保证序列化结果包含永久身份 |
| 转让、放生、死亡及收存 | `pet/lifecycle/PetLifecycleService` | 事件和物品负责交互、确认与物品消耗。档案变更由服务端执行 |
| 住所与复活 | `pet/PetResidence`、`pet/lifecycle/PetRespawnService` | 实体附件保存床位，关闭复活仍可登记住所。复活成功后消费请求，拆床仅清理已无请求的死亡档案 |
| 存档与索引 | `storage/PHWorldData` | 通过写入方法替换不可变的 `PetRecord` 快照，同时维护索引和脏标记 |
| 罗盘 | `compass/CompassService`、`CompassQuery`、`CompassTracking` | 服务端检查手持物、归属和配置，按主人核实档案。筛选在本地完成，追踪仅同步单个目标的变化 |
| 灯笼 | `recall/lantern/LanternService`、`Rescue` | 装卸时按主人登记灯笼。满足停留条件后按宠物床选择最近的可用灯，救援完成前复核归属、指令、床位、方块实例和红石 |
| 召回 | `recall/PetRecallService`、`RecallQueue`、`RecallBudget`、`SafePetPlacement` | 罗盘优先于批量请求，哨子只集合跟随者。所有召回和连接传送共用每刻移动额度及落点检查 |
| 附魔读写 | `enchantment/PetEnchantmentService`、`PetEnchantmentAttributes` | 整表替换一次，更新属性。旧调用仍可通过 `TameableUtils` 访问 |
| 实体交互 | `interaction/PetInteractionService` | 依次处理生物球、转化、喂食与装备、契约与铃铛、兔子指令。返回 `PASS` 时保留原版处理 |
| 伤害 | `server/event/EntityHurtHandler`、`enchantment/combat/` | 友伤保护先于防御。防御取消事件后跳过攻击效果。伤害计算前后分别处理暴力和受击反馈 |
| 周期效果 | `enchantment/tick/PetTickPlan`、`ExperienceTransfer`、`TetheredTeleport` | 实体效果只遍历已装备的主动附魔。玩家附近的经验球按维度处理，跨维度跟随队列只由主世界处理 |
| 客户端 | `client/PetHomeModClient`、`client/ClientModEvents` | 通过 `ClientHooks` 处理共享代码的客户端调用。罗盘接收处理器只在客户端注册 |

## 存档约定

- `PetHomeData.StoredPetEnchantments` 的条目沿用字符串 `id` 和短整型 `lvl`。保留 `HasPetCollar`、`CollarSwapCooldown` 以及属性修饰符 ID。物品上的附魔书优先读取 `STORED_ENCHANTMENTS`，为空时兼容旧的 `ENCHANTMENTS`。
- 继续通过主世界的 `pet_home:pet_home_world_data` 保存 `PetRecords`、`RespawnList`、`LanternList`。各维度共用同一份数据。
- 宠物附件中的 `PetHomeData.PetId` 是永久 UUID 字符串。档案中的 `entityUuid` 用于定位当前实体，`ballUuid` 用于定位收存容器。不要把这些标识相互替换。
- 缺少 `inBall`、`ballUuid`、`ballKind` 时分别采用 `false`、空字符串、`recall`。可选的 `home` 与 `command` 默认无住所快照和未知指令（`-1`），加载宠物时从实体补齐。宠物床兼容维度 ID 与旧的 `ResourceKey.toString()`。
- 旧灯笼请求的 `Dimension` 缺省为主世界，`Paused` 缺省为 `false`。缺少 `PlacerUUID` 的旧灯保持未认领状态。区块加载触发的实体加入事件不会直接清空救援请求。
- 主人、床坐标和实体 UUID 索引从存档重建。复活、走失和手动暂停跨重启保留。追踪、排队、重试计时和票据预算只属于当前服务器会话。

## 召回与服务器负载

主世界统一推进队列。默认哨子只查本维度 128 格内已加载的跟随者。灯笼没有独立 Tick，按在线主人每 10 刻错峰检查，一次最多查看 16 条走失记录。每位主人至多进行一次救援，失败后依次等待 30 秒、2 分钟、10 分钟。手动优先救援不会绕过归属和床位检查。

未加载的来源区块先异步检查地形是否已生成，按维度及区块合并临时票据。默认最多占用 4 个来源，每刻最多开始一次探测、签发一张新票据和执行两次移动。停止续期后票据自动过期。落点仅查询已加载的目标区域，失败时保留宠物。

两端读取相同的召回选项，NeoForge 使用顶层键，Fabric 使用 `[general]`。预设只改动两项罗盘传送开关、哨子范围与加载开关、灯笼跨维度开关和床复活开关。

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
.\gradlew.bat --no-configuration-cache -PenableFabric=true :fabric:build :fabric:runGameTest
.\gradlew.bat --no-configuration-cache -PenableFabric=true -PclientTests=true :fabric:runClientGameTest
python scripts/verify_mod.py neoforge
python scripts/verify_mod.py fabric
```

`SaveCompatibilityTests` 使用独立编写的旧格式 NBT，验证缺省字段、未知实体数据、存档键和读写一致性。修改持久化格式时保留旧样本。服务端测试还覆盖实体收放、复活、转让和罗盘权限。改动界面或渲染后另用 `:neoforge:runClient` 检查。

`common/src/gameTest/java` 的玩法测试由两端各自的测试入口调用。`EnchantmentGameTests` 检查旧附魔条目、属性、冷却和攻防顺序。`InteractionGameTests` 通过模拟玩家手持物品验证附魔书、项圈、契约、二次放生，并在马匹转化时模拟其他模组取消新实体生成。

`PlatformGameTests` 检查旧计时器迁移、未知字段保留、缓存不落盘、掉落捕网保护、巨泡骑乘姿势和罗盘网络编解码。更改平台接口后同时运行共享模块测试与服务端回归测试。

`FabricGameTests` 验证旧附件读写、世界数据落盘重开、宠物归属和捕网、友伤、错峰更新与关键实体注入。`FabricClientTests` 从标题画面打开配置页再返回。它们使用 Loom 的独立测试源集。
