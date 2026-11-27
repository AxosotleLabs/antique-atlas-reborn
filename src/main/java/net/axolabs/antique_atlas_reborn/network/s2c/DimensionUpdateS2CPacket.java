package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketCodecs;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.axolabs.antique_atlas_reborn.texture.TileInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;

// id тайлов идут палитрой: уникальные ResourceLocation один раз, дальше индексы
public record DimensionUpdateS2CPacket(int atlasId, ResourceKey<Level> world, Collection<TileInfo> tiles) implements S2CPacket {
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> WORLD_CODEC = ResourceKey.streamCodec(Registries.DIMENSION);

    public static final Type<DimensionUpdateS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("dimension_update"));
    public static final StreamCodec<FriendlyByteBuf, DimensionUpdateS2CPacket> STREAM_CODEC =
            CustomPacketPayload.codec(DimensionUpdateS2CPacket::write, DimensionUpdateS2CPacket::read);

    @Override
    public @NotNull Type<DimensionUpdateS2CPacket> type() {
        return TYPE;
    }

    private static void write(DimensionUpdateS2CPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.atlasId);
        WORLD_CODEC.encode(buf, packet.world);

        var palette = new Object2IntOpenHashMap<ResourceLocation>();
        palette.defaultReturnValue(-1);
        var ids = new ArrayList<ResourceLocation>();
        var indices = new int[packet.tiles.size()];
        int i = 0;
        for (var tile : packet.tiles) {
            int index = palette.getInt(tile.id());
            if (index < 0) {
                index = ids.size();
                palette.put(tile.id(), index);
                ids.add(tile.id());
            }
            indices[i++] = index;
        }

        buf.writeVarInt(ids.size());
        for (var id : ids) buf.writeResourceLocation(id);
        buf.writeVarInt(indices.length);
        i = 0;
        for (var tile : packet.tiles) {
            PacketCodecs.writeSignedVarInt(buf, tile.x());
            PacketCodecs.writeSignedVarInt(buf, tile.z());
            buf.writeVarInt(indices[i++]);
        }
    }

    private static DimensionUpdateS2CPacket read(FriendlyByteBuf buf) {
        int atlasId = buf.readVarInt();
        var world = WORLD_CODEC.decode(buf);

        var ids = new ResourceLocation[buf.readVarInt()];
        for (int i = 0; i < ids.length; i++) ids[i] = buf.readResourceLocation();

        int count = buf.readVarInt();
        var tiles = new ArrayList<TileInfo>(Math.min(count, 4096));
        for (int i = 0; i < count; i++) {
            tiles.add(new TileInfo(PacketCodecs.readSignedVarInt(buf), PacketCodecs.readSignedVarInt(buf), ids[buf.readVarInt()]));
        }
        return new DimensionUpdateS2CPacket(atlasId, world, tiles);
    }

    public static void handle(DimensionUpdateS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleDimensionUpdate(packet));
    }
}
