package org.moboxmc.MoBoxGame.Lobby.API;

import java.util.UUID;

/**
 * Level 可选接入接口。
 *
 * MoBoxGame-Level 可通过 Bukkit ServicesManager 注册实现：
 * Bukkit.getServicesManager().register(LobbyLevelProvider.class, provider, plugin, ServicePriority.Normal);
 *
 * 未注册实现时，Lobby 会尝试自动接入 MoBoxGame-Level；
 * 实现方应返回缓存数据或快速读取，避免阻塞大厅主线程。
 */
public interface LobbyLevelProvider {
    LobbyLevelData getLevelData(UUID playerUuid, String playerName);
}
