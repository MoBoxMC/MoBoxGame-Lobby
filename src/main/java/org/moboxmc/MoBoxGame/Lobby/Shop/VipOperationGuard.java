package org.moboxmc.MoBoxGame.Lobby.Shop;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 同一玩家的 VIP 购买与切换互斥锁。
 */
public final class VipOperationGuard {
    public static final String PURCHASE = "PURCHASE";
    public static final String SWITCH = "SWITCH";

    private final ConcurrentHashMap<UUID,String> activeOperations;

    public VipOperationGuard() {
        this.activeOperations = new ConcurrentHashMap<UUID,String>();
    }

    public boolean tryStart(UUID playerId, String operation) {
        if (playerId == null || operation == null || operation.trim().isEmpty()) {
            return false;
        }
        return activeOperations.putIfAbsent(playerId,operation.trim()) == null;
    }

    public String getOperation(UUID playerId) {
        return playerId == null ? null : activeOperations.get(playerId);
    }

    public boolean isBusy(UUID playerId) {
        return playerId != null && activeOperations.containsKey(playerId);
    }

    public void finish(UUID playerId, String operation) {
        if (playerId != null && operation != null) {
            activeOperations.remove(playerId,operation.trim());
        }
    }

    public void clear() {
        activeOperations.clear();
    }
}