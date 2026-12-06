package org.moboxmc.MoBoxGame.Lobby.Util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyMenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Bukkit 物品构建工具。
 */
public final class MaterialUtil {
    private MaterialUtil() {
    }

    public static Material material(String name, Material fallback) {
        if (name == null || name.trim().isEmpty()) {
            return fallback;
        }
        Material material = Material.getMaterial(name.trim().toUpperCase(Locale.ROOT));
        return material == null ? fallback : material;
    }

    public static ItemStack createItem(LobbyMenuItem item, String displayName, List<String> lore,
                                       Map<String,?> placeholders) {
        Material material = material(item.getMaterial(),Material.STONE);
        ItemStack stack = new ItemStack(material,1,(short) item.getData());
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorCode.translate(format(displayName,placeholders)));
            List<String> coloredLore = new ArrayList<String>();
            if (lore != null) {
                for (int i = 0; i < lore.size(); i++) {
                    coloredLore.add(ColorCode.translate(format(lore.get(i),placeholders)));
                }
            }
            meta.setLore(coloredLore);
            try {
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            } catch (RuntimeException ignored) {
                //旧版服务端缺少物品标记时忽略，不影响物品可用性
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String format(String text, Map<String,?> placeholders) {
        if (text == null) {
            return "";
        }
        String result = text;
        if (placeholders != null) {
            for (Map.Entry<String,?> entry : placeholders.entrySet()) {
                String value = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
                result = result.replace("{" + entry.getKey() + "}",value);
            }
        }
        return result;
    }
}
