package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class VipPurchaseProcessorTest {
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    public void deductsThenGrantsAndUsesUniqueKeys() throws Exception {
        FakePoints points = new FakePoints();
        FakeVip vip = new FakeVip(true);

        VipPurchaseResult first = VipPurchaseProcessor.purchase(points,vip,PLAYER,"Tester",
                2,68L,30L * 24L * 60L * 60L * 1000L).get(2,TimeUnit.SECONDS);
        VipPurchaseResult second = VipPurchaseProcessor.purchase(points,vip,PLAYER,"Tester",
                2,68L,30L * 24L * 60L * 60L * 1000L).get(2,TimeUnit.SECONDS);

        assertEquals(VipPurchaseStatus.SUCCESS,first.getStatus());
        assertEquals(VipPurchaseStatus.SUCCESS,second.getStatus());
        assertEquals(2,points.deductKeys.size());
        assertFalse(points.deductKeys.get(0).equals(points.deductKeys.get(1)));
        assertEquals(points.deductKeys.get(0),first.getDeductKey());
        assertFalse(first.getDeductKey().equals(first.getRefundKey()));
        assertTrue(points.addKeys.isEmpty());
        assertEquals(2,vip.levels.size());
        assertEquals(Integer.valueOf(2),vip.levels.get(0));
    }

    @Test
    public void grantFailureRefundsWithIndependentIdempotencyKey() throws Exception {
        FakePoints points = new FakePoints();
        FakeVip vip = new FakeVip(false);

        VipPurchaseResult result = VipPurchaseProcessor.purchase(points,vip,PLAYER,"Tester",
                5,238L,30L * 24L * 60L * 60L * 1000L).get(2,TimeUnit.SECONDS);

        assertEquals(VipPurchaseStatus.GRANT_FAILED_REFUNDED,result.getStatus());
        assertEquals(1,points.addKeys.size());
        assertEquals(1,points.addAmounts.size());
        assertEquals(Long.valueOf(238L),points.addAmounts.get(0));
        assertFalse(result.getDeductKey().equals(result.getRefundKey()));
        assertEquals(result.getRefundKey(),points.addKeys.get(0));
        assertTrue(points.addKeys.get(0).startsWith("lobby-vip-refund-"));
    }

    @Test
    public void insufficientBalanceDoesNotGrantOrRefund() throws Exception {
        FakePoints points = new FakePoints();
        points.deductOutcome = new PointsChangeOutcome("INSUFFICIENT_BALANCE",12L,0L);
        FakeVip vip = new FakeVip(true);

        VipPurchaseResult result = VipPurchaseProcessor.purchase(points,vip,PLAYER,"Tester",
                1,38L,30L * 24L * 60L * 60L * 1000L).get(2,TimeUnit.SECONDS);

        assertEquals(VipPurchaseStatus.INSUFFICIENT_BALANCE,result.getStatus());
        assertEquals(12L,result.getBalanceAfter());
        assertTrue(vip.levels.isEmpty());
        assertTrue(points.addKeys.isEmpty());
    }

    @Test
    public void refundFailureIsReportedForManualRecovery() throws Exception {
        FakePoints points = new FakePoints();
        points.addOutcome = new PointsChangeOutcome("UNKNOWN",-1L,0L);
        FakeVip vip = new FakeVip(false);

        VipPurchaseResult result = VipPurchaseProcessor.purchase(points,vip,PLAYER,"Tester",
                6,268L,30L * 24L * 60L * 60L * 1000L).get(2,TimeUnit.SECONDS);

        assertEquals(VipPurchaseStatus.GRANT_FAILED_REFUND_FAILED,result.getStatus());
        assertNotNull(result.getDeductKey());
        assertNotNull(result.getRefundKey());
        assertEquals(1,points.addKeys.size());
    }

    private static final class FakePoints implements PointsGateway {
        private PointsChangeOutcome deductOutcome = new PointsChangeOutcome("APPLIED",100L,0L);
        private PointsChangeOutcome addOutcome = new PointsChangeOutcome("APPLIED",200L,0L);
        private final List<String> deductKeys = new ArrayList<String>();
        private final List<String> addKeys = new ArrayList<String>();
        private final List<Long> addAmounts = new ArrayList<Long>();

        @Override
        public CompletableFuture<PointsChangeOutcome> deduct(UUID playerId, String playerName, long amount,
                                                              String transactionKey, String reason, String source) {
            deductKeys.add(transactionKey);
            return CompletableFuture.completedFuture(deductOutcome);
        }

        @Override
        public CompletableFuture<PointsChangeOutcome> add(UUID playerId, String playerName, long amount,
                                                           String transactionKey, String reason, String source) {
            addKeys.add(transactionKey);
            addAmounts.add(Long.valueOf(amount));
            return CompletableFuture.completedFuture(addOutcome);
        }
    }

    private static final class FakeVip implements VipGateway {
        private final boolean success;
        private final List<Integer> levels = new ArrayList<Integer>();

        private FakeVip(boolean success) {
            this.success = success;
        }

        @Override
        public CompletableFuture<VipGrantOutcome> grant(UUID playerId, String playerName, int level,
                                                         long durationMillis, String source, String operator) {
            levels.add(Integer.valueOf(level));
            return CompletableFuture.completedFuture(new VipGrantOutcome(success,
                    success ? "SUCCESS" : "DATABASE_ERROR"));
        }
    }
}
