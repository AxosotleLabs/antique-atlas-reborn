package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.NotNull;

public record DeleteMarkerS2CPacket(int atlasId, int markerId) implements S2CPacket {
    public static final Type<DeleteMarkerS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("marker_deleted"));
    public static final StreamCodec<ByteBuf, DeleteMarkerS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeleteMarkerS2CPacket::atlasId,
            ByteBufCodecs.VAR_INT, DeleteMarkerS2CPacket::markerId,
            DeleteMarkerS2CPacket::new
    );

    @Override
    public @NotNull Type<DeleteMarkerS2CPacket> type() {
        return TYPE;
    }

    public static void handle(DeleteMarkerS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleDeleteMarker(packet));
    }
}
