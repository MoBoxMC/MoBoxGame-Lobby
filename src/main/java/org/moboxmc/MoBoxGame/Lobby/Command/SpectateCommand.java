package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomSummary;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Menu.MenuService;
import org.moboxmc.MoBoxGame.Lobby.Network.NetworkService;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomCache;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * /spectate 观战入口指令。
 */
public final class SpectateCommand implements CommandExecutor, TabCompleter {
    private final MessageService messages;
    private final MenuService menuService;
    private final NetworkService network;
    private final RoomCache roomCache;
    private final RoomService roomService;
    private volatile LobbyConfig config;

    public SpectateCommand(MessageService messages, MenuService menuService, NetworkService network,
                           RoomCache roomCache, RoomService roomService, LobbyConfig config) {
        this.messages = messages;
        this.menuService = menuService;
        this.network = network;
        this.roomCache = roomCache;
        this.roomService = roomService;
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-only"));
            return true;
        }
        Player player = (Player) sender;
        if (!player.hasPermission(LobbyPermissions.SPECTATE)) {
            player.sendMessage(LobbyText.prefixed(messages,"spectate.no-permission"));
            return true;
        }
        if (args.length == 0) {
            menuService.openSpectate(player,null);
            return true;
        }
        String gameId = args[0];
        GameDefinition game = config.getGame(gameId);
        if (game == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return true;
        }
        if (args.length == 1) {
            menuService.openSpectate(player,gameId);
            return true;
        }
        String roomId = args[1];
        RoomSummary room = roomCache.findRoom(gameId,roomId);
        if (room == null) {
            roomService.request(player,gameId);
            player.sendMessage(LobbyText.prefixed(messages,"spectate.unknown-room",roomId));
            return true;
        }
        boolean sent = network.sendSpectateRequest(player,gameId,roomId);
        if (!sent) {
            player.sendMessage(LobbyText.prefixed(messages,"general.protocol-send-failed"));
            return true;
        }
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("game",gameId);
        placeholders.put("room",roomId);
        player.sendMessage(LobbyText.prefixed(messages,"spectate.request-sent",placeholders));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 1) {
            String typed = args[0] == null ? "" : args[0].toLowerCase(java.util.Locale.ROOT);
            for (GameDefinition game : config.getGames()) {
                if (game.isSpectateEnabled()
                        && game.getGameId().toLowerCase(java.util.Locale.ROOT).startsWith(typed)) {
                    result.add(game.getGameId());
                }
            }
        } else if (args.length == 2) {
            for (RoomSummary room : roomService.sortedSpectateRooms(args[0])) {
                String roomId = room.getRoomId();
                if (roomId != null && roomId.toLowerCase(java.util.Locale.ROOT)
                        .startsWith(args[1] == null ? "" : args[1].toLowerCase(java.util.Locale.ROOT))) {
                    result.add(roomId);
                }
            }
        }
        return result;
    }
}
