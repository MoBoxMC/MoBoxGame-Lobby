package org.moboxmc.MoBoxGame.Lobby.Shop;

/**
 * VIP 购买事务结果。
 */
public final class VipPurchaseResult {
    private final VipPurchaseStatus status;
    private final String deductKey;
    private final String refundKey;
    private final long balanceAfter;
    private final String detail;

    public VipPurchaseResult(VipPurchaseStatus status, String deductKey, String refundKey,
                             long balanceAfter, String detail) {
        this.status = status;
        this.deductKey = deductKey;
        this.refundKey = refundKey;
        this.balanceAfter = balanceAfter;
        this.detail = detail == null ? "" : detail;
    }

    public VipPurchaseStatus getStatus() { return status; }
    public String getDeductKey() { return deductKey; }
    public String getRefundKey() { return refundKey; }
    public long getBalanceAfter() { return balanceAfter; }
    public String getDetail() { return detail; }
}
