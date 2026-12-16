package org.moboxmc.MoBoxGame.Lobby.Util;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lobby.Message.LobbyMessageService;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;

public class VipDurationFormatterTest {
    @Test
    public void formatsRemainingDurationAndCooldownWithSingleFormatter() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-vip-duration-test");
        YamlConfigService configService = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyMessageService messages = new LobbyMessageService(configService);

        long threeDaysFourHours = (3L * 24L + 4L) * 60L * 60L * 1000L;
        assertEquals("3天 4小时",VipDurationFormatter.formatRemaining(messages,threeDaysFourHours));
        assertEquals("12分钟",VipDurationFormatter.formatRemaining(messages,12L * 60L * 1000L));
        assertEquals("2小时 30分钟",VipDurationFormatter.formatRemaining(messages,
                2L * 60L * 60L * 1000L + 30L * 60L * 1000L));
        assertEquals("不足1分钟",VipDurationFormatter.formatRemaining(messages,30000L));
        assertEquals("已耗尽",VipDurationFormatter.formatRemaining(messages,0L));
        assertEquals("可切换",VipDurationFormatter.formatCooldown(messages,0L));
        assertEquals("5分钟",VipDurationFormatter.formatCooldown(messages,5L * 60L * 1000L));
    }
}