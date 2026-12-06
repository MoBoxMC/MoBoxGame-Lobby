package org.moboxmc.MoBoxGame.Lobby.API;

import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload;
import org.moboxmc.MoBoxGame.Lobby.Profile.LobbyProfile;

import java.util.UUID;

/**
 * MoBoxGame-Lobby 对外只读接口。
 *
 * 其他插件可通过 Bukkit.getPluginManager().getPlugin("MoBoxGame-Lobby")
 * 转换为 MoBoxGameLobby 后获取本接口。
 */
public interface LobbyApi {
    LobbyProfile getProfile(UUID playerUuid);

    boolean isInQueue(UUID playerUuid);

    RoomListSnapshotPayload getRoomSnapshot(String gameId);

    void setLevelProvider(LobbyLevelProvider provider);

    void setVipProvider(LobbyVipProvider provider);

    void reload();
}
