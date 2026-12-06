package org.moboxmc.MoBoxGame.Lobby.Compat;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;
import org.moboxmc.MoBoxGame.Lib.Platform.LibScheduler;
import org.moboxmc.MoBoxGame.Lib.Platform.LibTask;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyLevelData;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class LevelApiProviderTest {
    @Test
    public void reflectsLevelAccountWithoutCompileDependency() {
        FakeLevelApi api = new FakeLevelApi();
        LevelApiProvider provider = new LevelApiProvider(api,new InlineScheduler(),new SilentLogger(),30000L);
        UUID uuid = UUID.randomUUID();

        LobbyLevelData data = provider.getLevelData(uuid,"Tester");

        assertNotNull(data);
        assertEquals(250L,data.getPoints());
        assertEquals(3,data.getLevel());
    }

    public static final class FakeLevelApi {
        public FakeAccount getAccount(UUID uuid) {
            return new FakeAccount(250L,3);
        }
    }

    public static final class FakeAccount {
        private final long points;
        private final int level;

        public FakeAccount(long points, int level) {
            this.points = points;
            this.level = level;
        }

        public long getPoints() {
            return points;
        }

        public int getLevel() {
            return level;
        }
    }

    private static final class InlineScheduler implements LibScheduler {
        @Override
        public void runSync(Runnable task) {
            task.run();
        }

        @Override
        public void runAsync(Runnable task) {
            task.run();
        }

        @Override
        public LibTask runSyncLater(Runnable task, long delayMillis) {
            return new FakeTask();
        }

        @Override
        public LibTask runSyncTimer(Runnable task, long delayMillis, long periodMillis) {
            return new FakeTask();
        }

        @Override
        public void cancelAll() {
        }
    }

    private static final class FakeTask implements LibTask {
        @Override
        public void cancel() {
        }

        @Override
        public boolean isCancelled() {
            return false;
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
