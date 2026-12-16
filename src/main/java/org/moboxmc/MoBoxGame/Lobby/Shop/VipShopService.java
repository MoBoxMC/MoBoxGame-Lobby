package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.VipTierDefinition;
import org.moboxmc.MoBoxGame.Lobby.Integration.PointsApiHook;
import org.moboxmc.MoBoxGame.Lobby.Integration.PointsApiLookup;
import org.moboxmc.MoBoxGame.Lobby.Integration.VipApiHook;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;
import org.moboxmc.MoBoxGame.Lobby.Util.VipDurationFormatter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 大厅 VIP 页面、点券购买与当前生效等级切换流程。
 *
 * PointsApi/VipApi 都通过 ServicesManager 反射适配；所有写操作全部异步执行，
 * 完成后统一切回 Lobby 主线程刷新玩家资料和页面。
 */
public final class VipShopService {
    private final LibApi lib;
    private final MessageService messages;
    private final PlayerProfileService profileService;
    private final VipOperationGuard operationGuard;
    private volatile LobbyConfig config;
    private volatile PointsApiHook pointsApi;

    public VipShopService(LibApi lib, MessageService messages, PlayerProfileService profileService,
                          LobbyConfig config) {
        this.lib = lib;
        this.messages = messages;
        this.profileService = profileService;
        this.config = config;
        this.operationGuard = new VipOperationGuard();
        this.pointsApi = discoverPointsApi();
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        this.pointsApi = discoverPointsApi();
    }

    public void shutdown() {
        operationGuard.clear();
    }

    private PointsApiHook discoverPointsApi() {
        Object api = PointsApiLookup.findRegisteredApi();
        if (api == null) {
            return null;
        }
        try {
            PointsApiHook hook = new PointsApiHook(api,lib.getPlatform().getLogger());
            lib.getPlatform().getLogger().info("已通过 ServicesManager 接入 MoBoxGame-Points API");
            return hook;
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().error("自动接入 MoBoxGame-Points 失败",e);
            return null;
        }
    }

    public VipShopSnapshot buildSnapshot(Player player) {
        LobbyConfig snapshotConfig = config;
        String unavailable = LobbyText.plain(messages,"vip.shop.unavailable");
        if (player == null) {
            return emptySnapshot(snapshotConfig,unavailable);
        }
        PointsApiHook points = pointsApi;
        boolean pointsAvailable = points != null && points.isReady();
        String balanceText = pointsAvailable
                ? points.formatPoints(points.getBalance(player.getUniqueId()))
                : unavailable;
        VipApiHook vip = profileService.getVipApiHook();
        boolean vipAvailable = vip != null && vip.isApi3Supported();
        String vipUnavailableText = vip == null
                ? unavailable
                : LobbyText.plain(messages,"vip.shop.api-unsupported");
        String remainingUnavailableText = vip == null
                ? unavailable
                : LobbyText.plain(messages,"vip.shop.remaining-unavailable");
        LobbyVipData current = LobbyVipData.empty();
        if (vipAvailable) {
            LobbyVipData loaded = vip.getVipData(player.getUniqueId(),player.getName());
            if (loaded == null) {
                vipAvailable = false;
            } else {
                current = loaded;
            }
        }
        String currentLabel;
        if (!vipAvailable) {
            currentLabel = vipUnavailableText;
        } else if (current.isActive()) {
            String label = current.getLabel();
            currentLabel = label == null || label.trim().isEmpty()
                    ? tierName(current.getActiveLevel()) : label;
        } else {
            currentLabel = LobbyText.plain(messages,"vip.shop.no-active");
        }

        Map<Integer,Long> remainingByLevel = new LinkedHashMap<Integer,Long>();
        Map<Integer,String> remainingTextByLevel = new LinkedHashMap<Integer,String>();
        StringBuilder summary = new StringBuilder();
        if (snapshotConfig != null) {
            for (VipTierDefinition tier : snapshotConfig.getVipTiers()) {
                int level = tier.getLevel();
                long remaining = vipAvailable ? current.getRemainingMillis(level) : 0L;
                String text = vipAvailable
                        ? VipDurationFormatter.formatRemaining(messages,remaining)
                        : remainingUnavailableText;
                remainingByLevel.put(Integer.valueOf(level),Long.valueOf(remaining));
                remainingTextByLevel.put(Integer.valueOf(level),text);
                if (vipAvailable && remaining > 0L) {
                    if (summary.length() > 0) {
                        summary.append("&7, ");
                    }
                    summary.append("&f").append(tierName(level)).append(" &7").append(text);
                }
            }
        }
        String grantsText = vipAvailable
                ? (summary.length() == 0L ? LobbyText.plain(messages,"vip.shop.no-grants") : summary.toString())
                : vipUnavailableText;
        long now = System.currentTimeMillis();
        long cooldown = vipAvailable ? current.getCooldownRemainingMillis(now) : 0L;
        String cooldownText = vipAvailable
                ? VipDurationFormatter.formatCooldown(messages,cooldown)
                : remainingUnavailableText;
        String operation = operationGuard.getOperation(player.getUniqueId());
        return new VipShopSnapshot(pointsAvailable,balanceText,vipAvailable,vipUnavailableText,
                current,currentLabel,remainingByLevel,remainingTextByLevel,grantsText,
                cooldown,cooldownText,VipOperationGuard.PURCHASE.equals(operation),
                VipOperationGuard.SWITCH.equals(operation));
    }

