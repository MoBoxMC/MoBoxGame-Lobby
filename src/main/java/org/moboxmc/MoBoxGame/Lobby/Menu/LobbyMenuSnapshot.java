package org.moboxmc.MoBoxGame.Lobby.Menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 单次菜单绘制所需的纯业务快照。
 */
final class LobbyMenuSnapshot {
    private final String title;
    private final int size;
    private final LobbyMenuIcon filler;
    private final List<LobbyMenuIcon> icons;
    private final List<LobbyMenuEntry> entries;
    private final int[] contentSlots;
    private final int previousSlot;
    private final int nextSlot;
    private final LobbyMenuIcon previousIcon;
    private final LobbyMenuIcon nextIcon;
    private final LobbyMenuIcon emptyIcon;

    LobbyMenuSnapshot(String title, int size, LobbyMenuIcon filler,
                      List<LobbyMenuIcon> icons, List<LobbyMenuEntry> entries,
                      int[] contentSlots, int previousSlot, int nextSlot,
                      LobbyMenuIcon previousIcon, LobbyMenuIcon nextIcon,
                      LobbyMenuIcon emptyIcon) {
        this.title = title;
        this.size = size;
        this.filler = filler;
        this.icons = icons == null
                ? Collections.<LobbyMenuIcon>emptyList()
                : Collections.unmodifiableList(new ArrayList<LobbyMenuIcon>(icons));
        this.entries = entries == null
                ? Collections.<LobbyMenuEntry>emptyList()
                : Collections.unmodifiableList(new ArrayList<LobbyMenuEntry>(entries));
        this.contentSlots = contentSlots == null ? new int[0] : contentSlots.clone();
        this.previousSlot = previousSlot;
        this.nextSlot = nextSlot;
        this.previousIcon = previousIcon;
        this.nextIcon = nextIcon;
        this.emptyIcon = emptyIcon;
    }

    static LobbyMenuSnapshot fixed(String title, int size, LobbyMenuIcon filler,
                                   List<LobbyMenuIcon> icons) {
        return new LobbyMenuSnapshot(title,size,filler,icons,
                Collections.<LobbyMenuEntry>emptyList(),new int[0],-1,-1,null,null,null);
    }

    String getTitle() {
        return title;
    }

    int getSize() {
        return size;
    }

    LobbyMenuIcon getFiller() {
        return filler;
    }

    List<LobbyMenuIcon> getIcons() {
        return icons;
    }

    List<LobbyMenuEntry> getEntries() {
        return entries;
    }

    int[] getContentSlots() {
        return contentSlots.clone();
    }

    int getPreviousSlot() {
        return previousSlot;
    }

    int getNextSlot() {
        return nextSlot;
    }

    LobbyMenuIcon getPreviousIcon() {
        return previousIcon;
    }

    LobbyMenuIcon getNextIcon() {
        return nextIcon;
    }

    LobbyMenuIcon getEmptyIcon() {
        return emptyIcon;
    }

    boolean isPaginated() {
        return contentSlots.length > 0;
    }
}