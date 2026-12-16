package org.moboxmc.MoBoxGame.Lobby.API;

/**
 * 单个 VIP 等级余额的大厅视图。
 *
 * API 3 使用 remainingMillis 表示等级剩余时长，不使用绝对时间。
 */
public final class LobbyVipGrant {
    private final int level;
    private final long remainingMillis;
    private final String source;

    public LobbyVipGrant(int level, long remainingMillis, String source) {
        this.level = level;
        this.remainingMillis = Math.max(0L,remainingMillis);
        this.source = source == null ? "" : source;
    }

    public int getLevel() {
        return level;
    }

    public long getRemainingMillis() {
        return remainingMillis;
    }

    public String getSource() {
        return source;
    }

    public boolean isActive() {
        return level > 0 && remainingMillis > 0L;
    }
}