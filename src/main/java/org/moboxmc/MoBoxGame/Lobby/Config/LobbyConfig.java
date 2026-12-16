package org.moboxmc.MoBoxGame.Lobby.Config;

import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * MoBoxGame-Lobby 配置快照。
 *
 * 每次重载都会创建新的字段值，业务类只读取快照，不直接操作 YAML。
 */
public final class LobbyConfig {
    private int configVersion;
    private boolean debug;
    private String serverId;
    private String messagesFile;
    private boolean joinMessageEnabled;
    private String joinMessageDefault;
    private final List<JoinMessageDefinition> joinMessageGroups;
    private boolean loginSmokeEnabled;
    private double loginSmokeRadius;
    private int loginSmokeCount;
    private int loginSmokeDurationTicks;
    private int loginSmokeIntervalTicks;
    private String loginSmokeSound;

    private SpawnPoint spawn;
    private boolean safeZoneEnabled;
    private double safeZoneRadius;
    private double safeZoneMinY;
    private boolean gamemodeEnabled;
    private String gamemodeMode;
    private boolean gamemodeAdminBypass;
    private String gamemodeBypassPermission;
    private int gamemodeCheckSeconds;
    private boolean flyEnabled;
    private String flyPermission;
    private boolean flyAllowInAdventure;
    private boolean fixedTimeEnabled;
    private int fixedTime;
    private boolean disableWeatherCycle;
    private boolean clearWeather;
    private boolean hideEnabled;
    private boolean hideDefaultHidden;
    private int hideRefreshSeconds;
    private LobbyMenuItem hideItem;
    private boolean teleportOnJoin;
    private boolean clearInventoryOnJoin;
    private boolean healOnJoin;
    private boolean giveItemsOnJoin;

    private boolean protectBlockBreak;
    private boolean protectBlockPlace;
    private boolean protectItemDrop;
    private boolean protectDamage;
    private boolean protectHunger;
    private boolean protectWeather;
    private boolean protectPvp;
    private boolean protectionAdminBypass;

    private boolean queuePermissionRequired;
    private int queueStatusReminderSeconds;
    private boolean npcsEnabled;
    private boolean npcCancelTrade;
    private long npcCooldownMillis;
    private final List<NpcDefinition> npcs;

    private int roomRefreshSeconds;
    private boolean roomRequestOnJoin;
    private boolean roomRefreshOpenMenus;
    private int roomMaxDisplay;

    private int mainMenuSize;
    private int roomMenuSize;
    private int spectatorMenuSize;
    private int profileMenuSize;
    private int profileCenterSlot;
    private int profileBackSlot;
    private int backSlot;
    private LobbyMenuItem fillerItem;
    private LobbyMenuItem roomItem;
    private LobbyMenuItem mainSpectatorItem;
    private LobbyMenuItem mainLobbySelectorItem;

    private LobbyMenuItem vipEntryItem;
    private boolean vipShopEnabled;
    private int vipShopSize;
    private int vipShopBackSlot;
    private int vipShopInfoSlot;
    private int vipShopDurationDays;
    private LobbyMenuItem vipShopInfoItem;
    private final List<VipTierDefinition> vipTiers;
    private final Map<Integer,VipTierDefinition> vipTiersBySlot;
    private final Map<Integer,VipTierDefinition> vipSwitchTiersBySlot;
    private final List<String> vipShopWarnings;
    private boolean lobbySelectorEnabled;
    private String lobbySelectorPermission;
    private long lobbySelectorCooldownMillis;
    private int lobbySelectorSize;
    private int lobbySelectorBackSlot;
    private final List<String> lobbySelectorServers;
    private final List<String> hotbarWarnings;
    private final List<String> mainMenuWarnings;

    private final Map<String,LobbyMenuItem> inventoryItems;
    private final List<GameDefinition> games;
    private final Map<String,GameDefinition> gamesById;
    private final Map<Integer,GameDefinition> gamesBySlot;

    private boolean vipEnabled;
    private boolean vipUseApi;
    private boolean vipPermissionFallback;
    private final List<String> vipPermissions;
    private String vipFallbackLabel;
    private boolean levelEnabled;
    private int levelCacheSeconds;
    private String levelUnavailableLabel;

    public LobbyConfig() {
        this.inventoryItems = new LinkedHashMap<String,LobbyMenuItem>();
        this.games = new ArrayList<GameDefinition>();
        this.gamesById = new LinkedHashMap<String,GameDefinition>();
        this.gamesBySlot = new LinkedHashMap<Integer,GameDefinition>();
        this.vipPermissions = new ArrayList<String>();
        this.npcs = new ArrayList<NpcDefinition>();
        this.joinMessageGroups = new ArrayList<JoinMessageDefinition>();
        this.lobbySelectorServers = new ArrayList<String>();
        this.hotbarWarnings = new ArrayList<String>();
        this.mainMenuWarnings = new ArrayList<String>();
        this.vipTiers = new ArrayList<VipTierDefinition>();
        this.vipTiersBySlot = new LinkedHashMap<Integer,VipTierDefinition>();
        this.vipSwitchTiersBySlot = new LinkedHashMap<Integer,VipTierDefinition>();
        this.vipShopWarnings = new ArrayList<String>();
    }

