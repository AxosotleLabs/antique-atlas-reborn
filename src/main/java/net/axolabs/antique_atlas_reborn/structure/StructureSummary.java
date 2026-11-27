package net.axolabs.antique_atlas_reborn.structure;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.network.PacketCodecs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Сводка найденной структуры — всё, что нужно клиенту, чтобы по json из assets/&lt;ns&gt;/atlas/structure
 * построить тайлы и метку (замена Surveyor из Antique Atlas 4).
 *
 * @param structure ключ из реестра {@code worldgen/structure} (например {@code minecraft:village_plains})
 * @param type      ключ из реестра {@code worldgen/structure_type} (например {@code minecraft:jigsaw}), может быть null
 * @param tags      теги структуры ({@code minecraft:village} и т.п.)
 * @param chunkX    чанк старта структуры
 * @param chunkZ    чанк старта структуры
 * @param box       общий bounding box структуры
 * @param pieces    куски структуры
 */
public record StructureSummary(ResourceLocation structure, @Nullable ResourceLocation type, List<ResourceLocation> tags,
                               int chunkX, int chunkZ, BoundingBox box, List<Piece> pieces) {

    public static final StreamCodec<ByteBuf, BoundingBox> BOX_CODEC = StreamCodec.of(
            (buf, box) -> {
                ByteBufCodecs.VAR_INT.encode(buf, box.minX());
                ByteBufCodecs.VAR_INT.encode(buf, box.minY());
                ByteBufCodecs.VAR_INT.encode(buf, box.minZ());
                ByteBufCodecs.VAR_INT.encode(buf, box.maxX() - box.minX());
                ByteBufCodecs.VAR_INT.encode(buf, box.maxY() - box.minY());
                ByteBufCodecs.VAR_INT.encode(buf, box.maxZ() - box.minZ());
            },
            buf -> {
                int x = ByteBufCodecs.VAR_INT.decode(buf);
                int y = ByteBufCodecs.VAR_INT.decode(buf);
                int z = ByteBufCodecs.VAR_INT.decode(buf);
                return new BoundingBox(x, y, z,
                        x + ByteBufCodecs.VAR_INT.decode(buf),
                        y + ByteBufCodecs.VAR_INT.decode(buf),
                        z + ByteBufCodecs.VAR_INT.decode(buf));
            }
    );

    public static final StreamCodec<FriendlyByteBuf, StructureSummary> STREAM_CODEC = StreamCodec.of(
            (buf, s) -> {
                buf.writeResourceLocation(s.structure);
                buf.writeNullable(s.type, FriendlyByteBuf::writeResourceLocation);
                PacketCodecs.writeList(buf, s.tags, FriendlyByteBuf::writeResourceLocation);
                buf.writeVarInt(s.chunkX);
                buf.writeVarInt(s.chunkZ);
                BOX_CODEC.encode(buf, s.box);
                PacketCodecs.writeList(buf, s.pieces, (b, p) -> Piece.STREAM_CODEC.encode(b, p));
            },
            buf -> new StructureSummary(
                    buf.readResourceLocation(),
                    buf.readNullable(FriendlyByteBuf::readResourceLocation),
                    PacketCodecs.readList(buf, FriendlyByteBuf::readResourceLocation),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    BOX_CODEC.decode(buf),
                    PacketCodecs.readList(buf, b -> Piece.STREAM_CODEC.decode(b)))
    );

    public long startChunk() {
        return ChunkPos.asLong(chunkX, chunkZ);
    }

    public Key key() {
        return new Key(structure, startChunk());
    }

    /** Структура однозначно определяется своим id и чанком старта. */
    public record Key(ResourceLocation structure, long chunk) {
    }

    /**
     * @param kind      обычный кусок / jigsaw single (включая legacy) / jigsaw feature
     * @param id        для {@link Kind#PIECE} — id из реестра {@code structure_piece} (например {@code minecraft:tedp});
     *                  для jigsaw single — id шаблона ({@code minecraft:village/plains/houses/plains_small_house_1});
     *                  для jigsaw feature — id placed feature
     * @param box       bounding box куска
     * @param junctions стыки jigsaw-куска (x/z источника), для матчеров path_straight_*
     */
    public record Piece(Kind kind, ResourceLocation id, BoundingBox box, List<Junction> junctions) {
        public static final StreamCodec<FriendlyByteBuf, Piece> STREAM_CODEC = StreamCodec.of(
                (buf, p) -> {
                    buf.writeByte(p.kind.ordinal());
                    buf.writeResourceLocation(p.id);
                    BOX_CODEC.encode(buf, p.box);
                    PacketCodecs.writeList(buf, p.junctions, (b, j) -> {
                        b.writeVarInt(j.sourceX());
                        b.writeVarInt(j.sourceZ());
                    });
                },
                buf -> new Piece(
                        Kind.VALUES[buf.readByte()],
                        buf.readResourceLocation(),
                        BOX_CODEC.decode(buf),
                        PacketCodecs.readList(buf, b -> new Junction(b.readVarInt(), b.readVarInt())))
        );
    }

    public record Junction(int sourceX, int sourceZ) {
    }

    public enum Kind {
        PIECE,
        JIGSAW_SINGLE,
        JIGSAW_FEATURE;

        public static final Kind[] VALUES = values();
    }
}
