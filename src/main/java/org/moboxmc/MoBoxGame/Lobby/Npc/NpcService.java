package org.moboxmc.MoBoxGame.Lobby.Npc;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.ColorCode;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.NpcDefinition;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.World.LobbyWorldService;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅 NPC 右键绑定、交易拦截和防死亡处理。
 *
 * NPC 只通过配置中的实体类型、CustomName、世界及可选坐标半径匹配；
 * 不生成实体，也不修改地图资源。
 */
public final class NpcService {
    private final LibApi lib;
    private final MessageService messages;
    private final LobbyWorldService worldService;
    private final Map<String,Long> cooldowns;
    private final Map<UUID,Long> tradeSuppression;
    private volatile LobbyConfig config;

    public NpcService(LibApi lib, MessageService messages, LobbyWorldService worldService,
                      LobbyConfig config) {
        this.lib = lib;
        this.messages = messages;
        this.worldService = worldService;
        this.config = config;
        this.cooldowns = new ConcurrentHashMap<String,Long>();
        this.tradeSuppression = new ConcurrentHashMap<UUID,Long>();
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        this.cooldowns.clear();
        applyInvulnerable();
    }

    public void start() {
        applyInvulnerable();
    }

    public void handleInteract(PlayerInteractEntityEvent event) {
        if (event == null || !config.isNpcsEnabled()) {
            return;
        }
        Player player = event.getPlayer();
        NpcDefinition npc = match(event.getRightClicked(),player);
        if (npc == null) {
            return;
        }
        if (config.isNpcCancelTrade()) {
            event.setCancelled(true);
            tradeSuppression.put(player.getUniqueId(),Long.valueOf(
                    System.currentTimeMillis() + 1500L));
        }
        makeInvulnerable(event.getRightClicked());

        String command = normalizeCommand(npc.getCommand());
        if (command.isEmpty()) {
            return;
        }
        if (!npc.getPermission().isEmpty() && !player.hasPermission(npc.getPermission())) {
            player.sendMessage(LobbyText.prefixed(messages,"npc.no-permission"));
            return;
        }
        long now = System.currentTimeMillis();
        String key = player.getUniqueId() + ":" + npc.getId();
        Long last = cooldowns.get(key);
        long cooldown = config.getNpcCooldownMillis();
        if (last != null && cooldown > 0L && now - last.longValue() < cooldown) {
            long remaining = Math.max(1L,(cooldown - (now - last.longValue()) + 999L) / 1000L);
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("npc",npc.getDisplayName());
            placeholders.put("seconds",String.valueOf(remaining));
            player.sendMessage(LobbyText.prefixed(messages,"npc.cooldown",placeholders));
            return;
        }
        cooldowns.put(key,Long.valueOf(now));
        if (!Bukkit.dispatchCommand(player,command)) {
            Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
            placeholders.put("npc",npc.getDisplayName());
            player.sendMessage(LobbyText.prefixed(messages,"npc.command-failed",placeholders));
        }
    }

    public void handleInventoryOpen(InventoryOpenEvent event) {
        if (event == null || !config.isNpcCancelTrade()) {
            return;
        }
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getPlayer();
        Long until = tradeSuppression.get(player.getUniqueId());
        if (until == null || until.longValue() < System.currentTimeMillis()) {
            return;
        }
        Inventory inventory = event.getInventory();
        if (inventory != null && inventory.getType() == InventoryType.MERCHANT) {
            event.setCancelled(true);
            tradeSuppression.remove(player.getUniqueId());
        }
    }

    public void handleDamage(EntityDamageEvent event) {
        if (event == null || !config.isNpcsEnabled()) {
            return;
        }
        if (isConfiguredNpc(event.getEntity())) {
            event.setCancelled(true);
            makeInvulnerable(event.getEntity());
        }
    }

    public void onQuit(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        tradeSuppression.remove(playerUuid);
        String prefix = playerUuid + ":";
        for (String key : cooldowns.keySet()) {
            if (key.startsWith(prefix)) {
                cooldowns.remove(key);
            }
        }
    }

