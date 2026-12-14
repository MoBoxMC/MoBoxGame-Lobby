package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipGrant;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipProvider;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipGateway;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipGrantOutcome;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * MoBoxGame-VIP 可选适配器。
 *
 * VipApi#getStatus(UUID) 和 getActiveGrants(UUID) 读取 VIP 插件内存缓存；
 * 写操作通过 VipApi#grant 反射调用，避免 Lobby 在 VIP 插件未安装时加载其 API 类失败。
 */
public final class VipApiHook implements LobbyVipProvider, VipGateway {
    private final Object api;
    private final Method getStatusMethod;
    private final Method getStatusLevelMethod;
    private final Method getStatusExpiresAtMethod;
    private final Method getLevelDefinitionMethod;
    private final Method getDisplayNameMethod;
    private final Method getActiveGrantsMethod;
    private final Method grantMethod;
    private final LibLogger logger;
    private final String fallbackLabel;

    public VipApiHook(Object api, LibLogger logger, String fallbackLabel) {
        if (api == null) {
            throw new IllegalArgumentException("VIP API 不能为空");
        }
        try {
            this.getStatusMethod = api.getClass().getMethod("getStatus",UUID.class);
            Class<?> statusClass = this.getStatusMethod.getReturnType();
            this.getStatusLevelMethod = statusClass.getMethod("getLevel");
            this.getStatusExpiresAtMethod = statusClass.getMethod("getExpiresAt");

            Method levelLookup;
            Method displayName = null;
            try {
                levelLookup = api.getClass().getMethod("getLevel",int.class);
                displayName = levelLookup.getReturnType().getMethod("getDisplayName");
            } catch (NoSuchMethodException ignored) {
                levelLookup = null;
            }
            this.getLevelDefinitionMethod = levelLookup;
            this.getDisplayNameMethod = displayName;

            Method grantsLookup;
            try {
                grantsLookup = api.getClass().getMethod("getActiveGrants",UUID.class);
            } catch (NoSuchMethodException ignored) {
                grantsLookup = null;
            }
            this.getActiveGrantsMethod = grantsLookup;

            Method grantLookup;
            try {
                grantLookup = api.getClass().getMethod("grant",UUID.class,String.class,int.class,long.class,
                        String.class,String.class);
            } catch (NoSuchMethodException ignored) {
                grantLookup = null;
            }
            this.grantMethod = grantLookup;
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("MoBoxGame-VIP API 方法不匹配",e);
        }
        this.api = api;
        this.logger = logger;
        this.fallbackLabel = fallbackLabel == null || fallbackLabel.trim().isEmpty()
                ? "VIP"
                : fallbackLabel.trim();
    }

    @Override
    public LobbyVipData getVipData(UUID playerUuid, String playerName) {
        if (playerUuid == null) {
            return new LobbyVipData(false,"",0,0L);
        }
        try {
            Object status = getStatusMethod.invoke(api,playerUuid);
            if (status == null) {
                return new LobbyVipData(false,"",0,0L);
            }
            Object levelValue = getStatusLevelMethod.invoke(status);
            Object expiresValue = getStatusExpiresAtMethod.invoke(status);
            int level = levelValue instanceof Number ? ((Number) levelValue).intValue() : 0;
            long expiresAt = expiresValue instanceof Number ? ((Number) expiresValue).longValue() : 0L;
            boolean active = level > 0 && expiresAt > System.currentTimeMillis();
            String label = active ? resolveLabel(level) : "";
            return new LobbyVipData(active,label,level,expiresAt);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logError("大厅读取 VIP 状态失败：" + playerUuid,cause);
            return null;
        } catch (IllegalAccessException e) {
            logError("大厅访问 VIP API 被拒绝：" + playerUuid,e);
            return null;
        } catch (RuntimeException e) {
            logError("大厅读取 VIP 状态异常：" + playerUuid,e);
            return null;
        }
    }

