package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record PutTileS2CPacket(int atlasId, ResourceKey<Level> world, int x, int z, ResourceLocation tile) implements S2CPacket {
    public static final Type<PutTileS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("tile_update"));
    public static final StreamCodec<ByteBuf, PutTileS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PutTileS2CPacket::atlasId,
            ResourceKey.streamCodec(Registries.DIMENSION), PutTileS2CPacket::world,
            ByteBufCodecs.VAR_INT, PutTileS2CPacket::x,
            ByteBufCodecs.VAR_INT, PutTileS2CPacket::z,
            ResourceLocation.STREAM_CODEC, PutTileS2CPacket::tile,
            PutTileS2CPacket::new
    );

    @Override
    public @NotNull Type<PutTileS2CPacket> type() {
        return TYPE;
    }

    public static void handle(PutTileS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handlePutTile(packet));
    }
}
