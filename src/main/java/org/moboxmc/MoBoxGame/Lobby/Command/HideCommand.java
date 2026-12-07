package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Session.PlayerVisibilityService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

/**
 * /hide 玩家实体可见性切换命令。
 */
public final class HideCommand implements CommandExecutor {
    private final MessageService messages;
    private final PlayerVisibilityService visibilityService;
    private final LobbySessionService sessionService;

    public HideCommand(MessageService messages, PlayerVisibilityService visibilityService,
                       LobbySessionService sessionService) {
        this.messages = messages;
        this.visibilityService = visibilityService;
        this.sessionService = sessionService;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission(LobbyPermissions.HIDE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return true;
        }
        if (!visibilityService.isEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"hide.disabled"));
            return true;
        }
        if (!visibilityService.isInLobby(player)) {
            player.sendMessage(LobbyText.prefixed(messages,"hide.only-lobby"));
            return true;
        }
        boolean hidden = visibilityService.toggle(player);
        player.sendMessage(LobbyText.prefixed(messages,hidden ? "hide.hidden" : "hide.shown"));
        sessionService.giveLobbyItems(player);
        return true;
    }
}
