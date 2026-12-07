package org.moboxmc.MoBoxGame.Lobby.Config;

/**
 * 大厅 NPC 绑定配置。
 *
 * customName 用于匹配实体 CustomName；world 和坐标半径用于区分同名实体。
 */
public final class NpcDefinition {
    private final String id;
    private final String entityType;
    private final String customName;
    private final String displayName;
    private final String command;
    private final String permission;
    private final boolean enabled;
    private final String world;
    private final double x;
    private final double y;
    private final double z;
    private final double matchRadius;

    public NpcDefinition(String id, String entityType, String customName, String displayName,
                         String command, String permission, boolean enabled, String world,
                         double x, double y, double z, double matchRadius) {
        this.id = id;
        this.entityType = entityType;
        this.customName = customName;
        this.displayName = displayName;
        this.command = command;
        this.permission = permission;
        this.enabled = enabled;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.matchRadius = matchRadius;
    }

    public String getId() {
        return id;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getCustomName() {
        return customName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCommand() {
        return command;
    }

    public String getPermission() {
        return permission;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getWorld() {
        return world;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getMatchRadius() {
        return matchRadius;
    }
}
