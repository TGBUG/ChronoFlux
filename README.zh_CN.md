# ChronoFlux 时序流 v3.1.0+26.3

**依据玩家行为实时调节世界速度的 Minecraft Fabric 模组**（Minecraft 26.3 / Java 25 / Fabric），**仅适用于 26.3**；1.21.1 请使用 `chronoflux-3.1.0.jar`。

| Minecraft | 分支 | 版本 | Java |
|---|---|---|---|
| **26.3** | `main` | **3.1.0+26.3** | 25 |
| **1.21.1** | `1.21.1` | **3.1.0** | 21 |
| **1.21.1** | `1.21.1-neoforge` | **3.1.0+neoforge** | 21 |

只使用与你的 Minecraft 版本匹配的 jar；旧 1.21.1 jar 不能靠改 `fabric.mod.json` 兼容 26.3。

ChronoFlux 把「游戏速度」拆成三个彼此独立、可分别配置的域：

| 域 | 控制什么 | 实现方式 |
|---|---|---|
| **MOB（生物）** | 实体 tick：移动、AI、攻击冷却、弹射物、掉落物…… | 每 tick 对实体执行额外 tick / 跳过 tick |
| **BLOCK（方块）** | 随机刻（作物、火焰、树叶）、计划刻（红石、流体）、方块实体（熔炉、漏斗、刷怪笼） | 额外执行随机刻和方块实体 tick；按倍率缩放新计划刻的延迟 |
| **WORLD（世界）** | 昼夜时钟 | 通过 26.3 的 `ServerClockManager` 设置 `minecraft:overworld` 时钟速率，**不改变服务器 20 TPS** |

玩家行为（共 20 类）分别对三个域配置影响系数：

- 挖矿越密集 → 方块越快，生物和昼夜不变；
- 战斗越激烈 → 生物越快，方块不受影响；
- 聊天越多 → 世界时钟越慢；完全挂机 → 世界时钟略微加速；
- 每个动作、每个域的系数、采样窗口、平滑、上下限全部可配置。

26.3 版本要点：

- **20 类玩家行为**：新增进食/饮用（EAT）与合成取物（CRAFT）；
- **高级红石修复**：不启用 / 一般修复 / 强制统一；
- **重生点强加载多人修复**：每个在线玩家的圆形范围完整加载；
- **纯客户端可用**：单人 / 局域网主机只装客户端即可（游戏内置服务端执行逻辑）；
- **YACL 图形设置界面**（可选依赖），支持 Mod Menu 与 F7 打开；
- **客户端 HUD 独立配置**：位置、缩放、透明度、边框、标题、目标箭头、小数位、快捷键等；
- **多人 OP 配置同步**：远程服主可在 YACL 界面里直接修改服务器配置。

### 重生点强加载

以每个在线玩家的重生点（未设置则世界出生点）为中心，按区块半径圆形强加载；半径 0-16，默认 2，默认关闭。命令 /chronoflux forceload status|on|off|radius <0-16>；关闭只释放本模组加载的区块。

### 红石修复（仅管理员）

高级分类三挡：不启用 / 一般修复（列表中实体跟随 BLOCK 速度）/ 强制统一（所有非玩家实体跟随 BLOCK 速度）。列表可编辑；命令 /chronoflux redstone status|off|normal|force|list <ids>。

![ChronoFlux HUD](docs/images/hud-26.3-2x.png)

---

## 1. 纯客户端运行说明（重要）

| 场景 | 是否可用 | 说明 |
|---|---|---|
| **单人游戏** | ✅ 完全可用 | 客户端模组运行在集成服务端内；我们已在纯客户端单人世界实测 HUD 与三域效果。 |
| **局域网联机（自己开房）** | ✅ 主机装模组即可 | 逻辑在主机集成服务端执行。 |
| **远程多人服（服务端未装）** | ⚠️ 只能改客户端 HUD | 无法改变服务端 tick；客户端会显示“服务器未安装模组”提示，配置界面只提供 HUD 设置。 |
| **远程多人服（服务端已装）** | ✅ 完整可用 | HUD 通过服务端同步；OP 还可用 YACL 编辑服务器配置。 |
| **原版客户端连已装模组的服务器** | ✅ 机制生效 | 只是没有 HUD；无需客户端安装。 |

> “纯客户端”无法在别人的原版服务器上改变世界速度，这是由 Minecraft 客户端-服务端架构决定的；任何本地修改都会导致不同步。ChronoFlux 不会做客户端欺骗式改动。

---

## 2. 安装

