# 设计说明

本文记录 ChronoFlux 的结构、时间语义和关键取舍，方便后续维护或二次开发。

---

## 1. 目标

1. 玩家行为 → 可配置的「世界速度」；
2. 生物、方块、世界三个域互相独立；
3. 每个动作对每个域有独立系数；
4. 采样时间、平滑、上下限全部可配置；
5. 不改变服务器 20 TPS，避免网络/移动/区块加载被连带影响；
6. 原版客户端可用，模组只影响服务端逻辑。

---

## 2. 三个域

| 域 | 时间语义 | 具体实现 |
|---|---|---|
| MOB | 实体 tick 频率 | `ServerWorld.tickEntity(Entity)` 的**重复/跳过** |
| BLOCK | 方块 tick 频率 | 随机刻：`ServerWorld.tickChunk` 重复/跳过；方块实体：`World.tickBlockEntities` 重复/跳过；计划刻：`WorldTickScheduler.scheduleTick` **调度时缩放延迟** |
| WORLD | 昼夜时钟 | 26.3 `ServerClockManager.setRate(WorldClocks.OVERWORLD, rate)` |

### 为什么不用 `/tick rate` 或全局 TPS？

全局 tick rate 会让**所有东西**一起变快/变慢：生物、方块、玩家移动、网络包、区块加载。它不能实现“只让方块变快”或“只让生物变慢”，也会让客户端手感变差。ChronoFlux 固定 20 TPS，只改变各子系统的时间流速。

### 为什么不缩放 `world.time`（游戏总时间）？

`world.time` 不仅驱动计划刻，还驱动刷怪节奏（如 `time % 400 == 0` 的生成判定）、`/schedule`、统计等。缩放它会把「方块速度」泄漏到生物/世界机制里，违背域分离。因此：

- 计划刻：在**调度**时把延迟从 `d` 改成 `max(1, round(d / block倍率))`，deadline 仍用真实世界时间；
- 随机刻/方块实体：整 tick 的重复/跳过；
- 游戏总时间保持原速。

副作用：延迟 1 tick 的计划刻无法加速到 1 tick 以下；换倍率时，已经排队的计划刻保持原 deadline（只影响过渡瞬间）。

---

## 3. 数据流

```
玩家操作 / 网络包 / 服务端事件
        │
        ▼
ActionRecorder（runtime.record）
        │  pending[action] += amount
        ▼
每 tick（END_SERVER_TICK）
  ├─ BehaviorTracker 采样：移动距离、跳跃、潜行、睡眠、idle
  ├─ 写入每玩家 SlidingWindow（windowTicks × 18 个 double 的环形缓冲）
  ├─ 每 evaluateEveryTicks：
  │     RateAggregator 汇总（AVERAGE/SUM/MAX）
  │     SpeedEngine.evaluate：log 空间累加 → exp → clamp
  ├─ SpeedEngine.smooth：指数逼近
  ├─ 计算下一 tick 的 entitySteps / blockSteps（整数）
  └─ 每 10 tick 向客户端同步 HUD payload
        │
        ▼
Mixin（世界 tick 期间）读取 ChronoFluxHooks
  ├─ 实体：跳/重复
  ├─ 方块：跳/重复、计划刻延迟缩放
  └─ 世界：ServerClockManager 速率
```

### 采样窗口

`SlidingWindow` 是固定长度环形缓冲，每 tick 覆盖最旧的一格并维护 20 个累计和，因此任意时刻 `total(action)` 都恰好是最近 `windowTicks` 的和。

- 记录时处理跳 tick（服务器卡顿）和过期记录；
- 窗口被强制重置的情况：玩家重新上线、窗口大小改变、长时间卡顿超过 2 倍窗口；
- 速率 = total × 20 / windowTicks。

### 速率聚合

每个玩家一个窗口。`AVERAGE` 取在线玩家平均，`SUM` 相加，`MAX` 取最大。在线玩家集合每个 tick 刷新；离线玩家的窗口立即丢弃。

`idle` 的定义是：该玩家在该 tick 没有任何其它动作（包括移动、潜行、使用物品等）。因此空闲玩家的 idle 速率趋近 1.0 秒/秒，忙碌玩家趋近 0。

### 数学

对每个域 d：

```
log_d = Σ_a rate_a × coeff_{a,d} × sensitivity
raw_d = exp(log_d)
target_d = clamp(raw_d, min_d, max_d)
current_d ← current_d + (target_d - current_d) × (1 - 0.5^(1/halfLifeTicks))
```

对数空间的好处：

- 正负系数对称（2 倍加速与 0.5 倍减速在 log 上互为相反数）；
- 多动作组合是乘法语义；
- `exp` 天然非负，配合 clamp 不会出现负速度；
- 单个动作不会把总倍率推到天文数字。

### 整数步进

实体和方块只能按整 tick 执行，因此维护累积器：

```
acc += multiplier
steps = clamp(floor(acc), 0, maxStepsPerTick)
acc -= floor(acc)          // 只保留小数部分，超上限的整数部分被丢弃
```

