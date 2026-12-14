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

/**
 * 大厅本地排队状态机。
 *
 * QUEUE_JOIN 发送后只进入 PENDING；收到 Proxy 的 QUEUED 状态后才建立有效本地队列。
 * Proxy 才是队列权威，Lobby 不伪造加入或切换成功。
 */
public final class QueueService {
    private static final long STATUS_CONFIRM_DELAY_MILLIS = 500L;

    private final LibApi lib;
    private final MessageService messages;
    private final NetworkService network;
    private final PlayerProfileService profileService;
    private final QueueStateStore state;
    private volatile LobbyConfig config;

    public QueueService(LibApi lib, MessageService messages, NetworkService network,
                        PlayerProfileService profileService, LobbyConfig config) {
        this.lib = lib;
        this.messages = messages;
        this.network = network;
        this.profileService = profileService;
        this.config = config;
        this.state = new QueueStateStore();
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

        UUID playerUuid = player.getUniqueId();
        QueueEntry current = state.getEntry(playerUuid);
        PendingQueueRequest pending = state.getPending(playerUuid);
        String occupiedGame = current == null ? null : current.getGameId();
        if (occupiedGame == null && pending != null) {
            occupiedGame = pending.getGameId();
        }
        if (occupiedGame != null) {
            if (occupiedGame.equals(game.getGameId())) {
                player.sendMessage(LobbyText.prefixed(messages,current == null
                        ? "queue.pending" : "queue.already-in-queue",game.getGameId()));
            } else {
                player.sendMessage(LobbyText.prefixed(messages,otherQueueMessageKey(),occupiedGame));
            }
            return false;
        }

        LobbyProfile profile = profileService.refresh(player);
        boolean vip = profile != null && profile.isVipActive();
        boolean sent = network.sendQueueJoin(player,game.getGameId(),vip);
        if (!sent) {
            player.sendMessage(LobbyText.prefixed(messages,"general.protocol-send-failed"));
            return false;
        }
        state.beginPending(playerUuid,game.getGameId());
        player.sendMessage(LobbyText.prefixed(messages,"queue.pending",game.getGameId()));
        requestStatusAfterJoin(playerUuid,game.getGameId());
        return true;
    }

    /**
     * QUEUE_JOIN 由 Proxy 调度到主线程处理，稍后请求一次权威状态，避免请求先于实际入队执行。
     */
    private void requestStatusAfterJoin(final UUID playerUuid, final String gameId) {
        lib.getPlatform().getScheduler().runSyncLater(new Runnable() {
            @Override
            public void run() {
                PendingQueueRequest pending = state.getPending(playerUuid);
                if (pending == null || !gameId.equals(pending.getGameId())) {
                    return;
                }
                Player player = org.bukkit.Bukkit.getPlayer(playerUuid);
                if (player == null || !player.isOnline()) {
                    return;
                }
                if (!network.requestQueueStatus(player,gameId)) {
                    lib.getPlatform().getLogger().warn("排队状态请求发送失败：" + player.getName()
                            + " / " + gameId);
                }
            }
        },STATUS_CONFIRM_DELAY_MILLIS);
    }

    public boolean leave(Player player, boolean notify) {
        if (player == null) {
            return false;
        }
        UUID playerUuid = player.getUniqueId();
        QueueEntry entry = state.removeEntry(playerUuid);
        PendingQueueRequest pending = state.removePending(playerUuid);
        String gameId = entry != null ? entry.getGameId() : pending == null ? null : pending.getGameId();
        if (gameId == null) {
            if (notify) {
                player.sendMessage(LobbyText.prefixed(messages,"queue.empty"));
            }
            return false;
        }
        if (player.isOnline()) {
            network.sendQueueLeave(player,gameId);
        }
        if (notify) {
            if (entry != null) {
                player.sendMessage(LobbyText.prefixed(messages,"queue.left",gameId));
            }
            player.sendMessage(LobbyText.prefixed(messages,"queue.empty"));
        }
        return entry != null;
    }

    public void handleStatus(QueueStatusPayload payload) {
        if (payload == null || payload.getPlayerUuid() == null) {
            return;
        }
        UUID playerUuid = payload.getPlayerUuid();
        PendingQueueRequest pending = state.getPending(playerUuid);
        QueueEntry current = state.getEntry(playerUuid);
        String gameId = payload.getGameId();
        if (gameId == null || gameId.trim().isEmpty()) {
            gameId = pending == null
                    ? current == null ? null : current.getGameId()
                    : pending.getGameId();
        }
        String status = payload.getStatus() == null
                ? "UNKNOWN" : payload.getStatus().toUpperCase(java.util.Locale.ROOT);
        if ("NOT_QUEUED".equals(status)) {
            state.clear(playerUuid);
            return;
        }
        if ("QUEUED".equals(status)) {
            if (gameId == null || gameId.trim().isEmpty()) {
                return;
            }
            boolean hadEntry = current != null;
            String oldStatus = current == null ? null : current.getStatus();
            int oldPosition = current == null ? -1 : current.getPosition();
            QueueEntry entry = state.confirmQueued(playerUuid,gameId,
                    payload.getPosition(),payload.getEstimatedWaitMillis());
            if (entry != null && hadEntry
                    && (!"QUEUED".equals(oldStatus) || oldPosition != payload.getPosition())) {
                notifyStatus(playerUuid,entry.getGameId(),"QUEUED",payload);
            }
            return;
        }
        if (isTerminalStatus(status)) {
            state.clear(playerUuid);
            return;
        }

        QueueEntry entry = current;
        if (entry == null) {
            return;
        }
        String oldStatus = entry.getStatus();
        int oldPosition = entry.getPosition();
        QueueEntry updated = state.updateEntryStatus(playerUuid,gameId,status,
                payload.getPosition(),payload.getEstimatedWaitMillis());
        if (updated != null && (!status.equals(oldStatus) || oldPosition != payload.getPosition())) {
            notifyStatus(playerUuid,updated.getGameId(),status,payload);
        }
    }

