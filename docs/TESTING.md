# 测试记录（NeoForge 1.21.1）

测试时间：2026-12-06（3.1.0）。

## 环境

| 项 | 值 |
|---|---|
| OS | Debian GNU/Linux 13 |
| JDK | Temurin 21.0.13.1+1 |
| Gradle | 8.11.1 |
| NeoForge | 21.1.268 |
| Minecraft | 1.21.1 |
| 服务端 | NeoForge standalone 专用服，RCON |
| 客户端 | 容器无可用图形环境，未做客户端点击级回归 |

产物：`build/libs/chronoflux-neoforge-3.1.0+neoforge.jar`（151,031 字节）
SHA-256：`a85fc3a1b2506810fdc9932acbc4d4ae6c64d8cb9e93b5a3f2a6d2770db805bb`

## 已验证

- 服务端启动 `Done`，模组状态 `ChronoFlux 时序流 3.1.0+neoforge`；
- `/chronoflux redstone status|off|normal|force|list` 正常；
- `/chronoflux forceload status|on|off|radius` 正常；
- 配置 `forceLoad`、`redstoneFix` 正常生成/持久化；
- 20 actions 配置生成，旧 18-action 时序码兼容由单元测试覆盖。

## 未在本环境验证

- NeoForge 客户端的 YACL/HUD 点击级回归；
- NeoForge 客户端玩家重生点强加载范围实机测试；
- 红石机器完整结构实机测试。

强加载双玩家与红石修复的运行时行为在 Fabric 1.21.1 专用服上实测：半径 2 两玩家共 26 区块；红石修复 2 秒掉落物 Age 为 OFF 160 / NORMAL 40 / FORCE_UNIFY 40。

## 环境问题

- NeoGradle `runServer` 报 `ImmediateWindowHandler` 空指针，改用 standalone NeoForge 服务端验证；
- 容器无可用图形环境，客户端仅编译验证。
