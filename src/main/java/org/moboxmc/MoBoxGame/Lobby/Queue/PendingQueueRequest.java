package org.moboxmc.MoBoxGame.Lobby.Queue;

/**
 * 已发送 QUEUE_JOIN、等待 Proxy 状态确认的临时请求。
 */
public final class PendingQueueRequest {
    private final String gameId;
    private final long requestedAt;

    public PendingQueueRequest(String gameId, long requestedAt) {
        this.gameId = gameId;
        this.requestedAt = requestedAt;
    }

    public String getGameId() {
        return gameId;
    }

    public long getRequestedAt() {
        return requestedAt;
    }
}
