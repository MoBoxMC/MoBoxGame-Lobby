package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

/**
 * /spawn 返回大厅出生点指令。
 */
public final class SpawnCommand implements CommandExecutor {
    private final MoBoxGameLib lib;
    private final LobbySessionService sessionService;

    public SpawnCommand(MoBoxGameLib lib, LobbySessionService sessionService) {
        this.lib = lib;
        this.sessionService = sessionService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LobbyText.prefixed(lib,"general.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(lib,"general.no-permission"));
            return true;
        }
        sessionService.returnToSpawn(player,true);
        return true;
    }
}
