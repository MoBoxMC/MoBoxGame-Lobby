package org.moboxmc.MoBoxGame.Lobby.API;

/**
 * 外部 VIP 插件返回的只读会员数据。
 */
public final class LobbyVipData {
    private final boolean active;
    private final String label;
    private final int vipLevel;
    private final long expiresAt;

    public LobbyVipData(boolean active, String label, int vipLevel, long expiresAt) {
        this.active = active;
        this.label = label;
        this.vipLevel = vipLevel;
        this.expiresAt = expiresAt;
    }

    public boolean isActive() {
        return active;
    }

    public String getLabel() {
        return label;
    }

    public int getVipLevel() {
        return vipLevel;
    }

    public long getExpiresAt() {
        return expiresAt;
    }
}
