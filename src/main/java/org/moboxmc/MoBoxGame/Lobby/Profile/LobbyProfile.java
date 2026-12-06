package org.moboxmc.MoBoxGame.Lobby.Profile;

import java.util.UUID;

/**
 * 大厅展示用玩家资料快照。
 */
public final class LobbyProfile {
    private final UUID uuid;
    private String playerName;
    private long points;
    private int level;
    private long experience;
    private boolean levelAvailable;
    private boolean vipActive;
    private String vipLabel;
    private int vipLevel;
    private long vipExpiresAt;
    private long updatedAt;

    public LobbyProfile(UUID uuid, String playerName) {
        this.uuid = uuid;
        this.playerName = playerName == null ? "" : playerName;
        this.vipLabel = "";
        this.updatedAt = System.currentTimeMillis();
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName == null ? "" : playerName;
    }

    public long getPoints() {
        return points;
    }

    public void setPoints(long points) {
        this.points = points;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public long getExperience() {
        return experience;
    }

    public void setExperience(long experience) {
        this.experience = experience;
    }

    public boolean isLevelAvailable() {
        return levelAvailable;
    }

    public void setLevelAvailable(boolean levelAvailable) {
        this.levelAvailable = levelAvailable;
    }

    public boolean isVipActive() {
        return vipActive;
    }

    public void setVipActive(boolean vipActive) {
        this.vipActive = vipActive;
    }

    public String getVipLabel() {
        return vipLabel;
    }

    public void setVipLabel(String vipLabel) {
        this.vipLabel = vipLabel == null ? "" : vipLabel;
    }

    public int getVipLevel() {
        return vipLevel;
    }

    public void setVipLevel(int vipLevel) {
        this.vipLevel = vipLevel;
    }

    public long getVipExpiresAt() {
        return vipExpiresAt;
    }

    public void setVipExpiresAt(long vipExpiresAt) {
        this.vipExpiresAt = vipExpiresAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
}
