package org.moboxmc.MoBoxGame.Lobby.Message;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertTrue;

public class LobbyMessageServiceTest {
    @Test
    public void loadsLobbyOwnMessagesInsteadOfSharedLibMessages() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-message-test");
        YamlConfigService configService = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyMessageService messages = new LobbyMessageService(configService);

        assertTrue(messages.contains("menu.unavailable"));
        assertTrue(messages.contains("menu.page-previous"));
        assertTrue(messages.contains("admin.menu-open-failed"));
        assertTrue(messages.contains("queue.pending"));
        assertTrue(messages.contains("queue.already-other"));
        assertTrue(messages.contains("vip.shop.points-unavailable"));
        assertTrue(messages.contains("vip.shop.vip-unavailable"));
        assertTrue(messages.contains("vip.shop.remaining-empty"));
        assertTrue(messages.contains("vip.shop.remaining-unavailable"));
        assertTrue(messages.contains("vip.shop.purchase-price"));
        assertTrue(messages.contains("vip.shop.switch-ready"));
        assertTrue(messages.contains("vip.shop.switch-success"));
        assertTrue(messages.prefix().contains("MoBoxGame"));
        messages.refresh();
        assertTrue(messages.contains("admin.status"));
    }
}
