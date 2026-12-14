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
        assertTrue(permissions.containsKey(LobbyPermissions.SWITCH));
        assertTrue(permissions.containsKey(LobbyPermissions.ADMIN));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("hunter")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("deathswap")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("bedwars")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("survival")));
        assertTrue(permissions.containsKey(LobbyPermissions.queue("tarkov")));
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
