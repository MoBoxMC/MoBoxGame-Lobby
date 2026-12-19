# MoBoxGame-Lobby

MoBoxGame Spigot 1.8.8 大厅交互插件，提供游戏选择、排队、房间列表和观战入口。

当前版本：`0.2.1`

## 功能

- 游戏选择菜单、房间列表菜单和观战入口。
- 大厅基础物品：游戏菜单、玩家资料、离开队列、观战。
- 加入队列、离开队列、查看排队状态。
- 查看 Proxy 同步的房间列表。
- 显示玩家积分、等级和 VIP 信息。
- VIP 独立页面：查看点券余额、当前生效等级和各档剩余时长，购买/续期并切换当前生效等级。
- 按权限组显示配置化玩家加入信息。
- 玩家进入大厅时显示无伤害烟雾效果。
- `/spawn` 返回大厅出生点，安全区越界时自动回城。
- 配置与消息全部文件化，默认文件带中文注释。

## 安装

### 环境要求

- Spigot 1.8.8
- 已安装共享插件 `MoBoxGame-Lib`
- 安装 `MoBoxGame-Menu` 以启用全部箱子菜单；缺少时大厅仍可启动，但菜单入口会提示服务未就绪
- Proxy 已配置大厅服务器、队列和房间同步
- 可选安装 `MoBoxGame-Level`、`MoBoxGame-VIP`、`MoBoxGame-Points`（VIP 购买需要 VIP 与 Points 同时就绪）

### 安装步骤

1. 将 `MoBoxGame-Lib`、`MoBoxGame-Menu` 和 `MoBoxGame-Lobby` 的 JAR 放入服务端 `plugins/` 目录。
2. 启动一次服务器，生成 `plugins/MoBoxGame-Lobby/config.yml` 和 `messages.yml`。
3. 修改 `config.yml` 中的 `server-id`、出生点和游戏入口。
4. 确认 `server-id` 与 Proxy 中的大厅服务器名一致。
5. 重启服务器或执行 `/lobby reload`。

```text
plugins/
├─ MoBoxGame-Lib-*.jar
├─ MoBoxGame-Menu-*.jar
└─ MoBoxGame-Lobby-*.jar
```

`MoBoxGame-Lib` 是必需依赖，缺少时 Lobby 不会启用。`MoBoxGame-Menu` 负责全部箱子菜单的会话、返回栈、分页、点击保护和材质适配；未安装时仅禁用 GUI，基础物品、命令、NPC 与队列仍可使用。

## 配置

首次启动会生成：

- `config.yml`
- `messages.yml`

### config.yml 主要配置

