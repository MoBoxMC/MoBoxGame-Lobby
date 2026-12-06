package org.moboxmc.MoBoxGame.Lobby.Network;

import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageHandler;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.Payload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectFailedPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.QueueStatusPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.ReturnToLobbyPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomReserveResultPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.PayloadCodec;
import org.moboxmc.MoBoxGame.Lib.Protocol.ProtocolException;
import org.moboxmc.MoBoxGame.Lobby.Menu.MenuService;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomCache;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;

import java.util.UUID;

/**
 * Proxy -> Lobby 消息处理器。
 *
 * 消息分发在 Lib 的异步线程执行，所有 Bukkit 玩家操作都切回主线程。
 */
public final class LobbyMessageHandler implements MessageHandler {
    private final Plugin plugin;
    private final LibApi lib;
    private final QueueService queueService;
    private final RoomCache roomCache;
    private final MenuService menuService;
    private final LobbySessionService sessionService;

    public LobbyMessageHandler(Plugin plugin, LibApi lib, QueueService queueService, RoomCache roomCache,
                               MenuService menuService, LobbySessionService sessionService) {
        this.plugin = plugin;
        this.lib = lib;
        this.queueService = queueService;
        this.roomCache = roomCache;
        this.menuService = menuService;
        this.sessionService = sessionService;
    }

    @Override
    public void handle(NetworkMessage message) {
        if (message == null || message.getType() == null) {
            return;
        }
        if (!"proxy".equals(message.getSource())) {
            lib.getPlatform().getLogger().warn("大厅忽略非代理来源消息："
                    + message.getSource() + " / " + message.getType());
            return;
        }
        if (message.getType() == MessageType.QUEUE_STATUS) {
            final QueueStatusPayload payload = decode(message,QueueStatusPayload.class);
            if (payload != null) {
                runSync(new Runnable() {
                    @Override
                    public void run() {
                        queueService.handleStatus(payload);
                    }
                });
            }
            return;
        }
        if (message.getType() == MessageType.ROOM_LIST_SNAPSHOT) {
            final RoomListSnapshotPayload payload = decode(message,RoomListSnapshotPayload.class);
            if (payload != null) {
                roomCache.update(payload);
                runSync(new Runnable() {
                    @Override
                    public void run() {
                        menuService.refreshOpenMenus();
                    }
                });
            }
            return;
        }
        if (message.getType() == MessageType.ROOM_RESERVE_RESULT) {
            final RoomReserveResultPayload payload = decode(message,RoomReserveResultPayload.class);
            final UUID playerUuid = playerUuid(message);
            if (payload != null) {
                runSync(new Runnable() {
                    @Override
                    public void run() {
                        queueService.handleReserveResult(payload,playerUuid);
                    }
                });
            }
            return;
        }
        if (message.getType() == MessageType.PLAYER_CONNECT) {
            final PlayerConnectPayload payload = decode(message,PlayerConnectPayload.class);
            if (payload != null) {
                runSync(new Runnable() {
                    @Override
                    public void run() {
                        queueService.handleConnected(payload);
                    }
                });
            }
            return;
        }
        if (message.getType() == MessageType.PLAYER_CONNECT_FAILED) {
            final PlayerConnectFailedPayload payload = decode(message,PlayerConnectFailedPayload.class);
            if (payload != null) {
                runSync(new Runnable() {
                    @Override
                    public void run() {
                        queueService.handleConnectFailed(payload);
                    }
                });
            }
            return;
        }
        if (message.getType() == MessageType.RETURN_TO_LOBBY) {
            final ReturnToLobbyPayload payload = decode(message,ReturnToLobbyPayload.class);
            final UUID playerUuid = payload == null ? playerUuid(message) : payload.getPlayerUuid();
            if (playerUuid != null) {
                runSync(new Runnable() {
                    @Override
                    public void run() {
                        org.bukkit.entity.Player player = org.bukkit.Bukkit.getPlayer(playerUuid);
                        if (player != null) {
                            queueService.clearLocal(playerUuid);
                            sessionService.returnToSpawn(player,false);
                        }
                    }
                });
            }
            return;
        }
        if (message.getType() == MessageType.SERVER_DRAINING) {
            lib.getPlatform().getLogger().info("收到 SERVER_DRAINING 消息，当前大厅不做自动处理");
        }
    }

    private <T extends Payload> T decode(NetworkMessage message, Class<T> type) {
        try {
            PayloadCodec codec = lib.getPayloadCodec();
            Object raw = message.getPayload();
            if (!(raw instanceof java.util.Map)) {
                return null;
            }
            @SuppressWarnings("unchecked")
            java.util.Map<String,Object> payload = (java.util.Map<String,Object>) raw;
            return codec.decode(payload,type);
        } catch (ProtocolException e) {
            lib.getPlatform().getLogger().warn("大厅消息载荷解析失败：" + message.getType() + " / " + e.getMessage());
            return null;
        }
    }

    private UUID playerUuid(NetworkMessage message) {
        String direct = message.getString("playerUuid");
        UUID parsed = parseUuid(direct);
        if (parsed != null) {
            return parsed;
        }
        String target = message.getTarget();
        if (target != null && target.startsWith("player:")) {
            return parseUuid(target.substring("player:".length()));
        }
        return null;
    }

    private UUID parseUuid(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value.trim());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private void runSync(final Runnable runnable) {
        if (plugin == null || !plugin.isEnabled()) {
            return;
        }
        lib.getPlatform().getScheduler().runSync(new Runnable() {
            @Override
            public void run() {
                if (plugin.isEnabled()) {
                    runnable.run();
                }
            }
        });
    }
}
