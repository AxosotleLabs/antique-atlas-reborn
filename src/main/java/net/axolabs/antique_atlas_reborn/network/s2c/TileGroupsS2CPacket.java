package net.axolabs.antique_atlas_reborn.network.s2c;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.data.TileGroup;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record TileGroupsS2CPacket(int atlasId, ResourceKey<Level> world, List<TileGroup> tiles) implements S2CPacket {
    public static final int TILE_GROUPS_PER_PACKET = 100;

    public static final Type<TileGroupsS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("tile_groups"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TileGroupsS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TileGroupsS2CPacket::atlasId,
            ResourceKey.streamCodec(Registries.DIMENSION), TileGroupsS2CPacket::world,
            TileGroup.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().apply(ByteBufCodecs.list()), TileGroupsS2CPacket::tiles,
            TileGroupsS2CPacket::new
    );

    @Override
    public @NotNull Type<TileGroupsS2CPacket> type() {
        return TYPE;
    }

    public static void handle(TileGroupsS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleTileGroups(packet));
    }
}
