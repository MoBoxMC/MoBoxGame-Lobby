package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Message.LobbyMessageService;

import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class LobbyMenuProviderTest {
    @Test
    public void rendersFixedSnapshotAndRoutesBusinessAction() throws Exception {
        Fixture fixture = fixture();
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        icons.add(new LobbyMenuIcon(11,"BOW",0,"&a猎人游戏",
                Arrays.asList("&7测试房间"),LobbyMenuAction.target(LobbyMenuAction.Type.GAME,"hunter")));
        icons.add(new LobbyMenuIcon(49,"DIAMOND",0,"&bVIP",
                Arrays.asList("&7打开 VIP"),LobbyMenuAction.of(LobbyMenuAction.Type.OPEN_VIP)));
        fixture.view.snapshot = LobbyMenuSnapshot.fixed("&8大厅",54,
                new LobbyMenuIcon(-1,"STAINED_GLASS_PANE",7," ",Arrays.asList(""),null),icons);
        LobbyMenuProvider provider = new LobbyMenuProvider(LobbyMenuIds.MAIN,fixture.view);
        FakeContext context = new FakeContext(fixture.player);
        FakeCanvas canvas = new FakeCanvas(54);

        provider.render(context,canvas);

        assertEquals("&8大厅",provider.getTitle(context));
        assertEquals("BOW",canvas.icons.get(11).getMaterial());
        assertTrue(canvas.buttons.contains(Integer.valueOf(11)));
        assertTrue(canvas.buttons.contains(Integer.valueOf(49)));
        assertEquals("STAINED_GLASS_PANE",canvas.icons.get(0).getMaterial());

        provider.onClick(context,new MenuClick(11,11,ClickType.LEFT,-1));

        assertEquals(1,fixture.view.actions.size());
        assertEquals(LobbyMenuAction.Type.GAME,fixture.view.actions.get(0).getType());
        assertEquals("hunter",fixture.view.actions.get(0).getTarget());
        assertEquals(ClickType.LEFT,fixture.view.clickTypes.get(0));
    }

    @Test
    public void paginatesEntriesAndKeepsBackAndPageControlsSeparate() throws Exception {
        Fixture fixture = fixture();
        List<LobbyMenuEntry> entries = new ArrayList<LobbyMenuEntry>();
        for (int i = 0; i < 7; i++) {
            entries.add(new LobbyMenuEntry("PAPER",0,"房间" + i,Arrays.asList("第" + i + "间"),
                    LobbyMenuAction.target(LobbyMenuAction.Type.ROOM,"room-" + i)));
        }
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        icons.add(new LobbyMenuIcon(49,"ARROW",0,"&a返回",Arrays.asList("&7返回"),
                LobbyMenuAction.of(LobbyMenuAction.Type.BACK)));
        fixture.view.snapshot = new LobbyMenuSnapshot("&8房间",54,
                new LobbyMenuIcon(-1,"STAINED_GLASS_PANE",7," ",Arrays.asList(""),null),
                icons,entries,new int[] { 0,1,2 },45,53,
                page("上一页"),page("下一页"),null);
        LobbyMenuProvider provider = new LobbyMenuProvider(LobbyMenuIds.ROOMS,fixture.view);
        FakeContext context = new FakeContext(fixture.player);
        FakeCanvas first = new FakeCanvas(54);

        provider.render(context,first);

        assertEquals("房间0",first.icons.get(0).getDisplayName());
        assertEquals("房间2",first.icons.get(2).getDisplayName());
        assertTrue(first.buttons.contains(Integer.valueOf(53)));
        assertFalse(first.buttons.contains(Integer.valueOf(45)));
        assertEquals("&a返回",first.icons.get(49).getDisplayName());

        MenuAction next = first.actions.get(Integer.valueOf(53));
        assertNotNull(next);
        next.getHandler().handle(context,new MenuClick(53,53,ClickType.LEFT,-1));
        FakeCanvas second = new FakeCanvas(54);
        provider.render(context,second);

        assertEquals(2,context.page);
        assertEquals("房间3",second.icons.get(0).getDisplayName());
        assertEquals("房间5",second.icons.get(2).getDisplayName());
        assertTrue(second.buttons.contains(Integer.valueOf(45)));
        assertTrue(second.buttons.contains(Integer.valueOf(53)));
    }

    @Test
    public void exposesMenuPermissionsAndAdaptiveLastRowLayout() throws Exception {
        Fixture fixture = fixture();
        LobbyMenuProvider spectate = new LobbyMenuProvider(LobbyMenuIds.SPECTATE,fixture.view);
        LobbyMenuProvider selector = new LobbyMenuProvider(LobbyMenuIds.LOBBY_SELECTOR,fixture.view);
        assertEquals(LobbyPermissions.SPECTATE,spectate.getPermission());
        assertEquals(fixture.config.getLobbySelectorPermission(),selector.getPermission());

        MenuService.PageLayout roomLayout = MenuService.pageLayout(54,49);
        assertEquals(45,roomLayout.contentSlots.length);
        assertEquals(45,roomLayout.previousSlot);
        assertEquals(49,roomLayout.backSlot);
        assertEquals(53,roomLayout.nextSlot);

        MenuService.PageLayout selectorLayout = MenuService.pageLayout(27,22);
        assertEquals(18,selectorLayout.contentSlots.length);
        assertEquals(18,selectorLayout.previousSlot);
        assertEquals(22,selectorLayout.backSlot);
        assertEquals(26,selectorLayout.nextSlot);
    }

    private LobbyMenuIcon page(String name) {
        return new LobbyMenuIcon(-1,"ARROW",0,name,Arrays.asList("&7翻页"),null);
    }

    private Fixture fixture() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-menu-provider-test");
        YamlConfigService configService = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyConfig config = new LobbyConfig();
        config.reload(configService.getConfig());
        LobbyMessageService messages = new LobbyMessageService(configService);
        FakePlayer player = new FakePlayer();
        return new Fixture(config,messages,player,new FakeView(config,messages));
    }

    private static final class Fixture {
        private final LobbyConfig config;
        private final MessageService messages;
        private final Player player;
        private final FakeView view;

        private Fixture(LobbyConfig config, MessageService messages, FakePlayer player, FakeView view) {
            this.config = config;
            this.messages = messages;
            this.player = player.player();
            this.view = view;
        }
    }

    private static final class FakeView implements LobbyMenuView {
        private final LobbyConfig config;
        private final MessageService messages;
        private LobbyMenuSnapshot snapshot;
        private final List<LobbyMenuAction> actions = new ArrayList<LobbyMenuAction>();
        private final List<ClickType> clickTypes = new ArrayList<ClickType>();

        private FakeView(LobbyConfig config, MessageService messages) {
            this.config = config;
            this.messages = messages;
        }

        @Override public LobbyConfig getLobbyConfig() { return config; }
        @Override public MessageService getMessages() { return messages; }
        @Override public LobbyMenuSnapshot createSnapshot(String menuId, Player player, Map<String,Object> state) {
            return snapshot;
        }
        @Override public void handleAction(LobbyMenuSession session, LobbyMenuAction action, ClickType clickType) {
            actions.add(action);
            clickTypes.add(clickType);
        }
    }

    private static final class FakeContext implements MenuContext {
        private final Player player;
        private final Map<String,Object> state = new LinkedHashMap<String,Object>();
        private int page = 1;
        private int totalPages = 1;

        private FakeContext(Player player) { this.player = player; }
        @Override public Player getPlayer() { return player; }
        @Override public MenuProvider getProvider() { return null; }
        @Override public Map<String,Object> getState() { return state; }
        @Override public <T> T getArgument(String key, Class<T> type, T defaultValue) {
            Object value = state.get(key);
            return type.isInstance(value) ? type.cast(value) : defaultValue;
        }
        @Override public String getString(String key, String defaultValue) {
            Object value = state.get(key);
            return value == null ? defaultValue : String.valueOf(value);
        }
        @Override public int getPage() { return page; }
        @Override public int getTotalPages() { return totalPages; }
        @Override public void setPage(int page) { this.page = Math.max(1,page); }
        @Override public void setPage(int page, int totalPages) {
            this.page = Math.max(1,page);
            this.totalPages = Math.max(1,totalPages);
        }
        @Override public boolean hasParent() { return false; }
        @Override public String getParentMenuId() { return null; }
        @Override public String format(String text) { return text; }
        @Override public List<String> format(List<String> lines) { return lines; }
        @Override public boolean refresh() { return true; }
        @Override public boolean back() { return true; }
        @Override public void close() { }
        @Override public boolean isCurrent() { return true; }
    }

    private static final class FakeCanvas implements MenuCanvas {
        private final int size;
        private final Map<Integer,IconSpec> icons = new LinkedHashMap<Integer,IconSpec>();
        private final Map<Integer,MenuAction> actions = new LinkedHashMap<Integer,MenuAction>();
        private final java.util.Set<Integer> buttons = new java.util.LinkedHashSet<Integer>();

        private FakeCanvas(int size) { this.size = size; }
        @Override public int getSize() { return size; }
        @Override public void set(int slot, ItemStack item) { throw new UnsupportedOperationException(); }
        @Override public void set(int slot, IconSpec icon) {
            icons.put(Integer.valueOf(slot),icon);
            buttons.remove(Integer.valueOf(slot));
        }
        @Override public void button(int slot, ItemStack item, MenuAction action) { throw new UnsupportedOperationException(); }
        @Override public void button(int slot, IconSpec icon, MenuAction action) {
            icons.put(Integer.valueOf(slot),icon);
            actions.put(Integer.valueOf(slot),action);
            buttons.add(Integer.valueOf(slot));
        }
        @Override public void fill(ItemStack item) { throw new UnsupportedOperationException(); }
        @Override public void fill(IconSpec icon) {
            for (int slot = 0; slot < size; slot++) { set(slot,icon); }
        }
        @Override public void border(ItemStack item) { throw new UnsupportedOperationException(); }
        @Override public void border(IconSpec icon) { throw new UnsupportedOperationException(); }
        @Override public void clear(int slot) {
            icons.remove(Integer.valueOf(slot));
            actions.remove(Integer.valueOf(slot));
            buttons.remove(Integer.valueOf(slot));
        }
    }

    private static final class FakePlayer {
        private final UUID uuid = UUID.randomUUID();
        private final String name = "Tester";

        private Player player() {
            return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
                    new Class<?>[] { Player.class },new java.lang.reflect.InvocationHandler() {
                        @Override
                        public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                            if ("getUniqueId".equals(method.getName())) { return uuid; }
                            if ("getName".equals(method.getName())) { return name; }
                            if ("isOnline".equals(method.getName())) { return Boolean.TRUE; }
                            if ("hasPermission".equals(method.getName())) { return Boolean.TRUE; }
                            return defaultValue(method.getReturnType());
                        }
                    });
        }

        private static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive()) return null;
            if (type == boolean.class) return Boolean.FALSE;
            if (type == int.class) return Integer.valueOf(0);
            if (type == long.class) return Long.valueOf(0L);
            if (type == double.class) return Double.valueOf(0.0D);
            if (type == float.class) return Float.valueOf(0.0F);
            if (type == short.class) return Short.valueOf((short) 0);
            if (type == byte.class) return Byte.valueOf((byte) 0);
            if (type == char.class) return Character.valueOf(' ');
            return null;
        }
    }
}
