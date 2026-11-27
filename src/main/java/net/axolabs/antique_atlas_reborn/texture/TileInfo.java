package net.axolabs.antique_atlas_reborn.texture;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

public record TileInfo(int x, int z, ResourceLocation id) {
    public static final StreamCodec<RegistryFriendlyByteBuf, TileInfo> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TileInfo::x,
            ByteBufCodecs.VAR_INT, TileInfo::z,
            ResourceLocation.STREAM_CODEC, TileInfo::id,
            TileInfo::new
    );
}
