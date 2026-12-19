package org.moboxmc.MoBoxGame.Lobby.Menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.moboxmc.MoBoxGame.Menu.API.IconSpec;
import org.moboxmc.MoBoxGame.Menu.API.MenuAction;
import org.moboxmc.MoBoxGame.Menu.API.MenuActionHandler;
import org.moboxmc.MoBoxGame.Menu.API.MenuCanvas;
import org.moboxmc.MoBoxGame.Menu.API.MenuClick;
import org.moboxmc.MoBoxGame.Menu.API.MenuContext;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;
import org.moboxmc.MoBoxGame.Menu.API.Pagination;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 大厅菜单的 MoBoxGame-Menu Provider。
 *
 * 本类只在检测到兼容 Menu API 后通过反射加载。Inventory、点击/拖拽保护、
 * 会话、返回栈和材质适配全部由 Menu 插件负责，本类只映射大厅业务图标和动作。
 */
public final class LobbyMenuProvider implements MenuProvider {
    private static final String SNAPSHOT_STATE = "lobby_menu_snapshot";
    private static final String ACTION_STATE = "lobby_menu_actions";
    private static final MenuAction CLICK_ACTION = MenuAction.custom(new MenuActionHandler() {
        @Override
        public void handle(MenuContext context, MenuClick click) {
            //业务动作在 LobbyMenuProvider#onClick 中统一处理。
        }
    });

    private final String menuId;
    private final LobbyMenuView view;

    public LobbyMenuProvider(String menuId, LobbyMenuView view) {
        if (menuId == null || view == null) {
            throw new IllegalArgumentException("大厅菜单 Provider 依赖不能为空");
        }
        this.menuId = menuId;
        this.view = view;
    }

    @Override
    public String getMenuId() {
        return menuId;
    }

    @Override
    public int getSize() {
        LobbyConfig config = view.getLobbyConfig();
        if (LobbyMenuIds.MAIN.equals(menuId)) {
            return config.getMainMenuSize();
        }
        if (LobbyMenuIds.PROFILE.equals(menuId)) {
            return config.getProfileMenuSize();
        }
        if (LobbyMenuIds.ROOMS.equals(menuId)) {
            return config.getRoomMenuSize();
        }
        if (LobbyMenuIds.SPECTATE.equals(menuId)) {
            return config.getSpectatorMenuSize();
        }
        if (LobbyMenuIds.VIP.equals(menuId)) {
            return config.getVipShopSize();
        }
        return config.getLobbySelectorSize();
    }

    @Override
    public String getTitle(MenuContext context) {
        Object value = context.getState().get(SNAPSHOT_STATE);
        if (value instanceof LobbyMenuSnapshot) {
            return ((LobbyMenuSnapshot) value).getTitle();
        }
        if (LobbyMenuIds.MAIN.equals(menuId)) {
            return LobbyText.plain(view.getMessages(),"menu.title-main");
        }
        if (LobbyMenuIds.PROFILE.equals(menuId)) {
            return LobbyText.plain(view.getMessages(),"menu.title-profile");
        }
        if (LobbyMenuIds.VIP.equals(menuId)) {
            return LobbyText.plain(view.getMessages(),"vip.shop.title");
        }
        if (LobbyMenuIds.LOBBY_SELECTOR.equals(menuId)) {
            return LobbyText.plain(view.getMessages(),"menu.title-lobby-selector");
        }
        if (LobbyMenuIds.ROOMS.equals(menuId)) {
            return LobbyText.plain(view.getMessages(),"menu.title-rooms");
        }
        return LobbyText.plain(view.getMessages(),"menu.title-spectate-all");
    }

    @Override
    public String getPermission() {
        if (LobbyMenuIds.SPECTATE.equals(menuId)) {
            return LobbyPermissions.SPECTATE;
        }
        if (LobbyMenuIds.LOBBY_SELECTOR.equals(menuId)) {
            String permission = view.getLobbyConfig().getLobbySelectorPermission();
            return permission == null || permission.trim().isEmpty() ? null : permission;
        }
        return LobbyPermissions.USE;
    }

