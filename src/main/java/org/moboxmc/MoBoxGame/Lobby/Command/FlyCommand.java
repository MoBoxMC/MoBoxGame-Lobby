package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbyModeService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

/**
 * /fly 公共飞行切换命令。
 *
 * 公共权限节点由大厅和未来生存大服共用；本命令当前只处理大厅世界。
 */
public final class FlyCommand implements CommandExecutor {
    private final MessageService messages;
    private final LobbyModeService modeService;

    public FlyCommand(MessageService messages, LobbyModeService modeService) {
        this.messages = messages;
        this.modeService = modeService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (!modeService.isEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"fly.disabled"));
            return true;
        }
        if (!modeService.hasPermission(player)) {
            player.sendMessage(LobbyText.prefixed(messages,"fly.no-permission"));
            return true;
        }
        if (!modeService.isInLobby(player)) {
            player.sendMessage(LobbyText.prefixed(messages,"fly.only-lobby"));
            return true;
        }
        if (!modeService.isFlightAllowedInCurrentMode(player)) {
            player.sendMessage(LobbyText.prefixed(messages,"fly.mode-disabled"));
            return true;
        }
        boolean enabled = modeService.toggleFlight(player);
        player.sendMessage(LobbyText.prefixed(messages,enabled ? "fly.enabled" : "fly.disabled-state"));
        return true;
    }
}