> 26.3 是 Mojang 官方未混淆版本：开发需 Gradle **9.6.0**、Loom **1.17.21**、Mojang mappings；旧 1.21.1 构建的 jar 不能通过改 `fabric.mod.json` 强行加载。
> 专用服务端建议设置 `pause-when-empty-seconds=0`，否则无玩家 60 秒后模拟会暂停（26.x 新默认行为）。

### 环境

- Minecraft **26.3**
- Fabric Loader **>= 0.19.5**（实测 0.20.1）
- Fabric API **0.167.0+26.3**
- Java **25**（Minecraft 26.x 最低要求）

### 必需

把 `chronoflux-26.3-3.1.0+26.3.jar` 和 Fabric API 0.167.0+26.3 放进 `mods/`：

- 服务端：世界速度与三域逻辑生效；
- 客户端（可选）：HUD 与设置界面；
- 单人：只装客户端即可。

### 可选（图形设置界面）

- **YACL**（YetAnotherConfigLib）**>= 3.9.5+26.3**
- **Mod Menu** **>= 21.0.1**（推荐，用于在 Mods 列表里找到设置按钮）

不装 YACL 时，模组完全正常：JSON 配置、`/chronoflux` 命令、HUD 都不受影响。

### 构建

```bash
export JAVA_HOME=/path/to/jdk-25
./gradlew build
# build/libs/chronoflux-26.3-3.1.0+26.3.jar
```

---

## 3. 图形设置界面（YACL）

安装了 YACL 后：

- 按 **F7** 打开设置；
- 或 Mod Menu → ChronoFlux → 齿轮图标。

界面左侧分类：

| 分类 | 内容 |
|---|---|
| **HUD (client)** | 显示开关、X/Y、缩放、背景不透明度、边框、标题、目标箭头、文字阴影、小数位、缺模组提示、**打开按键设置** |
| **General** | 总开关、调试日志、全局灵敏度、采样窗口/计算间隔/聚合方式、平滑半衰期 |
| **Limits** | MOB / BLOCK / WORLD 的最小/最大倍率 |
| **Domains** | 实体/方块/世界三个域的实现开关与硬上限 |
| **Actions** | 20 个动作的启用开关 + MOB/BLOCK/WORLD 三个系数 |
| **Advanced** | 命令/编辑权限等级 |

- 单人 / 局域网主机：直接编辑本机 `config/chronoflux.json`，保存后立即生效；
- 远程服务器：保存会以 OP 权限同步到服务端；非 OP 只能看到 HUD 分类与只读提示；
- 服务器未装 ChronoFlux：只显示 HUD 分类，并提示服务器未安装。

![YACL HUD 设置](docs/images/yacl-26.3.png)



---

## 4. 它是怎么算的

### 4.1 采样

每个服务器 tick 把每名玩家的行为计入滑动窗口：

- `sampling.windowTicks`：窗口长度，20 tick = 1 秒（默认 100 tick = 5 秒，最大 12000 tick = 10 分钟）；
- `sampling.evaluateEveryTicks`：多久重新计算一次目标倍率（默认 20 tick = 1 秒）；
- `sampling.aggregation`：`AVERAGE`（每人平均，默认）、`SUM`（相加）、`MAX`（最活跃玩家主导）。

行为速率单位：`blocks/s`、`hits/s`、`messages/s`，或 `seconds/s`（潜行/挂机，0~1 时间占比）。

### 4.2 目标倍率

```
logContribution_d = Σ_a  rate_a × coefficient_{a,d} × sensitivity
target_d          = clamp( exp(logContribution_d), min_d, max_d )
```

正系数加速，负系数减速；多个动作在对数空间叠加；`limits` 做最终夹紧。

例：挖矿 2 块/秒，`mine.block = 0.12` → 方块目标 `exp(0.24) = 1.27x`。

### 4.3 平滑

```
current += (target - current) × (1 - 0.5^(1 / halfLifeTicks))
```

默认半衰期 40 tick（2 秒），0 = 立即生效。

### 4.4 三个域的应用

- **MOB**：每个服务器 tick 累积 `mob倍率`，取整执行实体 tick；0 则跳过。玩家默认永远只 tick 一次。
- **BLOCK**：
  - 随机刻：`ServerWorld.tickChunk` 重复/跳过；
  - 方块实体：`World.tickBlockEntities` 重复/跳过；
  - 计划刻：`WorldTickScheduler.scheduleTick` 调度时把延迟按 `1/block倍率` 缩放，红石/流体/漏斗随之变化，**不修改世界总时间**。
- **WORLD**：设置 26.3 `minecraft:overworld` world clock 的 rate；客户端通过 full sync packet 同步，`world.time` 与 TPS 保持不变。

---

## 5. 配置

### 5.1 服务端配置 `config/chronoflux.json`

首次启动写入全部默认值。示例（节选）：

