package net.axolabs.antique_atlas_reborn.register;

import net.axolabs.antique_atlas_reborn.block.MapTableBlockEntity;
import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.axolabs.antique_atlas_reborn.platform.RegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class BlockEntityRegistries {

    public static final RegistryEntry<BlockEntityType<MapTableBlockEntity>> MAP_TABLE = Platform.register(Registries.BLOCK_ENTITY_TYPE, "map_table",
            () -> Platform.createBlockEntityType(MapTableBlockEntity::new, BlockRegistries.MAP_TABLE.get()));

    public static void register() {
    }

}