    /**
     * 从只读配置对象重新加载所有字段。
     *
     * @param config Lib 配置服务提供的配置快照
     */
    public void reload(Config config) {
        this.hotbarWarnings.clear();
        this.mainMenuWarnings.clear();
        this.vipShopWarnings.clear();
        this.configVersion = config.getInt("config-version",config.getInt("configVersion",1));
        this.debug = config.getBoolean("debug",false);
        this.serverId = normalizeServerId(config.getString("server-id",
                config.getString("server.id","lobby-01")));
        this.messagesFile = trim(config.getString("messages.file","messages.yml"));
        if (this.messagesFile.isEmpty()) {
            this.messagesFile = "messages.yml";
        }
        this.joinMessageEnabled = config.getBoolean("join-message.enabled",true);
        this.joinMessageDefault = config.getString("join-message.default",
                "&8[&b大厅&8] &f{player} &7加入了 &f{server}&7，当前在线 &a{online}");
        loadJoinMessageGroups(config);
        this.loginSmokeEnabled = config.getBoolean("login-effect.smoke.enabled",true);
        this.loginSmokeRadius = Math.max(0.0D,Math.min(8.0D,
                getDouble(config,"login-effect.smoke.radius",1.5D)));
        this.loginSmokeCount = Math.max(0,Math.min(100,
                config.getInt("login-effect.smoke.count",12)));
        this.loginSmokeDurationTicks = Math.max(0,Math.min(200,
                config.getInt("login-effect.smoke.duration-ticks",40)));
        this.loginSmokeIntervalTicks = Math.max(1,Math.min(200,
                config.getInt("login-effect.smoke.interval-ticks",10)));
        this.loginSmokeSound = trim(config.getString("login-effect.smoke.sound",""));

        this.spawn = new SpawnPoint(
                trim(config.getString("spawn.world","world")),
                getDouble(config,"spawn.x",0.5D),
                getDouble(config,"spawn.y",65.0D),
                getDouble(config,"spawn.z",0.5D),
                (float) getDouble(config,"spawn.yaw",0.0D),
                (float) getDouble(config,"spawn.pitch",0.0D));

        this.safeZoneEnabled = config.getBoolean("spawn.safe-zone.enabled",true);
        this.safeZoneRadius = Math.max(0.0D,getDouble(config,"spawn.safe-zone.radius",100.0D));
        this.safeZoneMinY = getDouble(config,"spawn.safe-zone.min-y",0.0D);
        this.gamemodeEnabled = config.getBoolean("gamemode.enabled",true);
        String configuredMode = trim(config.getString("gamemode.mode",
                config.getString("lobby.game-mode","ADVENTURE")));
        this.gamemodeMode = configuredMode.isEmpty() ? "ADVENTURE" : configuredMode.toUpperCase(Locale.ROOT);
        this.gamemodeAdminBypass = config.getBoolean("gamemode.admin-bypass",true);
        this.gamemodeBypassPermission = trim(config.getString("gamemode.bypass-permission",
                LobbyPermissions.ADMIN));
        if (this.gamemodeBypassPermission.isEmpty()) {
            this.gamemodeBypassPermission = LobbyPermissions.ADMIN;
        }
        this.gamemodeCheckSeconds = Math.max(1,Math.min(3600,
                config.getInt("gamemode.check-interval-seconds",5)));
        this.flyEnabled = config.getBoolean("fly.enabled",true);
        this.flyPermission = trim(config.getString("fly.permission",LobbyPermissions.FLY));
        if (this.flyPermission.isEmpty()) {
            this.flyPermission = LobbyPermissions.FLY;
        }
        this.flyAllowInAdventure = config.getBoolean("fly.allow-in-adventure",true);
        this.fixedTimeEnabled = config.getBoolean("world.fixed-time.enabled",true);
        this.fixedTime = normalizeTime(config.getInt("world.fixed-time.time",6000));
        this.disableWeatherCycle = config.getBoolean("world.weather.disable-weather-cycle",false);
        this.clearWeather = config.getBoolean("world.weather.clear",false);
        this.hideEnabled = config.getBoolean("hide.enabled",true);
        this.hideDefaultHidden = config.getBoolean("hide.default-hidden",false);
        this.hideRefreshSeconds = Math.max(0,Math.min(3600,
                config.getInt("hide.refresh-interval-seconds",5)));
        this.hideItem = readItem(config,"hide.item","hide-players",true,7,
                "LEVER",0,"&b其他玩家显示",
                defaultLore("&7当前：&f{hide_status}","&8右键切换隐藏/显示"));
        this.teleportOnJoin = config.getBoolean("lobby.teleport-on-join",true);
        this.clearInventoryOnJoin = config.getBoolean("lobby.clear-inventory-on-join",true);
        this.healOnJoin = config.getBoolean("lobby.heal-on-join",true);
        this.giveItemsOnJoin = config.getBoolean("lobby.give-items-on-join",true);
        this.protectBlockBreak = config.getBoolean("lobby.protection.block-break",true);
        this.protectBlockPlace = config.getBoolean("lobby.protection.block-place",true);
        this.protectItemDrop = config.getBoolean("lobby.protection.item-drop",true);
        this.protectDamage = config.getBoolean("lobby.protection.damage",true);
        this.protectHunger = config.getBoolean("lobby.protection.hunger",true);
        this.protectWeather = config.getBoolean("lobby.protection.weather",true);
        this.protectPvp = config.getBoolean("lobby.protection.pvp",true);
        this.protectionAdminBypass = config.getBoolean("lobby.protection.admin-bypass",true);

        this.queuePermissionRequired = config.getBoolean("queue.permission-required",false);
        this.queueStatusReminderSeconds = Math.max(0,Math.min(3600,
                config.getInt("queue.status-reminder-seconds",10)));
        this.npcsEnabled = config.getBoolean("npcs.enabled",true);
        this.npcCancelTrade = config.getBoolean("npcs.cancel-trade",true);
        this.npcCooldownMillis = Math.max(0L,config.getLong("npcs.cooldown-millis",1000L));
        loadNpcs(config);
        this.roomRefreshSeconds = Math.max(0,config.getInt("rooms.refresh-interval-seconds",5));
        this.roomRequestOnJoin = config.getBoolean("rooms.request-on-join",true);
        this.roomRefreshOpenMenus = config.getBoolean("rooms.refresh-open-menus",true);
        this.roomMaxDisplay = Math.max(1,Math.min(100,config.getInt("rooms.max-display",20)));

        this.mainMenuSize = normalizeMenuSize(config.getInt("menu.main-size",54),54);
        this.roomMenuSize = normalizeMenuSize(config.getInt("menu.room-size",54),54);
        this.spectatorMenuSize = normalizeMenuSize(config.getInt("menu.spectator-size",54),54);
        this.profileMenuSize = normalizeMenuSize(config.getInt("menu.profile.size",27),27);
        this.profileCenterSlot = Math.max(0,Math.min(this.profileMenuSize - 1,
                config.getInt("menu.profile.center-slot",13)));
        this.profileBackSlot = Math.max(0,Math.min(this.profileMenuSize - 1,
                config.getInt("menu.profile.back-slot",22)));
        this.backSlot = Math.max(0,Math.min(this.roomMenuSize - 1,config.getInt("menu.back-slot",49)));
        this.fillerItem = readItem(config,"menu.filler","filler",false,-1,
                "STAINED_GLASS_PANE",7,"&8 ",new ArrayList<String>());
        this.roomItem = readItem(config,"menu.room-item","room",false,0,
                "WOOL",0,"{room_id}",new ArrayList<String>());
        this.mainSpectatorItem = readItem(config,"menu.main-items.spectator","main-spectator",true,45,
                "EYE_OF_ENDER",0,"&d观战入口",
                defaultLore("&7查看正在运行或等待中的房间","&8点击打开观战菜单"));
        this.mainLobbySelectorItem = readItem(config,"menu.lobby-selector","lobby-selector",true,53,
                "NETHER_STAR",0,"&b选择大厅",
                defaultLore("&7切换到其他大厅服务器","&8点击打开大厅列表"));

        this.lobbySelectorEnabled = config.getBoolean("menu.lobby-selector.enabled",true);
        this.lobbySelectorPermission = trim(config.getString("menu.lobby-selector.permission",
                LobbyPermissions.SWITCH));
        if (this.lobbySelectorPermission.isEmpty()) {
            this.lobbySelectorPermission = LobbyPermissions.SWITCH;
        }
        this.lobbySelectorCooldownMillis = Math.max(0L,Math.min(60000L,
                config.getLong("menu.lobby-selector.cooldown-millis",3000L)));
        this.lobbySelectorSize = normalizeMenuSize(config.getInt("menu.lobby-selector.size",27),27);
        this.lobbySelectorBackSlot = Math.max(0,Math.min(this.lobbySelectorSize - 1,
                config.getInt("menu.lobby-selector.back-slot",22)));
        loadLobbySelectorServers(config);

        this.inventoryItems.clear();
        this.inventoryItems.put("game-menu",readItem(config,"lobby.inventory.game-menu","game-menu",
                true,0,"COMPASS",0,"&b游戏选择",defaultLore("&7右键打开游戏选择菜单")));
        this.inventoryItems.put("player-info",readItem(config,"lobby.inventory.player-info","player-info",
                true,4,"PAPER",0,"&e我的大厅资料",defaultLore("&7玩家：&f{player}")));
        this.inventoryItems.put("leave-queue",readItem(config,"lobby.inventory.leave-queue","leave-queue",
                true,8,"BED",0,"&c离开队列",defaultLore("&7点击离开当前队列")));
        this.inventoryItems.put("spectator",readItem(config,"lobby.inventory.spectator","spectator",
                true,2,"EYE_OF_ENDER",0,"&d观战入口",defaultLore("&7点击打开观战菜单")));

        validateHotbarSlots();

        loadGames(config);
        this.vipEntryItem = readItem(config,"menu.vip-entry","vip-entry",true,49,
                "DIAMOND",0,"&bVIP 会员",
                defaultLore("&7查看当前生效 VIP、剩余时长与点券价格","&8点击打开 VIP 页面"));
        validateMainMenuSlots();
        this.vipShopEnabled = config.getBoolean("vip.shop.enabled",true);
        this.vipShopSize = normalizeMenuSize(config.getInt("vip.shop.size",54),54);
        this.vipShopBackSlot = Math.max(0,Math.min(this.vipShopSize - 1,
                config.getInt("vip.shop.back-slot",49)));
        this.vipShopInfoSlot = Math.max(0,Math.min(this.vipShopSize - 1,
                config.getInt("vip.shop.info-slot",4)));
        this.vipShopDurationDays = Math.max(1,Math.min(3650,
                config.getInt("vip.shop.duration-days",30)));
        this.vipShopInfoItem = readItem(config,"vip.shop.info-item","vip-info",true,4,
                "BOOK",0,"&eVIP 账户",
                defaultLore("&7点券余额：&e{balance}",
                        "&7当前生效：&f{current}",
                        "",
                        "&9VIP &7剩余：&f{remaining_vip}",
                        "&eVIP+ &7剩余：&f{remaining_vip_plus}",
                        "&6SVIP &7剩余：&f{remaining_svip}",
                        "&bSVIP+ &7剩余：&f{remaining_svip_plus}",
                        "&eMVP &7剩余：&f{remaining_mvp}",
                        "&6MVP+ &7剩余：&f{remaining_mvp_plus}",
                        "",
                        "&7购买状态：&f{purchasing}",
                        "&8点击刷新"));
        loadVipTiers(config);
        validateVipShopSlots();

        this.vipEnabled = config.getBoolean("vip.enabled",true);
        this.vipUseApi = config.getBoolean("vip.use-api",true);
        this.vipPermissionFallback = config.getBoolean("vip.permission-fallback",true);
        this.vipPermissions.clear();
        List<String> configuredVipPermissions = config.getStringList("vip.permissions");
        for (int i = 0; i < configuredVipPermissions.size(); i++) {
            String permission = trim(configuredVipPermissions.get(i));
            if (!permission.isEmpty()) {
                this.vipPermissions.add(permission);
            }
        }
        this.vipFallbackLabel = trim(config.getString("vip.fallback-label","VIP"));
        if (this.vipFallbackLabel.isEmpty()) {
            this.vipFallbackLabel = "VIP";
        }
        this.levelEnabled = config.getBoolean("level.enabled",true);
        this.levelCacheSeconds = Math.max(1,Math.min(3600,config.getInt("level.cache-seconds",30)));
        this.levelUnavailableLabel = trim(config.getString("level.unavailable-label","未接入"));
        if (this.levelUnavailableLabel.isEmpty()) {
            this.levelUnavailableLabel = "未接入";
        }
    }

