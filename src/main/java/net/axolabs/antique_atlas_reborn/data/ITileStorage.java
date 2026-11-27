package net.axolabs.antique_atlas_reborn.data;

import net.axolabs.antique_atlas_reborn.util.Rect;
import net.minecraft.resources.ResourceLocation;

/** Координаты — чанки (x, y = chunkZ). */
public interface ITileStorage {

    void setTile(int x, int y, ResourceLocation tile);

    /** @return прежний тайл или null */
    ResourceLocation removeTile(int x, int y);

    ResourceLocation getTile(int x, int y);

    boolean hasTileAt(int x, int y);

    /** Границы всех когда-либо поставленных тайлов (при удалении не сужаются). */
    Rect getScope();
}