| 配置 | 说明 |
|---|---|
| `config-version` | 配置结构版本 |
| `server-id` | 当前大厅服务器 ID，必须与 Proxy 配置一致 |
| `join-message.enabled` | 是否替换玩家加入大厅时的默认信息，默认开启 |
| `join-message.default` | 未命中权限组时使用的登录信息，默认绿色 `&a` |
| `join-message.groups` | 按顺序匹配的权限组登录信息列表；管理员优先，各档使用独立颜色 |
| `login-effect.smoke.enabled` | 是否启用进入大厅的无伤害烟雾效果 |
| `login-effect.smoke.radius` | 烟雾粒子散布半径，默认 `1.5` |
| `login-effect.smoke.count` | 每次脉冲的粒子数量，默认 `12` |
| `login-effect.smoke.duration-ticks` | 烟雾持续时间，默认 `40` tick |
| `login-effect.smoke.interval-ticks` | 粒子脉冲间隔，默认 `10` tick |
| `login-effect.smoke.sound` | 可选的 Bukkit Sound 枚举名，留空不播放 |
| `spawn` | 大厅出生点世界、坐标和朝向 |
| `spawn.safe-zone.enabled` | 是否启用出生点安全区，默认开启 |
| `spawn.safe-zone.radius` | 安全区水平半径，默认 `100` 格 |
| `spawn.safe-zone.min-y` | 最低允许 Y 坐标，默认 `0` |
| `queue.permission-required` | 是否检查游戏排队权限，默认关闭 |
| `queue.status-reminder-seconds` | QUEUED/PENDING 状态提醒间隔，默认 `10` 秒 |
| `world.fixed-time.enabled` | 是否固定大厅世界时间，默认启用 |
| `world.fixed-time.time` | 固定时间刻，默认 `6000`，即正午 |
| `world.weather.disable-weather-cycle` | 是否关闭大厅世界天气变化，默认关闭 |
| `world.weather.clear` | 是否保持大厅世界晴天，默认关闭 |
| `hide.enabled` | 是否启用隐藏其他玩家功能 |
| `hide.default-hidden` | 新玩家是否默认隐藏其他玩家 |
| `hide.refresh-interval-seconds` | 重放隐藏状态的间隔，设置为 0 时不周期刷新 |
| `hide.item` | 隐藏功能大厅物品的开关、槽位、材质、名称和 Lore |
| `gamemode.enabled` | 是否强制大厅游戏模式 |
| `gamemode.mode` | 非绕过玩家使用的大厅游戏模式，默认 `ADVENTURE` |
| `gamemode.admin-bypass` | 是否允许管理员保留自己的游戏模式 |
| `gamemode.bypass-permission` | 绕过强制游戏模式的权限 |
| `gamemode.check-interval-seconds` | 游戏模式周期检查间隔 |
| `fly.enabled` | 是否启用 `/fly` |
| `fly.permission` | 公共飞行权限，默认 `moboxgame.fly`；`moboxgame.lobby.fly` 仍作为旧节点兼容别名 |
| `fly.allow-in-adventure` | 冒险模式下是否允许飞行 |
| `npcs.enabled` | 是否启用 NPC 右键绑定 |
| `npcs.cancel-trade` | 是否取消配置 NPC 的交易/原版交互 |
| `npcs.cooldown-millis` | 同一玩家重复右键同一 NPC 的冷却 |
| `npcs.entries` | NPC 类型、名称、坐标半径、命令和权限 |
| `lobby` | 加入时传送、清空背包、游戏模式和保护开关 |
| `lobby.protection.pvp` | 是否禁止大厅世界玩家对玩家伤害，默认开启 |
| `lobby.protection.admin-bypass` | 是否允许管理员绕过方块破坏/放置保护 |
| `lobby.inventory` | 大厅快捷栏物品的槽位、材料、名称和 Lore，普通槽位必须为 0-8 |
| `rooms` | 房间列表刷新间隔和菜单刷新行为 |
| `menu` | 菜单大小、填充物、房间图标、返回按钮和游戏入口；箱子 UI 由 `MoBoxGame-Menu` 统一绘制 |
| `menu.main-items` | 主菜单第六行观战入口 |
| `menu.profile` | 我的大厅资料菜单大小、中心槽位和返回槽位 |
| `menu.vip-entry` | 主菜单 VIP 入口，默认 49 格 |
| `menu.lobby-selector` | 第六行 53 格选择大厅按钮、大厅列表、权限和冷却 |
| `menu.games` | 游戏 ID、槽位、图标、排队权限、观战开关、`direct-server` 和直接进入权限 |
| `vip` | VIP 状态显示和权限回退 |
| `vip.shop` | VIP 页面大小、账户物品、六档价格/特权/继承文案和切换按钮 |
| `level` | 积分/等级读取和缓存 |

配置键统一使用短横线。旧配置中的 `configVersion`、`server.id` 仍可作为迁移兼容读取，但建议改为 `config-version`、`server-id`。

### messages.yml

所有玩家提示、菜单标题、房间状态、队列状态和管理命令帮助都在 `messages.yml` 中维护。支持 `&颜色代码` 和 `{name}` 命名占位符。

玩家加入大厅的登录信息单独在 `config.yml` 的 `join-message` 中配置，`messages.yml` 不重复维护。

## VIP 会员与点券购买

主菜单的 VIP 入口默认位于 49 格，打开独立 54 格 VIP 页面；返回按钮回到主菜单。购买与切换只需要 `moboxgame.lobby.use`，不要求玩家预先拥有 VIP。

账户信息物品（默认 4 格）显示：

- 玩家点券余额（来自 `MoBoxGame-Points`）
- 当前生效 VIP 等级与名称
- 六档 VIP 各自剩余时长，每档单独一行；某档为 0 时显示可配置的“已耗尽”
- 购买/切换操作状态和刷新提示

剩余时长使用人类可读中文格式，例如 `3天 4小时`、`12分钟`、`不足1分钟`、`已耗尽`；切换冷却结束时显示“可切换”。

六档默认价格与单次购买时长：

| 等级 | 档位 | 点券/月 | 默认时长 |
|---|---|---:|---:|
| 1 | VIP | 38 | 30 天 |
| 2 | VIP+ | 68 | 30 天 |
| 3 | SVIP | 138 | 30 天 |
| 4 | SVIP+ | 168 | 30 天 |
| 5 | MVP | 238 | 30 天 |
| 6 | MVP+ | 268 | 30 天 |

### 购买与续期

购买按钮默认位于 19-24 格，每个按钮显示 VIP 名称/等级、点券价格、该档配置的特权列表和继承说明：

- VIP 档标注“继承普通玩家（default）全部权限”；其余档标注“继承上一级（{previous}）全部权限”。
- 特权列表来自 `vip.shop.tiers.<等级>.benefits`，只填写已验证的能力。
- 点击后调用 `PointsApi.deduct`，扣款成功后再调用 `VipApi.grant`；同一等级已有剩余时长时会在该等级上续期。
- 购买高级档只增加目标档位时长，不撤销任何低级 VIP 权益。
- 授予失败时使用独立幂等键调用 `PointsApi.add` 全额退款，并在日志和玩家提示中保留扣款/退款键。
- 同一玩家同时只允许一个 VIP 购买或切换操作；余额不足、插件缺失或 API 未就绪时会给出友好提示。