    private void loadVipTiers(Config config) {
        this.vipTiers.clear();
        this.vipTiersBySlot.clear();
        this.vipSwitchTiersBySlot.clear();
        Map<String,Object> rawTiers = config.getSection("vip.shop.tiers").asMap();
        for (Map.Entry<String,Object> entry : rawTiers.entrySet()) {
            if (entry.getKey() == null || !(entry.getValue() instanceof Map)) {
                continue;
            }
            int level;
            try {
                level = Integer.parseInt(entry.getKey());
            } catch (NumberFormatException ignored) {
                continue;
            }
            if (level <= 0) {
                continue;
            }
            String basePath = "vip.shop.tiers." + entry.getKey();
            String id = trim(config.getString(basePath + ".id","vip_" + level));
            long price = Math.max(1L,config.getLong(basePath + ".price-points",defaultVipPrice(level)));
            LobbyMenuItem item = readItem(config,basePath,"vip-" + level,true,18 + level,
                    "DIAMOND",0,"&bVIP " + level,new ArrayList<String>());
            LobbyMenuItem switchItem = readItem(config,basePath + ".switch-item","vip-switch-" + level,
                    true,27 + level,"ENDER_PEARL",0,"&b切换 {tier}",new ArrayList<String>());
            List<String> benefits = new ArrayList<String>();
            List<String> configuredBenefits = config.getStringList(basePath + ".benefits");
            for (int i = 0; i < configuredBenefits.size(); i++) {
                String benefit = trim(configuredBenefits.get(i));
                if (!benefit.isEmpty()) {
                    benefits.add(benefit);
                }
            }
            String defaultInherit = level <= 1
                    ? "&7继承普通玩家（default）全部权限"
                    : "&7继承上一级（{previous}）全部权限";
            String inheritText = trim(config.getString(basePath + ".inherit-text",defaultInherit));
            if (inheritText.isEmpty()) {
                inheritText = defaultInherit;
            }
            VipTierDefinition tier = new VipTierDefinition(level,id,price,item,switchItem,
                    benefits,inheritText);
            this.vipTiers.add(tier);
            this.vipTiersBySlot.put(Integer.valueOf(item.getSlot()),tier);
            this.vipSwitchTiersBySlot.put(Integer.valueOf(switchItem.getSlot()),tier);
        }
        Collections.sort(this.vipTiers,new Comparator<VipTierDefinition>() {
            @Override
            public int compare(VipTierDefinition left, VipTierDefinition right) {
                return Integer.compare(left.getLevel(),right.getLevel());
            }
        });
    }

