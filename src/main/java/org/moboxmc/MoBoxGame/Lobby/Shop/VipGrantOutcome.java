package org.moboxmc.MoBoxGame.Lobby.Shop;

/**
 * VIP API 授予结果的大厅视图。
 */
public final class VipGrantOutcome {
    private final boolean success;
    private final String code;

    public VipGrantOutcome(boolean success, String code) {
        this.success = success;
        this.code = code == null ? "UNKNOWN" : code;
    }

    public boolean isSuccess() { return success; }
    public String getCode() { return code; }
}
