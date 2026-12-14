package org.moboxmc.MoBoxGame.Lobby.Shop;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface VipGateway {
    CompletableFuture<VipGrantOutcome> grant(UUID playerId, String playerName, int level,
                                              long durationMillis, String source, String operator);
}
