package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lobby.Shop.PointsChangeOutcome;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PointsApiHookTest {
    @Test
    public void reflectsReadyBalanceFormatAndDeductResult() throws Exception {
        FakePointsApi api = new FakePointsApi(true,120L);
        api.deductResult = new FakePointsResult(new FakeStatus("APPLIED"),new FakeAccount(82L),38L);
        PointsApiHook hook = new PointsApiHook(api,null);
        UUID player = UUID.randomUUID();

        assertTrue(hook.isReady());
        assertEquals(120L,hook.getBalance(player));
        assertEquals("120",hook.formatPoints(120L));
        PointsChangeOutcome outcome = hook.deduct(player,"Tester",38L,"buy-key","VIP","Lobby")
                .get(2,TimeUnit.SECONDS);
        assertTrue(outcome.isApplied());
        assertEquals(82L,outcome.getBalanceAfter());
        assertEquals(38L,outcome.getAppliedAmount());
        assertEquals("buy-key",api.lastKey);
    }

    @Test
    public void reportsNotReadyPointsApiWithoutThrowing() {
        PointsApiHook hook = new PointsApiHook(new FakePointsApi(false,0L),null);
        assertFalse(hook.isReady());
    }

    @Test
    public void recognizesPointsApiServiceClassName() {
        assertTrue(PointsApiLookup.isPointsApiClass("org.moboxmc.MoBoxGame.Points.API.PointsApi"));
        assertFalse(PointsApiLookup.isPointsApiClass("org.moboxmc.MoBoxGame.VIP.API.VipApi"));
    }

    public static final class FakePointsApi {
        private final boolean ready;
        private final long balance;
        public FakePointsResult deductResult = new FakePointsResult(new FakeStatus("APPLIED"),
                new FakeAccount(0L),0L);
        public String lastKey = "";

        public FakePointsApi(boolean ready, long balance) {
            this.ready = ready;
            this.balance = balance;
        }

        public boolean isReady() {
            return ready;
        }

        public long getBalance(UUID playerId) {
            return balance;
        }

        public String formatPoints(long points) {
            return String.valueOf(points);
        }

        public CompletableFuture<FakePointsResult> deduct(UUID playerId, String playerName, long amount,
                                                           String transactionKey, String reason, String source) {
            lastKey = transactionKey;
            return CompletableFuture.completedFuture(deductResult);
        }

        public CompletableFuture<FakePointsResult> add(UUID playerId, String playerName, long amount,
                                                        String transactionKey, String reason, String source) {
            lastKey = transactionKey;
            return CompletableFuture.completedFuture(new FakePointsResult(new FakeStatus("APPLIED"),
                    new FakeAccount(balance + amount),amount));
        }
    }

    public static final class FakePointsResult {
        private final FakeStatus status;
        private final FakeAccount accountAfter;
        private final long appliedAmount;

        public FakePointsResult(FakeStatus status, FakeAccount accountAfter, long appliedAmount) {
            this.status = status;
            this.accountAfter = accountAfter;
            this.appliedAmount = appliedAmount;
        }

        public FakeStatus getStatus() {
            return status;
        }

        public FakeAccount getAccountAfter() {
            return accountAfter;
        }

        public long getAppliedAmount() {
            return appliedAmount;
        }
    }

    public static final class FakeStatus {
        private final String name;

        public FakeStatus(String name) {
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final class FakeAccount {
        private final long balance;

        public FakeAccount(long balance) {
            this.balance = balance;
        }

        public long getBalance() {
            return balance;
        }
    }
}
