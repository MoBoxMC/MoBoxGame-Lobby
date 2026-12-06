package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

import java.util.ArrayList;
import java.util.List;

/**
 * /rooms 房间列表查询指令。
 */
public final class RoomsCommand implements CommandExecutor, TabCompleter {
    private final MessageService messages;
    private final RoomService roomService;
    private volatile LobbyConfig config;

    public RoomsCommand(MessageService messages, RoomService roomService, LobbyConfig config) {
        this.messages = messages;
        this.roomService = roomService;
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player && !sender.hasPermission(LobbyPermissions.USE)) {
            sender.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return true;
        }
        String gameId = args.length > 0 ? args[0] : null;
        if (gameId != null && config.getGame(gameId) == null) {
            sender.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return true;
        }
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (gameId == null) {
                roomService.requestAll(player);
            } else {
                roomService.request(player,gameId);
            }
            sender.sendMessage(LobbyText.prefixed(messages,"rooms.refresh-requested"));
        }
        roomService.sendSummary(sender,gameId);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 1) {
            String typed = args[0] == null ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
            for (GameDefinition game : config.getGames()) {
                if (game.getGameId().toLowerCase(java.util.Locale.ROOT).startsWith(typed)) {
                    result.add(game.getGameId());
                }
            }
        }
        return result;
    }
}
