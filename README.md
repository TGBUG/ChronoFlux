# ChronoFlux 时序流

**Behavior-driven world speed for Minecraft Fabric.** Player activity reshapes three independent temporal domains: mob ticking, block ticking and the world clock.

> 中文完整说明：[README.zh_CN.md](README.zh_CN.md)

## Version matrix

| Minecraft | Branch | Version | Java | Status |
|---|---|---|---|---|
| **26.3** | `main` | **3.0.0+26.3** | 25 | server tested; client HUD/YACL tested on 2.0.0 |
| **1.21.1** | `1.21.1` | **3.0.0** | 21 | tested |
| **1.21.1** | `1.21.1-neoforge` | **3.0.0+neoforge** | 21 | NeoForge port; dedicated server tested |

Only build for the Minecraft version you actually run. A 1.21.1 jar cannot be made compatible by editing `fabric.mod.json`; it must be recompiled against 26.3 (Mojang names / Java 25).

## What it does

| Domain | Controls |
|---|---|
| **MOB** | Entity ticks: movement, AI, attacks, projectiles, item entities |
| **BLOCK** | Random ticks (crops/fire/leaves), scheduled ticks (redstone/fluids), block entities (furnaces/hoppers) |
| **WORLD** | Day/night clock rate, without changing the 20 TPS server tick rate |

18 player actions (mine, place, attack, chat, sneak, idle, ...) have independent coefficients per domain. Mining accelerates blocks; combat accelerates mobs; chatting slows the world; idle slightly speeds it up.

## Highlights

- Pure-client **single-player / LAN host** support (integrated server executes the logic).
- **YACL** settings UI (optional), **Mod Menu** integration.
- Client HUD with position/scale/opacity/title/targets/decimals, configurable keys (F8 HUD, F7 settings).
- **时序码 (action code)**: export only the 18 action settings as a compact ~256-character checksummed code, import it, and keep up to **4 local slots**; **F6** cycles to the next saved slot.
- OP config sync for remote servers (code shipped; remote end-to-end not yet verified in this environment).

## Install

Download the matching jar from [Releases](https://github.com/TGBUG/ChronoFlux/releases):

- 26.3: `chronoflux-26.3-3.0.0+26.3.jar`
- 1.21.1: `chronoflux-3.0.0.jar`

Required:

- Fabric Loader
- Fabric API matching the Minecraft version
- Java 25 for 26.3 / Java 21 for 1.21.1

Optional: YACL 3.9.7+26.3 (Mod Menu 21) or YACL 3.6.6+1.21.1 (Mod Menu 11).

Put the jar and Fabric API into `mods/`. For a dedicated server, set `pause-when-empty-seconds=0` if you want no-player simulation (26.x pauses after 60 s by default).

## Compatibility note

The 1.21.1 NeoForge port was tested by the user alongside **Create (机械动力)** and reported compatible. The exact Create version was not recorded.

## Force-load (advanced, admin-only)

Respawn-centered circular chunk force-load, radius 0-16, default off. Advanced category; /chronoflux forceload status|on|off|radius <0-16>; only the configured permission level can change it.

## Build

```bash
# 26.3 (this branch)
export JAVA_HOME=/path/to/jdk-25
gradle build
# build/libs/chronoflux-26.3-3.0.0+26.3.jar
```

26.3 uses Gradle 9.6.0, Loom 1.17.21 and Mojang mappings; there is no Yarn mapping. See [docs/TESTING.md](docs/TESTING.md) for the tested environment.

## Documentation

- [Chinese README](README.zh_CN.md)
- [Configuration](docs/CONFIG.md)
- [Design](docs/DESIGN.md)
- [Testing](docs/TESTING.md)

## License

MIT. See [LICENSE](LICENSE).
