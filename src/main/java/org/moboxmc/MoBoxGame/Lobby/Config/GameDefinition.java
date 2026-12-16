package org.moboxmc.MoBoxGame.Lobby.Config;

import java.util.Locale;

/**
 * 游戏入口配置。
 *
 * gameId 是发送给 Proxy 的稳定标识，键名可用于配置和消息占位。
 * directServer 非空时，入口允许直接通过 BungeeCord Connect 切换；否则继续按
 * queue-enabled 和现有排队逻辑处理。
 */
public final class GameDefinition {
    private final String gameId;
    private final boolean queueEnabled;
    private final String queuePermission;
    private final boolean spectateEnabled;
    private final String directServer;
    private final String directPermission;
    private final LobbyMenuItem menuItem;

    public GameDefinition(String gameId, boolean queueEnabled, String queuePermission,
                          boolean spectateEnabled, String directServer, String directPermission,
                          LobbyMenuItem menuItem) {
        this.gameId = gameId;
        this.queueEnabled = queueEnabled;
        this.queuePermission = queuePermission;
        this.spectateEnabled = spectateEnabled;
        this.directServer = normalizeDirectServer(directServer);
        this.directPermission = directPermission == null ? "" : directPermission.trim();
        this.menuItem = menuItem;
    }

    public GameDefinition(String gameId, boolean queueEnabled, String queuePermission,
                          boolean spectateEnabled, LobbyMenuItem menuItem) {
        this(gameId,queueEnabled,queuePermission,spectateEnabled,"","",menuItem);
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

    public String getDirectServer() {
        return directServer;
    }

    public boolean hasDirectServer() {
        return !directServer.isEmpty();
    }

    public String getDirectPermission() {
        return directPermission;
    }

    public boolean hasDirectPermission() {
        return !directPermission.isEmpty();
    }

    public LobbyMenuItem getMenuItem() {
        return menuItem;
    }

    private String normalizeDirectServer(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
        return normalized.matches("[a-z0-9_-]{1,64}") ? normalized : "";
    }
}
