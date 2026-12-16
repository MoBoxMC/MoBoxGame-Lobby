package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

/**
 * VIP 当前生效等级切换的本地预检与异步编排。
 */
public final class VipSwitchProcessor {
    public static final String CODE_SUCCESS = "SUCCESS";
    public static final String CODE_SWITCH_COOLDOWN = "SWITCH_COOLDOWN";
    public static final String CODE_TARGET_NOT_OWNED = "TARGET_NOT_OWNED";
    public static final String CODE_ALREADY_ACTIVE = "ALREADY_ACTIVE";
    public static final String CODE_API_ERROR = "API_ERROR";
    public static final String CODE_UNSUPPORTED = "UNSUPPORTED";

    private VipSwitchProcessor() {
    }

    /**
     * 返回 null 表示可以继续调用 VIP API；否则返回本地预检结果。
     */
    public static VipSwitchOutcome precheck(LobbyVipData current, int targetLevel, long now) {
        if (current == null || targetLevel <= 0) {
            return VipSwitchOutcome.failure(CODE_UNSUPPORTED);
        }
        if (current.getRemainingMillis(targetLevel) <= 0L) {
            return VipSwitchOutcome.failure(CODE_TARGET_NOT_OWNED);
        }
        if (current.isActive() && current.getActiveLevel() == targetLevel) {
            return VipSwitchOutcome.failure(CODE_ALREADY_ACTIVE);
        }
        long cooldown = current.getCooldownRemainingMillis(now);
        if (cooldown > 0L) {
            return VipSwitchOutcome.failure(CODE_SWITCH_COOLDOWN,cooldown,current);
        }
        return null;
    }

    public static CompletableFuture<VipSwitchOutcome> switchActive(VipSwitchGateway gateway,
                                                                   LobbyVipData current,
                                                                   UUID playerId,
                                                                   String playerName,
                                                                   int targetLevel,
                                                                   long now) {
        if (gateway == null || playerId == null) {
            return completedFailure(CODE_UNSUPPORTED);
        }
        VipSwitchOutcome blocked = precheck(current,targetLevel,now);
        if (blocked != null) {
            return CompletableFuture.completedFuture(blocked);
        }
        try {
            CompletableFuture<VipSwitchOutcome> future =
                    gateway.switchActive(playerId,playerName,targetLevel);
            if (future == null) {
                return completedFailure(CODE_API_ERROR);
            }
            return future.handle(new BiFunction<VipSwitchOutcome,Throwable,VipSwitchOutcome>() {
                @Override
                public VipSwitchOutcome apply(VipSwitchOutcome outcome, Throwable error) {
                    if (error != null || outcome == null) {
                        return VipSwitchOutcome.failure(CODE_API_ERROR);
                    }
                    return outcome;
                }
            });
        } catch (RuntimeException e) {
            return completedFailure(CODE_API_ERROR);
        }
    }

    private static CompletableFuture<VipSwitchOutcome> completedFailure(String code) {
        return CompletableFuture.completedFuture(VipSwitchOutcome.failure(code));
    }
}