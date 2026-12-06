package org.moboxmc.MoBoxGame.Lobby.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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
        assertEquals(3,config.getGames().size());
        assertNotNull(config.getGame("bedwars"));
        assertEquals(15,config.getGame("bedwars").getMenuItem().getSlot());
        assertEquals(27,config.getMainMenuSize());
        assertEquals(54,config.getRoomMenuSize());
        assertTrue(config.getInventoryItem("game-menu").isEnabled());
        assertEquals(3,config.getVipPermissions().size());
        assertTrue(config.isVipUseApi());
        assertNotNull(service.getMessages().getString("queue.joined",""));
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
    public void pluginDescriptorContainsCommands() {
        InputStream input = getClass().getClassLoader().getResourceAsStream("plugin.yml");
        assertNotNull(input);
        Map<?,?> descriptor = (Map<?,?>) new Yaml().load(input);
        assertEquals("org.moboxmc.MoBoxGame.Lobby.MoBoxGameLobby",descriptor.get("main"));
        List<?> dependencies = (List<?>) descriptor.get("depend");
        assertNotNull(dependencies);
        assertTrue(dependencies.contains("MoBoxGame-Lib"));
        Map<?,?> commands = (Map<?,?>) descriptor.get("commands");
        assertNotNull(commands);
        assertTrue(commands.containsKey("lobby"));
        assertTrue(commands.containsKey("queue"));
        assertTrue(commands.containsKey("rooms"));
        assertTrue(commands.containsKey("spectate"));
        assertTrue(commands.containsKey("spawn"));
    }
}
