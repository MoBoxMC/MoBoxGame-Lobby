package org.moboxmc.MoBoxGame.Lobby.Message;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lobby.Config.JoinMessageDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.util.HashSet;
import java.util.Set;

/**
 * 大厅玩家加入信息匹配与格式化。
 *
 * 只生成一条可放入 PlayerJoinEvent#setJoinMessage 的文本。
 */
public final class JoinMessageService {
    private JoinMessageService() {
    }

    /**
     * 根据在线玩家权限生成登录信息。
     *
     * @return 已着色文本；功能关闭或没有可用配置时返回 null，保留服务端原版加入信息
     */
    public static String resolve(LobbyConfig config, Player player) {
        if (config == null || player == null || !config.isJoinMessageEnabled()) {
            return null;
        }
        Set<String> permissions = new HashSet<String>();
        for (JoinMessageDefinition definition : config.getJoinMessageGroups()) {
            String permission = definition.getPermission();
            if (permission != null && !permission.isEmpty()
                    && player.hasPermission(permission)) {
                permissions.add(permission);
            }
        }
        return resolve(config,player.getName(),permissions,Bukkit.getOnlinePlayers().size());
    }

    /**
     * 纯逻辑入口，便于单元测试；按配置顺序选择第一个命中的权限组。
     */
    public static String resolve(LobbyConfig config, String playerName, Set<String> permissions,
                                 int online) {
        if (config == null || !config.isJoinMessageEnabled()) {
            return null;
        }
        JoinMessageDefinition matched = null;
        for (JoinMessageDefinition definition : config.getJoinMessageGroups()) {
            if (definition.getPermission() != null
                    && permissions != null
                    && permissions.contains(definition.getPermission())) {
                matched = definition;
                break;
            }
        }
        String group = matched == null ? "default" : matched.getId();
        String template = matched == null ? config.getJoinMessageDefault() : matched.getMessage();
        if (template == null || template.trim().isEmpty()) {
            return null;
        }
        String result = template
                .replace("{player}",playerName == null ? "" : playerName)
                .replace("{group}",group)
                .replace("{online}",String.valueOf(Math.max(0,online)))
                .replace("{server}",config.getServerId() == null ? "" : config.getServerId());
        result = result.replace('\r',' ').replace('\n',' ');
        return ColorCode.translate(result);
    }
}
