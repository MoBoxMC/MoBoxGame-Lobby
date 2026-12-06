package org.moboxmc.MoBoxGame.Lobby.Integration;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LevelApiLookupTest {
    @Test
    public void supportsCurrentLevelApiPackageOnly() {
        assertTrue(LevelApiLookup.isLevelApiClass(LevelApiLookup.API_CLASS));
        assertFalse(LevelApiLookup.isLevelApiClass("org.moboxmc.MoBoxGame.Level.OtherApi"));
    }
}
