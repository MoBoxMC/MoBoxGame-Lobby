package org.moboxmc.MoBoxGame.Lobby.Session;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LoginSmokeEffectServiceTest {
    @Test
    public void calculatesPulseCountFromDurationAndInterval() {
        assertEquals(5,LoginSmokeEffectService.pulseCount(40,10));
        assertEquals(4,LoginSmokeEffectService.pulseCount(30,10));
        assertEquals(1,LoginSmokeEffectService.pulseCount(1,10));
        assertEquals(1,LoginSmokeEffectService.pulseCount(0,10));
    }

    @Test
    public void invalidIntervalFallsBackToSingleTick() {
        assertEquals(3,LoginSmokeEffectService.pulseCount(2,0));
    }
}
