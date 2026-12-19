package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.util.Map;

/**
 * Menu Provider 与大厅业务层之间的窄接口。
 */
interface LobbyMenuView {
    LobbyConfig getLobbyConfig();

    MessageService getMessages();

    LobbyMenuSnapshot createSnapshot(String menuId, Player player, Map<String,Object> state);

    void handleAction(LobbyMenuSession session, LobbyMenuAction action, ClickType clickType);
}