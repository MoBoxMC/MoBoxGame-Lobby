package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomSummary;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipGrant;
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
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.MaterialUtil;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大厅菜单绘制与点击路由。
 */
public final class MenuService {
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

    public MenuService(LibApi lib, MessageService messages, NetworkService network, RoomCache roomCache,
                       RoomService roomService, QueueService queueService,
                       LobbySessionService sessionService, VipShopService vipShopService,
                       Plugin plugin, LobbyConfig config) {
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

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        serverSwitchService.reload(newConfig);
    }

    public void openMain(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        LobbyConfig snapshot = this.config;
        LobbyMenuHolder holder = new LobbyMenuHolder(LobbyMenuHolder.MenuType.MAIN,null);
        Inventory inventory = Bukkit.createInventory(holder,snapshot.getMainMenuSize(),
                ColorCode.translate(LobbyText.plain(messages,"menu.title-main")));
        holder.setInventory(inventory);
        fill(inventory,snapshot);

        Map<String,Object> itemPlaceholders = sessionService.itemPlaceholders(player);
        putInventoryItem(inventory,player,"game-menu",itemPlaceholders,snapshot);
        putInventoryItem(inventory,player,"player-info",itemPlaceholders,snapshot);
        putInventoryItem(inventory,player,"leave-queue",itemPlaceholders,snapshot);
        List<GameDefinition> games = snapshot.getGames();
        for (int i = 0; i < games.size(); i++) {
            GameDefinition game = games.get(i);
            LobbyMenuItem item = game.getMenuItem();
            if (item.getSlot() < 0 || item.getSlot() >= inventory.getSize()) {
                lib.getPlatform().getLogger().warn("游戏菜单槽位越界：" + game.getGameId() + " = " + item.getSlot());
                continue;
            }
            Map<String,Object> placeholders = gamePlaceholders(game,player);
            inventory.setItem(item.getSlot(),MaterialUtil.createItem(item,item.getDisplayName(),item.getLore(),placeholders));
        }
        putMainItem(inventory,snapshot.getVipEntryItem(),itemPlaceholders);
        //第六行动作入口最后绘制，保证固定布局不会被游戏入口配置意外覆盖
        putMainItem(inventory,snapshot.getMainSpectatorItem(),itemPlaceholders);
        putMainItem(inventory,snapshot.getMainLobbySelectorItem(),itemPlaceholders);
        putMainItem(inventory,snapshot.getMainReturnLobbyItem(),itemPlaceholders);
        player.openInventory(inventory);
    }

    public void openProfile(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        LobbyConfig snapshot = this.config;
        LobbyMenuItem item = snapshot.getInventoryItem("player-info");
        if (item == null || !item.isEnabled()) {
            return;
        }
        LobbyMenuHolder holder = new LobbyMenuHolder(LobbyMenuHolder.MenuType.PROFILE,null);
        Inventory inventory = Bukkit.createInventory(holder,snapshot.getProfileMenuSize(),
                ColorCode.translate(LobbyText.plain(messages,"menu.title-profile")));
        holder.setInventory(inventory);
        fill(inventory,snapshot);
        LobbyMenuItem centered = new LobbyMenuItem(item.getId(),true,snapshot.getProfileCenterSlot(),
                item.getMaterial(),item.getData(),item.getDisplayName(),item.getLore());
        Map<String,Object> placeholders = sessionService.itemPlaceholders(player);
        inventory.setItem(centered.getSlot(),MaterialUtil.createItem(centered,centered.getDisplayName(),
                centered.getLore(),placeholders));
        putBackItem(inventory,snapshot.getProfileBackSlot());
        player.openInventory(inventory);
    }

