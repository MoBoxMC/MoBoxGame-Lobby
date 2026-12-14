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
import org.moboxmc.MoBoxGame.Lobby.Queue.PendingQueueRequest;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueEntry;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.TimeFormatUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /queue 玩家指令。
 */
public final class QueueCommand implements CommandExecutor, TabCompleter {
    private final MessageService messages;
    private final QueueService queueService;
    private final LobbySessionService sessionService;
    private volatile LobbyConfig config;

    public QueueCommand(MessageService messages, QueueService queueService,
                        LobbySessionService sessionService, LobbyConfig config) {
        this.messages = messages;
        this.queueService = queueService;
        this.sessionService = sessionService;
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
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return true;
        }
        if (args.length == 0 || "status".equalsIgnoreCase(args[0])) {
            showStatus(player);
            return true;
        }
        if ("leave".equalsIgnoreCase(args[0])) {
            queueService.leave(player,true);
            sessionService.giveLobbyItems(player);
            return true;
        }
        if ("help".equalsIgnoreCase(args[0])) {
            for (String line : messages.getList("queue.help")) {
                player.sendMessage(line);
            }
            return true;
        }
        if ("join".equalsIgnoreCase(args[0]) && args.length < 2) {
            for (String line : messages.getList("queue.help")) {
                player.sendMessage(line);
            }
            return true;
        }
        String gameId = "join".equalsIgnoreCase(args[0]) ? args[1] : args[0];
        GameDefinition game = config.getGame(gameId);
        if (game == null) {
            player.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return true;
        }
        if (queueService.join(player,game)) {
            sessionService.giveLobbyItems(player);
        }
        return true;
    }

    private void showStatus(Player player) {
        QueueEntry entry = queueService.getEntry(player.getUniqueId());
        PendingQueueRequest pending = queueService.getPending(player.getUniqueId());
        if (entry == null && pending == null) {
            player.sendMessage(LobbyText.prefixed(messages,"queue.empty"));
            return;
        }
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        if (entry == null) {
            placeholders.put("game",pending.getGameId());
            placeholders.put("state",queueService.displayStatus("PENDING"));
            placeholders.put("position","--");
            placeholders.put("wait",LobbyText.plain(messages,"time.unknown"));
        } else {
            placeholders.put("game",entry.getGameId());
            placeholders.put("state",queueService.displayStatus(entry.getStatus()));
            placeholders.put("position",entry.getPosition() <= 0 ? "--" : String.valueOf(entry.getPosition()));
            placeholders.put("wait",TimeFormatUtil.formatMillis(messages,entry.getEstimatedWaitMillis()));
        }
        player.sendMessage(LobbyText.prefixed(messages,"queue.status",placeholders));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 1) {
            addIfStarts(result,args[0],"join");
            addIfStarts(result,args[0],"leave");
            addIfStarts(result,args[0],"status");
            addIfStarts(result,args[0],"help");
            for (GameDefinition game : config.getGames()) {
                addIfStarts(result,args[0],game.getGameId());
            }
        } else if (args.length == 2 && "join".equalsIgnoreCase(args[0])) {
            for (GameDefinition game : config.getGames()) {
                addIfStarts(result,args[1],game.getGameId());
            }
        }
        return result;
    }

    private void addIfStarts(List<String> result, String typed, String value) {
        if (value != null && value.toLowerCase(Locale.ROOT).startsWith(typed == null ? "" : typed.toLowerCase(Locale.ROOT))) {
            result.add(value);
        }
    }
}
