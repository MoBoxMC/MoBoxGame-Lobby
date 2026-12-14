package org.moboxmc.MoBoxGame.Lobby.Shop;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface PointsGateway {
    CompletableFuture<PointsChangeOutcome> deduct(UUID playerId, String playerName, long amount,
                                                   String transactionKey, String reason, String source);
    CompletableFuture<PointsChangeOutcome> add(UUID playerId, String playerName, long amount,
                                                String transactionKey, String reason, String source);
}
