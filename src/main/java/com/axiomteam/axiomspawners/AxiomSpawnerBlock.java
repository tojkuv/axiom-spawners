package com.axiomteam.axiomspawners;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.ItemScatterer;
import net.minecraft.world.World;

public class AxiomSpawnerBlock extends BlockWithEntity {
    public AxiomSpawnerBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(AxiomSpawnerBlock::new);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new AxiomSpawnerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, AxiomSpawnerBlockEntity.TYPE, AxiomSpawnerBlockEntity::tick);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof AxiomSpawnerBlockEntity spawner) {
                // Drop all items from the inventory
                for (int i = 0; i < spawner.size(); i++) {
                    ItemStack stack = spawner.getStack(i);
                    if (!stack.isEmpty()) {
                        ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
                    }
                }
                world.updateComparators(pos, this);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof AxiomSpawnerBlockEntity spawner) {
                // Store the interacting player
                spawner.setLastInteractingPlayer(player.getUuid());

                if (player.isSneaking()) {
                    // Shift-right-click to spawn
                    AxiomSpawners.LOGGER.info("Player {} shift-right-clicked spawner, triggering spawn", player.getName());
                    AxiomSpawnerBlockEntity.tick(world, pos, state, spawner);
                    return ActionResult.SUCCESS;
                } else {
                    // Right-click opens GUI
                    AxiomSpawners.LOGGER.info("Player {} right-clicked spawner - opening GUI", player.getName());
                    player.openHandledScreen(this.createScreenHandlerFactory(state, world, pos));
                    return ActionResult.SUCCESS;
                }
            } else {
                AxiomSpawners.LOGGER.warn("No AxiomSpawnerBlockEntity found at position {}", pos);
            }
        }
        return ActionResult.PASS;
    }

    @Override
    protected NamedScreenHandlerFactory createScreenHandlerFactory(BlockState state, World world, BlockPos pos) {
        AxiomSpawners.LOGGER.info("Creating screen handler factory for Axiom Spawner at position {}", pos);
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (blockEntity instanceof AxiomSpawnerBlockEntity spawner) {
            return new NamedScreenHandlerFactory() {
                @Override
                public Text getDisplayName() {
                    return Text.literal("Axiom Spawner");
                }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
                    AxiomSpawners.LOGGER.info("Creating Axiom Spawner screen handler for player: {} with syncId: {}", player.getName(), syncId);
                    return new AxiomSpawnerScreenHandler(syncId, playerInventory, spawner, spawner);
                }
            };
        }
        return null;
    }
}