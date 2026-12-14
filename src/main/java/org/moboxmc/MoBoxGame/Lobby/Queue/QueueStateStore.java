package org.moboxmc.MoBoxGame.Lobby.Queue;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅本地队列状态存储。
 *
 * PENDING 表示请求已发出但尚未得到 Proxy 的 QUEUED 确认；
 * 只有 QUEUED 状态才会进入 entries。
 */
public final class QueueStateStore {
    private final Map<UUID,QueueEntry> entries;
    private final Map<UUID,PendingQueueRequest> pending;

    public QueueStateStore() {
        this.entries = new ConcurrentHashMap<UUID,QueueEntry>();
        this.pending = new ConcurrentHashMap<UUID,PendingQueueRequest>();
    }

    public QueueEntry getEntry(UUID playerUuid) {
        return playerUuid == null ? null : entries.get(playerUuid);
    }

    public void putEntry(UUID playerUuid, QueueEntry entry) {
        if (playerUuid != null && entry != null) {
            entries.put(playerUuid,entry);
            pending.remove(playerUuid);
        }
    }

    public QueueEntry removeEntry(UUID playerUuid) {
        return playerUuid == null ? null : entries.remove(playerUuid);
    }

    public PendingQueueRequest getPending(UUID playerUuid) {
        return playerUuid == null ? null : pending.get(playerUuid);
    }

    public void beginPending(UUID playerUuid, String gameId) {
        if (playerUuid != null && gameId != null && !gameId.trim().isEmpty()) {
            pending.put(playerUuid,new PendingQueueRequest(gameId,System.currentTimeMillis()));
        }
    }

    public PendingQueueRequest removePending(UUID playerUuid) {
        return playerUuid == null ? null : pending.remove(playerUuid);
    }

    /**
     * 以 Proxy 的 QUEUED 结果建立或刷新有效队列，并清除 PENDING。
     */
    public QueueEntry confirmQueued(UUID playerUuid, String gameId, int position, long estimatedWaitMillis) {
        if (playerUuid == null || gameId == null || gameId.trim().isEmpty()) {
            return null;
        }
        QueueEntry entry = entries.get(playerUuid);
        if (entry == null || !gameId.equals(entry.getGameId())) {
            entry = new QueueEntry(gameId,"QUEUED");
            entries.put(playerUuid,entry);
        }
        entry.setStatus("QUEUED");
        entry.setPosition(position);
        entry.setEstimatedWaitMillis(estimatedWaitMillis);
        pending.remove(playerUuid);
        return entry;
    }

    /**
     * 更新已确认队列的非 QUEUED 状态。
     */
    public QueueEntry updateEntryStatus(UUID playerUuid, String gameId, String status,
                                        int position, long estimatedWaitMillis) {
        if (playerUuid == null) {
            return null;
        }
        QueueEntry entry = entries.get(playerUuid);
        if (entry == null || (gameId != null && !gameId.trim().isEmpty()
                && !gameId.equals(entry.getGameId()))) {
            return null;
        }
        entry.setStatus(status);
        entry.setPosition(position);
        entry.setEstimatedWaitMillis(estimatedWaitMillis);
        return entry;
    }

    public boolean hasEntry(UUID playerUuid) {
        return getEntry(playerUuid) != null;
    }

    public boolean hasPending(UUID playerUuid) {
        return getPending(playerUuid) != null;
    }

    public boolean hasAny(UUID playerUuid) {
        return hasEntry(playerUuid) || hasPending(playerUuid);
    }

    public void clear(UUID playerUuid) {
        if (playerUuid != null) {
            entries.remove(playerUuid);
            pending.remove(playerUuid);
        }
    }

    public int entryCount() {
        return entries.size();
    }

    public int pendingCount() {
        return pending.size();
    }

    public Map<UUID,QueueEntry> entries() {
        return entries;
    }
}
