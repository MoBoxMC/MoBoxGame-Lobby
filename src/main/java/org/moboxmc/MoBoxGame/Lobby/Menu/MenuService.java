package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomSummary;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyMenuItem;
import org.moboxmc.MoBoxGame.Lobby.Config.VipTierDefinition;
import org.moboxmc.MoBoxGame.Lobby.Network.NetworkService;
import org.moboxmc.MoBoxGame.Lobby.Network.ProxyServerSwitchService;
import org.moboxmc.MoBoxGame.Lobby.Queue.PendingQueueRequest;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueEntry;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomCache;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipShopService;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipShopSnapshot;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipShopText;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大厅菜单门面与业务快照服务。
 *
 * 本类不直接引用 MoBoxGame-Menu 类型，通过反射加载 LobbyMenuAdapter，确保
 * Menu 插件缺失或 API 不兼容时大厅其余功能仍可启用。所有 Inventory、事件保护、
 * 会话、分页、返回栈和材质适配均委托 Menu 插件。
 */
public final class MenuService implements LobbyMenuView {
    private static final String MENU_API_CLASS = "org.moboxmc.MoBoxGame.Menu.API.MenuApi";
    private static final String MENU_ADAPTER_CLASS =
            "org.moboxmc.MoBoxGame.Lobby.Menu.LobbyMenuAdapter";
    private static final String MENU_PROVIDER_CLASS =
            "org.moboxmc.MoBoxGame.Menu.API.MenuProvider";
    private static final String[] MENU_REQUIRED_CLASSES = new String[] {
            MENU_PROVIDER_CLASS,
            "org.moboxmc.MoBoxGame.Menu.API.MenuContext",
            "org.moboxmc.MoBoxGame.Menu.API.MenuCanvas",
            "org.moboxmc.MoBoxGame.Menu.API.IconSpec",
            "org.moboxmc.MoBoxGame.Menu.API.MenuAction",
            "org.moboxmc.MoBoxGame.Menu.API.MenuActionHandler",
            "org.moboxmc.MoBoxGame.Menu.API.MenuClick",
            "org.moboxmc.MoBoxGame.Menu.API.Pagination"
    };

    private final Plugin plugin;
    private final LibApi lib;
    private final MessageService messages;
    private final NetworkService network;
    private final RoomCache roomCache;
    private final RoomService roomService;
    private final QueueService queueService;
    private final LobbySessionService sessionService;
    private final VipShopService vipShopService;
    private final ProxyServerSwitchService serverSwitchService;
    private volatile LobbyConfig config;
    private volatile long lastOpenMenuRefreshAt;
    private volatile LobbyMenuHandle menuHandle;
    private volatile boolean warnedUnavailable;

    public MenuService(LibApi lib, MessageService messages, NetworkService network, RoomCache roomCache,
                       RoomService roomService, QueueService queueService,
                       LobbySessionService sessionService, VipShopService vipShopService,
                       Plugin plugin, LobbyConfig config) {
        this.plugin = plugin;
        this.lib = lib;
        this.messages = messages;
        this.network = network;
        this.roomCache = roomCache;
        this.roomService = roomService;
        this.queueService = queueService;
        this.sessionService = sessionService;
        this.vipShopService = vipShopService;
        this.serverSwitchService = new ProxyServerSwitchService(plugin,config);
        this.config = config;
        this.lastOpenMenuRefreshAt = 0L;
    }

    public synchronized void initialize() {
        if (menuHandle != null && menuHandle.isAvailable()) {
            return;
        }
        LobbyMenuHandle loaded = loadHandle();
        if (loaded == null || !loaded.register()) {
            if (loaded != null) {
                loaded.shutdown();
            }
            menuHandle = null;
            return;
        }
        menuHandle = loaded;
    }

