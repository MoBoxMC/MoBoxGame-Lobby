package org.moboxmc.MoBoxGame.Lobby.Shop;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lobby.API.LobbyVipData;
import org.moboxmc.MoBoxGame.Lobby.Config.LobbyConfig;
import org.moboxmc.MoBoxGame.Lobby.Config.VipTierDefinition;
import org.moboxmc.MoBoxGame.Lobby.Message.LobbyMessageService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class VipShopTextTest {
    @Test
    public void accountPlaceholdersExposeBalanceCurrentAndAllSixTierRemainders() throws Exception {
        Fixture fixture = fixture();
        Map<Integer,Long> remaining = new LinkedHashMap<Integer,Long>();
        remaining.put(Integer.valueOf(1),Long.valueOf(3L * 24L * 60L * 60L * 1000L
                + 4L * 60L * 60L * 1000L));
        remaining.put(Integer.valueOf(2),Long.valueOf(12L * 60L * 1000L));
        remaining.put(Integer.valueOf(3),Long.valueOf(2L * 60L * 60L * 1000L));
        remaining.put(Integer.valueOf(4),Long.valueOf(0L));
        remaining.put(Integer.valueOf(5),Long.valueOf(0L));
        remaining.put(Integer.valueOf(6),Long.valueOf(0L));
        Map<Integer,String> remainingText = remainingText(remaining);
        LobbyVipData current = new LobbyVipData(true,"&6SVIP",3,
                remaining.get(Integer.valueOf(3)).longValue(),remaining,0L);
        VipShopSnapshot snapshot = new VipShopSnapshot(true,"188",true,"未接入",current,"&6SVIP",
                remaining,remainingText,"SVIP 2小时",0L,"可切换",false,false);

        Map<String,Object> placeholders = VipShopText.accountPlaceholders(
                fixture.messages,snapshot,fixture.config);

        assertEquals("188",placeholders.get("balance"));
        assertEquals("&6SVIP",placeholders.get("current"));
        assertEquals("3",placeholders.get("current_level"));
        assertEquals("3天 4小时",placeholders.get("remaining_vip"));
        assertEquals("12分钟",placeholders.get("remaining_vip_plus"));
        assertEquals("2小时",placeholders.get("remaining_svip"));
        assertEquals("已耗尽",placeholders.get("remaining_mvp"));
        assertEquals("已耗尽",placeholders.get("remaining_mvp_plus"));
        assertEquals("3天 4小时",placeholders.get("remaining_1"));
        assertEquals("已耗尽",placeholders.get("remaining_6"));
    }

    @Test
    public void purchaseLoreContainsConfiguredBenefitsAndInheritanceWithoutExpiryCopy() throws Exception {
        Fixture fixture = fixture();
        VipTierDefinition vip = findTier(fixture.config,1);
        VipTierDefinition svip = findTier(fixture.config,3);

        List<String> vipLore = VipShopText.purchaseLore(fixture.messages,fixture.config,vip,"38");
        String vipText = join(vipLore);
        assertEquals("§7等级：§f1",vipLore.get(0));
        assertEquals("§7价格：§e38 §7点券",vipLore.get(1));
        assertTrue(vipText.contains("&7解锁 VIP 专属头衔"));
        assertTrue(vipText.contains("&7继承普通玩家（default）全部权限"));
        assertFalse(vipText.contains("到期"));
        assertFalse(vipText.contains("有效期"));
        assertFalse(vipText.contains("点击购买"));

        List<String> svipLore = VipShopText.purchaseLore(fixture.messages,fixture.config,svip,"138");
        String svipText = join(svipLore);
        assertTrue(svipText.contains("&7大厅与未来生存大服公共飞行"));
        assertTrue(svipText.contains("&7继承上一级（VIP+）全部权限"));
    }

    @Test
    public void switchPlaceholdersDifferentiateActiveReadyCooldownAndNoRemaining() throws Exception {
        Fixture fixture = fixture();
        Map<Integer,Long> remaining = new LinkedHashMap<Integer,Long>();
        remaining.put(Integer.valueOf(1),Long.valueOf(10L * 60L * 1000L));
        remaining.put(Integer.valueOf(2),Long.valueOf(20L * 60L * 1000L));
        remaining.put(Integer.valueOf(3),Long.valueOf(0L));
        Map<Integer,String> remainingText = remainingText(remaining);
        LobbyVipData current = new LobbyVipData(true,"&9VIP",1,
                remaining.get(Integer.valueOf(1)).longValue(),remaining,0L);
        VipShopSnapshot readySnapshot = new VipShopSnapshot(true,"100",true,"未接入",current,"&9VIP",
                remaining,remainingText,"VIP 10分钟",0L,"可切换",false,false);

        Map<String,Object> active = VipShopText.switchPlaceholders(
                fixture.messages,readySnapshot,fixture.config,findTier(fixture.config,1));
        assertEquals("当前生效",active.get("switch_status"));
        assertEquals("&a",active.get("switch_color"));
        assertEquals("当前已生效",active.get("click_text"));
        assertEquals("10分钟",active.get("remaining"));

        Map<String,Object> ready = VipShopText.switchPlaceholders(
                fixture.messages,readySnapshot,fixture.config,findTier(fixture.config,2));
        assertEquals("可切换",ready.get("switch_status"));
        assertEquals("&e",ready.get("switch_color"));
        assertEquals("点击切换",ready.get("click_text"));
        assertEquals("&9VIP",ready.get("current"));
        assertEquals("1",ready.get("current_level"));
        assertEquals("可切换",ready.get("cooldown"));

        Map<String,Object> empty = VipShopText.switchPlaceholders(
                fixture.messages,readySnapshot,fixture.config,findTier(fixture.config,3));
        assertEquals("无剩余时长",empty.get("switch_status"));
        assertEquals("&c",empty.get("switch_color"));
        assertEquals("无剩余时长",empty.get("click_text"));
        assertEquals("已耗尽",empty.get("remaining"));

        VipShopSnapshot cooldownSnapshot = new VipShopSnapshot(true,"100",true,"未接入",current,"&9VIP",
                remaining,remainingText,"VIP 10分钟",300000L,"5分钟",false,false);
        Map<String,Object> cooldown = VipShopText.switchPlaceholders(
                fixture.messages,cooldownSnapshot,fixture.config,findTier(fixture.config,2));
        assertEquals("冷却中",cooldown.get("switch_status"));
        assertEquals("&6",cooldown.get("switch_color"));
        assertEquals("冷却中，稍后再试",cooldown.get("click_text"));
        assertEquals("5分钟",cooldown.get("cooldown"));
        assertEquals("5分钟",cooldown.get("switch_cd"));
    }

    @Test
    public void unavailableSnapshotUsesFriendlyFallbackInAccountAndSwitchPlaceholders() throws Exception {
        Fixture fixture = fixture();
        String unavailable = "§c当前 VIP 插件版本不支持 API 3 剩余时长/切换功能";
        Map<Integer,Long> remaining = new LinkedHashMap<Integer,Long>();
        Map<Integer,String> remainingText = new LinkedHashMap<Integer,String>();
        for (int level = 1; level <= 6; level++) {
            remaining.put(Integer.valueOf(level),Long.valueOf(0L));
            remainingText.put(Integer.valueOf(level),unavailable);
        }
        VipShopSnapshot snapshot = new VipShopSnapshot(true,"88",false,unavailable,LobbyVipData.empty(),
                unavailable,remaining,remainingText,unavailable,0L,unavailable,false,false);

        Map<String,Object> account = VipShopText.accountPlaceholders(
                fixture.messages,snapshot,fixture.config);
        assertEquals(unavailable,account.get("current"));
        assertEquals(unavailable,account.get("remaining_vip"));
        assertEquals(unavailable,account.get("remaining_mvp_plus"));

        Map<String,Object> switchData = VipShopText.switchPlaceholders(
                fixture.messages,snapshot,fixture.config,findTier(fixture.config,2));
        assertEquals("暂不可用",switchData.get("switch_status"));
        assertEquals("&7",switchData.get("switch_color"));
        assertEquals("当前不可切换",switchData.get("click_text"));
    }

    private Fixture fixture() throws Exception {
        Path dataDirectory = Files.createTempDirectory("moboxgame-lobby-vip-text-test");
        YamlConfigService configService = new YamlConfigService(dataDirectory,
                "moboxgame/lobby/config.yml","moboxgame/lobby/messages.yml");
        LobbyConfig config = new LobbyConfig();
        config.reload(configService.getConfig());
        return new Fixture(config,new LobbyMessageService(configService));
    }

    private Map<Integer,String> remainingText(Map<Integer,Long> remaining) {
        Map<Integer,String> result = new LinkedHashMap<Integer,String>();
        result.put(Integer.valueOf(1),"3天 4小时");
        if (remaining.containsKey(Integer.valueOf(6))) {
            result.put(Integer.valueOf(1),"3天 4小时");
            result.put(Integer.valueOf(2),"12分钟");
            result.put(Integer.valueOf(3),"2小时");
            result.put(Integer.valueOf(4),"已耗尽");
            result.put(Integer.valueOf(5),"已耗尽");
            result.put(Integer.valueOf(6),"已耗尽");
            return result;
        }
        result.put(Integer.valueOf(1),"10分钟");
        result.put(Integer.valueOf(2),"20分钟");
        result.put(Integer.valueOf(3),"已耗尽");
        return result;
    }

    private VipTierDefinition findTier(LobbyConfig config, int level) {
        for (VipTierDefinition tier : config.getVipTiers()) {
            if (tier.getLevel() == level) {
                return tier;
            }
        }
        throw new IllegalStateException("missing tier " + level);
    }

    private String join(List<String> lines) {
        StringBuilder builder = new StringBuilder();
        for (String line : lines) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(line);
        }
        return builder.toString();
    }

    private static final class Fixture {
        private final LobbyConfig config;
        private final LobbyMessageService messages;

        private Fixture(LobbyConfig config, LobbyMessageService messages) {
            this.config = config;
            this.messages = messages;
        }
    }
}