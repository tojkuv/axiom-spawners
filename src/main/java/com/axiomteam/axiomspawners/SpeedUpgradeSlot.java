package com.axiomteam.axiomspawners;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public class SpeedUpgradeSlot extends Slot {
    public SpeedUpgradeSlot(Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return stack.getItem() instanceof SpeedUpgradeItem;
    }

    @Override
    public int getMaxItemCount() {
        return 1;
    }
}