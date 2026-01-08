package com.axiomteam.axiomspawners;

import com.mojang.serialization.MapCodec;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.condition.LootConditionType;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;

public class NotSpawnerSpawnedLootCondition implements LootCondition {
    public static final MapCodec<NotSpawnerSpawnedLootCondition> CODEC = MapCodec.unit(NotSpawnerSpawnedLootCondition::new);

    @Override
    public LootConditionType getType() {
        return AxiomSpawners.NOT_SPAWNER_SPAWNED_CONDITION;
    }

    @Override
    public boolean test(LootContext lootContext) {
        // Check if entity was spawned by spawner
        if (lootContext.get(LootContextParameters.THIS_ENTITY) instanceof net.minecraft.entity.Entity entity) {
            return !entity.getCommandTags().contains("axiomspawners:spawner_spawned");
        }
        return true;
    }
}