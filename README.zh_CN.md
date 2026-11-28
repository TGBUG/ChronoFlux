# ChronoFlux 时序流（Minecraft 1.21.1 · NeoForge）

**依据玩家行为调节世界速度的 NeoForge 移植版。**

- 版本：**1.2.0+neoforge**
- Minecraft：**1.21.1**
- NeoForge：**21.1.268**（21.1.x）
- Java：**21**
- 产物：`chronoflux-neoforge-1.2.0+neoforge.jar`

> 这是独立的 **NeoForge** 分支，不是 Fabric 构建。不要和 Fabric 版、26.3 版混装。

## 功能

与 Fabric 版一致：

- **MOB / BLOCK / WORLD** 三个独立域，18 个玩家行为系数；
- 实体 tick、随机刻/计划刻/方块实体、昼夜时钟分别调节；
- **时序码**（CFX1-，约 256 字符）+ **4 个动作槽位**，F6 切换；
- 命令 `/chronoflux`、HUD、F7 设置；
- YACL **可选**（NeoForge 版 3.6.6+1.21.1-neoforge），不装也能用 JSON + 命令；
- 单人 / 局域网主机可用；远程原版服务器不能改世界速度。

## 安装

1. 安装 **NeoForge 21.1.268**（或兼容的 21.1.x）；
2. 把 `chronoflux-neoforge-1.2.0+neoforge.jar` 放进 `mods/`；
3. 可选：YACL NeoForge 版放进 `mods/`；
4. 启动。F7 打开设置，F8 HUD，F6 下一个动作槽位。

配置：

- 服务端/世界：`config/chronoflux.json`
- 客户端 HUD：`config/chronoflux-client.json`

## 兼容性说明

- 本移植使用 **Mixin** 修改 `ServerLevel`、`Level`、`LevelTicks`、`ItemStack`、`ServerGamePacketListenerImpl` 等，和其它修改 tick/方块/实体/时钟的 mod 可能互相影响；这正是本分支要测试的内容。
- 不依赖 Fabric API；**不要**同时安装 Fabric API / Fabric 版 ChronoFlux。
- 不依赖 Mod Menu；NeoForge 自带 Mods 屏幕，YACL 装好后可从 Mods 屏幕或 F7 打开。
- 远程服务器需要服务端也安装本模组；远程配置界面目前只提供 HUD 设置（安全回退）。

## 构建

需要 JDK 21 / Gradle 8.11.1。标准 NeoGradle 构建：

```bash
export JAVA_HOME=/path/to/jdk-21
gradle build
# build/libs/chronoflux-neoforge-1.2.0+neoforge.jar
```

NeoGradle 首次构建需要反编译 Minecraft；建议至少 6 GB 可用内存。内存不足时 NeoForm/Vineflower 会失败，直接使用 Release 中的 jar 即可。

## 已验证

- 专用 NeoForge 21.1.268 服务端可加载；
- WORLD 5x：`/time query daytime` 3 秒 +300 tick；
- MOB 3x：物品 Age 2 秒约 +119；
- BLOCK 4x：熔炉 CookTime 2 秒从 20 到 177；
- 时序码 256 字符、槽位保存/载入/next 正常。

客户端代码已编译通过；受容器软件渲染/内存限制，没有做 NeoForge 客户端 HUD/YACL 的点击级实机回归。

## 许可

MIT。见 [LICENSE](LICENSE)。
