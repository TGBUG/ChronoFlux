# 配置参考

ChronoFlux 有两份配置（26.3 构建）：

| 文件 | 范围 | 内容 |
|---|---|---|
| `config/chronoflux.json` | 服务端（权威） | 采样、平滑、三域上下限、动作系数、权限 |
| `config/chronoflux-client.json` | 客户端 | HUD 开关/位置/缩放/样式/小数位/缺模组提示 |

首次启动自动生成，包含全部默认值。

- 手动改服务端文件后执行 `/chronoflux reload`；客户端文件在重启后生效。
- 安装 YACL 后，按 **F7** 或 Mod Menu 齿轮即可图形化编辑；单人/局域网主机直接写本地文件，远程 OP 会同步到服务器。
- 文件损坏时：加载失败会在日志里打印具体原因，并继续使用内存中的上一份/默认配置，不会导致服务器崩溃。

---

## 图形界面（可选，YACL）

- 依赖：YACL `>=3.9.5+26.3` + Mod Menu `>=21.0.0`（推荐）
- 打开方式：**F7** 或 Mod Menu → ChronoFlux → 齿轮
- 单人 / 局域网：编辑本地服务端配置 + 客户端 HUD
- 远程 OP：编辑服务器配置（经 `chronoflux:config_save` 同步，权限由 `commands.permissionLevel` 控制）
- 远程非 OP：只显示 HUD 分类和只读提示
- 服务器未装模组：只显示 HUD 分类

---

## 顶层

| 字段 | 类型 | 默认 | 说明 |
|---|---|---|---|
| `enabled` | bool | `true` | 总开关。关闭时三个域都立刻回到 1.0x。 |
| `debug` | bool | `false` | 每次评估（默认 1 秒）往日志打印一行当前速率与目标倍率。调试完请关闭。 |
| `sensitivity` | double | `1.0` | 全局灵敏度，乘到所有系数上。0 表示禁用行为影响，2 表示效果翻倍。范围 0~100。 |
| `actions` | object | 20 项 | 每个动作的开关、单位说明和三个系数。 |
| `actionSlots` | array<string> | 4 个空串 | 本地动作槽位，每项一个 CFX1- 时序码。 |
| `forceLoad.enabled` | bool | false | 高级：重生点圆形强加载开关；仅管理员可改。 |
| `forceLoad.radiusChunks` | int | 2 | 圆形半径（区块，0-16）。 |
| `forceLoad.managed` | array<string> | [] | 内部记录：本模组强加载的 维度|x|z 列表，用于重启后释放。 |
| `redstoneFix.mode` | string | OFF | 高级：OFF / NORMAL / FORCE_UNIFY；红石修复挡位。 |
| `redstoneFix.entityTypes` | array<string> | 矿车/掉落物/村民等 | NORMAL 下改用 BLOCK 速度的实体 ID 列表。 |
| `actionSlotNames` | array<string> | 4 个空串 | 四个槽位的显示名；空串时显示“配置N”。 |
| `activeActionSlot` | int | -1 | 当前槽位（0-3，-1 表示无）。 |
| `commands` | object | 见下 | 命令/图形界面编辑权限等级。 |

---

## sampling（采样）

| 字段 | 默认 | 范围 | 说明 |
|---|---|---|---|
| `windowTicks` | `100` | 20~12000 | 滑动采样窗口长度，20 tick = 1 秒。100 = 5 秒。 |
| `evaluateEveryTicks` | `20` | 1~windowTicks | 每隔多少 tick 重新计算目标倍率；只影响计算频率，不影响平滑。 |
| `aggregation` | `"AVERAGE"` | AVERAGE/SUM/MAX | 多人合并方式：平均值 / 总和 / 最活跃者。 |

速率换算：`rate = 窗口内计数 / (windowTicks / 20)`。

窗口越长越平滑但反应越慢；`evaluateEveryTicks` 越小，目标更新越频繁，CPU 开销略增。

---

## smoothing（平滑）

| 字段 | 默认 | 范围 | 说明 |
|---|---|---|---|
| `halfLifeTicks` | `40.0` | 0~12000 | 指数逼近的半衰期。0 = 立即跳到目标；40 tick = 2 秒走完一半差距。 |

---

## limits（各域上下限）

```json
"limits": {
  "mob":   { "min": 0.25, "max": 4.0 },
  "block": { "min": 0.25, "max": 4.0 },
  "world": { "min": 0.10, "max": 8.0 }
}
```

- `min`：减速下限，设成 1.0 就禁止减速；
- `max`：加速上限，设成 1.0 就禁止加速；
- 实际生效值还会被 `domainOptions.entity.maxTicksPerTick` / `block.maxPassesPerTick` 限制（因为实体/方块只能整 tick 执行，最多 8 次/tick）。

范围：`min` 0.05~16（world 为 0~32），`max` 不小于 `min`。非法值会被自动交换/夹紧。

---

## domainOptions（各域实现开关）

