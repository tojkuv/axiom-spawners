package com.axiomteam.axiomspawners;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.data.server.recipe.RecipeExporter;
import net.minecraft.data.server.recipe.ShapedRecipeJsonBuilder;
import net.minecraft.item.Items;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.RegistryWrapper;

import java.util.concurrent.CompletableFuture;

public class AxiomSpawnersRecipeProvider extends FabricRecipeProvider {
    public AxiomSpawnersRecipeProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    public void generate(RecipeExporter recipeExporter) {
        // Axiom Spawner recipe
        ShapedRecipeJsonBuilder.create(RecipeCategory.MISC, AxiomSpawners.AXIOM_SPAWNER_BLOCK)
            .pattern("D")
            .input('D', Items.DIAMOND)
            .criterion(FabricRecipeProvider.hasItem(Items.DIAMOND), FabricRecipeProvider.conditionsFromItem(Items.DIAMOND))
            .offerTo(recipeExporter);

        // Slot upgrade recipes
        ShapedRecipeJsonBuilder.create(RecipeCategory.MISC, AxiomSpawners.SLOT_UPGRADE_TIER_1)
            .pattern(" E ")
            .pattern("EIE")
            .pattern(" E ")
            .input('E', Items.EMERALD)
            .input('I', Items.IRON_INGOT)
            .criterion(FabricRecipeProvider.hasItem(Items.EMERALD), FabricRecipeProvider.conditionsFromItem(Items.EMERALD))
            .criterion(FabricRecipeProvider.hasItem(Items.IRON_INGOT), FabricRecipeProvider.conditionsFromItem(Items.IRON_INGOT))
            .offerTo(recipeExporter);

        ShapedRecipeJsonBuilder.create(RecipeCategory.MISC, AxiomSpawners.SLOT_UPGRADE_TIER_2)
            .pattern(" D ")
            .pattern("DGD")
            .pattern(" D ")
            .input('D', Items.DIAMOND)
            .input('G', Items.GOLD_INGOT)
            .criterion(FabricRecipeProvider.hasItem(Items.DIAMOND), FabricRecipeProvider.conditionsFromItem(Items.DIAMOND))
            .criterion(FabricRecipeProvider.hasItem(Items.GOLD_INGOT), FabricRecipeProvider.conditionsFromItem(Items.GOLD_INGOT))
            .offerTo(recipeExporter);

        // Speed upgrade recipes
        ShapedRecipeJsonBuilder.create(RecipeCategory.MISC, AxiomSpawners.SPEED_UPGRADE_TIER_1)
            .pattern(" R ")
            .pattern("RIR")
            .pattern(" R ")
            .input('R', Items.REDSTONE)
            .input('I', Items.IRON_INGOT)
            .criterion(FabricRecipeProvider.hasItem(Items.REDSTONE), FabricRecipeProvider.conditionsFromItem(Items.REDSTONE))
            .criterion(FabricRecipeProvider.hasItem(Items.IRON_INGOT), FabricRecipeProvider.conditionsFromItem(Items.IRON_INGOT))
            .offerTo(recipeExporter);

        ShapedRecipeJsonBuilder.create(RecipeCategory.MISC, AxiomSpawners.SPEED_UPGRADE_TIER_2)
            .pattern(" R ")
            .pattern("RGR")
            .pattern(" R ")
            .input('R', Items.REDSTONE)
            .input('G', Items.GOLD_INGOT)
            .criterion(FabricRecipeProvider.hasItem(Items.REDSTONE), FabricRecipeProvider.conditionsFromItem(Items.REDSTONE))
            .criterion(FabricRecipeProvider.hasItem(Items.GOLD_INGOT), FabricRecipeProvider.conditionsFromItem(Items.GOLD_INGOT))
            .offerTo(recipeExporter);
    }
}