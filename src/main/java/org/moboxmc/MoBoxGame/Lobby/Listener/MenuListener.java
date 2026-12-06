package org.moboxmc.MoBoxGame.Lobby.Listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.moboxmc.MoBoxGame.Lobby.Menu.MenuService;

/**
 * 大厅菜单点击监听。
 */
public final class MenuListener implements Listener {
    private final MenuService menuService;

    public MenuListener(MenuService menuService) {
        this.menuService = menuService;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryClick(InventoryClickEvent event) {
        menuService.handleClick(event);
    }
}