    private void applyInvulnerable() {
        if (!config.isNpcsEnabled()) {
            return;
        }
        World world = worldService.getLobbyWorld();
        if (world == null) {
            return;
        }
        for (Entity entity : world.getEntities()) {
            if (isConfiguredNpc(entity)) {
                makeInvulnerable(entity);
            }
        }
    }

    private NpcDefinition match(Entity entity, Player player) {
        if (entity == null || player == null) {
            return null;
        }
        for (NpcDefinition npc : config.getNpcs()) {
            if (!npc.isEnabled() || !matchesDefinition(entity,npc)) {
                continue;
            }
            return npc;
        }
        return null;
    }

    private boolean isConfiguredNpc(Entity entity) {
        if (entity == null) {
            return false;
        }
        for (NpcDefinition npc : config.getNpcs()) {
            if (npc.isEnabled() && matchesDefinition(entity,npc)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesDefinition(Entity entity, NpcDefinition npc) {
        if (entity == null || npc == null || npc.getCustomName().isEmpty()) {
            return false;
        }
        if (!entity.getType().name().equalsIgnoreCase(npc.getEntityType())) {
            return false;
        }
        if (!matchesCustomName(npc.getCustomName(),entity.getCustomName())) {
            return false;
        }
        if (!npc.getWorld().isEmpty()) {
            if (!entity.getWorld().getName().equals(npc.getWorld())) {
                return false;
            }
        } else if (!worldService.isLobbyWorld(entity.getWorld())) {
            return false;
        }
        if (npc.getMatchRadius() > 0.0D) {
            Location location = entity.getLocation();
            double x = location.getX() - npc.getX();
            double y = location.getY() - npc.getY();
            double z = location.getZ() - npc.getZ();
            double radius = npc.getMatchRadius();
            if (x * x + y * y + z * z > radius * radius) {
                return false;
            }
        }
        return true;
    }

    static boolean matchesCustomName(String configured, String actual) {
        if (configured == null || actual == null) {
            return false;
        }
        if (configured.equals(actual)) {
            return true;
        }
        String expectedPlain = ColorCode.strip(configured);
        String actualText = extractJsonText(actual);
        if (actualText == null) {
            actualText = ColorCode.strip(actual);
        }
        return expectedPlain.equals(actualText);
    }

    private static String extractJsonText(String value) {
        int keyIndex = value.indexOf("\"text\"");
        if (keyIndex < 0) {
            return null;
        }
        int colon = value.indexOf(':',keyIndex + 6);
        if (colon < 0) {
            return null;
        }
        int start = value.indexOf('"',colon + 1);
        if (start < 0) {
            return null;
        }
        StringBuilder result = new StringBuilder();
        boolean escaped = false;
        for (int i = start + 1; i < value.length(); i++) {
            char current = value.charAt(i);
            if (escaped) {
                if (current == 'n') {
                    result.append('\n');
                } else {
                    result.append(current);
                }
                escaped = false;
            } else if (current == '\\') {
                escaped = true;
            } else if (current == '"') {
                return result.toString();
            } else {
                result.append(current);
            }
        }
        return null;
    }

    private String normalizeCommand(String command) {
        if (command == null) {
            return "";
        }
        String value = command.trim();
        while (value.startsWith("/")) {
            value = value.substring(1).trim();
        }
        return value;
    }

    private void makeInvulnerable(Entity entity) {
        if (entity == null) {
            return;
        }
        try {
            Method getHandle = entity.getClass().getMethod("getHandle");
            Object handle = getHandle.invoke(entity);
            Field field = findField(handle.getClass(),"invulnerable");
            if (field != null) {
                field.setAccessible(true);
                field.setBoolean(handle,Boolean.TRUE);
            }
        } catch (Exception e) {
            lib.getPlatform().getLogger().debug("设置 NPC Invulnerable 字段失败：" + e.getMessage());
        }
    }

    private Field findField(Class<?> type, String name) {
        Class<?> current = type;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }
}
