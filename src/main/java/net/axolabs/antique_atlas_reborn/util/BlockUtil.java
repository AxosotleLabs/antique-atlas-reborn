package net.axolabs.antique_atlas_reborn.util;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockUtil {

    private BlockUtil() {
    }

    /** Как ванильный blocksMotion (с 26.3 его нет): твёрдый блок, кроме паутины и ростка бамбука. */
    @SuppressWarnings("deprecation")
    public static boolean blocksMotion(BlockState state) {
        return state.isSolid() && !state.is(Blocks.COBWEB) && !state.is(Blocks.BAMBOO_SAPLING);
    }
}