    private long defaultVipPrice(int level) {
        switch (level) {
            case 1: return 38L;
            case 2: return 68L;
            case 3: return 138L;
            case 4: return 168L;
            case 5: return 238L;
            case 6: return 268L;
            default: return 0L;
        }
    }

    private void validateVipShopSlots() {
        Map<Integer,String> owners = new LinkedHashMap<Integer,String>();
        addVipShopSlot(owners,vipShopInfoItem,"vip.shop.info-item");
        addVipShopSlot(owners,"vip.shop.back",vipShopBackSlot);
        for (VipTierDefinition tier : vipTiers) {
            addVipShopSlot(owners,tier.getItem(),"vip.shop.tiers." + tier.getLevel());
            addVipShopSlot(owners,tier.getSwitchItem(),
                    "vip.shop.tiers." + tier.getLevel() + ".switch-item");
        }
    }

    private void addVipShopSlot(Map<Integer,String> owners, LobbyMenuItem item, String label) {
        if (item == null || !item.isEnabled()) {
            return;
        }
        addVipShopSlot(owners,label,item.getSlot());
    }

    private void addVipShopSlot(Map<Integer,String> owners, String label, int slot) {
        if (slot < 0 || slot >= vipShopSize) {
            vipShopWarnings.add("VIP 页面入口 " + label + " 槽位 " + slot
                    + " 不在 0-" + (vipShopSize - 1) + "，不会被渲染");
            return;
        }
        Integer key = Integer.valueOf(slot);
        String previous = owners.get(key);
        if (previous != null) {
            vipShopWarnings.add("VIP 页面槽位冲突：槽位 " + slot + " 同时配置了 "
                    + previous + " 和 " + label);
            return;
        }
        owners.put(key,label);
    }

