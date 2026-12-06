package org.moboxmc.MoBoxGame.Lobby.Room;

import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomSummary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proxy 房间快照缓存。
 *
 * 房间状态的权威来源始终是 Proxy，本缓存只用于大厅 UI 展示。
 */
public final class RoomCache {
    private final Map<String,RoomListSnapshotPayload> snapshots;

    public RoomCache() {
        this.snapshots = new ConcurrentHashMap<String,RoomListSnapshotPayload>();
    }

    public void update(RoomListSnapshotPayload snapshot) {
        if (snapshot == null || snapshot.getGameId() == null || snapshot.getGameId().trim().isEmpty()) {
            return;
        }
        this.snapshots.put(snapshot.getGameId(),snapshot);
    }

    public RoomListSnapshotPayload getSnapshot(String gameId) {
        return gameId == null ? null : this.snapshots.get(gameId);
    }

    public List<RoomSummary> getRooms(String gameId) {
        RoomListSnapshotPayload snapshot = getSnapshot(gameId);
        if (snapshot == null || snapshot.getRooms() == null) {
            return new ArrayList<RoomSummary>();
        }
        return new ArrayList<RoomSummary>(snapshot.getRooms());
    }

    public List<RoomSummary> getAllRooms() {
        List<RoomSummary> result = new ArrayList<RoomSummary>();
        for (RoomListSnapshotPayload snapshot : snapshots.values()) {
            if (snapshot.getRooms() != null) {
                result.addAll(snapshot.getRooms());
            }
        }
        return result;
    }

    public int countRooms(String gameId) {
        return getRooms(gameId).size();
    }

    public int countJoinable(String gameId) {
        int count = 0;
        for (RoomSummary room : getRooms(gameId)) {
            if (room.isJoinable()) {
                count++;
            }
        }
        return count;
    }

    public int countAllRooms() {
        return getAllRooms().size();
    }

    public RoomSummary findRoom(String gameId, String roomId) {
        if (roomId == null) {
            return null;
        }
        for (RoomSummary room : getRooms(gameId)) {
            if (roomId.equals(room.getRoomId())) {
                return room;
            }
        }
        return null;
    }

    public Map<String,RoomListSnapshotPayload> snapshots() {
        return Collections.unmodifiableMap(snapshots);
    }

    public void clear() {
        this.snapshots.clear();
    }
}
