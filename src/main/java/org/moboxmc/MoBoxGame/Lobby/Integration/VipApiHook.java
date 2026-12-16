package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipProvider;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipGateway;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipGrantOutcome;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipSwitchGateway;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipSwitchProcessor;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipSwitchOutcome;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * MoBoxGame-VIP 可选适配器。
 *
 * 新版 API 3 通过 VipStatus 的当前生效等级、各档剩余时长、切换冷却和
 * switchActive 反射调用；API 2 缺少新方法时标记为不兼容并安全降级，
 * 不读取旧版状态投影字段，也不在 VIP 插件缺失时加载其 API 类。
 */
public final class VipApiHook implements LobbyVipProvider, VipGateway, VipSwitchGateway {
    private final Object api;
    private final Method getStatusMethod;
    private final Method getStatusActiveLevelMethod;
    private final Method getStatusRemainingByLevelMethod;
    private final Method getStatusActiveRemainingMethod;
    private final Method getStatusNextSwitchAtMethod;
    private final Method getStatusCooldownMethod;
    private final Method getRemainingMillisMethod;
    private final Method getLevelDefinitionMethod;
    private final Method getDisplayNameMethod;
    private final Method grantMethod;
    private final Method switchActiveMethod;
    private final LibLogger logger;
    private final String fallbackLabel;

    public VipApiHook(Object api, LibLogger logger, String fallbackLabel) {
        if (api == null) {
            throw new IllegalArgumentException("VIP API 不能为空");
        }
        this.getStatusMethod = findMethod(api.getClass(),"getStatus",UUID.class);
        Class<?> statusClass = getStatusMethod == null ? null : getStatusMethod.getReturnType();
        this.getStatusActiveLevelMethod = findMethod(statusClass,"getActiveLevel");
        this.getStatusRemainingByLevelMethod = findMethod(statusClass,"getRemainingByLevel");
        this.getStatusActiveRemainingMethod = findMethod(statusClass,"getActiveRemainingMillis");
        this.getStatusNextSwitchAtMethod = findMethod(statusClass,"getNextSwitchAt");
        this.getStatusCooldownMethod = findMethod(statusClass,"getCooldownRemainingMillis",long.class);
        this.getRemainingMillisMethod = findMethod(api.getClass(),"getRemainingMillis",UUID.class,int.class);

        Method levelLookup = findMethod(api.getClass(),"getLevel",int.class);
        Method displayName = null;
        if (levelLookup != null) {
            displayName = findMethod(levelLookup.getReturnType(),"getDisplayName");
        }
        this.getLevelDefinitionMethod = levelLookup;
        this.getDisplayNameMethod = displayName;
        this.grantMethod = findMethod(api.getClass(),"grant",UUID.class,String.class,int.class,
                long.class,String.class,String.class);
        this.switchActiveMethod = findMethod(api.getClass(),"switchActive",UUID.class,String.class,int.class);
        this.api = api;
        this.logger = logger;
        this.fallbackLabel = fallbackLabel == null || fallbackLabel.trim().isEmpty()
                ? "VIP" : fallbackLabel.trim();
    }

    /**
     * API 3 余额/当前生效状态与切换冷却所需的方法是否齐全。
     */
    public boolean isApi3Supported() {
        return getStatusMethod != null
                && getStatusActiveLevelMethod != null
                && getStatusRemainingByLevelMethod != null
                && getStatusActiveRemainingMethod != null
                && getStatusNextSwitchAtMethod != null
                && getStatusCooldownMethod != null
                && getRemainingMillisMethod != null;
    }

    public boolean isPurchaseSupported() {
        return isApi3Supported() && grantMethod != null;
    }

    public boolean isShopSupported() {
        return isPurchaseSupported();
    }

    public boolean isSwitchSupported() {
        return isApi3Supported() && switchActiveMethod != null;
    }

