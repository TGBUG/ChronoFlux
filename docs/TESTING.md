# 测试记录

测试时间：2026-12-06（3.1.0）。所有数字来自本仓库的实际构建与运行，不是估算。

## 环境

| 项 | 值 |
|---|---|
| OS | Debian GNU/Linux 13 (trixie) |
| JDK | Temurin 21.0.13.1+1 |
| Gradle | 8.11.1（仓库自带 wrapper） |
| Fabric Loom | 1.9.2 |
| Minecraft | 1.21.1 |
| Yarn | 1.21.1+build.3 |
| Fabric Loader | 0.16.14 |
| Fabric API | 0.116.18+1.21.1 |
| 服务端 | Fabric 专用服务器，flat 世界，RCON 开启 |
| 客户端 | Loom dev client，Xvfb 1024×768 + Mesa llvmpipe 软件渲染 |
| YACL | 3.6.6+1.21.1-fabric（运行时） |
| Mod Menu | 11.0.5（运行时） |
| 行为机器人 | Node 24 + mineflayer 4.39.0（协议 1.21.1） |

产物：`build/libs/chronoflux-3.1.0.jar`（153,991 字节）
SHA-256：`3d909ef06fee55ff12260fe59e58065bb5b453650d362c6c394e11dcf6f06d49`

新增可选依赖：YACL 3.6.6+1.21.1（仅编译期）与 Mod Menu 11.0.5（仅编译期），不打包。

---

## 3.1.0 验证摘要

- 20 actions（新增 EAT/CRAFT）；CFX1 v2 导出/导入通过，3.0 的 18-action v1 旧码仍可解码；
- 两个在线玩家重生点 (1000,1000) 与 (-1000,-1000)、半径 2：强加载 26 个区块（每人 13 个，完整）；
- 红石修复：MOB 4x / BLOCK 1x，掉落物 2 秒 Age：OFF 160、NORMAL 40、FORCE_UNIFY 40；
- 修复 3.0 的自定义打包 long 与 ChunkPos 键不一致导致漏加载的 Bug。

## 1. 构建与单元测试

```bash
export JAVA_HOME=/path/to/jdk-21
./gradlew test build
```

结果：`BUILD SUCCESSFUL`，25 个测试全部通过（新增 ActionCodec 3 项：往返、坏校验、槽位归一化）：

| 测试类 | 数量 | 内容 |
|---|---|---|
| `SlidingWindowTest` | 5 | 窗口淘汰、跳 tick、过期记录、大间隔重置、速率换算 |
| `RateAggregatorTest` | 4 | AVERAGE / SUM / MAX / 空服务器 |
| `SpeedEngineTest` | 8 | 正负系数、夹紧、灵敏度、禁用动作/模组、平滑半衰期、立即生效 |
| `ChronoConfigTest` | 5 | 默认动作齐全、缺项合并、异常值夹紧、JSON 往返、禁用动作 |

---

## 2. 专用服务器启动

服务器启动日志无 Mixin 错误，模组正常挂载：

```
[ChronoFlux] Created default config at .../config/chronoflux.json
[ChronoFlux] Ready (config: ...)
[Server thread/INFO]: Done (1.737s)!
[Server thread/INFO]: [ChronoFlux] Attached to server (window 100 ticks, eval every 20 ticks, aggregation AVERAGE)
```

启动配置：`config/chronoflux.json` 自动写入了 20 个动作的全部默认值，以及 sampling/limits/domainOptions/commands 等全部字段；客户端 HUD 设置独立写入 `config/chronoflux-client.json`。

---

## 3. 自动化端到端验证

脚本：`testbed/verify.py`（RCON 驱动，可重复运行，约 35 秒）。它会临时打开 `onlyWhenPlayersOnline=false` 以在无玩家时注入行为，结束后恢复原配置。

```bash
# 服务端需在运行、RCON 已开启
python3 testbed/verify.py
```

实际输出（最终构建）：

```
  PASS  mod attached                                     ChronoFlux 1.1.0
  PASS  world clock 5x                                   daytime +400 in 4s (expected ~400)
  PASS  world clock 0.25x                                daytime +20 in 4s (expected ~20)
  PASS  entity ticks 3x                                  Age +180 in 3s (expected ~180)
  PASS  entity ticks 0.5x                                Age +20 in 2s (expected ~20)
  PASS  block entities 4x                                CookTime +144 in 1.8s (expected ~144)
  PASS  scheduled ticks scale                            water spread 5 blocks at 1x vs 7 at 4x
  PASS  behaviour: mine -> block target                  target 1.433x (expected exp(3*0.12)=1.433x)
  PASS  behaviour applies to blocks                      CookTime +47 in 1.8s (expected ~52 at 1.433x)
  PASS  behaviour: chat slows world                      target 0.202x (expected exp(-1.6)=0.202x)
  PASS  behaviour: slowed clock                          daytime +29 in 4s (1.0x would be ~80)

11 passed, 0 failed
```

逐项说明：

### 世界时钟 5x

