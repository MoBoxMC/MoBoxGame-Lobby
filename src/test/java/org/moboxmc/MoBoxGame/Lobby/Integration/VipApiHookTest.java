package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipGrantOutcome;
import org.moboxmc.MoBoxGame.Lobby.Shop.VipSwitchOutcome;

import java.util.LinkedHashMap;
import java.util.Map;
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
    public void reflectsApi3StatusAndAllRemainingLevels() {
        FakeVipApi3 api = new FakeVipApi3();
        api.activeLevel = 3;
        api.remaining.put(Integer.valueOf(1),Long.valueOf(3L * 24L * 60L * 60L * 1000L
                + 4L * 60L * 60L * 1000L));
        api.remaining.put(Integer.valueOf(2),Long.valueOf(12L * 60L * 1000L));
        api.remaining.put(Integer.valueOf(3),Long.valueOf(2L * 60L * 60L * 1000L));
        api.activeRemaining = api.remaining.get(Integer.valueOf(3)).longValue();
        api.nextSwitchAt = System.currentTimeMillis() + 30L * 60L * 1000L;
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");
        UUID player = UUID.randomUUID();

        assertTrue(provider.isApi3Supported());
        assertTrue(provider.isPurchaseSupported());
        assertTrue(provider.isSwitchSupported());

        LobbyVipData data = provider.getVipData(player,"Tester");
        assertNotNull(data);
        assertTrue(data.isActive());
        assertEquals(3,data.getActiveLevel());
        assertEquals("&6SVIP",data.getLabel());
        assertEquals(2L * 60L * 60L * 1000L,data.getActiveRemainingMillis());
        assertEquals(3L * 24L * 60L * 60L * 1000L + 4L * 60L * 60L * 1000L,
                data.getRemainingMillis(1));
        assertEquals(12L * 60L * 1000L,data.getRemainingMillis(2));
        assertTrue(data.getCooldownRemainingMillis(System.currentTimeMillis()) > 0L);
        assertEquals(12L * 60L * 1000L,provider.getRemainingMillis(player,2));
    }

    @Test
    public void reflectsSwitchSuccessAndFailureCodes() throws Exception {
        FakeVipApi3 api = new FakeVipApi3();
        api.activeLevel = 1;
        api.remaining.put(Integer.valueOf(1),Long.valueOf(60L * 60L * 1000L));
        api.remaining.put(Integer.valueOf(2),Long.valueOf(30L * 60L * 1000L));
        api.activeRemaining = api.remaining.get(Integer.valueOf(1)).longValue();
        api.switchCode = FakeVipCode.SUCCESS;
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");
        UUID player = UUID.randomUUID();

        VipSwitchOutcome success = provider.switchActive(player,"Tester",2)
                .get(2,TimeUnit.SECONDS);
        assertTrue(success.isSuccess());
        assertEquals("SUCCESS",success.getCode());
        assertNotNull(success.getStatus());
        assertEquals(2,success.getStatus().getActiveLevel());
        assertEquals(2,api.lastSwitchLevel);

        api.switchCode = FakeVipCode.SWITCH_COOLDOWN;
        api.switchCooldown = 45000L;
        VipSwitchOutcome cooldown = provider.switchActive(player,"Tester",2)
                .get(2,TimeUnit.SECONDS);
        assertFalse(cooldown.isSuccess());
        assertEquals("SWITCH_COOLDOWN",cooldown.getCode());
        assertEquals(45000L,cooldown.getCooldownRemainingMillis());

        api.switchCode = FakeVipCode.TARGET_NOT_OWNED;
        VipSwitchOutcome notOwned = provider.switchActive(player,"Tester",5)
                .get(2,TimeUnit.SECONDS);
        assertFalse(notOwned.isSuccess());
        assertEquals("TARGET_NOT_OWNED",notOwned.getCode());
    }

    @Test
    public void reportsUnsupportedWhenOnlyLegacyApi2MethodsExist() throws Exception {
        FakeLegacyVipApi2 api = new FakeLegacyVipApi2();
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");
        UUID player = UUID.randomUUID();

        assertFalse(provider.isApi3Supported());
        assertFalse(provider.isPurchaseSupported());
        assertFalse(provider.isSwitchSupported());
        assertNull(provider.getVipData(player,"Tester"));
        VipSwitchOutcome outcome = provider.switchActive(player,"Tester",2)
                .get(2,TimeUnit.SECONDS);
        assertFalse(outcome.isSuccess());
        assertEquals("UNSUPPORTED",outcome.getCode());
    }

    @Test
    public void keepsGrantCompatibilityForApi3() throws Exception {
        FakeVipApi3 api = new FakeVipApi3();
        VipApiHook provider = new VipApiHook(api,new SilentLogger(),"VIP");
        UUID player = UUID.randomUUID();

        VipGrantOutcome outcome = provider.grant(player,"Tester",2,60L * 1000L,"Lobby","operator")
                .get(2,TimeUnit.SECONDS);
        assertTrue(outcome.isSuccess());
        assertEquals("SUCCESS",outcome.getCode());
        assertEquals(2,api.lastGrantLevel);
    }

    public enum FakeVipCode {
        SUCCESS,
        SWITCH_COOLDOWN,
        TARGET_NOT_OWNED,
        ALREADY_ACTIVE,
        DATABASE_ERROR
    }

    public static final class FakeVipApi3 {
        public int activeLevel;
        public final Map<Integer,Long> remaining = new LinkedHashMap<Integer,Long>();
        public long activeRemaining;
        public long nextSwitchAt;
        public FakeVipCode switchCode = FakeVipCode.SUCCESS;
        public long switchCooldown;
        public int lastGrantLevel;
        public int lastSwitchLevel;
        private final UUID uuid = UUID.randomUUID();

        public FakeVipStatus getStatus(UUID playerUuid) {
            return new FakeVipStatus(activeLevel,new LinkedHashMap<Integer,Long>(remaining),
                    activeRemaining,nextSwitchAt,switchCooldown);
        }

        public long getRemainingMillis(UUID playerUuid, int level) {
            Long value = remaining.get(Integer.valueOf(level));
            return value == null ? 0L : value.longValue();
        }

        public FakeVipLevel getLevel(int level) {
            return new FakeVipLevel(level == 3 ? "&6SVIP" : "&9VIP");
        }

        public CompletableFuture<FakeVipOperation> grant(UUID playerUuid, String name, int level,
                                                          long durationMillis, String source, String operator) {
            lastGrantLevel = level;
            return CompletableFuture.completedFuture(new FakeVipOperation(true,FakeVipCode.SUCCESS,
                    0L,getStatus(playerUuid)));
        }

        public CompletableFuture<FakeVipOperation> switchActive(UUID playerUuid, String name, int targetLevel) {
            lastSwitchLevel = targetLevel;
            if (switchCode == FakeVipCode.SUCCESS) {
                activeLevel = targetLevel;
                activeRemaining = remaining.containsKey(Integer.valueOf(targetLevel))
                        ? remaining.get(Integer.valueOf(targetLevel)).longValue() : 0L;
                nextSwitchAt = System.currentTimeMillis() + 3600000L;
                return CompletableFuture.completedFuture(new FakeVipOperation(true,FakeVipCode.SUCCESS,
                        3600000L,getStatus(playerUuid)));
            }
            return CompletableFuture.completedFuture(new FakeVipOperation(false,switchCode,
                    switchCooldown,getStatus(playerUuid)));
        }
    }

    public static final class FakeVipStatus {
        private final int activeLevel;
        private final Map<Integer,Long> remaining;
        private final long activeRemaining;
        private final long nextSwitchAt;
        private final long cooldown;

        public FakeVipStatus(int activeLevel, Map<Integer,Long> remaining,
                             long activeRemaining, long nextSwitchAt, long cooldown) {
            this.activeLevel = activeLevel;
            this.remaining = remaining;
            this.activeRemaining = activeRemaining;
            this.nextSwitchAt = nextSwitchAt;
            this.cooldown = cooldown;
        }

        public int getActiveLevel() {
            return activeLevel;
        }

        public Map<Integer,Long> getRemainingByLevel() {
            return remaining;
        }

        public long getActiveRemainingMillis() {
            return activeRemaining;
        }

        public long getRemainingMillis(int level) {
            Long value = remaining.get(Integer.valueOf(level));
            return value == null ? 0L : value.longValue();
        }

        public long getNextSwitchAt() {
            return nextSwitchAt;
        }

        public long getCooldownRemainingMillis(long now) {
            if (cooldown > 0L) {
                return cooldown;
            }
            return nextSwitchAt <= now ? 0L : nextSwitchAt - now;
        }

        @SuppressWarnings("unused")
        public int getLevel() {
            throw new AssertionError("API 3 调用不得读取旧 getLevel() 投影");
        }

        @SuppressWarnings("unused")
        public long getExpiresAt() {
            throw new AssertionError("API 3 调用不得读取旧 getExpiresAt() 投影");
        }
    }

    public static final class FakeVipOperation {
        private final boolean success;
        private final FakeVipCode code;
        private final long cooldownRemainingMillis;
        private final FakeVipStatus status;

        public FakeVipOperation(boolean success, FakeVipCode code, long cooldownRemainingMillis,
                                FakeVipStatus status) {
            this.success = success;
            this.code = code;
            this.cooldownRemainingMillis = cooldownRemainingMillis;
            this.status = status;
        }

        public boolean isSuccess() {
            return success;
        }

        public FakeVipCode getCode() {
            return code;
        }

        public long getCooldownRemainingMillis() {
            return cooldownRemainingMillis;
        }

        public FakeVipStatus getStatus() {
            return status;
        }
    }

    public static final class FakeLegacyVipApi2 {
        public FakeLegacyVipStatus getStatus(UUID uuid) {
            return new FakeLegacyVipStatus(2,System.currentTimeMillis() + 60000L);
        }

        public FakeVipLevel getLevel(int level) {
            return new FakeVipLevel("&6Gold");
        }
    }

    public static final class FakeLegacyVipStatus {
        private final int level;
        private final long expiresAt;

        public FakeLegacyVipStatus(int level, long expiresAt) {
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