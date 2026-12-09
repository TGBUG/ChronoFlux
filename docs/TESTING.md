# 测试记录（Minecraft 26.3）

测试时间：2026-12-06（3.1.0）。数字来自本目录实际构建与运行。

## 环境

| 项 | 值 |
|---|---|
| OS | Debian GNU/Linux 13 (trixie) |
| JDK | Temurin 25.0.5.1+2 |
| Gradle | 9.6.0 |
| Fabric Loom | 1.17.21（`net.fabricmc.fabric-loom`） |
| Minecraft | 26.3（未混淆，Mojang mappings） |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.167.0+26.3 |
| 服务端 | Fabric 专用服务器，flat 世界，RCON |
| 客户端 | 26.3 dev client，Xvfb 1024×768 + Mesa **Vulkan/llvmpipe** |
| YACL | 3.9.7+26.3-fabric |
| Mod Menu | 21.0.1 |

产物：`build/libs/chronoflux-26.3-3.1.0+26.3.jar`（154,186 字节）
SHA-256：`798b1d7253b1c2d402b4845dfb1380ec6d6d737f5f62497f575446fe8f4bc779`

> 26.1+ 起 Minecraft 已未混淆；本构建不再使用 Yarn，Loom 1.17 直接用官方名称，因此依赖改用普通 `implementation`，不是 `modImplementation`。

---

## 3.1.0 验证摘要

- 20 actions（EAT/CRAFT）；CFX1 v2 与 3.0 v1 旧码兼容；
- 红石修复三挡与强加载多人修复代码已合入；构建/单元测试通过；
- 本版未重复做 26.3 双人强加载与红石实机；相关逻辑在 Fabric 1.21.1 实测。

## 0. 用户报告的 `class_8718` 是什么

在 1.21.1 Yarn/intermediary 中：

- `class_8718` = `net.minecraft.network.packet.s2c.custom.DebugHiveCustomPayload`；
- 26.3 已移除该类（26.3 jar 中只有 `DebugHiveInfo`）。

1.21.1 构建的 jar（以及旧 Fabric API / 旧 YACL）仍按 intermediary 引用它。**只修改 `fabric.mod.json` 的版本约束不会重新映射/重新编译任何类**，所以必然出现 `NoClassDefFoundError: net/minecraft/class_8718`。正确做法是：

- 使用本目录的 26.3 构建；
- 同时使用 26.3 的 Fabric API、YACL、Mod Menu；
- Java 25、Fabric Loader 0.20.1。

---

## 1. 构建与单元测试

```bash
export JAVA_HOME=/path/to/jdk-25
gradle build   # 或 ./gradlew build（wrapper 9.6.0）
```

结果：`BUILD SUCCESSFUL`，单元测试 **25 项通过**（ChronoConfig 5、RateAggregator 4、SlidingWindow 5、SpeedEngine 8、ActionCodec 3）。

---

## 2. 26.3 专用服务器（真实 jar）

```
[Server thread/INFO] [ChronoFlux] [ChronoFlux] Attached to server
  (window 100 ticks, eval every 20 ticks, aggregation AVERAGE)
```

启动无 mixin 错误；YACL/ModMenu 不在服务端 jar 内。

### 2.1 WORLD（时钟）

测试前将 `domainOptions.onlyWhenPlayersOnline` 设为 false（默认 true 时无玩家会把世界 rate 拉回 1.0）：

```
chronoflux force world 5 20
time query time -> 1396
（3 秒后）      -> 1696
```

3 秒 300 tick = **100 tick/s = 5x**。实现为 `ServerClockManager.setRate(WorldClocks.OVERWORLD, 5.0)`，并广播 `createFullSyncPacket()`。

### 2.2 MOB（实体）

```
summon minecraft:item ... {Age:0s}
force mob 3
Age: 8s -> 126s（2 秒，约 60/s = 3x）
```

说明 `ServerLevel.tickNonPassenger` 的 HEAD/TAIL 重复 tick 注入生效。

### 2.3 BLOCK（方块实体）

