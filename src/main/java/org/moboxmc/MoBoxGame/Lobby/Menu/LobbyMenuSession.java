package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;

/**
 * 业务层可见的当前菜单元会话。
 */
interface LobbyMenuSession {
    Player getPlayer();

    boolean refresh();

    boolean back();

    void close();

    boolean isCurrent();
}