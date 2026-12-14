package org.moboxmc.MoBoxGame.Lobby.Shop;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * VIP 购买事务编排：先扣点券，成功后授予 VIP；授予失败时使用独立幂等键退款。
 */
public final class VipPurchaseProcessor {
    private static final String SOURCE = "MoBoxGame-Lobby";
    private static final String OPERATOR = "lobby-vip-shop";

    private VipPurchaseProcessor() {
    }

    public static CompletableFuture<VipPurchaseResult> purchase(final PointsGateway points,
                                                               final VipGateway vip,
                                                               final UUID playerId,
                                                               final String playerName,
                                                               final int level,
                                                               final long pricePoints,
                                                               final long durationMillis) {
        final String deductKey = transactionKey("buy",playerId);
        final String refundKey = transactionKey("refund",playerId);
        final CompletableFuture<VipPurchaseResult> result = new CompletableFuture<VipPurchaseResult>();
        if (points == null || vip == null || playerId == null || pricePoints <= 0L
                || durationMillis <= 0L) {
            result.complete(new VipPurchaseResult(VipPurchaseStatus.DEDUCT_FAILED,
                    deductKey,refundKey,-1L,"invalid purchase request"));
            return result;
        }
        points.deduct(playerId,playerName,pricePoints,deductKey,"购买 VIP 等级 " + level,SOURCE)
                .whenComplete((deductOutcome,deductError) -> {
                    if (deductError != null || deductOutcome == null) {
                        result.complete(new VipPurchaseResult(VipPurchaseStatus.DEDUCT_FAILED,
                                deductKey,refundKey,-1L,errorText(deductError)));
                        return;
                    }
                    if (deductOutcome.isInsufficientBalance()) {
                        result.complete(new VipPurchaseResult(VipPurchaseStatus.INSUFFICIENT_BALANCE,
                                deductKey,refundKey,deductOutcome.getBalanceAfter(),"insufficient balance"));
                        return;
                    }
                    if (!deductOutcome.isApplied()) {
                        result.complete(new VipPurchaseResult(VipPurchaseStatus.DEDUCT_FAILED,
                                deductKey,refundKey,deductOutcome.getBalanceAfter(),
                                "deduct status " + deductOutcome.getStatus()));
                        return;
                    }
                    CompletableFuture<VipGrantOutcome> grantFuture =
                            vip.grant(playerId,playerName,level,durationMillis,SOURCE,OPERATOR);
                    if (grantFuture == null) {
                        grantFuture = new CompletableFuture<VipGrantOutcome>();
                        grantFuture.completeExceptionally(new IllegalStateException("VIP grant returned null future"));
                    }
                    grantFuture.whenComplete((grantOutcome,grantError) -> {
                                if (grantError == null && grantOutcome != null && grantOutcome.isSuccess()) {
                                    result.complete(new VipPurchaseResult(VipPurchaseStatus.SUCCESS,
                                            deductKey,refundKey,deductOutcome.getBalanceAfter(),""));
                                    return;
                                }
                                points.add(playerId,playerName,pricePoints,refundKey,
                                                "VIP 授予失败退款，原扣除键：" + deductKey,SOURCE)
                                        .whenComplete((refundOutcome,refundError) -> {
                                            if (refundError == null && refundOutcome != null
                                                    && (refundOutcome.isApplied() || refundOutcome.isDuplicate())) {
                                                result.complete(new VipPurchaseResult(
                                                        VipPurchaseStatus.GRANT_FAILED_REFUNDED,
                                                        deductKey,refundKey,refundOutcome.getBalanceAfter(),
                                                        grantError == null ? "" : errorText(grantError)));
                                            } else {
                                                result.complete(new VipPurchaseResult(
                                                        VipPurchaseStatus.GRANT_FAILED_REFUND_FAILED,
                                                        deductKey,refundKey,-1L,
                                                        refundError == null ? "refund not applied" : errorText(refundError)));
                                            }
                                        });
                    });
                });
        return result;
    }

    public static String transactionKey(String action, UUID playerId) {
        return "lobby-vip-" + action + "-" + compact(playerId)
                + "-" + UUID.randomUUID().toString().replace("-","");
    }

    private static String compact(UUID uuid) {
        return uuid == null ? "unknown" : uuid.toString().replace("-","");
    }

    private static String errorText(Throwable error) {
        if (error == null) {
            return "";
        }
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }
}
