package org.moboxmc.MoBoxGame.Lobby.World;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.SpawnPoint;

/**
 * 大厅单世界时间与天气策略。
 *
 * 只处理出生点所在世界；未配置出生点时只处理主世界或玩家当前世界，
 * 不遍历、不修改服务器上的其他世界。
 */
public final class LobbyWorldService {
    private static final int DAY_TICKS = 24000;

    private final LibApi lib;
    private volatile LobbyConfig config;
    private volatile World activeWorld;

    public LobbyWorldService(LibApi lib, LobbyConfig config) {
        this.lib = lib;
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    /**
     * 插件启用或配置重载时应用大厅世界策略。
     */
    public void applyOnServerStart() {
        this.activeWorld = resolveLobbyWorld(null);
        apply(this.activeWorld);
    }

    /**
     * 玩家加入时只处理大厅世界，不处理玩家所在的游戏世界。
     */
    public void applyOnPlayerJoin(Player player) {
        if (this.activeWorld == null) {
            this.activeWorld = resolveLobbyWorld(player);
        }
        apply(this.activeWorld);
    }

    public World getLobbyWorld() {
        World world = this.activeWorld;
        return world == null ? resolveLobbyWorld(null) : world;
    }

    public boolean isLobbyWorld(World world) {
        return world != null && world.equals(this.activeWorld);
    }

    /**
     * 判断玩家是否离开大厅安全区。
     *
     * 只对当前大厅世界生效；世界边界、重生和跨服传送不会修改其他世界。
     */
    public boolean isOutsideSafeZone(Player player) {
        if (player == null || !config.isSafeZoneEnabled() || !isLobbyWorld(player.getWorld())) {
            return false;
        }
        SpawnPoint spawn = config.getSpawn();
        World lobbyWorld = resolveLobbyWorld(player);
        if (lobbyWorld == null || !lobbyWorld.equals(player.getWorld())) {
            return false;
        }
        double spawnX = spawn != null && spawn.isConfigured() && lobbyWorld.getName().equals(spawn.getWorld())
                ? spawn.getX() : lobbyWorld.getSpawnLocation().getX();
        double spawnZ = spawn != null && spawn.isConfigured() && lobbyWorld.getName().equals(spawn.getWorld())
                ? spawn.getZ() : lobbyWorld.getSpawnLocation().getZ();
        double deltaX = player.getLocation().getX() - spawnX;
        double deltaZ = player.getLocation().getZ() - spawnZ;
        double radius = config.getSafeZoneRadius();
        boolean outsideRadius = deltaX * deltaX + deltaZ * deltaZ > radius * radius;
        return outsideRadius || player.getLocation().getY() < config.getSafeZoneMinY();
    }

    private World resolveLobbyWorld(Player player) {
        SpawnPoint spawn = config.getSpawn();
        if (spawn != null && spawn.isConfigured()) {
            World spawnWorld = Bukkit.getWorld(spawn.getWorld());
            if (spawnWorld != null) {
                return spawnWorld;
            }
        }
        World current = this.activeWorld;
        if (current != null) {
            return current;
        }
        if (player != null && player.isOnline()) {
            return player.getWorld();
        }
        if (!Bukkit.getWorlds().isEmpty()) {
            return Bukkit.getWorlds().get(0);
        }
        return null;
    }

    private void apply(World world) {
        if (world == null) {
            if (config.isFixedTimeEnabled()) {
                lib.getPlatform().getLogger().warn("大厅固定时间已启用，但找不到可应用的大厅世界");
            }
            return;
        }
        if (config.isFixedTimeEnabled()) {
            world.setGameRuleValue("doDaylightCycle","false");
            world.setFullTime(normalizeTime(config.getFixedTime()));
        }
        if (config.isDisableWeatherCycle()) {
            world.setGameRuleValue("doWeatherCycle","false");
        }
        if (config.isClearWeather()) {
            world.setStorm(false);
            world.setThundering(false);
            world.setWeatherDuration(0);
            world.setThunderDuration(0);
        }
    }

    /**
     * 将配置时间归一化到 Minecraft 的一日时间范围。
     */
    public static int normalizeTime(int time) {
        int normalized = time % DAY_TICKS;
        return normalized < 0 ? normalized + DAY_TICKS : normalized;
    }
}
