package org.moboxmc.MoBoxGame.Lobby.Listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyMenuItem;
import org.moboxmc.MoBoxGame.Lobby.Menu.MenuService;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.World.LobbyWorldService;

import java.util.ArrayList;
import java.util.List;

/**
 * 大厅玩家状态与保护监听。
 */
public final class LobbyPlayerListener implements Listener {
    private final LibApi lib;
    private final MenuService menuService;
    private final LobbySessionService sessionService;
    private final PlayerProfileService profileService;
    private final QueueService queueService;
    private final RoomService roomService;
    private final LobbyWorldService worldService;
    private final List<LibTask> pendingTasks;
    private volatile LobbyConfig config;

    public LobbyPlayerListener(LibApi lib, MenuService menuService,
                               LobbySessionService sessionService,
                               PlayerProfileService profileService,
                               QueueService queueService,
                               RoomService roomService,
                               LobbyWorldService worldService,
                               LobbyConfig config) {
        this.lib = lib;
        this.menuService = menuService;
        this.sessionService = sessionService;
        this.profileService = profileService;
        this.queueService = queueService;
        this.roomService = roomService;
        this.worldService = worldService;
        this.pendingTasks = new ArrayList<LibTask>();
        this.config = config;
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
    }

    public void cancelTasks() {
        for (LibTask task : pendingTasks) {
            if (task != null) {
                task.cancel();
            }
        }
        pendingTasks.clear();
    }

    private void schedule(final Runnable runnable, long delayMillis) {
        final LibTask[] taskHolder = new LibTask[1];
        taskHolder[0] = lib.getPlatform().getScheduler().runSyncLater(new Runnable() {
            @Override
            public void run() {
                try {
                    runnable.run();
                } finally {
                    pendingTasks.remove(taskHolder[0]);
                }
            }
        },delayMillis);
        pendingTasks.add(taskHolder[0]);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(final PlayerJoinEvent event) {
        final Player player = event.getPlayer();
        schedule(new Runnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    return;
                }
                worldService.applyOnPlayerJoin(player);
                sessionService.applyJoinState(player);
                if (config.isRoomRequestOnJoin()) {
                    roomService.requestAll(player);
                }
            }
        },150L);
        schedule(new Runnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    return;
                }
                profileService.refresh(player);
                sessionService.giveLobbyItems(player);
            }
        },2000L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        queueService.onQuit(player.getUniqueId());
        profileService.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(final PlayerRespawnEvent event) {
        final Player player = event.getPlayer();
        schedule(new Runnable() {
            @Override
            public void run() {
                if (player.isOnline()) {
                    sessionService.teleportToSpawn(player,false);
                    if (config.isGiveItemsOnJoin()) {
                        sessionService.giveLobbyItems(player);
                    }
                }
            }
        },1L);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_AIR
                && event.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack hand = player.getItemInHand();
        if (hand == null) {
            return;
        }
        LobbyConfig snapshot = this.config;
        int slot = player.getInventory().getHeldItemSlot();
        if (matches(snapshot,"game-menu",slot)) {
            event.setCancelled(true);
            menuService.openMain(player);
        } else if (matches(snapshot,"player-info",slot)) {
            event.setCancelled(true);
            profileService.refresh(player);
            sessionService.giveLobbyItems(player);
            menuService.openMain(player);
        } else if (matches(snapshot,"leave-queue",slot)) {
            event.setCancelled(true);
            if (queueService.leave(player,true)) {
                sessionService.giveLobbyItems(player);
            }
        } else if (matches(snapshot,"spectator",slot)) {
            event.setCancelled(true);
            menuService.openSpectate(player,null);
        } else if (matches(snapshot,"return-lobby",slot)) {
            event.setCancelled(true);
            sessionService.returnToSpawn(player,true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBlockBreak(BlockBreakEvent event) {
        if (config.isProtectBlockBreak()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (config.isProtectBlockPlace()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrop(PlayerDropItemEvent event) {
        if (config.isProtectItemDrop()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent event) {
        if (config.isProtectDamage() && event.getEntity() instanceof Player) {
            event.setCancelled(true);
            Player player = (Player) event.getEntity();
            if (player.getHealth() < player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onHunger(FoodLevelChangeEvent event) {
        if (config.isProtectHunger() && event.getEntity() instanceof Player) {
            event.setCancelled(true);
            Player player = (Player) event.getEntity();
            player.setFoodLevel(20);
            player.setSaturation(20.0F);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWeather(WeatherChangeEvent event) {
        if (config.isProtectWeather() && event.toWeatherState()
                && worldService.isLobbyWorld(event.getWorld())) {
            event.setCancelled(true);
        }
    }

    private boolean matches(LobbyConfig snapshot, String itemId, int slot) {
        LobbyMenuItem item = snapshot.getInventoryItem(itemId);
        return item != null && item.isEnabled() && item.getSlot() == slot;
    }
}
