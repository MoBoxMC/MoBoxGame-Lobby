package org.moboxmc.MoBoxGame.Lobby.Command;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelProvider;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipProvider;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Menu.MenuService;
import org.moboxmc.MoBoxGame.Lobby.MoBoxGameLobby;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomCache;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyItemFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /lobby 管理命令。
 */
public final class LobbyCommand implements CommandExecutor, TabCompleter {
    private final MoBoxGameLobby plugin;
    private final LibApi lib;
    private final MessageService messages;
    private final MenuService menuService;
    private final RoomService roomService;
    private final RoomCache roomCache;
    private final QueueService queueService;
    private final LobbySessionService sessionService;
    private final PlayerProfileService profileService;
    private volatile LobbyConfig config;

    public LobbyCommand(MoBoxGameLobby plugin, LibApi lib, MessageService messages, MenuService menuService,
                        RoomService roomService, RoomCache roomCache, QueueService queueService,
                        LobbySessionService sessionService, PlayerProfileService profileService,
                        LobbyConfig config) {
        this.plugin = plugin;
        this.lib = lib;
        this.messages = messages;
        this.menuService = menuService;
        this.roomService = roomService;
        this.roomCache = roomCache;
        this.queueService = queueService;
        this.sessionService = sessionService;
        this.profileService = profileService;
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(LobbyPermissions.ADMIN)) {
            sender.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return true;
        }
        if (args.length == 0 || "help".equalsIgnoreCase(args[0])) {
            showHelp(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("reload".equals(sub)) {
            if (plugin.reloadLobby()) {
                sender.sendMessage(LobbyText.prefixed(messages,"general.reload-success"));
            } else {
                Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
                placeholders.put("reason",plugin.getLastReloadError());
                sender.sendMessage(LobbyText.prefixed(messages,"general.reload-failed",placeholders));
            }
            return true;
        }
        if ("status".equals(sub)) {
            showStatus(sender);
            return true;
        }
        if ("menu".equals(sub)) {
            openMenu(sender,args);
            return true;
        }
        if ("rooms".equals(sub)) {
            String gameId = args.length > 1 ? args[1] : null;
            if (gameId != null && config.getGame(gameId) == null) {
                sender.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
                return true;
            }
            if (sender instanceof Player) {
                if (gameId == null) {
                    roomService.requestAll((Player) sender);
                } else {
                    roomService.request((Player) sender,gameId);
                }
            }
            roomService.sendSummary(sender,gameId);
            return true;
        }
        if ("queue".equals(sub) && args.length >= 3 && "clear".equalsIgnoreCase(args[1])) {
            clearQueue(sender,args[2]);
            return true;
        }
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("command",label);
        sender.sendMessage(LobbyText.prefixed(messages,"general.unknown-command",placeholders));
        return true;
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage(LobbyText.prefixed(messages,"admin.header"));
        List<String> help = messages.getList("admin.help");
        for (String line : help) {
            sender.sendMessage(line);
        }
    }

    private void showStatus(CommandSender sender) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("server",config.getServerId());
        placeholders.put("lib_version",lib.getVersion());
        placeholders.put("protocol",String.valueOf(lib.getProtocolVersion()));
        placeholders.put("games",String.valueOf(config.getGames().size()));
        placeholders.put("queues",String.valueOf(queueService.getQueuedCount()));
        placeholders.put("rooms",String.valueOf(roomCache.countAllRooms()));
        placeholders.put("players",String.valueOf(Bukkit.getOnlinePlayers().size()));
        LobbyLevelProvider levelProvider = profileService.getLevelProvider();
        LobbyVipProvider vipProvider = profileService.getVipProvider();
        placeholders.put("level_provider",levelProvider == null
                ? LobbyText.plain(messages,"admin.provider-missing")
                : LobbyText.plain(messages,"admin.provider-installed"));
        placeholders.put("vip_provider",vipProvider == null
                ? LobbyText.plain(messages,"admin.provider-missing")
                : LobbyText.plain(messages,"admin.provider-installed"));
        sender.sendMessage(LobbyText.prefixed(messages,"admin.header"));
        List<String> lines = messages.getList("admin.status");
        for (String line : lines) {
            sender.sendMessage(LobbyItemFactory.format(line,placeholders));
        }
    }

    private void openMenu(CommandSender sender, String[] args) {
        Player target;
        if (args.length >= 2) {
            target = Bukkit.getPlayerExact(args[1]);
        } else if (sender instanceof Player) {
            target = (Player) sender;
        } else {
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-only"));
            return;
        }
        if (target == null || !target.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("player",args.length >= 2 ? args[1] : "");
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-offline",placeholders));
            return;
        }
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("player",target.getName());
        if (menuService.openMain(target)) {
            sender.sendMessage(LobbyText.prefixed(messages,"admin.menu-opened",placeholders));
        } else {
            sender.sendMessage(LobbyText.prefixed(messages,"admin.menu-open-failed",placeholders));
        }
    }

    private void clearQueue(CommandSender sender, String playerName) {
        Player target = Bukkit.getPlayerExact(playerName);
        if (target == null || !target.isOnline()) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("player",playerName);
            sender.sendMessage(LobbyText.prefixed(messages,"general.player-offline",placeholders));
            return;
        }
        queueService.clearLocal(target.getUniqueId());
        sessionService.giveLobbyItems(target);
        target.sendMessage(LobbyText.prefixed(messages,"queue.admin-cleared"));
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("player",target.getName());
        sender.sendMessage(LobbyText.prefixed(messages,"admin.local-queue-cleared",placeholders));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 1) {
            add(result,args[0],"help");
            add(result,args[0],"reload");
            add(result,args[0],"status");
            add(result,args[0],"menu");
            add(result,args[0],"rooms");
            add(result,args[0],"queue");
        } else if (args.length == 2 && "menu".equalsIgnoreCase(args[0])) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                add(result,args[1],player.getName());
            }
        } else if (args.length == 2 && "rooms".equalsIgnoreCase(args[0])) {
            for (org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition game : config.getGames()) {
                add(result,args[1],game.getGameId());
            }
        } else if (args.length == 2 && "queue".equalsIgnoreCase(args[0])) {
            add(result,args[1],"clear");
        } else if (args.length == 3 && "queue".equalsIgnoreCase(args[0])) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                add(result,args[2],player.getName());
            }
        }
        return result;
    }

    private void add(List<String> result, String typed, String value) {
        String prefix = typed == null ? "" : typed.toLowerCase(Locale.ROOT);
        if (value != null && value.toLowerCase(Locale.ROOT).startsWith(prefix)) {
            result.add(value);
        }
    }
}