```json
"domainOptions": {
  "onlyWhenPlayersOnline": true,
  "entity": { "affectPlayers": false, "maxTicksPerTick": 4 },
  "block":  { "randomTicks": true, "scheduledTicks": true,
              "blockEntities": true, "maxPassesPerTick": 4 },
  "world":  { "dayNight": true }
}
```

| 字段 | 默认 | 说明 |
|---|---|---|
| `onlyWhenPlayersOnline` | `true` | 无人在线时三个域都强制 1.0x。设为 false 后，`/chronoflux simulate` 等调试注入在无人在线时也能生效；正常玩法建议保持 true。 |
| `entity.affectPlayers` | `false` | 是否让玩家自己也多 tick/少 tick。默认关闭以免客户端移动回弹；打开属于实验性功能。 |
| `entity.maxTicksPerTick` | `4` | 每 tick 最多额外执行多少次实体 tick（1~8）。 |
| `block.randomTicks` | `true` | 是否让随机刻（作物、火焰、树叶等）跟随方块速度。 |
| `block.scheduledTicks` | `true` | 是否让计划刻（红石、流体）跟随方块速度。 |
| `block.blockEntities` | `true` | 是否让方块实体（熔炉、漏斗、刷怪笼等）跟随方块速度。 |
| `block.maxPassesPerTick` | `4` | 每 tick 最多额外执行多少次随机刻/方块实体 tick（1~8）。 |
| `world.dayNight` | `true` | 是否让昼夜时钟跟随世界速度。 |

> 注意：关闭某个 `block.*` 子开关只会让它保持原速，不会改变系数和目标值的显示。

---

## actionSlots / 时序码

- 最多 4 个槽位；每项保存一个只包含 20 个 actions 的紧凑代码（前缀 CFX1-，URL-safe Base64 + CRC32，实测约 280 字符）。
- 代码上限 512 字符；超过上限时导出直接失败并提示，不会写入半截数据。
- 导入只替换 actions；sampling、smoothing、limits、domainOptions 保持不变。
- 强加载命令：/chronoflux forceload status|on|off|radius <0-16>；高级 UI 同样只有管理员可编辑。
- 红石修复命令：/chronoflux redstone status|off|normal|force|list <ids>。
- 命令：/chronoflux slot save <1-4>、/chronoflux slot load <1-4>、/chronoflux slot next、/chronoflux code export、/chronoflux code import <code>。
- 快捷键 F6 循环到下一个已保存槽位，并在 HUD 提示“已切换到配置X”（若命名则显示名字）；YACL 的“时序码 / 槽位”分类里有“管理槽位…”按钮，打开四行“配置名 [保存] [应用]”管理页。

## actions（动作系数）

每个条目：

```json
"mine": {
  "enabled": true,
  "_comment": "说明文字",
  "unit": "blocks/s",
  "coefficients": { "mob": 0.02, "block": 0.12, "world": 0.02 }
}
```

- `enabled=false`：该动作的速率仍会被采样（HUD/调试可见），但不参与计算；
- `coefficients`：自然对数单位，每 1 单位/秒的贡献；正数加速，负数减速；
- 系数范围 -50~50；
- `unit`、`_comment` 只是说明，不影响运行。

### 全部动作

时序码当前为 CFX1 v2（20 actions）；3.0 的 v1（18 actions）旧码仍可导入，新增的 EAT/CRAFT 取默认值。

| 动作 | 触发条件 | 单位 | 默认 MOB / BLOCK / WORLD |
|---|---|---|---|
| `move` | 每 tick 水平位移（0 < 距离 < 8，忽略传送） | blocks/s | 0.010 / 0 / 0.006 |
| `sprint` | 冲刺时的水平位移 | blocks/s | 0.014 / 0 / 0.008 |
| `jump` | 从地面起跳（Y 上升 > 0.05 且离地） | jumps/s | 0.025 / 0 / 0.012 |
| `mine` | 方块破坏成功 | blocks/s | 0.020 / 0.120 / 0.020 |
| `place` | 方块放置成功 | blocks/s | 0.010 / 0.070 / 0.010 |
| `attack` | 对生物发起攻击 | hits/s | 0.080 / 0 / 0.015 |
| `kill` | 击杀生物（伤害来源为玩家） | kills/s | 0.400 / 0 / 0.040 |
| `hurt` | 玩家受到 >0 伤害 | hits-taken/s | 0.150 / 0 / 0.030 |
| `use_item` | 物品使用返回接受（吃、投掷、药水、桶…） | uses/s | 0.020 / 0.020 / 0.010 |
| `interact` | 右键方块/实体（主手） | interactions/s | 0.010 / 0.045 / 0.006 |
| `container` | 容器/背包槽位点击 | clicks/s | 0 / 0 / -0.030 |
| `hotbar` | 切换快捷栏槽位 | switches/s | 0 / 0 / 0 |
| `chat` | 聊天消息 | messages/s | -0.020 / 0 / -0.800 |
| `sneak` | 潜行时长 | seconds/s | -0.020 / 0 / -0.120 |
| `sleep` | 上床（进入床的瞬间） | events/s | -0.100 / 0 / -0.200 |
| `death` | 玩家死亡 | deaths/s | -0.150 / 0 / -2.000 |
| `xp` | 获得经验点数 | points/s | 0.002 / 0 / 0.001 |
| `idle` | 该 tick 没有任何其他动作 | seconds/s | 0.010 / 0 / 0.100 |
| `eat` | 进食/饮用完成 | items/s | 0.015 / 0 / 0.004 |
| `craft` | 从合成结果槽取物 | items/s | 0.005 / 0.020 / 0.004 |