### 切换当前生效等级

切换按钮默认位于 28-33 格，与上方 19-24 格购买按钮一一对应。切换只会改变“当前生效等级”，不会修改点券，也不会改变六档已经购买的各档剩余时长。

- 每个切换按钮显示该档剩余时长、当前生效 VIP、当前生效等级、切换冷却和点击提示。
- 当前生效、可切换、无剩余时长、冷却中和不可用状态使用不同颜色/文案区分。
- 点击先进行本地预检：目标档无剩余时长、已是当前生效或冷却中时直接提示；通过后异步调用 `VipApi.switchActive`。
- VIP 插件负责真正的 1 小时切换冷却和 LuckPerms 同步；Lobby 不修改权限组或各档余额。
- VIP API 返回 `SWITCH_COOLDOWN`、`TARGET_NOT_OWNED`、`ALREADY_ACTIVE` 或其他失败时显示对应提示，菜单保持可用。
- 切换成功会刷新页面和玩家资料；等待 API 返回期间不会阻塞主线程。

### VIP 页面配置

`vip.shop` 可修改 `duration-days`、`size`、`back-slot`、`info-item` 以及 `tiers.<1-6>`。每个档位包含：

- `slot`、`material`、`data`、`display-name`、`price-points`
- `benefits`：购买按钮逐行显示的特权列表
- `inherit-text`：继承说明，支持 `{previous}` 上一档名称
- `switch-item`：下一行切换按钮的槽位、材质、名称和 Lore

账户信息 Lore 支持 `{balance}`、`{current}`、`{current_level}`、`{remaining_vip}`、`{remaining_vip_plus}`、`{remaining_svip}`、`{remaining_svip_plus}`、`{remaining_mvp}`、`{remaining_mvp_plus}`、`{remaining_1}` 至 `{remaining_6}`、`{purchasing}`、`{switching}`。切换按钮 Lore 支持 `{remaining}`、`{current}`、`{current_level}`、`{cooldown}`、`{switch_cd}`、`{switch_status}`、`{switch_color}`、`{click_text}`、`{tier}`。

`VipApi` 需要 API 版本 3。若只安装旧版 VIP API（缺少 API 3 剩余时长/切换方法），页面会安全降级并提示不可用，不会崩溃；升级后把默认 `vip.shop` 配置和 `messages.yml` 的 `vip.shop` 段合并到现有文件。

## 玩家登录信息

`join-message.enabled` 默认开启。Lobby 会接管 `PlayerJoinEvent` 的原版加入信息，在 LuckPerms 权限组注入后延迟发送一条自定义登录信息；关闭后完全保留原版。

`join-message.groups` 按配置文件从上到下匹配，命中第一条拥有对应权限的组后立即停止。管理员组固定放在第一位，因此同时拥有管理员和 VIP 权限时优先显示管理员信息；`default` 组放在最后。没有命中任何组时使用 `join-message.default`。

默认颜色：

| 组 ID | 权限 | 颜色 |
|---|---|---|
| `admin` | `moboxgame.lobby.admin` | 红色 `&c` |
| `mvp_plus` | `group.mvp_plus` | 橙色 `&6` |
| `mvp` | `group.mvp` | 橙色 `&6` |
| `svip_plus` | `group.svip_plus` | 黄色 `&e` |
| `svip` | `group.svip` | 黄色 `&e` |
| `vip_plus` | `group.vip_plus` | 蓝色 `&9` |
| `vip` | `group.vip` | 蓝色 `&9` |
| `default` | `group.default` | 绿色 `&a` |

普通玩家、未命中权限组和 `join-message.default` 都使用绿色 `&a`；回退标签保持 `&8[&a大厅&8]`，`groups` 的 `default` 组标签保持 `&8[&a玩家&8]`。Spigot 1.8.8 没有独立的橙色代码，MVP 与 MVP+ 使用 `&6`。

默认配置继续使用 `groups[].id`、`groups[].permission`、`groups[].message` 三个字段，不新增 `color` 字段；颜色直接写在每组的 `message` 中，便于旧配置按组合并。组标签和 `{player}` 使用该组颜色，进入说明使用灰色 `&7`，`{server}` 保留白色 `&f`，`{online}` 保留绿色 `&a`。

升级已有配置时无需改变结构，只需按上表更新各组的 `message` 颜色，并确认 `admin` 位于 `groups` 第一位。

支持占位符：

- `{player}`：玩家名称
- `{group}`：命中的组 ID；未命中时为 `default`
- `{online}`：当前在线玩家数
- `{server}`：当前 `server-id`

支持 `&颜色代码`。每个玩家只显示一条登录信息，不支持额外的多行延迟提示。

从旧版升级时，需要把默认模板中的 `join-message` 段合并到现有 `config.yml`；插件不会覆盖已经存在的用户配置文件。

## 登录烟效

`login-effect.smoke` 默认开启，在玩家加入大厅或重生后延迟约 1 秒开始，避免传送后区块尚未加载。

