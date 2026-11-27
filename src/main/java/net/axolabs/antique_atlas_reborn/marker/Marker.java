package net.axolabs.antique_atlas_reborn.marker;

import net.axolabs.antique_atlas_reborn.network.PacketCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public class Marker {
    private final int id;
    private final MarkerType type;
    private final ResourceLocation typeId;
    private final Component label;
    private final ResourceKey<Level> world;
    private final int x, z;
    private final boolean visibleAhead;
    private final int color;
    private boolean isGlobal;


    public Marker(int id, MarkerType type, Component label, ResourceKey<Level> world, int x, int z, boolean visibleAhead, int color) {
        this.id = id;
        this.type = type;
        this.typeId = type.getId();
        this.label = label;
        this.world = world;
        this.x = x;
        this.z = z;
        this.visibleAhead = visibleAhead;
        this.color = color;
    }

    public Marker(int id, ResourceLocation type, Component label, ResourceKey<Level> world, int x, int z, boolean visibleAhead, int color) {
        this(id, MarkerType.byId(type), label, world, x, z, visibleAhead, color);
    }

    public Marker(ResourceKey<Level> world, Precursor p) {
        this(p.id(), p.type(), p.label(), world, p.x(), p.z(), p.visibleAhead(), p.color());
    }

    public int getId() { return id; }

    /** id типа в реестре MarkerRegistries (не путь текстуры!) */
    public ResourceLocation getType() { return typeId; }

    public MarkerType getMarkerType() { return type; }

    public Component getLabel() { return label; }

    public ResourceKey<Level> getWorld() { return world; }

    public int getX() { return x; }

    public int getZ() { return z; }

    public int getChunkX() { return x >> 4; }

    public int getChunkZ() { return z >> 4; }

    public boolean isVisibleAhead() { return visibleAhead; }

    public int getColor() { return color; }

    public boolean isGlobal() { return isGlobal; }

    Marker setGlobal(boolean value) {
        this.isGlobal = value;
        return this;
    }

    public ChunkPos getChunkCoords() {
        return new ChunkPos(x >> 4, z >> 4);
    }

    public Precursor getPrecursor() {
        return new Precursor(id, type, label, x, z, visibleAhead, color);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Marker marker && id == marker.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return "#" + id + "\"" + label.getString() + "\"@(" + x + ", " + z + ")";
    }

    public record Precursor(int id, MarkerType type, Component label, int x, int z, boolean visibleAhead, int color) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Precursor> STREAM_CODEC = StreamCodec.of(Precursor::write, Precursor::read);

        private static void write(RegistryFriendlyByteBuf buf, Precursor p) {
            buf.writeVarInt(p.id);
            MarkerType.STREAM_CODEC.encode(buf, p.type);
            ComponentSerialization.STREAM_CODEC.encode(buf, p.label);
            PacketCodecs.writeSignedVarInt(buf, p.x);
            PacketCodecs.writeSignedVarInt(buf, p.z);
            buf.writeBoolean(p.visibleAhead);
            buf.writeInt(p.color);
        }

        private static Precursor read(RegistryFriendlyByteBuf buf) {
            return new Precursor(
                    buf.readVarInt(),
                    MarkerType.STREAM_CODEC.decode(buf),
                    ComponentSerialization.STREAM_CODEC.decode(buf),
                    PacketCodecs.readSignedVarInt(buf),
                    PacketCodecs.readSignedVarInt(buf),
                    buf.readBoolean(),
                    buf.readInt()
            );
        }
    }
}
