package org.moboxmc.MoBoxGame.Lobby.Config;

/**
 * 游戏入口配置。
 *
 * gameId 是发送给 Proxy 的稳定标识，键名可用于配置和消息占位。
 */
public final class GameDefinition {
    private final String gameId;
    private final boolean queueEnabled;
    private final String queuePermission;
    private final boolean spectateEnabled;
    private final LobbyMenuItem menuItem;

    public GameDefinition(String gameId, boolean queueEnabled, String queuePermission,
                          boolean spectateEnabled, LobbyMenuItem menuItem) {
        this.gameId = gameId;
        this.queueEnabled = queueEnabled;
        this.queuePermission = queuePermission;
        this.spectateEnabled = spectateEnabled;
        this.menuItem = menuItem;
    }

    public String getGameId() {
        return gameId;
    }

    public boolean isQueueEnabled() {
        return queueEnabled;
    }

    public String getQueuePermission() {
        return queuePermission;
    }

    public boolean hasQueuePermission() {
        return queuePermission != null && !queuePermission.trim().isEmpty();
    }

    public boolean isSpectateEnabled() {
        return spectateEnabled;
    }

    public LobbyMenuItem getMenuItem() {
        return menuItem;
    }
}
