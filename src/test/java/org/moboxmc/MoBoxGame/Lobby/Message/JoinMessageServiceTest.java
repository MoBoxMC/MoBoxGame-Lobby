package org.moboxmc.MoBoxGame.Lobby.Message;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.util.ArrayList;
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
        Set<String> permissions = new HashSet<String>();
        permissions.add("group.vip");
        permissions.add("group.vip_plus");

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
        Set<String> permissions = new HashSet<String>();
        permissions.add("group.vip");

        assertEquals("§bvip§f/Alice§7/8§7/lobby-03",
                JoinMessageService.resolve(config,"Alice",permissions,8));
    }

    @Test
    public void disabledJoinMessageReturnsNull() {
        LobbyConfig config = config(false,"&7default","lobby-04",
                new ArrayList<Map<String,Object>>());

        assertNull(JoinMessageService.resolve(config,"Alice",new HashSet<String>(),1));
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
}
