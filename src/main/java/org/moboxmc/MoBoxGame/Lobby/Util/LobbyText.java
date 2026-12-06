package org.moboxmc.MoBoxGame.Lobby.Util;

import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.Map;

/**
 * 大厅消息格式化工具。
 */
public final class LobbyText {
    private LobbyText() {
    }

    public static String prefixed(MessageService messages, String key, Map<String,?> placeholders) {
        if (messages == null) {
            return key;
        }
        return messages.prefix() + messages.get(key,placeholders);
    }

    public static String prefixed(MessageService messages, String key, Object... args) {
        if (messages == null) {
            return key;
        }
        return messages.getWithPrefix(key,args);
    }

    public static String plain(MessageService messages, String key, Map<String,?> placeholders) {
        if (messages == null) {
            return key;
        }
        return messages.get(key,placeholders);
    }

    public static String plain(MessageService messages, String key, Object... args) {
        if (messages == null) {
            return key;
        }
        return messages.get(key,args);
    }

    public static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