    private VipShopSnapshot emptySnapshot(LobbyConfig snapshotConfig, String unavailable) {
        Map<Integer,Long> remainingByLevel = new LinkedHashMap<Integer,Long>();
        Map<Integer,String> remainingTextByLevel = new LinkedHashMap<Integer,String>();
        if (snapshotConfig != null) {
            for (VipTierDefinition tier : snapshotConfig.getVipTiers()) {
                remainingByLevel.put(Integer.valueOf(tier.getLevel()),Long.valueOf(0L));
                remainingTextByLevel.put(Integer.valueOf(tier.getLevel()),unavailable);
            }
        }
        return new VipShopSnapshot(false,"-",false,unavailable,LobbyVipData.empty(),unavailable,
                remainingByLevel,remainingTextByLevel,unavailable,0L,unavailable,false,false);
    }

    public String formatPrice(long pricePoints) {
        PointsApiHook points = pointsApi;
        if (points != null && points.isReady()) {
            try {
                return points.formatPoints(pricePoints);
            } catch (RuntimeException ignored) {
                //格式化失败时退回原始点券数
            }
        }
        return String.valueOf(pricePoints);
    }

    public String tierName(int level) {
        LobbyConfig snapshot = config;
        if (snapshot != null) {
            for (VipTierDefinition tier : snapshot.getVipTiers()) {
                if (tier.getLevel() == level) {
                    return tier.getItem().getDisplayName();
                }
            }
        }
        return "VIP " + level;
    }

