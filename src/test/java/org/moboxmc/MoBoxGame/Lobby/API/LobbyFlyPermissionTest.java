package org.moboxmc.MoBoxGame.Lobby.API;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LobbyFlyPermissionTest {
    @Test
    public void allowsCanonicalFlyPermission() {
        assertTrue(hasFly(LobbyPermissions.FLY,LobbyPermissions.FLY));
    }

    @Test
    public void allowsLegacyFlyPermissionAlias() {
        assertTrue(hasFly(LobbyPermissions.FLY,LobbyPermissions.FLY_LEGACY));
    }

    @Test
    public void rejectsPlayersWithoutFlyPermission() {
        assertFalse(hasFly(LobbyPermissions.FLY));
        assertFalse(hasFly(LobbyPermissions.FLY,"moboxgame.fly.other"));
        assertFalse(LobbyPermissions.hasFlyPermission(LobbyPermissions.FLY,null));
    }

    @Test
    public void acceptsCanonicalNodeWhileLegacyConfigIsStillPresent() {
        assertTrue(hasFly(LobbyPermissions.FLY_LEGACY,LobbyPermissions.FLY));
        assertTrue(hasFly(LobbyPermissions.FLY_LEGACY,LobbyPermissions.FLY_LEGACY));
    }

    @Test
    public void keepsCustomConfiguredFlyPermissionScoped() {
        assertTrue(hasFly("custom.flight", "custom.flight"));
        assertFalse(hasFly("custom.flight", LobbyPermissions.FLY));
        assertFalse(hasFly("custom.flight", LobbyPermissions.FLY_LEGACY));
    }

    private boolean hasFly(String configuredPermission, String... grantedPermissions) {
        final Set<String> granted = new HashSet<String>(Arrays.asList(grantedPermissions));
        return LobbyPermissions.hasFlyPermission(configuredPermission,
                new LobbyPermissions.PermissionChecker() {
                    @Override
                    public boolean has(String permission) {
                        return granted.contains(permission);
                    }
                });
    }
}
