package org.moboxmc.MoBoxGame.Lobby;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageBus;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.RoomListSnapshotPayload;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyApi;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelProvider;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipProvider;
import org.moboxmc.MoBoxGame.Lobby.Command.FlyCommand;
import org.moboxmc.MoBoxGame.Lobby.Command.HideCommand;
import org.moboxmc.MoBoxGame.Lobby.Command.LobbyCommand;
import org.moboxmc.MoBoxGame.Lobby.Command.QueueCommand;
import org.moboxmc.MoBoxGame.Lobby.Command.RoomsCommand;
import org.moboxmc.MoBoxGame.Lobby.Command.SpawnCommand;
import org.moboxmc.MoBoxGame.Lobby.Command.SpectateCommand;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Listener.LobbyPlayerListener;
import org.moboxmc.MoBoxGame.Lobby.Listener.NpcListener;
import org.moboxmc.MoBoxGame.Lobby.Menu.MenuService;
import org.moboxmc.MoBoxGame.Lobby.Message.LobbyMessageService;
import org.moboxmc.MoBoxGame.Lobby.Network.LobbyMessageHandler;
import org.moboxmc.MoBoxGame.Lobby.Network.NetworkService;
import org.moboxmc.MoBoxGame.Lobby.Npc.NpcService;
import org.moboxmc.MoBoxGame.Lobby.Profile.LobbyProfile;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Queue.QueueService;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomCache;
import org.moboxmc.MoBoxGame.Lobby.Room.RoomService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbySessionService;
import org.moboxmc.MoBoxGame.Lobby.Session.LobbyModeService;
import org.moboxmc.MoBoxGame.Lobby.Session.PlayerVisibilityService;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipShopService;
import org.moboxmc.MoBoxGame.Lobby.World.LobbyWorldService;

import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import java.util.logging.Level;

/**
 * MoBoxGame-Lobby 插件入口。
 *
 * 大厅只负责交互、菜单、队列请求与展示；房间路由和队列权威在 Proxy。
 */
public final class MoBoxGameLobby extends JavaPlugin implements LobbyApi {
    private YamlConfigService configService;
    private LibApi lib;
    private LobbyMessageService messages;
    private volatile LobbyConfig lobbyConfig;

    private RoomCache roomCache;
    private PlayerProfileService profileService;
    private VipShopService vipShopService;
    private NetworkService networkService;
    private QueueService queueService;
    private RoomService roomService;
    private LobbySessionService sessionService;
    private PlayerVisibilityService visibilityService;
    private LobbyModeService modeService;
    private LobbyWorldService worldService;
    private NpcService npcService;
    private MenuService menuService;
    private LobbyMessageHandler messageHandler;

    private LobbyCommand lobbyCommand;
    private QueueCommand queueCommand;
    private RoomsCommand roomsCommand;
    private SpectateCommand spectateCommand;
    private SpawnCommand spawnCommand;
    private HideCommand hideCommand;
    private FlyCommand flyCommand;
    private LobbyPlayerListener playerListener;

    private LibTask roomRefreshTask;
    private boolean lobbyApiRegistered;
    private volatile String lastReloadError;

