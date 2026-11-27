package net.axolabs.antique_atlas_reborn.datagen;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.register.ItemRegistries;
import net.axolabs.antique_atlas_reborn.util.AccessoryUtil;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ItemTagProvider extends ItemTagsProvider {
    public static final TagKey<Item> CURIOS_ATLAS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("curios", AccessoryUtil.ATLAS_SLOT));


    public ItemTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                           CompletableFuture<TagLookup<Block>> blockTags, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, AntiqueAtlasReborn.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(CURIOS_ATLAS).add(ItemRegistries.ATLAS.get());
    }
}
