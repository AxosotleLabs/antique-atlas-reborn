package net.axolabs.antique_atlas_reborn.datagen;

import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.axolabs.antique_atlas_reborn.register.BlockRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Set;

public class BlockLootTableProvider extends BlockLootSubProvider {

    protected BlockLootTableProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        // дропает только HEAD, иначе двухблочный стол выпадал бы дважды
        add(BlockRegistries.MAP_TABLE.get(), block -> createSinglePropConditionTable(block, BlockStateProperties.BED_PART, BedPart.HEAD));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return BlockRegistries.BLOCKS.stream().<Block>map(RegistryEntry::get)::iterator;
    }
}