    public synchronized void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        serverSwitchService.reload(newConfig);
        LobbyMenuHandle current = menuHandle;
        if (current != null) {
            current.reload();
            if (current.isAvailable()) {
                return;
            }
            current.shutdown();
            menuHandle = null;
        }
        initialize();
    }

    public synchronized void shutdown() {
        LobbyMenuHandle current = menuHandle;
        menuHandle = null;
        if (current != null) {
            current.shutdown();
        }
    }

    public boolean isMenuAvailable() {
        LobbyMenuHandle current = menuHandle;
        return current != null && current.isAvailable();
    }

    public boolean openMain(Player player) {
        return openMenu(player,LobbyMenuIds.MAIN,Collections.<String,Object>emptyMap());
    }

    public boolean openProfile(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        LobbyMenuItem item = config.getInventoryItem("player-info");
        if (item == null || !item.isEnabled()) {
            return false;
        }
        return openMenu(player,LobbyMenuIds.PROFILE,Collections.<String,Object>emptyMap());
    }

    public boolean openVipShop(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        LobbyConfig snapshot = config;
        if (!snapshot.isVipShopEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.disabled"));
            return false;
        }
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return false;
        }
        return openMenu(player,LobbyMenuIds.VIP,Collections.<String,Object>emptyMap());
    }

    public boolean openLobbySelector(Player player) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        LobbyConfig snapshot = config;
        if (!snapshot.isLobbySelectorEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.lobby-selector-disabled"));
            return false;
        }
        if (!player.hasPermission(snapshot.getLobbySelectorPermission())) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-no-permission"));
            return false;
        }
        if (snapshot.getLobbySelectorServers().isEmpty()) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.lobby-selector-empty"));
            return false;
        }
        return openMenu(player,LobbyMenuIds.LOBBY_SELECTOR,Collections.<String,Object>emptyMap());
    }

    public boolean openRooms(Player player, String gameId) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        GameDefinition game = config.getGame(gameId);
        if (game == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return false;
        }
        roomService.request(player,gameId);
        return openMenu(player,LobbyMenuIds.ROOMS,gameContext(gameId));
    }

    public boolean openSpectate(Player player, String gameId) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        if (!player.hasPermission(LobbyPermissions.SPECTATE)) {
            player.sendMessage(LobbyText.prefixed(messages,"spectate.no-permission"));
            return false;
        }
        if (gameId != null) {
            GameDefinition game = config.getGame(gameId);
            if (game == null) {
                player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
                return false;
            }
            if (!game.isSpectateEnabled()) {
                player.sendMessage(LobbyText.prefixed(messages,"spectate.no-spectate-room"));
                return false;
            }
            roomService.request(player,gameId);
        } else {
            roomService.requestAll(player);
        }
        return openMenu(player,LobbyMenuIds.SPECTATE,
                gameId == null ? Collections.<String,Object>emptyMap() : gameContext(gameId));
    }

    public void refreshOpenMenus() {
        if (!config.isRoomRefreshOpenMenus()) {
            return;
        }
        LobbyMenuHandle current = menuHandle;
        if (current == null || !current.isAvailable()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastOpenMenuRefreshAt < 750L) {
            return;
        }
        lastOpenMenuRefreshAt = now;
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        for (Player player : online) {
            if (current.isOpen(player,LobbyMenuIds.ROOMS)
                    || current.isOpen(player,LobbyMenuIds.SPECTATE)) {
                current.refresh(player);
            }
        }
    }

    private boolean openMenu(Player player, String menuId, Map<String,Object> context) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        LobbyMenuHandle current = menuHandle;
        if (current == null || !current.isAvailable()) {
            warnUnavailable();
            player.sendMessage(LobbyText.prefixed(messages,"menu.unavailable"));
            return false;
        }
        boolean opened = current.open(player,menuId,context);
        if (!opened) {
            lib.getPlatform().getLogger().warn("大厅菜单打开失败：player=" + player.getName()
                    + "，menu=" + menuId);
        }
        return opened;
    }

    private LobbyMenuHandle loadHandle() {
        try {
            Plugin menuPlugin = Bukkit.getPluginManager().getPlugin("MoBoxGame-Menu");
            if (menuPlugin == null || !menuPlugin.isEnabled()) {
                warn("MoBoxGame-Menu 未安装或未启用，大厅箱子菜单已禁用；快捷栏、命令、NPC 与队列仍可使用");
                return null;
            }
            ClassLoader menuLoader = menuPlugin.getClass().getClassLoader();
            Class<?> apiClass = Class.forName(MENU_API_CLASS,true,menuLoader);
            validateApi(apiClass,menuLoader);
            Object menuApi = Bukkit.getServicesManager().load(apiClass);
            if (menuApi == null) {
                warn("MoBoxGame-Menu 未注册 MenuApi，大厅箱子菜单已禁用");
                return null;
            }
            Class<?> adapterClass = Class.forName(MENU_ADAPTER_CLASS,true,
                    MenuService.class.getClassLoader());
            Constructor<?> constructor = adapterClass.getConstructor(Plugin.class,
                    LobbyMenuView.class,apiClass,org.moboxmc.MoBoxGame.Lib.Platform.LibLogger.class);
            Object adapter = constructor.newInstance(plugin,this,menuApi,
                    lib.getPlatform().getLogger());
            if (!(adapter instanceof LobbyMenuHandle)) {
                warn("MoBoxGame-Menu 适配器类型不兼容，大厅箱子菜单已禁用");
                return null;
            }
            return (LobbyMenuHandle) adapter;
        } catch (ClassNotFoundException e) {
            warn("未找到 MoBoxGame-Menu API，大厅箱子菜单已禁用；快捷栏、命令、NPC 与队列仍可使用");
            return null;
        } catch (LinkageError e) {
            error("MoBoxGame-Menu API 链接不兼容，大厅箱子菜单已禁用",e);
            return null;
        } catch (ReflectiveOperationException e) {
            error("MoBoxGame-Menu API 不兼容，大厅箱子菜单已禁用",e);
            return null;
        } catch (RuntimeException e) {
            error("MoBoxGame-Menu 适配初始化失败，大厅箱子菜单已禁用",e);
            return null;
        }
    }

    private void validateApi(Class<?> apiClass, ClassLoader loader) throws ReflectiveOperationException {
        for (int i = 0; i < MENU_REQUIRED_CLASSES.length; i++) {
            Class.forName(MENU_REQUIRED_CLASSES[i],false,loader);
        }
        Class<?> providerClass = Class.forName(MENU_PROVIDER_CLASS,false,loader);
        apiClass.getMethod("register",Plugin.class,providerClass);
        apiClass.getMethod("unregister",Plugin.class,String.class);
        apiClass.getMethod("open",Player.class,String.class,Map.class);
        apiClass.getMethod("refresh",Player.class);
        apiClass.getMethod("isOpen",Player.class,String.class);
        apiClass.getMethod("isRegistered",String.class);
        Class<?> contextClass = Class.forName("org.moboxmc.MoBoxGame.Menu.API.MenuContext",false,loader);
        contextClass.getMethod("refresh");
        contextClass.getMethod("back");
        contextClass.getMethod("close");
        Method isCurrent = contextClass.getMethod("isCurrent");
        if (isCurrent.getReturnType() != boolean.class) {
            throw new NoSuchMethodException("MenuContext.isCurrent 返回值不兼容");
        }
    }

    private void warnUnavailable() {
        if (warnedUnavailable) {
            return;
        }
        warnedUnavailable = true;
        warn("玩家请求打开大厅菜单，但 MoBoxGame-Menu 不可用；已提示玩家并保持大厅其他功能运行");
    }

    @Override
    public LobbyConfig getLobbyConfig() {
        return config;
    }

    @Override
    public MessageService getMessages() {
        return messages;
    }

    @Override
    public LobbyMenuSnapshot createSnapshot(String menuId, Player player, Map<String,Object> state) {
        LobbyConfig snapshot = config;
        if (LobbyMenuIds.MAIN.equals(menuId)) {
            return mainSnapshot(player,snapshot);
        }
        if (LobbyMenuIds.PROFILE.equals(menuId)) {
            return profileSnapshot(player,snapshot);
        }
        if (LobbyMenuIds.VIP.equals(menuId)) {
            return vipSnapshot(player,snapshot);
        }
        if (LobbyMenuIds.LOBBY_SELECTOR.equals(menuId)) {
            return lobbySelectorSnapshot(snapshot);
        }
        String gameId = state == null ? null : stringValue(state.get("game_id"));
        if (LobbyMenuIds.ROOMS.equals(menuId)) {
            return roomsSnapshot(player,gameId,snapshot);
        }
        return spectateSnapshot(player,gameId,snapshot);
    }

    private LobbyMenuSnapshot mainSnapshot(Player player, LobbyConfig snapshot) {
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        Map<String,Object> itemPlaceholders = sessionService.itemPlaceholders(player);
        putInventoryItem(icons,player,"game-menu",itemPlaceholders,snapshot,
                LobbyMenuAction.of(LobbyMenuAction.Type.REFRESH));
        putInventoryItem(icons,player,"player-info",itemPlaceholders,snapshot,
                LobbyMenuAction.of(LobbyMenuAction.Type.OPEN_PROFILE));
        putInventoryItem(icons,player,"leave-queue",itemPlaceholders,snapshot,
                LobbyMenuAction.of(LobbyMenuAction.Type.LEAVE_QUEUE));

        List<GameDefinition> games = snapshot.getGames();
        for (int i = 0; i < games.size(); i++) {
            GameDefinition game = games.get(i);
            LobbyMenuItem item = game.getMenuItem();
            if (item.getSlot() < 0 || item.getSlot() >= snapshot.getMainMenuSize()) {
                lib.getPlatform().getLogger().warn("游戏菜单槽位越界：" + game.getGameId()
                        + " = " + item.getSlot());
                continue;
            }
            icons.add(icon(item,item.getDisplayName(),item.getLore(),
                    LobbyMenuAction.target(LobbyMenuAction.Type.GAME,game.getGameId()),
                    gamePlaceholders(game,player)));
        }
        putMainItem(icons,snapshot.getVipEntryItem(),itemPlaceholders,
                LobbyMenuAction.of(LobbyMenuAction.Type.OPEN_VIP));
        putMainItem(icons,snapshot.getMainSpectatorItem(),itemPlaceholders,
                LobbyMenuAction.target(LobbyMenuAction.Type.OPEN_SPECTATE,""));
        putMainItem(icons,snapshot.getMainLobbySelectorItem(),itemPlaceholders,
                LobbyMenuAction.of(LobbyMenuAction.Type.OPEN_LOBBY_SELECTOR));
        return LobbyMenuSnapshot.fixed(LobbyText.plain(messages,"menu.title-main"),
                snapshot.getMainMenuSize(),filler(snapshot),icons);
    }

    private LobbyMenuSnapshot profileSnapshot(Player player, LobbyConfig snapshot) {
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        LobbyMenuItem item = snapshot.getInventoryItem("player-info");
        if (item != null && item.isEnabled()) {
            Map<String,Object> placeholders = sessionService.itemPlaceholders(player);
            LobbyMenuItem centered = new LobbyMenuItem(item.getId(),true,snapshot.getProfileCenterSlot(),
                    item.getMaterial(),item.getData(),item.getDisplayName(),item.getLore());
            icons.add(icon(centered,centered.getDisplayName(),centered.getLore(),
                    LobbyMenuAction.of(LobbyMenuAction.Type.REFRESH),placeholders));
        }
        icons.add(backIcon(snapshot.getProfileBackSlot()));
        return LobbyMenuSnapshot.fixed(LobbyText.plain(messages,"menu.title-profile"),
                snapshot.getProfileMenuSize(),filler(snapshot),icons);
    }

    private LobbyMenuSnapshot vipSnapshot(Player player, LobbyConfig snapshot) {
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        VipShopSnapshot shop = vipShopService.buildSnapshot(player);
        Map<String,Object> base = new LinkedHashMap<String,Object>(
                VipShopText.accountPlaceholders(messages,shop,snapshot));
        base.put("player",player.getName());
        base.put("days",String.valueOf(snapshot.getVipShopDurationDays()));
        LobbyMenuItem infoItem = snapshot.getVipShopInfoItem();
        if (infoItem != null && infoItem.isEnabled() && snapshot.getVipShopInfoSlot() >= 0
                && snapshot.getVipShopInfoSlot() < snapshot.getVipShopSize()) {
            List<String> infoLore = infoItem.getLore();
            if (infoLore.isEmpty()) {
                infoLore = messages.getList("vip.shop.info-lore");
            }
            LobbyMenuItem rendered = new LobbyMenuItem(infoItem.getId(),true,
                    snapshot.getVipShopInfoSlot(),infoItem.getMaterial(),infoItem.getData(),
                    infoItem.getDisplayName(),infoLore);
            icons.add(icon(rendered,rendered.getDisplayName(),rendered.getLore(),
                    LobbyMenuAction.of(LobbyMenuAction.Type.REFRESH),base));
        }
        List<VipTierDefinition> tiers = snapshot.getVipTiers();
        for (int i = 0; i < tiers.size(); i++) {
            VipTierDefinition tier = tiers.get(i);
            LobbyMenuItem item = tier.getItem();
            if (item != null && item.isEnabled() && item.getSlot() >= 0
                    && item.getSlot() < snapshot.getVipShopSize()) {
                String priceText = vipShopService.formatPrice(tier.getPricePoints());
                Map<String,Object> placeholders = new LinkedHashMap<String,Object>(base);
                placeholders.put("tier",item.getDisplayName());
                placeholders.put("level",String.valueOf(tier.getLevel()));
                placeholders.put("price",priceText);
                List<String> lore = VipShopText.purchaseLore(messages,snapshot,tier,priceText);
                LobbyMenuItem rendered = new LobbyMenuItem(item.getId(),true,item.getSlot(),
                        item.getMaterial(),item.getData(),item.getDisplayName(),lore);
                icons.add(icon(rendered,rendered.getDisplayName(),rendered.getLore(),
                        LobbyMenuAction.level(LobbyMenuAction.Type.VIP_PURCHASE,tier.getLevel()),
                        placeholders));
            }
            LobbyMenuItem switchItem = tier.getSwitchItem();
            if (switchItem != null && switchItem.isEnabled() && switchItem.getSlot() >= 0
                    && switchItem.getSlot() < snapshot.getVipShopSize()) {
                Map<String,Object> switchPlaceholders = new LinkedHashMap<String,Object>(base);
                switchPlaceholders.putAll(VipShopText.switchPlaceholders(messages,shop,snapshot,tier));
                List<String> switchLore = VipShopText.switchLore(messages,tier);
                LobbyMenuItem rendered = new LobbyMenuItem(switchItem.getId(),true,switchItem.getSlot(),
                        switchItem.getMaterial(),switchItem.getData(),switchItem.getDisplayName(),switchLore);
                icons.add(icon(rendered,rendered.getDisplayName(),rendered.getLore(),
                        LobbyMenuAction.level(LobbyMenuAction.Type.VIP_SWITCH,tier.getLevel()),
                        switchPlaceholders));
            }
        }
        icons.add(backIcon(snapshot.getVipShopBackSlot()));
        return LobbyMenuSnapshot.fixed(LobbyText.plain(messages,"vip.shop.title"),
                snapshot.getVipShopSize(),filler(snapshot),icons);
    }

    private LobbyMenuSnapshot lobbySelectorSnapshot(LobbyConfig snapshot) {
        LobbyMenuIcon selectorItem = iconOrNull(snapshot.getMainLobbySelectorItem(),
                new LinkedHashMap<String,Object>());
        String material = selectorItem == null ? "NETHER_STAR" : selectorItem.getMaterial();
        int data = selectorItem == null ? 0 : selectorItem.getData();
        List<LobbyMenuEntry> entries = new ArrayList<LobbyMenuEntry>();
        List<String> servers = snapshot.getLobbySelectorServers();
        for (int i = 0; i < servers.size(); i++) {
            String server = servers.get(i);
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("server",server);
            entries.add(new LobbyMenuEntry(material,data,
                    LobbyText.plain(messages,"menu.lobby-server-name",placeholders),
                    messages.getList("menu.lobby-server-lore"),
                    LobbyMenuAction.target(LobbyMenuAction.Type.LOBBY_SERVER,server)));
        }
        int size = snapshot.getLobbySelectorSize();
        PageLayout layout = pageLayout(size,snapshot.getLobbySelectorBackSlot());
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        icons.add(backIcon(layout.backSlot));
        return new LobbyMenuSnapshot(LobbyText.plain(messages,"menu.title-lobby-selector"),
                size,filler(snapshot),icons,entries,layout.contentSlots,
                layout.previousSlot,layout.nextSlot,pageIcon("ARROW","menu.page-previous"),
                pageIcon("ARROW","menu.page-next"),null);
    }

    private LobbyMenuSnapshot roomsSnapshot(Player player, String gameId, LobbyConfig snapshot) {
        GameDefinition game = snapshot.getGame(gameId);
        List<RoomSummary> rooms = game == null ? new ArrayList<RoomSummary>()
                : roomService.sortedRooms(gameId);
        List<LobbyMenuEntry> entries = new ArrayList<LobbyMenuEntry>();
        LobbyMenuItem roomItem = snapshot.getRoomItem();
        for (int i = 0; i < rooms.size(); i++) {
            RoomSummary room = rooms.get(i);
            Map<String,Object> placeholders = roomService.roomPlaceholders(room,game);
            entries.add(new LobbyMenuEntry(roomItem.getMaterial(),roomItem.getData(),
                    LobbyText.plain(messages,"menu.room-name",placeholders),
                    messages.getList("menu.room-lore"),
                    LobbyMenuAction.target(LobbyMenuAction.Type.ROOM,room.getRoomId())));
        }
        int size = snapshot.getRoomMenuSize();
        PageLayout layout = pageLayout(size,snapshot.getBackSlot());
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        icons.add(backIcon(layout.backSlot));
        Map<String,Object> titlePlaceholders = new LinkedHashMap<String,Object>();
        titlePlaceholders.put("game",game == null ? gameId : game.getMenuItem().getDisplayName());
        return new LobbyMenuSnapshot(LobbyText.plain(messages,"menu.title-rooms",titlePlaceholders),
                size,filler(snapshot),icons,entries,layout.contentSlots,
                layout.previousSlot,layout.nextSlot,pageIcon("ARROW","menu.page-previous"),
                pageIcon("ARROW","menu.page-next"),emptyRoomIcon(snapshot,size,snapshot.getBackSlot()));
    }

    private LobbyMenuSnapshot spectateSnapshot(Player player, String gameId, LobbyConfig snapshot) {
        GameDefinition game = gameId == null ? null : snapshot.getGame(gameId);
        List<RoomSummary> rooms = roomService.sortedSpectateRooms(gameId);
        List<LobbyMenuEntry> entries = new ArrayList<LobbyMenuEntry>();
        LobbyMenuItem roomItem = snapshot.getRoomItem();
        for (int i = 0; i < rooms.size(); i++) {
            RoomSummary room = rooms.get(i);
            GameDefinition roomGame = snapshot.getGame(room.getGameId());
            Map<String,Object> placeholders = roomService.roomPlaceholders(room,
                    roomGame == null ? game : roomGame);
            entries.add(new LobbyMenuEntry(roomItem.getMaterial(),roomItem.getData(),
                    LobbyText.plain(messages,"menu.room-name",placeholders),
                    messages.getList("menu.room-lore"),
                    LobbyMenuAction.target(LobbyMenuAction.Type.ROOM,room.getRoomId())));
        }
        int size = snapshot.getSpectatorMenuSize();
        PageLayout layout = pageLayout(size,snapshot.getBackSlot());
        List<LobbyMenuIcon> icons = new ArrayList<LobbyMenuIcon>();
        icons.add(backIcon(layout.backSlot));
        Map<String,Object> titlePlaceholders = new LinkedHashMap<String,Object>();
        titlePlaceholders.put("game",game == null ? "" : game.getMenuItem().getDisplayName());
        String titleKey = gameId == null ? "menu.title-spectate-all" : "menu.title-spectate";
        return new LobbyMenuSnapshot(LobbyText.plain(messages,titleKey,titlePlaceholders),
                size,filler(snapshot),icons,entries,layout.contentSlots,
                layout.previousSlot,layout.nextSlot,pageIcon("ARROW","menu.page-previous"),
                pageIcon("ARROW","menu.page-next"),emptyRoomIcon(snapshot,size,snapshot.getBackSlot()));
    }

    private LobbyMenuIcon emptyRoomIcon(LobbyConfig snapshot, int size, int configuredBack) {
        PageLayout layout = pageLayout(size,configuredBack);
        int slot = layout.contentSlots.length == 0 ? 0 : layout.contentSlots[0];
        LobbyMenuItem roomItem = snapshot.getRoomItem();
        return new LobbyMenuIcon(slot,roomItem.getMaterial(),roomItem.getData(),
                LobbyText.plain(messages,"menu.no-rooms-name"),
                messages.getList("menu.no-rooms-lore"),null);
    }

    private LobbyMenuIcon filler(LobbyConfig snapshot) {
        LobbyMenuItem filler = snapshot.getFillerItem();
        if (filler == null || !filler.isEnabled()) {
            return null;
        }
        return new LobbyMenuIcon(-1,filler.getMaterial(),filler.getData(),
                filler.getDisplayName(),filler.getLore(),null);
    }

    private void putInventoryItem(List<LobbyMenuIcon> icons, Player player, String itemId,
                                  Map<String,Object> placeholders, LobbyConfig snapshot,
                                  LobbyMenuAction action) {
        LobbyMenuItem item = snapshot.getInventoryItem(itemId);
        if (item == null || !item.isEnabled()) {
            return;
        }
        if (item.getSlot() < 0 || item.getSlot() >= snapshot.getMainMenuSize()) {
            return;
        }
        Map<String,Object> itemPlaceholders = new LinkedHashMap<String,Object>(placeholders);
        if ("leave-queue".equals(itemId)) {
            QueueEntry entry = queueService.getEntry(player.getUniqueId());
            PendingQueueRequest pending = queueService.getPending(player.getUniqueId());
            if (entry == null && pending == null) {
                itemPlaceholders.put("game","-");
                itemPlaceholders.put("queue_status","-");
                itemPlaceholders.put("queue_position","--");
            } else if (entry == null) {
                itemPlaceholders.put("game",pending.getGameId());
                itemPlaceholders.put("queue_status",queueService.displayStatus("PENDING"));
                itemPlaceholders.put("queue_position","--");
            }
        }
        icons.add(icon(item,item.getDisplayName(),item.getLore(),action,itemPlaceholders));
    }

    private void putMainItem(List<LobbyMenuIcon> icons, LobbyMenuItem item,
                             Map<String,Object> placeholders, LobbyMenuAction action) {
        if (item == null || !item.isEnabled()) {
            return;
        }
        icons.add(icon(item,item.getDisplayName(),item.getLore(),action,placeholders));
    }

    private LobbyMenuIcon iconOrNull(LobbyMenuItem item, Map<String,Object> placeholders) {
        if (item == null) {
            return null;
        }
        return icon(item,item.getDisplayName(),item.getLore(),null,placeholders);
    }

    private LobbyMenuIcon icon(LobbyMenuItem item, String displayName, List<String> lore,
                               LobbyMenuAction action, Map<String,Object> placeholders) {
        return new LobbyMenuIcon(item.getSlot(),item.getMaterial(),item.getData(),
                format(displayName,placeholders),formatList(lore,placeholders),action);
    }

    private LobbyMenuIcon backIcon(int slot) {
        return new LobbyMenuIcon(slot,"ARROW",0,
                LobbyText.plain(messages,"menu.back-name"),
                messages.getList("menu.back-lore"),
                LobbyMenuAction.of(LobbyMenuAction.Type.BACK));
    }

    private LobbyMenuIcon pageIcon(String material, String nameKey) {
        return new LobbyMenuIcon(-1,material,0,LobbyText.plain(messages,nameKey),
                messages.getList("menu.page-lore"),null);
    }

    static PageLayout pageLayout(int size, int configuredBackSlot) {
        int safeSize = size < 9 ? 9 : size;
        if (safeSize == 9) {
            return new PageLayout(new int[] { 0,1,2,3,4,5 },6,8,7);
        }
        int bottomRowStart = safeSize - 9;
        int previousSlot = bottomRowStart;
        int nextSlot = safeSize - 1;
        int backSlot = bottomRowStart + 4;
        if (configuredBackSlot >= bottomRowStart && configuredBackSlot < safeSize
                && configuredBackSlot != previousSlot && configuredBackSlot != nextSlot) {
            backSlot = configuredBackSlot;
        }
        int[] contentSlots = new int[bottomRowStart];
        for (int i = 0; i < bottomRowStart; i++) {
            contentSlots[i] = i;
        }
        return new PageLayout(contentSlots,previousSlot,nextSlot,backSlot);
    }

    private Map<String,Object> gamePlaceholders(GameDefinition game, Player player) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("game_id",game.getGameId());
        placeholders.put("game_name",game.getMenuItem().getDisplayName());
        placeholders.put("joinable_rooms",String.valueOf(roomCache.countJoinable(game.getGameId())));
        placeholders.put("total_rooms",String.valueOf(roomCache.countRooms(game.getGameId())));
        placeholders.put("queue_count",String.valueOf(queueService.getQueueCount(game.getGameId())));
        QueueEntry entry = queueService.getEntry(player.getUniqueId());
        PendingQueueRequest pending = queueService.getPending(player.getUniqueId());
        placeholders.put("queue_position",entry == null || entry.getPosition() <= 0
                ? "--" : String.valueOf(entry.getPosition()));
        placeholders.put("queue_status",entry != null
                ? queueService.displayStatus(entry.getStatus())
                : pending != null ? queueService.displayStatus("PENDING") : "-");
        placeholders.put("server",game.hasDirectServer() ? game.getDirectServer() : "-");
        placeholders.put("server_status",LobbyText.plain(messages,game.hasDirectServer()
                ? "menu.direct-server-online" : "menu.direct-server-preparing"));
        return placeholders;
    }

    private String format(String text, Map<String,Object> placeholders) {
        String result = text == null ? "" : text;
        if (placeholders == null) {
            return result;
        }
        for (Map.Entry<String,Object> entry : placeholders.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}",
                    entry.getValue() == null ? "" : String.valueOf(entry.getValue()));
        }
        return result;
    }

    private List<String> formatList(List<String> lines, Map<String,Object> placeholders) {
        List<String> result = new ArrayList<String>();
        if (lines == null) {
            return result;
        }
        for (int i = 0; i < lines.size(); i++) {
            result.add(format(lines.get(i),placeholders));
        }
        return result;
    }

    @Override
    public void handleAction(LobbyMenuSession session, LobbyMenuAction action, ClickType clickType) {
        if (session == null || action == null) {
            return;
        }
        Player player = session.getPlayer();
        if (player == null || !player.isOnline()) {
            return;
        }
        switch (action.getType()) {
            case BACK:
                session.back();
                return;
            case REFRESH:
                session.refresh();
                return;
            case OPEN_PROFILE:
                if (isRightClick(clickType)) {
                    openProfile(player);
                }
                return;
            case OPEN_VIP:
                openVipShop(player);
                return;
            case OPEN_LOBBY_SELECTOR:
                openLobbySelector(player);
                return;
            case OPEN_SPECTATE:
                openSpectate(player,action.getTarget().isEmpty() ? null : action.getTarget());
                return;
            case GAME:
                handleGameClick(player,action.getTarget(),clickType,session);
                return;
            case ROOM:
                handleRoomClick(player,action.getTarget(),clickType,session);
                return;
            case LOBBY_SERVER:
                handleLobbyServerClick(player,action.getTarget(),session);
                return;
            case VIP_PURCHASE:
                handleVipPurchase(player,action.getLevel(),session);
                return;
            case VIP_SWITCH:
                handleVipSwitch(player,action.getLevel(),session);
                return;
            case LEAVE_QUEUE:
                if (queueService.leave(player,true)) {
                    sessionService.giveLobbyItems(player);
                    refreshIfCurrent(session);
                }
                return;
            default:
                return;
        }
    }

    private void handleGameClick(Player player, String gameId, ClickType clickType,
                                 LobbyMenuSession session) {
        LobbyConfig snapshot = this.config;
        GameDefinition game = snapshot.getGame(gameId);
        if (game == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return;
        }
        if (game.hasDirectServer()) {
            handleDirectGameClick(player,game,session);
            return;
        }
        if (!game.isQueueEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.game-unavailable"));
            return;
        }
        if (isRightClick(clickType)) {
            openRooms(player,game.getGameId());
            return;
        }
        if (queueService.join(player,game)) {
            sessionService.giveLobbyItems(player);
            session.close();
        }
    }

    private void handleDirectGameClick(Player player, GameDefinition game, LobbyMenuSession session) {
        if (game == null || player == null) {
            return;
        }
        if (game.hasDirectPermission() && !player.hasPermission(game.getDirectPermission())) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.direct-connect-no-permission"));
            return;
        }
        if (queueService.isQueued(player.getUniqueId()) || queueService.isPending(player.getUniqueId())) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.direct-connect-queue-active"));
            return;
        }
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("server",game.getDirectServer());
        ProxyServerSwitchService.Result result = serverSwitchService.requestDirect(
                player,game.getDirectServer(),game.getDirectPermission());
        if (result == ProxyServerSwitchService.Result.SUCCESS) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.direct-connect-requested",placeholders));
            session.close();
        } else if (result == ProxyServerSwitchService.Result.NO_PERMISSION) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.direct-connect-no-permission"));
        } else if (result == ProxyServerSwitchService.Result.CURRENT_SERVER) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.direct-connect-current",placeholders));
        } else if (result == ProxyServerSwitchService.Result.COOLDOWN) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-cooldown"));
        } else if (result == ProxyServerSwitchService.Result.INVALID_SERVER) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.game-unavailable"));
        } else {
            player.sendMessage(LobbyText.prefixed(messages,"menu.direct-connect-failed",placeholders));
        }
    }

    private void handleVipPurchase(Player player, int level, LobbyMenuSession session) {
        VipTierDefinition tier = findVipTier(config,level);
        if (tier == null || tier.getItem() == null || !tier.getItem().isEnabled()) {
            return;
        }
        vipShopService.startPurchase(player,tier,refreshCallback(session));
    }

    private void handleVipSwitch(Player player, int level, LobbyMenuSession session) {
        VipTierDefinition tier = findVipTier(config,level);
        if (tier == null || tier.getSwitchItem() == null || !tier.getSwitchItem().isEnabled()) {
            return;
        }
        vipShopService.startSwitch(player,tier,refreshCallback(session));
    }

    private Runnable refreshCallback(final LobbyMenuSession session) {
        return new Runnable() {
            @Override
            public void run() {
                refreshIfCurrent(session);
            }
        };
    }

    private void refreshIfCurrent(LobbyMenuSession session) {
        if (session != null && session.isCurrent()) {
            session.refresh();
        }
    }

    private void handleLobbyServerClick(Player player, String server, LobbyMenuSession session) {
        if (server == null || server.trim().isEmpty()) {
            return;
        }
        if (queueService.isQueued(player.getUniqueId()) || queueService.isPending(player.getUniqueId())) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-queue-active"));
            return;
        }
        ProxyServerSwitchService.Result result = serverSwitchService.request(player,server);
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("server",server);
        if (result == ProxyServerSwitchService.Result.SUCCESS) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-requested",placeholders));
            session.close();
        } else if (result == ProxyServerSwitchService.Result.NO_PERMISSION) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-no-permission"));
        } else if (result == ProxyServerSwitchService.Result.CURRENT_SERVER) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-current",placeholders));
        } else if (result == ProxyServerSwitchService.Result.COOLDOWN) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-cooldown"));
        } else if (result == ProxyServerSwitchService.Result.DISABLED) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.lobby-selector-disabled"));
        } else {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-failed",placeholders));
        }
    }

    private void handleRoomClick(Player player, String roomId, ClickType clickType,
                                 LobbyMenuSession session) {
        RoomSummary room = findRoom(roomId);
        if (room == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.room-not-found",roomId));
            return;
        }
        GameDefinition game = config.getGame(room.getGameId());
        if (game == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",room.getGameId()));
            return;
        }
        if (isRightClick(clickType)) {
            if (!game.isSpectateEnabled()) {
                player.sendMessage(LobbyText.prefixed(messages,"spectate.no-spectate-room"));
                return;
            }
            if (!player.hasPermission(LobbyPermissions.SPECTATE)) {
                player.sendMessage(LobbyText.prefixed(messages,"spectate.no-permission"));
                return;
            }
            boolean sent = network.sendSpectateRequest(player,room.getGameId(),room.getRoomId());
            if (!sent) {
                player.sendMessage(LobbyText.prefixed(messages,"general.protocol-send-failed"));
                return;
            }
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("game",room.getGameId());
            placeholders.put("room",room.getRoomId());
            player.sendMessage(LobbyText.prefixed(messages,"spectate.request-sent",placeholders));
            session.close();
            return;
        }
        if (!room.isJoinable()) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.room-not-joinable"));
            return;
        }
        if (queueService.join(player,game)) {
            sessionService.giveLobbyItems(player);
            session.close();
        }
    }

    private RoomSummary findRoom(String roomId) {
        Collection<RoomListSnapshotPayload> snapshots = roomCache.snapshots().values();
        for (RoomListSnapshotPayload snapshot : snapshots) {
            if (snapshot.getRooms() == null) {
                continue;
            }
            for (RoomSummary room : snapshot.getRooms()) {
                if (roomId.equals(room.getRoomId())) {
                    return room;
                }
            }
        }
        return null;
    }

    private VipTierDefinition findVipTier(LobbyConfig snapshot, int level) {
        if (snapshot == null) {
            return null;
        }
        List<VipTierDefinition> tiers = snapshot.getVipTiers();
        for (int i = 0; i < tiers.size(); i++) {
            if (tiers.get(i).getLevel() == level) {
                return tiers.get(i);
            }
        }
        return null;
    }

    private Map<String,Object> gameContext(String gameId) {
        Map<String,Object> context = new LinkedHashMap<String,Object>();
        context.put("game_id",gameId);
        return context;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private boolean isRightClick(ClickType clickType) {
        return clickType == ClickType.RIGHT || clickType == ClickType.SHIFT_RIGHT;
    }

    private void warn(String message) {
        lib.getPlatform().getLogger().warn(message);
    }

    private void error(String message, Throwable error) {
        lib.getPlatform().getLogger().error(message,error);
    }

    static final class PageLayout {
        final int[] contentSlots;
        final int previousSlot;
        final int nextSlot;
        final int backSlot;

        private PageLayout(int[] contentSlots, int previousSlot, int nextSlot, int backSlot) {
            this.contentSlots = contentSlots;
            this.previousSlot = previousSlot;
            this.nextSlot = nextSlot;
            this.backSlot = backSlot;
        }
    }
}
