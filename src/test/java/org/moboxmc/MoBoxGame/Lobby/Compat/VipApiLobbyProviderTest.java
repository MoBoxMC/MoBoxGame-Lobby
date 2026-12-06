package org.moboxmc.MoBoxGame.Lobby.Compat;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class VipApiLobbyProviderTest {
    @Test
    public void reflectsActiveVipStatusAndDisplayName() {
        FakeVipApi api = new FakeVipApi(2,System.currentTimeMillis() + 60000L);
        VipApiLobbyProvider provider = new VipApiLobbyProvider(api,new SilentLogger(),"VIP");

        LobbyVipData data = provider.getVipData(UUID.randomUUID(),"Tester");

        assertNotNull(data);
        assertTrue(data.isActive());
        assertEquals(2,data.getVipLevel());
        assertEquals("&6Gold",data.getLabel());
    }

    @Test
    public void reflectsExpiredVipAsInactive() {
        FakeVipApi api = new FakeVipApi(2,System.currentTimeMillis() - 1000L);
        VipApiLobbyProvider provider = new VipApiLobbyProvider(api,new SilentLogger(),"VIP");

        LobbyVipData data = provider.getVipData(UUID.randomUUID(),"Tester");

        assertNotNull(data);
        assertTrue(!data.isActive());
        assertEquals(2,data.getVipLevel());
    }

    public static final class FakeVipApi {
        private final int level;
        private final long expiresAt;

        public FakeVipApi(int level, long expiresAt) {
            this.level = level;
            this.expiresAt = expiresAt;
        }

        public FakeVipStatus getStatus(UUID uuid) {
            return new FakeVipStatus(level,expiresAt);
        }

        public FakeVipLevel getLevel(int level) {
            return new FakeVipLevel("&6Gold");
        }
    }

    public static final class FakeVipStatus {
        private final int level;
        private final long expiresAt;

        public FakeVipStatus(int level, long expiresAt) {
            this.level = level;
            this.expiresAt = expiresAt;
        }

        public int getLevel() {
            return level;
        }

        public long getExpiresAt() {
            return expiresAt;
        }
    }

    public static final class FakeVipLevel {
        private final String displayName;

        public FakeVipLevel(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private static final class SilentLogger implements LibLogger {
        @Override
        public void info(String message) {
        }

        @Override
        public void warn(String message) {
        }

        @Override
        public void error(String message) {
        }

        @Override
        public void error(String message, Throwable throwable) {
        }

        @Override
        public void debug(String message) {
        }

        @Override
        public boolean isDebug() {
            return false;
        }

        @Override
        public void setDebug(boolean debug) {
        }
    }
}
