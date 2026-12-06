package org.moboxmc.MoBoxGame.Lobby.API;

/**
 * 外部 Level 插件返回的只读积分数据。
 */
public final class LobbyLevelData {
    private final long points;
    private final int level;
    private final long experience;

    public LobbyLevelData(long points, int level, long experience) {
        this.points = points;
        this.level = level;
        this.experience = experience;
    }

    public long getPoints() {
        return points;
    }

    public int getLevel() {
        return level;
    }

    public long getExperience() {
        return experience;
    }
}
