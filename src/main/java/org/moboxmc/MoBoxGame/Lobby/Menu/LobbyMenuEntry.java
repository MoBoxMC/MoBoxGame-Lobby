package org.moboxmc.MoBoxGame.Lobby.Menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 分页菜单中的一条业务条目。
 */
final class LobbyMenuEntry {
    private final String material;
    private final int data;
    private final String displayName;
    private final List<String> lore;
    private final LobbyMenuAction action;

    LobbyMenuEntry(String material, int data, String displayName,
                   List<String> lore, LobbyMenuAction action) {
        this.material = material;
        this.data = data;
        this.displayName = displayName;
        this.lore = lore == null
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(lore));
        this.action = action;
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