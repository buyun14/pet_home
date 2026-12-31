# Pet Home

[English](README.md) · 简体中文 · [玩家图鉴](docs/guide.md) · [更新记录](CHANGELOG.md)

Pet Home 为 Minecraft 增加了可驯服的生物、宠物附魔和照料工具。你可以让宠物陪你战斗、探矿、收集物品，或用宠物床为它们设置重生地点。

本模组是 [Domestication Innovation（驯养革新）](https://modrinth.com/mod/domestication-innovation) 的非官方重制版，玩法与原作有所不同。[原作 CurseForge 页面](https://www.curseforge.com/minecraft/mc-mods/domestication-innovation)

## 玩法

### 驯服与转化

- **美西螈** — 喂**热带鱼桶**或**热带鱼**，每次有 75% 的概率成功。
- **狐狸** — 给两只狐狸喂**甜浆果**繁殖，幼狐出生时即已驯服。
- **青蛙** — 喂**蜘蛛眼**（物品标签 `pet_home:tame_frogs_with`），每次有 75% 的概率成功。
- **兔子** — 喂**干草块**，每次有 50% 的概率成功。
- **马 / 驴 / 骡 / 羊驼** — 反复骑乘直至驯服。驯服后可佩戴附魔项圈、使用宠物床并听从指令。
- 给自己驯服的兔子喂**阴恶胡萝卜**可将其变为杀手兔。
- 给普通马喂**烂苹果**可将它变成**僵尸马**，再喂**阴恶胡萝卜**可将它变成**骷髅马**。有主马匹只能由主人转化。
- 宠物支持坐下、跟随和自由活动三种指令。**指挥鼓**可向附近的自家宠物广播指令，也可用红石触发。

### 附魔与装备

给宠物戴上附魔项圈标签，可以让它在战斗中保护自己、帮你寻找矿石，或把捡到的物品放进你的背包。直接使用宠物附魔书会替换宠物已有的附魔。

[查看附魔效果与冲突](docs/guide.md#宠物附魔) · [道具与方块](docs/guide.md#道具与方块) · [驯兽师交易](docs/guide.md#驯兽师) · [生物球捕获范围](docs/guide.md#生物球)

## 配置与兼容性

可以分别设置主人和宠物之间的友伤保护、幼年生物保护与队伍规则，并为特定物品和生物设置例外。

| 26.3 加载器 | 游戏内设置 | 配置文件 |
| --- | --- | --- |
| NeoForge | 模组列表中的配置按钮 | `config/pet_home-common.toml` |
| Fabric | `/pet_home_config` | `config/pet_home.toml` |

Pet Home 无需安装 Citadel。支持 [Jade](https://modrinth.com/mod/jade) 显示宠物主人与当前指令，以及[车万女仆](https://modrinth.com/mod/touhou-little-maid)联动。其他版本请参阅[构建矩阵](docs/build-matrix.md)。

## 本地构建与验证

[开发架构与存档兼容说明](docs/architecture.md) · [更新记录](CHANGELOG.md)

使用 JDK 25，在仓库根目录运行以下命令。Windows 下将 `./gradlew` 换成 `gradlew.bat`。

按加载器从 `neoforge/build/libs/` 或 `fabric/build/libs/` 选择一个安装包。Fabric 需要 Loader 0.20.1 和 Fabric API 0.169.4+26.3。旧存档请在同一加载器下升级并提前备份。

| 命令 | 用途 |
| --- | --- |
| `./gradlew :common:test` | 运行 JUnit 快速测试，覆盖主人索引、召回队列和罗盘确认状态 |
| `./gradlew clean build` | 构建 Minecraft 26.3、NeoForge 26.3.0.119 的模组，输出到 `neoforge/build/libs/` |
| `./gradlew --no-configuration-cache -PenableFabric=true :fabric:build :fabric:runGameTest` | 构建 Fabric 26.3 并验证专服 |
| `./gradlew :neoforge:runGameTestServer` | 在独立测试世界运行服务端回归测试 |
| `./gradlew :neoforge:runClient` | 启动开发客户端，检查界面和渲染 |
| `./gradlew :neoforge:runData` | 更新配方、战利品、标签、语言与模型资源 |

修改数据生成器后先运行 `runData`，再构建。将 `common/src/generated/resources/` 下的新增和修改文件与源码一起提交，排除 `.cache/`。

运行 `python scripts/build_catalog.py` 更新玩家图鉴。结构化数据和冲突矩阵输出到 `build/guide/`。

## 游戏截图

![friendly fire](https://cdn.modrinth.com/data/cached_images/029b2f2060ef7b4134e149e60920eaafde7a5c1b_0.webp)
![config screen](https://cdn.modrinth.com/data/cached_images/1333f626af50bfd15233076c8b0e9c1a29e4ea1b_0.webp)
![has petbed](https://cdn.modrinth.com/data/cached_images/ec137249f938c6170a7cc6fa85d66d76339d44d4.png)
![hand](https://cdn.modrinth.com/data/cached_images/ad532a01c32a3ae172bcd7bf4776fc376e212502.png)
![sonic boom](https://cdn.modrinth.com/data/cached_images/7d7f37f8120281c14b6aeec0da54334fc015bbb9.jpeg)
