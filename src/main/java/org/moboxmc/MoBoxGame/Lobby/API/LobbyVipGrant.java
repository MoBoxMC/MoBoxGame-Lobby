package org.moboxmc.MoBoxGame.Lobby.API;

/**
 * 单个有效 VIP 授予记录的大厅视图。
 */
public final class LobbyVipGrant {
    private final int level;
    private final long expiresAt;
    private final String source;

    public LobbyVipGrant(int level, long expiresAt, String source) {
        this.level = level;
        this.expiresAt = expiresAt;
        this.source = source == null ? "" : source;
    }

    public int getLevel() { return level; }
    public long getExpiresAt() { return expiresAt; }
    public String getSource() { return source; }
    public boolean isActive(long now) { return level > 0 && expiresAt > now; }
}
