package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Level API 服务发现。
 *
 * Level 公共接口位于 {@code org.moboxmc.MoBoxGame.Level.API}。
 * Lobby 不直接编译依赖 Level，统一通过 Bukkit ServicesManager 获取接口。
 */
public final class LevelApiLookup {
    public static final String API_CLASS = "org.moboxmc.MoBoxGame.Level.API.MoBoxGameLevelApi";

    private LevelApiLookup() {
    }

    public static boolean isLevelApiClass(String className) {
        return API_CLASS.equals(className);
    }

    /**
     * 从 Bukkit ServicesManager 查找 Level API 服务。
     *
     * @return API 服务对象；未安装或未注册时返回 null
     */
    public static Object findRegisteredApi() {
        for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
            if (!isLevelApiClass(serviceClass.getName())) {
                continue;
            }
            RegisteredServiceProvider<?> registration =
                    Bukkit.getServicesManager().getRegistration(serviceClass);
            if (registration != null && registration.getProvider() != null) {
                return registration.getProvider();
            }
        }
        return null;
    }
}
