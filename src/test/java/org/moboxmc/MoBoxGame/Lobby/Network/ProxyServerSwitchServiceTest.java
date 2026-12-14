package org.moboxmc.MoBoxGame.Lobby.Network;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProxyServerSwitchServiceTest {
    @Test
    public void acceptsConfiguredLobbyStyleNames() {
        assertTrue(ProxyServerSwitchService.isValidServerName("lobby-01"));
        assertTrue(ProxyServerSwitchService.isValidServerName("lobby_02"));
    }

    @Test
    public void rejectsCommandOrPathInjection() {
        assertFalse(ProxyServerSwitchService.isValidServerName("lobby-01 game-server"));
        assertFalse(ProxyServerSwitchService.isValidServerName("../login"));
        assertFalse(ProxyServerSwitchService.isValidServerName(""));
    }
}
