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
    public static final String SURVIVAL = "moboxgame.lobby.survival";
    public static final String FLY = "moboxgame.fly";
    public static final String FLY_LEGACY = "moboxgame.lobby.fly";
    public static final String SWITCH = "moboxgame.lobby.switch";
    public static final String ADMIN = "moboxgame.lobby.admin";
    public static final String QUEUE_PREFIX = "moboxgame.lobby.queue.";

    private LobbyPermissions() {
    }

    /**
     * 判断玩家是否拥有公共飞行权限。
     *
     * 公共节点 moboxgame.fly 由大厅和未来生存大服共用；旧节点
     * moboxgame.lobby.fly 作为兼容别名。配置仍使用旧节点时也同时接受新节点，
     * 这样生产环境只需授予新节点即可平滑迁移。
     *
     * @param configuredPermission 配置中的飞行权限节点
     * @param checker 权限查询器
     * @return 是否允许飞行
     */
    public static boolean hasFlyPermission(String configuredPermission, PermissionChecker checker) {
        if (checker == null) {
            return false;
        }
        String primary = configuredPermission == null
                ? "" : configuredPermission.trim();
        if (primary.isEmpty()) {
            primary = FLY;
        }
        if (checker.has(primary)) {
            return true;
        }
        if (FLY.equals(primary)) {
            return checker.has(FLY_LEGACY);
        }
        if (FLY_LEGACY.equals(primary)) {
            return checker.has(FLY);
        }
        return false;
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

    /**
     * 权限节点查询抽象，便于命令服务和单元测试复用同一鉴权逻辑。
     */
    public interface PermissionChecker {
        boolean has(String permission);
    }
}
