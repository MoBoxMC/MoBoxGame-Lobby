package org.moboxmc.MoBoxGame.Lobby.Session;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyMenuItem;
import org.moboxmc.MoBoxGame.Lobby.Config.SpawnPoint;
import org.moboxmc.MoBoxGame.Lobby.Network.NetworkService;
import org.moboxmc.MoBoxGame.Lobby.Profile.LobbyProfile;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Queue.PendingQueueRequest;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueEntry;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.MaterialUtil;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 玩家进入大厅、刷新资料和返回出生点等会话行为。
 */
public final class LobbySessionService {
    private final LibApi lib;
    private final MessageService messages;
    private final NetworkService network;
    private final PlayerProfileService profileService;
    private final QueueService queueService;
    private final PlayerVisibilityService visibilityService;
    private volatile LobbyConfig config;

    public LobbySessionService(LibApi lib, MessageService messages, NetworkService network,
                               PlayerProfileService profileService, QueueService queueService,
                               PlayerVisibilityService visibilityService, LobbyConfig config) {
        this.lib = lib;
        this.messages = messages;
        this.network = network;
        this.profileService = profileService;
        this.queueService = queueService;
        this.visibilityService = visibilityService;
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    public void applyJoinState(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        profileService.refresh(player);
        LobbyConfig snapshot = this.config;
        if (snapshot.isTeleportOnJoin()) {
            teleportToSpawn(player,false);
        }
        if (snapshot.isClearInventoryOnJoin()) {
            player.getInventory().clear();
            player.getInventory().setArmorContents(new ItemStack[] { null, null, null, null });
        }
        if (snapshot.isHealOnJoin()) {
            player.setHealth(player.getMaxHealth());
            player.setFoodLevel(20);
            player.setSaturation(20.0F);
        }
        player.setFallDistance(0.0F);
        player.setFireTicks(0);
        if (snapshot.isGiveItemsOnJoin()) {
            giveLobbyItems(player);
        }
    }

    public void giveLobbyItems(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        LobbyConfig snapshot = this.config;
        Map<String,Object> placeholders = itemPlaceholders(player);
        String[] itemIds = new String[] { "game-menu", "player-info", "leave-queue", "spectator", "return-lobby" };
        for (int i = 0; i < itemIds.length; i++) {
            LobbyMenuItem item = snapshot.getInventoryItem(itemIds[i]);
            if (item == null || !item.isEnabled()) {
                continue;
            }
            if (item.getSlot() < 0 || item.getSlot() > 8) {
                lib.getPlatform().getLogger().warn("大厅快捷栏槽位必须在 0-8：" + item.getId()
                        + " = " + item.getSlot());
                continue;
            }
            ItemStack stack = MaterialUtil.createItem(item,item.getDisplayName(),item.getLore(),placeholders);
            player.getInventory().setItem(item.getSlot(),stack);
        }
        LobbyMenuItem hideItem = snapshot.getHideItem();
        if (snapshot.isHideEnabled() && hideItem != null && hideItem.isEnabled()) {
            applyItem(player,hideItem,placeholders);
        } else if (hideItem != null && hideItem.getSlot() >= 0 && hideItem.getSlot() <= 8) {
            player.getInventory().setItem(hideItem.getSlot(),null);
        }
        player.updateInventory();
    }

    private void applyItem(Player player, LobbyMenuItem item, Map<String,Object> placeholders) {
        if (item.getSlot() < 0 || item.getSlot() > 8) {
            lib.getPlatform().getLogger().warn("大厅快捷栏槽位必须在 0-8：" + item.getId()
                    + " = " + item.getSlot());
            return;
        }
        ItemStack stack = MaterialUtil.createItem(item,item.getDisplayName(),item.getLore(),placeholders);
        player.getInventory().setItem(item.getSlot(),stack);
    }

    public boolean returnToSpawn(Player player, boolean sendProxyRequest) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        if (sendProxyRequest) {
            network.sendReturnToLobby(player,"lobby-item");
        }
        boolean teleported = teleportToSpawn(player,true);
        if (teleported) {
            player.sendMessage(LobbyText.prefixed(messages,"lobby.returned"));
            if (config.isGiveItemsOnJoin()) {
                giveLobbyItems(player);
            }
        }
        return teleported;
    }

