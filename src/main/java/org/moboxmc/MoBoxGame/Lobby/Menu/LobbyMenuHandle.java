package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;

import java.util.Map;

/**
 * Menu 插件运行时句柄，隔离大厅主类与 Menu API 类型。
 */
interface LobbyMenuHandle {
    boolean register();

    void reload();

    void shutdown();

    boolean open(Player player, String menuId, Map<String,Object> context);

    boolean refresh(Player player);

    boolean isOpen(Player player, String menuId);

    boolean isAvailable();
}