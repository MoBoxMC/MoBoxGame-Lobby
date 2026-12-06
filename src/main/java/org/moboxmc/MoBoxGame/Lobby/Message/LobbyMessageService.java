package org.moboxmc.MoBoxGame.Lobby.Message;

import org.moboxmc.MoBoxGame.Lib.Config.ConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Message.YamlMessageService;

import java.util.List;
import java.util.Map;

/**
 * Lobby 本地消息服务。
 *
 * 共享 Lib 插件只提供平台能力；Lobby 的 config.yml/messages.yml 仍由本插件独立加载。
 */
public final class LobbyMessageService implements MessageService {
    private final ConfigService configService;
    private volatile YamlMessageService delegate;

    public LobbyMessageService(ConfigService configService) {
        if (configService == null) {
            throw new IllegalArgumentException("配置服务不能为空");
        }
        this.configService = configService;
        this.delegate = new YamlMessageService(configService.getMessages());
    }

    /**
     * 配置文件重新加载后刷新本地消息视图。
     */
    public void refresh() {
        this.delegate = new YamlMessageService(configService.getMessages());
    }

    @Override
    public String prefix() {
        return delegate.prefix();
    }

    @Override
    public boolean contains(String key) {
        return delegate.contains(key);
    }

    @Override
    public String raw(String key) {
        return delegate.raw(key);
    }

    @Override
    public String get(String key, Object... args) {
        return delegate.get(key,args);
    }

    @Override
    public String get(String key, Map<String,?> placeholders) {
        return delegate.get(key,placeholders);
    }

    @Override
    public String getWithPrefix(String key, Object... args) {
        return delegate.getWithPrefix(key,args);
    }

    @Override
    public List<String> getList(String key) {
        return delegate.getList(key);
    }

    @Override
    public void reload() {
        refresh();
    }
}