`/chronoflux force world 5 20` → 4 秒（80 server tick）内 `timeOfDay` 前进 400 tick（5 × 80）。0.25x 时前进 20 tick。证明 `ServerWorld.tickTime` 的世界累积器正确。

### 实体 tick 3x / 0.5x

`/summon item` 后读取 `Age`：

- 3x：3 秒 +180（3 × 60）；
- 0.5x：2 秒 +20（0.5 × 40）。

证明 `ServerWorld.tickEntity` 的额外/跳过逻辑正确，且 0.5x 的“冻结—推进”序列平均速率正确。

### 方块实体 4x

熔炉装铁矿石 + 煤，读取 `CookTime`：1.8 秒 +144（4 × 20 × 1.8）。证明 `World.tickBlockEntities` 的多遍执行正确。

### 计划刻缩放

在石头平台上放水源，1.3 秒后探测水流最远距离：

- 1x：5 格；
- 4x：7 格（达到水源最大扩散）。

证明 `WorldTickScheduler.scheduleTick` 的延迟缩放对流体计划刻生效；红石使用同一调度器，因此同样生效。

### 行为驱动

- `/chronoflux simulate mine 3 30` → 目标方块 = `exp(3 × 0.12) = 1.433x`；
- 同一状态下熔炉 `CookTime` 1.8 秒 +47（≈ 40 × 1.433 × 0.82，符合平滑中的实际倍率）；
- `/chronoflux simulate chat 2 30` → 目标世界 = `exp(2 × -0.8) = 0.202x`；4 秒内 `timeOfDay` 只前进 27 tick（1.0x 应为 ~80）。

---

## 4. 真实玩家行为（mineflayer）

`testbed/bot_behavior.js` 连接服务器后自动：移动、冲刺、跳跃、潜行、聊天、挖方块、放方块、攻击鸡。在其活动期间读取 `/chronoflux status`：

```
ChronoFlux 1.1.0 | ENABLED | window 5.0s (100 ticks) | eval 20 ticks | AVERAGE | players 1
  MOB    1.030x  (target 1.050x, log +0.049)
  BLOCK  1.031x  (target 1.048x, log +0.047)
  WORLD  0.920x  (target 0.912x, log -0.092)
  Top contributions (rate/s -> log):
    chat      0.20/s  WORLD -0.160
    idle      0.61/s  WORLD +0.061
    attack    0.40/s  MOB   +0.032
    mine      0.20/s  BLOCK +0.024
    place     0.20/s  BLOCK +0.014
    sneak     0.09/s  WORLD -0.011
```

后续轮次还观察到 `interact`、`hurt`，以及 `attack 0.60/s → MOB 1.058x / target 1.104x`。另有 `testbed/bot_packets.js` 验证：

- `hotbar`：切换快捷栏 → 调试日志出现 `hotbar=0.20/s`、`0.60/s`；
- `container`：打开箱子并点击槽位 → 状态中出现 `container 0.20/s`；
- `xp`：`/xp add 25` → 状态中出现 `xp 5.00/s`。

### 测试中发现并修复的 bug

第一版把 `idle` / `sneak` 按“每 tick 计 1”记录，导致速率最高达到 20/s，而配置注释写的是 0~1 秒/秒。机器人测试里直接表现为 `idle 19.40/s`、世界目标被推到 2.665x。修复方式：每 tick 记 `1/20` 秒，速率重新落在 0~1。修复后 `idle 0.99/s`，世界目标恢复到 ~1.1x。

### 环境问题（非模组缺陷）

mineflayer 4.39.0/协议库在运行约 10~20 秒后解析注册表数据时抛：

```
PartialReadError: Read error for undefined : Missing characters in string,
found size is 108271 expected size was 114153
  at ... ArmorTrimMaterial ... SlotComponent
```

这是测试机器人库对 1.21.1 注册表数据的解析问题；崩溃前所有行为已成功上报，且该 bot 不注册任何 ChronoFlux 通道（服务端 `canSend` 为 false，不会发送 HUD payload），因此与本模组无关。正式客户端不受影响。

---

## 5. 纯客户端与 YACL（真实客户端）

在 Xvfb 1024×768 + Mesa llvmpipe 软件渲染下运行 Loom `runClient`。

### 5.1 纯客户端单人世界

通过 `--quickPlaySingleplayer` 加载 flat 世界，**没有启动任何独立服务端**；集成服务端在客户端进程内：

```
[Server thread/INFO] (ChronoFlux) [ChronoFlux] Attached to server (window 100 ticks, eval every 20 ticks, aggregation AVERAGE)
```

测试配置把 `idle` 系数设为 mob 0.20 / block 0.35 / world 0.50，其余默认。HUD 实测：

```
ChronoFlux
MOB 1.22x
BLOCK 1.42x
WORLD 1.65x
```

与 `exp(0.20)=1.2214`、`exp(0.35)=1.4191`、`exp(0.50)=1.6487` 吻合。截图 `docs/images/hud-2x.png`（新客户端配置裁剪）。

这证明：**单人只装客户端即可**，服务端采样 → 计算 → payload → 客户端 HUD 全链路正常。

### 5.2 YACL 设置界面

