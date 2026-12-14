package org.moboxmc.MoBoxGame.Lobby.Session;

import org.bukkit.Effect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.World.LobbyWorldService;

import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 玩家进入大厅后的无伤害烟雾效果。
 *
 * 只在大厅世界、玩家附近发送 SMOKE 粒子；不会生成实体、不播放药水效果、不会造成伤害。
 */
public final class LoginSmokeEffectService {
    private static final long START_DELAY_MILLIS = 1000L;

    private final LibApi lib;
    private final LobbyWorldService worldService;
    private final Map<UUID,LibTask> tasks;
    private final Random random;
    private volatile LobbyConfig config;
    private volatile String warnedSound;

    public LoginSmokeEffectService(LibApi lib, LobbyWorldService worldService, LobbyConfig config) {
        this.lib = lib;
        this.worldService = worldService;
        this.config = config;
        this.tasks = new ConcurrentHashMap<UUID,LibTask>();
        this.random = new Random();
        this.warnedSound = "";
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        cancelAll();
    }

    public void start(final Player player) {
        if (player == null) {
            return;
        }
        final LobbyConfig snapshot = this.config;
        if (snapshot == null || !snapshot.isLoginSmokeEnabled()) {
            return;
        }
        cancel(player.getUniqueId());
        int pulses = pulseCount(snapshot.getLoginSmokeDurationTicks(),
                snapshot.getLoginSmokeIntervalTicks());
        schedulePulse(player,snapshot,pulses,START_DELAY_MILLIS,true);
    }

    private void schedulePulse(final Player player, final LobbyConfig snapshot,
                               final int remainingPulses, long delayMillis, final boolean firstPulse) {
        final UUID playerUuid = player.getUniqueId();
        final LibTask[] taskHolder = new LibTask[1];
        taskHolder[0] = lib.getPlatform().getScheduler().runSyncLater(new Runnable() {
            @Override
            public void run() {
                if (tasks.get(playerUuid) == taskHolder[0]) {
                    tasks.remove(playerUuid);
                }
                if (!player.isOnline() || !worldService.isLobbyWorld(player.getWorld())) {
                    return;
                }
                emitPulse(player,snapshot);
                if (firstPulse) {
                    playSound(player,snapshot);
                }
                if (remainingPulses > 1) {
                    schedulePulse(player,snapshot,remainingPulses - 1,
                            snapshot.getLoginSmokeIntervalTicks() * 50L,false);
                }
            }
        },delayMillis);
        tasks.put(playerUuid,taskHolder[0]);
    }

    private void emitPulse(Player player, LobbyConfig snapshot) {
        if (snapshot.getLoginSmokeCount() <= 0) {
            return;
        }
        Location base = player.getLocation();
        double radius = snapshot.getLoginSmokeRadius();
        for (int i = 0; i < snapshot.getLoginSmokeCount(); i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = Math.sqrt(random.nextDouble()) * radius;
            double x = base.getX() + Math.cos(angle) * distance;
            double z = base.getZ() + Math.sin(angle) * distance;
            double y = base.getY() + 0.1D + random.nextDouble() * Math.max(0.1D, Math.min(radius,1.5D));
            try {
                base.getWorld().playEffect(new Location(base.getWorld(),x,y,z),Effect.SMOKE,0);
            } catch (RuntimeException e) {
                lib.getPlatform().getLogger().warn("大厅登录烟雾粒子发送失败：" + e.getMessage());
                return;
            }
        }
    }

    private void playSound(Player player, LobbyConfig snapshot) {
        String configured = snapshot.getLoginSmokeSound();
        if (configured == null || configured.trim().isEmpty()) {
            return;
        }
        try {
            Sound sound = Sound.valueOf(configured.trim().toUpperCase(Locale.ROOT));
            player.getWorld().playSound(player.getLocation(),sound,0.8F,1.0F);
        } catch (IllegalArgumentException e) {
            if (!configured.equals(warnedSound)) {
                warnedSound = configured;
                lib.getPlatform().getLogger().warn("大厅登录烟雾音效无效：" + configured);
            }
        }
    }

    public void cancel(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        LibTask task = tasks.remove(playerUuid);
        if (task != null) {
            task.cancel();
        }
    }

    public void cancelAll() {
        for (LibTask task : tasks.values()) {
            if (task != null) {
                task.cancel();
            }
        }
        tasks.clear();
    }

    /**
     * 计算实际粒子脉冲数；duration 为 0 时保留一次脉冲。
     */
    public static int pulseCount(int durationTicks, int intervalTicks) {
        if (durationTicks <= 0) {
            return 1;
        }
        int interval = Math.max(1,intervalTicks);
        return Math.max(1,durationTicks / interval + 1);
    }
}
