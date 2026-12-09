# ChronoFlux 时序流 (Minecraft 1.21.1)

**Behavior-driven world speed for Minecraft Fabric.** Player activity reshapes mob ticking, block ticking and the day/night clock at three independent, configurable rates.

This branch is the **1.21.1** build. A NeoForge port lives on the [`1.21.1-neoforge`](https://github.com/TGBUG/ChronoFlux/tree/1.21.1-neoforge) branch (`chronoflux-neoforge-3.1.0+neoforge.jar`). The latest 26.3 build lives on [`main`](https://github.com/TGBUG/ChronoFlux/tree/main).

- Version: **3.1.0**
- Java: **21**
- Fabric Loader: **>= 0.16.14**
- Fabric API: **0.116.x (1.21.1)**
- Optional: YACL **3.6.6+1.21.1**, Mod Menu **11.0.5**
- Download: [Releases](https://github.com/TGBUG/ChronoFlux/releases) → `chronoflux-3.1.0.jar`

> Do not install this jar on 26.3: it is compiled against 1.21.1 intermediary names. Editing `fabric.mod.json` cannot remap it, and removed classes such as `class_8718` will fail.

## Features

- Three domains: **MOB** / **BLOCK** / **WORLD**, each with 20 per-action coefficients.
- Pure-client single-player / LAN host support.
- YACL screen, Mod Menu, HUD with configurable layout and keys (F8 HUD, F7 settings).
- **时序码**: export only the 20 actions as a compact ~280-character checksummed code, import it, and save up to **4 local slots**; **F6** cycles to the next saved slot. Old 18-action codes from 3.0 remain importable.
- **New actions**: EAT (food/drink) and CRAFT (crafting result).
- **Redstone repair** (advanced, admin-only): NORMAL syncs a configurable entity list to BLOCK speed; FORCE_UNIFY syncs all non-player entities.
- **Force-load multi-player fix**: every online player respawn circle is now fully loaded; 3.0.0 could silently skip chunks.

## Force-load (advanced, admin-only)

Respawn-centered circular chunk force-load, radius 0-16, default off. Advanced category; /chronoflux forceload status|on|off|radius <0-16>; only the configured permission level can change it. Only chunks this mod forced are released; pre-existing /forceload chunks are left alone.

## Redstone repair (advanced, admin-only)

Entity-driven redstone parts (minecarts, item entities, villagers) follow MOB speed by default and can drift from BLOCK-speed machines. Modes: OFF / NORMAL (configured entity IDs use BLOCK steps) / FORCE_UNIFY (all non-player entities use BLOCK steps). Command: /chronoflux redstone status|off|normal|force|list <ids>. See docs/REDSTONE.md.

## Build

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew build
# build/libs/chronoflux-3.1.0.jar
```

## Compatibility note

The 1.21.1 NeoForge port was tested by the user alongside **Create (机械动力)** and reported compatible. The exact Create version was not recorded.

## Documentation

- Chinese README: [README.zh_CN.md](README.zh_CN.md)
- [Configuration](docs/CONFIG.md), [Design](docs/DESIGN.md), [Testing](docs/TESTING.md), [Redstone](docs/REDSTONE.md)

## License

MIT. See [LICENSE](LICENSE).
