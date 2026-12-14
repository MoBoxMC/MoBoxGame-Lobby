package org.moboxmc.MoBoxGame.Lobby.Shop;

/**
 * VIP 购买异步流程的最终状态。
 */
public enum VipPurchaseStatus {
    SUCCESS,
    INSUFFICIENT_BALANCE,
    DEDUCT_FAILED,
    GRANT_FAILED_REFUNDED,
    GRANT_FAILED_REFUND_FAILED
}
