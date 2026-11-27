package net.axolabs.antique_atlas_reborn.util;

import net.axolabs.antique_atlas_reborn.mixin.FeaturePoolElementAccessor;
import net.axolabs.antique_atlas_reborn.mixin.SinglePoolElementAccessor;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.FeaturePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class StructureUtil {

    private StructureUtil() {
    }

    public static @Nullable ResourceLocation getId(ServerLevel level, Structure structure) {
        return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
    }

    /** Сводка старта структуры для клиента. Главный поток. */
    public static @Nullable StructureSummary summarize(ServerLevel level, Structure structure, StructureStart start) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var id = registry.getKey(structure);
        if (id == null) return null;

        var type = BuiltInRegistries.STRUCTURE_TYPE.getKey(structure.type());
        var tags = registry.getResourceKey(structure)
                //? if >=1.21.2 {
                /*.flatMap(registry::get)
                *///?} else {
                .flatMap(registry::getHolder)
                //?}
                .map(holder -> holder.tags().map(TagKey::location).toList())
                .orElse(List.of());

        var pieces = new ArrayList<StructureSummary.Piece>(start.getPieces().size());
        for (var piece : start.getPieces()) {
            var summary = summarize(piece);
            if (summary != null) pieces.add(summary);
        }

        var pos = start.getChunkPos();
        return new StructureSummary(id, type, tags, pos.x, pos.z, start.getBoundingBox(), pieces);
    }

    private static @Nullable StructureSummary.Piece summarize(StructurePiece piece) {
        if (!(piece instanceof PoolElementStructurePiece pool)) {
            var id = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
            if (id == null) return null;
            return new StructureSummary.Piece(StructureSummary.Kind.PIECE, id, piece.getBoundingBox(), List.of());
        }

        var element = pool.getElement();
        StructureSummary.Kind kind;
        ResourceLocation id;
        if (element instanceof SinglePoolElement single) {
            kind = StructureSummary.Kind.JIGSAW_SINGLE;
            id = ((SinglePoolElementAccessor) single).antique_atlas_reborn$getTemplate().left().orElse(null);
        } else if (element instanceof FeaturePoolElement feature) {
            kind = StructureSummary.Kind.JIGSAW_FEATURE;
            id = ((FeaturePoolElementAccessor) feature).antique_atlas_reborn$getFeature().unwrapKey()
                    .map(key -> key.location())
                    .orElse(null);
        } else {
            return null;
        }
        if (id == null) return null;

        var junctions = new ArrayList<StructureSummary.Junction>(pool.getJunctions().size());
        for (var junction : pool.getJunctions()) {
            junctions.add(new StructureSummary.Junction(junction.getSourceX(), junction.getSourceZ()));
        }
        return new StructureSummary.Piece(kind, id, pool.getBoundingBox(), junctions);
    }
}
