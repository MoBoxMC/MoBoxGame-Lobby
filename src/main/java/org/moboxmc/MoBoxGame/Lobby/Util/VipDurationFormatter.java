package org.moboxmc.MoBoxGame.Lobby.Util;

import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * VIP 剩余时长与切换冷却的统一格式化工具。
 *
 * 所有 VIP 页面、快照、占位符和消息都通过本类生成展示文本。
 */
public final class VipDurationFormatter {
    private VipDurationFormatter() {
    }

    public static String formatRemaining(MessageService messages, long remainingMillis) {
        if (remainingMillis <= 0L) {
            return LobbyText.plain(messages,"vip.shop.remaining-empty");
        }
        if (remainingMillis < 60000L) {
            return LobbyText.plain(messages,"vip.shop.remaining-under-minute");
        }
        long totalMinutes = (remainingMillis + 59999L) / 60000L;
        long days = totalMinutes / 1440L;
        long hours = (totalMinutes % 1440L) / 60L;
        long minutes = totalMinutes % 60L;
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("days",String.valueOf(days));
        placeholders.put("hours",String.valueOf(hours));
        placeholders.put("minutes",String.valueOf(minutes));
        if (days > 0L) {
            return LobbyText.plain(messages, hours > 0L
                    ? "vip.shop.remaining-days-hours" : "vip.shop.remaining-days",placeholders);
        }
        if (hours > 0L) {
            return LobbyText.plain(messages, minutes > 0L
                    ? "vip.shop.remaining-hours-minutes" : "vip.shop.remaining-hours",placeholders);
        }
        return LobbyText.plain(messages,"vip.shop.remaining-minutes",placeholders);
    }

    public static String formatCooldown(MessageService messages, long remainingMillis) {
        if (remainingMillis <= 0L) {
            return LobbyText.plain(messages,"vip.shop.switch-ready");
        }
        return formatRemaining(messages,remainingMillis);
    }
}