    public void handleReserveResult(RoomReserveResultPayload payload, UUID playerUuid) {
        if (payload == null || playerUuid == null) {
            return;
        }
        QueueEntry entry = state.getEntry(playerUuid);
        if (payload.isSuccess() && entry != null) {
            entry.setStatus("RESERVED");
        }
        Player player = org.bukkit.Bukkit.getPlayer(playerUuid);
        if (player != null && player.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("room",payload.getRoomId() == null ? "-" : payload.getRoomId());
            placeholders.put("game",entry == null ? "" : entry.getGameId());
            placeholders.put("reason",payload.getReason() == null
                    ? LobbyText.plain(messages,"general.unknown") : payload.getReason());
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
        state.clear(payload.getPlayerUuid());
        Player player = org.bukkit.Bukkit.getPlayer(payload.getPlayerUuid());
        if (player != null && player.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("room",payload.getRoomId());
            player.sendMessage(LobbyText.prefixed(messages,"queue.connected",placeholders));
        }
    }

    public void handleConnectFailed(PlayerConnectFailedPayload payload) {
        if (payload == null || payload.getPlayerUuid() == null) {
            return;
        }
        state.clear(payload.getPlayerUuid());
        Player player = org.bukkit.Bukkit.getPlayer(payload.getPlayerUuid());
        if (player != null && player.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("reason",payload.getReason() == null
                    ? LobbyText.plain(messages,"general.unknown") : payload.getReason());
            player.sendMessage(LobbyText.prefixed(messages,"queue.connect-failed",placeholders));
        }
    }

    public void onQuit(UUID playerUuid) {
        state.clear(playerUuid);
    }

    public boolean clearLocal(UUID playerUuid) {
        boolean hadState = state.hasAny(playerUuid);
        state.clear(playerUuid);
        return hadState;
    }

    public QueueEntry getEntry(UUID playerUuid) {
        return state.getEntry(playerUuid);
    }

    public PendingQueueRequest getPending(UUID playerUuid) {
        return state.getPending(playerUuid);
    }

    public boolean isQueued(UUID playerUuid) {
        return state.hasEntry(playerUuid);
    }

    public boolean isPending(UUID playerUuid) {
        return state.hasPending(playerUuid);
    }

    public int getQueuedCount() {
        return state.entryCount();
    }

    public int getQueueCount(String gameId) {
        if (gameId == null) {
            return 0;
        }
        int count = 0;
        for (QueueEntry entry : state.entries().values()) {
            if (gameId.equals(entry.getGameId())) {
                count++;
            }
        }
        return count;
    }

    public String displayStatus(String status) {
        String normalized = status == null ? "UNKNOWN" : status;
        String key = "queue.queue-state." + normalized;
        if (!messages.contains(key) && "PENDING".equals(normalized)) {
            key = "queue.queue-state.LOCAL_QUEUED";
        }
        if (messages.contains(key)) {
            return LobbyText.plain(messages,key);
        }
        return status == null ? LobbyText.plain(messages,"general.unknown") : status;
    }

    private String otherQueueMessageKey() {
        return messages.contains("queue.already-other")
                ? "queue.already-other" : "queue.already-in-queue";
    }

    public String displayQueueForItem(Player player) {
        QueueEntry entry = getEntry(player.getUniqueId());
        if (entry != null) {
            return entry.getGameId();
        }
        PendingQueueRequest pending = getPending(player.getUniqueId());
        return pending == null ? LobbyText.plain(messages,"profile.queue-none") : pending.getGameId();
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
        if (entry != null) {
            return displayStatus(entry.getStatus());
        }
        return isPending(player.getUniqueId()) ? displayStatus("PENDING") : "-";
    }

    private void notifyStatus(UUID playerUuid, String gameId, String status, QueueStatusPayload payload) {
        Player player = org.bukkit.Bukkit.getPlayer(playerUuid);
        if (player == null || !player.isOnline()) {
            return;
        }
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("game",gameId);
        placeholders.put("state",displayStatus(status));
        placeholders.put("position",payload.getPosition() <= 0 ? "--" : String.valueOf(payload.getPosition()));
        placeholders.put("wait",TimeFormatUtil.formatMillis(messages,payload.getEstimatedWaitMillis()));
        player.sendMessage(LobbyText.prefixed(messages,"queue.status-update",placeholders));
    }

    private boolean isTerminalStatus(String status) {
        return "CANCELLED".equals(status)
                || "REJECTED".equals(status)
                || "EXPIRED".equals(status)
                || "FAILED".equals(status);
    }
}