    private void validateMainMenuSlots() {
        Map<Integer,String> owners = new LinkedHashMap<Integer,String>();
        addMainMenuSlot(owners,mainSpectatorItem,"menu.main-items.spectator");
        addMainMenuSlot(owners,vipEntryItem,"menu.vip-entry");
        addMainMenuSlot(owners,mainLobbySelectorItem,"menu.lobby-selector");
        for (GameDefinition game : games) {
            if (game != null) {
                addMainMenuSlot(owners,game.getMenuItem(),"menu.games." + game.getGameId());
            }
        }
    }

    private void addMainMenuSlot(Map<Integer,String> owners, LobbyMenuItem item, String label) {
        if (item == null || !item.isEnabled()) {
            return;
        }
        int slot = item.getSlot();
        if (slot < 0 || slot >= mainMenuSize) {
            mainMenuWarnings.add("主菜单入口 " + label + " 槽位 " + slot
                    + " 不在 0-" + (mainMenuSize - 1) + "，不会被渲染");
            return;
        }
        Integer key = Integer.valueOf(slot);
        String previous = owners.get(key);
        if (previous != null) {
            mainMenuWarnings.add("主菜单槽位冲突：槽位 " + slot + " 同时配置了 "
                    + previous + " 和 " + label);
            return;
        }
        owners.put(key,label);
    }

    private void validateHotbarSlots() {
        validateHotbarItem("game-menu",0);
        validateHotbarItem("spectator",2);
        validateHotbarItem("player-info",4);
        validateHotbarItem("leave-queue",8);
        if (hideItem != null && !isHotbarSlot(hideItem.getSlot())) {
            hotbarWarnings.add("大厅快捷栏物品 hide-players 槽位 " + hideItem.getSlot()
                    + " 不在 0-8，已回退到 7");
            hideItem = withSlot(hideItem,7);
        }
    }

    private void validateHotbarItem(String id, int fallbackSlot) {
        LobbyMenuItem item = inventoryItems.get(id);
        if (item == null || isHotbarSlot(item.getSlot())) {
            return;
        }
        hotbarWarnings.add("大厅快捷栏物品 " + id + " 槽位 " + item.getSlot()
                + " 不在 0-8，已回退到 " + fallbackSlot);
        inventoryItems.put(id,withSlot(item,fallbackSlot));
    }

    private boolean isHotbarSlot(int slot) {
        return slot >= 0 && slot <= 8;
    }

    private LobbyMenuItem withSlot(LobbyMenuItem item, int slot) {
        return new LobbyMenuItem(item.getId(),item.isEnabled(),slot,item.getMaterial(),item.getData(),
                item.getDisplayName(),item.getLore());
    }

