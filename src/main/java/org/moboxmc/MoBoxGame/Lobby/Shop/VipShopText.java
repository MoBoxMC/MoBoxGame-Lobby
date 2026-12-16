package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.VipTierDefinition;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.VipDurationFormatter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * VIP 页面占位符与购买/切换按钮文案构建。
 *
 * 所有时长文本均委托 VipDurationFormatter 生成，避免页面与消息格式不一致。
 */
public final class VipShopText {
    private VipShopText() {
    }

    public static Map<String,Object> accountPlaceholders(MessageService messages,
                                                         VipShopSnapshot shop,
                                                         LobbyConfig config) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("balance",shop.getBalanceText());
        placeholders.put("current",shop.getCurrentLabel());
        placeholders.put("current_level",String.valueOf(shop.getCurrent().getActiveLevel()));
        placeholders.put("grants",shop.getGrantsText());
        placeholders.put("cooldown",shop.getCooldownText());
        placeholders.put("switch_cd",shop.getCooldownText());
        placeholders.put("purchasing",shop.isPurchasing()
                ? LobbyText.plain(messages,"vip.shop.processing") : "-");
        placeholders.put("switching",shop.isSwitching()
                ? LobbyText.plain(messages,"vip.shop.switch-processing") : "-");
        if (config != null) {
            for (VipTierDefinition tier : config.getVipTiers()) {
                String text = remainingText(messages,shop,tier.getLevel());
                placeholders.put("remaining_" + tier.getLevel(),text);
                String id = tier.getId() == null ? "" : tier.getId().trim().toLowerCase(Locale.ROOT);
                if (!id.isEmpty()) {
                    placeholders.put("remaining_" + id,text);
                    placeholders.put(id + "_remaining",text);
                }
            }
        }
        for (int level = 1; level <= 6; level++) {
            String key = "remaining_" + level;
            if (!placeholders.containsKey(key)) {
                placeholders.put(key,remainingText(messages,shop,level));
            }
        }
        return placeholders;
    }

    public static List<String> purchaseLore(MessageService messages, LobbyConfig config,
                                            VipTierDefinition tier, String priceText) {
        List<String> lore = new ArrayList<String>();
        lore.add(LobbyText.plain(messages,"vip.shop.purchase-level",
                singlePlaceholder("level",String.valueOf(tier.getLevel()))));
        lore.add(LobbyText.plain(messages,"vip.shop.purchase-price",
                singlePlaceholder("price",priceText == null ? String.valueOf(tier.getPricePoints()) : priceText)));
        lore.add("");
        List<String> benefits = tier.getBenefits();
        if (benefits != null && !benefits.isEmpty()) {
            lore.add(LobbyText.plain(messages,"vip.shop.purchase-benefits-title"));
            for (String benefit : benefits) {
                if (benefit != null && !benefit.trim().isEmpty()) {
                    lore.add(benefit);
                }
            }
            lore.add("");
        }
        String inherit = tier.getInheritText();
        if (inherit == null || inherit.trim().isEmpty()) {
            inherit = tier.getLevel() <= 1
                    ? "&7继承普通玩家（default）全部权限"
                    : "&7继承上一级（{previous}）全部权限";
        }
        inherit = inherit.replace("{previous}",
                previousTierName(config,tier.getLevel()));
        lore.add(inherit);
        return lore;
    }

    public static Map<String,Object> switchPlaceholders(MessageService messages,
                                                        VipShopSnapshot shop,
                                                        LobbyConfig config,
                                                        VipTierDefinition tier) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        long remaining = shop.getRemainingMillis(tier.getLevel());
        String remainingText = shop.getRemainingText(tier.getLevel());
        if (remainingText == null || remainingText.isEmpty()) {
            remainingText = remainingText(messages,shop,tier.getLevel());
        }
        boolean currentActive = shop.isVipAvailable() && shop.getCurrent().isActive()
                && shop.getCurrent().getActiveLevel() == tier.getLevel();
        long cooldown = shop.getCooldownRemainingMillis();
        String cooldownText = shop.getCooldownText();
        if (cooldownText == null || cooldownText.isEmpty()) {
            cooldownText = VipDurationFormatter.formatCooldown(messages,cooldown);
        }
        String status;
        String color;
        String clickText;
        if (!shop.isVipAvailable()) {
            status = LobbyText.plain(messages,"vip.shop.switch-status-unavailable");
            color = "&7";
            clickText = LobbyText.plain(messages,"vip.shop.switch-click-unavailable");
        } else if (currentActive) {
            status = LobbyText.plain(messages,"vip.shop.switch-status-active");
            color = "&a";
            clickText = LobbyText.plain(messages,"vip.shop.switch-click-active");
        } else if (remaining <= 0L) {
            status = LobbyText.plain(messages,"vip.shop.switch-status-no-remaining");
            color = "&c";
            clickText = LobbyText.plain(messages,"vip.shop.switch-click-no-remaining");
        } else if (cooldown > 0L) {
            status = LobbyText.plain(messages,"vip.shop.switch-status-cooldown");
            color = "&6";
            clickText = LobbyText.plain(messages,"vip.shop.switch-click-cooldown");
        } else {
            status = LobbyText.plain(messages,"vip.shop.switch-status-ready");
            color = "&e";
            clickText = LobbyText.plain(messages,"vip.shop.switch-click-ready");
        }
        placeholders.put("tier",tier.getItem().getDisplayName());
        placeholders.put("level",String.valueOf(tier.getLevel()));
        placeholders.put("remaining",remainingText);
        placeholders.put("current",shop.getCurrentLabel());
        placeholders.put("current_level",String.valueOf(shop.getCurrent().getActiveLevel()));
        placeholders.put("active_state",currentActive
                ? LobbyText.plain(messages,"vip.shop.switch-current-active")
                : LobbyText.plain(messages,"vip.shop.switch-current-inactive"));
        placeholders.put("cooldown",cooldownText);
        placeholders.put("switch_cd",cooldownText);
        placeholders.put("switch_status",status);
        placeholders.put("switch_color",color);
        placeholders.put("click_text",clickText);
        return placeholders;
    }

    public static List<String> switchLore(MessageService messages, VipTierDefinition tier) {
        List<String> lore = tier.getSwitchItem() == null
                ? null : tier.getSwitchItem().getLore();
        if (lore == null || lore.isEmpty()) {
            return messages == null ? new ArrayList<String>() : messages.getList("vip.shop.switch-lore");
        }
        return new ArrayList<String>(lore);
    }

    private static String remainingText(MessageService messages, VipShopSnapshot shop, int level) {
        String text = shop.getRemainingText(level);
        if (text != null && !text.isEmpty()) {
            return text;
        }
        if (!shop.isVipAvailable()) {
            return shop.getVipUnavailableText();
        }
        return VipDurationFormatter.formatRemaining(messages,shop.getRemainingMillis(level));
    }

    private static String previousTierName(LobbyConfig config, int level) {
        if (level <= 1) {
            return "default";
        }
        if (config != null) {
            for (VipTierDefinition tier : config.getVipTiers()) {
                if (tier.getLevel() == level - 1 && tier.getItem() != null) {
                    return ColorCode.strip(ColorCode.translate(tier.getItem().getDisplayName()));
                }
            }
        }
        return "VIP " + (level - 1);
    }

    private static Map<String,Object> singlePlaceholder(String key, Object value) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put(key,value);
        return placeholders;
    }
}