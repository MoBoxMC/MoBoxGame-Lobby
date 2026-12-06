package org.moboxmc.MoBoxGame.Lobby.API;

import org.bukkit.Bukkit;

/**
 * MoBoxGame-Lobby 公开 API 获取入口。
 *
 * 调用方只依赖 {@link LobbyApi} 接口，不直接强转插件主类。
 */
public final class LobbyApiProvider {
    private LobbyApiProvider() {
    }

    /**
     * 通过 Bukkit 服务管理器读取 Lobby API。
     *
     * @return 已注册的 API；Lobby 插件未启用时返回 null
     */
    public static LobbyApi get() {
        return Bukkit.getServicesManager().load(LobbyApi.class);
    }
}
