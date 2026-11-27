package net.axolabs.antique_atlas_reborn.network.c2s;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.AtlasAPI;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record PutBrowsingPositionC2SPacket(int atlasId, ResourceKey<Level> world, int x, int y, double zoom) implements C2SPacket {
    public static final Type<PutBrowsingPositionC2SPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("put_browsing_position"));
    public static final StreamCodec<ByteBuf, PutBrowsingPositionC2SPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PutBrowsingPositionC2SPacket::atlasId,
            ResourceKey.streamCodec(Registries.DIMENSION), PutBrowsingPositionC2SPacket::world,
            ByteBufCodecs.VAR_INT, PutBrowsingPositionC2SPacket::x,
            ByteBufCodecs.VAR_INT, PutBrowsingPositionC2SPacket::y,
            ByteBufCodecs.DOUBLE, PutBrowsingPositionC2SPacket::zoom,
            PutBrowsingPositionC2SPacket::new
    );

    @Override
    public @NotNull Type<PutBrowsingPositionC2SPacket> type() {
        return TYPE;
    }

    public static void handle(PutBrowsingPositionC2SPacket packet, PacketContext context) {
        if (!(context.player() instanceof ServerPlayer sp)) return;
        context.enqueueWork(() -> {
            if (!AtlasAPI.hasAtlas(sp, packet.atlasId)) {
                AntiqueAtlasReborn.LOGGER.warn("Player {} attempted to put position marker into someone else's Atlas #{}", sp.getScoreboardName(), packet.atlasId);
                return;
            }
            if (!Double.isFinite(packet.zoom) || packet.zoom <= 0) return;
            // слой пещер — не мир: проверяется реальное измерение и то, что слой у него есть
            var base = CaveLayers.baseOf(packet.world);
            if (((ServerLevel) sp.level()).getServer().getLevel(base) == null) return;
            if (base != packet.world && !CaveLayers.hasCaves(base, false)) return;

            AtlasStorage.TILES.getData(packet.atlasId, sp.level())
                    .getWorldData(packet.world)
                    .setBrowsingPosition(packet.x, packet.y, packet.zoom);
        });
    }
}