例：倍率 1.5 → 步进序列 1,2,1,2…；倍率 0.5 → 0,1,0,1…。累积器保证长期平均倍率正确；超过硬上限的部分主动丢弃，避免加速需求积压后在某一 tick 爆发。

---

## 4. Mixin 清单

| Mixin | 目标 | 作用 |
|---|---|---|
| `ServerWorldMixin` | `ServerWorld.tick` | 记录当前游戏时间（供计划刻缩放使用） |
| | `ServerClockManager` | 设置 overworld clock 的 rate，并广播 full sync packet |
| | `ServerWorld.tickChunk` | 随机刻重复/跳过；带重入保护 |
| | `ServerWorld.tickEntity(Entity)` | 实体 tick 重复/跳过；额外 tick 手动 `age++`、`resetPosition()`、`tick()` |
| `WorldMixin` | `World.tickBlockEntities` | 方块实体重复/跳过；仅 `ServerWorld` |
| `WorldTickSchedulerMixin` | `WorldTickScheduler.scheduleTick` | 用 `@ModifyVariable` 生成缩放延迟的新 `OrderedTick` |
| `ServerPlayNetworkHandlerMixin` | `onClickSlot` / `onUpdateSelectedSlot` | 统计容器点击、快捷栏切换 |
| `BlockItemMixin` | `BlockItem.place` | 仅在返回 accepted 时计 `place` |
| `ItemStackMixin` | `ItemStack.use` | 仅在返回 accepted 时计 `use_item` |
| `ServerPlayerEntityMixin` | `addExperience` | 统计经验获得 |

行为事件（Fabric API）：方块破坏、攻击实体、右键方块/实体、受伤、死亡、击杀、聊天、玩家加入。

### 重入保护

- 额外执行 `tickChunk` / `tickBlockEntities` 时会再次进入同一个方法，用 `@Unique boolean` 标记跳过 HEAD/TAIL 逻辑；
- 额外执行实体 tick 时直接调用 `entity.tick()`，不再进入 `ServerWorld.tickEntity`，因此不会递归处理乘客；
- 所有 mixin 通过 `ChronoFluxHooks` 访问运行时，并检查 **服务器线程 + 已挂载 + 配置启用**；客户端线程或服务器启动前一律得到 1.0x/1 步。

### 乘客/玩家

- `ServerWorld.tick` 的实体循环会跳过有载具的乘客，乘客由载具的 `tickPassenger` 处理；因此额外 tick 载具时乘客仍只 tick 一次。
- 玩家默认排除在 MOB 域之外（`affectPlayers=false`），避免服务端额外 tick 玩家导致客户端预测/位置回弹。

---

## 5. 时序细节

- `END_SERVER_TICK` 在**所有世界 tick 结束之后**触发：此时采样到的是本 tick 完整行为，计算出的步数用于**下一 tick**。
- 26.3 把世界时间重构为 `world_clock` 注册表 + `ServerClockManager`。ChronoFlux 在每 tick 平滑后设置 overworld clock 的 rate（0.1~8.0），并广播 `createFullSyncPacket()`，客户端昼夜变化与服务端一致。
- 世界 rate 受 `enabled`、`domainOptions.world.dayNight`、`onlyWhenPlayersOnline` 约束；无玩家时回到 1.0，避免空服把时间跑飞。
- 服务端停止时把 rate 复位到 1.0；聊天/死亡等行为仍可降低 rate。
- `/tick freeze` 时实体 tick 由 tick manager 跳过；ChronoFlux 在实体/方块实体入口也检查 `shouldTick()`，避免重复 tick。
- `/tick sprint`（一个服务器 tick 内多次世界 tick）会让倍率按世界 tick 叠加，属于已知的非目标用法。

---

## 6. 配置加载与热重载

- 服务端 `ConfigManager` 用 Gson 读写 `config/chronoflux.json`；`normalize()` 合并缺失动作、移除未知动作、夹紧所有数值。
- 客户端 `ClientSettings` 独立读写 `config/chronoflux-client.json`（HUD 布局/样式/小数位）。
- 首次启动写完整默认文件（满足“默认值必须出现在配置文件”的约束）。
- `reload` 会重建玩家窗口、重置时钟速率、重新同步 HUD；配置损坏时保留内存中的上一份配置并打印具体错误。
- 命令 `set` / `on` / `off` 修改后立即保存。
- `applyExternalConfig` 用于 GUI/网络提交：校验线程 → `ConfigManager.replace` → 重置引擎/窗口/时钟速率 → 广播 HUD。

---

## 7. 线程与失败处理

- 所有游戏状态只在服务器线程访问；事件/命令/同步均在该线程。
- `ChronoFluxRuntime` 在 `SERVER_STARTED` 挂载、`SERVER_STOPPING` 清空；Mixin 在未挂载时返回中性值。
- Mixin 配置 `required=true` 且 `defaultRequire=1`：目标方法不匹配时启动即失败，而不是静默失效。升级 Minecraft 版本时需要重新核对映射。
- 客户端 HUD 是纯增量功能：原版客户端不注册通道，服务端 `canSend` 返回 false，不会发送也不会报错。

---

## 8. 扩展指南

