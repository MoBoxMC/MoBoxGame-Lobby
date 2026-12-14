package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 大厅菜单持有器，用于安全识别自定义菜单。
 */
public final class LobbyMenuHolder implements InventoryHolder {
    public enum MenuType {
        MAIN,
        ROOMS,
        SPECTATE,
        LOBBY_SELECTOR,
        PROFILE,
        VIP
    }

    private final MenuType type;
    private final String gameId;
    private final Map<Integer,String> roomSlots;
    private final Map<Integer,String> serverSlots;
    private Inventory inventory;

    public LobbyMenuHolder(MenuType type, String gameId) {
        this.type = type;
        this.gameId = gameId;
        this.roomSlots = new LinkedHashMap<Integer,String>();
        this.serverSlots = new LinkedHashMap<Integer,String>();
    }

    public MenuType getType() {
        return type;
    }

    public String getGameId() {
        return gameId;
    }

    public void putRoom(int slot, String roomId) {
        this.roomSlots.put(Integer.valueOf(slot),roomId);
    }

    public String getRoomId(int slot) {
        return this.roomSlots.get(Integer.valueOf(slot));
    }

    public void putServer(int slot, String serverName) {
        this.serverSlots.put(Integer.valueOf(slot),serverName);
    }

    public String getServer(int slot) {
        return this.serverSlots.get(Integer.valueOf(slot));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}