    public boolean teleportToSpawn(Player player, boolean notifyMissing) {
        SpawnPoint spawn = config.getSpawn();
        if (spawn == null || !spawn.isConfigured()) {
            if (notifyMissing) {
                player.sendMessage(LobbyText.prefixed(messages,"lobby.spawn-missing"));
            }
            return false;
        }
        World world = Bukkit.getWorld(spawn.getWorld());
        if (world == null) {
            if (notifyMissing) {
                player.sendMessage(LobbyText.prefixed(messages,"lobby.spawn-missing"));
            }
            return false;
        }
        Location location = new Location(world,spawn.getX(),spawn.getY(),spawn.getZ(),
                spawn.getYaw(),spawn.getPitch());
        player.teleport(location);
        return true;
    }

    public Map<String,Object> itemPlaceholders(Player player) {
        Map<String,Object> placeholders = profilePlaceholders(player);
        QueueEntry entry = queueService.getEntry(player.getUniqueId());
        PendingQueueRequest pending = queueService.getPending(player.getUniqueId());
        placeholders.put("hide_status",visibilityService.statusText(messages,player));
        if (entry == null && pending == null) {
            placeholders.put("queue",LobbyText.plain(messages,"profile.queue-none"));
            placeholders.put("game","-");
            placeholders.put("queue_status","-");
            placeholders.put("queue_position","--");
        } else if (entry == null) {
            placeholders.put("game",pending.getGameId());
            placeholders.put("queue",pending.getGameId());
            placeholders.put("queue_status",queueService.displayStatus("PENDING"));
            placeholders.put("queue_position","--");
        } else {
            placeholders.put("game",entry.getGameId());
            placeholders.put("queue",entry.getGameId());
            placeholders.put("queue_status",queueService.displayStatus(entry.getStatus()));
            placeholders.put("queue_position",entry.getPosition() <= 0 ? "--" : String.valueOf(entry.getPosition()));
        }
        return placeholders;
    }

    public Map<String,Object> profilePlaceholders(Player player) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        LobbyProfile profile = profileService.refresh(player);
        LobbyConfig snapshot = this.config;
        placeholders.put("player",player == null ? "" : player.getName());
        placeholders.put("server_id",config.getServerId());
        placeholders.put("server",config.getServerId());
        placeholders.put("online",String.valueOf(Bukkit.getOnlinePlayers().size()));
        String world = player == null ? "" : player.getWorld().getName();
        String x = player == null ? "0.0" : String.format(java.util.Locale.ROOT,"%.1f",player.getLocation().getX());
        String y = player == null ? "0.0" : String.format(java.util.Locale.ROOT,"%.1f",player.getLocation().getY());
        String z = player == null ? "0.0" : String.format(java.util.Locale.ROOT,"%.1f",player.getLocation().getZ());
        placeholders.put("world",world);
        placeholders.put("x",x);
        placeholders.put("y",y);
        placeholders.put("z",z);
        placeholders.put("location",world + " (" + x + ", " + y + ", " + z + ")");
        if (profile == null || !profile.isLevelAvailable()) {
            placeholders.put("points",snapshot.getLevelUnavailableLabel());
            placeholders.put("level",snapshot.getLevelUnavailableLabel());
        } else {
            placeholders.put("points",String.valueOf(profile.getPoints()));
            placeholders.put("level",String.valueOf(profile.getLevel()));
        }
        if (profile != null && profile.isVipActive()) {
            String label = profile.getVipLabel();
            if (label == null || label.trim().isEmpty()) {
                label = LobbyText.plain(messages,"profile.vip");
            }
            placeholders.put("vip",label);
        } else {
            placeholders.put("vip",LobbyText.plain(messages,"profile.no-vip"));
        }
        return placeholders;
    }

}
