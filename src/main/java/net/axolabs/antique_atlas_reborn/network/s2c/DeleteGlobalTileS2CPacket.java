package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record DeleteGlobalTileS2CPacket(ResourceKey<Level> world, int chunkX, int chunkZ) implements S2CPacket {
    public static final Type<DeleteGlobalTileS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("delete_global_tile"));
    public static final StreamCodec<ByteBuf, DeleteGlobalTileS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION), DeleteGlobalTileS2CPacket::world,
            ByteBufCodecs.VAR_INT, DeleteGlobalTileS2CPacket::chunkX,
            ByteBufCodecs.VAR_INT, DeleteGlobalTileS2CPacket::chunkZ,
            DeleteGlobalTileS2CPacket::new
    );

    @Override
    public @NotNull Type<DeleteGlobalTileS2CPacket> type() {
        return TYPE;
    }

    public static void handle(DeleteGlobalTileS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleDeleteGlobalTile(packet));
    }
}