    public void openVipShop(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        LobbyConfig snapshot = this.config;
        if (!snapshot.isVipShopEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.disabled"));
            return;
        }
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return;
        }
        VipShopSnapshot shop = vipShopService.buildSnapshot(player);
        LobbyMenuHolder holder = new LobbyMenuHolder(LobbyMenuHolder.MenuType.VIP,null);
        Inventory inventory = Bukkit.createInventory(holder,snapshot.getVipShopSize(),
                ColorCode.translate(LobbyText.plain(messages,"vip.shop.title")));
        holder.setInventory(inventory);
        fill(inventory,snapshot);

        Map<String,Object> base = vipPlaceholders(player,shop,snapshot);
        LobbyMenuItem infoItem = snapshot.getVipShopInfoItem();
        if (infoItem != null && infoItem.isEnabled() && snapshot.getVipShopInfoSlot() >= 0
                && snapshot.getVipShopInfoSlot() < inventory.getSize()) {
            List<String> infoLore = infoItem.getLore();
            if (infoLore.isEmpty()) {
                infoLore = messages.getList("vip.shop.info-lore");
            }
            LobbyMenuItem rendered = new LobbyMenuItem(infoItem.getId(),true,snapshot.getVipShopInfoSlot(),
                    infoItem.getMaterial(),infoItem.getData(),infoItem.getDisplayName(),infoLore);
            inventory.setItem(rendered.getSlot(),MaterialUtil.createItem(rendered,rendered.getDisplayName(),
                    rendered.getLore(),base));
        }

