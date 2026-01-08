package com.axiomteam.axiomspawners;

import net.minecraft.item.Item;

public class SlotUpgradeItem extends Item {
    private final int tier;

    public SlotUpgradeItem(Settings settings, int tier) {
        super(settings);
        this.tier = tier;
    }

    public int getTier() {
        return tier;
    }
}