    private void loadLobbySelectorServers(Config config) {
        this.lobbySelectorServers.clear();
        List<String> configured = config.getStringList("menu.lobby-selector.servers");
        for (int i = 0; i < configured.size(); i++) {
            String server = trim(configured.get(i)).toLowerCase(Locale.ROOT);
            if (server.matches("[a-zA-Z0-9_-]{1,64}")
                    && !this.lobbySelectorServers.contains(server)) {
                this.lobbySelectorServers.add(server);
            }
        }
    }

    private void loadJoinMessageGroups(Config config) {
        this.joinMessageGroups.clear();
        Object rawGroups = config.get("join-message.groups");
        if (!(rawGroups instanceof List)) {
            return;
        }
        List<?> groups = (List<?>) rawGroups;
        for (int i = 0; i < groups.size(); i++) {
            Object item = groups.get(i);
            if (!(item instanceof Map)) {
                continue;
            }
            Map<?,?> values = (Map<?,?>) item;
            String id = trim(String.valueOf(values.get("id") == null ? "" : values.get("id")));
            String permission = trim(String.valueOf(values.get("permission") == null
                    ? "" : values.get("permission")));
            String message = String.valueOf(values.get("message") == null ? "" : values.get("message"));
            if (id.isEmpty() || permission.isEmpty() || message.trim().isEmpty()) {
                continue;
            }
            this.joinMessageGroups.add(new JoinMessageDefinition(id,permission,message));
        }
    }

    private void loadNpcs(Config config) {
        this.npcs.clear();
        Map<String,Object> rawNpcs = config.getSection("npcs.entries").asMap();
        for (Map.Entry<String,Object> entry : rawNpcs.entrySet()) {
            String id = entry.getKey();
            if (id == null || !(entry.getValue() instanceof Map)) {
                continue;
            }
            String basePath = "npcs.entries." + id;
            String customName = config.getString(basePath + ".custom-name","");
            if (customName == null || customName.isEmpty()) {
                continue;
            }
            this.npcs.add(new NpcDefinition(
                    id,
                    trim(config.getString(basePath + ".entity-type","VILLAGER")),
                    customName,
                    trim(config.getString(basePath + ".display-name",id)),
                    trim(config.getString(basePath + ".command","")),
                    trim(config.getString(basePath + ".permission","")),
                    config.getBoolean(basePath + ".enabled",true),
                    trim(config.getString(basePath + ".world","")),
                    getDouble(config,basePath + ".x",0.0D),
                    getDouble(config,basePath + ".y",0.0D),
                    getDouble(config,basePath + ".z",0.0D),
                    getDouble(config,basePath + ".match-radius",0.0D)));
        }
    }

    private void loadGames(Config config) {
        this.games.clear();
        this.gamesById.clear();
        this.gamesBySlot.clear();

        Map<String,Object> rawGames = config.getSection("menu.games").asMap();
        for (Map.Entry<String,Object> entry : rawGames.entrySet()) {
            String key = entry.getKey();
            if (key == null || !(entry.getValue() instanceof Map)) {
                continue;
            }
            if (!key.matches("[a-zA-Z0-9_-]+")) {
                continue;
            }
            String basePath = "menu.games." + key;
            if (!config.getBoolean(basePath + ".enabled",true)) {
                continue;
            }
            String gameId = trim(config.getString(basePath + ".game-id",key));
            if (gameId.isEmpty()) {
                gameId = key;
            }
            LobbyMenuItem item = readItem(config,basePath,gameId,true,
                    config.getInt(basePath + ".slot",13),
                    config.getString(basePath + ".material","STONE"),
                    config.getInt(basePath + ".data",0),
                    config.getString(basePath + ".display-name",gameId),
                    config.getStringList(basePath + ".lore"));
            String directServer = trim(config.getString(basePath + ".direct-server",""));
            String defaultDirectPermission = "survival".equalsIgnoreCase(gameId)
                    ? LobbyPermissions.SURVIVAL : "";
            String directPermission = trim(config.getString(basePath + ".permission",
                    defaultDirectPermission));
            GameDefinition game = new GameDefinition(
                    gameId,
                    config.getBoolean(basePath + ".queue-enabled",true),
                    trim(config.getString(basePath + ".queue-permission",LobbyPermissions.queue(gameId))),
                    config.getBoolean(basePath + ".spectate-enabled",true),
                    directServer,
                    directPermission,
                    item);
            if (this.gamesById.containsKey(gameId)) {
                continue;
            }
            this.games.add(game);
            this.gamesById.put(gameId,game);
            this.gamesBySlot.put(Integer.valueOf(item.getSlot()),game);
        }
        Collections.sort(this.games,new Comparator<GameDefinition>() {
            @Override
            public int compare(GameDefinition left, GameDefinition right) {
                return Integer.compare(left.getMenuItem().getSlot(),right.getMenuItem().getSlot());
            }
        });
    }

