package org.moboxmc.MoBoxGame.Lobby.Compat;

import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipProvider;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * MoBoxGame-VIP 可选适配器。
 *
 * VipApi#getStatus(UUID) 读取 VIP 插件内存缓存，可以安全在大厅主线程调用。
 * 通过反射调用，避免 Lobby 在 VIP 插件未安装时加载其 API 类失败。
 */
public final class VipApiLobbyProvider implements LobbyVipProvider {
    private final Object api;
    private final Method getStatusMethod;
    private final Method getStatusLevelMethod;
    private final Method getStatusExpiresAtMethod;
    private final Method getLevelDefinitionMethod;
    private final Method getDisplayNameMethod;
    private final LibLogger logger;
    private final String fallbackLabel;

    public VipApiLobbyProvider(Object api, LibLogger logger, String fallbackLabel) {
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
            logger.warn("大厅读取 VIP 状态失败：" + playerUuid + " / " + cause.getMessage());
            return null;
        } catch (IllegalAccessException e) {
            logger.warn("大厅访问 VIP API 被拒绝：" + playerUuid + " / " + e.getMessage());
            return null;
        } catch (RuntimeException e) {
            logger.warn("大厅读取 VIP 状态异常：" + playerUuid + " / " + e.getMessage());
            return null;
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
            logger.warn("大厅读取 VIP 等级名称失败：" + level + " / " + cause.getMessage());
            return fallbackLabel + " " + level;
        } catch (IllegalAccessException e) {
            logger.warn("大厅访问 VIP 等级名称被拒绝：" + level + " / " + e.getMessage());
            return fallbackLabel + " " + level;
        }
    }
}
