# Pet Home 

[English](README.md) | [简体中文](README-CN.md)

本模组是 [Domestication Innovation（驯养革新）](https://modrinth.com/mod/domestication-innovation)的非官方高版本重制版（原模组似乎已停止维护），包含优化、新内容与重写。它与原模组并不完全相同，原模组的新功能不保证全部移植。


相关链接：[原版 CurseForge](https://www.curseforge.com/minecraft/mc-mods/domestication-innovation) | [原版 Modrinth](https://modrinth.com/mod/domestication-innovation)

## 简介

Pet Home 的创建只有一个目标：让 Minecraft 中可驯服的生物不仅有用、有趣，更让"驯服生物"成为一种值得选择的玩法——大幅改进驯服生物的行为方式与世界的交互。我们不仅扩展了原版中可驯服的生物种类，还修复了这些生物的诸多问题，新增了大量提升驯服体验的物品与方块，并引入了全新的**宠物附魔系统**。这些改动对原版生物和其他模组新增的可驯服生物同样生效。

安装本模组后，你的宠物再也不用宅在家里看戏——它们可以放心地陪你战斗、探索，不必担心永久失去它们，也不必担心它们被其他生物或模组宠物完全碾压。

## 功能列表

- 新增可附魔的项圈。
- 不同的附魔项圈赋予宠物不同的能力。
- 玩家不会伤害宠物和幼年生物。
- 新增出售附魔与宠物物品的村民。

## 功能总览

### 更多可驯服生物
- 现在可以驯服**美西螈 / 狐狸 / 青蛙 / 马**（每种都可在配置中开关）。
  - **美西螈** — 喂**热带鱼桶**（或**热带鱼**）；4 次尝试中约 3 次成功。
  - **狐狸** — 给两只狐狸喂**甜浆果**使其繁殖：生下的幼狐就是驯服的。
  - **青蛙** — 喂**蜘蛛眼**（物品标签 `pet_home:tame_frogs_with`）；4 次尝试中约 3 次成功。
  - **兔子** — 喂**干草块**；2 次尝试中约 1 次成功。
  - **马 / 驴 / 骡 / 羊驼** — 按原版方式驯服（反复骑乘直到不再把你甩下）；本模组让它们成为可戴项圈附魔、睡宠物床、听指令的完整宠物。
- 给已驯服的兔子喂**阴恶胡萝卜**可将其变为杀手兔。
- 转换链：给马喂**烂苹果**变成**僵尸马**，再喂**阴恶胡萝卜**变成**骷髅马**。
- 宠物支持**三态指令**（坐下 / 跟随 / 自由活动）；**指挥鼓**方块可以把指令广播给周围你的所有宠物（支持红石触发）。

### 宠物项圈与 43 种宠物附魔
合成**项圈**给宠物戴上，再对宠物使用宠物附魔书即可附加附魔。43 种宠物附魔包括：

- **战斗类**：连锁闪电、冲击波、暗影之手、心理墙、磁性、类吸血鬼、冰霜利齿、幻影移形、麻痹、混乱之脑、暴力、平摊、恐吓
- **生存类**：额外生命、稳固、防火、免疫屏障、偏转、火焰保护、抗毒、冒泡、虚空之云、全面召回、生命虹吸、治疗之息、恢复生命、两栖化
- **实用类**：瞬速行者、夜视、物品栏关联、经验转移、矿物之味、群集、贪吃、洞察、爆炸无效、魅力、唱片播放员、安静、连接传送
- **诅咒类**：枯萎诅咒、恶名诅咒、变小诅咒

### 物品与方块
- **宠物床**（16 种颜色）：宠物的家，记住它们归宿的位置。
- **迷途灯笼**：走远或被卸载的宠物会被传送回灯笼旁边。
- **羽毛钓竿**：用法类似钓竿，但可以把宠物"钓"回身边。
- **捕网 / 捕网发射器**：捕捉生物并放到你想放的地方；发射器的捕捉模式需要消耗一个空捕网。
- **契约**：转让宠物的主人关系（放生已独立为**自由之铃**）。
- **自由之铃**：二次确认后放生自己的宠物，并同步清理罗盘档案。
- **宠物指南针**：查看所有宠物的档案、状态与坐标，支持召唤宠物或传送到宠物身旁。
- **宠物哨子**：一键批量召回你的宠物。
- **指挥鼓**：向附近的宠物广播坐下 / 跟随 / 自由活动指令，支持红石控制。
- **烂苹果 / 阴恶胡萝卜**：生物转换物品，见上文。

### 驯兽师村民
全新村民职业，共 5 个等级，出售宠物附魔书与宠物物品（本模组的附魔书由驯兽师出售，而不是图书匠）。

### 友好保护系统
主人不能伤害自己的宠物、宠物之间不能互相伤害、幼年生物受保护、尊重队伍规则——每条规则都是独立的配置项，还提供可配置的物品/生物黑白名单。

### 兼容性
- [Jade](https://modrinth.com/mod/jade)：在提示框中显示宠物的主人 / 指令信息。
- [车万女仆 Touhou Little Maid](https://www.curseforge.com/minecraft/mc-mods/touhou-little-maid) 联动。

### 配置
- 游戏内完整设置界面（模组列表"配置"按钮或 `/pet_home_config` 命令，Fabric 26.3 支持该命令），或手动编辑 `config/pet_home.toml`（NeoForge 26.3 为 `config/pet_home-common.toml`）。
- 本模组维护 **Fabric 1.20.1 / 1.21.1 / 26.1.2 / 26.3, Forge 1.20.1, NeoForge 1.21.1 / 26.1.2 / 26.3** 版本，保持一致的核心功能。

## 与原模组的区别
- 移除 Citadel 依赖，不再需要安装 Citadel
- 全新的友好保护（友军伤害）系统
  ![friendly fire](https://cdn.modrinth.com/data/cached_images/029b2f2060ef7b4134e149e60920eaafde7a5c1b_0.webp)
- [Jade](https://modrinth.com/mod/jade) 集成与[车万女仆](https://modrinth.com/mod/touhou-little-maid)集成
- 全新的设置界面
  ![config screen](https://cdn.modrinth.com/data/cached_images/1333f626af50bfd15233076c8b0e9c1a29e4ea1b_0.webp)
- 7 本新的附魔书
- 模组附魔书由驯兽师出售而不是图书匠

## 26.3 分支优化与维护说明

- 罗盘与迷途灯笼改用模组自有的短期超时区块票据，不再修改原版永久 `/forceload`。
- 移除客户端回写整份宠物数据的网络通道，统一使用 NeoForge 服务端同步附件。
- 新增服务端 GameTest 回归测试，覆盖宠物档案、归属校验、短期票据、宠物床维度兼容、友伤保护、附魔缓存与损坏数据容错。
- 修复放生档案残留、马匹解除主人失败、跨维度灯笼召回判定、变小诅咒缓存别名冲突，并优化普通生物每 tick 附魔检查开销。
- 捕网和发射器共用捕捉与释放检查。手持捕网直接在原槽位替换，释放失败会保留生物球。投射物可读取旧存档的 `itemNbt`，新存档只保存一份物品数据。

### 本地构建与验证

[开发架构与存档兼容说明](docs/architecture.md) · [更新记录](CHANGELOG.md)

使用 JDK 25，在仓库根目录运行以下命令。Windows 下将 `./gradlew` 换成 `gradlew.bat`。

按加载器从 `neoforge/build/libs/` 或 `fabric/build/libs/` 选择一个安装包。Fabric 需要 Loader 0.20.1 和 Fabric API 0.169.4+26.3。旧存档请在同一加载器下升级并提前备份。详见[版本与构建矩阵](docs/build-matrix.md)。

| 命令 | 用途 |
| --- | --- |
| `./gradlew :common:test` | 运行 JUnit 快速测试，覆盖主人索引、召回队列和罗盘确认状态 |
| `./gradlew clean build` | 构建 Minecraft 26.3、NeoForge 26.3.0.119 的模组，输出到 `neoforge/build/libs/` |
| `./gradlew --no-configuration-cache -PenableFabric=true :fabric:build :fabric:runGameTest` | 构建 Fabric 26.3 并验证专服 |
| `./gradlew :neoforge:runGameTestServer` | 在独立测试世界运行服务端回归测试 |
| `./gradlew :neoforge:runClient` | 启动开发客户端，检查界面和渲染 |
| `./gradlew :neoforge:runData` | 更新配方、战利品、标签、语言与模型资源 |

修改数据生成器后先运行 `runData`，再构建。将 `common/src/generated/resources/` 下的新增和修改文件与源码一起提交，排除 `.cache/`。

## 游戏截图
![has petbed](https://cdn.modrinth.com/data/cached_images/ec137249f938c6170a7cc6fa85d66d76339d44d4.png)
![hand](https://cdn.modrinth.com/data/cached_images/ad532a01c32a3ae172bcd7bf4776fc376e212502.png)
![sonic boom](https://cdn.modrinth.com/data/cached_images/7d7f37f8120281c14b6aeec0da54334fc015bbb9.jpeg)
