package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Menu.API.MenuApi;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * MoBoxGame-Menu 运行时适配器。仅在 Menu 插件和兼容 API 已存在时反射加载。
 */
public final class LobbyMenuAdapter implements LobbyMenuHandle {
    private static final String[] MENU_IDS = new String[] {
            LobbyMenuIds.MAIN,
            LobbyMenuIds.PROFILE,
            LobbyMenuIds.ROOMS,
            LobbyMenuIds.SPECTATE,
            LobbyMenuIds.VIP,
            LobbyMenuIds.LOBBY_SELECTOR
    };

    private final Plugin owner;
    private final MenuApi menuApi;
    private final LibLogger logger;
    private final List<LobbyMenuProvider> providers;
    private boolean registered;

    public LobbyMenuAdapter(Plugin owner, LobbyMenuView view, MenuApi menuApi, LibLogger logger) {
        if (owner == null || view == null || menuApi == null) {
            throw new IllegalArgumentException("大厅菜单适配器依赖不能为空");
        }
        this.owner = owner;
        this.menuApi = menuApi;
        this.logger = logger;
        this.providers = new ArrayList<LobbyMenuProvider>();
        for (int i = 0; i < MENU_IDS.length; i++) {
            providers.add(new LobbyMenuProvider(MENU_IDS[i],view));
        }
    }

    @Override
    public synchronized boolean register() {
        if (registered) {
            return true;
        }
        List<String> added = new ArrayList<String>();
        try {
            for (int i = 0; i < providers.size(); i++) {
                LobbyMenuProvider provider = providers.get(i);
                if (!menuApi.register(owner,provider)) {
                    rollback(added);
                    warn("大厅菜单 Provider 注册失败：" + provider.getMenuId());
                    return false;
                }
                added.add(provider.getMenuId());
            }
            registered = true;
            info("已注册大厅菜单 Provider：" + MENU_IDS.length + " 个");
            return true;
        } catch (RuntimeException e) {
            rollback(added);
            error("大厅菜单 Provider 注册异常",e);
            return false;
        } catch (LinkageError e) {
            rollback(added);
            error("大厅菜单 Provider 注册时发生 API 链接错误",e);
            return false;
        }
    }

    @Override
    public synchronized void reload() {
        shutdown();
        register();
    }

    @Override
    public synchronized void shutdown() {
        for (int i = 0; i < providers.size(); i++) {
            String menuId = providers.get(i).getMenuId();
            try {
                menuApi.unregister(owner,menuId);
            } catch (RuntimeException e) {
                warn("注销大厅菜单 Provider 失败：" + menuId + "，" + e.getMessage());
            } catch (LinkageError e) {
                warn("注销大厅菜单 Provider 发生链接错误：" + menuId);
            }
        }
        registered = false;
    }

    @Override
    public boolean open(Player player, String menuId, Map<String,Object> context) {
        if (!isAvailable()) {
            return false;
        }
        try {
            return menuApi.open(player,menuId,context);
        } catch (RuntimeException e) {
            error("打开大厅菜单失败：" + menuId,e);
            return false;
        } catch (LinkageError e) {
            error("打开大厅菜单时发生 API 链接错误：" + menuId,e);
            return false;
        }
    }

    @Override
    public boolean refresh(Player player) {
        if (!registered) {
            return false;
        }
        try {
            return menuApi.refresh(player);
        } catch (RuntimeException e) {
            warn("刷新大厅菜单失败：" + e.getMessage());
            return false;
        } catch (LinkageError e) {
            warn("刷新大厅菜单时发生 API 链接错误");
            return false;
        }
    }

    @Override
    public boolean isOpen(Player player, String menuId) {
        if (!registered) {
            return false;
        }
        try {
            return menuApi.isOpen(player,menuId);
        } catch (RuntimeException e) {
            return false;
        } catch (LinkageError e) {
            return false;
        }
    }

    @Override
    public boolean isAvailable() {
        if (!registered) {
            return false;
        }
        try {
            for (int i = 0; i < MENU_IDS.length; i++) {
                if (!menuApi.isRegistered(MENU_IDS[i])) {
                    return false;
                }
            }
            return true;
        } catch (RuntimeException e) {
            return false;
        } catch (LinkageError e) {
            return false;
        }
    }

    private void rollback(List<String> added) {
        for (int i = 0; i < added.size(); i++) {
            try {
                menuApi.unregister(owner,added.get(i));
            } catch (RuntimeException ignored) {
                //回滚失败不覆盖原始注册错误。
            } catch (LinkageError ignored) {
                //回滚失败不覆盖原始注册错误。
            }
        }
        registered = false;
    }

    private void info(String message) {
        if (logger != null) {
            logger.info(message);
        }
    }

    private void warn(String message) {
        if (logger != null) {
            logger.warn(message);
        }
    }

    private void error(String message, Throwable error) {
        if (logger != null) {
            logger.error(message,error);
        }
    }
}