```json
{
  "enabled": true,
  "debug": false,
  "sampling": { "windowTicks": 100, "evaluateEveryTicks": 20, "aggregation": "AVERAGE" },
  "smoothing": { "halfLifeTicks": 40.0 },
  "sensitivity": 1.0,
  "limits": {
    "mob":   { "min": 0.25, "max": 4.0 },
    "block": { "min": 0.25, "max": 4.0 },
    "world": { "min": 0.10, "max": 8.0 }
  },
  "actionSlots": ["", "", "", ""],
  "activeActionSlot": -1,
  "domainOptions": {
    "onlyWhenPlayersOnline": true,
    "entity": { "affectPlayers": false, "maxTicksPerTick": 4 },
    "block":  { "randomTicks": true, "scheduledTicks": true, "blockEntities": true, "maxPassesPerTick": 4 },
    "world":  { "dayNight": true }
  },
  "actions": {
    "mine": { "enabled": true, "unit": "blocks/s",
              "coefficients": { "mob": 0.02, "block": 0.12, "world": 0.02 } },
    "chat": { "enabled": true, "unit": "messages/s",
              "coefficients": { "mob": -0.02, "block": 0.0, "world": -0.8 } }
  },
  "commands": { "permissionLevel": 2 }
}
```

### 5.2 客户端配置 `config/chronoflux-client.json`

HUD 只属于客户端，不再由服务端下发：

```json
{
  "hudEnabled": true,
  "x": 6,
  "y": 6,
  "scale": 1.0,
  "backgroundOpacity": 0.63,
  "showBorder": true,
  "showTitle": true,
  "showTargets": true,
  "textShadow": true,
  "decimals": 2,
  "showUnavailableHint": true
}
```

### 5.3 默认动作与系数

| 动作 | 含义 | 单位 | MOB | BLOCK | WORLD |
|---|---|---|---|---|---|
| `move` | 水平行走 | blocks/s | 0.010 | 0 | 0.006 |
| `sprint` | 冲刺距离 | blocks/s | 0.014 | 0 | 0.008 |
| `jump` | 起跳 | jumps/s | 0.025 | 0 | 0.012 |
| `mine` | 破坏方块 | blocks/s | 0.020 | **0.120** | 0.020 |
| `place` | 放置方块 | blocks/s | 0.010 | **0.070** | 0.010 |
| `attack` | 命中生物 | hits/s | **0.080** | 0 | 0.015 |
| `kill` | 击杀 | kills/s | **0.400** | 0 | 0.040 |
| `hurt` | 受伤 | hits-taken/s | 0.150 | 0 | 0.030 |
| `use_item` | 使用物品 | uses/s | 0.020 | 0.020 | 0.010 |
| `interact` | 右键交互 | interactions/s | 0.010 | 0.045 | 0.006 |
| `container` | 容器点击 | clicks/s | 0 | 0 | -0.030 |
| `hotbar` | 快捷栏切换 | switches/s | 0 | 0 | 0 |
| `chat` | 聊天 | messages/s | -0.020 | 0 | **-0.800** |
| `sneak` | 潜行时长 | seconds/s | -0.020 | 0 | -0.120 |
| `sleep` | 上床 | events/s | -0.100 | 0 | -0.200 |
| `death` | 死亡 | deaths/s | -0.150 | 0 | **-2.000** |
| `xp` | 经验 | points/s | 0.002 | 0 | 0.001 |
| `idle` | 完全无操作 | seconds/s | 0.010 | 0 | **0.100** |

### 5.4 常见改法

- 只让挖矿影响方块：`mine.block = 0.2`，其余 `mine` 系数为 0；
- 战斗加速生物：`attack.mob = 0.15`、`kill.mob = 1.0`；
- 聊天强力减速世界：`chat.world = -2.0`，或提高 `sensitivity`；
- 禁止减速：所有负系数设 0，或 `limits.*.min = 1.0`；
- 单人灵敏模式：`windowTicks: 60`、`halfLifeTicks: 20`；
- 多人：`aggregation: "MAX"` 让最活跃玩家主导。

完整字段说明见 [docs/CONFIG.md](docs/CONFIG.md)。

### 5.5 时序码与 4 个本地槽位

“时序码”只打包 **20 个 actions**（启用开关 + mob/block/world 三个系数），不包含采样、平滑、上下限等其它设置：

- 格式：CFX1- + URL-safe Base64，带版本号与 CRC32 校验，防复制截断；
- 长度实测 **280 字符**（上限 512；超过上限会放弃导出并提示，不会生成半截码）；
- 本地最多 4 个槽位，存在服务端配置的 actionSlots 中，activeActionSlot 记录当前槽位；
- 按 **F6** 循环到下一个已保存槽位，并提示“已切换到配置X”；YACL 的“时序码 / 槽位”分类里有“管理槽位…”按钮，打开四行“配置名 [保存] [应用]”管理页；
- 槽位只改变 actions；采样、上下限、时间窗口与其它配置保持不变。

