package org.moboxmc.MoBoxGame.Lobby.Network;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅服务器切换请求。
 *
 * 优先发送 BungeeCord 标准 Connect 插件消息，等价于 /server <name>；
 * 如果当前服务端无法发送插件消息，再回退到已注册的 server 命令。
 */
public final class ProxyServerSwitchService {
    private static final String BUNGEE_CHANNEL = "BungeeCord";

    public enum Result {
        SUCCESS,
        DISABLED,
        NO_PERMISSION,
        CURRENT_SERVER,
        COOLDOWN,
        INVALID_SERVER,
        SEND_FAILED
    }

    private final Plugin plugin;
    private final Map<UUID,Long> lastRequestAt;
    private volatile LobbyConfig config;

    public ProxyServerSwitchService(Plugin plugin, LobbyConfig config) {
        if (plugin == null) {
            throw new IllegalArgumentException("插件不能为空");
        }
        this.plugin = plugin;
        this.config = config;
        this.lastRequestAt = new ConcurrentHashMap<UUID,Long>();
        try {
            Bukkit.getMessenger().registerOutgoingPluginChannel(plugin,BUNGEE_CHANNEL);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("无法注册 BungeeCord 切换频道：" + e.getMessage());
        }
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        lastRequestAt.clear();
    }

    public Result request(Player player, String serverName) {
        if (player == null) {
            return Result.SEND_FAILED;
        }
        LobbyConfig snapshot = this.config;
        if (snapshot == null || !snapshot.isLobbySelectorEnabled()) {
            return Result.DISABLED;
        }
        if (!player.hasPermission(snapshot.getLobbySelectorPermission())) {
            return Result.NO_PERMISSION;
        }
        String target = normalize(serverName);
        if (!isValidServerName(target) || !snapshot.isLobbySelectorServerAllowed(target)) {
            return Result.INVALID_SERVER;
        }
        if (target.equalsIgnoreCase(snapshot.getServerId())) {
            return Result.CURRENT_SERVER;
        }

        long now = System.currentTimeMillis();
        Long last = lastRequestAt.get(player.getUniqueId());
        long cooldown = snapshot.getLobbySelectorCooldownMillis();
        if (last != null && cooldown > 0L && now - last.longValue() < cooldown) {
            return Result.COOLDOWN;
        }
        if (sendConnect(player,target)) {
            lastRequestAt.put(player.getUniqueId(),Long.valueOf(now));
            return Result.SUCCESS;
        }
        if (sendServerCommand(player,target)) {
            lastRequestAt.put(player.getUniqueId(),Long.valueOf(now));
            return Result.SUCCESS;
        }
        return Result.SEND_FAILED;
    }

    private boolean sendConnect(Player player, String serverName) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream output = null;
        try {
            output = new DataOutputStream(bytes);
            output.writeUTF("Connect");
            output.writeUTF(serverName);
            output.flush();
            player.sendPluginMessage(plugin,BUNGEE_CHANNEL,bytes.toByteArray());
            return true;
        } catch (IOException e) {
            plugin.getLogger().warning("构造 BungeeCord 切换请求失败：" + e.getMessage());
        } catch (RuntimeException e) {
            plugin.getLogger().warning("发送 BungeeCord 切换请求失败：" + e.getMessage());
        } finally {
            if (output != null) {
                try {
                    output.close();
                } catch (IOException ignored) {
                    //关闭内存流失败不影响后续回退
                }
            }
        }
        return false;
    }

    private boolean sendServerCommand(Player player, String serverName) {
        try {
            plugin.getLogger().info("BungeeCord 频道不可用，回退 /server 切换：" + player.getName()
                    + " -> " + serverName);
            return player.performCommand("server " + serverName);
        } catch (RuntimeException e) {
            plugin.getLogger().warning("回退 /server 切换失败：" + e.getMessage());
            return false;
        }
    }

    public static boolean isValidServerName(String serverName) {
        String value = serverName == null ? "" : serverName.trim().toLowerCase(Locale.ROOT);
        return value.matches("[a-z0-9_-]{1,64}");
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
