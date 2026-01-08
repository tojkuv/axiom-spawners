package com.axiomteam.axiomspawners;


import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import java.util.List;

public class MobCardItem extends Item {
    public static final String ENTITY_TYPE_KEY = "entity_type";

    public MobCardItem(Settings settings) {
        super(settings);
    }

    public static ItemStack createMobCard(EntityType<?> entityType) {
        ItemStack stack = new ItemStack(AxiomSpawners.MOB_CARD);
        // Store entity type identifier in custom data component
        NbtComponent nbtComponent = NbtComponent.of(new net.minecraft.nbt.NbtCompound());
        nbtComponent.getNbt().putString(ENTITY_TYPE_KEY, Registries.ENTITY_TYPE.getId(entityType).toString());
        stack.set(DataComponentTypes.CUSTOM_DATA, nbtComponent);
        return stack;
    }

    public static EntityType<?> getEntityType(ItemStack stack) {
        NbtComponent nbtComponent = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (nbtComponent == null) return null;

        String entityTypeId = nbtComponent.getNbt().getString(ENTITY_TYPE_KEY);
        if (entityTypeId.isEmpty()) return null;

        try {
            Identifier id = Identifier.of(entityTypeId);
            return Registries.ENTITY_TYPE.get(id);
        } catch (Exception e) {
            // Invalid identifier, return null
            return null;
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);

        EntityType<?> entityType = getEntityType(stack);
        if (entityType != null) {
            tooltip.add(Text.literal(entityType.getName().getString()));
            tooltip.add(Text.literal("ID: " + Registries.ENTITY_TYPE.getId(entityType).toString()));
        } else {
            tooltip.add(Text.literal("Generic mob card"));
            tooltip.add(Text.literal("Right-click a mob to capture it"));
        }
    }
}