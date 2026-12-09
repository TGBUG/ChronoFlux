# ChronoFlux 时序流 (Minecraft 1.21.1 · NeoForge)

Behavior-driven world speed, ported to **NeoForge**.

- Version: **3.1.0+neoforge**
- Minecraft: **1.21.1**
- NeoForge: **21.1.268** (21.1.x)
- Java: **21**
- Jar: `chronoflux-neoforge-3.1.0+neoforge.jar`

This is a standalone **NeoForge** branch. It is not the Fabric build and must not be mixed with it.

## Features

- Three independent domains: **MOB / BLOCK / WORLD**, 20 per-action coefficients.
- Entity ticks, random/scheduled/block-entity ticks and the day/night clock are scaled independently.
- **时序码** (~280-character checksummed action code, 20 actions; old 18-action codes remain importable) and **four action slots**; F6 cycles slots.
- `/chronoflux` commands, HUD, F7 config screen.
- Optional **YACL** for NeoForge 1.21.1 (3.6.6+1.21.1-neoforge); JSON + commands work without it.
- **Advanced / admin-only** respawn-centered circular force-load: radius 0-16 chunks, default off; F7 → Advanced, or the /chronoflux forceload command. All online players are covered (3.1 fixes a 3.0 chunk-key bug).
- **Advanced / admin-only** redstone repair: OFF / NORMAL (configurable entity list) / FORCE_UNIFY (all non-player entities) use BLOCK steps.
- **New actions**: EAT and CRAFT.
- F7 → 时序码/槽位 → **管理槽位…**: four rows of `配置名 [保存] [应用]`, with F6 showing `已切换到配置X`.
- Single-player / LAN host works. A remote vanilla server cannot change world speed.

## Install

1. Install **NeoForge 21.1.268** (or a compatible 21.1.x).
2. Put `chronoflux-neoforge-3.1.0+neoforge.jar` into `mods/`.
3. Optional: YACL NeoForge.
4. F7 settings, F8 HUD, F6 next action slot.

Config: `config/chronoflux.json` (server) and `config/chronoflux-client.json` (HUD).

## Compatibility

- Mixins touch `ServerLevel`, `Level`, `LevelTicks`, `ItemStack` and `ServerGamePacketListenerImpl`; other mods that modify ticking, blocks, entities or time may conflict. Testing that is the purpose of this branch.
- No Fabric API. Do not install Fabric API or the Fabric jar alongside this one.
- No Mod Menu dependency; NeoForge's Mods screen exposes the YACL screen when YACL is installed.
- Remote servers need the mod on the server. F7 requests the server config; if the server does not answer within ~3 s, it falls back to HUD-only settings.

## Build

JDK 21 + Gradle 8.11.1, standard NeoGradle:

```bash
export JAVA_HOME=/path/to/jdk-21
gradle build
# build/libs/chronoflux-neoforge-3.1.0+neoforge.jar
```

The first build decompiles Minecraft; allow at least 6 GB of free memory. If NeoForm/Vineflower runs out of memory, use the prebuilt Release jar.

## Force-load (advanced, admin-only)

forceLoad.enabled (default false), forceLoad.radiusChunks (0-16, default 2). For each online player, the server force-loads the circular chunk area around the player respawn point; players without a respawn use the world spawn. Only chunks this mod forced are released on disable; pre-existing /forceload chunks are left alone. Commands: /chronoflux forceload status|on|off|radius <0-16>. In multiplayer only the configured permission level (default OP) can change it.

## Redstone repair (advanced, admin-only)

Entity-driven redstone parts (hopper minecarts, item entities, villagers) follow MOB speed by default. Modes: OFF / NORMAL / FORCE_UNIFY; command: /chronoflux redstone status|off|normal|force|list <ids>. See docs/REDSTONE.md.

## Compatibility tested

- **Create (机械动力)** on 1.21.1 NeoForge: reported by the user as working well in a real test. The exact Create version was not recorded.

## Verified

- Dedicated NeoForge 21.1.268 server loads the mod.
- WORLD 5x: `/time query daytime` +300 ticks in 3 s.
- MOB 3x: item Age +119 in 2 s.
- BLOCK 4x: furnace CookTime 20 → 177 in 2 s.
- 280-character 时序码; slot save/load/next work.
- 3.1.0: Fabric 1.21.1 dual-player respawn circles (radius 2) loaded all 26 chunks; redstone repair OFF/NORMAL/FORCE ages 160/40/40 in the 2 s item test; NeoForge 21.1.268 server starts and the redstone/force-load command paths work. A NeoForge-client player-area test is still pending.

The client code compiles; click-level NeoForge client HUD/YACL regression was not possible in the container's software-rendering setup.

## Documentation

- Chinese README: [README.zh_CN.md](README.zh_CN.md)
- [Configuration](docs/CONFIG.md), [Design](docs/DESIGN.md), [Testing](docs/TESTING.md), [Redstone repair](docs/REDSTONE.md)

## License

MIT. See [LICENSE](LICENSE).
