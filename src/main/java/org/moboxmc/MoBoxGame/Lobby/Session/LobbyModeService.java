package org.moboxmc.MoBoxGame.Lobby.Session;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.World.LobbyWorldService;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅游戏模式与飞行策略。
 *
 * 只处理当前大厅世界；游戏服和其他世界不会被修改。
 * 公共飞行权限 moboxgame.fly 由大厅和未来生存大服共用，当前类只负责大厅世界。
 */
public final class LobbyModeService {
    private final LibApi lib;
    private final LobbyWorldService worldService;
    private final Map<UUID,Boolean> flyStates;
    private volatile LobbyConfig config;
    private volatile LibTask checkTask;

    public LobbyModeService(LibApi lib, LobbyWorldService worldService, LobbyConfig config) {
        this.lib = lib;
        this.worldService = worldService;
        this.config = config;
        this.flyStates = new ConcurrentHashMap<UUID,Boolean>();
    }

    public void start() {
        applyAll();
        restartCheckTask();
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        applyAll();
        restartCheckTask();
    }

    public void shutdown() {
        if (checkTask != null) {
            checkTask.cancel();
            checkTask = null;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            Boolean state = flyStates.get(player.getUniqueId());
            if (Boolean.TRUE.equals(state) && player.isOnline()) {
                player.setAllowFlight(false);
                if (player.isFlying()) {
                    player.setFlying(false);
                }
            }
        }
        flyStates.clear();
    }

    public void applyOnJoin(Player player) {
        applyToPlayer(player);
    }

    public void applyOnRespawn(Player player) {
        applyToPlayer(player);
    }

    public void onQuit(UUID playerUuid) {
        if (playerUuid != null) {
            flyStates.remove(playerUuid);
        }
    }

    public boolean isEnabled() {
        return config.isFlyEnabled();
    }

    public boolean hasPermission(Player player) {
        if (player == null) {
            return false;
        }
        return LobbyPermissions.hasFlyPermission(config.getFlyPermission(),
                new LobbyPermissions.PermissionChecker() {
                    @Override
                    public boolean has(String permission) {
                        return player.hasPermission(permission);
                    }
                });
    }

    public boolean isFlyEnabled(Player player) {
        return player != null && config.isFlyEnabled() && hasPermission(player);
    }

    public boolean canToggleFlight(Player player) {
        return isFlyEnabled(player) && isLobbyPlayer(player)
                && isFlightAllowedInCurrentMode(player);
    }

    public boolean toggleFlight(Player player) {
        if (!canToggleFlight(player)) {
            return false;
        }
        boolean current = Boolean.TRUE.equals(flyStates.get(player.getUniqueId()));
        boolean next = !current;
        flyStates.put(player.getUniqueId(),Boolean.valueOf(next));
        applyFlight(player,next);
        return next;
    }

    public boolean isInLobby(Player player) {
        return isLobbyPlayer(player);
    }

    private void applyAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            applyToPlayer(player);
        }
    }

    private void applyToPlayer(Player player) {
        if (!isLobbyPlayer(player)) {
            return;
        }
        applyGameMode(player);
        applyFlight(player,null);
    }

    private void applyGameMode(Player player) {
        if (!config.isGamemodeEnabled() || isGamemodeBypassed(player)) {
            return;
        }
        GameMode target = parseGameMode(config.getGamemodeMode());
        if (player.getGameMode() != target) {
            player.setGameMode(target);
        }
    }

    private void applyFlight(Player player, Boolean requestedState) {
        if (!config.isFlyEnabled() || !hasPermission(player)) {
            Boolean previous = flyStates.remove(player.getUniqueId());
            if (Boolean.TRUE.equals(previous)) {
                disableFlight(player);
            }
            return;
        }
        Boolean state = requestedState;
        if (state == null) {
            state = flyStates.get(player.getUniqueId());
            if (state == null) {
                state = Boolean.FALSE;
                flyStates.put(player.getUniqueId(),state);
            }
        }
        boolean allowed = state.booleanValue() && isFlightAllowedInCurrentMode(player);
        if (allowed) {
            if (!player.getAllowFlight()) {
                player.setAllowFlight(true);
            }
        } else if (player.getAllowFlight()) {
            disableFlight(player);
        }
    }

    private void disableFlight(Player player) {
        player.setAllowFlight(false);
        if (player.isFlying()) {
            player.setFlying(false);
        }
    }

    private boolean isGamemodeBypassed(Player player) {
        return config.isGamemodeAdminBypass()
                && !config.getGamemodeBypassPermission().isEmpty()
                && player.hasPermission(config.getGamemodeBypassPermission());
    }

    public boolean isFlightAllowedInCurrentMode(Player player) {
        return player.getGameMode() != GameMode.ADVENTURE || config.isFlyAllowInAdventure();
    }

    private GameMode parseGameMode(String mode) {
        try {
            return GameMode.valueOf(mode == null ? "ADVENTURE" : mode.toUpperCase(Locale.ROOT));
        } catch (RuntimeException ignored) {
            return GameMode.ADVENTURE;
        }
    }

    private boolean isLobbyPlayer(Player player) {
        return player != null && player.isOnline() && worldService.isLobbyWorld(player.getWorld());
    }

    private void restartCheckTask() {
        if (checkTask != null) {
            checkTask.cancel();
            checkTask = null;
        }
        int seconds = config.getGamemodeCheckSeconds();
        if (seconds <= 0) {
            return;
        }
        checkTask = lib.getPlatform().getScheduler().runSyncTimer(new Runnable() {
            @Override
            public void run() {
                applyAll();
            }
        },seconds * 1000L,seconds * 1000L);
    }
}
