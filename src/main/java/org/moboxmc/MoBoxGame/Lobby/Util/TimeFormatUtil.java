package org.moboxmc.MoBoxGame.Lobby.Util;

import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 队列等待时间显示工具。
 *
 * 所有单位文本来自 messages.yml，避免在代码中写死玩家可见文案。
 */
public final class TimeFormatUtil {
    private TimeFormatUtil() {
    }

    public static String formatMillis(MessageService messages, long millis) {
        if (millis <= 0L) {
            return LobbyText.plain(messages,"time.unknown");
        }
        long seconds = Math.max(1L,(millis + 999L) / 1000L);
        if (seconds < 60L) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("seconds",String.valueOf(seconds));
            return LobbyText.plain(messages,"time.seconds",placeholders);
        }
        long minutes = seconds / 60L;
        long remainSeconds = seconds % 60L;
        if (minutes < 60L) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("minutes",String.valueOf(minutes));
            placeholders.put("seconds",String.valueOf(remainSeconds));
            return LobbyText.plain(messages,"time.minutes-seconds",placeholders);
        }
        long hours = minutes / 60L;
        long remainMinutes = minutes % 60L;
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("hours",String.valueOf(hours));
        placeholders.put("minutes",String.valueOf(remainMinutes));
        return LobbyText.plain(messages,"time.hours-minutes",placeholders);
    }
}