- 使用 Spigot 1.8.8 的 `Effect.SMOKE`，只在玩家当前大厅世界附近生成粒子。
- 不会造成伤害、不会生成药水效果或实体，也不会向聊天栏发送提示。
- `radius` 控制散布半径，`count` 控制每次脉冲粒子数。
- `duration-ticks` 控制总持续时间，`interval-ticks` 控制脉冲间隔；设置为 `0` 时只生成一次脉冲。
- `sound` 填写 Java Bukkit `Sound` 枚举名，例如 `FIZZ`；留空表示不播放。音效只在烟雾开始时播放一次。
- 玩家离开大厅世界或退出服务器后，未完成的烟效任务会自动停止。
- 该功能不会修改 NPC、登录信息、Tab/Sidebar、队列或游戏模式。

从旧版升级时，需要把默认模板中的 `login-effect` 段合并到现有 `config.yml`。

## 大厅时间与天气

### 固定时间

`world.fixed-time.enabled` 默认为 `true`，`world.fixed-time.time` 默认为 `6000`（正午）。

启用后：

- 在插件启用、配置重载和玩家加入时设置大厅世界时间。
- 同时关闭大厅世界的 `doDaylightCycle`。
- 只处理大厅出生点所在世界；未配置出生点时只处理插件启动时选定的第一个已加载世界。
- 不会遍历或修改服务器上的其他世界。

`world.fixed-time.time` 使用 Minecraft 时间刻：

- `0`：清晨
- `6000`：正午
- `12000`：傍晚
- `18000`：午夜

### 天气

天气强制选项默认关闭，不会主动修改已有天气：

- `world.weather.disable-weather-cycle: true`：关闭大厅世界的天气变化。
- `world.weather.clear: true`：在启用、重载和玩家加入时保持大厅世界晴天。

现有 `lobby.protection.weather` 默认开启，只阻止大厅世界转为降雨；不会影响其他世界。

## 大厅保护

- `lobby.protection.damage` 默认开启，取消大厅世界中的所有伤害。
- `lobby.protection.pvp` 默认开启，专门兜底玩家对玩家伤害，包括玩家发射的弹射物。
- `lobby.protection.admin-bypass` 默认开启，拥有 `moboxgame.lobby.admin` 的管理员可绕过方块破坏/放置保护。
- 两个开关互相兼容：关闭全局伤害保护后，PvP 保护仍可单独生效。

## 菜单使用

### 主菜单

- 左键游戏图标：加入该游戏队列。
- 右键游戏图标：打开该游戏的房间列表。
- 生存大服入口位于槽位 29，点击后直接切换到配置的 `survival-01`，不走游戏队列。
- 塔科夫服务器入口未配置 `direct-server`，继续显示“筹备中/暂未开放”，点击不会发送排队或切换请求。
- 玩家资料物品：右键打开独立的“我的大厅资料”菜单；左键不会打开游戏选择菜单。
- 离开队列物品：离开当前游戏队列。
- 隐藏其他玩家物品：切换大厅其他玩家的实体可见性。
- 第六行左侧 45 格观战入口：打开全部游戏的观战菜单。
- 第六行中间 49 格 VIP 入口：打开 VIP 页面。
- 第六行右侧 53 格选择大厅按钮：打开大厅服务器列表。
- 主菜单不再提供“返回大厅”按钮；需要回到出生点时可使用 `/spawn`。

### 快捷栏布局

`lobby.inventory` 的普通物品槽位只能使用快捷栏 0-8。默认布局：

| 槽位 | 物品 |
|---|---|
| `0` | 游戏选择 |
| `2` | 观战入口 |
| `4` | 我的大厅资料 |
| `7` | 隐藏其他玩家 |
| `8` | 离开队列 |

快捷栏不再提供“返回大厅”物品；需要回到出生点时可使用 `/spawn`。旧配置中残留的返回大厅物品配置会被忽略，不会继续显示该物品。

如果旧配置中的物品槽位为 9-35，启动或 `/lobby reload` 时会记录警告并回退到对应安全快捷栏槽位，不会静默丢失按钮。

### 分页与返回

房间列表、观战列表和选择大厅列表使用统一分页。默认 54 格菜单的末行为：45 上一页、49 返回、53 下一页；27 格列表会按实际大小自适应。返回按钮使用菜单返回栈回到上一级，没有上一级时安全关闭菜单。

### 选择大厅

`menu.lobby-selector.servers` 只应填写 Proxy 中的大厅服务器名，例如 `lobby-01`、`lobby-02`，不要填写 Login 或游戏服。

- 点击列表中的服务器后，Lobby 优先发送 BungeeCord 标准 `Connect` 插件消息，等价于 `/server <name>`。
- 如果当前 Spigot 无法发送插件消息，会尝试执行玩家侧的 `server <name>` 命令。
- 请求需要 `moboxgame.lobby.switch` 权限，并受 `menu.lobby-selector.cooldown-millis` 限制。
- 排队中、当前服务器或配置列表之外的服务器不会发送切换请求。
- 发送失败会显示失败提示，不会伪造切换成功。
- Spigot 侧无法收到 BungeeCord 的最终路由 ACK；“已请求切换”只表示请求已成功交给插件消息或回退命令，实际传送仍由 Proxy 完成。

