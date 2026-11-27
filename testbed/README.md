# 测试台

用于在本地专用服务器/客户端上验证 ChronoFlux 的脚本，不属于模组运行时。

## 前置

- 服务端运行中，且 `server.properties` 开启 RCON：
  ```properties
  enable-rcon=true
  rcon.password=chrono
  rcon.port=25575
  ```
- 世界建议使用 flat，并执行一次 `forceload add 0 0`，让无玩家时实体/方块继续 tick。
- Python 3.8+；行为机器人需要 Node 18+ 与 `npm install mineflayer`。
- 图形界面测试需要 YACL 3.6.6+ 与 Mod Menu 11+；放到 `run/mods/`（Loom dev client）。
- 无头环境使用 Xvfb + Mesa llvmpipe；`scrot -u` 抓取 GL 窗口（普通 root 截图可能全黑）。

## 脚本

| 文件 | 作用 |
|---|---|
| `rcon.py` | 极简 RCON 客户端；也可单独使用：`python3 rcon.py "chronoflux status"` |
| `verify.py` | 自动化验收：世界时钟 5x/0.25x、实体 3x/0.5x、方块实体 4x、流体计划刻、行为注入。结束自动恢复配置。 |
| `bot_behavior.js` | mineflayer 机器人：移动/跳跃/潜行/聊天/挖掘/放置/攻击，用来产生真实玩家行为。 |
| `bot_packets.js` | 验证容器点击、快捷栏切换、经验获得。 |
| `bot_config_sync.js` | 尝试用原生协议机器人请求/提交配置；mineflayer 在 1.21.1 注册表解析上会先崩溃，仅作记录。 |

## 运行

```bash
python3 testbed/verify.py
cd testbed && node bot_behavior.js   # 需要先 npm install mineflayer
```

机器人日志里的 `PartialReadError ... ArmorTrimMaterial` 是 mineflayer 协议库对 1.21.1 注册表数据的解析问题，发生在动作完成之后，与模组无关。
