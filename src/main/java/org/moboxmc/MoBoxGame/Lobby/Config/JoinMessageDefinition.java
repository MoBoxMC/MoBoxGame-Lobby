package org.moboxmc.MoBoxGame.Lobby.Config;

/**
 * 玩家加入大厅时的单条登录信息配置。
 *
 * groups 按文件顺序匹配，permission 为空或 message 为空的条目不会参与匹配。
 */
public final class JoinMessageDefinition {
    private final String id;
    private final String permission;
    private final String message;

    public JoinMessageDefinition(String id, String permission, String message) {
        this.id = id;
        this.permission = permission;
        this.message = message;
    }

    public String getId() {
        return id;
    }

    public String getPermission() {
        return permission;
    }

    public String getMessage() {
        return message;
    }
}
