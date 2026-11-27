package net.axolabs.antique_atlas_reborn.datagen;

import net.axolabs.antique_atlas_reborn.register.BlockRegistries;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

public class CraftTableProvider extends RecipeProvider {

    public CraftTableProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ItemRegistries.EMPTY_ATLAS.get())
                .pattern("BC")
                .define('B', Items.WRITABLE_BOOK)
                .define('C', Items.COMPASS)
                .unlockedBy(getHasName(Items.WRITABLE_BOOK), has(Items.WRITABLE_BOOK))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, BlockRegistries.MAP_TABLE.get())
                .pattern("BM")
                .pattern("WW")
                .pattern("WW")
                .define('B', Items.WRITABLE_BOOK)
                .define('M', Items.MAP)
                .define('W', ItemTags.PLANKS)
                .unlockedBy(getHasName(Items.MAP), has(Items.MAP))
                .save(output);
    }
}
