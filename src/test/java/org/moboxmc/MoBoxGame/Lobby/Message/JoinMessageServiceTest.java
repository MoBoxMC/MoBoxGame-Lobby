package org.moboxmc.MoBoxGame.Lobby.Message;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class JoinMessageServiceTest {
    @Test
    public void selectsFirstMatchingGroupInConfiguredOrder() {
        List<Map<String,Object>> groups = new ArrayList<Map<String,Object>>();
        groups.add(group("vip","group.vip","&bVIP {player}"));
        groups.add(group("vip_plus","group.vip_plus","&dVIP+ {player}"));

        LobbyConfig config = config(true,"&7default","lobby-01",groups);
        Set<String> permissions = permissions("group.vip","group.vip_plus");

        assertEquals("§bVIP Alice",
                JoinMessageService.resolve(config,"Alice",permissions,10));
    }

    @Test
    public void usesConfiguredDefaultWhenNoGroupMatches() {
        LobbyConfig config = config(true,
                "&7{player}/{group}/{online}/{server}","lobby-02",
                new ArrayList<Map<String,Object>>());

        assertEquals("§7Alice/default/12/lobby-02",
                JoinMessageService.resolve(config,"Alice",new HashSet<String>(),12));
    }

    @Test
    public void formatsMatchedGroupPlaceholdersAndColors() {
        List<Map<String,Object>> groups = new ArrayList<Map<String,Object>>();
        groups.add(group("vip","group.vip","&b{group}&f/{player}&7/{online}&7/{server}"));
        LobbyConfig config = config(true,"&7default","lobby-03",groups);

        assertEquals("§bvip§f/Alice§7/8§7/lobby-03",
                JoinMessageService.resolve(config,"Alice",permissions("group.vip"),8));
    }

    @Test
    public void disabledJoinMessageReturnsNull() {
        LobbyConfig config = config(false,"&7default","lobby-04",
                new ArrayList<Map<String,Object>>());

        assertNull(JoinMessageService.resolve(config,"Alice",new HashSet<String>(),1));
    }

    @Test
    public void usesGreenForDefaultGroupAndFallback() throws Exception {
        LobbyConfig config = bundledConfig();
        String fallback = "§8[§a大厅§8] §aAlice §7进入了 §flobby-01§7，当前在线 §a12";
        String defaultGroup = "§8[§a玩家§8] §aAlice §7进入了 §flobby-01§7，当前在线 §a12";

        assertEquals(fallback,
                JoinMessageService.resolve(config,"Alice",new HashSet<String>(),12));
        assertEquals(defaultGroup,
                JoinMessageService.resolve(config,"Alice",permissions("group.default"),12));
    }

    @Test
    public void usesBlueForVipAndVipPlus() throws Exception {
        LobbyConfig config = bundledConfig();

        assertEquals("§8[§9VIP§8] §9Alice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions("group.vip"),12));
        assertEquals("§8[§9VIP+§8] §9Alice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions("group.vip_plus"),12));
    }

    @Test
    public void usesYellowForSvipAndSvipPlus() throws Exception {
        LobbyConfig config = bundledConfig();

        assertEquals("§8[§eSVIP§8] §eAlice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions("group.svip"),12));
        assertEquals("§8[§eSVIP+§8] §eAlice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions("group.svip_plus"),12));
    }

    @Test
    public void usesOrangeForMvpAndMvpPlus() throws Exception {
        LobbyConfig config = bundledConfig();

        assertEquals("§8[§6MVP§8] §6Alice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions("group.mvp"),12));
        assertEquals("§8[§6MVP+§8] §6Alice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions("group.mvp_plus"),12));
    }

    @Test
    public void usesRedForAdminBeforeAllVipGroups() throws Exception {
        LobbyConfig config = bundledConfig();
        Set<String> permissions = permissions(
                "group.default","group.vip","group.vip_plus","group.svip","group.svip_plus",
                "group.mvp","group.mvp_plus","moboxgame.lobby.admin");

        assertEquals("§8[§c管理§8] §cAlice §7进入了 §flobby-01§7，当前在线 §a12",
                JoinMessageService.resolve(config,"Alice",permissions,12));
    }

    private LobbyConfig bundledConfig() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-join-message-color-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyConfig config = new LobbyConfig();
        config.reload(service.getConfig());
        return config;
    }

    private LobbyConfig config(boolean enabled, String defaultMessage, String serverId,
                               List<Map<String,Object>> groups) {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("server-id",serverId);
        Map<String,Object> joinMessage = new LinkedHashMap<String,Object>();
        joinMessage.put("enabled",Boolean.valueOf(enabled));
        joinMessage.put("default",defaultMessage);
        joinMessage.put("groups",groups);
        root.put("join-message",joinMessage);
        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));
        return config;
    }

    private Map<String,Object> group(String id, String permission, String message) {
        Map<String,Object> group = new LinkedHashMap<String,Object>();
        group.put("id",id);
        group.put("permission",permission);
        group.put("message",message);
        return group;
    }

    private Set<String> permissions(String... values) {
        return new HashSet<String>(Arrays.asList(values));
    }
}
