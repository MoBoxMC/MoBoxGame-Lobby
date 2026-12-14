package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipGrant;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipGrantOutcome;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class VipApiHookTest {
    @Test
    public void reflectsActiveVipStatusAndDisplayName() {
        FakeVipApi api = new FakeVipApi(2,System.currentTimeMillis() + 60000L);
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");

        LobbyVipData data = provider.getVipData(UUID.randomUUID(),"Tester");

        assertNotNull(data);
        assertTrue(data.isActive());
        assertEquals(2,data.getVipLevel());
        assertEquals("&6Gold",data.getLabel());
    }

    @Test
    public void reflectsExpiredVipAsInactive() {
        FakeVipApi api = new FakeVipApi(2,System.currentTimeMillis() - 1000L);
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");

        LobbyVipData data = provider.getVipData(UUID.randomUUID(),"Tester");

        assertNotNull(data);
        assertTrue(!data.isActive());
        assertEquals(2,data.getVipLevel());
    }

    @Test
    public void reportsUnsupportedWhenWriteMethodsAreMissing() throws Exception {
        VipApiHook provider = new VipApiHook(new FakeVipApi(2,System.currentTimeMillis() + 60000L),
                new SilentLogger(),"VIP");
        assertNull(provider.getActiveGrants(UUID.randomUUID()));
        assertFalse(provider.isShopSupported());
        VipGrantOutcome outcome = provider.grant(UUID.randomUUID(),"Tester",2,1000L,"Lobby","operator")
                .get(2,TimeUnit.SECONDS);
        assertFalse(outcome.isSuccess());
        assertEquals("UNSUPPORTED",outcome.getCode());
    }

    @Test
    public void reflectsActiveGrantsAndGrantResult() throws Exception {
        FakeShopVipApi api = new FakeShopVipApi();
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");
        UUID player = UUID.randomUUID();

        assertTrue(provider.isShopSupported());
        List<LobbyVipGrant> grants = provider.getActiveGrants(player);
        assertNotNull(grants);
        assertEquals(1,grants.size());
        assertEquals(2,grants.get(0).getLevel());
        assertEquals("purchase",grants.get(0).getSource());
        VipGrantOutcome outcome = provider.grant(player,"Tester",2,60000L,"Lobby","operator")
                .get(2,TimeUnit.SECONDS);
        assertTrue(outcome.isSuccess());
        assertEquals("SUCCESS",outcome.getCode());
        assertEquals(2,api.lastLevel);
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

    public static final class FakeShopVipApi {
        public int lastLevel;

        public FakeVipStatus getStatus(UUID uuid) {
            return new FakeVipStatus(2,System.currentTimeMillis() + 60000L);
        }

        public FakeVipLevel getLevel(int level) {
            return new FakeVipLevel("&6Gold");
        }

        public List<FakeVipGrant> getActiveGrants(UUID uuid) {
            List<FakeVipGrant> list = new ArrayList<FakeVipGrant>();
            list.add(new FakeVipGrant(2,System.currentTimeMillis() + 60000L,"purchase"));
            return list;
        }

        public CompletableFuture<FakeVipOperation> grant(UUID uuid, String name, int level,
                                                          long durationMillis, String source, String operator) {
            lastLevel = level;
            return CompletableFuture.completedFuture(new FakeVipOperation(true,"SUCCESS"));
        }
    }

    public static final class FakeVipGrant {
        private final int level;
        private final long expiresAt;
        private final String source;

        public FakeVipGrant(int level, long expiresAt, String source) {
            this.level = level;
            this.expiresAt = expiresAt;
            this.source = source;
        }

        public int getLevel() { return level; }
        public long getExpiresAt() { return expiresAt; }
        public String getSource() { return source; }
    }

    public static final class FakeVipOperation {
        private final boolean success;
        private final String code;

        public FakeVipOperation(boolean success, String code) {
            this.success = success;
            this.code = code;
        }

        public boolean isSuccess() { return success; }
        public String getCode() { return code; }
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
