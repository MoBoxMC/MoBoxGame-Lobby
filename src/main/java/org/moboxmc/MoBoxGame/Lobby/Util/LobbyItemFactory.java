package org.moboxmc.MoBoxGame.Lobby.Util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyMenuItem;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 快捷栏等非菜单物品的构建工具。
 *
 * 箱子菜单物品全部由 MoBoxGame-Menu 的 IconSpec/ItemAdapter 处理，本类仅服务
 * 大厅快捷栏，避免 Menu 缺失时基础大厅物品也失效。
 */
public final class LobbyItemFactory {
    private LobbyItemFactory() {
    }

    public static ItemStack createItem(LobbyMenuItem item, String displayName, List<String> lore,
                                       Map<String,?> placeholders) {
        Material material = material(item.getMaterial(),Material.STONE);
        ItemStack stack = newItemStack(material,1,item.getData());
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
                //旧版服务端不支持物品标记时忽略。
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String format(String text, Map<String,?> placeholders) {
        String result = text == null ? "" : text;
        if (placeholders != null) {
            for (Map.Entry<String,?> entry : placeholders.entrySet()) {
                String value = entry.getValue() == null ? "" : String.valueOf(entry.getValue());
                result = result.replace("{" + entry.getKey() + "}",value);
            }
        }
        return result;
    }

    private static Material material(String name, Material fallback) {
        if (name == null || name.trim().isEmpty()) {
            return fallback;
        }
        Material material = Material.matchMaterial(name.trim());
        if (material != null) {
            return material;
        }
        String normalized = name.trim().toUpperCase(Locale.ROOT);
        if ("BED".equals(normalized)) {
            material = Material.matchMaterial("RED_BED");
        } else if ("EYE_OF_ENDER".equals(normalized)) {
            material = Material.matchMaterial("ENDER_EYE");
        } else if ("STAINED_GLASS_PANE".equals(normalized)) {
            material = Material.matchMaterial("WHITE_STAINED_GLASS_PANE");
        }
        return material == null ? fallback : material;
    }

    private static ItemStack newItemStack(Material material, int amount, int data) {
        try {
            Constructor<ItemStack> constructor = ItemStack.class.getConstructor(
                    Material.class,int.class,short.class);
            return constructor.newInstance(material,Integer.valueOf(amount),Short.valueOf((short) data));
        } catch (Exception ignored) {
            try {
                Constructor<ItemStack> constructor = ItemStack.class.getConstructor(
                        Material.class,int.class);
                return constructor.newInstance(material,Integer.valueOf(amount));
            } catch (Exception exception) {
                throw new IllegalStateException("无法在当前服务端构建大厅快捷栏物品",exception);
            }
        }
    }
}