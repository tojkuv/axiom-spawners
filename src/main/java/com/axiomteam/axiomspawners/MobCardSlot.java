package com.axiomteam.axiomspawners;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

public class MobCardSlot extends Slot {
    public MobCardSlot(Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        // Allow mob cards in any of the 4 mob card slots (0-3)
        return stack.getItem() instanceof MobCardItem && getIndex() >= 0 && getIndex() <= 3;
    }

    @Override
    public int getMaxItemCount() {
        return 1;
    }
}