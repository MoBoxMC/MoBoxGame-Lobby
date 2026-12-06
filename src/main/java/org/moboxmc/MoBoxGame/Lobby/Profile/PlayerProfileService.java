package org.moboxmc.MoBoxGame.Lobby.Profile;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelProvider;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipProvider;
import org.moboxmc.MoBoxGame.Lobby.Compat.LevelApiProvider;
import org.moboxmc.MoBoxGame.Lobby.Compat.VipApiLobbyProvider;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅玩家资料聚合服务。
 *
 * Level 与 VIP 都是可选依赖：
 * - 优先读取 Bukkit ServicesManager 中注册的 Provider；
 * - Level 自动接入 MoBoxGame-Level，缺少时显示占位文本；
 * - VIP 自动接入 MoBoxGame-VIP 的 VipApi，缺少时按配置权限回退。
 */
public final class PlayerProfileService {
    private final Plugin plugin;
    private final MoBoxGameLib lib;
    private final Map<UUID,LobbyProfile> profiles;
    private volatile LobbyConfig config;
    private volatile LobbyLevelProvider levelProvider;
    private volatile LobbyVipProvider vipProvider;

    public PlayerProfileService(Plugin plugin, MoBoxGameLib lib, LobbyConfig config) {
        this.plugin = plugin;
        this.lib = lib;
        this.config = config;
        this.profiles = new ConcurrentHashMap<UUID,LobbyProfile>();
        discoverProviders();
    }

    /**
     * 重新发现 Bukkit 服务中的可选 Provider。
     */
    public void discoverProviders() {
        RegisteredServiceProvider<LobbyLevelProvider> levelRegistration =
                Bukkit.getServicesManager().getRegistration(LobbyLevelProvider.class);
        if (levelRegistration != null) {
            this.levelProvider = levelRegistration.getProvider();
        }
        RegisteredServiceProvider<LobbyVipProvider> vipRegistration =
                Bukkit.getServicesManager().getRegistration(LobbyVipProvider.class);
        if (vipRegistration != null) {
            this.vipProvider = vipRegistration.getProvider();
        }
        if (levelProvider == null) {
            attachMoBoxGameLevel();
        }
        if (vipProvider == null) {
            attachMoBoxGameVip();
        }
        lib.getPlatform().getLogger().info("大厅资料 Provider：Level="
                + providerName(levelProvider) + "，VIP=" + providerName(vipProvider));
    }

