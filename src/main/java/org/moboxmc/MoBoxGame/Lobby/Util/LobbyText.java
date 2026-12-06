package org.moboxmc.MoBoxGame.Lobby.Util;

import org.moboxmc.MoBoxGame.Lib.MoBoxGameLib;

import java.util.Map;

/**
 * 大厅消息格式化工具。
 */
public final class LobbyText {
    private LobbyText() {
    }

    public static String prefixed(MoBoxGameLib lib, String key, Map<String,?> placeholders) {
        if (lib == null) {
            return key;
        }
        return lib.getMessages().prefix() + lib.getMessages().get(key,placeholders);
    }

    public static String prefixed(MoBoxGameLib lib, String key, Object... args) {
        if (lib == null) {
            return key;
        }
        return lib.getMessages().getWithPrefix(key,args);
    }

    public static String plain(MoBoxGameLib lib, String key, Map<String,?> placeholders) {
        if (lib == null) {
            return key;
        }
        return lib.getMessages().get(key,placeholders);
    }

    public static String plain(MoBoxGameLib lib, String key, Object... args) {
        if (lib == null) {
            return key;
        }
        return lib.getMessages().get(key,args);
    }

    public static String valueOrEmpty(String value) {
        return value == null ? "" : value;
    }
}