    @Override
    public LobbyVipData getVipData(UUID playerUuid, String playerName) {
        if (playerUuid == null) {
            return LobbyVipData.empty();
        }
        if (!isApi3Supported()) {
            return null;
        }
        try {
            Object status = getStatusMethod.invoke(api,playerUuid);
            if (status == null) {
                return LobbyVipData.empty();
            }
            return toLobbyVipData(status);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logError("大厅读取 VIP 状态失败：" + playerUuid,cause);
            return null;
        } catch (IllegalAccessException e) {
            logError("大厅访问 VIP API 被拒绝：" + playerUuid,e);
            return null;
        } catch (ReflectiveOperationException e) {
            logError("大厅解析 VIP 状态失败：" + playerUuid,e);
            return null;
        } catch (RuntimeException e) {
            logError("大厅读取 VIP 状态异常：" + playerUuid,e);
            return null;
        }
    }

    public long getRemainingMillis(UUID playerUuid, int level) {
        if (playerUuid == null || level <= 0 || !isApi3Supported()) {
            return 0L;
        }
        try {
            Object value = getRemainingMillisMethod.invoke(api,playerUuid,Integer.valueOf(level));
            return toLong(value);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logError("大厅读取 VIP 等级剩余时长失败：" + playerUuid + " / " + level,cause);
            return 0L;
        } catch (IllegalAccessException e) {
            logError("大厅访问 VIP 剩余时长方法被拒绝：" + playerUuid + " / " + level,e);
            return 0L;
        } catch (RuntimeException e) {
            logError("大厅读取 VIP 等级剩余时长异常：" + playerUuid + " / " + level,e);
            return 0L;
        }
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

    @Override
    public CompletableFuture<VipSwitchOutcome> switchActive(UUID playerId, String playerName, int targetLevel) {
        if (!isSwitchSupported() || playerId == null) {
            return failedSwitch(VipSwitchProcessor.CODE_UNSUPPORTED);
        }
        try {
            Object future = switchActiveMethod.invoke(api,playerId,playerName,Integer.valueOf(targetLevel));
            if (!(future instanceof CompletableFuture)) {
                return failedSwitch(VipSwitchProcessor.CODE_UNSUPPORTED);
            }
            return ((CompletableFuture<?>) future).thenApply(new Function<Object,VipSwitchOutcome>() {
                @Override
                public VipSwitchOutcome apply(Object value) {
                    return toSwitchOutcome(value);
                }
            });
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            logError("调用 VIP 切换接口失败",cause);
            return failedSwitch(VipSwitchProcessor.CODE_API_ERROR);
        } catch (IllegalAccessException e) {
            logError("访问 VIP 切换接口被拒绝",e);
            return failedSwitch(VipSwitchProcessor.CODE_API_ERROR);
        } catch (RuntimeException e) {
            logError("调用 VIP 切换接口异常",e);
            return failedSwitch(VipSwitchProcessor.CODE_API_ERROR);
        }
    }

    private LobbyVipData toLobbyVipData(Object status) throws ReflectiveOperationException {
        int activeLevel = toInt(getStatusActiveLevelMethod.invoke(status));
        Map<Integer,Long> remainingByLevel = readRemainingMap(getStatusRemainingByLevelMethod.invoke(status));
        long activeRemaining = toLong(getStatusActiveRemainingMethod.invoke(status));
        if (activeLevel > 0 && activeRemaining > 0L
                && !remainingByLevel.containsKey(Integer.valueOf(activeLevel))) {
            remainingByLevel.put(Integer.valueOf(activeLevel),Long.valueOf(activeRemaining));
        }
        long nextSwitchAt = toLong(getStatusNextSwitchAtMethod.invoke(status));
        long now = System.currentTimeMillis();
        long cooldown = toLong(getStatusCooldownMethod.invoke(status,Long.valueOf(now)));
        if (nextSwitchAt <= 0L && cooldown > 0L) {
            nextSwitchAt = now + cooldown;
        }
        boolean active = activeLevel > 0 && activeRemaining > 0L;
        String label = active ? resolveLabel(activeLevel) : "";
        return new LobbyVipData(active,label,activeLevel,activeRemaining,remainingByLevel,nextSwitchAt);
    }

    private Map<Integer,Long> readRemainingMap(Object value) {
        Map<Integer,Long> result = new LinkedHashMap<Integer,Long>();
        if (!(value instanceof Map)) {
            return result;
        }
        Map<?,?> source = (Map<?,?>) value;
        for (Map.Entry<?,?> entry : source.entrySet()) {
            int level = toInt(entry.getKey());
            long remaining = toLong(entry.getValue());
            if (level > 0 && remaining > 0L) {
                result.put(Integer.valueOf(level),Long.valueOf(remaining));
            }
        }
        return result;
    }

    private VipGrantOutcome toGrantOutcome(Object value) {
        if (value == null) {
            return new VipGrantOutcome(false,"UNKNOWN");
        }
        boolean success = false;
        String code = "UNKNOWN";
        try {
            success = Boolean.TRUE.equals(value.getClass().getMethod("isSuccess").invoke(value));
            code = readCode(value);
        } catch (ReflectiveOperationException e) {
            logError("大厅解析 VIP 授予结果失败",e);
        }
        return new VipGrantOutcome(success,code);
    }

    private VipSwitchOutcome toSwitchOutcome(Object value) {
        if (value == null) {
            return VipSwitchOutcome.failure(VipSwitchProcessor.CODE_API_ERROR);
        }
        boolean success = false;
        String code = "UNKNOWN";
        long cooldown = 0L;
        LobbyVipData status = null;
        try {
            success = Boolean.TRUE.equals(value.getClass().getMethod("isSuccess").invoke(value));
            code = readCode(value);
            Method cooldownMethod = findMethod(value.getClass(),"getCooldownRemainingMillis");
            if (cooldownMethod != null) {
                cooldown = toLong(cooldownMethod.invoke(value));
            }
            Method statusMethod = findMethod(value.getClass(),"getStatus");
            if (statusMethod != null) {
                Object rawStatus = statusMethod.invoke(value);
                if (rawStatus != null && isApi3Supported()) {
                    status = toLobbyVipData(rawStatus);
                }
            }
        } catch (ReflectiveOperationException e) {
            logError("大厅解析 VIP 切换结果失败",e);
            return VipSwitchOutcome.failure(VipSwitchProcessor.CODE_API_ERROR);
        } catch (RuntimeException e) {
            logError("大厅解析 VIP 切换结果异常",e);
            return VipSwitchOutcome.failure(VipSwitchProcessor.CODE_API_ERROR);
        }
        return new VipSwitchOutcome(success,code,cooldown,status);
    }

    private String readCode(Object value) throws ReflectiveOperationException {
        Object codeValue = value.getClass().getMethod("getCode").invoke(value);
        if (codeValue instanceof Enum) {
            return ((Enum<?>) codeValue).name();
        }
        return codeValue == null ? "UNKNOWN" : String.valueOf(codeValue);
    }

    private String resolveLabel(int level) {
        if (getLevelDefinitionMethod == null || getDisplayNameMethod == null) {
            return fallbackLabel + " " + level;
        }
        try {
            Object definition = getLevelDefinitionMethod.invoke(api,Integer.valueOf(level));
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
        } catch (RuntimeException e) {
            logError("大厅读取 VIP 等级名称异常：" + level,e);
            return fallbackLabel + " " + level;
        }
    }

    private static Method findMethod(Class<?> type, String name, Class<?>... parameterTypes) {
        if (type == null) {
            return null;
        }
        try {
            return type.getMethod(name,parameterTypes);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    private static int toInt(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static long toLong(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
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

    private CompletableFuture<VipSwitchOutcome> failedSwitch(String code) {
        CompletableFuture<VipSwitchOutcome> future = new CompletableFuture<VipSwitchOutcome>();
        future.complete(VipSwitchOutcome.failure(code));
        return future;
    }

    private void logError(String message, Throwable error) {
        if (logger != null) {
            logger.error(message,error);
        }
    }

}