package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Points API 服务发现。Points 插件是可选依赖，只通过 ServicesManager 获取。
 */
public final class PointsApiLookup {
    public static final String API_CLASS = "org.moboxmc.MoBoxGame.Points.API.PointsApi";

    private PointsApiLookup() {
    }

    public static boolean isPointsApiClass(String className) {
        return API_CLASS.equals(className);
    }

    public static Object findRegisteredApi() {
        for (Class<?> serviceClass : Bukkit.getServicesManager().getKnownServices()) {
            if (!isPointsApiClass(serviceClass.getName())) {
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
