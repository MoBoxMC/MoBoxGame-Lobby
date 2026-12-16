package org.moboxmc.MoBoxGame.Lobby.Queue;

import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class QueueStateStoreTest {
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Test
    public void pendingDoesNotCreateConfirmedEntry() {
        QueueStateStore store = new QueueStateStore();

        store.beginPending(PLAYER,"hunter");

        assertNull(store.getEntry(PLAYER));
        assertNotNull(store.getPending(PLAYER));
        assertEquals("hunter",store.getPending(PLAYER).getGameId());
        assertTrue(store.hasPending(PLAYER));
        assertFalse(store.hasEntry(PLAYER));
        assertEquals(0,store.entryCount());
        assertEquals(1,store.pendingCount());
    }

    @Test
    public void queuedConfirmationPromotesPendingToEntry() {
        QueueStateStore store = new QueueStateStore();
        store.beginPending(PLAYER,"hunter");

        QueueEntry entry = store.confirmQueued(PLAYER,"hunter",3,9000L);

        assertNotNull(entry);
        assertEquals(entry,store.getEntry(PLAYER));
        assertEquals("hunter",entry.getGameId());
        assertEquals("QUEUED",entry.getStatus());
        assertEquals(3,entry.getPosition());
        assertEquals(9000L,entry.getEstimatedWaitMillis());
        assertNull(store.getPending(PLAYER));
        assertEquals(1,store.entryCount());
        assertEquals(0,store.pendingCount());
    }

    @Test
    public void notQueuedResultClearsPendingAndStaleEntry() {
        QueueStateStore store = new QueueStateStore();
        store.beginPending(PLAYER,"deathswap");
        store.confirmQueued(PLAYER,"hunter",2,6000L);
        store.beginPending(PLAYER,"deathswap");

        store.clear(PLAYER);

        assertNull(store.getEntry(PLAYER));
        assertNull(store.getPending(PLAYER));
        assertFalse(store.hasAny(PLAYER));
    }

    @Test
    public void queuedConfirmationUsesProxyGameWhenLocalStateIsStale() {
        QueueStateStore store = new QueueStateStore();
        store.confirmQueued(PLAYER,"hunter",2,6000L);
        store.beginPending(PLAYER,"deathswap");

        QueueEntry entry = store.confirmQueued(PLAYER,"deathswap",4,12000L);

        assertNotNull(entry);
        assertEquals("deathswap",entry.getGameId());
        assertEquals(4,entry.getPosition());
        assertEquals(12000L,entry.getEstimatedWaitMillis());
        assertNull(store.getPending(PLAYER));
    }

    @Test
    public void updatesConfirmedEntryStatusFromProxy() {
        QueueStateStore store = new QueueStateStore();
        store.confirmQueued(PLAYER,"test-game",5,15000L);

        QueueEntry entry = store.updateEntryStatus(PLAYER,"test-game","RESERVED",1,3000L);

        assertNotNull(entry);
        assertEquals("RESERVED",entry.getStatus());
        assertEquals(1,entry.getPosition());
        assertEquals(3000L,entry.getEstimatedWaitMillis());
    }
}
