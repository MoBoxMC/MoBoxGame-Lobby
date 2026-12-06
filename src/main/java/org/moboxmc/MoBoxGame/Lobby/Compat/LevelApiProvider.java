package org.moboxmc.MoBoxGame.Lobby.Compat;

import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelProvider;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MoBoxGame-Level 可选适配器。
 *
 * 通过反射调用 Level 插件公开对象，避免 Lobby 在 Level 未安装时加载失败。
 * Level API 的同步查询会访问 MySQL，因此这里只返回缓存，
 * 过期时在异步线程刷新，绝不阻塞大厅主线程。
 */
public final class LevelApiProvider implements LobbyLevelProvider {
    private final Object api;
    private final Method getAccountMethod;
    private final Method getPointsMethod;
    private final Method getLevelMethod;
    private final LibScheduler scheduler;
    private final LibLogger logger;
    private final long cacheMillis;
    private final Map<UUID,CacheEntry> cache;
    private final Set<UUID> loading;

    public LevelApiProvider(Object api, LibScheduler scheduler, LibLogger logger, long cacheMillis) {
        if (api == null) {
            throw new IllegalArgumentException("Level API 不能为空");
        }
        try {
            this.getAccountMethod = api.getClass().getMethod("getAccount",UUID.class);
            Class<?> accountClass = this.getAccountMethod.getReturnType();
            this.getPointsMethod = accountClass.getMethod("getPoints");
            this.getLevelMethod = accountClass.getMethod("getLevel");
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("MoBoxGame-Level API 方法不匹配",e);
        }
        this.api = api;
        this.scheduler = scheduler;
        this.logger = logger;
        this.cacheMillis = Math.max(1000L,cacheMillis);
        this.cache = new ConcurrentHashMap<UUID,CacheEntry>();
        this.loading = Collections.newSetFromMap(new ConcurrentHashMap<UUID,Boolean>());
    }

    @Override
    public LobbyLevelData getLevelData(final UUID playerUuid, String playerName) {
        if (playerUuid == null) {
            return null;
        }
        CacheEntry cached = cache.get(playerUuid);
        long now = System.currentTimeMillis();
        if (cached == null || now - cached.loadedAt >= cacheMillis) {
            refreshAsync(playerUuid);
            if (cached == null) {
                cached = cache.get(playerUuid);
            }
        }
        return cached == null ? null : cached.data;
    }

    private void refreshAsync(final UUID playerUuid) {
        if (scheduler == null || !loading.add(playerUuid)) {
            return;
        }
        scheduler.runAsync(new Runnable() {
            @Override
            public void run() {
                try {
                    Object account = getAccountMethod.invoke(api,playerUuid);
                    if (account != null) {
                        Object pointsValue = getPointsMethod.invoke(account);
                        Object levelValue = getLevelMethod.invoke(account);
                        long points = pointsValue instanceof Number ? ((Number) pointsValue).longValue() : 0L;
                        int level = levelValue instanceof Number ? ((Number) levelValue).intValue() : 0;
                        LobbyLevelData data = new LobbyLevelData(points,level,0L);
                        cache.put(playerUuid,new CacheEntry(data,System.currentTimeMillis()));
                    }
                } catch (InvocationTargetException e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    logger.warn("大厅读取 Level 积分失败：" + playerUuid + " / " + cause.getMessage());
                } catch (IllegalAccessException e) {
                    logger.warn("大厅访问 Level API 被拒绝：" + playerUuid + " / " + e.getMessage());
                } catch (RuntimeException e) {
                    logger.warn("大厅读取 Level 积分异常：" + playerUuid + " / " + e.getMessage());
                } finally {
                    loading.remove(playerUuid);
                }
            }
        });
    }

    private static final class CacheEntry {
        private final LobbyLevelData data;
        private final long loadedAt;

        private CacheEntry(LobbyLevelData data, long loadedAt) {
            this.data = data;
            this.loadedAt = loadedAt;
        }
    }
}
