package org.moboxmc.MoBoxGame.Lobby.Npc;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class NpcServiceTest {
    @Test
    public void matchesColoredAndJsonCustomNames() {
        assertTrue(NpcService.matchesCustomName("§a生存服","§a生存服"));
        assertTrue(NpcService.matchesCustomName("§a生存服",
                "{\"text\":\"生存服\",\"color\":\"green\"}"));
        assertFalse(NpcService.matchesCustomName("§a生存服",
                "{\"text\":\"塔科夫\",\"color\":\"gold\"}"));
    }
}
