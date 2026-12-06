package org.moboxmc.MoBoxGame.Lobby.Util;

import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;

/**
 * 队列等待时间显示工具。
 *
 * 所有单位文本来自 messages.yml，避免在代码中写死玩家可见文案。
 */
public final class TimeFormatUtil {
    private TimeFormatUtil() {
    }

    public static String formatMillis(MoBoxGameLib lib, long millis) {
        if (millis <= 0L) {
            return LobbyText.plain(lib,"time.unknown");
        }
        long seconds = Math.max(1L,(millis + 999L) / 1000L);
        if (seconds < 60L) {
            return LobbyText.plain(lib,"time.seconds",String.valueOf(seconds));
        }
        long minutes = seconds / 60L;
        long remainSeconds = seconds % 60L;
        if (minutes < 60L) {
            return LobbyText.plain(lib,"time.minutes-seconds",
                    String.valueOf(minutes),String.valueOf(remainSeconds));
        }
        long hours = minutes / 60L;
        long remainMinutes = minutes % 60L;
        return LobbyText.plain(lib,"time.hours-minutes",
                String.valueOf(hours),String.valueOf(remainMinutes));
    }
}
