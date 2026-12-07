package org.moboxmc.MoBoxGame.Lobby.World;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LobbyWorldServiceTest {
    @Test
    public void normalizesMinecraftTime() {
        assertEquals(0,LobbyWorldService.normalizeTime(0));
        assertEquals(6000,LobbyWorldService.normalizeTime(6000));
        assertEquals(0,LobbyWorldService.normalizeTime(24000));
        assertEquals(23000,LobbyWorldService.normalizeTime(-1000));
    }
}