    private void attachMoBoxGameLevel() {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("MoBoxGame-Level")) {
            return;
        }
        try {
            org.bukkit.plugin.Plugin levelPlugin = Bukkit.getPluginManager().getPlugin("MoBoxGame-Level");
            if (levelPlugin == null || !levelPlugin.isEnabled()) {
                return;
            }
            this.levelProvider = new LevelApiProvider(levelPlugin,lib.getPlatform().getScheduler(),
                    lib.getPlatform().getLogger(),config.getLevelCacheSeconds() * 1000L);
            lib.getPlatform().getLogger().info("已自动接入 MoBoxGame-Level 公开 API");
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().warn("自动接入 MoBoxGame-Level 失败：" + e.getMessage());
        }
    }

    private void attachMoBoxGameVip() {
        if (!config.isVipUseApi()
                || !plugin.getServer().getPluginManager().isPluginEnabled("MoBoxGame-VIP")) {
            return;
        }
        try {
            Class<?> vipApiClass = null;
            for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
                if ("org.moboxmc.MoBoxGame.VIP.API.VipApi".equals(serviceClass.getName())) {
                    vipApiClass = serviceClass;
                    break;
                }
            }
            if (vipApiClass == null) {
                return;
            }
            RegisteredServiceProvider<?> registration =
                    Bukkit.getServicesManager().getRegistration(vipApiClass);
            if (registration == null || registration.getProvider() == null) {
                return;
            }
            this.vipProvider = new VipApiLobbyProvider(registration.getProvider(),
                    lib.getPlatform().getLogger(),config.getVipFallbackLabel());
            lib.getPlatform().getLogger().info("已自动接入 MoBoxGame-VIP 公开 API");
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().warn("自动接入 MoBoxGame-VIP 失败：" + e.getMessage());
        }
    }

    public void reload(LobbyConfig newConfig) {
        if (!newConfig.isLevelEnabled() && this.levelProvider instanceof LevelApiProvider) {
            this.levelProvider = null;
        }
        if (!newConfig.isVipUseApi() && this.vipProvider instanceof VipApiLobbyProvider) {
            this.vipProvider = null;
        }
        this.config = newConfig;
        this.profiles.clear();
        discoverProviders();
    }

    /**
     * 刷新并返回玩家资料。
     *
     * 必须在 Bukkit 主线程调用，权限回退依赖 Player 对象。
     */
    public LobbyProfile refresh(Player player) {
        if (player == null) {
            return null;
        }
        LobbyConfig snapshot = this.config;
        LobbyProfile profile = new LobbyProfile(player.getUniqueId(),player.getName());
        profile.setUpdatedAt(System.currentTimeMillis());

        LobbyLevelData levelData = loadLevelData(player,snapshot);
        if (levelData != null) {
            profile.setLevelAvailable(true);
            profile.setPoints(levelData.getPoints());
            profile.setLevel(levelData.getLevel());
            profile.setExperience(levelData.getExperience());
        } else {
            profile.setLevelAvailable(false);
            profile.setPoints(0L);
            profile.setLevel(0);
            profile.setExperience(0L);
        }

        LobbyVipData vipData = loadVipData(player,snapshot);
        if (vipData != null) {
            profile.setVipActive(vipData.isActive());
            profile.setVipLevel(vipData.getVipLevel());
            profile.setVipExpiresAt(vipData.getExpiresAt());
            profile.setVipLabel(vipData.getLabel());
        } else {
            boolean active = hasFallbackVip(player,snapshot);
            profile.setVipActive(active);
            profile.setVipLevel(active ? 1 : 0);
            profile.setVipExpiresAt(0L);
            profile.setVipLabel(active ? snapshot.getVipFallbackLabel() : "");
        }
        this.profiles.put(player.getUniqueId(),profile);
        return profile;
    }

    public LobbyProfile getProfile(Player player) {
        if (player == null) {
            return null;
        }
        LobbyProfile profile = this.profiles.get(player.getUniqueId());
        if (profile == null) {
            return refresh(player);
        }
        return profile;
    }

    public LobbyProfile getCachedProfile(UUID playerUuid) {
        return playerUuid == null ? null : this.profiles.get(playerUuid);
    }

    public boolean isVip(Player player) {
        if (player == null) {
            return false;
        }
        LobbyProfile profile = getProfile(player);
        return profile != null && profile.isVipActive();
    }

    public void remove(UUID playerUuid) {
        if (playerUuid != null) {
            this.profiles.remove(playerUuid);
        }
    }

    public List<String> getVipLabels(Player player) {
        List<String> labels = new ArrayList<String>();
        if (player == null || !player.isOnline()) {
            return labels;
        }
        for (String permission : config.getVipPermissions()) {
            if (player.hasPermission(permission)) {
                labels.add(permission);
            }
        }
        return labels;
    }

    public LobbyLevelProvider getLevelProvider() {
        return levelProvider;
    }

    public LobbyVipProvider getVipProvider() {
        return vipProvider;
    }

    public void setLevelProvider(LobbyLevelProvider provider) {
        this.levelProvider = provider;
        this.profiles.clear();
        lib.getPlatform().getLogger().info("大厅 Level Provider 已设置为 " + providerName(provider));
    }

    public void setVipProvider(LobbyVipProvider provider) {
        this.vipProvider = provider;
        this.profiles.clear();
        lib.getPlatform().getLogger().info("大厅 VIP Provider 已设置为 " + providerName(provider));
    }

    private LobbyLevelData loadLevelData(Player player, LobbyConfig snapshot) {
        if (!snapshot.isLevelEnabled()) {
            return null;
        }
        LobbyLevelProvider provider = this.levelProvider;
        if (provider == null) {
            return null;
        }
        try {
            return provider.getLevelData(player.getUniqueId(),player.getName());
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().warn("读取 Level Provider 失败：" + e.getMessage());
            return null;
        }
    }

    private LobbyVipData loadVipData(Player player, LobbyConfig snapshot) {
        if (!snapshot.isVipEnabled()) {
            return new LobbyVipData(false,"",0,0L);
        }
        LobbyVipProvider provider = this.vipProvider;
        if (provider == null) {
            return null;
        }
        try {
            return provider.getVipData(player.getUniqueId(),player.getName());
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().warn("读取 VIP Provider 失败：" + e.getMessage());
            return null;
        }
    }

    private boolean hasFallbackVip(Player player, LobbyConfig snapshot) {
        if (!snapshot.isVipEnabled() || !snapshot.isVipPermissionFallback()) {
            return false;
        }
        for (String permission : snapshot.getVipPermissions()) {
            if (player.hasPermission(permission)) {
                return true;
            }
        }
        return false;
    }

    private String providerName(Object provider) {
        return provider == null ? "未接入" : provider.getClass().getName();
    }
}
