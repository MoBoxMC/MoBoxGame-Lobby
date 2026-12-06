package org.moboxmc.MoBoxGame.Lobby.API;

import java.util.UUID;

/**
 * VIP 可选接入接口。
 *
 * 未注册实现时，Lobby 会优先自动接入 MoBoxGame-VIP 的 VipApi；
 * VIP API 不可用或关闭时，再根据 vip.permissions 使用权限回退。
 * 实现方应只读返回 VIP 状态，不直接修改权限组。
 */
public interface LobbyVipProvider {
    LobbyVipData getVipData(UUID playerUuid, String playerName);
}
