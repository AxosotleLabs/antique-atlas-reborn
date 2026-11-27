package net.axolabs.antique_atlas_reborn.register;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.block.MapTableBlock;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class BlockRegistries {

    public static final List<RegistryEntry<? extends Block>> BLOCKS = new ArrayList<>();

    public static final RegistryEntry<Block> MAP_TABLE = registerWithItem("map_table",
            properties -> new MapTableBlock(properties
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .isRedstoneConductor((s, g, p) -> false)
                    .isSuffocating((s, g, p) -> false)
                    //? if >=26.3 {
                    /*.isViewBlocking((s, g, p, box) -> false)));
                    *///?} else {
                    .isViewBlocking((s, g, p) -> false)));
                    //?}

    public static void register() {
    }

    /** Свойства блока; с 1.21.2 блок должен знать свой id ещё до регистрации. */
    private static BlockBehaviour.Properties properties(String name) {
        //? if >=1.21.2 {
        /*return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, AntiqueAtlasReborn.prefix(name)));
        *///?} else {
        return BlockBehaviour.Properties.of();
        //?}
    }

    private static <T extends Block> RegistryEntry<T> registerWithItem(String name, Function<BlockBehaviour.Properties, T> block) {
        RegistryEntry<T> entry = Platform.register(Registries.BLOCK, name, () -> block.apply(properties(name)));
        //? if >=1.21.2 {
        /*Platform.register(Registries.ITEM, name, () -> new BlockItem(entry.get(), ItemRegistries.properties(name).useBlockDescriptionPrefix()));
        *///?} else {
        Platform.register(Registries.ITEM, name, () -> new BlockItem(entry.get(), ItemRegistries.properties(name)));
        //?}
        BLOCKS.add(entry);
        return entry;
    }

}
