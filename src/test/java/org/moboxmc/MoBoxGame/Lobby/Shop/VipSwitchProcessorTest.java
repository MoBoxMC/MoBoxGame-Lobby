package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class VipSwitchProcessorTest {
    private static final UUID PLAYER = UUID.randomUUID();

    @Test
    public void rejectsTargetWithoutRemainingTime() throws Exception {
        FakeGateway gateway = new FakeGateway();
        LobbyVipData current = current(1,0L,1000L,0L);

        VipSwitchOutcome outcome = VipSwitchProcessor.switchActive(
                gateway,current,PLAYER,"Tester",2,5000L).get(2,TimeUnit.SECONDS);

        assertFalse(outcome.isSuccess());
        assertEquals(VipSwitchProcessor.CODE_TARGET_NOT_OWNED,outcome.getCode());
        assertEquals(0,gateway.calls);
    }

    @Test
    public void rejectsTargetAlreadyActive() throws Exception {
        FakeGateway gateway = new FakeGateway();
        LobbyVipData current = current(2,0L,60000L,60000L);

        VipSwitchOutcome outcome = VipSwitchProcessor.switchActive(
                gateway,current,PLAYER,"Tester",2,5000L).get(2,TimeUnit.SECONDS);

        assertFalse(outcome.isSuccess());
        assertEquals(VipSwitchProcessor.CODE_ALREADY_ACTIVE,outcome.getCode());
        assertEquals(0,gateway.calls);
    }

    @Test
    public void rejectsWhileSwitchCooldownIsActive() throws Exception {
        FakeGateway gateway = new FakeGateway();
        long now = 5000L;
        LobbyVipData current = current(1,7000L,60000L,60000L);

        VipSwitchOutcome outcome = VipSwitchProcessor.switchActive(
                gateway,current,PLAYER,"Tester",2,now).get(2,TimeUnit.SECONDS);

        assertFalse(outcome.isSuccess());
        assertEquals(VipSwitchProcessor.CODE_SWITCH_COOLDOWN,outcome.getCode());
        assertEquals(2000L,outcome.getCooldownRemainingMillis());
        assertEquals(0,gateway.calls);
    }

    @Test
    public void delegatesEligibleSwitchAndReturnsGatewayResult() throws Exception {
        FakeGateway gateway = new FakeGateway();
        LobbyVipData current = current(1,0L,60000L,60000L);
        LobbyVipData switched = current(2,0L,60000L,60000L);
        gateway.result = VipSwitchOutcome.success(switched,3600000L);

        VipSwitchOutcome outcome = VipSwitchProcessor.switchActive(
                gateway,current,PLAYER,"Tester",2,5000L).get(2,TimeUnit.SECONDS);

        assertTrue(outcome.isSuccess());
        assertEquals(1,gateway.calls);
        assertEquals(2,gateway.lastLevel);
        assertEquals(3600000L,outcome.getCooldownRemainingMillis());
    }

    @Test
    public void convertsGatewayExceptionsAndMissingFuturesToFriendlyFailure() throws Exception {
        LobbyVipData current = current(1,0L,60000L,60000L);

        FakeGateway throwing = new FakeGateway();
        throwing.throwError = true;
        VipSwitchOutcome thrown = VipSwitchProcessor.switchActive(
                throwing,current,PLAYER,"Tester",2,5000L).get(2,TimeUnit.SECONDS);
        assertEquals(VipSwitchProcessor.CODE_API_ERROR,thrown.getCode());

        FakeGateway exceptional = new FakeGateway();
        exceptional.exceptional = true;
        VipSwitchOutcome error = VipSwitchProcessor.switchActive(
                exceptional,current,PLAYER,"Tester",2,5000L).get(2,TimeUnit.SECONDS);
        assertEquals(VipSwitchProcessor.CODE_API_ERROR,error.getCode());

        FakeGateway empty = new FakeGateway();
        empty.returnNull = true;
        VipSwitchOutcome nullResult = VipSwitchProcessor.switchActive(
                empty,current,PLAYER,"Tester",2,5000L).get(2,TimeUnit.SECONDS);
        assertEquals(VipSwitchProcessor.CODE_API_ERROR,nullResult.getCode());
    }

    @Test
    public void precheckReturnsNullForEligibleSwitch() {
        assertNull(VipSwitchProcessor.precheck(current(1,0L,60000L,60000L),2,5000L));
    }

    private LobbyVipData current(int activeLevel, long nextSwitchAt,
                                 long activeRemaining, long targetRemaining) {
        Map<Integer,Long> remaining = new LinkedHashMap<Integer,Long>();
        remaining.put(Integer.valueOf(activeLevel),Long.valueOf(activeRemaining));
        if (activeLevel != 2) {
            remaining.put(Integer.valueOf(2),Long.valueOf(targetRemaining));
        } else if (targetRemaining > 0L) {
            remaining.put(Integer.valueOf(2),Long.valueOf(targetRemaining));
        }
        return new LobbyVipData(activeRemaining > 0L,"VIP " + activeLevel,activeLevel,
                activeRemaining,remaining,nextSwitchAt);
    }

    private static final class FakeGateway implements VipSwitchGateway {
        private int calls;
        private int lastLevel;
        private boolean throwError;
        private boolean exceptional;
        private boolean returnNull;
        private VipSwitchOutcome result;

        @Override
        public CompletableFuture<VipSwitchOutcome> switchActive(UUID playerId, String playerName,
                                                                int targetLevel) {
            calls++;
            lastLevel = targetLevel;
            if (throwError) {
                throw new RuntimeException("gateway error");
            }
            if (returnNull) {
                return null;
            }
            if (exceptional) {
                CompletableFuture<VipSwitchOutcome> failed = new CompletableFuture<VipSwitchOutcome>();
                failed.completeExceptionally(new RuntimeException("async error"));
                return failed;
            }
            return CompletableFuture.completedFuture(result);
        }
    }
}