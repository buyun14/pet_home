# Pet Home

English · [简体中文](README-CN.md) · [Player guide in Chinese](docs/guide.md) · [Changelog](CHANGELOG.md)

Pet Home adds new tamable animals, pet enchantments and tools to Minecraft. Bring pets along to fight, find ores and gather items. Give them a pet bed so they have a place to respawn.

This is an unofficial remake of [Domestication Innovation](https://modrinth.com/mod/domestication-innovation). Some features differ from the [original mod](https://www.curseforge.com/minecraft/mc-mods/domestication-innovation).

## Gameplay

### Taming and conversion

- **Axolotl** — Feed it a tropical fish or a bucket of tropical fish for a 75% chance to tame it.
- **Fox** — Breed two foxes with sweet berries to tame their offspring.
- **Frog** — Feed it a spider eye or another item in `pet_home:tame_frogs_with` for a 75% chance to tame it.
- **Rabbit** — Use a hay block for a 50% chance to tame it. Feed your pet rabbit a Sinister Carrot to turn it into a Killer Bunny.
- **Horse, donkey, mule or llama** — Keep mounting until it stops bucking you off. Feed a horse a Rotten Apple to turn it into a zombie horse. A Sinister Carrot turns a zombie horse into a skeleton horse. Only the owner can convert an owned horse.

### Pet enchantments

Equip your pet with an enchanted **Collar Tag**. Applying a pet enchantment book directly replaces existing enchantments. Blazing Shield blocks attacks and can ignite attackers. Fireproof protects against fire and lava.

The [Chinese player guide](docs/guide.md) lists all 43 enchantments, their sources and conflicts.

### Items & blocks
- **Pet Bed** (16 colors): home for your pets, remembers where they belong.
- **Wayward Lantern**: pets that are far away or unloaded will be teleported back next to the lantern.
- **Feather on a Stick**: works like a fishing rod, but reels your pets in.
- **Net / Net Launcher**: capture mobs and release them where you want. The launcher's capture mode consumes an empty Net.
- **Deed of Ownership**: transfers pet ownership (releasing is now done via **Freedom Bell**).
- **Freedom Bell**: release your own pet with double-click confirmation.
- **Pet Compass**: view all of your pets, their status and coordinates, and recall or teleport to them.
- **Whistle**: batch-recall your pets to your side.
- **Command Drum**: broadcasts sit / follow / wander to nearby pets, redstone controllable.
- **Rotten Apple / Sinister Carrot**: mob conversion items, see above.

### Animal Tamer villager
Animal Tamers offer pet supplies and random pet enchantment books across five trade levels.

## Configuration and compatibility

Configure protection for owners, pets, young animals and teammates independently. You can also set exceptions for specific items and entities.

| 26.3 loader | In-game settings | Configuration file |
| --- | --- | --- |
| NeoForge | Config button in the mod list | `config/pet_home-common.toml` |
| Fabric | `/pet_home_config` | `config/pet_home.toml` |

Pet Home runs without Citadel. It integrates with [Jade](https://modrinth.com/mod/jade) to display pet owners and commands, and supports [Touhou Little Maid](https://modrinth.com/mod/touhou-little-maid).

## Build and verify locally

[Architecture and save compatibility (Chinese)](docs/architecture.md) · [Changelog](CHANGELOG.md)

Use JDK 25 and run these commands from the repository root. On Windows use `gradlew.bat` in place of `./gradlew`.

Install one JAR from `neoforge/build/libs/` or `fabric/build/libs/` for your loader. Fabric requires Loader 0.20.1 and Fabric API 0.169.4+26.3. Back up your world and keep its existing loader when upgrading. See the [build matrix](docs/build-matrix.md).

| Command | Purpose |
| --- | --- |
| `./gradlew :common:test` | Run JUnit checks for owner indexes, recall requests and compass confirmation state |
| `./gradlew clean build` | Build for Minecraft 26.3 and NeoForge 26.3.0.119 in `neoforge/build/libs/` |
| `./gradlew --no-configuration-cache -PenableFabric=true :fabric:build :fabric:runGameTest` | Build Fabric 26.3 and run server tests |
| `./gradlew :neoforge:runGameTestServer` | Run the server regression suite in a separate test world |
| `./gradlew :neoforge:runClient` | Check screens and rendering in the development client |
| `./gradlew :neoforge:runData` | Regenerate recipes, loot, tags, translations and models |

After changing a generator, run `runData` before building. Commit new and updated files under `common/src/generated/resources/` with the source changes. Exclude `.cache/`.

## Screenshots

![friendly fire](https://cdn.modrinth.com/data/cached_images/029b2f2060ef7b4134e149e60920eaafde7a5c1b_0.webp)
![config screen](https://cdn.modrinth.com/data/cached_images/1333f626af50bfd15233076c8b0e9c1a29e4ea1b_0.webp)
![has petbed](https://cdn.modrinth.com/data/cached_images/ec137249f938c6170a7cc6fa85d66d76339d44d4.png)
![hand](https://cdn.modrinth.com/data/cached_images/ad532a01c32a3ae172bcd7bf4776fc376e212502.png)
![sonic boom](https://cdn.modrinth.com/data/cached_images/7d7f37f8120281c14b6aeec0da54334fc015bbb9.jpeg)