`idle` 和 `sneak` 的速率是 0~1 的时间占比；其余是事件/距离/点数每秒。

---

## 客户端配置 `config/chronoflux-client.json`

HUD 完全属于客户端，服务端只同步三个倍率数值（每 10 tick 一次）。

| 字段 | 默认 | 范围 | 说明 |
|---|---|---|---|
| `hudEnabled` | `true` | bool | 是否显示 HUD；F8 切换并写回此字段。 |
| `x` / `y` | `6` / `6` | -4096~4096 | HUD 左上角位置（GUI 像素，缩放前）。 |
| `scale` | `1.0` | 0.5~3.0 | HUD 缩放。 |
| `backgroundOpacity` | `0.63` | 0~1 | 面板背景不透明度；0 完全透明。 |
| `showBorder` | `true` | bool | 是否绘制细边框。 |
| `showTitle` | `true` | bool | 是否显示 ChronoFlux 标题行。 |
| `showTargets` | `true` | bool | 是否显示目标倍率箭头。 |
| `textShadow` | `true` | bool | 文字阴影。 |
| `decimals` | `2` | 0~4 | 倍率小数位。 |
| `showUnavailableHint` | `true` | bool | 连接未安装模组的服务器时显示提示。 |

### 快捷键

- **F8**：显示/隐藏 HUD（写入 `hudEnabled`）；
- **F7**：打开设置界面（需要 YACL）；
- 两者都在 **选项 → 控制 → ChronoFlux** 分类中，可自由改键；YACL 的 HUD 分类提供“打开按键设置”按钮；
- 快捷键由 Minecraft 原生按键系统管理，与客户端配置分开。

---

## commands

| 字段 | 默认 | 范围 | 说明 |
|---|---|---|---|
| `permissionLevel` | `2` | 0~4 | `/chronoflux` 所需权限等级。0 表示所有人可用。 |

---

## 调参示例

### 挖矿驱动方块加速，其它域完全不动

```json
"limits": {
  "mob":   { "min": 1.0, "max": 1.0 },
  "block": { "min": 0.5, "max": 3.0 },
  "world": { "min": 1.0, "max": 1.0 }
},
"actions": {
  "mine":  { "coefficients": { "mob": 0.0, "block": 0.22, "world": 0.0 } },
  "place": { "coefficients": { "mob": 0.0, "block": 0.0,  "world": 0.0 } }
}
```

### 战斗时间膨胀

```json
"actions": {
  "attack": { "coefficients": { "mob": 0.12, "block": 0.0, "world": 0.0 } },
  "kill":   { "coefficients": { "mob": 0.8,  "block": 0.0, "world": 0.0 } },
  "hurt":   { "coefficients": { "mob": 0.3,  "block": 0.0, "world": 0.0 } }
}
```

### 聊天惩罚 + 挂机奖励

```json
"aggregation": "MAX",
"actions": {
  "chat": { "coefficients": { "mob": 0.0, "block": 0.0, "world": -2.0 } },
  "idle": { "coefficients": { "mob": 0.0, "block": 0.0, "world": 0.25 } }
}
```

### 只允许变快

```json
"limits": {
  "mob":   { "min": 1.0, "max": 3.0 },
  "block": { "min": 1.0, "max": 3.0 },
  "world": { "min": 1.0, "max": 4.0 }
}
```

---

## 排错

- **改了配置没反应**：`/chronoflux reload`；确认 `enabled=true`；确认有玩家在线（`onlyWhenPlayersOnline`）。
- **日志里出现 JSON 解析错误**：按提示修好文件后 reload；损坏期间运行的是上一份内存配置。
- **倍率一直是 1.0x**：检查 `actions.<id>.enabled`、`coefficients`、`sensitivity`、`limits`，以及对应动作是否真的在发生；用 `debug=true` 看速率。
- **行为有变化但幅度太小**：调大 `sensitivity` 或目标动作的系数；注意系数的单位是「每 1 单位/秒」。
- **性能下降**：降低 `maxTicksPerTick` / `maxPassesPerTick`，或把 `limits.*.max` 调到 2.0 以下；`windowTicks` 大对小 CPU 开销影响很小。
- **多人服务器有人挂机拉低/拉高**：确认 `aggregation`；`SUM` 会让人数直接放大速率。