    @Override
    public void render(MenuContext context, MenuCanvas canvas) {
        LobbyMenuSnapshot snapshot = view.createSnapshot(menuId,context.getPlayer(),context.getState());
        context.getState().put(SNAPSHOT_STATE,snapshot);
        Map<Integer,LobbyMenuAction> actions = new LinkedHashMap<Integer,LobbyMenuAction>();
        context.getState().put(ACTION_STATE,actions);

        if (snapshot.getFiller() != null) {
            canvas.fill(toIcon(snapshot.getFiller()));
        }
        if (snapshot.isPaginated()) {
            final int[] slots = snapshot.getContentSlots();
            if (snapshot.getEntries().isEmpty() && snapshot.getEmptyIcon() != null && slots.length > 0) {
                canvas.set(slots[0],toIcon(snapshot.getEmptyIcon()));
            }
            Pagination.render(context,canvas,snapshot.getEntries(),Math.max(1,slots.length),slots,
                    new Pagination.ItemRenderer<LobbyMenuEntry>() {
                        @Override
                        public void render(MenuContext current, MenuCanvas target, int slot,
                                           LobbyMenuEntry entry, int absoluteIndex) {
                            renderEntry(current,target,slot,entry,actions);
                        }
                    },snapshot.getPreviousSlot(),toIconOrNull(snapshot.getPreviousIcon()),
                    snapshot.getNextSlot(),toIconOrNull(snapshot.getNextIcon()));
        }
        List<LobbyMenuIcon> icons = snapshot.getIcons();
        for (int i = 0; i < icons.size(); i++) {
            LobbyMenuIcon icon = icons.get(i);
            if (icon.getSlot() < 0 || icon.getSlot() >= snapshot.getSize()) {
                continue;
            }
            if (icon.getAction() == null) {
                canvas.set(icon.getSlot(),toIcon(icon));
            } else {
                actions.put(Integer.valueOf(icon.getSlot()),icon.getAction());
                canvas.button(icon.getSlot(),toIcon(icon),CLICK_ACTION);
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onClick(MenuContext context, MenuClick click) {
        Object raw = context.getState().get(ACTION_STATE);
        if (!(raw instanceof Map)) {
            return;
        }
        Object action = ((Map<Integer,LobbyMenuAction>) raw).get(Integer.valueOf(click.getTopSlot()));
        if (action instanceof LobbyMenuAction) {
            view.handleAction(new ContextSession(context),(LobbyMenuAction) action,click.getClickType());
        }
    }

    @Override
    public void onClose(MenuContext context) {
        context.getState().remove(SNAPSHOT_STATE);
        context.getState().remove(ACTION_STATE);
    }

    private void renderEntry(MenuContext context, MenuCanvas canvas, int slot, LobbyMenuEntry entry,
                             Map<Integer,LobbyMenuAction> actions) {
        IconSpec icon = icon(entry.getMaterial(),entry.getData(),entry.getDisplayName(),entry.getLore());
        if (entry.getAction() == null) {
            canvas.set(slot,icon);
        } else {
            actions.put(Integer.valueOf(slot),entry.getAction());
            canvas.button(slot,icon,CLICK_ACTION);
        }
    }

    private IconSpec toIconOrNull(LobbyMenuIcon icon) {
        return icon == null ? null : toIcon(icon);
    }

    private IconSpec toIcon(LobbyMenuIcon icon) {
        return icon(icon.getMaterial(),icon.getData(),icon.getDisplayName(),icon.getLore());
    }

    private IconSpec icon(String material, int data, String displayName, List<String> lore) {
        String value = material == null || material.trim().isEmpty() ? "PAPER" : material.trim();
        return IconSpec.builder(value).data(Math.max(0,data)).name(displayName).lore(lore).build();
    }

    private static final class ContextSession implements LobbyMenuSession {
        private final MenuContext context;

        private ContextSession(MenuContext context) {
            this.context = context;
        }

        @Override
        public Player getPlayer() {
            return context.getPlayer();
        }

        @Override
        public boolean refresh() {
            return context.isCurrent() && context.refresh();
        }

        @Override
        public boolean back() {
            return context.isCurrent() && context.back();
        }

        @Override
        public void close() {
            if (context.isCurrent()) {
                context.close();
            }
        }

        @Override
        public boolean isCurrent() {
            return context.isCurrent();
        }
    }
}