新增一个动作：

1. 在 `ActionType` 添加枚举项（id、单位、三域默认系数）；
2. 在 `ChronoConfig.defaultComment` 添加说明；
3. 在行为检测处调用 `runtime.record(player, ActionType.NEW, amount)`（单位要与速率语义一致：事件计 1，连续量按秒折算）；
4. 更新 README/CONFIG 的动作表；
5. 在 `SpeedEngineTest` 加一条对数空间断言，跑 `./gradlew test`。

新增一个域需要同时改：`Domain`、`SpeedEngine` 的数组尺寸、配置 limits、HUD、应用位置；成本较高，不建议轻易加。

---

## 9. 已知限制

1. 计划刻延迟最小 1 tick；
2. 实体/方块每 tick 最多 8 次额外执行（配置上限）；
3. 乘客不额外 tick；
4. 玩家默认不参与 MOB 域；
5. 天气不参与任何域；
6. 随机刻重复会连带 `tickChunk` 的雷暴/冰雪判断；
7. 单人客户端 HUD 需要客户端也安装模组；
8. 高频额外实体 tick 会显著增加 CPU 开销（4x 约 4 倍实体开销）。

---

## 10. 验证

见 [TESTING.md](TESTING.md)：单元测试 + Fabric 专用服务器 + RCON + mineflayer 真实玩家行为 + YACL 图形界面 + 纯客户端单人世界。

---

## 11. 客户端 / YACL / 配置同步（26.3）

### 11.1 为什么 HUD 是客户端配置

服务端只负责真正的世界状态，HUD 的位置/缩放/透明度属于玩家偏好。26.x 版本把 HUD 从服务端配置中移出：

- `SpeedStatePayload` 只包含 6 个倍率 + enabled/active；
- HUD 布局由客户端 `ClientConfig` 决定；
- 服务端无法替玩家决定 HUD 样式，多人服务器也不会因为不同屏幕尺寸互相影响。

### 11.2 纯客户端语义

- 单人/局域网：Minecraft 客户端内含集成服务端，`ServerWorld`、实体/方块 tick、世界时钟全部在本地 JVM 中执行，因此只装客户端即可。
- 远程服务器：速度和方块 tick 属于服务端权威状态；客户端无法改变，也不应尝试本地修改（会不同步）。客户端会通过 `ClientPlayNetworking.canSend(ConfigRequestPayload.ID)` 判断服务端是否注册了 ChronoFlux 通道：
  - 未注册 → HUD 显示“服务器未安装模组”，配置界面只保留 HUD 分类；
  - 已注册 → 正常 HUD，OP 可通过配置同步编辑服务器配置。
- 原版客户端连装了模组的服务器仍有效果，只是没有 HUD。

### 11.3 YACL 可选集成

YACL 只用于**构建 Screen**，不复用其配置序列化：

- `YaclConfigScreen` 用 `YetAnotherConfigLib.createBuilder()` 动态生成分类/选项，bind 直接读写 `ClientConfig` 与 `ChronoConfig`；
- 保存时先写客户端配置，再按场景调用本地 saver（调度到集成服务端线程）或远程 `ConfigSavePayload`；
- 26.3 使用 YACL 3.9.7+26.3-fabric、Mod Menu 21.0.1；26.1+ 的 Minecraft 未混淆，Loom 1.17 使用 normal `implementation`（不再有 `modImplementation` 重映射）。
- 依赖使用 `implementation` 仅用于编译（不打包，Loom 的 unobfuscated 构建不会内嵌），`fabric.mod.json` 用 `suggests` 声明，缺席时相关类不会加载。
- 未安装 YACL：F7/Mod Menu 返回 `MessageScreen`，JSON/命令仍然可用。

### 11.4 配置同步协议

| Payload | 方向 | 作用 |
|---|---|---|
| `chronoflux:config_request` | C2S | 请求当前服务端配置 |
| `chronoflux:config_sync` | S2C | JSON + canEdit + error + message |
| `chronoflux:config_save` | C2S | 提交完整 JSON（OP） |

服务端处理：

1. `handleSave` 检查 `player.hasPermissionLevel(commands.permissionLevel)`；
2. `ConfigJson.fromJson` 解析并 `normalize()`（长度上限 256 KiB，异常回错包）；
3. `runtime.applyExternalConfig`（服务端线程）写盘、重置时间状态、刷新 HUD；
4. 向所有客户端广播新配置，向提交者回 `saved`；非 OP 只能读取/canEdit=false。

客户端：

- `ConfigClient.request` → `LoadingScreen`；
- 收到 `config_sync` 后根据 `canEdit` 打开完整 YACL 屏幕或“HUD + 只读服务器”屏幕；
- 保存后服务端返回结果，客户端在动作栏/聊天显示状态。

### 11.5 线程边界

- YACL 保存发生在客户端渲染线程；单人世界必须通过 `client.getServer().execute(...)` 把 `applyExternalConfig` 调度到集成服务端线程，不能直接改服务端状态。
- 远程保存只发 payload，由服务端线程处理。
- 控制台/命令仍走原有 server command 路径。
