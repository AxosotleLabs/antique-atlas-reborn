package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketCodecs;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;

/** chunks[i] — ChunkPos.asLong, tiles[i] — тайл в нём. На проводе id тайлов идут палитрой. */
public record PutGlobalTileS2CPacket(ResourceKey<Level> world, long[] chunks, ResourceLocation[] tiles) implements S2CPacket {
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> WORLD_CODEC = ResourceKey.streamCodec(Registries.DIMENSION);

    public static final Type<PutGlobalTileS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("put_global_tile"));
    public static final StreamCodec<FriendlyByteBuf, PutGlobalTileS2CPacket> STREAM_CODEC =
            CustomPacketPayload.codec(PutGlobalTileS2CPacket::write, PutGlobalTileS2CPacket::read);

    public PutGlobalTileS2CPacket {
        if (chunks.length != tiles.length) throw new IllegalArgumentException("chunks/tiles length mismatch");
    }

    public PutGlobalTileS2CPacket(ResourceKey<Level> world, int chunkX, int chunkZ, ResourceLocation tile) {
        this(world, new long[]{ChunkPos.asLong(chunkX, chunkZ)}, new ResourceLocation[]{tile});
    }

    public PutGlobalTileS2CPacket(ResourceKey<Level> world, Collection<? extends Map.Entry<ChunkPos, ResourceLocation>> entries) {
        this(world, new long[entries.size()], new ResourceLocation[entries.size()]);
        int i = 0;
        for (var entry : entries) {
            chunks[i] = entry.getKey().toLong();
            tiles[i++] = entry.getValue();
        }
    }

    public static PutGlobalTileS2CPacket of(ResourceKey<Level> world, Collection<? extends Long2ObjectMap.Entry<ResourceLocation>> entries) {
        var chunks = new long[entries.size()];
        var tiles = new ResourceLocation[entries.size()];
        int i = 0;
        for (var entry : entries) {
            chunks[i] = entry.getLongKey();
            tiles[i++] = entry.getValue();
        }
        return new PutGlobalTileS2CPacket(world, chunks, tiles);
    }

    @Override
    public @NotNull Type<PutGlobalTileS2CPacket> type() {
        return TYPE;
    }

    private static void write(PutGlobalTileS2CPacket packet, FriendlyByteBuf buf) {
        WORLD_CODEC.encode(buf, packet.world);

        var palette = new Object2IntOpenHashMap<ResourceLocation>();
        palette.defaultReturnValue(-1);
        var ids = new ArrayList<ResourceLocation>();
        var indices = new int[packet.tiles.length];
        for (int i = 0; i < indices.length; i++) {
            var tile = packet.tiles[i];
            int index = palette.getInt(tile);
            if (index < 0) {
                index = ids.size();
                palette.put(tile, index);
                ids.add(tile);
            }
            indices[i] = index;
        }

        buf.writeVarInt(ids.size());
        for (var id : ids) buf.writeResourceLocation(id);
        buf.writeVarInt(indices.length);
        for (int i = 0; i < indices.length; i++) {
            PacketCodecs.writeSignedVarInt(buf, ChunkPos.getX(packet.chunks[i]));
            PacketCodecs.writeSignedVarInt(buf, ChunkPos.getZ(packet.chunks[i]));
            buf.writeVarInt(indices[i]);
        }
    }

    private static PutGlobalTileS2CPacket read(FriendlyByteBuf buf) {
        var world = WORLD_CODEC.decode(buf);

        var ids = new ResourceLocation[buf.readVarInt()];
        for (int i = 0; i < ids.length; i++) ids[i] = buf.readResourceLocation();

        int count = buf.readVarInt();
        if (count > buf.readableBytes()) throw new IllegalArgumentException("Too many global tiles: " + count);
        var chunks = new long[count];
        var tiles = new ResourceLocation[count];
        for (int i = 0; i < count; i++) {
            chunks[i] = ChunkPos.asLong(PacketCodecs.readSignedVarInt(buf), PacketCodecs.readSignedVarInt(buf));
            tiles[i] = ids[buf.readVarInt()];
        }
        return new PutGlobalTileS2CPacket(world, chunks, tiles);
    }

    public static void handle(PutGlobalTileS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handlePutGlobalTile(packet));
    }
}
