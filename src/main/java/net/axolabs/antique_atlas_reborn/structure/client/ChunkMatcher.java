package net.axolabs.antique_atlas_reborn.structure.client;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiFunction;

/** В какие чанки куска структуры класть тайл. Ключи — как в textures-объекте json из Antique Atlas 4. */
public enum ChunkMatcher {
    CENTER("center", (box, junctions) -> center(box)),
    CENTER_ABOVE_GROUND("center_above_ground", (box, junctions) ->
            box.getCenter().getY() >= ChunkMatcher.SEA_LEVEL - 4 ? center(box) : LongLists.EMPTY_LIST),
    CENTER_TOP_ABOVE_GROUND("center_top_above_ground", (box, junctions) ->
            box.maxY() >= ChunkMatcher.SEA_LEVEL ? center(box) : LongLists.EMPTY_LIST),
    CENTER_HORIZONTAL("center_horizontal", (box, junctions) ->
            box.getXSpan() > box.getZSpan() ? center(box) : LongLists.EMPTY_LIST),
    CENTER_VERTICAL("center_vertical", (box, junctions) ->
            box.getZSpan() > box.getXSpan() ? center(box) : LongLists.EMPTY_LIST),
    BRIDGE_HORIZONTAL("bridge_horizontal", (box, junctions) -> bridgeHorizontal(box)),
    BRIDGE_VERTICAL("bridge_vertical", (box, junctions) -> bridgeVertical(box)),
    PATH_STRAIGHT_HORIZONTAL("path_straight_horizontal", ChunkMatcher::straightHorizontal),
    PATH_STRAIGHT_VERTICAL("path_straight_vertical", ChunkMatcher::straightVertical);

    private static final int SEA_LEVEL = 63;

    private final String id;
    private final BiFunction<BoundingBox, List<StructureSummary.Junction>, LongList> matcher;


    ChunkMatcher(String id, BiFunction<BoundingBox, List<StructureSummary.Junction>, LongList> matcher) {
        this.id = id;
        this.matcher = matcher;
    }

    public static @Nullable ChunkMatcher byId(String id) {
        for (var matcher : values()) {
            if (matcher.id.equals(id)) return matcher;
        }
        return null;
    }

    public String getId() {
        return id;
    }

    /** @return чанки (ChunkPos.asLong) */
    public LongList matches(BoundingBox box, List<StructureSummary.Junction> junctions) {
        return matcher.apply(box, junctions);
    }

    private static LongList center(BoundingBox box) {
        var center = box.getCenter();
        return LongList.of(chunk(center.getX(), center.getZ()));
    }

    private static LongList bridgeHorizontal(BoundingBox box) {
        if (box.getXSpan() <= 16) return LongLists.EMPTY_LIST;
        var out = new LongArrayList();
        int chunkZ = SectionPos.blockToSectionCoord(box.getCenter().getZ());
        for (int x = box.minX(); x < box.maxX(); x += 16) {
            var pos = ChunkPos.asLong(SectionPos.blockToSectionCoord(x), chunkZ);
            if (!out.contains(pos)) out.add(pos);
        }
        return out;
    }

    private static LongList bridgeVertical(BoundingBox box) {
        if (box.getZSpan() <= 16) return LongLists.EMPTY_LIST;
        var out = new LongArrayList();
        int chunkX = SectionPos.blockToSectionCoord(box.getCenter().getX());
        for (int z = box.minZ(); z < box.maxZ(); z += 16) {
            var pos = ChunkPos.asLong(chunkX, SectionPos.blockToSectionCoord(z));
            if (!out.contains(pos)) out.add(pos);
        }
        return out;
    }

    // условия один в один как в AA4, иначе тайлы улиц из их json лягут не туда
    private static LongList straightHorizontal(BoundingBox box, List<StructureSummary.Junction> junctions) {
        if (junctions.size() != 2) return LongLists.EMPTY_LIST;
        var a = junctions.get(0);
        var b = junctions.get(1);
        if (a.sourceZ() != b.sourceZ() && a.sourceX() == b.sourceX()) return LongLists.EMPTY_LIST;
        return center(box);
    }

    private static LongList straightVertical(BoundingBox box, List<StructureSummary.Junction> junctions) {
        if (junctions.size() != 2) return LongLists.EMPTY_LIST;
        var a = junctions.get(0);
        var b = junctions.get(1);
        if (a.sourceX() != b.sourceX() && a.sourceZ() == b.sourceZ()) return LongLists.EMPTY_LIST;
        return LongList.of(chunk((a.sourceX() + b.sourceX()) / 2, (a.sourceZ() + b.sourceZ()) / 2));
    }

    private static long chunk(int blockX, int blockZ) {
        return ChunkPos.asLong(SectionPos.blockToSectionCoord(blockX), SectionPos.blockToSectionCoord(blockZ));
    }
}