    private LobbyMenuItem readItem(Config config, String path, String id, boolean defaultEnabled,
                                   int defaultSlot, String defaultMaterial, int defaultData,
                                   String defaultName, List<String> defaultLore) {
        boolean enabled = config.getBoolean(path + ".enabled",defaultEnabled);
        int slot = config.getInt(path + ".slot",defaultSlot);
        String material = trim(config.getString(path + ".material",defaultMaterial));
        int data = config.getInt(path + ".data",defaultData);
        String displayName = config.getString(path + ".display-name",defaultName);
        List<String> lore = config.getStringList(path + ".lore");
        if (!config.contains(path + ".lore") || lore.isEmpty()) {
            lore = defaultLore;
        }
        return new LobbyMenuItem(id,enabled,slot,material,data,displayName,lore);
    }

    private List<String> defaultLore(String... lines) {
        List<String> result = new ArrayList<String>();
        if (lines != null) {
            for (int i = 0; i < lines.length; i++) {
                result.add(lines[i]);
            }
        }
        return result;
    }

    private int normalizeMenuSize(int configured, int fallback) {
        if (configured < 9 || configured > 54 || configured % 9 != 0) {
            return fallback;
        }
        return configured;
    }

    private int normalizeTime(int time) {
        int normalized = time % 24000;
        return normalized < 0 ? normalized + 24000 : normalized;
    }

