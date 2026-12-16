package org.moboxmc.MoBoxGame.Lobby.API;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class LobbyPermissionContractTest {
    @Test
    public void descriptorContainsCentralPermissionNodes() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-plugin-permission-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,"plugin.yml","plugin.yml");
        Config descriptor = service.getConfig();

        Map<String,Object> permissions = descriptor.getSection("permissions").asMap();
        assertTrue(permissions.containsKey(LobbyPermissions.USE));
        assertTrue(permissions.containsKey(LobbyPermissions.SPECTATE));
        assertTrue(permissions.containsKey(LobbyPermissions.HIDE));
        assertTrue(permissions.containsKey(LobbyPermissions.FLY));
        assertTrue(permissions.containsKey(LobbyPermissions.FLY_LEGACY));
        assertTrue(permissions.containsKey(LobbyPermissions.SWITCH));
        assertTrue(permissions.containsKey(LobbyPermissions.SURVIVAL));
        assertTrue(permissions.containsKey(LobbyPermissions.ADMIN));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("hunter")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("deathswap")));
        assertFalse(permissions.containsKey(LobbyPermissions.queue("bedwars")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("survival")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("tarkov")));
    }

    @Test
    public void descriptorKeepsFlyLegacyAliasAsChildAndDefaultDenied() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-fly-permission-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,"plugin.yml","plugin.yml");
        Config descriptor = service.getConfig();

        Map<String,Object> permissions = descriptor.getSection("permissions").asMap();
        Map<?,?> canonical = (Map<?,?>) permissions.get(LobbyPermissions.FLY);
        Map<?,?> legacy = (Map<?,?>) permissions.get(LobbyPermissions.FLY_LEGACY);
        assertNotNull(canonical);
        assertNotNull(legacy);
        assertFalse(Boolean.TRUE.equals(canonical.get("default")));
        assertFalse(Boolean.TRUE.equals(legacy.get("default")));
        Map<?,?> children = (Map<?,?>) canonical.get("children");
        assertNotNull(children);
        assertTrue(Boolean.TRUE.equals(children.get(LobbyPermissions.FLY_LEGACY)));
    }

    @Test
    public void survivalDirectEntryPermissionDefaultsAllowed() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-survival-permission-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,"plugin.yml","plugin.yml");
        Config descriptor = service.getConfig();

        Map<String,Object> permissions = descriptor.getSection("permissions").asMap();
        Map<?,?> survival = (Map<?,?>) permissions.get(LobbyPermissions.SURVIVAL);
        assertNotNull(survival);
        assertTrue(Boolean.TRUE.equals(survival.get("default")));
    }

    @Test
    public void flyCommandDefersToCompatibilityAwareExecutor() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-fly-command-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,"plugin.yml","plugin.yml");
        Config descriptor = service.getConfig();

        assertTrue(descriptor.contains("commands.fly"));
        assertFalse(descriptor.contains("commands.fly.permission"));
    }

    @Test
    public void bundledQueuePermissionsMatchGeneratedNodes() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-permission-test");
        YamlConfigService service = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyConfig config = new LobbyConfig();
        config.reload(service.getConfig());
        for (GameDefinition game : config.getGames()) {
            assertTrue(game.hasQueuePermission());
            assertEquals(LobbyPermissions.queue(game.getGameId()),game.getQueuePermission());
        }
    }
}
