package org.moboxmc.MoBoxGame.Lobby.API;

/**
 * MoBoxGame-Lobby 权限节点常量。
 *
 * plugin.yml、命令、菜单和配置默认值应保持同一套命名。
 */
public final class LobbyPermissions {
    public static final String USE = "moboxgame.lobby.use";
    public static final String SPECTATE = "moboxgame.lobby.spectate";
    public static final String HIDE = "moboxgame.lobby.hide";
    public static final String FLY = "moboxgame.lobby.fly";
    public static final String SWITCH = "moboxgame.lobby.switch";
    public static final String ADMIN = "moboxgame.lobby.admin";
    public static final String QUEUE_PREFIX = "moboxgame.lobby.queue.";

    private LobbyPermissions() {
    }

    /**
     * 生成指定游戏的排队权限节点。
     *
     * @param gameId 游戏 ID
     * @return 排队权限节点
     */
    public static String queue(String gameId) {
        return QUEUE_PREFIX + (gameId == null ? "" : gameId);
    }
}
