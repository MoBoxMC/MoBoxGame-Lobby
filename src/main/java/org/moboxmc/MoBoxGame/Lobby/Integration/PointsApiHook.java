package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.Shop.PointsChangeOutcome;
import org.moboxmc.MoBoxGame.Lobby.Shop.PointsGateway;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * MoBoxGame-Points 可选适配器，通过反射调用公开 PointsApi。
 */
public final class PointsApiHook implements PointsGateway {
    private final Object api;
    private final LibLogger logger;
    private final Method isReadyMethod;
    private final Method getBalanceMethod;
    private final Method formatPointsMethod;
    private final Method deductMethod;
    private final Method addMethod;

    public PointsApiHook(Object api, LibLogger logger) {
        if (api == null) {
            throw new IllegalArgumentException("Points API 不能为空");
        }
        try {
            this.isReadyMethod = api.getClass().getMethod("isReady");
            this.getBalanceMethod = api.getClass().getMethod("getBalance",UUID.class);
            this.formatPointsMethod = api.getClass().getMethod("formatPoints",long.class);
            this.deductMethod = api.getClass().getMethod("deduct",UUID.class,String.class,long.class,
                    String.class,String.class,String.class);
            this.addMethod = api.getClass().getMethod("add",UUID.class,String.class,long.class,
                    String.class,String.class,String.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("MoBoxGame-Points API 方法不匹配",e);
        }
        this.api = api;
        this.logger = logger;
    }

    public boolean isReady() {
        try {
            Object value = isReadyMethod.invoke(api);
            return value instanceof Boolean && ((Boolean) value).booleanValue();
        } catch (InvocationTargetException e) {
            logError("大厅读取 Points API 就绪状态失败",e.getCause() == null ? e : e.getCause());
            return false;
        } catch (IllegalAccessException e) {
            logError("大厅访问 Points API 就绪状态被拒绝",e);
            return false;
        } catch (RuntimeException e) {
            logError("大厅读取 Points API 就绪状态异常",e);
            return false;
        }
    }

    public long getBalance(UUID playerId) {
        if (playerId == null) {
            return 0L;
        }
        try {
            Object value = getBalanceMethod.invoke(api,playerId);
            return value instanceof Number ? ((Number) value).longValue() : 0L;
        } catch (InvocationTargetException e) {
            logError("大厅读取点券余额失败：" + playerId,e.getCause() == null ? e : e.getCause());
            return 0L;
        } catch (IllegalAccessException e) {
            logError("大厅访问 Points API 余额被拒绝：" + playerId,e);
            return 0L;
        } catch (RuntimeException e) {
            logError("大厅读取点券余额异常：" + playerId,e);
            return 0L;
        }
    }

    public String formatPoints(long points) {
        try {
            Object value = formatPointsMethod.invoke(api,Long.valueOf(points));
            return value == null ? String.valueOf(points) : String.valueOf(value);
        } catch (InvocationTargetException e) {
            logError("大厅格式化点券失败",e.getCause() == null ? e : e.getCause());
            return String.valueOf(points);
        } catch (IllegalAccessException e) {
            logError("大厅访问 Points API 格式化方法被拒绝",e);
            return String.valueOf(points);
        }
    }

    @Override
    public CompletableFuture<PointsChangeOutcome> deduct(UUID playerId, String playerName, long amount,
                                                         String transactionKey, String reason, String source) {
        return invokeChange(deductMethod,playerId,playerName,amount,transactionKey,reason,source);
    }

    @Override
    public CompletableFuture<PointsChangeOutcome> add(UUID playerId, String playerName, long amount,
                                                       String transactionKey, String reason, String source) {
        return invokeChange(addMethod,playerId,playerName,amount,transactionKey,reason,source);
    }

    private CompletableFuture<PointsChangeOutcome> invokeChange(Method method, UUID playerId, String playerName,
                                                                 long amount, String transactionKey,
                                                                 String reason, String source) {
        try {
            Object future = method.invoke(api,playerId,playerName,Long.valueOf(amount),transactionKey,reason,source);
            if (!(future instanceof CompletableFuture)) {
                return failedFuture(new IllegalStateException("Points API 未返回 CompletableFuture"));
            }
            return ((CompletableFuture<?>) future).thenApply(new Function<Object,PointsChangeOutcome>() {
                @Override
                public PointsChangeOutcome apply(Object value) {
                    return toOutcome(value);
                }
            });
        } catch (InvocationTargetException e) {
            return failedFuture(e.getCause() == null ? e : e.getCause());
        } catch (IllegalAccessException e) {
            return failedFuture(e);
        } catch (RuntimeException e) {
            return failedFuture(e);
        }
    }

    private PointsChangeOutcome toOutcome(Object value) {
        if (value == null) {
            return new PointsChangeOutcome("UNKNOWN",-1L,0L);
        }
        String status = "UNKNOWN";
        long balanceAfter = -1L;
        long appliedAmount = 0L;
        try {
            Object statusValue = value.getClass().getMethod("getStatus").invoke(value);
            if (statusValue instanceof Enum) {
                status = ((Enum<?>) statusValue).name();
            } else if (statusValue != null) {
                status = String.valueOf(statusValue);
            }
            Object accountValue = value.getClass().getMethod("getAccountAfter").invoke(value);
            if (accountValue != null) {
                Object balanceValue = accountValue.getClass().getMethod("getBalance").invoke(accountValue);
                if (balanceValue instanceof Number) {
                    balanceAfter = ((Number) balanceValue).longValue();
                }
            }
            Object appliedValue = value.getClass().getMethod("getAppliedAmount").invoke(value);
            if (appliedValue instanceof Number) {
                appliedAmount = ((Number) appliedValue).longValue();
            }
        } catch (ReflectiveOperationException e) {
            logError("大厅解析点券操作结果失败",e);
        }
        return new PointsChangeOutcome(status,balanceAfter,appliedAmount);
    }

    private CompletableFuture<PointsChangeOutcome> failedFuture(Throwable error) {
        CompletableFuture<PointsChangeOutcome> future = new CompletableFuture<PointsChangeOutcome>();
        future.completeExceptionally(error);
        return future;
    }

    private void logError(String message, Throwable error) {
        if (logger != null) {
            logger.error(message,error);
        }
    }
}
