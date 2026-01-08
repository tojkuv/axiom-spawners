package com.axiomteam.axiomspawners;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.resource.featuretoggle.FeatureSet;
import net.minecraft.inventory.SimpleInventory;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.LootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.loot.function.LootFunctionTypes;
import net.minecraft.loot.condition.LootConditionType;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.loot.function.LootFunctionTypes;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class AxiomSpawners implements ModInitializer {
    public static final Logger LOGGER = LogManager.getLogger("Axiom Spawners");

    public static final Identifier TOGGLE_SPAWNER_PACKET = Identifier.of("axiomspawners", "toggle_spawner");

    public static final LootFunctionType<SetMobCardLootFunction> SET_MOB_CARD_LOOT_FUNCTION =
        Registry.register(Registries.LOOT_FUNCTION_TYPE, Identifier.of("axiomspawners", "set_mob_card"),
            new LootFunctionType<SetMobCardLootFunction>(SetMobCardLootFunction.CODEC));

    public static final LootConditionType NOT_SPAWNER_SPAWNED_CONDITION =
        Registry.register(Registries.LOOT_CONDITION_TYPE, Identifier.of("axiomspawners", "not_spawner_spawned"),
            new LootConditionType(NotSpawnerSpawnedLootCondition.CODEC));

    public record ToggleSpawnerPayload(BlockPos pos, boolean state) implements CustomPayload {
        public static final CustomPayload.Id<ToggleSpawnerPayload> ID = new CustomPayload.Id<>(TOGGLE_SPAWNER_PACKET);
        public static final PacketCodec<PacketByteBuf, ToggleSpawnerPayload> CODEC = PacketCodec.of(
            (value, buf) -> {
                buf.writeBlockPos(value.pos);
                buf.writeBoolean(value.state);
            },
            buf -> new ToggleSpawnerPayload(buf.readBlockPos(), buf.readBoolean())
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public static final AxiomSpawnerBlock AXIOM_SPAWNER_BLOCK = new AxiomSpawnerBlock(FabricBlockSettings.copyOf(net.minecraft.block.Blocks.SPAWNER));

    public static final ScreenHandlerType<AxiomSpawnerScreenHandler> AXIOM_SPAWNER_SCREEN_HANDLER = new ScreenHandlerType<AxiomSpawnerScreenHandler>((syncId, playerInventory) -> {
        // Client-side factory - create with SimpleInventory for spawner slots
        // The server sync will populate it with correct data
        return new AxiomSpawnerScreenHandler(syncId, playerInventory, new SimpleInventory(6), null);
    }, FeatureSet.empty());







    public static final Item MOB_CARD = new MobCardItem(new Item.Settings().maxCount(64));
    public static final Item SPEED_UPGRADE_TIER_1 = new SpeedUpgradeItem(new Item.Settings().maxCount(64), 1);
    public static final Item SPEED_UPGRADE_TIER_2 = new SpeedUpgradeItem(new Item.Settings().maxCount(64), 2);
    public static final Item SLOT_UPGRADE_TIER_1 = new SlotUpgradeItem(new Item.Settings().maxCount(64), 1);
    public static final Item SLOT_UPGRADE_TIER_2 = new SlotUpgradeItem(new Item.Settings().maxCount(64), 2);



    @Override
    public void onInitialize() {
        LOGGER.info("Initializing Axiom Spawners mod");

        Registry.register(Registries.BLOCK, Identifier.of("axiomspawners", "axiom_spawner"), AXIOM_SPAWNER_BLOCK);
        LOGGER.info("Registered axiom_spawner block");

        Registry.register(Registries.ITEM, Identifier.of("axiomspawners", "axiom_spawner"), new BlockItem(AXIOM_SPAWNER_BLOCK, new Item.Settings()));
        LOGGER.info("Registered axiom_spawner item");

        AxiomSpawnerBlockEntity.TYPE = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of("axiomspawners", "axiom_spawner_entity"),
            FabricBlockEntityTypeBuilder.create(AxiomSpawnerBlockEntity::new, AXIOM_SPAWNER_BLOCK).build());
        LOGGER.info("Registered axiom_spawner_entity block entity type");

        Registry.register(Registries.ITEM, Identifier.of("axiomspawners", "mob_card"), MOB_CARD);
        LOGGER.info("Registered mob_card item");

        Registry.register(Registries.ITEM, Identifier.of("axiomspawners", "speed_upgrade_tier_1"), SPEED_UPGRADE_TIER_1);
        LOGGER.info("Registered speed_upgrade_tier_1 item");

        Registry.register(Registries.ITEM, Identifier.of("axiomspawners", "speed_upgrade_tier_2"), SPEED_UPGRADE_TIER_2);
        LOGGER.info("Registered speed_upgrade_tier_2 item");

        Registry.register(Registries.ITEM, Identifier.of("axiomspawners", "slot_upgrade_tier_1"), SLOT_UPGRADE_TIER_1);
        LOGGER.info("Registered slot_upgrade_tier_1 item");

        Registry.register(Registries.ITEM, Identifier.of("axiomspawners", "slot_upgrade_tier_2"), SLOT_UPGRADE_TIER_2);
        LOGGER.info("Registered slot_upgrade_tier_2 item");

        ItemGroup AXIOM_GROUP = FabricItemGroup.builder()
            .icon(() -> new ItemStack(AXIOM_SPAWNER_BLOCK))
            .displayName(Text.literal("Axiom Spawners"))
            .entries((context, entries) -> {
                entries.add(AXIOM_SPAWNER_BLOCK);
                entries.add(MOB_CARD);
                entries.add(SPEED_UPGRADE_TIER_1);
                entries.add(SPEED_UPGRADE_TIER_2);
                entries.add(SLOT_UPGRADE_TIER_1);
                entries.add(SLOT_UPGRADE_TIER_2);
            })
            .build();

        Registry.register(Registries.ITEM_GROUP, Identifier.of("axiomspawners", "general"), AXIOM_GROUP);
        LOGGER.info("Registered item group");

        Registry.register(Registries.SCREEN_HANDLER, Identifier.of("axiomspawners", "axiom_spawner_screen"), AXIOM_SPAWNER_SCREEN_HANDLER);
        LOGGER.info("Registered axiom_spawner_screen screen handler");

        PayloadTypeRegistry.playC2S().register(ToggleSpawnerPayload.ID, ToggleSpawnerPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ToggleSpawnerPayload.ID, (payload, context) -> {
            BlockPos pos = payload.pos();
            boolean newState = payload.state();
            context.server().execute(() -> {
                if (context.player().getWorld().getBlockEntity(pos) instanceof AxiomSpawnerBlockEntity spawner) {
                    spawner.setManualOn(newState);
                }
            });
        });
        LOGGER.info("Registered toggle spawner packet receiver");

        // Modify entity loot tables to drop mob cards
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            // Only modify entity loot tables
            if (!key.getValue().getNamespace().equals("minecraft") ||
                !key.getValue().getPath().startsWith("entities/")) {
                return;
            }

            String entityPath = key.getValue().getPath();
            String entityName = entityPath.substring("entities/".length());

            // Skip boss entities
            if (isBossEntity(entityName)) {
                return;
            }

            // Add mob card drop with 100% chance (dev mode), but not for spawner-spawned entities
            LootPool pool = LootPool.builder()
                .rolls(ConstantLootNumberProvider.create(1))
                .conditionally(RandomChanceLootCondition.builder(1.0f).build())
                .conditionally(new NotSpawnerSpawnedLootCondition())
                .with(ItemEntry.builder(MOB_CARD)
                    .apply(() -> new SetMobCardLootFunction()))
                .build();

            tableBuilder.pool(pool);
        });
        LOGGER.info("Registered mob card loot table modifications");

        LOGGER.info("Axiom Spawners mod initialization complete");
    }

    private static boolean isBossEntity(String entityName) {
        return entityName.equals("wither") ||
               entityName.equals("ender_dragon") ||
               entityName.equals("warden");
    }
}