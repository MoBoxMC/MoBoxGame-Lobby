package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.bukkit.entity.Player;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyPermissions;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipGrant;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.VipTierDefinition;
import org.moboxmc.MoBoxGame.Lobby.Integration.PointsApiHook;
import org.moboxmc.MoBoxGame.Lobby.Integration.PointsApiLookup;
import org.moboxmc.MoBoxGame.Lobby.Integration.VipApiHook;
import org.moboxmc.MoBoxGame.Lobby.Profile.PlayerProfileService;
import org.moboxmc.MoBoxGame.Lobby.Util.LobbyText;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 大厅 VIP 页面与点券购买流程。
 *
 * PointsApi/VipApi 都通过 ServicesManager 反射适配；写操作全部异步执行，
 * 完成后统一切回 Lobby 主线程刷新玩家资料和页面。
 */
public final class VipShopService {
    private static final String SOURCE = "MoBoxGame-Lobby";
    private final LibApi lib;
    private final MessageService messages;
    private final PlayerProfileService profileService;
    private final java.util.Set<UUID> pendingPurchases;
    private volatile LobbyConfig config;
    private volatile PointsApiHook pointsApi;

    public VipShopService(LibApi lib, MessageService messages, PlayerProfileService profileService,
                          LobbyConfig config) {
        this.lib = lib;
        this.messages = messages;
        this.profileService = profileService;
        this.config = config;
        this.pendingPurchases = Collections.newSetFromMap(new ConcurrentHashMap<UUID,Boolean>());
        this.pointsApi = discoverPointsApi();
    }

    public void reload(LobbyConfig newConfig) {
        this.config = newConfig;
        this.pointsApi = discoverPointsApi();
    }

    public void shutdown() {
        pendingPurchases.clear();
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
        if (player == null) {
            return new VipShopSnapshot(false,"-",false,null,"-","-",
                    new ArrayList<LobbyVipGrant>(),"-",false);
        }
        PointsApiHook points = pointsApi;
        boolean pointsAvailable = points != null && points.isReady();
        String balanceText = pointsAvailable
                ? points.formatPoints(points.getBalance(player.getUniqueId()))
                : LobbyText.plain(messages,"vip.shop.unavailable");
        VipApiHook vip = profileService.getVipApiHook();
        LobbyVipData current = null;
        List<LobbyVipGrant> grants = null;
        boolean vipAvailable = vip != null && vip.isShopSupported();
        if (vip != null) {
            current = vip.getVipData(player.getUniqueId(),player.getName());
            grants = vip.getActiveGrants(player.getUniqueId());
            if (current == null || grants == null) {
                vipAvailable = false;
            }
        }
        if (current == null) {
            current = new LobbyVipData(false,"",0,0L);
        }
        if (grants == null) {
            grants = new ArrayList<LobbyVipGrant>();
        }
        String currentLabel = current.isActive()
                ? (current.getLabel() == null || current.getLabel().trim().isEmpty()
                ? tierName(current.getVipLevel()) : current.getLabel())
                : LobbyText.plain(messages,"vip.shop.no-active");
        String expiresText = current.isActive()
                ? formatExpiry(current.getExpiresAt())
                : "-";
        String grantsText = vipAvailable
                ? formatGrants(grants)
                : LobbyText.plain(messages,"vip.shop.unavailable");
        return new VipShopSnapshot(pointsAvailable,balanceText,vipAvailable,current,
                currentLabel,expiresText,grants,grantsText,
                pendingPurchases.contains(player.getUniqueId()));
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

    public String formatGrants(List<LobbyVipGrant> grants) {
        if (grants == null || grants.isEmpty()) {
            return LobbyText.plain(messages,"vip.shop.no-grants");
        }
        StringBuilder builder = new StringBuilder();
        long now = System.currentTimeMillis();
        for (LobbyVipGrant grant : grants) {
            if (!grant.isActive(now)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append("&7, ");
            }
            builder.append("&f").append(tierName(grant.getLevel()))
                    .append(" &7(").append(formatExpiry(grant.getExpiresAt())).append(")");
        }
        return builder.length() == 0 ? LobbyText.plain(messages,"vip.shop.no-grants") : builder.toString();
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

    public String formatExpiry(long expiresAt) {
        if (expiresAt <= 0L) {
            return "-";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm",Locale.ROOT).format(new Date(expiresAt));
    }

    /**
     * 启动一次非阻塞购买；同一玩家同时只允许一个购买请求。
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
        if (vip == null || !vip.isShopSupported()) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.vip-unavailable"));
            return false;
        }
        final UUID playerId = player.getUniqueId();
        if (!pendingPurchases.add(playerId)) {
            player.sendMessage(LobbyText.prefixed(messages,"vip.shop.purchase-busy"));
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
                        completePurchase(playerId,player.getName(),tier,result,error,refreshCallback);
                    });
        } catch (RuntimeException e) {
            pendingPurchases.remove(playerId);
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

    private void completePurchase(final UUID playerId, final String playerName, final VipTierDefinition tier,
                                  final VipPurchaseResult result, final Throwable error,
                                  final Runnable refreshCallback) {
        Runnable task = new Runnable() {
            @Override
            public void run() {
                pendingPurchases.remove(playerId);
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
        try {
            lib.getPlatform().getScheduler().runSync(task);
        } catch (RuntimeException e) {
            lib.getPlatform().getLogger().error("切回主线程刷新 VIP 购买结果失败",e);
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

    private Map<String,Object> tierPlaceholders(VipTierDefinition tier) {
        Map<String,Object> placeholders = new LinkedHashMap<String,Object>();
        placeholders.put("tier",tier.getItem().getDisplayName());
        placeholders.put("level",String.valueOf(tier.getLevel()));
        placeholders.put("price",formatPrice(tier.getPricePoints()));
        return placeholders;
    }
}
