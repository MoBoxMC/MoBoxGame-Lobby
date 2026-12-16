package org.moboxmc.MoBoxGame.Lobby.Config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 大厅 VIP 页面中的单个可购买档位与对应切换按钮。
 */
public final class VipTierDefinition {
    private final int level;
    private final String id;
    private final long pricePoints;
    private final LobbyMenuItem item;
    private final LobbyMenuItem switchItem;
    private final List<String> benefits;
    private final String inheritText;

    public VipTierDefinition(int level, String id, long pricePoints, LobbyMenuItem item,
                             LobbyMenuItem switchItem, List<String> benefits, String inheritText) {
        this.level = level;
        this.id = id;
        this.pricePoints = pricePoints;
        this.item = item;
        this.switchItem = switchItem;
        this.benefits = benefits == null
                ? Collections.<String>emptyList()
                : Collections.unmodifiableList(new ArrayList<String>(benefits));
        this.inheritText = inheritText == null ? "" : inheritText;
    }

    public int getLevel() {
        return level;
    }

    public String getId() {
        return id;
    }

    public long getPricePoints() {
        return pricePoints;
    }

    public LobbyMenuItem getItem() {
        return item;
    }

    public LobbyMenuItem getSwitchItem() {
        return switchItem;
    }

    public List<String> getBenefits() {
        return benefits;
    }

    public String getInheritText() {
        return inheritText;
    }
}