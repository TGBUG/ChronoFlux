# ChronoFlux 时序流 (Minecraft 1.21.1 · NeoForge)

Behavior-driven world speed, ported to **NeoForge**.

- Version: **1.2.0+neoforge**
- Minecraft: **1.21.1**
- NeoForge: **21.1.268** (21.1.x)
- Java: **21**
- Jar: `chronoflux-neoforge-1.2.0+neoforge.jar`

This is a standalone **NeoForge** branch. It is not the Fabric build and must not be mixed with it.

## Features

- Three independent domains: **MOB / BLOCK / WORLD**, 18 per-action coefficients.
- Entity ticks, random/scheduled/block-entity ticks and the day/night clock are scaled independently.
- **时序码** (~256-character checksummed action code) and **four action slots**; F6 cycles slots.
- `/chronoflux` commands, HUD, F7 config screen.
- Optional **YACL** for NeoForge 1.21.1 (3.6.6+1.21.1-neoforge); JSON + commands work without it.
- Single-player / LAN host works. A remote vanilla server cannot change world speed.

## Install

1. Install **NeoForge 21.1.268** (or a compatible 21.1.x).
2. Put `chronoflux-neoforge-1.2.0+neoforge.jar` into `mods/`.
3. Optional: YACL NeoForge.
4. F7 settings, F8 HUD, F6 next action slot.

Config: `config/chronoflux.json` (server) and `config/chronoflux-client.json` (HUD).

## Compatibility

- Mixins touch `ServerLevel`, `Level`, `LevelTicks`, `ItemStack` and `ServerGamePacketListenerImpl`; other mods that modify ticking, blocks, entities or time may conflict. Testing that is the purpose of this branch.
- No Fabric API. Do not install Fabric API or the Fabric jar alongside this one.
- No Mod Menu dependency; NeoForge's Mods screen exposes the YACL screen when YACL is installed.
- Remote servers need the mod on the server. The remote config screen currently falls back to HUD-only settings.

## Build

JDK 21 + Gradle 8.11.1, standard NeoGradle:

```bash
export JAVA_HOME=/path/to/jdk-21
gradle build
# build/libs/chronoflux-neoforge-1.2.0+neoforge.jar
```

The first build decompiles Minecraft; allow at least 6 GB of free memory. If NeoForm/Vineflower runs out of memory, use the prebuilt Release jar.

## Verified

- Dedicated NeoForge 21.1.268 server loads the mod.
- WORLD 5x: `/time query daytime` +300 ticks in 3 s.
- MOB 3x: item Age +119 in 2 s.
- BLOCK 4x: furnace CookTime 20 → 177 in 2 s.
- 256-character 时序码; slot save/load/next work.

The client code compiles; click-level NeoForge client HUD/YACL regression was not possible in the container's software-rendering setup.

## License

MIT. See [LICENSE](LICENSE).
