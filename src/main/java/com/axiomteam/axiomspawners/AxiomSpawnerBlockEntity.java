package com.axiomteam.axiomspawners;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

import java.util.Optional;

import java.util.ArrayList;
import java.util.List;

public class AxiomSpawnerBlockEntity extends BlockEntity implements Inventory {
    public static BlockEntityType<AxiomSpawnerBlockEntity> TYPE;

    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(6, ItemStack.EMPTY); // 4 mob cards, 1 speed, 1 slot upgrade
    private boolean manualOn = true; // Manual on/off
    private int spawnDelay = 20 * 20; // Base delay, 20 seconds
    private int minSpawnDelay = 20 * 10; // Min delay, 10 seconds
    private int maxSpawnDelay = 20 * 40; // Max delay, 40 seconds
    private int previousMaxSlots = 1; // Track previous max slots for ejection
    private java.util.UUID lastInteractingPlayer = null; // Track last player who interacted

    public AxiomSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(TYPE, pos, state);
    }



    public static void tick(World world, BlockPos pos, BlockState state, AxiomSpawnerBlockEntity blockEntity) {
        AxiomSpawners.LOGGER.debug("AxiomSpawner tick at {}", pos);

        if (!blockEntity.manualOn) {
            AxiomSpawners.LOGGER.debug("Spawner is off (manualOn = false)");
            return;
        }

        // Check redstone
        if (world.isReceivingRedstonePower(pos)) {
            AxiomSpawners.LOGGER.debug("Spawner blocked by redstone power");
            return;
        }

        // Decrement delay
        if (blockEntity.spawnDelay > 0) {
            blockEntity.spawnDelay--;
            AxiomSpawners.LOGGER.debug("Spawn delay: {}", blockEntity.spawnDelay);
            return;
        }

        AxiomSpawners.LOGGER.debug("Attempting to spawn entity");

        // Reset delay with variation
        blockEntity.spawnDelay = blockEntity.minSpawnDelay + world.random.nextInt(blockEntity.maxSpawnDelay - blockEntity.minSpawnDelay);

        // Adjust delay based on upgrades
        ItemStack speedUpgrade = blockEntity.getStack(4);
        if (speedUpgrade.getItem() instanceof SpeedUpgradeItem) {
            int tier = ((SpeedUpgradeItem) speedUpgrade.getItem()).getTier();
            if (tier == 1) {
                blockEntity.spawnDelay = (int) (blockEntity.spawnDelay / 2.0); // 2x speed
                AxiomSpawners.LOGGER.debug("Applied speed upgrade tier 1 (2x speed), new delay: {}", blockEntity.spawnDelay);
            } else if (tier == 2) {
                blockEntity.spawnDelay = (int) (blockEntity.spawnDelay / 4.0); // 4x speed
                AxiomSpawners.LOGGER.debug("Applied speed upgrade tier 2 (4x speed), new delay: {}", blockEntity.spawnDelay);
            }
        } else {
            blockEntity.spawnDelay = (int) (blockEntity.spawnDelay / 1.0); // Base speed (no multiplier)
            AxiomSpawners.LOGGER.debug("No speed upgrade, base delay: {}", blockEntity.spawnDelay);
        }

        AxiomSpawners.LOGGER.debug("New spawn delay: {}", blockEntity.spawnDelay);

        // Check slot upgrade tier to determine available slots
        ItemStack slotUpgrade = blockEntity.getStack(5);
        int maxSlots = 1; // Base: 1 slot
        if (slotUpgrade.getItem() instanceof SlotUpgradeItem) {
            int tier = ((SlotUpgradeItem) slotUpgrade.getItem()).getTier();
            if (tier == 1) {
                maxSlots = 2; // Tier 1: 2 slots
                AxiomSpawners.LOGGER.debug("Applied slot upgrade tier 1, max slots: {}", maxSlots);
            } else if (tier == 2) {
                maxSlots = 4; // Tier 2: 4 slots
                AxiomSpawners.LOGGER.debug("Applied slot upgrade tier 2, max slots: {}", maxSlots);
            }
        } else {
            AxiomSpawners.LOGGER.debug("No slot upgrade, max slots: {}", maxSlots);
        }

        blockEntity.previousMaxSlots = maxSlots;

        // Collect available mob cards from slots 0 to maxSlots-1
        java.util.List<EntityType<?>> availableEntityTypes = new java.util.ArrayList<>();
        for (int i = 0; i < maxSlots; i++) {
            ItemStack mobCard = blockEntity.getStack(i);
            if (!mobCard.isEmpty()) {
                EntityType<?> entityType = MobCardItem.getEntityType(mobCard);
                if (entityType != null) {
                    availableEntityTypes.add(entityType);
                    AxiomSpawners.LOGGER.debug("Found mob card in slot {}: {}", i, Registries.ENTITY_TYPE.getId(entityType));
                } else {
                    AxiomSpawners.LOGGER.debug("Invalid mob card in slot {}, skipping", i);
                }
            } else {
                AxiomSpawners.LOGGER.debug("Slot {} is empty", i);
            }
        }

        if (availableEntityTypes.isEmpty()) {
            AxiomSpawners.LOGGER.debug("No valid mob cards found in available slots, skipping spawn");
            return;
        }

        AxiomSpawners.LOGGER.debug("Spawning from {} available mob cards", availableEntityTypes.size());

        // Spawn entity
        if (!(world instanceof ServerWorld serverWorld)) {
            AxiomSpawners.LOGGER.debug("Not server world, skipping spawn");
            return;
        }

        int spawnedCount = 0;
        // Spawn one entity from each available mob card
        for (EntityType<?> entityType : availableEntityTypes) {
            AxiomSpawners.LOGGER.debug("Spawning entity type: {}", entityType);

            // Check entity count in range for this type
            Box box = new Box(pos).expand(16);
            List<?> entities = world.getEntitiesByType(entityType, box, e -> true);
            AxiomSpawners.LOGGER.debug("Found {} entities of type {} in range", entities.size(), entityType);

            // Allow up to 6 entities per type
            if (entities.size() >= 6) {
                AxiomSpawners.LOGGER.debug("Entity count limit reached for {}, skipping spawn", entityType);
                continue; // Skip this entity type, but continue with others
            }

            AxiomSpawners.LOGGER.debug("Finding spawn position for {}...", entityType);
            // Find spawn position
            boolean spawned = false;
            for (int i = 0; i < 10; i++) {
                double x = pos.getX() + 0.5 + (world.random.nextDouble() - 0.5) * 8;
                double y = pos.getY() + world.random.nextDouble();
                double z = pos.getZ() + 0.5 + (world.random.nextDouble() - 0.5) * 8;
                Box entityBox = entityType.getDimensions().getBoxAt(x, y, z);
                if (world.isSpaceEmpty(entityBox)) {
                    AxiomSpawners.LOGGER.debug("Found valid spawn position at ({}, {}, {}) for {}", x, y, z, entityType);
                    // Create and spawn entity directly to bypass spawn condition checks
                    try {
                        Entity entity = entityType.create(serverWorld);
                        if (entity != null) {
                            entity.setPosition(x, y, z);
                            // Mark entity as spawned by spawner to prevent mob card drops
                            entity.addCommandTag("axiomspawners:spawner_spawned");
                            serverWorld.spawnEntity(entity);
                            AxiomSpawners.LOGGER.info("Successfully spawned {} at ({}, {}, {})", entityType, x, y, z);
                            spawned = true;
                            break;
                        } else {
                            AxiomSpawners.LOGGER.debug("Failed to create entity for {}", entityType);
                        }
                    } catch (Exception e) {
                        AxiomSpawners.LOGGER.debug("Exception during entity creation for {}: {}", entityType, e.getMessage());
                    }
                } else {
                    AxiomSpawners.LOGGER.debug("Spawn position ({}, {}, {}) is not empty for {}", x, y, z, entityType);
                }
            }

            if (!spawned) {
                AxiomSpawners.LOGGER.debug("Failed to find spawn position for {}", entityType);
            }
        }

        AxiomSpawners.LOGGER.info("Spawner cycle complete: attempted to spawn from {} mob cards", availableEntityTypes.size());
    }

    // Inventory methods
    @Override
    public int size() {
        return inventory.size();
    }

    @Override
    public boolean isEmpty() {
        return inventory.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getStack(int slot) {
        return inventory.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack stack = Inventories.splitStack(inventory, slot, amount);
        markDirty();
        return stack;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack stack = Inventories.removeStack(inventory, slot);
        markDirty();
        return stack;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        inventory.set(slot, stack);
        markDirty();
    }

    @Override
    public void clear() {
        inventory.clear();
        markDirty();
    }

    public void setManualOn(boolean manualOn) {
        this.manualOn = manualOn;
        markDirty();
    }

    public void setLastInteractingPlayer(java.util.UUID playerUuid) {
        this.lastInteractingPlayer = playerUuid;
    }

    public java.util.UUID getLastInteractingPlayer() {
        return this.lastInteractingPlayer;
    }

    private void ejectExcessItems(int newMaxSlots, World world, BlockPos pos) {
        for (int i = newMaxSlots; i < 4; i++) { // Slots 0-3 are mob card slots
            ItemStack stack = getStack(i);
            if (!stack.isEmpty()) {
                AxiomSpawners.LOGGER.debug("Ejecting item from slot {}: {}", i, stack);

                // First priority: last interacting player
                boolean givenToPlayer = false;
                if (world instanceof ServerWorld serverWorld && lastInteractingPlayer != null) {
                    var lastPlayer = serverWorld.getPlayerByUuid(lastInteractingPlayer);
                    if (lastPlayer != null && lastPlayer.getInventory().insertStack(stack)) {
                        givenToPlayer = true;
                        AxiomSpawners.LOGGER.info("Ejected item from slot {} to last interacting player {}", i, lastPlayer.getName());
                    }
                }

                // Second priority: any nearby player
                if (!givenToPlayer && world instanceof ServerWorld serverWorld) {
                    var players = serverWorld.getPlayers(player ->
                        !player.getUuid().equals(lastInteractingPlayer) && // Skip last player if already tried
                        player.getBlockPos().isWithinDistance(pos, 16));
                    for (var player : players) {
                        if (player.getInventory().insertStack(stack)) {
                            givenToPlayer = true;
                            AxiomSpawners.LOGGER.info("Ejected item from slot {} to nearby player {}", i, player.getName());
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
                    AxiomSpawners.LOGGER.info("Dropped ejected item from slot {} on ground at {}", i, pos);
                }

        // Clear the slot
        setStack(i, ItemStack.EMPTY);
    }
        }
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 3);
        }
    }

    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup) {
        return createNbt(registryLookup);
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return true; // Allow access
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        Inventories.writeNbt(nbt, inventory, registryLookup);
        nbt.putBoolean("ManualOn", manualOn);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        Inventories.readNbt(nbt, inventory, registryLookup);
        manualOn = nbt.getBoolean("ManualOn");
    }

    public boolean isManualOn() {
        return manualOn;
    }

    private void ejectExcessItemsOnUpgradeRemoval(int newMaxSlots, int oldMaxSlots) {
        World world = getWorld();
        BlockPos pos = getPos();

        for (int i = newMaxSlots; i < oldMaxSlots; i++) { // Eject from newMaxSlots to oldMaxSlots-1
            ItemStack stack = getStack(i);
            if (!stack.isEmpty()) {
                AxiomSpawners.LOGGER.debug("Ejecting item from slot {} due to upgrade removal: {}", i, stack);

                // First priority: last interacting player
                boolean givenToPlayer = false;
                java.util.UUID lastPlayerUuid = getLastInteractingPlayer();
                if (world instanceof ServerWorld serverWorld && lastPlayerUuid != null) {
                    var lastPlayer = serverWorld.getPlayerByUuid(lastPlayerUuid);
                    if (lastPlayer != null && lastPlayer.getInventory().insertStack(stack)) {
                        givenToPlayer = true;
                        AxiomSpawners.LOGGER.info("Ejected item from slot {} to last interacting player due to upgrade removal", i);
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
                            AxiomSpawners.LOGGER.info("Ejected item from slot {} to nearby player due to upgrade removal", i);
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
                    AxiomSpawners.LOGGER.info("Dropped ejected item from slot {} on ground due to upgrade removal", i);
                }

                // Clear the slot
                setStack(i, ItemStack.EMPTY);
            }
        }
    }
}