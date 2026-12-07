package org.moboxmc.MoBoxGame.Lobby.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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
        assertTrue(config.isFixedTimeEnabled());
        assertEquals(6000,config.getFixedTime());
        assertFalse(config.isDisableWeatherCycle());
        assertFalse(config.isClearWeather());
        assertEquals(3,config.getGames().size());
        assertNotNull(config.getGame("bedwars"));
        assertEquals(15,config.getGame("bedwars").getMenuItem().getSlot());
        assertEquals(27,config.getMainMenuSize());
        assertEquals(54,config.getRoomMenuSize());
        assertTrue(config.getInventoryItem("game-menu").isEnabled());
        assertEquals(3,config.getVipPermissions().size());
        assertTrue(config.isVipUseApi());
        assertTrue(config.isHideEnabled());
        assertFalse(config.isHideDefaultHidden());
        assertEquals(5,config.getHideRefreshSeconds());
        assertNotNull(config.getHideItem());
        assertTrue(config.isProtectPvp());
        assertNotNull(service.getMessages().getString("queue.joined",""));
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
        assertTrue(descriptor.getStringList("depend").contains("MoBoxGame-Lib"));
        assertTrue(descriptor.contains("commands.lobby"));
        assertTrue(descriptor.contains("commands.queue"));
        assertTrue(descriptor.contains("commands.rooms"));
        assertTrue(descriptor.contains("commands.spectate"));
        assertTrue(descriptor.contains("commands.spawn"));
        assertTrue(descriptor.contains("commands.hide"));
    }
}
