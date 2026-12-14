package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipGrant;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * VIP 页面渲染所需的只读快照。
 */
public final class VipShopSnapshot {
    private final boolean pointsAvailable;
    private final String balanceText;
    private final boolean vipAvailable;
    private final LobbyVipData current;
    private final String currentLabel;
    private final String expiresText;
    private final List<LobbyVipGrant> grants;
    private final String grantsText;
    private final boolean purchasing;

    public VipShopSnapshot(boolean pointsAvailable, String balanceText, boolean vipAvailable,
                           LobbyVipData current, String currentLabel, String expiresText,
                           List<LobbyVipGrant> grants, String grantsText, boolean purchasing) {
        this.pointsAvailable = pointsAvailable;
        this.balanceText = balanceText == null ? "" : balanceText;
        this.vipAvailable = vipAvailable;
        this.current = current == null ? new LobbyVipData(false,"",0,0L) : current;
        this.currentLabel = currentLabel == null ? "" : currentLabel;
        this.expiresText = expiresText == null ? "" : expiresText;
        this.grants = grants == null
                ? Collections.<LobbyVipGrant>emptyList()
                : Collections.unmodifiableList(new ArrayList<LobbyVipGrant>(grants));
        this.grantsText = grantsText == null ? "" : grantsText;
        this.purchasing = purchasing;
    }

    public boolean isPointsAvailable() { return pointsAvailable; }
    public String getBalanceText() { return balanceText; }
    public boolean isVipAvailable() { return vipAvailable; }
    public LobbyVipData getCurrent() { return current; }
    public String getCurrentLabel() { return currentLabel; }
    public String getExpiresText() { return expiresText; }
    public List<LobbyVipGrant> getGrants() { return grants; }
    public String getGrantsText() { return grantsText; }
    public boolean isPurchasing() { return purchasing; }

    public LobbyVipGrant findActiveGrant(int level, long now) {
        for (LobbyVipGrant grant : grants) {
            if (grant.getLevel() == level && grant.isActive(now)) {
                return grant;
            }
        }
        return null;
    }
}
