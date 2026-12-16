package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;

/**
 * VIP API 3 切换操作的大厅视图。
 */
public final class VipSwitchOutcome {
    private final boolean success;
    private final String code;
    private final long cooldownRemainingMillis;
    private final LobbyVipData status;

    public VipSwitchOutcome(boolean success, String code, long cooldownRemainingMillis,
                            LobbyVipData status) {
        this.success = success;
        this.code = code == null || code.trim().isEmpty() ? "UNKNOWN" : code.trim();
        this.cooldownRemainingMillis = Math.max(0L,cooldownRemainingMillis);
        this.status = status;
    }

    public static VipSwitchOutcome success(LobbyVipData status, long cooldownRemainingMillis) {
        return new VipSwitchOutcome(true,"SUCCESS",cooldownRemainingMillis,status);
    }

    public static VipSwitchOutcome failure(String code) {
        return new VipSwitchOutcome(false,code,0L,null);
    }

    public static VipSwitchOutcome failure(String code, long cooldownRemainingMillis,
                                           LobbyVipData status) {
        return new VipSwitchOutcome(false,code,cooldownRemainingMillis,status);
    }

    public boolean isSuccess() {
        return success;
    }

    public String getCode() {
        return code;
    }

    public long getCooldownRemainingMillis() {
        return cooldownRemainingMillis;
    }

    public LobbyVipData getStatus() {
        return status;
    }
}