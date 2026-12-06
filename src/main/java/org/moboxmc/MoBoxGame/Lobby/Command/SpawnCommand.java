package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

/**
 * /spawn 返回大厅出生点指令。
 */
public final class SpawnCommand implements CommandExecutor {
    private final MessageService messages;
    private final LobbySessionService sessionService;

    public SpawnCommand(MessageService messages, LobbySessionService sessionService) {
        this.messages = messages;
        this.sessionService = sessionService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return true;
        }
        sessionService.returnToSpawn(player,true);
        return true;
    }
}
