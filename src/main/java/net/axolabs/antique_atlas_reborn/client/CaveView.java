package net.axolabs.antique_atlas_reborn.client;

import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Какой слой показывать игроку: поверхность его измерения или слой пещер, если он под землёй.
 * Считается раз в игровой тик (миникарта и атлас в руке спрашивают каждый кадр).
 */
public final class CaveView {
    private static final BlockPos.MutableBlockPos POS = new BlockPos.MutableBlockPos();

    private static ClientLevel cachedLevel;
    private static long cachedTick = Long.MIN_VALUE;
    private static ResourceKey<Level> cachedLayer;


    private CaveView() {
    }

    public static ResourceKey<Level> layerFor(ClientLevel level, Player player) {
        var tick = level.getGameTime();
        if (level == cachedLevel && tick == cachedTick && cachedLayer != null) return cachedLayer;
        cachedLevel = level;
        cachedTick = tick;
        cachedLayer = compute(level, player);
        return cachedLayer;
    }

    /** Без кэша — для открытия атласа. */
    public static ResourceKey<Level> compute(Level level, Player player) {
        var dim = level.dimension();
        if (!CaveLayers.isMapped(level) || !CaveLayers.isUnderground(level, player, POS)) return dim;
        return CaveLayers.of(dim);
    }

    public static void clear() {
        cachedLevel = null;
        cachedLayer = null;
        cachedTick = Long.MIN_VALUE;
    }
}
