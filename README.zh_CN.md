# ChronoFlux 时序流（Minecraft 1.21.1 · NeoForge）

**依据玩家行为调节世界速度的 NeoForge 移植版。**

- 版本：**3.1.0+neoforge**
- Minecraft：**1.21.1**
- NeoForge：**21.1.268**（21.1.x）
- Java：**21**
- 产物：`chronoflux-neoforge-3.1.0+neoforge.jar`

> 这是独立的 **NeoForge** 分支，不是 Fabric 构建。不要和 Fabric 版、26.3 版混装。

## 功能

与 Fabric 版一致：

- **MOB / BLOCK / WORLD** 三个独立域，20 个玩家行为系数（新增 EAT/CRAFT）；
- 实体 tick、随机刻/计划刻/方块实体、昼夜时钟分别调节；
- **时序码**（CFX1-，约 280 字符）+ **4 个动作槽位**，F6 切换；
- 命令 `/chronoflux`、HUD、F7 设置；
- YACL **可选**（NeoForge 版 3.6.6+1.21.1-neoforge），不装也能用 JSON + 命令；
- **高级/仅管理员**：重生点圆形强加载，半径 0-16 区块，默认关闭；F7 → 高级，或 /chronoflux forceload 命令。
- **高级/仅管理员**：红石修复三挡（不启用 / 一般修复 / 强制统一），列表内或全部非玩家实体跟随 BLOCK 速度。
- F7 → 时序码/槽位 → **管理槽位…**：四行 `配置名 [保存] [应用]`，F6 提示“已切换到配置X”。
- 单人 / 局域网主机可用；远程原版服务器不能改世界速度。

## 安装

1. 安装 **NeoForge 21.1.268**（或兼容的 21.1.x）；
2. 把 `chronoflux-neoforge-3.1.0+neoforge.jar` 放进 `mods/`；
3. 可选：YACL NeoForge 版放进 `mods/`；
4. 启动。F7 打开设置，F8 HUD，F6 下一个动作槽位。

配置：

- 服务端/世界：`config/chronoflux.json`
- 客户端 HUD：`config/chronoflux-client.json`

## 兼容性说明

- 本移植使用 **Mixin** 修改 `ServerLevel`、`Level`、`LevelTicks`、`ItemStack`、`ServerGamePacketListenerImpl` 等，和其它修改 tick/方块/实体/时钟的 mod 可能互相影响；这正是本分支要测试的内容。
- 不依赖 Fabric API；**不要**同时安装 Fabric API / Fabric 版 ChronoFlux。
- 不依赖 Mod Menu；NeoForge 自带 Mods 屏幕，YACL 装好后可从 Mods 屏幕或 F7 打开。
- 远程服务器需要服务端也安装本模组；F7 会向服务端请求配置；3 秒无响应则回退为仅 HUD 设置。

## 构建

需要 JDK 21 / Gradle 8.11.1。标准 NeoGradle 构建：

```bash
export JAVA_HOME=/path/to/jdk-21
gradle build
# build/libs/chronoflux-neoforge-3.1.0+neoforge.jar
```

NeoGradle 首次构建需要反编译 Minecraft；建议至少 6 GB 可用内存。内存不足时 NeoForm/Vineflower 会失败，直接使用 Release 中的 jar 即可。

## 重生点强加载（高级，仅管理员）

forceLoad.enabled（默认 false）、forceLoad.radiusChunks（0-16，默认 2）。服务端以每个在线玩家的重生点为中心，强加载圆形范围内的区块；未设置重生点时使用世界出生点。关闭时只释放本模组强制加载的区块，已有的 /forceload 区块不处理。命令：/chronoflux forceload status|on|off|radius <0-16>；多人/服务器中仅达到配置权限等级（默认 OP）的玩家可修改。

## 红石修复（高级，仅管理员）

实体驱动的红石部件（矿车、掉落物、村民等）默认跟随 MOB 速度；与 BLOCK 速度不一致时可能影响依赖实体运动的红石机器。挡位：OFF / NORMAL（列表内实体改用 BLOCK 速度）/ FORCE_UNIFY（所有非玩家实体改用 BLOCK 速度）。列表可编辑；命令 /chronoflux redstone status|off|normal|force|list <ids>。

## 兼容性实测

- **Create（机械动力）** 1.21.1 NeoForge：用户实测兼容性良好。具体 Create 版本未记录。

## 已验证

3.1.0：Fabric 1.21.1 上两玩家重生点各自半径 2 的 26 个区块全部强加载；红石修复三挡实测（2 秒掉落物 Age：OFF 160、NORMAL 40、FORCE 40）；NeoForge 21.1.268 服务端 3.1.0 启动、红石配置/命令、强加载命令均已通过；NeoForge 客户端玩家范围实测仍待补。

- 专用 NeoForge 21.1.268 服务端可加载；
- WORLD 5x：`/time query daytime` 3 秒 +300 tick；
- MOB 3x：物品 Age 2 秒约 +119；
- BLOCK 4x：熔炉 CookTime 2 秒从 20 到 177；
- 时序码 280 字符、槽位保存/载入/next 正常。

客户端代码已编译通过；受容器软件渲染/内存限制，没有做 NeoForge 客户端 HUD/YACL 的点击级实机回归。

## 文档

- 英文 README：[README.md](README.md)
- [配置](docs/CONFIG.md)、[设计](docs/DESIGN.md)、[测试](docs/TESTING.md)、[红石修复](docs/REDSTONE.md)

## 许可

MIT。见 [LICENSE](LICENSE)。
