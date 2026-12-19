package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.plugin.Plugin;
import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Menu.API.MenuApi;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Message.LobbyMessageService;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LobbyMenuAdapterTest {
    @Test
    public void registersAllLobbyMenusAndUnregistersOnShutdown() throws Exception {
        FakeView view = view();
        FakeMenuApi api = new FakeMenuApi();
        FakeLogger logger = new FakeLogger();
        LobbyMenuAdapter adapter = new LobbyMenuAdapter(plugin(),view,api,logger);

        assertTrue(adapter.register());
        assertTrue(adapter.isAvailable());
        assertEquals(6,api.registered.size());
        assertTrue(api.registered.containsKey(LobbyMenuIds.MAIN));
        assertTrue(api.registered.containsKey(LobbyMenuIds.PROFILE));
        assertTrue(api.registered.containsKey(LobbyMenuIds.ROOMS));
        assertTrue(api.registered.containsKey(LobbyMenuIds.SPECTATE));
        assertTrue(api.registered.containsKey(LobbyMenuIds.VIP));
        assertTrue(api.registered.containsKey(LobbyMenuIds.LOBBY_SELECTOR));

        Player player = player();
        assertTrue(adapter.open(player,LobbyMenuIds.MAIN,Collections.<String,Object>emptyMap()));
        assertEquals(LobbyMenuIds.MAIN,api.lastOpened);
        assertTrue(adapter.refresh(player));
        assertEquals(1,api.refreshCalls);
        api.openIds.add(LobbyMenuIds.ROOMS);
        assertTrue(adapter.isOpen(player,LobbyMenuIds.ROOMS));

        adapter.shutdown();
        assertFalse(adapter.isAvailable());
        assertTrue(api.registered.isEmpty());
        assertEquals(6,api.unregisterCalls);
    }

    @Test
    public void registrationFailureRollsBackPreviouslyRegisteredMenus() throws Exception {
        FakeView view = view();
        FakeMenuApi api = new FakeMenuApi();
        api.failMenuId = LobbyMenuIds.VIP;
        LobbyMenuAdapter adapter = new LobbyMenuAdapter(plugin(),view,api,new FakeLogger());

        assertFalse(adapter.register());
        assertFalse(adapter.isAvailable());
        assertTrue(api.registered.isEmpty());
        assertEquals(4,api.unregisterCalls);
    }

    private FakeView view() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-menu-adapter-test");
        YamlConfigService configService = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyConfig config = new LobbyConfig();
        config.reload(configService.getConfig());
        return new FakeView(config,new LobbyMessageService(configService));
    }

    private Plugin plugin() {
        return (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(),
                new Class<?>[] { Plugin.class },new java.lang.reflect.InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                        if ("getName".equals(method.getName())) {
                            return "MoBoxGame-Lobby";
                        }
                        if ("isEnabled".equals(method.getName())) {
                            return Boolean.TRUE;
                        }
                        return defaultValue(method.getReturnType());
                    }
                });
    }

    private Player player() {
        final UUID uuid = UUID.randomUUID();
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
                new Class<?>[] { Player.class },new java.lang.reflect.InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                        if ("getUniqueId".equals(method.getName())) {
                            return uuid;
                        }
                        if ("getName".equals(method.getName())) {
                            return "Tester";
                        }
                        return defaultValue(method.getReturnType());
                    }
                });
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return Boolean.FALSE;
        if (type == int.class) return Integer.valueOf(0);
        if (type == long.class) return Long.valueOf(0L);
        return null;
    }

    private static final class FakeView implements LobbyMenuView {
        private final LobbyConfig config;
        private final MessageService messages;

        private FakeView(LobbyConfig config, MessageService messages) {
            this.config = config;
            this.messages = messages;
        }

        @Override public LobbyConfig getLobbyConfig() { return config; }
        @Override public MessageService getMessages() { return messages; }
        @Override public LobbyMenuSnapshot createSnapshot(String menuId, Player player, Map<String,Object> state) {
            return LobbyMenuSnapshot.fixed("&8测试",27,null,new ArrayList<LobbyMenuIcon>());
        }
        @Override public void handleAction(LobbyMenuSession session, LobbyMenuAction action, ClickType clickType) { }
    }

    private static final class FakeMenuApi implements MenuApi {
        private final Map<String,MenuProvider> registered = new LinkedHashMap<String,MenuProvider>();
        private final List<String> openIds = new ArrayList<String>();
        private String failMenuId;
        private String lastOpened;
        private int refreshCalls;
        private int unregisterCalls;

        @Override
        public boolean register(Plugin owner, MenuProvider provider) {
            if (provider.getMenuId().equals(failMenuId)) {
                return false;
            }
            registered.put(provider.getMenuId(),provider);
            return true;
        }

        @Override
        public boolean unregister(Plugin owner, String menuId) {
            unregisterCalls++;
            return registered.remove(menuId) != null;
        }

        @Override
        public void unregisterAll(Plugin owner) {
            registered.clear();
        }

        @Override
        public boolean isRegistered(String menuId) {
            return registered.containsKey(menuId);
        }

        @Override
        public boolean open(Player player, String menuId, Map<String,Object> context) {
            if (!registered.containsKey(menuId)) {
                return false;
            }
            lastOpened = menuId;
            openIds.add(menuId);
            return true;
        }

        @Override
        public boolean open(Player player, MenuProvider provider, Map<String,Object> context) {
            return open(player,provider.getMenuId(),context);
        }

        @Override
        public boolean open(Plugin owner, Player player, MenuProvider provider, Map<String,Object> context) {
            return open(player,provider,context);
        }

        @Override
        public boolean refresh(Player player) {
            refreshCalls++;
            return true;
        }

        @Override
        public boolean back(Player player) {
            return true;
        }

        @Override
        public boolean close(Player player) {
            return true;
        }

        @Override
        public boolean isOpen(Player player, String menuId) {
            return openIds.contains(menuId);
        }

        @Override
        public int getRegisteredMenuCount() {
            return registered.size();
        }

        @Override
        public List<String> getRegisteredMenuIds() {
            return new ArrayList<String>(registered.keySet());
        }

        @Override
        public int getActiveSessionCount() {
            return 0;
        }
    }

    private static final class FakeLogger implements LibLogger {
        @Override public void info(String message) { }
        @Override public void warn(String message) { }
        @Override public void error(String message) { }
        @Override public void error(String message, Throwable throwable) { }
        @Override public void debug(String message) { }
        @Override public boolean isDebug() { return false; }
        @Override public void setDebug(boolean debug) { }
    }
}