---

## 6. 命令

需要 `commands.permissionLevel`（默认 2，即 OP）。

| 命令 | 作用 |
|---|---|
| `/chronoflux status` | 三域当前倍率、目标、贡献排名 |
| `/chronoflux reload` | 热重载 JSON |
| `/chronoflux on` / `off` | 启用/停用 |
| `/chronoflux set <action> <domain> <value>` | 修改并保存系数 |
| `/chronoflux actions` | 列出全部动作 |
| `/chronoflux slot list` | 查看 4 个槽位状态 |
| `/chronoflux slot save <1-4>` | 将当前 actions 存到槽位 |
| `/chronoflux slot load <1-4>` | 从槽位载入 actions |
| `/chronoflux slot next` | 切换到下一个已保存槽位 |
| `/chronoflux code export` | 导出当前 actions 时序码 |
| `/chronoflux code import <code>` | 导入时序码（只替换 actions） |
| `/chronoflux simulate <action> <rate> [seconds]` | 调试：注入虚拟行为 |
| `/chronoflux force <domain> <multiplier> [seconds]` | 调试：强制倍率 |
| `/chronoflux reset` | 清除调试覆盖 |

---

## 7. HUD 与快捷键

- **F8**：显示/隐藏 HUD（状态会保存到客户端配置）；
- **F7**：打开设置界面（需要 YACL）；
- **F6**：切换到下一个已保存的 actions 槽位；
- 快捷键都在 **选项 → 控制 → ChronoFlux** 分类里，可改键；YACL 的 HUD 分类里也有“打开按键设置”按钮；
- HUD 详细设置（位置、缩放、透明度、边框、标题、目标箭头、阴影、小数位、缺模组提示）全部在 YACL 的 HUD 分类或客户端 JSON 中；
- 服务端未安装模组时，客户端会显示一行“服务器未安装模组”提示（可在 HUD 设置中关闭）。

---

## 8. 目录结构

```
src/main/java/com/chronoflux/
  ChronoFlux.java / ChronoFluxRuntime.java / ChronoFluxHooks.java
  core/       滑窗、速率聚合、速度引擎（纯逻辑）
  config/     ChronoConfig、ConfigJson、ConfigManager
  behavior/   行为事件
  command/    命令
  mixin/      ServerWorld / World / 调度器 / 网络包 / 物品
  net/        HUD 与配置同步 payload
  client/     HUD、YACL 屏幕、客户端配置、Mod Menu
docs/         设计、配置、测试、截图
testbed/      RCON / mineflayer 验证脚本
```

---

## 9. 限制与注意事项

1. **服务器 TPS 固定 20**；缩放的是各子系统时间流速。
2. 计划刻延迟最小 1 tick，1 tick 脉冲无法更快。
3. 骑乘乘客由载具带着 tick；载具带玩家时不会被冻结。
4. 玩家默认不受 MOB 域影响；`affectPlayers=true` 为实验性。
5. 随机刻的额外执行会连带 `tickChunk` 的雷暴/冰雪判断。
6. **天气**不参与三个域。
7. 高倍率会按比例增加实体/方块 tick 开销；请按 CPU 调整硬上限。
8. **远程服务器的配置编辑需要 OP**；非 OP 只能改客户端 HUD。
9. **YACL 是可选依赖**；没有 YACL 时用 JSON 与命令。
10. 远程服务器未装模组时，客户端无法改变世界速度（架构限制）。

---

## 10. 测试

3.1.0：20 actions、红石修复、强加载多人修复；构建/单元测试通过。

- 单元测试 **25 项通过**；
- 26.3 专用服务器（真实 jar）：世界时钟 5x 实测 100 tick/s，实体 3x，方块实体 4x；
- 时序码实测 280 字符；槽位 1 保存/载入/next 正常，修改系数后载入可恢复，坏码被拒绝；
- 26.3 图形客户端：纯客户端单人世界 HUD 实测 `MOB 1.01x / BLOCK 1.00x / WORLD 1.11x`；
- YACL 3.9.7 图形界面实测：HUD / General / Limits / Domains / Actions / Advanced 六个分类，HUD 选项正常；
- 远程 OP 配置同步仍在真实机器上待验证（本容器同时跑 26.3 客户端+服务端会 OOM）。

详见 [docs/TESTING.md](docs/TESTING.md)。

---

## 11. 许可

MIT。见 [LICENSE](LICENSE)。