        long now = System.currentTimeMillis();
        List<VipTierDefinition> tiers = snapshot.getVipTiers();
        for (int i = 0; i < tiers.size(); i++) {
            VipTierDefinition tier = tiers.get(i);
            LobbyMenuItem item = tier.getItem();
            if (item == null || !item.isEnabled() || item.getSlot() < 0
                    || item.getSlot() >= inventory.getSize()) {
                continue;
            }
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>(base);
            placeholders.put("tier",item.getDisplayName());
            placeholders.put("level",String.valueOf(tier.getLevel()));
            placeholders.put("price",vipShopService.formatPrice(tier.getPricePoints()));
            placeholders.put("days",String.valueOf(snapshot.getVipShopDurationDays()));
            LobbyVipGrant activeGrant = shop.findActiveGrant(tier.getLevel(),now);
            placeholders.put("status",activeGrant == null
                    ? LobbyText.plain(messages,"vip.shop.tier-available")
                    : LobbyText.plain(messages,"vip.shop.tier-active",
                    singlePlaceholder("expires",vipShopService.formatExpiry(activeGrant.getExpiresAt()))));
            placeholders.put("tier_expires",activeGrant == null
                    ? "-" : vipShopService.formatExpiry(activeGrant.getExpiresAt()));
            List<String> lore = item.getLore();
            if (lore.isEmpty()) {
                lore = messages.getList("vip.shop.tier-lore");
            }
            LobbyMenuItem rendered = new LobbyMenuItem(item.getId(),true,item.getSlot(),item.getMaterial(),
                    item.getData(),item.getDisplayName(),lore);
            inventory.setItem(rendered.getSlot(),MaterialUtil.createItem(rendered,rendered.getDisplayName(),
                    rendered.getLore(),placeholders));
        }
        putBackItem(inventory,snapshot.getVipShopBackSlot());
        player.openInventory(inventory);
    }

    private Map<String,Object> vipPlaceholders(Player player, VipShopSnapshot shop, LobbyConfig snapshot) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("player",player.getName());
        placeholders.put("balance",shop.getBalanceText());
        placeholders.put("current",shop.getCurrentLabel());
        placeholders.put("current_level",String.valueOf(shop.getCurrent().getVipLevel()));
        placeholders.put("expires",shop.getExpiresText());
        placeholders.put("grants",shop.getGrantsText());
        placeholders.put("purchasing",shop.isPurchasing()
                ? LobbyText.plain(messages,"vip.shop.processing") : "-");
        placeholders.put("days",String.valueOf(snapshot.getVipShopDurationDays()));
        return placeholders;
    }

    private Map<String,Object> singlePlaceholder(String key, Object value) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put(key,value);
        return placeholders;
    }

    public void openLobbySelector(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        LobbyConfig snapshot = this.config;
        if (!snapshot.isLobbySelectorEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.lobby-selector-disabled"));
            return;
        }
        if (!player.hasPermission(snapshot.getLobbySelectorPermission())) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.switch-no-permission"));
            return;
        }
        List<String> servers = snapshot.getLobbySelectorServers();
        if (servers.isEmpty()) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.lobby-selector-empty"));
            return;
        }

        LobbyMenuHolder holder = new LobbyMenuHolder(LobbyMenuHolder.MenuType.LOBBY_SELECTOR,null);
        Inventory inventory = Bukkit.createInventory(holder,snapshot.getLobbySelectorSize(),
                ColorCode.translate(LobbyText.plain(messages,"menu.title-lobby-selector")));
        holder.setInventory(inventory);
        fill(inventory,snapshot);

        LobbyMenuItem icon = snapshot.getMainLobbySelectorItem();
        String material = icon == null ? "NETHER_STAR" : icon.getMaterial();
        int data = icon == null ? 0 : icon.getData();
        int slot = Math.min(10,inventory.getSize() - 1);
        for (int i = 0; i < servers.size(); i++) {
            int attempts = 0;
            while (attempts < inventory.getSize()
                    && (slot < 0 || slot >= inventory.getSize()
                    || slot == snapshot.getLobbySelectorBackSlot()
                    || holder.getServer(slot) != null)) {
                slot++;
                if (slot >= inventory.getSize()) {
                    slot = 0;
                }
                attempts++;
            }
            if (attempts >= inventory.getSize()) {
                break;
            }
            String server = servers.get(i);
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("server",server);
            LobbyMenuItem serverItem = new LobbyMenuItem("lobby-" + server,true,slot,material,data,
                    LobbyText.plain(messages,"menu.lobby-server-name",placeholders),
                    messages.getList("menu.lobby-server-lore"));
            inventory.setItem(slot,MaterialUtil.createItem(serverItem,serverItem.getDisplayName(),
                    serverItem.getLore(),placeholders));
            holder.putServer(slot,server);
            slot++;
        }
        putBackItem(inventory,snapshot.getLobbySelectorBackSlot());
        player.openInventory(inventory);
    }

    public void openRooms(Player player, String gameId) {
        openRooms(player,gameId,true);
    }

    private void openRooms(Player player, String gameId, boolean requestSnapshot) {
        if (player == null || !player.isOnline()) {
            return;
        }
        GameDefinition game = config.getGame(gameId);
        if (game == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return;
        }
        if (requestSnapshot) {
            roomService.request(player,gameId);
        }
        LobbyConfig snapshot = this.config;
        LobbyMenuHolder holder = new LobbyMenuHolder(LobbyMenuHolder.MenuType.ROOMS,gameId);
        Map<String,Object> titlePlaceholders = new LinkedHashMap<String,Object>();
        titlePlaceholders.put("game",game.getMenuItem().getDisplayName());
        Inventory inventory = Bukkit.createInventory(holder,snapshot.getRoomMenuSize(),
                ColorCode.translate(LobbyText.plain(messages,"menu.title-rooms",titlePlaceholders)));
        holder.setInventory(inventory);
        fill(inventory,snapshot);

        List<RoomSummary> rooms = roomService.sortedRooms(gameId);
        putRoomItems(inventory,holder,rooms,game,snapshot);
        putBackItem(inventory,snapshot);
        player.openInventory(inventory);
    }

    public void openSpectate(Player player, String gameId) {
        openSpectate(player,gameId,true);
    }

    private void openSpectate(Player player, String gameId, boolean requestSnapshot) {
        if (player == null || !player.isOnline()) {
            return;
        }
        if (!player.hasPermission(LobbyPermissions.SPECTATE)) {
            player.sendMessage(LobbyText.prefixed(messages,"spectate.no-permission"));
            return;
        }
        if (gameId != null) {
            GameDefinition game = config.getGame(gameId);
            if (game == null) {
                player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
                return;
            }
            if (!game.isSpectateEnabled()) {
                player.sendMessage(LobbyText.prefixed(messages,"spectate.no-spectate-room"));
                return;
            }
            if (requestSnapshot) {
                roomService.request(player,gameId);
            }
        } else if (requestSnapshot) {
            roomService.requestAll(player);
        }

        LobbyConfig snapshot = this.config;
        LobbyMenuHolder holder = new LobbyMenuHolder(LobbyMenuHolder.MenuType.SPECTATE,gameId);
        String titleKey = gameId == null ? "menu.title-spectate-all" : "menu.title-spectate";
        Map<String,Object> titlePlaceholders = new LinkedHashMap<String,Object>();
        GameDefinition game = gameId == null ? null : snapshot.getGame(gameId);
        titlePlaceholders.put("game",game == null ? "" : game.getMenuItem().getDisplayName());
        Inventory inventory = Bukkit.createInventory(holder,snapshot.getSpectatorMenuSize(),
                ColorCode.translate(LobbyText.plain(messages,titleKey,titlePlaceholders)));
        holder.setInventory(inventory);
        fill(inventory,snapshot);

        List<RoomSummary> rooms = roomService.sortedSpectateRooms(gameId);
        putRoomItems(inventory,holder,rooms,game,snapshot);
        putBackItem(inventory,snapshot);
        player.openInventory(inventory);
    }

    public void handleClick(InventoryClickEvent event) {
        if (event == null || !(event.getWhoClicked() instanceof Player)) {
            return;
        }
        Inventory topInventory = event.getView().getTopInventory();
        if (!(topInventory.getHolder() instanceof LobbyMenuHolder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getRawSlot() < 0 || event.getRawSlot() >= topInventory.getSize()) {
            return;
        }
        Player player = (Player) event.getWhoClicked();
        LobbyMenuHolder holder = (LobbyMenuHolder) topInventory.getHolder();
        int slot = event.getRawSlot();
        LobbyConfig snapshot = this.config;

        if (holder.getType() == LobbyMenuHolder.MenuType.MAIN) {
            handleMainClick(player,holder,slot,event.getClick(),snapshot);
            return;
        }
        if (holder.getType() == LobbyMenuHolder.MenuType.LOBBY_SELECTOR) {
            handleLobbySelectorClick(player,holder,slot,snapshot);
            return;
        }
        if (holder.getType() == LobbyMenuHolder.MenuType.PROFILE) {
            if (slot == snapshot.getProfileBackSlot()) {
                openMain(player);
            } else if (slot == snapshot.getProfileCenterSlot()) {
                openProfile(player);
            }
            return;
        }
        if (holder.getType() == LobbyMenuHolder.MenuType.VIP) {
            handleVipClick(player,slot,snapshot);
            return;
        }
        if (holder.getType() == LobbyMenuHolder.MenuType.ROOMS
                || holder.getType() == LobbyMenuHolder.MenuType.SPECTATE) {
            if (slot == snapshot.getBackSlot()) {
                openMain(player);
                return;
            }
            String roomId = holder.getRoomId(slot);
            if (roomId != null) {
                handleRoomClick(player,roomId,event.getClick());
            }
        }
    }

    private void handleMainClick(Player player, LobbyMenuHolder holder, int slot,
                                 ClickType clickType, LobbyConfig snapshot) {
        if (matchesMain(snapshot.getMainLobbySelectorItem(),slot)) {
            openLobbySelector(player);
            return;
        }
        if (matchesMain(snapshot.getMainSpectatorItem(),slot)) {
            openSpectate(player,null);
            return;
        }
        if (matchesMain(snapshot.getMainReturnLobbyItem(),slot)) {
            player.closeInventory();
            sessionService.returnToSpawn(player,true);
            return;
        }
        if (matchesMain(snapshot.getVipEntryItem(),slot)) {
            openVipShop(player);
            return;
        }
        GameDefinition game = snapshot.getGameBySlot(slot);
        if (game != null) {
            if (game.hasDirectServer()) {
                handleDirectGameClick(player,game);
                return;
            }
            if (!game.isQueueEnabled()) {
                player.sendMessage(LobbyText.prefixed(messages,"menu.game-unavailable"));
                return;
            }
            if (isRightClick(clickType)) {
                openRooms(player,game.getGameId());
            } else {
                if (queueService.join(player,game)) {
                    sessionService.giveLobbyItems(player);
                    player.closeInventory();
                }
            }
            return;
        }
        if (matches(snapshot,"game-menu",slot)) {
            openMain(player);
            return;
        }
        if (matches(snapshot,"player-info",slot)) {
            if (isRightClick(clickType)) {
                openProfile(player);
            }
            return;
        }
        if (matches(snapshot,"leave-queue",slot)) {
            if (queueService.leave(player,true)) {
                sessionService.giveLobbyItems(player);
                openMain(player);
            }
            return;
        }
    }

    private void handleDirectGameClick(Player player, GameDefinition game) {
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
            player.closeInventory();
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

    private void handleVipClick(final Player player, int slot, LobbyConfig snapshot) {
        if (slot == snapshot.getVipShopBackSlot()) {
            openMain(player);
            return;
        }
        if (slot == snapshot.getVipShopInfoSlot()) {
            openVipShop(player);
            return;
        }
        final VipTierDefinition tier = snapshot.getVipTierBySlot(slot);
        if (tier == null) {
            return;
        }
        vipShopService.startPurchase(player,tier,new Runnable() {
            @Override
            public void run() {
                if (player.isOnline()) {
                    openVipShop(player);
                }
            }
        });
    }

    private void handleLobbySelectorClick(Player player, LobbyMenuHolder holder, int slot,
                                          LobbyConfig snapshot) {
        if (slot == snapshot.getLobbySelectorBackSlot()) {
            openMain(player);
            return;
        }
        String server = holder.getServer(slot);
        if (server == null) {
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
            player.closeInventory();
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

    private void handleRoomClick(Player player, String roomId, ClickType clickType) {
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
            player.closeInventory();
            return;
        }
        if (!room.isJoinable()) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.room-not-joinable"));
            return;
        }
        if (queueService.join(player,game)) {
            sessionService.giveLobbyItems(player);
            player.closeInventory();
        }
    }

    private RoomSummary findRoom(String roomId) {
        Collection<org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload> snapshots =
                roomCache.snapshots().values();
        for (org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload snapshot : snapshots) {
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

    public void refreshOpenMenus() {
        if (!config.isRoomRefreshOpenMenus()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastOpenMenuRefreshAt < 750L) {
            return;
        }
        lastOpenMenuRefreshAt = now;
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        for (Player player : online) {
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof LobbyMenuHolder)) {
                continue;
            }
            LobbyMenuHolder holder = (LobbyMenuHolder) player.getOpenInventory().getTopInventory().getHolder();
            if (holder.getType() == LobbyMenuHolder.MenuType.ROOMS) {
                openRooms(player,holder.getGameId(),false);
            } else if (holder.getType() == LobbyMenuHolder.MenuType.SPECTATE) {
                openSpectate(player,holder.getGameId(),false);
            }
        }
    }

    public void closeAll() {
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        for (Player player : online) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof LobbyMenuHolder) {
                player.closeInventory();
            }
        }
    }

    private void putInventoryItem(Inventory inventory, Player player, String itemId,
                                  Map<String,Object> placeholders, LobbyConfig snapshot) {
        LobbyMenuItem item = snapshot.getInventoryItem(itemId);
        if (item == null || !item.isEnabled()) {
            return;
        }
        if (item.getSlot() < 0 || item.getSlot() >= inventory.getSize()) {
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
        inventory.setItem(item.getSlot(),MaterialUtil.createItem(item,item.getDisplayName(),item.getLore(),itemPlaceholders));
    }

    private void putMainItem(Inventory inventory, LobbyMenuItem item, Map<String,Object> placeholders) {
        if (item == null || !item.isEnabled() || item.getSlot() < 0 || item.getSlot() >= inventory.getSize()) {
            return;
        }
        inventory.setItem(item.getSlot(),MaterialUtil.createItem(item,item.getDisplayName(),
                item.getLore(),placeholders));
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
        placeholders.put("queue_position",entry == null || entry.getPosition() <= 0 ? "--" : String.valueOf(entry.getPosition()));
        placeholders.put("queue_status",entry != null
                ? queueService.displayStatus(entry.getStatus())
                : pending != null ? queueService.displayStatus("PENDING") : "-");
        placeholders.put("server",game.hasDirectServer() ? game.getDirectServer() : "-");
        placeholders.put("server_status",LobbyText.plain(messages,game.hasDirectServer()
                ? "menu.direct-server-online" : "menu.direct-server-preparing"));
        return placeholders;
    }

    private void putRoomItems(Inventory inventory, LobbyMenuHolder holder, List<RoomSummary> rooms,
                              GameDefinition game, LobbyConfig snapshot) {
        if (rooms.isEmpty()) {
            int center = inventory.getSize() / 2;
            String name = LobbyText.plain(messages,"menu.no-rooms-name");
            List<String> lore = messages.getList("menu.no-rooms-lore");
            inventory.setItem(center,MaterialUtil.createItem(snapshot.getRoomItem(),name,lore,new LinkedHashMap<String,Object>()));
            return;
        }
        int index = 0;
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            if (slot == snapshot.getBackSlot()) {
                continue;
            }
            if (index >= rooms.size()) {
                break;
            }
            RoomSummary room = rooms.get(index);
            Map<String,Object> placeholders = roomService.roomPlaceholders(room,game);
            String name = LobbyText.plain(messages,"menu.room-name",placeholders);
            List<String> lore = messages.getList("menu.room-lore");
            inventory.setItem(slot,MaterialUtil.createItem(snapshot.getRoomItem(),name,lore,placeholders));
            holder.putRoom(slot,room.getRoomId());
            index++;
        }
    }

    private void putBackItem(Inventory inventory, LobbyConfig snapshot) {
        putBackItem(inventory,snapshot.getBackSlot());
    }

    private void putBackItem(Inventory inventory, int slot) {
        if (slot < 0 || slot >= inventory.getSize()) {
            return;
        }
        LobbyMenuItem back = new LobbyMenuItem("back",true,slot,"ARROW",0,
                LobbyText.plain(messages,"menu.back-name"),messages.getList("menu.back-lore"));
        inventory.setItem(slot,MaterialUtil.createItem(back,back.getDisplayName(),back.getLore(),
                new LinkedHashMap<String,Object>()));
    }

    private void fill(Inventory inventory, LobbyConfig snapshot) {
        LobbyMenuItem filler = snapshot.getFillerItem();
        if (filler == null || !filler.isEnabled()) {
            return;
        }
        ItemStack stack = MaterialUtil.createItem(filler,filler.getDisplayName(),filler.getLore(),
                new LinkedHashMap<String,Object>());
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot,stack);
        }
    }

    private boolean matches(LobbyConfig snapshot, String itemId, int slot) {
        LobbyMenuItem item = snapshot.getInventoryItem(itemId);
        return item != null && item.isEnabled() && item.getSlot() == slot;
    }

    private boolean matchesMain(LobbyMenuItem item, int slot) {
        return item != null && item.isEnabled() && item.getSlot() == slot;
    }

    private boolean isRightClick(ClickType clickType) {
        return clickType == ClickType.RIGHT || clickType == ClickType.SHIFT_RIGHT;
    }
}
