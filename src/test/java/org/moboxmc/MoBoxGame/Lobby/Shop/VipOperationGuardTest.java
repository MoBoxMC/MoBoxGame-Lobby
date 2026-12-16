package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class VipOperationGuardTest {
    @Test
    public void preventsConcurrentPurchaseAndSwitchForSamePlayer() {
        VipOperationGuard guard = new VipOperationGuard();
        UUID player = UUID.randomUUID();

        assertTrue(guard.tryStart(player,VipOperationGuard.PURCHASE));
        assertTrue(guard.isBusy(player));
        assertEquals(VipOperationGuard.PURCHASE,guard.getOperation(player));
        assertFalse(guard.tryStart(player,VipOperationGuard.SWITCH));

        guard.finish(player,VipOperationGuard.PURCHASE);
        assertFalse(guard.isBusy(player));
        assertTrue(guard.tryStart(player,VipOperationGuard.SWITCH));
        guard.finish(player,VipOperationGuard.SWITCH);
    }

    @Test
    public void differentPlayersDoNotBlockEachOther() {
        VipOperationGuard guard = new VipOperationGuard();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        assertTrue(guard.tryStart(first,VipOperationGuard.PURCHASE));
        assertTrue(guard.tryStart(second,VipOperationGuard.SWITCH));
        assertTrue(guard.isBusy(first));
        assertTrue(guard.isBusy(second));
        guard.clear();
        assertFalse(guard.isBusy(first));
        assertFalse(guard.isBusy(second));
    }
}