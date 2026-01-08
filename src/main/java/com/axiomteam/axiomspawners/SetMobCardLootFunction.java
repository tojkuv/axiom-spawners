package com.axiomteam.axiomspawners;

import com.mojang.serialization.MapCodec;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.context.LootContextParameters;
import net.minecraft.loot.function.ConditionalLootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import com.axiomteam.axiomspawners.AxiomSpawners;

import java.util.List;

public class SetMobCardLootFunction extends ConditionalLootFunction {
    public static final MapCodec<SetMobCardLootFunction> CODEC = MapCodec.unit(SetMobCardLootFunction::new);

    protected SetMobCardLootFunction(List<LootCondition> conditions) {
        super(conditions);
    }

    public SetMobCardLootFunction() {
        super(List.of());
    }

    @Override
    protected ItemStack process(ItemStack stack, LootContext context) {
        // Get the entity that was killed
        if (context.get(LootContextParameters.THIS_ENTITY) instanceof net.minecraft.entity.Entity entity) {
            EntityType<?> entityType = entity.getType();
            AxiomSpawners.LOGGER.debug("Creating mob card for entity type: {}", Registries.ENTITY_TYPE.getId(entityType));
            return MobCardItem.createMobCard(entityType);
        }
        return stack;
    }

    @Override
    public LootFunctionType<SetMobCardLootFunction> getType() {
        return AxiomSpawners.SET_MOB_CARD_LOOT_FUNCTION;
    }
}