package net.axolabs.antique_atlas_reborn.network.c2s;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.AtlasAPI;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public record DeleteMarkerC2SPacket(int atlasId, int markerId) implements C2SPacket {
    public static final Type<DeleteMarkerC2SPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("delete_marker"));
    public static final StreamCodec<ByteBuf, DeleteMarkerC2SPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeleteMarkerC2SPacket::atlasId,
            ByteBufCodecs.VAR_INT, DeleteMarkerC2SPacket::markerId,
            DeleteMarkerC2SPacket::new
    );

    @Override
    public @NotNull Type<DeleteMarkerC2SPacket> type() {
        return TYPE;
    }

    public static void handle(DeleteMarkerC2SPacket packet, PacketContext context) {
        if (!(context.player() instanceof ServerPlayer sp)) return;
        context.enqueueWork(() -> {
            if (!AtlasAPI.hasAtlas(sp, packet.atlasId)) {
                AntiqueAtlasReborn.LOGGER.warn("Player {} attempted to delete marker from someone else's Atlas #{}", sp.getScoreboardName(), packet.atlasId);
                return;
            }
            AtlasAPI.getMarkerAPI().deleteMarker(sp.level(), packet.atlasId, packet.markerId);
        });
    }
}