    @Override
    public void onEnable() {
        try {
            if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
                throw new IOException("无法创建插件数据目录：" + getDataFolder().getAbsolutePath());
            }
            copyResourceIfMissing("moboxgame/lobby/config.yml",getDataFolder().toPath().resolve("config.yml"));
            copyResourceIfMissing("moboxgame/lobby/messages.yml",getDataFolder().toPath().resolve("messages.yml"));
            configService = new YamlConfigService(getDataFolder().toPath(),
                    "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
            LobbyConfig loadedConfig = new LobbyConfig();
            loadedConfig.reload(configService.getConfig());
            logConfigWarnings(loadedConfig);
            lib = Bukkit.getServicesManager().load(LibApi.class);
            if (lib == null || !lib.isStarted()) {
                throw new IllegalStateException("MoBoxGame-Lib 共享插件未加载或未完成启动");
            }
            messages = new LobbyMessageService(configService);
            this.lobbyConfig = loadedConfig;

            roomCache = new RoomCache();
            profileService = new PlayerProfileService(this,lib,loadedConfig);
            vipShopService = new VipShopService(lib,messages,profileService,loadedConfig);
            networkService = new NetworkService(lib,loadedConfig.getServerId());
            queueService = new QueueService(lib,messages,networkService,profileService,loadedConfig);
            queueService.start();
            roomService = new RoomService(messages,networkService,roomCache,queueService,loadedConfig);
            worldService = new LobbyWorldService(lib,loadedConfig);
            npcService = new NpcService(lib,messages,worldService,loadedConfig);
            visibilityService = new PlayerVisibilityService(lib,worldService,loadedConfig);
            modeService = new LobbyModeService(lib,worldService,loadedConfig);
            sessionService = new LobbySessionService(lib,messages,networkService,profileService,queueService,
                    visibilityService,loadedConfig);
            menuService = new MenuService(lib,messages,networkService,roomCache,roomService,queueService,
                    sessionService,vipShopService,this,loadedConfig);
            menuService.initialize();
            messageHandler = new LobbyMessageHandler(this,lib,queueService,roomCache,menuService,sessionService);

            registerProtocol();
            worldService.applyOnServerStart();
            npcService.start();
            registerListeners();
            visibilityService.start();
            modeService.start();
            registerCommands();
            restartRoomRefreshTask();
            registerApi();
            logInfo("MoBoxGame-Lobby 已启用，服务器 ID：" + loadedConfig.getServerId()
                    + "，游戏入口：" + loadedConfig.getGames().size());
        } catch (Exception e) {
            logError("MoBoxGame-Lobby 启用失败",e);
            Bukkit.getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (roomRefreshTask != null) {
            roomRefreshTask.cancel();
            roomRefreshTask = null;
        }
        if (menuService != null) {
            menuService.shutdown();
        }
        if (visibilityService != null) {
            visibilityService.shutdown();
        }
        if (modeService != null) {
            modeService.shutdown();
        }
        if (lobbyApiRegistered) {
            getServer().getServicesManager().unregister(LobbyApi.class,this);
            lobbyApiRegistered = false;
        }
        if (playerListener != null) {
            playerListener.cancelTasks();
        }
        if (queueService != null) {
            queueService.shutdown();
        }
        if (vipShopService != null) {
            vipShopService.shutdown();
        }
        if (lib != null && messageHandler != null) {
            lib.getMessageBus().unregister(messageHandler);
        }
        logInfo("MoBoxGame-Lobby 已停用");
    }

    private void registerProtocol() {
        MessageBus bus = lib.getMessageBus();
        bus.register(MessageType.QUEUE_STATUS,messageHandler);
        bus.register(MessageType.ROOM_LIST_SNAPSHOT,messageHandler);
        bus.register(MessageType.ROOM_RESERVE_RESULT,messageHandler);
        bus.register(MessageType.PLAYER_CONNECT,messageHandler);
        bus.register(MessageType.PLAYER_CONNECT_FAILED,messageHandler);
        bus.register(MessageType.RETURN_TO_LOBBY,messageHandler);
        bus.register(MessageType.SERVER_DRAINING,messageHandler);
    }

    private void registerListeners() {
        playerListener = new LobbyPlayerListener(lib,messages,menuService,sessionService,profileService,
                queueService,roomService,worldService,visibilityService,modeService,lobbyConfig);
        Bukkit.getPluginManager().registerEvents(playerListener,this);
        Bukkit.getPluginManager().registerEvents(new NpcListener(npcService),this);
    }

    private void registerCommands() {
        LobbyConfig snapshot = this.lobbyConfig;
        lobbyCommand = new LobbyCommand(this,lib,messages,menuService,roomService,roomCache,queueService,
                sessionService,profileService,snapshot);
        queueCommand = new QueueCommand(messages,queueService,sessionService,snapshot);
        roomsCommand = new RoomsCommand(messages,roomService,snapshot);
        spectateCommand = new SpectateCommand(messages,menuService,networkService,roomCache,roomService,snapshot);
        spawnCommand = new SpawnCommand(messages,sessionService);
        hideCommand = new HideCommand(messages,visibilityService,sessionService);
        flyCommand = new FlyCommand(messages,modeService);

        setExecutor("lobby",lobbyCommand);
        setExecutor("queue",queueCommand);
        setExecutor("rooms",roomsCommand);
        setExecutor("spectate",spectateCommand);
        setExecutor("spawn",spawnCommand);
        setExecutor("hide",hideCommand);
        setExecutor("fly",flyCommand);

        PluginCommand queue = getCommand("queue");
        if (queue != null) {
            queue.setTabCompleter(queueCommand);
        }
        PluginCommand rooms = getCommand("rooms");
        if (rooms != null) {
            rooms.setTabCompleter(roomsCommand);
        }
        PluginCommand spectate = getCommand("spectate");
        if (spectate != null) {
            spectate.setTabCompleter(spectateCommand);
        }
        PluginCommand lobby = getCommand("lobby");
        if (lobby != null) {
            lobby.setTabCompleter(lobbyCommand);
        }
    }

    private void setExecutor(String commandName, org.bukkit.command.CommandExecutor executor) {
        PluginCommand command = getCommand(commandName);
        if (command == null) {
            logWarn("plugin.yml 中缺少命令：" + commandName);
            return;
        }
        command.setExecutor(executor);
    }

    private void registerApi() {
        getServer().getServicesManager().register(LobbyApi.class,this,this,ServicePriority.Normal);
        lobbyApiRegistered = true;
        logInfo("MoBoxGame-Lobby API 已注册到 Bukkit ServicesManager");
    }

    /**
     * 重载配置、消息和所有业务配置快照。
     *
     * @return 是否成功
     */
    public boolean reloadLobby() {
        lastReloadError = "";
        try {
            configService.reload();
            messages.refresh();
            LobbyConfig newConfig = new LobbyConfig();
            newConfig.reload(configService.getConfig());
            logConfigWarnings(newConfig);
            this.lobbyConfig = newConfig;
            profileService.reload(newConfig);
            vipShopService.reload(newConfig);
            queueService.reload(newConfig);
            roomService.reload(newConfig);
            worldService.reload(newConfig);
            worldService.applyOnServerStart();
            npcService.reload(newConfig);
            visibilityService.reload(newConfig);
            modeService.reload(newConfig);
            sessionService.reload(newConfig);
            menuService.reload(newConfig);
            playerListener.reload(newConfig);
            lobbyCommand.reload(newConfig);
            queueCommand.reload(newConfig);
            roomsCommand.reload(newConfig);
            spectateCommand.reload(newConfig);
            for (Player online : Bukkit.getOnlinePlayers()) {
                sessionService.giveLobbyItems(online);
            }
            restartRoomRefreshTask();
            logInfo("MoBoxGame-Lobby 配置已重新加载");
            return true;
        } catch (RuntimeException e) {
            lastReloadError = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            logError("MoBoxGame-Lobby 配置重载失败",e);
            return false;
        }
    }

    public String getLastReloadError() {
        return lastReloadError == null ? "" : lastReloadError;
    }

    private void restartRoomRefreshTask() {
        if (roomRefreshTask != null) {
            roomRefreshTask.cancel();
            roomRefreshTask = null;
        }
        final int seconds = lobbyConfig.getRoomRefreshSeconds();
        if (seconds <= 0 || lib == null) {
            return;
        }
        roomRefreshTask = lib.getPlatform().getScheduler().runSyncTimer(new Runnable() {
            @Override
            public void run() {
                if (!lobbyConfig.isRoomRequestOnJoin()) {
                    return;
                }
                Player carrier = null;
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.isOnline()) {
                        carrier = player;
                        break;
                    }
                }
                if (carrier != null) {
                    roomService.requestAll(carrier);
                }
            }
        },1000L,seconds * 1000L);
    }

    @Override
    public LobbyProfile getProfile(UUID playerUuid) {
        return profileService == null ? null : profileService.getCachedProfile(playerUuid);
    }

    @Override
    public boolean isInQueue(UUID playerUuid) {
        return queueService != null && queueService.isQueued(playerUuid);
    }

    @Override
    public RoomListSnapshotPayload getRoomSnapshot(String gameId) {
        return roomCache == null ? null : roomCache.getSnapshot(gameId);
    }

    @Override
    public void setLevelProvider(LobbyLevelProvider provider) {
        if (profileService != null) {
            profileService.setLevelProvider(provider);
        }
    }

    @Override
    public void setVipProvider(LobbyVipProvider provider) {
        if (profileService != null) {
            profileService.setVipProvider(provider);
        }
    }

    @Override
    public void reload() {
        reloadLobby();
    }

    private void copyResourceIfMissing(String resourcePath, java.nio.file.Path target) {
        if (target == null || Files.exists(target)) {
            return;
        }
        java.io.InputStream input = getResource(resourcePath);
        if (input == null) {
            throw new IllegalStateException("插件 JAR 缺少内置资源：" + resourcePath);
        }
        try {
            java.nio.file.Path parent = target.toAbsolutePath().normalize().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(input,target);
        } catch (IOException e) {
            throw new IllegalStateException("释放内置配置模板失败：" + resourcePath,e);
        } finally {
            try {
                input.close();
            } catch (IOException ignored) {
                //关闭失败不覆盖原始异常。
            }
        }
    }

    private void logInfo(String message) {
        LibLogger logger = lib == null ? null : lib.getPlatform().getLogger();
        if (logger != null) {
            logger.info(message);
        } else {
            getLogger().info(message);
        }
    }

    private void logWarn(String message) {
        LibLogger logger = lib == null ? null : lib.getPlatform().getLogger();
        if (logger != null) {
            logger.warn(message);
        } else {
            getLogger().warning(message);
        }
    }

    private void logConfigWarnings(LobbyConfig config) {
        if (config == null) {
            return;
        }
        for (String warning : config.getHotbarWarnings()) {
            logWarn(warning);
        }
        for (String warning : config.getMainMenuWarnings()) {
            logWarn(warning);
        }
        for (String warning : config.getVipShopWarnings()) {
            logWarn(warning);
        }
    }

    private void logError(String message, Throwable throwable) {
        LibLogger logger = lib == null ? null : lib.getPlatform().getLogger();
        if (logger != null) {
            logger.error(message,throwable);
        } else {
            getLogger().log(Level.SEVERE,message,throwable);
        }
    }

    public LobbyConfig getLobbyConfig() {
        return lobbyConfig;
    }

    public LibApi getLib() {
        return lib;
    }

    public LobbyMessageService getMessages() {
        return messages;
    }

    public PlayerProfileService getProfileService() {
        return profileService;
    }

    public QueueService getQueueService() {
        return queueService;
    }

    public RoomCache getRoomCache() {
        return roomCache;
    }

    public MenuService getMenuService() {
        return menuService;
    }
}
