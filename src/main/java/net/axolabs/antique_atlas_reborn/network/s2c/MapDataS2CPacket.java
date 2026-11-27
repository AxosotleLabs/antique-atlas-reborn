package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

public record MapDataS2CPacket(int atlasId, CompoundTag data) implements S2CPacket {
    public static final Type<MapDataS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("map_data"));
    public static final StreamCodec<ByteBuf, MapDataS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MapDataS2CPacket::atlasId,
            ByteBufCodecs.COMPOUND_TAG, MapDataS2CPacket::data,
            MapDataS2CPacket::new
    );

    @Override
    public @NotNull Type<MapDataS2CPacket> type() {
        return TYPE;
    }

    public static void handle(MapDataS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleMapData(packet));
    }
}
