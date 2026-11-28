# ChronoFlux 时序流 (Minecraft 1.21.1)

**Behavior-driven world speed for Minecraft Fabric.** Player activity reshapes mob ticking, block ticking and the day/night clock at three independent, configurable rates.

This branch is the **1.21.1** build. A NeoForge port lives on the [`1.21.1-neoforge`](https://github.com/TGBUG/ChronoFlux/tree/1.21.1-neoforge) branch (`chronoflux-neoforge-1.2.0+neoforge.jar`). The latest 26.3 build lives on [`main`](https://github.com/TGBUG/ChronoFlux/tree/main).

- Version: **1.2.0**
- Java: **21**
- Fabric Loader: **>= 0.16.14**
- Fabric API: **0.116.x (1.21.1)**
- Optional: YACL **3.6.6+1.21.1**, Mod Menu **11.0.5**
- Download: [Releases](https://github.com/TGBUG/ChronoFlux/releases) → `chronoflux-1.2.0.jar`

> Do not install this jar on 26.3: it is compiled against 1.21.1 intermediary names. Editing `fabric.mod.json` cannot remap it, and removed classes such as `class_8718` will fail.

## Features

- Three domains: **MOB** / **BLOCK** / **WORLD**, each with 18 per-action coefficients.
- Pure-client single-player / LAN host support.
- YACL screen, Mod Menu, HUD with configurable layout and keys (F8 HUD, F7 settings).
- **时序码**: export only the 18 actions as a compact ~256-character checksummed code, import it, and save up to **4 local slots**; **F6** cycles to the next saved slot.

## Build

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew build
# build/libs/chronoflux-1.2.0.jar
```

## Documentation

- Chinese README: [README.zh_CN.md](README.zh_CN.md)
- [Configuration](docs/CONFIG.md), [Design](docs/DESIGN.md), [Testing](docs/TESTING.md)

## License

MIT. See [LICENSE](LICENSE).