从旧版升级时，需要合并 `menu.main-items`、`menu.profile` 和 `menu.lobby-selector` 配置。

### 生存大服入口

主菜单 29 格默认显示“进入生存大服”，Lore 显示配置的服务器名、状态和“点击进入”。点击后直接请求 Proxy 切换到 `menu.games.survival.direct-server` 指定的服务器，不发送游戏排队请求。

- 默认配置：`queue-enabled: false`、`direct-server: "survival-01"`、`permission: "moboxgame.lobby.survival"`。
- 点击需要 `moboxgame.lobby.survival` 权限，默认允许；没有权限时不会发送切换请求。
- 只有配置中出现过的 `direct-server` 才能被直接切换，与 `menu.lobby-selector.servers` 大厅列表互相独立，不需要把 `survival-01` 加进大厅选择列表。
- 优先发送 BungeeCord `Connect` 插件消息；插件消息发送异常时回退到玩家侧 `server survival-01` 命令。
- 与选择大厅共用 `menu.lobby-selector.cooldown-millis` 冷却；排队中、已在目标服、冷却中或发送失败时都会留在 Lobby 并给出提示。
- 发送成功后会显示连接提示并关闭菜单。认证和 Proxy 路由由 Proxy 负责，Proxy 可拦截未认证或不满足 SURVIVAL 组条件的直接进入请求。
- 如果要继续保留某个筹备入口，不要填写 `direct-server`，并保持 `queue-enabled: false`；该入口会继续提示“暂未开放”。

从旧版升级时，需要把 `menu.games.survival` 合并到现有 `config.yml`，并同步 `messages.yml` 的 `menu.direct-*` 消息和 `plugin.yml` 的 `moboxgame.lobby.survival` 权限。

### 我的大厅资料

右键快捷栏中的玩家资料物品会打开独立资料页，中心显示当前玩家资料，底部保留返回按钮。

- 玩家名、积分、等级、VIP
- 当前大厅、坐标和在线人数
- 当前队列游戏、QUEUED/PENDING 状态、位置
- 支持 `{player}`、`{points}`、`{level}`、`{vip}`、`{world}`、`{x}`、`{y}`、`{z}`、`{location}`、`{online}`、`{queue}`、`{queue_status}`、`{queue_position}` 等占位符
- 只有右键资料物品会打开该页面，左键和其他菜单点击不会误打开游戏选择菜单

### 房间列表

- 显示房间 ID、地图、状态、在线人数、最大人数、预约人数和是否可加入。
- 左键可加入房间：加入对应游戏队列。
- 右键房间：发送观战请求。
- 返回按钮：回到主菜单。

### 观战入口

- 只显示等待中、倒计时、游戏中或结算中的房间。
- 点击房间发送观战请求。
- 观战最终由 Proxy 和游戏服完成路由。

## 队列使用

加入队列：

```text
/queue <游戏ID>
```

离开队列：

```text
/queue leave
```

查看状态：

```text
/queue status
```

查看帮助：

```text
/queue help
```

提交排队请求后，Lobby 会先显示“等待确认”，不会立即把玩家标记为已入队。只有 Proxy 返回 `QUEUED` 后，才会建立本地队列并显示真实游戏、位置、状态和预计等待时间；Proxy 返回 `NOT_QUEUED` 时只清理本地等待状态，不显示成功或切换提示。

- 已经有有效队列或等待确认状态时，点击其他游戏只会提示先执行 `/queue leave`，不会伪造切换成功。
- 成功离开已确认队列时，依次提示“已离开 {游戏} 队列”和“你现在没在任何队列中”。
- 没有本地队列或等待状态时，只提示“你现在没在任何队列中”。
- 排队失败原因以 Proxy 返回的提示为准。

`queue.permission-required` 默认关闭，所有玩家会直接把排队请求发送给 Proxy。开启后才检查 `menu.games.<游戏ID>.queue-permission`；不会改变 VIP 优先队列或 Proxy 端权限判断。

`queue.status-reminder-seconds` 默认每 10 秒提醒一次 QUEUED/PENDING 状态。提醒包含游戏、状态、位置和预计等待；PENDING 显示“等待确认”。已有状态变更消息会在短时间内抑制提醒，离开队列、传送、退出服务器或状态清理后不再提醒。

从旧版升级时，请把默认模板中的 `queue.pending`、`queue.already-other` 和 `queue.queue-state.PENDING` 合并到现有 `messages.yml`。插件不会覆盖已经存在的用户消息文件。

## NPC 使用

NPC 由地图预先放置，Lobby 只负责识别和绑定右键命令，不生成或修改地图。