    /**
     * 启动一次非阻塞购买；同一玩家同时只允许一个购买或切换请求。
     */
    public boolean startPurchase(Player player, VipTierDefinition tier, Runnable refreshCallback) {
        if (player == null || !player.isOnline() || tier == null) {
            return false;
        }
        LobbyConfig snapshot = config;
        if (snapshot == null || !snapshot.isVipShopEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.disabled"));
            return false;
        }
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return false;
        }
        PointsApiHook points = pointsApi;
        if (points == null || !points.isReady()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.points-unavailable"));
            return false;
        }
        VipApiHook vip = profileService.getVipApiHook();
        if (vip == null) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.vip-unavailable"));
            return false;
        }
        if (!vip.isApi3Supported()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.api-unsupported"));
            return false;
        }
        if (!vip.isPurchaseSupported()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.vip-unavailable"));
            return false;
        }
        final UUID playerId = player.getUniqueId();
        if (!operationGuard.tryStart(playerId,VipOperationGuard.PURCHASE)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.operation-busy"));
            return false;
        }
        Map<String,Object> placeholders = tierPlaceholders(tier);
        placeholders.put("days",String.valueOf(snapshot.getVipShopDurationDays()));
        player.sendMessage(LobbyText.prefixed(messages,"vip.shop.purchase-processing",placeholders));
        final long durationMillis = snapshot.getVipShopDurationDays() * 24L * 60L * 60L * 1000L;
        try {
            if (refreshCallback != null) {
                refreshCallback.run();
            }
            VipPurchaseProcessor.purchase(points,vip,playerId,player.getName(),tier.getLevel(),
                    tier.getPricePoints(),durationMillis).whenComplete((result,error) -> {
                        completePurchase(playerId,tier,result,error,refreshCallback);
                    });
        } catch (RuntimeException e) {
            operationGuard.finish(playerId,VipOperationGuard.PURCHASE);
            lib.getPlatform().getLogger().error("启动 VIP 购买流程失败",e);
            if (player.isOnline()) {
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.purchase-failed"));
                if (refreshCallback != null) {
                    refreshCallback.run();
                }
            }
        }
        return true;
    }

    /**
     * 启动一次非阻塞当前生效等级切换；不修改点券或各档余额。
     */
    public boolean startSwitch(Player player, final VipTierDefinition tier, final Runnable refreshCallback) {
        if (player == null || !player.isOnline() || tier == null) {
            return false;
        }
        LobbyConfig snapshot = config;
        if (snapshot == null || !snapshot.isVipShopEnabled()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.disabled"));
            return false;
        }
        if (!player.hasPermission(LobbyPermissions.USE)) {
            player.sendMessage(LobbyText.prefixed(messages,"general.no-permission"));
            return false;
        }
        VipApiHook vip = profileService.getVipApiHook();
        if (vip == null) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.vip-unavailable"));
            return false;
        }
        if (!vip.isApi3Supported()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.api-unsupported"));
            return false;
        }
        if (!vip.isSwitchSupported()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-unavailable"));
            return false;
        }
        final UUID playerId = player.getUniqueId();
        if (!operationGuard.tryStart(playerId,VipOperationGuard.SWITCH)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.operation-busy"));
            return false;
        }
        LobbyVipData current;
        try {
            current = vip.getVipData(playerId,player.getName());
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().error("读取 VIP 切换前状态失败",e);
            current = null;
        }
        if (current == null) {
            operationGuard.finish(playerId,VipOperationGuard.SWITCH);
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-failed"));
            return false;
        }
        long now = System.currentTimeMillis();
        VipSwitchOutcome blocked = VipSwitchProcessor.precheck(current,tier.getLevel(),now);
        if (blocked != null) {
            operationGuard.finish(playerId,VipOperationGuard.SWITCH);
            handleSwitchOutcome(player,tier,blocked);
            if (refreshCallback != null) {
                refreshCallback.run();
            }
            return false;
        }
        Map<String,Object> placeholders = tierPlaceholders(tier);
        player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-processing",placeholders));
        try {
            if (refreshCallback != null) {
                refreshCallback.run();
            }
            VipSwitchProcessor.switchActive(vip,current,playerId,player.getName(),tier.getLevel(),now)
                    .whenComplete((outcome,error) -> {
                        completeSwitch(playerId,tier,outcome,error,refreshCallback);
                    });
        } catch (RuntimeException e) {
            operationGuard.finish(playerId,VipOperationGuard.SWITCH);
            lib.getPlatform().getLogger().error("启动 VIP 切换流程失败",e);
            if (player.isOnline()) {
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-failed"));
                if (refreshCallback != null) {
                    refreshCallback.run();
                }
            }
        }
        return true;
    }

    private void completePurchase(final UUID playerId, final VipTierDefinition tier,
                                  final VipPurchaseResult result, final Throwable error,
                                  final Runnable refreshCallback) {
        operationGuard.finish(playerId,VipOperationGuard.PURCHASE);
        Runnable task = new Runnable() {
            @Override
            public void run() {
                Player player = org.bukkit.Bukkit.getPlayer(playerId);
                if (player == null || !player.isOnline()) {
                    return;
                }
                if (error != null || result == null) {
                    lib.getPlatform().getLogger().error("VIP 购买异步流程异常：" + playerId,error == null
                            ? new IllegalStateException("missing purchase result") : error);
                    player.sendMessage(LobbyText.prefixed(messages,"vip.shop.purchase-failed"));
                } else {
                    handlePurchaseResult(player,tier,result);
                }
                profileService.refresh(player);
                if (refreshCallback != null) {
                    refreshCallback.run();
                }
            }
        };
        scheduleSync(task,"VIP 购买");
    }

    private void completeSwitch(final UUID playerId, final VipTierDefinition tier,
                                final VipSwitchOutcome outcome, final Throwable error,
                                final Runnable refreshCallback) {
        operationGuard.finish(playerId,VipOperationGuard.SWITCH);
        Runnable task = new Runnable() {
            @Override
            public void run() {
                Player player = org.bukkit.Bukkit.getPlayer(playerId);
                if (player == null || !player.isOnline()) {
                    return;
                }
                if (error != null || outcome == null) {
                    lib.getPlatform().getLogger().error("VIP 切换异步流程异常：" + playerId,error == null
                            ? new IllegalStateException("missing switch result") : error);
                    player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-failed"));
                } else {
                    handleSwitchOutcome(player,tier,outcome);
                }
                profileService.refresh(player);
                if (refreshCallback != null) {
                    refreshCallback.run();
                }
            }
        };
        scheduleSync(task,"VIP 切换");
    }

    private void scheduleSync(final Runnable task, String action) {
        try {
            lib.getPlatform().getScheduler().runSync(new Runnable() {
                @Override
                public void run() {
                    try {
                        task.run();
                    } catch (RuntimeException e) {
                        lib.getPlatform().getLogger().error("VIP " + action + "回调异常",e);
                    }
                }
            });
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().error("切回主线程刷新 " + action + " 结果失败",e);
        }
    }

    private void handlePurchaseResult(Player player, VipTierDefinition tier, VipPurchaseResult result) {
        Map<String,Object> placeholders = tierPlaceholders(tier);
        placeholders.put("days",String.valueOf(config.getVipShopDurationDays()));
        placeholders.put("deduct_key",result.getDeductKey());
        placeholders.put("refund_key",result.getRefundKey());
        switch (result.getStatus()) {
            case SUCCESS:
                lib.getPlatform().getLogger().info("玩家 " + player.getName() + " 购买 VIP 等级 "
                        + tier.getLevel() + " 成功，扣款键=" + result.getDeductKey());
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.purchase-success",placeholders));
                break;
            case INSUFFICIENT_BALANCE:
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.insufficient-balance",placeholders));
                break;
            case GRANT_FAILED_REFUNDED:
                lib.getPlatform().getLogger().warn("VIP 授予失败，已退款：" + player.getName()
                        + " 等级=" + tier.getLevel() + " 扣款键=" + result.getDeductKey()
                        + " 退款键=" + result.getRefundKey());
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.grant-failed-refunded",placeholders));
                break;
            case GRANT_FAILED_REFUND_FAILED:
                lib.getPlatform().getLogger().error("VIP 授予失败且退款失败：" + player.getName()
                        + " 等级=" + tier.getLevel() + " 扣款键=" + result.getDeductKey()
                        + " 退款键=" + result.getRefundKey() + " 原因=" + result.getDetail());
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.grant-failed-refund-failed",placeholders));
                break;
            case DEDUCT_FAILED:
            default:
                lib.getPlatform().getLogger().warn("VIP 购买扣款失败：" + player.getName()
                        + " 扣款键=" + result.getDeductKey() + " 原因=" + result.getDetail());
                player.sendMessage(LobbyText.prefixed(messages,"vip.shop.purchase-failed"));
                break;
        }
    }

    private void handleSwitchOutcome(Player player, VipTierDefinition tier, VipSwitchOutcome outcome) {
        Map<String,Object> placeholders = tierPlaceholders(tier);
        String cooldownText = VipDurationFormatter.formatCooldown(messages,
                outcome == null ? 0L : outcome.getCooldownRemainingMillis());
        placeholders.put("cooldown",cooldownText);
        placeholders.put("switch_cd",cooldownText);
        if (outcome != null && outcome.isSuccess()) {
            lib.getPlatform().getLogger().info("玩家 " + player.getName() + " 切换当前生效 VIP 等级为 "
                    + tier.getLevel());
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-success",placeholders));
            return;
        }
        String code = outcome == null ? VipSwitchProcessor.CODE_API_ERROR : outcome.getCode();
        if (VipSwitchProcessor.CODE_SWITCH_COOLDOWN.equals(code)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-cooldown",placeholders));
        } else if (VipSwitchProcessor.CODE_TARGET_NOT_OWNED.equals(code)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-no-remaining",placeholders));
        } else if (VipSwitchProcessor.CODE_ALREADY_ACTIVE.equals(code)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-already-active",placeholders));
        } else if (VipSwitchProcessor.CODE_UNSUPPORTED.equals(code)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-unavailable",placeholders));
        } else {
            lib.getPlatform().getLogger().warn("VIP 切换失败：" + player.getName()
                    + " 等级=" + tier.getLevel() + " 代码=" + code);
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.switch-failed",placeholders));
        }
    }

    private Map<String,Object> tierPlaceholders(VipTierDefinition tier) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("tier",tier.getItem().getDisplayName());
        placeholders.put("level",String.valueOf(tier.getLevel()));
        placeholders.put("price",formatPrice(tier.getPricePoints()));
        return placeholders;
    }
}