package com.axiomteam.axiomspawners;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.ItemEntity;

public class AxiomSpawnerScreenHandler extends ScreenHandler {
    private final Inventory inventory;
    private final AxiomSpawnerBlockEntity blockEntity;
    public BlockPos blockPos = BlockPos.ORIGIN;
    public int manualOnState = 0;
    public int maxSlotsState = 1;
    private int blockX, blockY, blockZ;

    public AxiomSpawnerScreenHandler(int syncId, PlayerInventory playerInventory, Inventory inventory, AxiomSpawnerBlockEntity blockEntity) {
        super(AxiomSpawners.AXIOM_SPAWNER_SCREEN_HANDLER, syncId);
        this.inventory = blockEntity != null ? blockEntity : inventory;
        this.blockEntity = blockEntity;
        this.blockPos = blockEntity != null ? blockEntity.getPos() : BlockPos.ORIGIN;

        // Initialize blockPos and coords
        if (blockEntity != null) {
            blockPos = blockEntity.getPos();
            blockX = blockPos.getX();
            blockY = blockPos.getY();
            blockZ = blockPos.getZ();
            // Initialize maxSlotsState
            ItemStack slotUpgrade = blockEntity.getStack(5);
            if (slotUpgrade.getItem() instanceof SlotUpgradeItem) {
                int tier = ((SlotUpgradeItem) slotUpgrade.getItem()).getTier();
                if (tier == 1) maxSlotsState = 2;
                else if (tier == 2) maxSlotsState = 4;
            }
        }

        // Initialize manualOnState
        manualOnState = (blockEntity != null && blockEntity.isManualOn()) ? 1 : 0;

        // Add property for manualOn state (index 0)
        this.addProperty(new net.minecraft.screen.Property() {
            @Override
            public int get() {
                return (blockEntity != null && blockEntity.isManualOn()) ? 1 : 0;
            }

            @Override
            public void set(int value) {
                if (blockEntity != null) {
                    blockEntity.setManualOn(value == 1);
                }
                manualOnState = value;
            }
        });

        // Add property for max slots (index 4)
        this.addProperty(new net.minecraft.screen.Property() {
            @Override
            public int get() {
                if (blockEntity == null) return 1;
                ItemStack slotUpgrade = blockEntity.getStack(5);
                if (slotUpgrade.getItem() instanceof SlotUpgradeItem) {
                    int tier = ((SlotUpgradeItem) slotUpgrade.getItem()).getTier();
                    if (tier == 1) return 2;
                    if (tier == 2) return 4;
                }
                return 1;
            }

            @Override
            public void set(int value) {
                maxSlotsState = value;
            }
        });

        // Add properties for blockPos (indices 1, 2, 3)
        this.addProperty(new net.minecraft.screen.Property() {
            @Override
            public int get() {
                return blockX;
            }

            @Override
            public void set(int value) {
                blockX = value;
                updateBlockPos();
            }
        });
        this.addProperty(new net.minecraft.screen.Property() {
            @Override
            public int get() {
                return blockY;
            }

            @Override
            public void set(int value) {
                blockY = value;
                updateBlockPos();
            }
        });
        this.addProperty(new net.minecraft.screen.Property() {
            @Override
            public int get() {
                return blockZ;
            }

            @Override
            public void set(int value) {
                blockZ = value;
                updateBlockPos();
            }
        });

        // Player inventory first (standard indices 0-35)
        // Hotbar (1 row of 9) - indices 0-8 - positioned at bottom of texture
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 142));
        }
        // Player inventory (3 rows of 9) - indices 9-35 - positioned above hotbar
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18));
            }
        }

        // Add block slots
        if (inventory != null) {
            // Mob card slots (positions depend on max slots, but we create all 4)
            this.addSlot(new MobCardSlot(inventory, 0, 70, 30)); // Slot 0
            this.addSlot(new MobCardSlot(inventory, 1, 88, 30)); // Slot 1
            this.addSlot(new MobCardSlot(inventory, 2, 70, 48)); // Slot 2
            this.addSlot(new MobCardSlot(inventory, 3, 88, 48)); // Slot 3

            this.addSlot(new SpeedUpgradeSlot(inventory, 4, 8, 30)); // Speed upgrade slot left
            this.addSlot(new SlotUpgradeSlot(inventory, 5, 8, 48)); // Slot upgrade slot left below
        }
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return inventory.canPlayerUse(player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        ItemStack itemStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(slotIndex);
        if (slot != null && slot.hasStack()) {
            ItemStack itemStack2 = slot.getStack();
            itemStack = itemStack2.copy();
             if (slotIndex < 36) { // Player inventory
                 // Try to move to spawner slots
                 if (itemStack2.getItem() instanceof MobCardItem) {
                     // Determine available mob card slots based on upgrade
                     int maxMobSlots = 1;
                     if (blockEntity != null) {
                         ItemStack slotUpgrade = blockEntity.getStack(5);
                         if (slotUpgrade.getItem() instanceof SlotUpgradeItem) {
                             int tier = ((SlotUpgradeItem) slotUpgrade.getItem()).getTier();
                             if (tier == 1) maxMobSlots = 2;
                             else if (tier == 2) maxMobSlots = 4;
                         }
                     }
                     // Try to insert into available mob card slots (36 to 35+maxMobSlots)
                     if (!this.insertItem(itemStack2, 36, 36 + maxMobSlots, false)) {
                         return ItemStack.EMPTY;
                     }
                 } else if (itemStack2.getItem() instanceof SpeedUpgradeItem) {
                     if (!this.insertItem(itemStack2, 40, 41, false)) {
                         return ItemStack.EMPTY;
                     }
                 } else if (itemStack2.getItem() instanceof SlotUpgradeItem) {
                     if (!this.insertItem(itemStack2, 41, 42, false)) {
                         return ItemStack.EMPTY;
                     }
                 } else {
                     // Move to player inventory
                     if (!this.insertItem(itemStack2, 0, 36, false)) {
                         return ItemStack.EMPTY;
                     }
                 }
             } else { // Spawner slots
                 // Move to player inventory
                 if (!this.insertItem(itemStack2, 0, 36, true)) {
                     return ItemStack.EMPTY;
                 }
             }

            if (itemStack2.isEmpty()) {
                slot.setStack(ItemStack.EMPTY);
            } else {
                slot.markDirty();
            }

            if (itemStack2.getCount() == itemStack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTakeItem(player, itemStack2);
        }
        return itemStack;
    }

    private void updateBlockPos() {
        blockPos = new BlockPos(blockX, blockY, blockZ);
    }



    private void ejectExcessItemsImmediate(int newMaxSlots) {
        if (blockEntity == null) return;

        AxiomSpawners.LOGGER.debug("Starting immediate ejection for {} max slots", newMaxSlots);

        // Get the world from the block entity
        World world = blockEntity.getWorld();
        BlockPos pos = blockEntity.getPos();

        for (int i = newMaxSlots; i < 4; i++) { // Slots 0-3 are mob card slots
            ItemStack stack = blockEntity.getStack(i);
            if (!stack.isEmpty()) {
                AxiomSpawners.LOGGER.info("Immediately ejecting item from slot {}: {}", i, stack);

                // First priority: last interacting player
                boolean givenToPlayer = false;
                java.util.UUID lastPlayerUuid = blockEntity.getLastInteractingPlayer();
                if (world instanceof ServerWorld serverWorld && lastPlayerUuid != null) {
                    var lastPlayer = serverWorld.getPlayerByUuid(lastPlayerUuid);
                    if (lastPlayer != null && lastPlayer.getInventory().insertStack(stack)) {
                        givenToPlayer = true;
                        AxiomSpawners.LOGGER.info("Immediately ejected item from slot {} to last interacting player {}", i, lastPlayer.getName());
                    }
                }

                // Second priority: any nearby player
                if (!givenToPlayer && world instanceof ServerWorld serverWorld) {
                    var players = serverWorld.getPlayers(player ->
                        !player.getUuid().equals(lastPlayerUuid) && // Skip last player if already tried
                        player.getBlockPos().isWithinDistance(pos, 16));
                    for (var player : players) {
                        if (player.getInventory().insertStack(stack)) {
                            givenToPlayer = true;
                            AxiomSpawners.LOGGER.info("Immediately ejected item from slot {} to nearby player {}", i, player.getName());
                            break;
                        }
                    }
                }

                if (!givenToPlayer) {
                    // Drop on ground with some velocity
                    ItemEntity itemEntity = new ItemEntity(world,
                        pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                        stack);
                    // Add some random velocity
                    itemEntity.setVelocity(
                        (world.random.nextDouble() - 0.5) * 0.2,
                        0.2,
                        (world.random.nextDouble() - 0.5) * 0.2
                    );
                    world.spawnEntity(itemEntity);
                    AxiomSpawners.LOGGER.info("Immediately dropped ejected item from slot {} on ground at {}", i, pos);
                }

                // Clear the slot
                blockEntity.setStack(i, ItemStack.EMPTY);
            }
        }
    }

    public int getMaxSlotsProperty() {
        return maxSlotsState;
    }

    @Override
    public void onContentChanged(Inventory inventory) {
        super.onContentChanged(inventory);

        // Update maxSlots when inventory changes
        if (blockEntity != null && inventory == blockEntity) {
            int currentMaxSlots = 1;
            ItemStack slotUpgrade = blockEntity.getStack(5);
            if (slotUpgrade.getItem() instanceof SlotUpgradeItem) {
                int tier = ((SlotUpgradeItem) slotUpgrade.getItem()).getTier();
                if (tier == 1) currentMaxSlots = 2;
                else if (tier == 2) currentMaxSlots = 4;
            }

            if (currentMaxSlots != maxSlotsState) {
                maxSlotsState = currentMaxSlots;
                // Update the property to sync to client
                this.setProperty(4, maxSlotsState);
            }
        }
    }
}