- 默认使用 `VILLAGER` 实体。
- 通过实体类型、CustomName、世界及可选坐标半径匹配。配置可使用 `§` 颜色字符串；地图中的 JSON 文本组件 CustomName 也会按文本内容匹配。
- 右键时取消村民交易和原版交互。
- 有绑定命令时以玩家身份执行，不带前导 `/` 也可以。
- 每个 NPC 可配置独立权限。
- 同一玩家重复右键同一 NPC 受 `npcs.cooldown-millis` 限制。
- NPC 受到攻击会保持无敌，不掉血、不死亡。

默认 7 个 NPC 的推荐绑定：

| NPC | CustomName | 坐标 | 绑定命令 |
|---|---|---|---|
| 生存服 | `§a生存服` | `-12,100.5,-38` | `queue survival` |
| 塔科夫 | `§6塔科夫` | `-10,100.5,-38` | `queue tarkov` |
| 猎人游戏 | `§a猎人游戏` | `8,100.5,-38` | `queue hunter` |
| 死亡交换 | `§d死亡交换` | `10,100.5,-38` | `queue deathswap` |
| 木屋村 | `§6木屋村` | `-64,105.5,-34` | 留空 |
| 农场村 | `§a农场村` | `69,106.5,-25` | 留空 |
| 石井村 | `§b石井村` | `-91,105.5,-35` | 留空 |


村庄 NPC 可改为 `lobby menu`，但该命令需要管理员权限。NPC 的 `match-radius` 可用 1.8 至 2.0 的半径区分相邻同名实体。

## 游戏模式与飞行

普通玩家进入大厅后会强制使用 `gamemode.mode`，默认为冒险模式。若玩家拥有 `gamemode.bypass-permission` 且 `gamemode.admin-bypass: true`，则不会强制切换游戏模式。

`/fly` 用于切换飞行。默认公共权限节点为 `moboxgame.fly`，默认不授予；该节点由大厅和未来生存大服共用，当前 Lobby 只负责大厅世界的 `/fly`。推荐在生产环境把 `moboxgame.fly` 授予 SVIP 组。

`moboxgame.lobby.fly` 作为旧版兼容别名保留：仅持有旧节点的玩家仍可使用 `/fly`，配置仍为旧节点时授予新节点也同样有效。新配置和生产授权请统一使用 `moboxgame.fly`。玩家进入、重生和配置重载时会重新应用飞行权限；没有权限时只提示，不改变普通玩家的原有飞行状态。

冒险模式下是否允许飞行由 `fly.allow-in-adventure` 控制。

## 隐藏其他玩家

玩家可以使用 `/hide` 切换隐藏或显示其他大厅玩家：

- `/hide`：切换当前状态。
- `/hideplayers`、`/h`：同一命令的别名。
- 隐藏状态只影响实体可见性，不会代表玩家离开服务器。
- 默认隐藏状态由 `hide.default-hidden` 控制。
- 重载时保留当前在线玩家已选择的隐藏/显示状态，新玩家使用默认值。
- 大厅物品由 `hide.item` 配置；没有开启物品时仍可使用命令。
- 配置 `hide.refresh-interval-seconds` 可周期重放隐藏状态，适合与 Tab 插件配合。

### Tab 兼容说明

在 Spigot 1.8.8 中，`Player.hidePlayer` 可能同时影响客户端的 Tab 条目。Lobby 只负责大厅世界实体隐藏，不直接修改 Tab 插件的数据；如果 Tab 插件需要保持玩家列表，可由 Tab 插件在刷新时重新建立列表。Lobby 的周期刷新会重放实体隐藏状态，但不会主动隐藏或删除 Tab 插件的数据。

## 命令

| 命令 | 权限 | 说明 |
|---|---|---|
| `/queue <游戏ID>` | `moboxgame.lobby.use` | 加入游戏队列 |
| `/queue leave` | `moboxgame.lobby.use` | 离开当前队列 |
| `/queue status` | `moboxgame.lobby.use` | 查看当前排队状态 |
| `/queue help` | `moboxgame.lobby.use` | 查看队列帮助 |
| `/rooms [游戏ID]` | `moboxgame.lobby.use` | 查看房间列表 |
| `/spectate [游戏ID] [房间ID]` | `moboxgame.lobby.spectate` | 打开观战入口或请求观战 |
| `/spawn` | `moboxgame.lobby.use` | 返回大厅出生点 |
| `/hide` | `moboxgame.lobby.hide` | 切换隐藏或显示其他玩家 |
| `/fly` | `moboxgame.fly`（兼容 `moboxgame.lobby.fly`） | 切换大厅世界飞行 |
| `/lobby help` | `moboxgame.lobby.admin` | 查看管理命令帮助 |
| `/lobby reload` | `moboxgame.lobby.admin` | 重载配置和消息 |
| `/lobby status` | `moboxgame.lobby.admin` | 查看大厅运行状态 |
| `/lobby menu [玩家]` | `moboxgame.lobby.admin` | 打开指定玩家的游戏菜单 |
| `/lobby rooms [游戏ID]` | `moboxgame.lobby.admin` | 查看房间缓存 |
| `/lobby queue clear <玩家>` | `moboxgame.lobby.admin` | 清理玩家本地排队状态 |

