package org.moboxmc.MoBoxGame.Lobby.Room;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomSummary;
import org.moboxmc.MoBoxGame.Lobby.Config.GameDefinition;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Network.NetworkService;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 房间缓存查询、刷新与聊天栏展示服务。
 */
public final class RoomService {
    private final MessageService messages;
    private final NetworkService network;
    private final RoomCache roomCache;
    private final QueueService queueService;
    private volatile LobbyConfig config;

    public RoomService(MessageService messages, NetworkService network, RoomCache roomCache,
                       QueueService queueService, LobbyConfig config) {
        this.messages = messages;
        this.network = network;
        this.roomCache = roomCache;
        this.queueService = queueService;
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    public void requestAll(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        List<GameDefinition> games = config.getGames();
        for (int i = 0; i < games.size(); i++) {
            network.requestRoomList(player,games.get(i).getGameId());
        }
    }

    public void request(Player player, String gameId) {
        if (player == null || gameId == null) {
            return;
        }
        GameDefinition game = config.getGame(gameId);
        if (game == null) {
            return;
        }
        network.requestRoomList(player,gameId);
    }

    public void sendSummary(CommandSender sender, String gameId) {
        if (sender == null) {
            return;
        }
        if (gameId == null || gameId.trim().isEmpty()) {
            sender.sendMessage(LobbyText.prefixed(messages,"rooms.header-all"));
            List<GameDefinition> games = config.getGames();
            for (int i = 0; i < games.size(); i++) {
                GameDefinition game = games.get(i);
                RoomListSnapshotPayload snapshot = roomCache.getSnapshot(game.getGameId());
                int total = snapshot == null || snapshot.getRooms() == null ? 0 : snapshot.getRooms().size();
                int joinable = roomCache.countJoinable(game.getGameId());
                Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
                placeholders.put("game",game.getGameId());
                placeholders.put("joinable",String.valueOf(joinable));
                placeholders.put("total",String.valueOf(total));
                placeholders.put("queue",String.valueOf(queueService.getQueueCount(game.getGameId())));
                sender.sendMessage(LobbyText.plain(messages,"rooms.summary-line",placeholders));
            }
            return;
        }

        GameDefinition game = config.getGame(gameId);
        if (game == null) {
            sender.sendMessage(LobbyText.prefixed(messages,"rooms.unknown-game",gameId));
            return;
        }
        List<RoomSummary> rooms = roomCache.getRooms(gameId);
        Map<String,Object> header = new LinkedHashMap<String,Object>();
        header.put("game",gameId);
        sender.sendMessage(LobbyText.prefixed(messages,"rooms.header-game",header));
        if (rooms.isEmpty()) {
            sender.sendMessage(LobbyText.prefixed(messages,"rooms.empty"));
            return;
        }
        int max = Math.min(rooms.size(),config.getRoomMaxDisplay());
        for (int i = 0; i < max; i++) {
            RoomSummary room = rooms.get(i);
            Map<String,Object> placeholders = roomPlaceholders(room,game);
            sender.sendMessage(LobbyText.plain(messages,"rooms.room-line",placeholders));
        }
        if (rooms.size() > max) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("remaining",String.valueOf(rooms.size() - max));
            sender.sendMessage(LobbyText.prefixed(messages,"rooms.more",placeholders));
        }
    }

