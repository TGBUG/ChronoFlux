# 测试台（26.3）

ChronoFlux 26.3 的验证主要用 RCON + 图形客户端完成。本目录保留了开发期的脚本，注意版本差异。

## 可用

- `rcon.py`：极简 RCON 客户端，仍然适用于 26.3。
  ```bash
  python3 testbed/rcon.py "chronoflux status"
  ```
  默认端口 25575；26.3 测试服使用 25576 时可在 Python 中构造 `Rcon(port=25576)`。

## 26.3 命令差异

- 26.3 的 `/time` 改为 `/time query time`、`/time of <clock> ...`，不再有 `/time query daytime`。
- 26.3 服务端默认 `pause-when-empty-seconds=60`；无玩家测试要设为 0，否则实体/方块会在 60 秒后暂停。
- 26.3 实体 tick 通过 `tickNonPassenger`，物品 `Age`、熔炉 `cooking_time_spent` 可用于验证。
- 26.3 客户端需要 Java 25、Vulkan/OpenGL 新渲染后端；Xvfb 下建议安装 Mesa Vulkan 驱动并使用软件 llvmpipe。

## 不适用于 26.3

- `verify.py`：按 1.21.1 的 `/time query daytime` 与实体 NBT 编写，26.3 需改写。
- `bot_behavior.js` / `bot_packets.js` / `bot_config_sync.js`：mineflayer 4.x 面向 1.21.1，26.3 协议不兼容。
- 26.3 手动验收示例：
  ```text
  /chronoflux force world 5 20
  /time query time
  /chronoflux force mob 3 20
  /data get entity @e[type=item,limit=1] Age
  /chronoflux force block 4 20
  /data get block <x> <y> <z> cooking_time_spent
  ```

## 环境

- 服务端：Fabric 26.3，Loader 0.20.1，FAPI 0.167.0+26.3，RCON 开启。
- 客户端：Fabric 26.3，YACL 3.9.7，Mod Menu 21；软件渲染。
