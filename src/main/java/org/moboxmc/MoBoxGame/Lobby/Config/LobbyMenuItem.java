package org.moboxmc.MoBoxGame.Lobby.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 大厅菜单物品配置。
 *
 * 这里只保存配置值，Material 解析和 ItemStack 构建由菜单服务完成。
 */
public final class LobbyMenuItem {
    private final String id;
    private final boolean enabled;
    private final int slot;
    private final String material;
    private final int data;
    private final String displayName;
    private final List<String> lore;

    public LobbyMenuItem(String id, boolean enabled, int slot, String material, int data,
                         String displayName, List<String> lore) {
        this.id = id;
        this.enabled = enabled;
        this.slot = slot;
        this.material = material;
        this.data = data;
        this.displayName = displayName;
        this.lore = lore == null
                ? new ArrayList<String>()
                : Collections.unmodifiableList(new ArrayList<String>(lore));
    }

    public String getId() {
        return id;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getSlot() {
        return slot;
    }

    public String getMaterial() {
        return material;
    }

    public int getData() {
        return data;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getLore() {
        return lore;
    }
}