熔炉 `cooking_time_spent` 在 4x 下 2 秒内完成原本 10 秒的熔炼并重置为 0；1x 对照约 20.5/s，符合 4x。

### 2.4 时序码与槽位

- `/chronoflux code export` 实测 **280 字符**（CFX1- + Base64URL + CRC32），远低于 512 上限；超过上限会拒绝导出。
- `/chronoflux slot save 1`、`slot list`、`slot load 1`、`slot next` 均正常；修改 mine.block 后载入槽位可恢复原值。
- 坏码（缺前缀/截断）被拒绝并返回具体错误；槽位只替换 actions。
- F6 快捷键与 YACL “时序码 / 槽位” 分类已编译进客户端。

### 2.5 未单独复测

- 随机刻（crop/fire）与计划刻水流的 26.3 专项计数；对应 mixin 已编译并通过启动期注入校验。
- 26.3 没有可用的 mineflayer 协议客户端，因此没有重新跑挖掘/聊天等真实行为脚本；使用 `/chronoflux force` 直接验证三域。

---

## 3. 26.3 图形客户端

由于 Xvfb 的 GLX visual 不满足 26.3 新渲染后端，OpenGL 初始化失败；安装 Mesa Vulkan 驱动后自动切到 **Vulkan llvmpipe**：

```
Using graphics backend Vulkan, using drivers: 1.4.305 llvmpipe Mesa 25.0.7
Created window using SDL video driver: x11
```

### 3.1 YACL

Mod Menu → ChronoFlux → 齿轮，日志：

```
[Render thread/INFO] (YetAnotherConfigLib) Generating YACL screen
```

实测分类：HUD (client) / General / Limits / Domains / Actions / Advanced；HUD 选项、F7/Mod Menu 入口正常。截图：`docs/images/yacl-26.3.png`。

### 3.2 纯客户端单人 HUD

用复制进 `run/saves` 的 flat 世界启动（**没有独立服务端进程**）：

```
ChronoFlux
MOB 1.01x
BLOCK 1.00x
WORLD 1.11x
```

截图：`docs/images/hud-26.3-2x.png`。说明 26.3 的 `HudElementRegistry` + `GuiGraphicsExtractor` 渲染路径正常。

### 3.3 环境问题（非模组缺陷）

- Xvfb OpenGL：`Couldn't find matching GLX visual` → 安装 `mesa-vulkan-drivers` 后用 Vulkan；
- `Failed to open OpenAL device`、`Failed to load library flite`（无声卡/Narrator）；
- Gradle 启动客户端在容器内 OOM（exit 137）→ 用生成的 arg file 直接 `java -Xmx1200M ... KnotClient` 运行；
- 26.3 新客户端仅软件渲染，进世界很慢（日志出现 `Can't keep up! ... 67 ticks behind`）。

---

## 4. 复现指南

```bash
# 1) JDK 25 + Gradle 9.6
# 2) 构建
gradle build

# 3) 服务端（26.3）
java -jar fabric-installer-1.1.2.jar server \
  -dir server263 -mcversion 26.3 -loader 0.20.1 -downloadMinecraft
cp build/libs/chronoflux-26.3-3.1.0+26.3.jar server263/mods/
cp fabric-api-0.167.0+26.3.jar server263/mods/
# eula=true；server.properties 加 pause-when-empty-seconds=0
cd server263 && java -Xmx1000M -jar fabric-server-launch.jar nogui

# 4) 客户端：Fabric Loader 0.20.1 + FAPI 0.167 + ChronoFlux 26.3
#    YACL 3.9.7+26.3 / Mod Menu 21.0.1 可选
```

---

## 5. 尚未覆盖

- 26.3 的远程 OP YACL 配置同步（代码已移植、编译通过；真实机器待验证）。
- 26.3 随机刻/计划刻的专项计数；实体/方块实体/时钟已实测。
- 真实显卡（仅 Mesa Vulkan llvmpipe 软件渲染）。
- 26.3 多人并发、长时间稳定性。
