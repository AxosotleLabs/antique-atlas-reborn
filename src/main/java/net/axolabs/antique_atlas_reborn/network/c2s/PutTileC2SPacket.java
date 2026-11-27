package net.axolabs.antique_atlas_reborn.network.c2s;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.AtlasAPI;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record PutTileC2SPacket(int atlasId, int x, int z, ResourceLocation tile) implements C2SPacket {
    private static final int MAX_CHUNK = Level.MAX_LEVEL_SIZE >> 4;

    public static final Type<PutTileC2SPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("put_tile"));
    public static final StreamCodec<ByteBuf, PutTileC2SPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PutTileC2SPacket::atlasId,
            ByteBufCodecs.VAR_INT, PutTileC2SPacket::x,
            ByteBufCodecs.VAR_INT, PutTileC2SPacket::z,
            ResourceLocation.STREAM_CODEC, PutTileC2SPacket::tile,
            PutTileC2SPacket::new
    );

    @Override
    public @NotNull Type<PutTileC2SPacket> type() {
        return TYPE;
    }

    public static void handle(PutTileC2SPacket packet, PacketContext context) {
        if (!(context.player() instanceof ServerPlayer sp)) return;
        context.enqueueWork(() -> {
            if (!AtlasAPI.hasAtlas(sp, packet.atlasId)) {
                AntiqueAtlasReborn.LOGGER.warn("Player {} attempted to modify someone else's Atlas #{}", sp.getScoreboardName(), packet.atlasId);
                return;
            }
            if (Math.abs(packet.x) > MAX_CHUNK || Math.abs(packet.z) > MAX_CHUNK) return;
            AtlasAPI.getTileAPI().putTile(sp.level(), packet.atlasId, packet.tile, packet.x, packet.z);
        });
    }
}
