package org.moboxmc.MoBoxGame.Lobby.Shop;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface VipSwitchGateway {
    CompletableFuture<VipSwitchOutcome> switchActive(UUID playerId, String playerName, int targetLevel);
}