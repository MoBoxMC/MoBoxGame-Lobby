package org.moboxmc.MoBoxGame.Lobby.Network;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.MapConfig;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProxyServerSwitchServiceTest {
    private static final Logger LOGGER = Logger.getLogger("moboxgame-lobby-switch-test");

    static {
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(Level.OFF);
    }

    @Test
    public void acceptsConfiguredLobbyStyleNames() {
        assertTrue(ProxyServerSwitchService.isValidServerName("lobby-01"));
        assertTrue(ProxyServerSwitchService.isValidServerName("lobby_02"));
        assertTrue(ProxyServerSwitchService.isValidServerName("survival-01"));
    }

    @Test
    public void rejectsCommandOrPathInjection() {
        assertFalse(ProxyServerSwitchService.isValidServerName("lobby-01 game-server"));
        assertFalse(ProxyServerSwitchService.isValidServerName("../login"));
        assertFalse(ProxyServerSwitchService.isValidServerName(""));
    }

    @Test
    public void directConnectUsesConfiguredServerOutsideLobbySelectorWhitelist() throws Exception {
        LobbyConfig config = config("lobby-01",60000L,false,"survival-01",LobbyPermissions.SURVIVAL);
        assertTrue(ProxyServerSwitchService.isDirectServerAllowed(config,"survival-01"));
        assertFalse(ProxyServerSwitchService.isDirectServerAllowed(config,"lobby-01"));
        assertFalse(ProxyServerSwitchService.isDirectServerAllowed(config,"survival-02"));

        ProxyServerSwitchService service = service(config);
        FakePlayerHandler handler = new FakePlayerHandler(true,false,true);
        ProxyServerSwitchService.Result result = service.requestDirect(
                handler.player()," SURVIVAL-01 ",LobbyPermissions.SURVIVAL);

        assertEquals(ProxyServerSwitchService.Result.SUCCESS,result);
        assertEquals(1,handler.messages.size());
        assertConnectPayload(handler.messages.get(0),"survival-01");
        assertTrue(handler.commands.isEmpty());

        FakePlayerHandler lobbyPlayer = new FakePlayerHandler(true,false,true);
        assertEquals(ProxyServerSwitchService.Result.INVALID_SERVER,
                service.requestDirect(lobbyPlayer.player(),"lobby-01",LobbyPermissions.SWITCH));
        assertTrue(lobbyPlayer.messages.isEmpty());
    }

    @Test
    public void lobbySelectorStillUsesItsOwnWhitelist() throws Exception {
        LobbyConfig config = config("lobby-01",60000L,true,"survival-01",LobbyPermissions.SURVIVAL);
        ProxyServerSwitchService service = service(config);

        FakePlayerHandler directPlayer = new FakePlayerHandler(true,false,true);
        assertEquals(ProxyServerSwitchService.Result.INVALID_SERVER,
                service.request(directPlayer.player(),"survival-01"));
        assertTrue(directPlayer.messages.isEmpty());

        FakePlayerHandler lobbyPlayer = new FakePlayerHandler(true,false,true);
        assertEquals(ProxyServerSwitchService.Result.SUCCESS,
                service.request(lobbyPlayer.player(),"lobby-02"));
        assertEquals(1,lobbyPlayer.messages.size());
        assertConnectPayload(lobbyPlayer.messages.get(0),"lobby-02");
    }

    @Test
    public void directConnectRequiresPermissionAndConfiguredServer() throws Exception {
        LobbyConfig config = config("lobby-01",60000L,true,"survival-01",LobbyPermissions.SURVIVAL);
        ProxyServerSwitchService service = service(config);

        FakePlayerHandler noPermission = new FakePlayerHandler(false,false,true);
        assertEquals(ProxyServerSwitchService.Result.NO_PERMISSION,
                service.requestDirect(noPermission.player(),"survival-01",LobbyPermissions.SURVIVAL));
        assertTrue(noPermission.messages.isEmpty());

        FakePlayerHandler player = new FakePlayerHandler(true,false,true);
        assertEquals(ProxyServerSwitchService.Result.INVALID_SERVER,
                service.requestDirect(player.player(),"survival-02",LobbyPermissions.SURVIVAL));
        assertEquals(ProxyServerSwitchService.Result.INVALID_SERVER,
                service.requestDirect(player.player(),"../survival",LobbyPermissions.SURVIVAL));
        assertTrue(player.messages.isEmpty());
    }

    @Test
    public void directConnectEnforcesCooldown() throws Exception {
        LobbyConfig config = config("lobby-01",60000L,true,"survival-01",LobbyPermissions.SURVIVAL);
        ProxyServerSwitchService service = service(config);
        FakePlayerHandler player = new FakePlayerHandler(true,false,true);
        Player proxy = player.player();

        assertEquals(ProxyServerSwitchService.Result.SUCCESS,
                service.requestDirect(proxy,"survival-01",LobbyPermissions.SURVIVAL));
        assertEquals(ProxyServerSwitchService.Result.COOLDOWN,
                service.requestDirect(proxy,"survival-01",LobbyPermissions.SURVIVAL));
        assertEquals(1,player.messages.size());
    }

    @Test
    public void directConnectFallsBackToServerCommandAndReportsFailure() throws Exception {
        LobbyConfig config = config("lobby-01",60000L,true,"survival-01",LobbyPermissions.SURVIVAL);
        ProxyServerSwitchService service = service(config);

        FakePlayerHandler fallback = new FakePlayerHandler(true,true,true);
        assertEquals(ProxyServerSwitchService.Result.SUCCESS,
                service.requestDirect(fallback.player(),"survival-01",LobbyPermissions.SURVIVAL));
        assertTrue(fallback.messages.isEmpty());
        assertEquals(Arrays.asList("server survival-01"),fallback.commands);

        FakePlayerHandler failed = new FakePlayerHandler(true,true,false);
        assertEquals(ProxyServerSwitchService.Result.SEND_FAILED,
                service.requestDirect(failed.player(),"survival-01",LobbyPermissions.SURVIVAL));
        assertTrue(failed.messages.isEmpty());
        assertEquals(Arrays.asList("server survival-01"),failed.commands);
    }

    @Test
    public void directConnectDetectsCurrentServer() throws Exception {
        LobbyConfig config = config("survival-01",60000L,true,"survival-01",LobbyPermissions.SURVIVAL);
        ProxyServerSwitchService service = service(config);
        FakePlayerHandler player = new FakePlayerHandler(true,false,true);

        assertEquals(ProxyServerSwitchService.Result.CURRENT_SERVER,
                service.requestDirect(player.player(),"survival-01",LobbyPermissions.SURVIVAL));
        assertTrue(player.messages.isEmpty());
        assertTrue(player.commands.isEmpty());
    }

    private ProxyServerSwitchService service(LobbyConfig config) {
        return new ProxyServerSwitchService(plugin(),config,false);
    }

    private LobbyConfig config(String serverId, long cooldownMillis, boolean selectorEnabled,
                               String directServer, String directPermission) {
        Map<String,Object> root = new LinkedHashMap<String,Object>();
        root.put("server-id",serverId);

        Map<String,Object> menu = new LinkedHashMap<String,Object>();
        Map<String,Object> selector = new LinkedHashMap<String,Object>();
        selector.put("enabled",Boolean.valueOf(selectorEnabled));
        selector.put("permission",LobbyPermissions.SWITCH);
        selector.put("cooldown-millis",Long.valueOf(cooldownMillis));
        selector.put("servers",Arrays.asList("lobby-01","lobby-02"));
        menu.put("lobby-selector",selector);

        Map<String,Object> games = new LinkedHashMap<String,Object>();
        Map<String,Object> survival = new LinkedHashMap<String,Object>();
        survival.put("enabled",Boolean.TRUE);
        survival.put("slot",Integer.valueOf(29));
        survival.put("queue-enabled",Boolean.FALSE);
        survival.put("direct-server",directServer);
        survival.put("permission",directPermission);
        games.put("survival",survival);
        menu.put("games",games);
        root.put("menu",menu);

        LobbyConfig config = new LobbyConfig();
        config.reload(new MapConfig(root));
        return config;
    }

    private Plugin plugin() {
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
                new Class<?>[]{Plugin.class},new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        if ("getLogger".equals(method.getName())) {
                            return LOGGER;
                        }
                        if ("getName".equals(method.getName())) {
                            return "MoBoxGame-Lobby";
                        }
                        return defaultValue(method.getReturnType());
                    }
                });
    }

    private void assertConnectPayload(byte[] payload, String expectedServer) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        try {
            assertEquals("Connect",input.readUTF());
            assertEquals(expectedServer,input.readUTF());
        } finally {
            input.close();
        }
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return Boolean.FALSE;
        }
        if (type == char.class) {
            return Character.valueOf('\0');
        }
        if (type == byte.class) {
            return Byte.valueOf((byte) 0);
        }
        if (type == short.class) {
            return Short.valueOf((short) 0);
        }
        if (type == int.class) {
            return Integer.valueOf(0);
        }
        if (type == long.class) {
            return Long.valueOf(0L);
        }
        if (type == float.class) {
            return Float.valueOf(0.0F);
        }
        if (type == double.class) {
            return Double.valueOf(0.0D);
        }
        return null;
    }

    private static final class FakePlayerHandler implements InvocationHandler {
        private final UUID uuid;
        private final boolean permission;
        private final boolean failPluginMessage;
        private final boolean commandResult;
        private final List<byte[]> messages;
        private final List<String> commands;

        private FakePlayerHandler(boolean permission, boolean failPluginMessage, boolean commandResult) {
            this.uuid = UUID.randomUUID();
            this.permission = permission;
            this.failPluginMessage = failPluginMessage;
            this.commandResult = commandResult;
            this.messages = new ArrayList<byte[]>();
            this.commands = new ArrayList<String>();
        }

        private Player player() {
            return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
                    new Class<?>[]{Player.class},this);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] args) {
            String name = method.getName();
            if ("getUniqueId".equals(name)) {
                return uuid;
            }
            if ("hasPermission".equals(name)) {
                return Boolean.valueOf(permission);
            }
            if ("getName".equals(name)) {
                return "Tester";
            }
            if ("sendPluginMessage".equals(name)) {
                if (failPluginMessage) {
                    throw new RuntimeException("plugin channel unavailable");
                }
                messages.add(((byte[]) args[2]).clone());
                return null;
            }
            if ("performCommand".equals(name)) {
                commands.add(String.valueOf(args[0]));
                return Boolean.valueOf(commandResult);
            }
            if ("isOnline".equals(name)) {
                return Boolean.TRUE;
            }
            return defaultValue(method.getReturnType());
        }
    }
}
