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

### Traveling with pets

| Goal | What to use |
| --- | --- |
| Find a pet | Filter the **Pet Compass** list and track one pet. Hold the compass to see its direction and coordinates. Unloaded pets show their last known location. |
| Move together | Use the **Command Drum** to tell your pets to follow, stay or wander. The **Whistle** gathers loaded followers within 128 blocks in your dimension by default. |
| Carry a pet | Capture it with a **Net** or **Net Launcher**. The launcher consumes an empty Net. Use the filled Net on a block to release your pet. It stays there until you change its orders. |
| Set a home | Guide a pet onto a **Pet Bed** with a **Feather on a Stick**. The bed remains its home even when respawning is disabled. |
| Recover a lost follower | Place your own **Wayward Lantern** within 16 blocks of its bed. By default, stay within 32 blocks of the lantern for 5 seconds to bring lost pets back to their beds. |

Followers can get lost when their chunks unload. Use the compass to prioritize or pause a rescue. Overlapping lanterns share one rescue per pet. Redstone power pauses a lantern. A rescued pet stays near its bed. If there is no safe landing, the lantern retries later.

Sneak-use an unclaimed lantern with an empty hand to claim it after an upgrade. Do the same on your own lantern to help lost pets without beds. The lantern checks old home data before moving a pet.

Use a **Deed of Ownership** to transfer a pet or confirm twice with a **Freedom Bell** to release it.

### Animal Tamer villager
Animal Tamers offer pet supplies and random pet enchantment books across five trade levels.

## Configuration and compatibility

Configure protection for owners, pets, young animals and teammates independently. You can also set exceptions for specific items and entities.

| 26.3 loader | In-game settings | Configuration file |
| --- | --- | --- |
| NeoForge | Config button in the mod list | `config/pet_home-common.toml` |
| Fabric | `/pet_home_config` | `config/pet_home.toml` |

Choose a recall preset to fill in the options once. You can adjust each setting individually. Upgrades preserve existing teleport and respawn switches. Server settings apply in multiplayer. An optional home radius encourages idle wandering pets to walk back toward a loaded bed. It is off by default.

| Preset | Compass teleport | Whistle | Lantern | Bed respawn |
| --- | --- | --- | --- | --- |
| Convenient | Both directions | All dimensions, can load lost followers | Cross-dimension | On |
| Survival | Off | Same dimension, 128 blocks | Cross-dimension | On |
| Hardcore | Off | Same dimension, 32 blocks | Same dimension | Off |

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
| `./gradlew --no-configuration-cache -PenableFabric=true -PclientTests=true :fabric:runClientGameTest` | Test presets, tracking and rescue controls in a temporary world |
| `./gradlew :neoforge:runClient` | Check screens and rendering in the development client |
| `./gradlew :neoforge:runData` | Regenerate recipes, loot, tags, translations and models |

After changing a generator, run `runData` before building. Commit new and updated files under `common/src/generated/resources/` with the source changes. Exclude `.cache/`.

## Screenshots

![friendly fire](https://cdn.modrinth.com/data/cached_images/029b2f2060ef7b4134e149e60920eaafde7a5c1b_0.webp)
![config screen](https://cdn.modrinth.com/data/cached_images/1333f626af50bfd15233076c8b0e9c1a29e4ea1b_0.webp)
![has petbed](https://cdn.modrinth.com/data/cached_images/ec137249f938c6170a7cc6fa85d66d76339d44d4.png)
![hand](https://cdn.modrinth.com/data/cached_images/ad532a01c32a3ae172bcd7bf4776fc376e212502.png)
![sonic boom](https://cdn.modrinth.com/data/cached_images/7d7f37f8120281c14b6aeec0da54334fc015bbb9.jpeg)
