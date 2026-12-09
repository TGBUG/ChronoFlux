# ChronoFlux 设计（NeoForge 1.21.1）

ChronoFlux 不改变服务器 20 TPS，只改变三个子系统各自的时间流速。

## 三个域

| 域 | 实现 |
|---|---|
| MOB | 在 `ServerLevel.tickEntity` 前后增加/跳过实体 tick 次数 |
| BLOCK | 随机刻重复执行、计划刻延迟缩放、方块实体额外 tick |
| WORLD | 按累积量推进 `Level` 的昼夜时钟 |

实体 tick 次数按倍率累加器取整；红石修复命中时改用 BLOCK 步数，使实体与方块计划刻同步。

## 行为采样

玩家行为写入每玩家滑动窗口（20 个动作），每 `evaluateEveryTicks` 计算一次速率，再经聚合、平滑、上下限得到三域倍率。默认动作系数可用 JSON/YACL 修改。

采样来源：
- 原版统计/移动对比（MOVE/SPRINT/JUMP/SNEAK/IDLE）
- NeoForge 事件与 mixin：MINE/PLACE/ATTACK/KILL/HURT/USE_ITEM/INTERACT/CONTAINER/HOTBAR/CHAT/SLEEP/DEATH/XP
- EAT/CRAFT：`ItemStack.finishUsingItem` 与 `ResultSlot.onTake`

## 强加载

`ForcedChunkManager` 每 5 秒读取在线玩家重生点（无则世界出生点），按圆形区块半径强加载；只释放本模组强加载的区块。游戏侧键使用 `ChunkPos.asLong`，避免与自定义打包格式混用。

## 红石修复

`redstoneFix.mode`：
- OFF：实体走 MOB 步数；
- NORMAL：`redstoneFix.entityTypes` 列表中的实体走 BLOCK 步数；
- FORCE_UNIFY：所有非玩家实体走 BLOCK 步数。

玩家不参与强制统一；载有玩家的载具沿用安全规则。

## 时序码

CFX1 v2 编码 20 个动作的启用与三域系数，CRC32 校验、URL-safe Base64；v1（18 actions）仍可解码，新增动作取默认值。

## 测试

见 [TESTING.md](TESTING.md) 与 [REDSTONE.md](REDSTONE.md)。