    /**
     * 读取全部有效授予；旧版 VIP API 或读取异常时返回 null。
     */
    public List<LobbyVipGrant> getActiveGrants(UUID playerUuid) {
        if (playerUuid == null || getActiveGrantsMethod == null) {
            return null;
        }
        try {
            Object raw = getActiveGrantsMethod.invoke(api,playerUuid);
            if (!(raw instanceof List)) {
                return null;
            }
            List<?> source = (List<?>) raw;
            List<LobbyVipGrant> result = new ArrayList<LobbyVipGrant>(source.size());
            for (int i = 0; i < source.size(); i++) {
                Object item = source.get(i);
                if (item == null) {
                    continue;
                }
                int level = readInt(item,"getLevel");
                long expiresAt = readLong(item,"getExpiresAt");
                String grantSource = readString(item,"getSource");
                result.add(new LobbyVipGrant(level,expiresAt,grantSource));
            }
            return result;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logError("大厅读取 VIP 授予列表失败：" + playerUuid,cause);
        } catch (IllegalAccessException e) {
            logError("大厅访问 VIP 授予列表被拒绝：" + playerUuid,e);
        } catch (ReflectiveOperationException e) {
            logError("大厅解析 VIP 授予列表失败：" + playerUuid,e);
        } catch (RuntimeException e) {
            logError("大厅读取 VIP 授予列表异常：" + playerUuid,e);
        }
        return null;
    }

    public boolean isShopSupported() {
        return grantMethod != null && getActiveGrantsMethod != null;
    }

    @Override
    public CompletableFuture<VipGrantOutcome> grant(UUID playerId, String playerName, int level,
                                                    long durationMillis, String source, String operator) {
        if (grantMethod == null || playerId == null) {
            return failedGrant("UNSUPPORTED");
        }
        try {
            Object future = grantMethod.invoke(api,playerId,playerName,Integer.valueOf(level),
                    Long.valueOf(durationMillis),source,operator);
            if (!(future instanceof CompletableFuture)) {
                return failedGrant("UNSUPPORTED");
            }
            return ((CompletableFuture<?>) future).thenApply(new Function<Object,VipGrantOutcome>() {
                @Override
                public VipGrantOutcome apply(Object value) {
                    return toGrantOutcome(value);
                }
            });
        } catch (InvocationTargetException e) {
            return failedGrant(e.getCause() == null ? e : e.getCause());
        } catch (IllegalAccessException e) {
            return failedGrant(e);
        } catch (RuntimeException e) {
            return failedGrant(e);
        }
    }

    private String resolveLabel(int level) {
        if (getLevelDefinitionMethod == null || getDisplayNameMethod == null) {
            return fallbackLabel + " " + level;
        }
        try {
            Object definition = getLevelDefinitionMethod.invoke(api,level);
            if (definition == null) {
                return fallbackLabel + " " + level;
            }
            Object displayName = getDisplayNameMethod.invoke(definition);
            String value = displayName == null ? "" : String.valueOf(displayName).trim();
            return value.isEmpty() ? fallbackLabel + " " + level : value;
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logError("大厅读取 VIP 等级名称失败：" + level,cause);
            return fallbackLabel + " " + level;
        } catch (IllegalAccessException e) {
            logError("大厅访问 VIP 等级名称被拒绝：" + level,e);
            return fallbackLabel + " " + level;
        }
    }

    private VipGrantOutcome toGrantOutcome(Object value) {
        if (value == null) {
            return new VipGrantOutcome(false,"UNKNOWN");
        }
        boolean success = false;
        String code = "UNKNOWN";
        try {
            Object successValue = value.getClass().getMethod("isSuccess").invoke(value);
            success = Boolean.TRUE.equals(successValue);
            Object codeValue = value.getClass().getMethod("getCode").invoke(value);
            if (codeValue instanceof Enum) {
                code = ((Enum<?>) codeValue).name();
            } else if (codeValue != null) {
                code = String.valueOf(codeValue);
            }
        } catch (ReflectiveOperationException e) {
            logError("大厅解析 VIP 授予结果失败",e);
        }
        return new VipGrantOutcome(success,code);
    }

    private int readInt(Object target, String methodName) throws ReflectiveOperationException {
        Object value = target.getClass().getMethod(methodName).invoke(target);
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private long readLong(Object target, String methodName) throws ReflectiveOperationException {
        Object value = target.getClass().getMethod(methodName).invoke(target);
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private String readString(Object target, String methodName) throws ReflectiveOperationException {
        Object value = target.getClass().getMethod(methodName).invoke(target);
        return value == null ? "" : String.valueOf(value);
    }

    private CompletableFuture<VipGrantOutcome> failedGrant(String code) {
        CompletableFuture<VipGrantOutcome> future = new CompletableFuture<VipGrantOutcome>();
        future.complete(new VipGrantOutcome(false,code));
        return future;
    }

    private CompletableFuture<VipGrantOutcome> failedGrant(Throwable error) {
        CompletableFuture<VipGrantOutcome> future = new CompletableFuture<VipGrantOutcome>();
        future.completeExceptionally(error);
        return future;
    }

    private void logError(String message, Throwable error) {
        if (logger != null) {
            logger.error(message,error);
        }
    }
}
