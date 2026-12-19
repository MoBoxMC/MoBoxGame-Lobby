package org.moboxmc.MoBoxGame.Lobby.Menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 固定槽位菜单图标。
 */
final class LobbyMenuIcon {
    private final int slot;
    private final String material;
    private final int data;
    private final String displayName;
    private final List<String> lore;
    private final LobbyMenuAction action;

    LobbyMenuIcon(int slot, String material, int data, String displayName,
                  List<String> lore, LobbyMenuAction action) {
        this.slot = slot;
        this.material = material;
        this.data = data;
        this.displayName = displayName;
        this.lore = lore == null
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(lore));
        this.action = action;
    }

    int getSlot() {
        return slot;
    }

    String getMaterial() {
        return material;
    }

    int getData() {
        return data;
    }

    String getDisplayName() {
        return displayName;
    }

    List<String> getLore() {
        return lore;
    }

    LobbyMenuAction getAction() {
        return action;
    }
}