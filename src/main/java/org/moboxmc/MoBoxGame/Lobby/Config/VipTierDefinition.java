package org.moboxmc.MoBoxGame.Lobby.Config;

/**
 * 大厅 VIP 页面中的单个可购买档位。
 */
public final class VipTierDefinition {
    private final int level;
    private final String id;
    private final long pricePoints;
    private final LobbyMenuItem item;

    public VipTierDefinition(int level, String id, long pricePoints, LobbyMenuItem item) {
        this.level = level;
        this.id = id;
        this.pricePoints = pricePoints;
        this.item = item;
    }

    public int getLevel() { return level; }
    public String getId() { return id; }
    public long getPricePoints() { return pricePoints; }
    public LobbyMenuItem getItem() { return item; }
}
