package net.axolabs.antique_atlas_reborn.structure.client;

import net.axolabs.antique_atlas_reborn.data.WorldData;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Метка структуры на волшебном атласе: иконка волшебной карты TF в центре чанка старта.
 * В отличие от {@link StructureMarker} видна, как только разведан чанк старта, — подходить к структуре не нужно.
 */
public record MagicMarker(ResourceLocation structure, int chunkX, int chunkZ, Component name, ResourceLocation icon) {
    /** Размер иконки в png (иконки декораций волшебной карты TF — 8x8). */
    public static final int ICON_SIZE = 8;

    public boolean isVisible(WorldData worldData) {
        return worldData.hasTileAt(chunkX, chunkZ);
    }

    public int x() {
        return SectionPos.sectionToBlockCoord(chunkX, 8);
    }

    public int z() {
        return SectionPos.sectionToBlockCoord(chunkZ, 8);
    }
}