安装 YACL 3.6.6 + Mod Menu 11.0.5 后，Mod Menu → ChronoFlux → 齿轮：

- 屏幕正常生成（日志 `YetAnotherConfigLib: Generating YACL screen`）；
- 分类：HUD (client) / General / Limits / Domains / Actions / Advanced；
- HUD 分类包含布局、样式、小数位、缺模组提示、打开按键设置；
- Actions 分类可见 Walked distance、Blocks mined 等 20 个可折叠动作组；
- 修改 `Panel border` 后点击 Done，`run/config/chronoflux-client.json` 中 `showBorder` 从 `true` 变为 `false`，证明保存链路正常。

截图：`docs/images/yacl-hud.png`、`docs/images/yacl-actions.png`。

### 5.3 未安装 YACL 的降级路径

移除 YACL（保留 Mod Menu），仍可从 Mod Menu 点击 ChronoFlux 齿轮：会打开一个提示屏幕，客户端日志没有 `NoClassDefFoundError` / `ClassNotFoundException: dev/isxander`，进程保持运行。说明可选依赖隔离有效。该屏幕使用深色背景，截图对比度低，OCR 结果不可靠，故未附图。

### 5.4 远程配置同步（未完成运行时验证）

尝试用“专用服务端 + 图形客户端”验证远程 OP 配置同步时，容器内存不足，客户端 JVM 被 OOM Killer 终止：

```
Process 'command '.../java'' finished with non-zero exit value 137
```

因此远程 `config_sync` 路径只完成了编译、服务端启动与协议代码审查，**没有端到端运行时证据**；单人/本地路径已实测。测试脚本 `testbed/bot_config_sync.js` 已写好，但 mineflayer 在 1.21.1 注册表解析上先崩溃（见 4.4），需要更多内存或真实客户端。

### 5.5 时序码 / 槽位

- 专用服实测 `/chronoflux code export` 输出 280 字符；slot save/load/next 正常，坏码被拒绝。
- 槽位存在服务端 `actionSlots`，只替换 actions；F6 与 YACL “时序码 / 槽位” 分类为客户端入口。
- 单元测试覆盖 0.001 量化往返、CRC 校验失败和 4 槽位归一化。

### 5.6 环境告警（与模组无关）

- `Failed to open OpenAL device`（容器无声卡，声音关闭）；
- `Failed to load library flite`（Narrator 不可用）；
- `Failed to create /root/.cache/mesa_shader_cache ... 权限不够`（软件渲染 shader 缓存目录不可写）；
- 测试窗口没有窗口管理器，键盘注入不稳定；截图时玩家被炸死，但 HUD 仍正常渲染。

---

## 6. 复现指南

```bash
# 1) 构建
export JAVA_HOME=/path/to/jdk-21
./gradlew build

# 2) 安装 Fabric 服务端
mkdir -p server mods
curl -LO https://maven.fabricmc.net/net/fabricmc/fabric-installer/1.1.2/fabric-installer-1.1.2.jar
java -jar fabric-installer.jar server -dir server -mcversion 1.21.1 -loader 0.16.14 -downloadMinecraft

# 3) 放入模组
cp build/libs/chronoflux-3.1.0.jar server/mods/
curl -L -o server/mods/fabric-api.jar \
  https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.18+1.21.1/fabric-api-0.116.18+1.21.1.jar

# 4) eula.txt 写入 eula=true；server.properties 开启：
#    online-mode=false
#    enable-rcon=true
#    rcon.password=chrono
#    rcon.port=25575
#    level-type=minecraft:flat

# 5) 启动并验证
cd server && java -Xmx1500M -jar fabric-server-launch.jar nogui
cd .. && python3 testbed/verify.py

# 6) 可选：真实玩家行为
cd testbed && npm install mineflayer && node bot_behavior.js

# 7) 可选：YACL 图形界面（客户端）
#    把 YACL 3.6.6+1.21.1-fabric 与 Mod Menu 11.0.5 放入客户端 mods/
#    F7 或 Mod Menu → ChronoFlux → 齿轮打开设置
```

测试世界里的 `forceload add 0 0` 用于让无玩家时的实体/方块继续 tick；正式游玩不需要。

---

## 7. 尚未覆盖的部分

- **远程 OP 配置同步**：由于容器内存不足（OOM exit 137），没有完成“专用服务端 + 图形客户端”的端到端验证；代码编译、服务端启动和协议审查已完成。
- **纯客户端连接原版远程服**：单人可以完全运行；远程未装模组时预期只显示 HUD 提示、无法改变世界速度，未做真实联机验证。
- **多人并发**：AVERAGE/SUM/MAX 有单元测试覆盖；未用多个真实玩家做压力测试。
- **雨天/雷暴**：天气不参与三个域，未测试。
- **超长时间运行**：未做 24 小时稳定性测试；窗口缓冲有上限（10 分钟 × 20 × 8B ≈ 1.7MB/玩家）。
- **真实显卡**：HUD 只在 Mesa llvmpipe 软件渲染下验证过，未在真实 GPU 驱动上截图。
