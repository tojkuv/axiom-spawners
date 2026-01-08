package com.axiomteam.axiomspawners;

import net.minecraft.item.Item;

public class SpeedUpgradeItem extends Item {
    private final int tier;

    public SpeedUpgradeItem(Settings settings, int tier) {
        super(settings);
        this.tier = tier;
    }

    public int getTier() {
        return tier;
    }
}