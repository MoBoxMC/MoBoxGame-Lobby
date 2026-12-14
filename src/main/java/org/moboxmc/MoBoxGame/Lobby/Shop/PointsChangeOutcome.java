package org.moboxmc.MoBoxGame.Lobby.Shop;

/**
 * 点券 API 写操作结果的大厅视图。
 */
public final class PointsChangeOutcome {
    private final String status;
    private final long balanceAfter;
    private final long appliedAmount;

    public PointsChangeOutcome(String status, long balanceAfter, long appliedAmount) {
        this.status = status == null ? "UNKNOWN" : status;
        this.balanceAfter = balanceAfter;
        this.appliedAmount = appliedAmount;
    }

    public String getStatus() { return status; }
    public long getBalanceAfter() { return balanceAfter; }
    public long getAppliedAmount() { return appliedAmount; }
    public boolean isApplied() { return "APPLIED".equals(status); }
    public boolean isDuplicate() { return "DUPLICATE".equals(status); }
    public boolean isInsufficientBalance() { return "INSUFFICIENT_BALANCE".equals(status); }
}