命令别名：

| 别名 | 对应命令 |
|---|---|
| `/q` | `/queue` |
| `/roomlist` | `/rooms` |
| `/watch` | `/spectate` |
| `/hub`、`/lobbyreturn` | `/spawn` |
| `/hideplayers`、`/h` | `/hide` |

## 权限

| 权限 | 默认值 | 说明 |
|---|---|---|
| `moboxgame.lobby.use` | 允许 | 使用大厅菜单、队列和基础物品 |
| `moboxgame.lobby.spectate` | 允许 | 使用观战入口 |
| `moboxgame.lobby.hide` | 允许 | 使用 `/hide` 隐藏或显示其他玩家 |
| `moboxgame.fly` | 禁止 | 公共飞行权限，由大厅和未来生存大服共用；当前 Lobby 只负责大厅世界 `/fly`，推荐授予 SVIP 组 |
| `moboxgame.lobby.fly` | 禁止 | 旧版大厅飞行兼容别名；仍可使用，生产只需授予 `moboxgame.fly` |
| `moboxgame.lobby.switch` | 允许 | 通过选择大厅菜单切换大厅服务器 |
| `moboxgame.lobby.survival` | 允许 | 通过大厅主菜单直接进入常驻生存大服 |
| `moboxgame.lobby.queue.hunter` | 允许 | 加入猎人游戏队列 |
| `moboxgame.lobby.queue.deathswap` | 允许 | 加入死亡交换队列 |
| `moboxgame.lobby.queue.survival` | 禁止 | 生存服务器入口预留权限 |
| `moboxgame.lobby.queue.tarkov` | 禁止 | 塔科夫服务器入口预留权限 |
| `moboxgame.lobby.admin` | OP | 使用 `/lobby` 管理命令 |

每个游戏实际使用的排队权限由 `config.yml` 的 `menu.games.<游戏ID>.queue-permission` 指定。上表是默认游戏入口对应的权限。

## 菜单依赖与可选插件

### MoBoxGame-Menu

所有箱子菜单由 `MoBoxGame-Menu` 提供。玩家需要拥有 Menu 插件默认提供的 `moboxgame.menu.use` 权限。Lobby 负责大厅内容、权限、队列、点券/VIP 和跨服操作；菜单点击保护、拖拽/Shift/数字键拦截、关闭清理、分页、返回和材质显示由 Menu 插件处理。

未安装、未启用或 API 不兼容时，Lobby 会记录明确提示并禁用箱子菜单；快捷栏、`/queue`、`/spawn`、`/hide`、`/fly`、NPC 命令和其他大厅功能继续工作。

## 可选依赖

### MoBoxGame-Level

安装后，Lobby 会显示玩家积分和等级。未安装时显示“未接入”。

### MoBoxGame-VIP

安装后，Lobby 会读取 VIP API 3 的当前生效等级、各档剩余时长并显示 VIP 标记；VIP 页面支持购买续期与当前生效等级切换。未安装、关闭 `vip.use-api` 或仅支持旧 API 时会安全降级；权限回退仍可根据 `vip.permissions` 显示基础 VIP 身份，但购买/切换会提示 API 不可用。

### MoBoxGame-Points

安装后，VIP 页面会显示点券余额，并通过 PointsApi 执行扣款和失败退款。未安装或 API 未就绪时显示“未接入”，不会扣款或伪造购买成功。

Level、VIP 和 Points 都是可选依赖，不会阻止 Lobby 启动。MoBoxGame-Menu 用于 GUI，缺失时大厅仍启动但菜单不可用。

## 常见问题

### 菜单无法打开

确认 `MoBoxGame-Menu` 已安装并启用，版本与当前 Lobby 兼容，玩家拥有 `moboxgame.menu.use`。如果只缺少 Menu，大厅命令、快捷栏其他功能、NPC 和队列仍可使用；安装后执行 `/lobby reload` 或在 Menu 就绪后重启服务器。

### 房间列表为空

Proxy 未上线、尚未同步房间，或当前游戏没有可用房间。先确认 Proxy 正常运行，再执行 `/rooms` 查看缓存状态。

### 点击游戏图标没有反应

确认玩家拥有 `moboxgame.lobby.use`，并检查 `menu.games` 中对应游戏是否启用、槽位是否有效。

### 无法加入某个游戏队列

检查玩家是否拥有该游戏配置的 `queue-permission`，以及 Proxy 是否正常处理排队请求。

### 选择大厅没有反应

确认玩家拥有 `moboxgame.lobby.switch`，`menu.lobby-selector.servers` 只包含大厅服务器名，并检查 BungeeCord 插件消息通道或服务端 `server` 命令是否可用。排队中不能切换大厅。

### 积分或等级显示“未接入”

