package org.moboxmc.MoBoxGame.Lobby.Queue;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectFailedPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.QueueStatusPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomReserveResultPayload;
import org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Network.NetworkService;
import org.moboxmc.MoBoxGame.Lobby.Profile.LobbyProfile;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.TimeFormatUtil;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅本地排队状态机。
 *
 * Proxy 才是队列权威；本服务负责向玩家反馈状态并避免重复点击。
 */
public final class QueueService {
    private final LibApi lib;
    private final MessageService messages;
    private final NetworkService network;
    private final PlayerProfileService profileService;
    private final Map<UUID,QueueEntry> entries;
    private volatile LobbyConfig config;

    public QueueService(LibApi lib, MessageService messages, NetworkService network,
                        PlayerProfileService profileService, LobbyConfig config) {
        this.lib = lib;
        this.messages = messages;
        this.network = network;
        this.profileService = profileService;
        this.config = config;
        this.entries = new ConcurrentHashMap<UUID,QueueEntry>();
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    public boolean join(Player player, GameDefinition game) {
        if (player == null || game == null) {
            return false;
        }
        if (!game.isQueueEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"menu.game-unavailable"));
            return false;
        }
        if (config.isQueuePermissionRequired()
                && game.hasQueuePermission() && !player.hasPermission(game.getQueuePermission())) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return false;
        }

        QueueEntry current = entries.get(player.getUniqueId());
        if (current != null && current.getGameId().equals(game.getGameId())) {
            player.sendMessage(LobbyText.prefixed(messages,"queue.already-in-queue",game.getGameId()));
            return false;
        }

        String oldGame = null;
        if (current != null) {
            oldGame = current.getGameId();
            network.sendQueueLeave(player,oldGame);
            entries.remove(player.getUniqueId());
        }

        LobbyProfile profile = profileService.refresh(player);
        boolean vip = profile != null && profile.isVipActive();
        boolean sent = network.sendQueueJoin(player,game.getGameId(),vip);
        if (!sent) {
            player.sendMessage(LobbyText.prefixed(messages,"general.protocol-send-failed"));
            return false;
        }
        entries.put(player.getUniqueId(),new QueueEntry(game.getGameId(),"LOCAL_QUEUED"));
        if (oldGame == null) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("game",game.getGameId());
            player.sendMessage(LobbyText.prefixed(messages,"queue.joined",placeholders));
        } else {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("old_game",oldGame);
            placeholders.put("game",game.getGameId());
            player.sendMessage(LobbyText.prefixed(messages,"queue.switched",placeholders));
        }
        return true;
    }

    public boolean leave(Player player, boolean notify) {
        if (player == null) {
            return false;
        }
        QueueEntry entry = entries.remove(player.getUniqueId());
        if (entry == null) {
            if (notify) {
                player.sendMessage(LobbyText.prefixed(messages,"queue.empty"));
            }
            return false;
        }
        if (player.isOnline()) {
            network.sendQueueLeave(player,entry.getGameId());
        }
        if (notify) {
            player.sendMessage(LobbyText.prefixed(messages,"queue.left",entry.getGameId()));
            player.sendMessage(LobbyText.prefixed(messages,"queue.empty"));
        }
        return true;
    }

    public void handleStatus(QueueStatusPayload payload) {
        if (payload == null || payload.getPlayerUuid() == null || payload.getGameId() == null) {
            return;
        }
        UUID uuid = payload.getPlayerUuid();
        QueueEntry entry = entries.get(uuid);
        String oldStatus = entry == null ? null : entry.getStatus();
        int oldPosition = entry == null ? -1 : entry.getPosition();
        if (entry == null) {
            entry = new QueueEntry(payload.getGameId(),payload.getStatus());
            entries.put(uuid,entry);
        }

        String newStatus = payload.getStatus() == null ? entry.getStatus() : payload.getStatus();
        entry.setStatus(newStatus);
        entry.setPosition(payload.getPosition());
        entry.setEstimatedWaitMillis(payload.getEstimatedWaitMillis());

        Player player = org.bukkit.Bukkit.getPlayer(uuid);
        if (player != null && player.isOnline()) {
            String statusLabel = displayStatus(newStatus);
            boolean changed = oldStatus == null || !oldStatus.equals(newStatus) || oldPosition != payload.getPosition();
            if ((changed || "LOCAL_QUEUED".equals(oldStatus)) && isNotifyStatus(newStatus)) {
                Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
                placeholders.put("game",payload.getGameId());
                placeholders.put("state",statusLabel);
                placeholders.put("position",payload.getPosition() <= 0 ? "--" : String.valueOf(payload.getPosition()));
                placeholders.put("wait",TimeFormatUtil.formatMillis(messages,payload.getEstimatedWaitMillis()));
                player.sendMessage(LobbyText.prefixed(messages,"queue.status-update",placeholders));
            }
        }

        if (isTerminalStatus(newStatus)) {
            entries.remove(uuid);
        }
    }

    public void handleReserveResult(RoomReserveResultPayload payload, UUID playerUuid) {
        if (payload == null || playerUuid == null) {
            return;
        }
        QueueEntry entry = entries.get(playerUuid);
        if (payload.isSuccess() && entry != null) {
            entry.setStatus("RESERVED");
        }
        Player player = org.bukkit.Bukkit.getPlayer(playerUuid);
        if (player != null && player.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("room",payload.getRoomId() == null ? "-" : payload.getRoomId());
            placeholders.put("game",entry == null ? "" : entry.getGameId());
            placeholders.put("reason",payload.getReason() == null ? LobbyText.plain(messages,"general.unknown") : payload.getReason());
            if (payload.isSuccess()) {
                player.sendMessage(LobbyText.prefixed(messages,"queue.reserved",placeholders));
            } else {
                player.sendMessage(LobbyText.prefixed(messages,"queue.reserve-failed",placeholders));
            }
        }
    }

    public void handleConnected(PlayerConnectPayload payload) {
        if (payload == null || payload.getPlayerUuid() == null) {
            return;
        }
        QueueEntry entry = entries.remove(payload.getPlayerUuid());
        Player player = org.bukkit.Bukkit.getPlayer(payload.getPlayerUuid());
        if (player != null && player.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("room",payload.getRoomId());
            player.sendMessage(LobbyText.prefixed(messages,"queue.connected",placeholders));
        }
        if (entry != null) {
            lib.getPlatform().getLogger().debug("玩家已进入游戏，移除本地排队状态：" + payload.getPlayerUuid());
        }
    }

    public void handleConnectFailed(PlayerConnectFailedPayload payload) {
        if (payload == null || payload.getPlayerUuid() == null) {
            return;
        }
        entries.remove(payload.getPlayerUuid());
        Player player = org.bukkit.Bukkit.getPlayer(payload.getPlayerUuid());
        if (player != null && player.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("reason",payload.getReason() == null ? "unknown" : payload.getReason());
            player.sendMessage(LobbyText.prefixed(messages,"queue.connect-failed",placeholders));
        }
    }

    public void onQuit(UUID playerUuid) {
        if (playerUuid != null) {
            entries.remove(playerUuid);
        }
    }

    public boolean clearLocal(UUID playerUuid) {
        return playerUuid != null && entries.remove(playerUuid) != null;
    }

    public QueueEntry getEntry(UUID playerUuid) {
        return playerUuid == null ? null : entries.get(playerUuid);
    }

    public boolean isQueued(UUID playerUuid) {
        return playerUuid != null && entries.containsKey(playerUuid);
    }

    public int getQueuedCount() {
        return entries.size();
    }

    public int getQueueCount(String gameId) {
        if (gameId == null) {
            return 0;
        }
        int count = 0;
        for (QueueEntry entry : entries.values()) {
            if (gameId.equals(entry.getGameId())) {
                count++;
            }
        }
        return count;
    }

    public String displayStatus(String status) {
        String key = "queue.queue-state." + (status == null ? "UNKNOWN" : status);
        if (messages.contains(key)) {
            return LobbyText.plain(messages,key);
        }
        return status == null ? LobbyText.plain(messages,"general.unknown") : status;
    }

    public String displayQueueForItem(Player player) {
        QueueEntry entry = getEntry(player.getUniqueId());
        return entry == null ? LobbyText.plain(messages,"profile.queue-none") : entry.getGameId();
    }

    public String displayPositionForItem(Player player) {
        QueueEntry entry = getEntry(player.getUniqueId());
        if (entry == null || entry.getPosition() <= 0) {
            return "--";
        }
        return String.valueOf(entry.getPosition());
    }

    public String displayStatusForItem(Player player) {
        QueueEntry entry = getEntry(player.getUniqueId());
        return entry == null ? "-" : displayStatus(entry.getStatus());
    }

    private boolean isTerminalStatus(String status) {
        return "CANCELLED".equals(status)
                || "REJECTED".equals(status)
                || "EXPIRED".equals(status)
                || "FAILED".equals(status);
    }

    private boolean isNotifyStatus(String status) {
        return status != null && !"LOCAL_QUEUED".equals(status);
    }
}
