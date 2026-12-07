package org.moboxmc.MoBoxGame.Lobby.Listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.moboxmc.MoBoxGame.Lobby.Npc.NpcService;

/**
 * NPC 右键、防死亡、交易兜底和冷却清理监听。
 */
public final class NpcListener implements Listener {
    private final NpcService npcService;

    public NpcListener(NpcService npcService) {
        this.npcService = npcService;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEntityEvent event) {
        npcService.handleInteract(event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInventoryOpen(InventoryOpenEvent event) {
        npcService.handleInventoryOpen(event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDamage(EntityDamageEvent event) {
        npcService.handleDamage(event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        npcService.onQuit(event.getPlayer().getUniqueId());
    }
}