    private double getDouble(Config config, String path, double defaultValue) {
        Object value = config.get(path);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value != null) {
            try {
                return Double.parseDouble(String.valueOf(value));
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private String normalizeServerId(String configured) {
        String value = trim(configured);
        if (value.isEmpty()) {
            return "lobby-01";
        }
        return value;
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public int getConfigVersion() {
        return configVersion;
    }

    public boolean isDebug() {
        return debug;
    }

    public String getServerId() {
        return serverId;
    }

    public String getMessagesFile() {
        return messagesFile;
    }

    public boolean isJoinMessageEnabled() {
        return joinMessageEnabled;
    }

    public String getJoinMessageDefault() {
        return joinMessageDefault;
    }

    public List<JoinMessageDefinition> getJoinMessageGroups() {
        return Collections.unmodifiableList(joinMessageGroups);
    }

    public boolean isLoginSmokeEnabled() {
        return loginSmokeEnabled;
    }

    public double getLoginSmokeRadius() {
        return loginSmokeRadius;
    }

    public int getLoginSmokeCount() {
        return loginSmokeCount;
    }

    public int getLoginSmokeDurationTicks() {
        return loginSmokeDurationTicks;
    }

    public int getLoginSmokeIntervalTicks() {
        return loginSmokeIntervalTicks;
    }

    public String getLoginSmokeSound() {
        return loginSmokeSound;
    }

    public SpawnPoint getSpawn() {
        return spawn;
    }

    public boolean isSafeZoneEnabled() {
        return safeZoneEnabled;
    }

    public double getSafeZoneRadius() {
        return safeZoneRadius;
    }

    public double getSafeZoneMinY() {
        return safeZoneMinY;
    }

    public boolean isGamemodeEnabled() {
        return gamemodeEnabled;
    }

    public String getGamemodeMode() {
        return gamemodeMode;
    }

    public boolean isGamemodeAdminBypass() {
        return gamemodeAdminBypass;
    }

    public String getGamemodeBypassPermission() {
        return gamemodeBypassPermission;
    }

    public int getGamemodeCheckSeconds() {
        return gamemodeCheckSeconds;
    }

    public boolean isFlyEnabled() {
        return flyEnabled;
    }

    public String getFlyPermission() {
        return flyPermission;
    }

    public boolean isFlyAllowInAdventure() {
        return flyAllowInAdventure;
    }

    public boolean isFixedTimeEnabled() {
        return fixedTimeEnabled;
    }

    public int getFixedTime() {
        return fixedTime;
    }

    public boolean isDisableWeatherCycle() {
        return disableWeatherCycle;
    }

    public boolean isClearWeather() {
        return clearWeather;
    }

    public boolean isHideEnabled() {
        return hideEnabled;
    }

    public boolean isHideDefaultHidden() {
        return hideDefaultHidden;
    }

    public int getHideRefreshSeconds() {
        return hideRefreshSeconds;
    }

    public LobbyMenuItem getHideItem() {
        return hideItem;
    }

    public boolean isTeleportOnJoin() {
        return teleportOnJoin;
    }

    public boolean isClearInventoryOnJoin() {
        return clearInventoryOnJoin;
    }

    public boolean isHealOnJoin() {
        return healOnJoin;
    }

    public boolean isGiveItemsOnJoin() {
        return giveItemsOnJoin;
    }

    public boolean isProtectBlockBreak() {
        return protectBlockBreak;
    }

    public boolean isProtectBlockPlace() {
        return protectBlockPlace;
    }

    public boolean isProtectItemDrop() {
        return protectItemDrop;
    }

    public boolean isProtectDamage() {
        return protectDamage;
    }

    public boolean isProtectHunger() {
        return protectHunger;
    }

    public boolean isProtectWeather() {
        return protectWeather;
    }

    public boolean isProtectPvp() {
        return protectPvp;
    }

    public boolean isProtectionAdminBypass() {
        return protectionAdminBypass;
    }

    public boolean isQueuePermissionRequired() {
        return queuePermissionRequired;
    }

    public int getQueueStatusReminderSeconds() {
        return queueStatusReminderSeconds;
    }

    public boolean isNpcsEnabled() {
        return npcsEnabled;
    }

    public boolean isNpcCancelTrade() {
        return npcCancelTrade;
    }

    public long getNpcCooldownMillis() {
        return npcCooldownMillis;
    }

    public List<NpcDefinition> getNpcs() {
        return Collections.unmodifiableList(npcs);
    }

    public int getRoomRefreshSeconds() {
        return roomRefreshSeconds;
    }

    public boolean isRoomRequestOnJoin() {
        return roomRequestOnJoin;
    }

    public boolean isRoomRefreshOpenMenus() {
        return roomRefreshOpenMenus;
    }

    public int getRoomMaxDisplay() {
        return roomMaxDisplay;
    }

    public int getMainMenuSize() {
        return mainMenuSize;
    }

    public int getRoomMenuSize() {
        return roomMenuSize;
    }

    public int getSpectatorMenuSize() {
        return spectatorMenuSize;
    }

    public int getProfileMenuSize() {
        return profileMenuSize;
    }

    public int getProfileCenterSlot() {
        return profileCenterSlot;
    }

    public int getProfileBackSlot() {
        return profileBackSlot;
    }

    public List<String> getHotbarWarnings() {
        return Collections.unmodifiableList(hotbarWarnings);
    }

    public List<String> getMainMenuWarnings() {
        return Collections.unmodifiableList(mainMenuWarnings);
    }

    public int getBackSlot() {
        return backSlot;
    }

    public LobbyMenuItem getFillerItem() {
        return fillerItem;
    }

    public LobbyMenuItem getRoomItem() {
        return roomItem;
    }

    public LobbyMenuItem getMainSpectatorItem() {
        return mainSpectatorItem;
    }

    public LobbyMenuItem getMainLobbySelectorItem() {
        return mainLobbySelectorItem;
    }

    public LobbyMenuItem getVipEntryItem() {
        return vipEntryItem;
    }

    public boolean isVipShopEnabled() {
        return vipShopEnabled;
    }

    public int getVipShopSize() {
        return vipShopSize;
    }

    public int getVipShopBackSlot() {
        return vipShopBackSlot;
    }

    public int getVipShopInfoSlot() {
        return vipShopInfoItem == null ? vipShopInfoSlot : vipShopInfoItem.getSlot();
    }

    public int getVipShopDurationDays() {
        return vipShopDurationDays;
    }

    public LobbyMenuItem getVipShopInfoItem() {
        return vipShopInfoItem;
    }

    public List<VipTierDefinition> getVipTiers() {
        return Collections.unmodifiableList(vipTiers);
    }

    public VipTierDefinition getVipTierBySlot(int slot) {
        return vipTiersBySlot.get(Integer.valueOf(slot));
    }

    public VipTierDefinition getVipSwitchTierBySlot(int slot) {
        return vipSwitchTiersBySlot.get(Integer.valueOf(slot));
    }

    public List<String> getVipShopWarnings() {
        return Collections.unmodifiableList(vipShopWarnings);
    }

    public boolean isLobbySelectorEnabled() {
        return lobbySelectorEnabled;
    }

    public String getLobbySelectorPermission() {
        return lobbySelectorPermission;
    }

    public long getLobbySelectorCooldownMillis() {
        return lobbySelectorCooldownMillis;
    }

    public int getLobbySelectorSize() {
        return lobbySelectorSize;
    }

    public int getLobbySelectorBackSlot() {
        return lobbySelectorBackSlot;
    }

    public List<String> getLobbySelectorServers() {
        return Collections.unmodifiableList(lobbySelectorServers);
    }

    public boolean isLobbySelectorServerAllowed(String serverName) {
        if (serverName == null) {
            return false;
        }
        return lobbySelectorServers.contains(serverName.trim().toLowerCase(Locale.ROOT));
    }

    public LobbyMenuItem getInventoryItem(String id) {
        return inventoryItems.get(id);
    }

    public List<GameDefinition> getGames() {
        return Collections.unmodifiableList(games);
    }

    public GameDefinition getGame(String gameId) {
        if (gameId == null) {
            return null;
        }
        return gamesById.get(gameId);
    }

    public GameDefinition getGameBySlot(int slot) {
        return gamesBySlot.get(Integer.valueOf(slot));
    }

    public boolean isVipEnabled() {
        return vipEnabled;
    }

    public boolean isVipUseApi() {
        return vipUseApi;
    }

    public boolean isVipPermissionFallback() {
        return vipPermissionFallback;
    }

    public List<String> getVipPermissions() {
        return Collections.unmodifiableList(vipPermissions);
    }

    public String getVipFallbackLabel() {
        return vipFallbackLabel;
    }

    public boolean isLevelEnabled() {
        return levelEnabled;
    }

    public int getLevelCacheSeconds() {
        return levelCacheSeconds;
    }

    public String getLevelUnavailableLabel() {
        return levelUnavailableLabel;
    }
}