    public Map<String,Object> roomPlaceholders(RoomSummary room, GameDefinition game) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        String state = room.getState() == null ? "OFFLINE" : room.getState();
        String stateLabel = stateLabel(state);
        String gameId = room.getGameId();
        if ((gameId == null || gameId.isEmpty()) && game != null) {
            gameId = game.getGameId();
        }
        String mapId = room.getMapId() == null || room.getMapId().trim().isEmpty() ? "-" : room.getMapId();
        placeholders.put("room_id",room.getRoomId());
        placeholders.put("game",gameId == null ? "" : gameId);
        placeholders.put("map",mapId);
        placeholders.put("state",stateLabel);
        placeholders.put("state_color",stateColor(state));
        placeholders.put("online",String.valueOf(room.getOnline()));
        placeholders.put("reserved",String.valueOf(room.getReserved()));
        placeholders.put("max",String.valueOf(room.getMax()));
        placeholders.put("joinable",joinableLabel(room.isJoinable()));
        placeholders.put("joinable_color",room.isJoinable() ? ChatColor.GREEN.toString() : ChatColor.RED.toString());
        return placeholders;
    }

    public String stateLabel(String state) {
        String key = "room-state." + (state == null ? "OFFLINE" : state);
        if (messages.contains(key)) {
            return LobbyText.plain(messages,key);
        }
        return state == null ? "未知" : state;
    }

    public String stateColor(String state) {
        if ("OFFLINE".equals(state) || "DRAINING".equals(state)) {
            return ChatColor.RED.toString();
        }
        if ("RUNNING".equals(state) || "ENDING".equals(state) || "RESETTING".equals(state)) {
            return ChatColor.YELLOW.toString();
        }
        if ("WAITING".equals(state) || "IDLE".equals(state)) {
            return ChatColor.GREEN.toString();
        }
        return ChatColor.GRAY.toString();
    }

    private String joinableLabel(boolean joinable) {
        return LobbyText.plain(messages,joinable ? "rooms.yes" : "rooms.no");
    }

    public List<RoomSummary> sortedRooms(String gameId) {
        List<RoomSummary> rooms = roomCache.getRooms(gameId);
        sortRooms(rooms);
        return rooms;
    }

    public List<RoomSummary> sortedSpectateRooms(String gameId) {
        List<RoomSummary> result = new ArrayList<RoomSummary>();
        if (gameId == null) {
            for (GameDefinition game : config.getGames()) {
                if (!game.isSpectateEnabled()) {
                    continue;
                }
                List<RoomSummary> rooms = roomCache.getRooms(game.getGameId());
                for (RoomSummary room : rooms) {
                    if (isSpectateCandidate(room)) {
                        result.add(room);
                    }
                }
            }
        } else {
            GameDefinition game = config.getGame(gameId);
            if (game != null && game.isSpectateEnabled()) {
                List<RoomSummary> rooms = roomCache.getRooms(gameId);
                for (RoomSummary room : rooms) {
                    if (isSpectateCandidate(room)) {
                        result.add(room);
                    }
                }
            }
        }
        sortRooms(result);
        return result;
    }

    private boolean isSpectateCandidate(RoomSummary room) {
        String state = room.getState();
        return "RUNNING".equals(state)
                || "WAITING".equals(state)
                || "COUNTDOWN".equals(state)
                || "ENDING".equals(state);
    }

    private void sortRooms(List<RoomSummary> rooms) {
        java.util.Collections.sort(rooms,new java.util.Comparator<RoomSummary>() {
            @Override
            public int compare(RoomSummary left, RoomSummary right) {
                if (left.isJoinable() != right.isJoinable()) {
                    return left.isJoinable() ? -1 : 1;
                }
                int leftRank = stateRank(left.getState());
                int rightRank = stateRank(right.getState());
                if (leftRank != rightRank) {
                    return leftRank < rightRank ? -1 : 1;
                }
                String leftId = left.getRoomId() == null ? "" : left.getRoomId();
                String rightId = right.getRoomId() == null ? "" : right.getRoomId();
                return leftId.compareTo(rightId);
            }
        });
    }

    private int stateRank(String state) {
        if ("IDLE".equals(state)) {
            return 0;
        }
        if ("WAITING".equals(state)) {
            return 1;
        }
        if ("COUNTDOWN".equals(state)) {
            return 2;
        }
        if ("RUNNING".equals(state)) {
            return 3;
        }
        if ("ENDING".equals(state)) {
            return 4;
        }
        if ("RESETTING".equals(state)) {
            return 5;
        }
        return 6;
    }
}
