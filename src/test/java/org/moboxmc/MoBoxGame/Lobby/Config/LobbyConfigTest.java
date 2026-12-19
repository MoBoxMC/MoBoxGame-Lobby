package org.moboxmc.MoBoxGame.Lobby.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class LobbyConfigTest {
    @Test
    public void loadsBundledTemplate() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-config-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyConfig config = new LobbyConfig();
        config.reload(service.getConfig());

        assertEquals("lobby-01",config.getServerId());
        assertTrue(config.isFixedTimeEnabled());
        assertEquals(6000,config.getFixedTime());
        assertFalse(config.isDisableWeatherCycle());
        assertFalse(config.isClearWeather());
        assertEquals(4,config.getGames().size());
        assertNull(config.getGame("bedwars"));
        assertEquals(54,config.getMainMenuSize());
        assertEquals(54,config.getRoomMenuSize());
        assertEquals(45,config.getMainSpectatorItem().getSlot());
        assertEquals(49,config.getVipEntryItem().getSlot());
        assertEquals(53,config.getMainLobbySelectorItem().getSlot());
        assertEquals(2,config.getInventoryItem("spectator").getSlot());
        assertNull(config.getInventoryItem("return-lobby"));
        assertTrue(config.getMainMenuWarnings().isEmpty());
        assertEquals("&7查看当前生效 VIP、剩余时长与点券价格",config.getVipEntryItem().getLore().get(0));
        assertFalse(config.getVipEntryItem().getLore().contains("到期时间"));
        assertTrue(config.isVipShopEnabled());
        assertEquals(54,config.getVipShopSize());
        assertEquals(49,config.getVipShopBackSlot());
        assertEquals(4,config.getVipShopInfoSlot());
        assertEquals(30,config.getVipShopDurationDays());
        assertEquals(6,config.getVipTiers().size());
        assertEquals(38L,findVipTier(config,1).getPricePoints());
        assertEquals(68L,findVipTier(config,2).getPricePoints());
        assertEquals(138L,findVipTier(config,3).getPricePoints());
        assertEquals(168L,findVipTier(config,4).getPricePoints());
        assertEquals(238L,findVipTier(config,5).getPricePoints());
        assertEquals(268L,findVipTier(config,6).getPricePoints());
        assertEquals(19,findVipTier(config,1).getItem().getSlot());
        assertEquals(24,findVipTier(config,6).getItem().getSlot());
        assertEquals(28,findVipTier(config,1).getSwitchItem().getSlot());
        assertEquals(33,findVipTier(config,6).getSwitchItem().getSlot());
        assertTrue(config.getVipShopWarnings().isEmpty());
        String infoLore = config.getVipShopInfoItem().getLore().toString();
        assertTrue(infoLore.contains("remaining_vip"));
        assertTrue(infoLore.contains("remaining_vip_plus"));
        assertTrue(infoLore.contains("remaining_svip"));
        assertTrue(infoLore.contains("remaining_svip_plus"));
        assertTrue(infoLore.contains("remaining_mvp"));
        assertTrue(infoLore.contains("remaining_mvp_plus"));
        assertFalse(infoLore.contains("到期"));
        assertEquals("&7继承普通玩家（default）全部权限",findVipTier(config,1).getInheritText());
        assertEquals("&7继承上一级（{previous}）全部权限",findVipTier(config,2).getInheritText());
        assertTrue(findVipTier(config,1).getBenefits().contains("&7解锁 VIP 专属头衔"));
        assertTrue(findVipTier(config,3).getBenefits().contains("&7大厅与未来生存大服公共飞行"));
        assertTrue(findVipTier(config,4).getBenefits().contains("&7Proxy 排队优先（VIP/普通独立 1:1 交替）"));
        assertTrue(findVipTier(config,5).getBenefits().contains("&7猎人游戏角色偏好优先（比例配额内）"));
        assertTrue(findVipTier(config,6).getBenefits().contains("&7满房加入资格"));
        assertEquals(7,config.getHideItem().getSlot());
        assertEquals(27,config.getProfileMenuSize());
        assertEquals(13,config.getProfileCenterSlot());
        assertEquals(22,config.getProfileBackSlot());
        assertTrue(config.getHotbarWarnings().isEmpty());
        assertTrue(config.isLobbySelectorEnabled());
        assertEquals("moboxgame.lobby.switch",config.getLobbySelectorPermission());
        assertEquals(3000L,config.getLobbySelectorCooldownMillis());
        assertEquals(2,config.getLobbySelectorServers().size());
        assertTrue(config.isLobbySelectorServerAllowed("lobby-02"));
        assertTrue(config.getInventoryItem("game-menu").isEnabled());
        assertEquals(3,config.getVipPermissions().size());
        assertTrue(config.isVipUseApi());
        assertTrue(config.isHideEnabled());
        assertFalse(config.isHideDefaultHidden());
        assertEquals(5,config.getHideRefreshSeconds());
        assertNotNull(config.getHideItem());
        assertTrue(config.isProtectPvp());
        assertFalse(config.isQueuePermissionRequired());
        assertEquals(10,config.getQueueStatusReminderSeconds());
        assertTrue(config.isSafeZoneEnabled());
        assertEquals(100.0D,config.getSafeZoneRadius(),0.0001D);
        assertEquals(0.0D,config.getSafeZoneMinY(),0.0001D);
        GameDefinition survival = config.getGame("survival");
        assertNotNull(survival);
        assertEquals(29,survival.getMenuItem().getSlot());
        assertEquals("&a进入生存大服",survival.getMenuItem().getDisplayName());
        assertEquals(4,survival.getMenuItem().getLore().size());
        assertTrue(survival.getMenuItem().getLore().contains("&7服务器：&f{server}"));
        assertTrue(survival.getMenuItem().getLore().contains("&7状态：&a{server_status}"));
        assertEquals("&a点击进入",survival.getMenuItem().getLore().get(3));
        assertFalse(survival.isQueueEnabled());
        assertTrue(survival.hasDirectServer());
        assertEquals("survival-01",survival.getDirectServer());
        assertTrue(survival.hasDirectPermission());
        assertEquals(LobbyPermissions.SURVIVAL,survival.getDirectPermission());
        assertFalse(config.getGame("tarkov").isQueueEnabled());
        assertFalse(config.getGame("tarkov").hasDirectServer());
        assertTrue(config.isGamemodeEnabled());
        assertEquals("ADVENTURE",config.getGamemodeMode());
        assertTrue(config.isGamemodeAdminBypass());
        assertEquals("moboxgame.lobby.admin",config.getGamemodeBypassPermission());
        assertTrue(config.isFlyEnabled());
        assertEquals("moboxgame.fly",config.getFlyPermission());
        assertTrue(config.isFlyAllowInAdventure());
        assertTrue(config.isProtectionAdminBypass());
        assertTrue(config.isNpcsEnabled());
        assertTrue(config.isNpcCancelTrade());
        assertEquals(1000L,config.getNpcCooldownMillis());
        assertEquals(7,config.getNpcs().size());
        assertNull(findNpc(config,"main_bedwars"));
        assertEquals("queue survival",findNpc(config,"main_survival").getCommand());
        assertEquals("",findNpc(config,"village_wood").getCommand());
        assertEquals(1.8D,findNpc(config,"main_survival").getMatchRadius(),0.0001D);
        assertTrue(config.isJoinMessageEnabled());
        assertEquals(8,config.getJoinMessageGroups().size());
        assertEquals("admin",config.getJoinMessageGroups().get(0).getId());
        assertEquals("default",config.getJoinMessageGroups().get(7).getId());
        assertEquals("group.vip",findJoinGroup(config,"vip").getPermission());
        assertTrue(config.isLoginSmokeEnabled());
        assertEquals(1.5D,config.getLoginSmokeRadius(),0.0001D);
        assertEquals(12,config.getLoginSmokeCount());
        assertEquals(40,config.getLoginSmokeDurationTicks());
        assertEquals(10,config.getLoginSmokeIntervalTicks());
        assertEquals("",config.getLoginSmokeSound());
        assertNotNull(service.getMessages().getString("queue.pending",""));
    }

    @Test
    public void supportsCustomFixedTimeSettings() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("server-id","lobby-02");
        Map<String,Object> world = new LinkedHashMap<String,Object>();
        Map<String,Object> fixedTime = new LinkedHashMap<String,Object>();
        fixedTime.put("enabled",Boolean.FALSE);
        fixedTime.put("time",Integer.valueOf(18000));
        world.put("fixed-time",fixedTime);
        Map<String,Object> weather = new LinkedHashMap<String,Object>();
        weather.put("disable-weather-cycle",Boolean.TRUE);
        weather.put("clear",Boolean.TRUE);
        world.put("weather",weather);
        root.put("world",world);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertEquals("lobby-02",config.getServerId());
        assertFalse(config.isFixedTimeEnabled());
        assertEquals(18000,config.getFixedTime());
        assertTrue(config.isDisableWeatherCycle());
        assertTrue(config.isClearWeather());
    }

    @Test
    public void supportsCustomHideAndPvpSettings() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("server-id","lobby-03");
        Map<String,Object> hide = new LinkedHashMap<String,Object>();
        hide.put("enabled",Boolean.FALSE);
        hide.put("default-hidden",Boolean.TRUE);
        hide.put("refresh-interval-seconds",Integer.valueOf(0));
        Map<String,Object> iface = new LinkedHashMap<String,Object>();
        iface.put("enabled",Boolean.FALSE);
        iface.put("slot",Integer.valueOf(6));
        hide.put("item",iface);
        root.put("hide",hide);
        Map<String,Object> lobby = new LinkedHashMap<String,Object>();
        Map<String,Object> protection = new LinkedHashMap<String,Object>();
        protection.put("pvp",Boolean.FALSE);
        lobby.put("protection",protection);
        root.put("lobby",lobby);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertFalse(config.isHideEnabled());
        assertTrue(config.isHideDefaultHidden());
        assertEquals(0,config.getHideRefreshSeconds());
        assertFalse(config.getHideItem().isEnabled());
        assertEquals(6,config.getHideItem().getSlot());
        assertFalse(config.isProtectPvp());
    }

    private NpcDefinition findNpc(LobbyConfig config, String id) {
        for (NpcDefinition npc : config.getNpcs()) {
            if (id.equals(npc.getId())) {
                return npc;
            }
        }
        return null;
    }

    private VipTierDefinition findVipTier(LobbyConfig config, int level) {
        for (VipTierDefinition tier : config.getVipTiers()) {
            if (tier.getLevel() == level) {
                return tier;
            }
        }
        return null;
    }

    private JoinMessageDefinition findJoinGroup(LobbyConfig config, String id) {
        for (JoinMessageDefinition definition : config.getJoinMessageGroups()) {
            if (id.equals(definition.getId())) {
                return definition;
            }
        }
        return null;
    }

    @Test
    public void supportsCustomGamemodeAndFlySettings() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("server-id","lobby-05");
        Map<String,Object> gamemode = new LinkedHashMap<String,Object>();
        gamemode.put("enabled",Boolean.FALSE);
        gamemode.put("mode","CREATIVE");
        gamemode.put("admin-bypass",Boolean.FALSE);
        gamemode.put("bypass-permission","custom.lobby.mode");
        gamemode.put("check-interval-seconds",Integer.valueOf(15));
        root.put("gamemode",gamemode);
        Map<String,Object> fly = new LinkedHashMap<String,Object>();
        fly.put("enabled",Boolean.FALSE);
        fly.put("permission","custom.lobby.fly");
        fly.put("allow-in-adventure",Boolean.FALSE);
        root.put("fly",fly);
        Map<String,Object> lobby = new LinkedHashMap<String,Object>();
        Map<String,Object> protection = new LinkedHashMap<String,Object>();
        protection.put("admin-bypass",Boolean.FALSE);
        lobby.put("protection",protection);
        root.put("lobby",lobby);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertFalse(config.isGamemodeEnabled());
        assertEquals("CREATIVE",config.getGamemodeMode());
        assertFalse(config.isGamemodeAdminBypass());
        assertEquals("custom.lobby.mode",config.getGamemodeBypassPermission());
        assertEquals(15,config.getGamemodeCheckSeconds());
        assertFalse(config.isFlyEnabled());
        assertEquals("custom.lobby.fly",config.getFlyPermission());
        assertFalse(config.isFlyAllowInAdventure());
        assertFalse(config.isProtectionAdminBypass());
    }

    @Test
    public void supportsCustomQueueAndSafeZoneSettings() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("server-id","lobby-04");
        Map<String,Object> queue = new LinkedHashMap<String,Object>();
        queue.put("permission-required",Boolean.TRUE);
        root.put("queue",queue);
        Map<String,Object> spawn = new LinkedHashMap<String,Object>();
        Map<String,Object> safeZone = new LinkedHashMap<String,Object>();
        safeZone.put("enabled",Boolean.FALSE);
        safeZone.put("radius",Integer.valueOf(50));
        safeZone.put("min-y",Integer.valueOf(-10));
        spawn.put("safe-zone",safeZone);
        root.put("spawn",spawn);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertTrue(config.isQueuePermissionRequired());
        assertFalse(config.isSafeZoneEnabled());
        assertEquals(50.0D,config.getSafeZoneRadius(),0.0001D);
        assertEquals(-10.0D,config.getSafeZoneMinY(),0.0001D);
    }

    @Test
    public void fallsBackLegacyHotbarSlotsToSafeShortcuts() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        Map<String,Object> lobby = new LinkedHashMap<String,Object>();
        Map<String,Object> inventory = new LinkedHashMap<String,Object>();
        inventory.put("spectator",itemConfig(18));
        inventory.put("leave-queue",itemConfig(26));
        inventory.put("return-lobby",itemConfig(6));
        lobby.put("inventory",inventory);
        root.put("lobby",lobby);
        Map<String,Object> hide = new LinkedHashMap<String,Object>();
        Map<String,Object> hideItem = new LinkedHashMap<String,Object>();
        hideItem.put("slot",Integer.valueOf(20));
        hide.put("item",hideItem);
        root.put("hide",hide);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertEquals(2,config.getInventoryItem("spectator").getSlot());
        assertEquals(8,config.getInventoryItem("leave-queue").getSlot());
        assertNull(config.getInventoryItem("return-lobby"));
        assertEquals(7,config.getHideItem().getSlot());
        assertEquals(3,config.getHotbarWarnings().size());
    }

    @Test
    public void ignoresRemovedReturnLobbyEntriesAndDetectsMainMenuSlotConflicts() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        Map<String,Object> menu = new LinkedHashMap<String,Object>();
        Map<String,Object> mainItems = new LinkedHashMap<String,Object>();
        Map<String,Object> spectator = new LinkedHashMap<String,Object>();
        spectator.put("slot",Integer.valueOf(45));
        mainItems.put("spectator",spectator);
        Map<String,Object> removedMainReturn = new LinkedHashMap<String,Object>();
        removedMainReturn.put("slot",Integer.valueOf(53));
        mainItems.put("return-lobby",removedMainReturn);
        menu.put("main-items",mainItems);
        Map<String,Object> vipEntry = new LinkedHashMap<String,Object>();
        vipEntry.put("slot",Integer.valueOf(49));
        menu.put("vip-entry",vipEntry);
        Map<String,Object> selector = new LinkedHashMap<String,Object>();
        selector.put("slot",Integer.valueOf(53));
        menu.put("lobby-selector",selector);
        root.put("menu",menu);
        Map<String,Object> lobby = new LinkedHashMap<String,Object>();
        Map<String,Object> inventory = new LinkedHashMap<String,Object>();
        inventory.put("return-lobby",itemConfig(6));
        lobby.put("inventory",inventory);
        root.put("lobby",lobby);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertNull(config.getInventoryItem("return-lobby"));
        assertEquals(45,config.getMainSpectatorItem().getSlot());
        assertEquals(49,config.getVipEntryItem().getSlot());
        assertEquals(53,config.getMainLobbySelectorItem().getSlot());
        assertTrue(config.getMainMenuWarnings().isEmpty());

        Map<String,Object> conflictRoot = new LinkedHashMap<String,Object>();
        Map<String,Object> conflictMenu = new LinkedHashMap<String,Object>();
        Map<String,Object> conflictMainItems = new LinkedHashMap<String,Object>();
        Map<String,Object> conflictSpectator = new LinkedHashMap<String,Object>();
        conflictSpectator.put("slot",Integer.valueOf(49));
        conflictMainItems.put("spectator",conflictSpectator);
        conflictMenu.put("main-items",conflictMainItems);
        Map<String,Object> conflictVip = new LinkedHashMap<String,Object>();
        conflictVip.put("slot",Integer.valueOf(49));
        conflictMenu.put("vip-entry",conflictVip);
        Map<String,Object> conflictSelector = new LinkedHashMap<String,Object>();
        conflictSelector.put("slot",Integer.valueOf(53));
        conflictMenu.put("lobby-selector",conflictSelector);
        conflictRoot.put("menu",conflictMenu);

        LobbyConfig conflicted = new LobbyConfig();
        conflicted.reload(new MapConfig(conflictRoot));

        assertEquals(1,conflicted.getMainMenuWarnings().size());
        assertTrue(conflicted.getMainMenuWarnings().get(0).contains("主菜单槽位冲突"));
        assertTrue(conflicted.getMainMenuWarnings().get(0).contains("49"));
    }

    private Map<String,Object> itemConfig(int slot) {
        Map<String,Object> item = new LinkedHashMap<String,Object>();
        item.put("slot",Integer.valueOf(slot));
        return item;
    }

    @Test
    public void supportsCustomVipShopDurationAndPrice() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        Map<String,Object> vip = new LinkedHashMap<String,Object>();
        Map<String,Object> shop = new LinkedHashMap<String,Object>();
        shop.put("enabled",Boolean.FALSE);
        shop.put("duration-days",Integer.valueOf(7));
        Map<String,Object> tiers = new LinkedHashMap<String,Object>();
        Map<String,Object> tier = new LinkedHashMap<String,Object>();
        tier.put("id","vip_test");
        tier.put("slot",Integer.valueOf(30));
        tier.put("price-points",Long.valueOf(99L));
        tiers.put("1",tier);
        shop.put("tiers",tiers);
        vip.put("shop",shop);
        root.put("vip",vip);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertFalse(config.isVipShopEnabled());
        assertEquals(7,config.getVipShopDurationDays());
        assertEquals(1,config.getVipTiers().size());
        assertEquals(99L,findVipTier(config,1).getPricePoints());
        assertEquals(30,findVipTier(config,1).getItem().getSlot());
    }

    @Test
    public void supportsDirectServerGameEntryConfiguration() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        Map<String,Object> menu = new LinkedHashMap<String,Object>();
        Map<String,Object> games = new LinkedHashMap<String,Object>();

        Map<String,Object> direct = new LinkedHashMap<String,Object>();
        direct.put("enabled",Boolean.TRUE);
        direct.put("slot",Integer.valueOf(29));
        direct.put("queue-enabled",Boolean.FALSE);
        direct.put("direct-server","  SURVIVAL-02  ");
        direct.put("permission","custom.lobby.survival");
        games.put("direct_game",direct);

        Map<String,Object> unavailable = new LinkedHashMap<String,Object>();
        unavailable.put("enabled",Boolean.TRUE);
        unavailable.put("slot",Integer.valueOf(33));
        unavailable.put("queue-enabled",Boolean.FALSE);
        games.put("coming_soon",unavailable);

        Map<String,Object> invalidDirect = new LinkedHashMap<String,Object>();
        invalidDirect.put("enabled",Boolean.TRUE);
        invalidDirect.put("slot",Integer.valueOf(34));
        invalidDirect.put("queue-enabled",Boolean.FALSE);
        invalidDirect.put("direct-server","../survival");
        games.put("invalid_direct",invalidDirect);

        menu.put("games",games);
        root.put("menu",menu);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        GameDefinition directGame = config.getGame("direct_game");
        assertNotNull(directGame);
        assertFalse(directGame.isQueueEnabled());
        assertTrue(directGame.hasDirectServer());
        assertEquals("survival-02",directGame.getDirectServer());
        assertTrue(directGame.hasDirectPermission());
        assertEquals("custom.lobby.survival",directGame.getDirectPermission());

        GameDefinition comingSoon = config.getGame("coming_soon");
        assertNotNull(comingSoon);
        assertFalse(comingSoon.isQueueEnabled());
        assertFalse(comingSoon.hasDirectServer());
        assertFalse(comingSoon.hasDirectPermission());

        GameDefinition invalid = config.getGame("invalid_direct");
        assertNotNull(invalid);
        assertFalse(invalid.hasDirectServer());
    }

    @Test
    public void supportsCustomLobbySelectorAndQueueReminderSettings() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        Map<String,Object> queue = new LinkedHashMap<String,Object>();
        queue.put("status-reminder-seconds",Integer.valueOf(4));
        root.put("queue",queue);
        Map<String,Object> menu = new LinkedHashMap<String,Object>();
        Map<String,Object> selector = new LinkedHashMap<String,Object>();
        selector.put("enabled",Boolean.FALSE);
        selector.put("permission","custom.lobby.switch");
        selector.put("cooldown-millis",Long.valueOf(5000L));
        selector.put("size",Integer.valueOf(54));
        selector.put("back-slot",Integer.valueOf(49));
        selector.put("servers",java.util.Arrays.asList("lobby-03","lobby-04"));
        menu.put("lobby-selector",selector);
        root.put("menu",menu);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertEquals(4,config.getQueueStatusReminderSeconds());
        assertFalse(config.isLobbySelectorEnabled());
        assertEquals("custom.lobby.switch",config.getLobbySelectorPermission());
        assertEquals(5000L,config.getLobbySelectorCooldownMillis());
        assertEquals(54,config.getLobbySelectorSize());
        assertEquals(49,config.getLobbySelectorBackSlot());
        assertEquals(2,config.getLobbySelectorServers().size());
        assertTrue(config.isLobbySelectorServerAllowed("lobby-04"));
    }

    @Test
    public void supportsCustomLoginSmokeSettings() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        Map<String,Object> loginEffect = new LinkedHashMap<String,Object>();
        Map<String,Object> smoke = new LinkedHashMap<String,Object>();
        smoke.put("enabled",Boolean.FALSE);
        smoke.put("radius",Double.valueOf(2.5D));
        smoke.put("count",Integer.valueOf(20));
        smoke.put("duration-ticks",Integer.valueOf(60));
        smoke.put("interval-ticks",Integer.valueOf(5));
        smoke.put("sound","FIZZ");
        loginEffect.put("smoke",smoke);
        root.put("login-effect",loginEffect);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertFalse(config.isLoginSmokeEnabled());
        assertEquals(2.5D,config.getLoginSmokeRadius(),0.0001D);
        assertEquals(20,config.getLoginSmokeCount());
        assertEquals(60,config.getLoginSmokeDurationTicks());
        assertEquals(5,config.getLoginSmokeIntervalTicks());
        assertEquals("FIZZ",config.getLoginSmokeSound());
    }

    @Test
    public void supportsLegacyConfigKeysDuringMigration() {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("configVersion",Integer.valueOf(2));
        Map<String,Object> server = new LinkedHashMap<String,Object>();
        server.put("id","legacy-lobby");
        root.put("server",server);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));

        assertEquals(2,config.getConfigVersion());
        assertEquals("legacy-lobby",config.getServerId());
    }

    @Test
    public void pluginDescriptorContainsCommands() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-plugin-descriptor-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,"plugin.yml","plugin.yml");
        Config descriptor = service.getConfig();

        assertEquals("org.moboxmc.MoBoxGame.Lobby.MoBoxGameLobby",
                descriptor.getString("main",""));
        assertEquals("0.2.1",descriptor.getString("version",""));
        assertTrue(descriptor.getStringList("depend").contains("MoBoxGame-Lib"));
        assertTrue(descriptor.getStringList("softdepend").contains("MoBoxGame-Menu"));
        assertTrue(descriptor.getStringList("softdepend").contains("MoBoxGame-Points"));
        assertTrue(descriptor.contains("commands.lobby"));
        assertTrue(descriptor.contains("commands.queue"));
        assertTrue(descriptor.contains("commands.rooms"));
        assertTrue(descriptor.contains("commands.spectate"));
        assertTrue(descriptor.contains("commands.spawn"));
        assertTrue(descriptor.contains("commands.hide"));
        assertTrue(descriptor.contains("commands.fly"));
    }
}
