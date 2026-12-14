package org.moboxmc.MoBoxGame.Lobby.Network;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.NetworkMessage;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.Payload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.QueueJoinPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.QueueLeavePayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.QueueStatusPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.ReturnToLobbyPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListRequestPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomReservePayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.ProtocolException;

import java.util.Map;

/**
 * 大厅 -> Proxy 的统一网络消息发送入口。
 */
public final class NetworkService {
    private final LibApi lib;
    private final String serverId;

    public NetworkService(LibApi lib, String serverId) {
        this.lib = lib;
        this.serverId = serverId;
    }

    public boolean sendQueueJoin(Player player, String gameId, boolean vip) {
        QueueJoinPayload payload = new QueueJoinPayload();
        payload.setPlayerUuid(player.getUniqueId());
        payload.setGameId(gameId);
        payload.setVip(vip);
        payload.setRequestAt(System.currentTimeMillis());
        return send(player,MessageType.QUEUE_JOIN,payload,null);
    }

    public boolean sendQueueLeave(Player player, String gameId) {
        QueueLeavePayload payload = new QueueLeavePayload();
        payload.setPlayerUuid(player.getUniqueId());
        payload.setGameId(gameId);
        return send(player,MessageType.QUEUE_LEAVE,payload,null);
    }

    /**
     * 请求 Proxy 返回玩家的权威排队状态。
     *
     * 玩家 UUID 为必填字段；Proxy 会据此返回 QUEUED/NOT_QUEUED、真实游戏、位置和预计等待。
     */
    public boolean requestQueueStatus(Player player, String gameId) {
        QueueStatusPayload payload = new QueueStatusPayload();
        payload.setPlayerUuid(player.getUniqueId());
        payload.setGameId(gameId);
        return send(player,MessageType.QUEUE_STATUS,payload,null);
    }

    public boolean requestRoomList(Player player, String gameId) {
        RoomListRequestPayload payload = new RoomListRequestPayload();
        payload.setGameId(gameId);
        return send(player,MessageType.ROOM_LIST_REQUEST,payload,null);
    }

    public boolean sendReturnToLobby(Player player, String reason) {
        ReturnToLobbyPayload payload = new ReturnToLobbyPayload();
        payload.setPlayerUuid(player.getUniqueId());
        payload.setReason(reason);
        return send(player,MessageType.RETURN_TO_LOBBY,payload,null);
    }

    /**
     * 观战请求复用 ROOM_RESERVE，并附带 spectator=true 扩展字段。
     *
     * 该扩展不改变已有字段；Proxy 接入观战时读取 mode/spectator 即可。
     */
    public boolean sendSpectateRequest(Player player, String gameId, String roomId) {
        RoomReservePayload payload = new RoomReservePayload();
        payload.setPlayerUuid(player.getUniqueId());
        payload.setGameId(gameId);
        payload.setRoomId(roomId);
        Map<String,Object> extra = new java.util.LinkedHashMap<String,Object>();
        extra.put("spectator",Boolean.TRUE);
        extra.put("mode","spectator");
        return send(player,MessageType.ROOM_RESERVE,payload,extra);
    }

    private boolean send(Player player, MessageType type, Payload payload, Map<String,Object> extra) {
        if (player == null || !player.isOnline()) {
            return false;
        }
        NetworkMessage message = NetworkMessage.create(type,serverId,"proxy");
        try {
            Map<String,Object> encoded = lib.getPayloadCodec().encode(payload);
            if (encoded == null) {
                encoded = new java.util.LinkedHashMap<String,Object>();
            }
            if (extra != null) {
                encoded.putAll(extra);
            }
            message.setPayload(encoded);
        } catch (ProtocolException e) {
            lib.getPlatform().getLogger().error("大厅跨服载荷编码失败：" + type,e);
            return false;
        }
        boolean sent = lib.getMessageBus().sendToProxy(player.getUniqueId(),message);
        if (!sent) {
            lib.getPlatform().getLogger().warn("大厅跨服消息发送失败：" + type + " / " + player.getName());
        }
        return sent;
    }
}
