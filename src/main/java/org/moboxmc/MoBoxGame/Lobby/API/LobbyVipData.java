package org.moboxmc.MoBoxGame.Lobby.API;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 外部 VIP 插件返回的只读余额与当前生效状态。
 *
 * API 3 以各等级剩余时长和当前生效等级为核心。
 */
public final class LobbyVipData {
    private final boolean active;
    private final String label;
    private final int activeLevel;
    private final long activeRemainingMillis;
    private final Map<Integer,Long> remainingByLevel;
    private final long nextSwitchAt;

    public LobbyVipData(boolean active, String label, int activeLevel, long activeRemainingMillis,
                        Map<Integer,Long> remainingByLevel, long nextSwitchAt) {
        this.active = active;
        this.label = label == null ? "" : label;
        this.activeLevel = active ? Math.max(0,activeLevel) : 0;
        this.activeRemainingMillis = active ? Math.max(0L,activeRemainingMillis) : 0L;
        Map<Integer,Long> copy = new LinkedHashMap<Integer,Long>();
        if (remainingByLevel != null) {
            for (Map.Entry<Integer,Long> entry : remainingByLevel.entrySet()) {
                if (entry.getKey() != null && entry.getKey().intValue() > 0
                        && entry.getValue() != null && entry.getValue().longValue() > 0L) {
                    copy.put(entry.getKey(),entry.getValue());
                }
            }
        }
        if (this.activeLevel > 0 && this.activeRemainingMillis > 0L
                && !copy.containsKey(Integer.valueOf(this.activeLevel))) {
            copy.put(Integer.valueOf(this.activeLevel),Long.valueOf(this.activeRemainingMillis));
        }
        this.remainingByLevel = Collections.unmodifiableMap(copy);
        this.nextSwitchAt = Math.max(0L,nextSwitchAt);
    }

    public LobbyVipData(boolean active, String label, int activeLevel, long activeRemainingMillis) {
        this(active,label,activeLevel,activeRemainingMillis,
                active && activeLevel > 0 && activeRemainingMillis > 0L
                        ? Collections.singletonMap(Integer.valueOf(activeLevel),Long.valueOf(activeRemainingMillis))
                        : Collections.<Integer,Long>emptyMap(),0L);
    }

    public static LobbyVipData empty() {
        return new LobbyVipData(false,"",0,0L,Collections.<Integer,Long>emptyMap(),0L);
    }

    public boolean isActive() {
        return active;
    }

    public String getLabel() {
        return label;
    }

    public int getActiveLevel() {
        return activeLevel;
    }

    /**
     * 兼容旧调用方的等级别名。
     */
    public int getVipLevel() {
        return activeLevel;
    }

    public long getActiveRemainingMillis() {
        return activeRemainingMillis;
    }

    public long getRemainingMillis(int level) {
        Long remaining = remainingByLevel.get(Integer.valueOf(level));
        return remaining == null ? 0L : remaining.longValue();
    }

    public Map<Integer,Long> getRemainingByLevel() {
        return remainingByLevel;
    }

    public long getNextSwitchAt() {
        return nextSwitchAt;
    }

    public long getCooldownRemainingMillis(long now) {
        if (nextSwitchAt <= 0L || now >= nextSwitchAt) {
            return 0L;
        }
        return nextSwitchAt - now;
    }
}