package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * VIP 页面渲染所需的只读快照。
 *
 * 余额、当前生效等级、各档剩余时长与切换冷却均在构建快照时确定。
 */
public final class VipShopSnapshot {
    private final boolean pointsAvailable;
    private final String balanceText;
    private final boolean vipAvailable;
    private final String vipUnavailableText;
    private final LobbyVipData current;
    private final String currentLabel;
    private final Map<Integer,Long> remainingByLevel;
    private final Map<Integer,String> remainingTextByLevel;
    private final String grantsText;
    private final long cooldownRemainingMillis;
    private final String cooldownText;
    private final boolean purchasing;
    private final boolean switching;

    public VipShopSnapshot(boolean pointsAvailable, String balanceText,
                           boolean vipAvailable, String vipUnavailableText,
                           LobbyVipData current, String currentLabel,
                           Map<Integer,Long> remainingByLevel,
                           Map<Integer,String> remainingTextByLevel,
                           String grantsText, long cooldownRemainingMillis,
                           String cooldownText, boolean purchasing, boolean switching) {
        this.pointsAvailable = pointsAvailable;
        this.balanceText = balanceText == null ? "" : balanceText;
        this.vipAvailable = vipAvailable;
        this.vipUnavailableText = vipUnavailableText == null ? "" : vipUnavailableText;
        this.current = current == null ? LobbyVipData.empty() : current;
        this.currentLabel = currentLabel == null ? "" : currentLabel;
        this.remainingByLevel = remainingByLevel == null
                ? Collections.<Integer,Long>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<Integer,Long>(remainingByLevel));
        this.remainingTextByLevel = remainingTextByLevel == null
                ? Collections.<Integer,String>emptyMap()
                : Collections.unmodifiableMap(new LinkedHashMap<Integer,String>(remainingTextByLevel));
        this.grantsText = grantsText == null ? "" : grantsText;
        this.cooldownRemainingMillis = Math.max(0L,cooldownRemainingMillis);
        this.cooldownText = cooldownText == null ? "" : cooldownText;
        this.purchasing = purchasing;
        this.switching = switching;
    }

    public boolean isPointsAvailable() {
        return pointsAvailable;
    }

    public String getBalanceText() {
        return balanceText;
    }

    public boolean isVipAvailable() {
        return vipAvailable;
    }

    public String getVipUnavailableText() {
        return vipUnavailableText;
    }

    public LobbyVipData getCurrent() {
        return current;
    }

    public String getCurrentLabel() {
        return currentLabel;
    }

    public long getRemainingMillis(int level) {
        Long value = remainingByLevel.get(Integer.valueOf(level));
        return value == null ? 0L : value.longValue();
    }

    public Map<Integer,Long> getRemainingByLevel() {
        return remainingByLevel;
    }

    public String getRemainingText(int level) {
        return remainingTextByLevel.get(Integer.valueOf(level));
    }

    public Map<Integer,String> getRemainingTextByLevel() {
        return remainingTextByLevel;
    }

    public String getGrantsText() {
        return grantsText;
    }

    public long getCooldownRemainingMillis() {
        return cooldownRemainingMillis;
    }

    public String getCooldownText() {
        return cooldownText;
    }

    public boolean isPurchasing() {
        return purchasing;
    }

    public boolean isSwitching() {
        return switching;
    }

    public boolean isBusy() {
        return purchasing || switching;
    }
}