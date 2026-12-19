package org.moboxmc.MoBoxGame.Lobby.Menu;

/**
 * 与具体菜单实现无关的大厅业务动作。
 */
final class LobbyMenuAction {
    enum Type {
        GAME,
        OPEN_PROFILE,
        OPEN_VIP,
        OPEN_LOBBY_SELECTOR,
        OPEN_SPECTATE,
        ROOM,
        LOBBY_SERVER,
        VIP_PURCHASE,
        VIP_SWITCH,
        LEAVE_QUEUE,
        BACK,
        REFRESH
    }

    private final Type type;
    private final String target;
    private final int level;

    private LobbyMenuAction(Type type, String target, int level) {
        this.type = type;
        this.target = target == null ? "" : target;
        this.level = level;
    }

    static LobbyMenuAction of(Type type) {
        return new LobbyMenuAction(type,"",0);
    }

    static LobbyMenuAction target(Type type, String target) {
        return new LobbyMenuAction(type,target,0);
    }

    static LobbyMenuAction level(Type type, int level) {
        return new LobbyMenuAction(type,"",level);
    }

    Type getType() {
        return type;
    }

    String getTarget() {
        return target;
    }

    int getLevel() {
        return level;
    }
}