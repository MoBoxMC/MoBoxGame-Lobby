package org.moboxmc.MoBoxGame.Lobby.Queue;

/**
 * 玩家本地排队状态。
 *
 * 最终队列位置以 Proxy 返回的 QUEUE_STATUS 为准。
 */
public final class QueueEntry {
    private final String gameId;
    private final long joinedAt;
    private String status;
    private int position;
    private long estimatedWaitMillis;
    private long lastUpdateAt;

    public QueueEntry(String gameId, String status) {
        this.gameId = gameId;
        this.status = status;
        this.joinedAt = System.currentTimeMillis();
        this.position = -1;
        this.estimatedWaitMillis = 0L;
        this.lastUpdateAt = this.joinedAt;
    }

    public String getGameId() {
        return gameId;
    }

    public long getJoinedAt() {
        return joinedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status == null ? "UNKNOWN" : status;
        this.lastUpdateAt = System.currentTimeMillis();
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
        this.lastUpdateAt = System.currentTimeMillis();
    }

    public long getEstimatedWaitMillis() {
        return estimatedWaitMillis;
    }

    public void setEstimatedWaitMillis(long estimatedWaitMillis) {
        this.estimatedWaitMillis = estimatedWaitMillis;
        this.lastUpdateAt = System.currentTimeMillis();
    }

    public long getLastUpdateAt() {
        return lastUpdateAt;
    }
}