未安装 `MoBoxGame-Level`，或 Level 插件尚未完成启动。安装后重启服务器或执行 `/lobby reload`。

### VIP 显示不正确

检查 `MoBoxGame-VIP` 是否启用且提供 API 3，玩家 VIP 数据是否已加载，以及 `vip.permissions` 权限回退配置。

### VIP 页面显示“未接入”或无法购买

确认 `MoBoxGame-VIP` 已升级到 API 3，购买还需 `MoBoxGame-Points` 就绪。余额不足、购买失败或 API 异常不会创建假 VIP 状态；切换只要求 VIP API 3，不消耗点券。升级后需要把默认 `config.yml` 的 `vip.shop` 和 `messages.yml` 的 `vip.shop` 段合并到现有配置。

### 无法切换 VIP 当前生效等级

检查目标档是否有剩余时长、是否已经是当前生效 VIP、是否处于 VIP 切换冷却；切换按钮会显示剩余时长和冷却状态。冷却由 VIP 插件执行，不能通过重开菜单跳过。

### 执行 `/spawn` 后没有传送

检查 `spawn.world` 是否存在，以及出生点坐标是否有效。

### 修改 `server-id` 后没有生效

`server-id` 修改后需要重启服务端。Proxy 中的大厅服务器名也必须保持一致。

### NPC 右键没有反应

检查 `npcs.enabled`、实体类型、CustomName 是否完全一致，以及 `world`、`x/y/z` 和 `match-radius`。同名 NPC 建议使用坐标半径区分。

### NPC 交易仍然打开

保持 `npcs.cancel-trade: true`。若使用其他 NPC 插件打开商店，应保证它在 Lobby 的 `PlayerInteractEntityEvent` 之后不再打开交易界面。

### 普通玩家不是冒险模式

检查 `gamemode.enabled`、`gamemode.mode` 和 `gamemode.admin-bypass`。玩家若拥有 `gamemode.bypass-permission`，配置会保留其原有游戏模式。

### 无法开启飞行

检查玩家是否拥有公共权限 `moboxgame.fly`（旧节点 `moboxgame.lobby.fly` 仍兼容），以及 `fly.enabled` 和 `fly.allow-in-adventure` 是否开启。`moboxgame.fly` 由大厅和未来生存大服共用，当前 Lobby 只在大厅世界处理 `/fly`。没有飞行权限的玩家不会被改变当前飞行状态。

### 大厅时间没有变化

检查 `world.fixed-time.enabled` 是否为 `true`，以及 `spawn.world` 是否指向已加载的大厅世界。固定时间只作用于该世界。

### 大厅仍然下雨

如果希望强制晴天，请开启 `world.weather.clear` 或 `world.weather.disable-weather-cycle`。`lobby.protection.weather` 只阻止天气切换，不会清除已经存在的降雨状态。

### 玩家排队状态异常

玩家可先执行 `/queue leave`；有已确认队列时会提示已离开游戏队列和当前没有排队，只有等待确认状态时只提示当前没有排队。管理员可使用 `/lobby queue clear <玩家>` 清理该玩家的本地排队状态。

如果界面显示“等待确认”，表示请求已发送但 Proxy 尚未确认；此时不会显示本地已入队。Proxy 返回 `NOT_QUEUED` 后等待状态会自动清理，失败原因以 Proxy 的聊天提示为准。

### 总是提示没有排队权限

`queue.permission-required` 默认关闭。若开启，检查 `menu.games.<游戏ID>.queue-permission`；关闭后排队请求会直接发送给 Proxy。

### 离开出生点后被传送回来

`spawn.safe-zone.enabled` 默认开启。离开出生点水平距离超过 `spawn.safe-zone.radius` 或 Y 小于 `spawn.safe-zone.min-y` 时，会返回大厅出生点。

### 生存/塔科夫入口没有反应

- 生存大服：检查 `menu.games.survival.direct-server` 是否为 `survival-01`、`permission` 是否为 `moboxgame.lobby.survival`，以及玩家是否正在排队或处于切换冷却。请求发送失败时会给出提示并留在 Lobby；后端不可用时由 Proxy 处理回退。
- 塔科夫入口：当前没有配置 `direct-server` 且 `queue-enabled: false`，因此保持“筹备中/暂未开放”，点击不会发送排队或切换请求。

### 隐藏其他玩家后 Tab 列表也消失

Spigot 1.8.8 的 `hidePlayer` 可能同步影响 Tab 条目。Lobby 不直接维护 Tab 数据，建议让 Tab 插件在刷新时重新建立玩家列表；Lobby 的隐藏刷新只重放实体可见性。

### 新加入玩家仍然能看到别人

检查 `hide.enabled` 和 `hide.refresh-interval-seconds`。隐藏状态会在玩家加入时应用，并由周期任务重放；设为 `0` 会关闭周期重放。

### 隐藏大厅物品不出现

检查 `hide.enabled`、`hide.item.enabled`、槽位是否在大厅物品栏范围内，以及 `lobby.give-items-on-join` 是否开启。
