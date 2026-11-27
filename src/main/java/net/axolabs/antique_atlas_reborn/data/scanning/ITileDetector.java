package net.axolabs.antique_atlas_reborn.data.scanning;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.jetbrains.annotations.Nullable;

/** Вызывается с фонового потока: только чтение уже загруженного чанка, никаких записей в мир. */
public interface ITileDetector {

    @Nullable ResourceLocation getBiomeID(Level level, ChunkAccess chunk);

    int getScanRadius();
}
