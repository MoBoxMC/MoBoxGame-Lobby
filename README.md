# MoBoxGame-Lobby

MoBoxGame Spigot 1.8.8 大厅交互插件。

## 已实现

- 游戏选择菜单、房间列表菜单、观战入口菜单。
- 可配置大厅基础物品：游戏菜单、玩家资料、离开队列、观战、返回大厅。
- `/queue <游戏ID>`、`/queue leave`、`/queue status`。
- 通过共享 `MoBoxGame-Lib` 插件的 `LibApi` 与 `moboxgame:network` 向 Proxy 发送队列、房间列表和返回大厅请求。
- 运行时通过 Bukkit ServicesManager 获取 `LibApi`，不创建 Lib 实例，也不停止共享 Lib。
- 接收并展示 Proxy 同步的房间快照、排队状态、预约结果和传送结果。
- 公共 `LobbyApi` 注册到 Bukkit ServicesManager，并提供 `LobbyApiProvider`。
- 显示玩家积分、等级、VIP；Level/VIP 均提供可选 Provider 接口。
- 检测到 `MoBoxGame-Level` 时通过反射自动接入其公开 API，并通过异步缓存读取积分与等级。
- 检测到 `MoBoxGame-VIP` 时通过 ServicesManager + 反射读取 `VipApi`，显示 VIP 等级、到期状态并写入排队 VIP 标记。
- VIP API 或 Provider 未接入时可按 LuckPerms 权限回退。
- `/lobby` 管理命令：重载、状态、打开菜单、查看房间、清理本地排队。
- 配置与消息全部文件化，默认模板带中文注释。
- 不使用 Redis。

## 命令

| 命令 | 权限 | 说明 |
|---|---|---|
| `/queue <游戏ID>` | `moboxgame.lobby.use` | 加入游戏队列 |
| `/queue leave` | `moboxgame.lobby.use` | 离开当前队列 |
| `/queue status` | `moboxgame.lobby.use` | 查看本地排队状态 |
| `/rooms [游戏ID]` | `moboxgame.lobby.use` | 查看 Proxy 同步的房间列表 |
| `/spectate [游戏ID] [房间ID]` | `moboxgame.lobby.spectate` | 打开观战入口或请求观战 |
| `/spawn` / `/hub` | `moboxgame.lobby.use` | 返回大厅出生点并通知 Proxy |
| `/lobby reload` | `moboxgame.lobby.admin` | 重载配置与消息 |
| `/lobby status` | `moboxgame.lobby.admin` | 查看运行状态 |
| `/lobby menu [玩家]` | `moboxgame.lobby.admin` | 打开游戏选择菜单 |
| `/lobby rooms [游戏ID]` | `moboxgame.lobby.admin` | 查看房间缓存 |
| `/lobby queue clear <玩家>` | `moboxgame.lobby.admin` | 清理玩家本地排队状态 |

## 配置文件

首次启动释放：

- `config.yml`
- `messages.yml`

配置项全部带中文注释。大厅菜单槽位、材料、名称、Lore、游戏入口、出生点、保护开关和刷新间隔均可在配置中修改。

配置键统一使用短横线：

- `config-version`
- `server-id`

旧配置的 `configVersion` 与 `server.id` 会作为迁移兼容读取，建议改回新键。

跨服协议版本和 `moboxgame:network` 通道由共享 `MoBoxGame-Lib` 的配置管理，Lobby 不再重复配置。

## 可选 Provider

`MoBoxGame-Level` 已通过 Bukkit `ServicesManager` 获取 `Level.API.MoBoxGameLevelApi` 并反射适配，不直接强转主类；也可以自行实现 `LobbyLevelProvider` 并通过 `ServicesManager` 注册。

`MoBoxGame-VIP` 已通过运行时反射自动适配 `VipApi`；也可以自行实现 `LobbyVipProvider` 并通过 Bukkit `ServicesManager` 注册。`vip.use-api` 可关闭自动接入。

没有 Level Provider 时显示“未接入”；VIP API 关闭或不可用时使用 `vip.permissions` 权限回退。Level API 查询在异步线程执行并按 `level.cache-seconds` 缓存。

## 构建

仓库使用 Maven Wrapper，Java 8 字节码目标：

```powershell
.\build.ps1
```

工作区已安装 Lib 时，脚本会默认使用：

```text
D:\CodeX\Projects\MoBoxGames\.m2repo
```

也可以显式指定：

```powershell
.\build.ps1 -LocalRepository "D:\CodeX\Projects\MoBoxGames\.m2repo"
```

产物：

```text
target/MoBoxGame-Lobby-0.1.0-SNAPSHOT.jar
```

插件 JAR 不再打入 `org/moboxmc/MoBoxGame/Lib/**`。部署时必须同时安装共享 `MoBoxGame-Lib` Spigot 插件，Lobby 通过 ServicesManager 消费 `LibApi`。

```text
plugins/
├─ MoBoxGame-Lib-0.1.0-SNAPSHOT.jar
└─ MoBoxGame-Lobby-0.1.0-SNAPSHOT.jar
```

Lobby 的 `config.yml` 与 `messages.yml` 仍由本插件独立加载；共享 Lib 的配置和消息不会替代 Lobby 本地文件。SnakeYAML 由共享 Lib 内部提供和重定位，Lobby POM 不声明 SnakeYAML。

## 公共 API

```java
LobbyApi api = LobbyApiProvider.get();
```

调用方只依赖 `LobbyApi`，不直接强转 `MoBoxGameLobby`。

## 文档

- 总体规划：`../Plan/总体开发规划.md`
- 本插件开发文档：`../Plan/MoBoxGame-Lobby-开发文档.md`
- Lib 开发文档：`../Plan/MoBoxGame-Lib-开发文档.md`

## 已知边界

- 房间状态权威在 Proxy；Proxy 未上线时菜单可打开，但房间列表为空。
- 观战请求复用 `ROOM_RESERVE` 并附带 `spectator=true`、`mode=spectator`，需要 Proxy 配合处理。
- 首版未实现 NPC 实体 AI；以菜单物品和命令作为入口，后续可增加配置点交互。
- `ROOM_RESERVE_RESULT` 若需要精确回传玩家，Proxy 应在消息目标中写 `player:<uuid>`，或在载荷中附带 `playerUuid`。

## GitHub Actions 自动构建

- push / pull request：自动执行 Maven 构建和测试。
- 推送 `v*` 标签：自动构建并创建 GitHub Release，附加 JAR 和 SHA256SUMS.txt。
- 构建流程会检查 JAR 不包含 Lib/SnakeYAML 类，并确认 `plugin.yml` 声明 `MoBoxGame-Lib` 依赖。

