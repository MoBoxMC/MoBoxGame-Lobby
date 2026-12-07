package org.moboxmc.MoBoxGame.Lobby.Session;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.World.LobbyWorldService;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅玩家实体可见性服务。
 *
 * 只对大厅世界内的玩家调用 hidePlayer/showPlayer，不修改其他世界。
 * 刷新任务只重放隐藏状态，供 Tab 插件刷新后恢复其自身列表。
 */
public final class PlayerVisibilityService {
    private final LibApi lib;
    private final LobbyWorldService worldService;
    private final Map<UUID,Boolean> hiddenStates;
    private volatile LobbyConfig config;
    private volatile LibTask refreshTask;

    public PlayerVisibilityService(LibApi lib, LobbyWorldService worldService, LobbyConfig config) {
        this.lib = lib;
        this.worldService = worldService;
        this.config = config;
        this.hiddenStates = new ConcurrentHashMap<UUID,Boolean>();
    }

    public void start() {
        replayAll(true);
        restartRefreshTask();
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        if (!newConfig.isHideEnabled()) {
            showAll();
            hiddenStates.clear();
        } else {
            replayAll(false);
        }
        restartRefreshTask();
    }

    public void shutdown() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        showAll();
        hiddenStates.clear();
    }

    public boolean isEnabled() {
        return config.isHideEnabled();
    }

    public boolean isInLobby(Player player) {
        return isLobbyPlayer(player);
    }

    public boolean toggle(Player player) {
        if (player == null || !config.isHideEnabled() || !isLobbyPlayer(player)) {
            return false;
        }
        boolean hidden = !isHidden(player.getUniqueId());
        hiddenStates.put(player.getUniqueId(),Boolean.valueOf(hidden));
        applyForViewer(player,hidden);
        return hidden;
    }

    public boolean isHidden(UUID playerUuid) {
        return playerUuid != null && Boolean.TRUE.equals(hiddenStates.get(playerUuid));
    }

    public boolean isHidden(Player player) {
        return player != null && isHidden(player.getUniqueId());
    }

    public String statusText(MessageService messages, Player player) {
        String key = isHidden(player) ? "hide.status-hidden" : "hide.status-visible";
        return LobbyText.plain(messages,key);
    }

    public int getHiddenCount() {
        int count = 0;
        for (Boolean hidden : hiddenStates.values()) {
            if (Boolean.TRUE.equals(hidden)) {
                count++;
            }
        }
        return count;
    }

    public void applyOnJoin(Player player) {
        if (player == null) {
            return;
        }
        if (!config.isHideEnabled() || !isLobbyPlayer(player)) {
            hiddenStates.remove(player.getUniqueId());
            return;
        }
        Boolean previous = hiddenStates.get(player.getUniqueId());
        boolean hidden = previous == null ? config.isHideDefaultHidden() : previous.booleanValue();
        hiddenStates.put(player.getUniqueId(),Boolean.valueOf(hidden));
        applyForViewer(player,hidden);

        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getUniqueId().equals(player.getUniqueId()) || !isHidden(viewer)) {
                continue;
            }
            if (isLobbyPlayer(viewer)) {
                viewer.hidePlayer(player);
            }
        }
    }

    public void onQuit(UUID playerUuid) {
        if (playerUuid != null) {
            hiddenStates.remove(playerUuid);
            refreshHiddenViewers();
        }
    }

    public void refreshHiddenViewers() {
        if (!config.isHideEnabled()) {
            return;
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (isLobbyPlayer(viewer) && isHidden(viewer)) {
                applyForViewer(viewer,true);
            }
        }
    }

    private void replayAll(boolean resetStates) {
        if (resetStates) {
            hiddenStates.clear();
        }
        if (!config.isHideEnabled()) {
            showAll();
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!isLobbyPlayer(player) || hiddenStates.containsKey(player.getUniqueId())) {
                continue;
            }
            hiddenStates.put(player.getUniqueId(),Boolean.valueOf(config.isHideDefaultHidden()));
        }
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (isLobbyPlayer(viewer)) {
                applyForViewer(viewer,isHidden(viewer));
            }
        }
    }

    private void applyForViewer(Player viewer, boolean hidden) {
        if (viewer == null || !viewer.isOnline() || !isLobbyPlayer(viewer)) {
            return;
        }
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.getUniqueId().equals(viewer.getUniqueId()) || !isLobbyPlayer(target)) {
                continue;
            }
            if (hidden) {
                viewer.hidePlayer(target);
            } else {
                viewer.showPlayer(target);
            }
        }
    }

    private void showAll() {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!isLobbyPlayer(viewer)) {
                continue;
            }
            for (Player target : Bukkit.getOnlinePlayers()) {
                if (!target.getUniqueId().equals(viewer.getUniqueId()) && isLobbyPlayer(target)) {
                    viewer.showPlayer(target);
                }
            }
        }
    }

    private void restartRefreshTask() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        int seconds = config.getHideRefreshSeconds();
        if (seconds <= 0 || !config.isHideEnabled()) {
            return;
        }
        refreshTask = lib.getPlatform().getScheduler().runSyncTimer(new Runnable() {
            @Override
            public void run() {
                refreshHiddenViewers();
            }
        },seconds * 1000L,seconds * 1000L);
    }

    private boolean isLobbyPlayer(Player player) {
        return player != null && player.isOnline() && worldService.isLobbyWorld(player.getWorld());
    }

}
