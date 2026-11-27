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

import java.util.List;

/** Измерения со слоем пещер (из датапака сервера): при входе и после /reload. */
public record CaveDimensionsS2CPacket(List<ResourceKey<Level>> dimensions) implements S2CPacket {
    public static final Type<CaveDimensionsS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("cave_dimensions"));
    public static final StreamCodec<ByteBuf, CaveDimensionsS2CPacket> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION).apply(ByteBufCodecs.list()), CaveDimensionsS2CPacket::dimensions,
            CaveDimensionsS2CPacket::new
    );

    @Override
    public @NotNull Type<CaveDimensionsS2CPacket> type() {
        return TYPE;
    }

    public static void handle(CaveDimensionsS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleCaveDimensions(packet));
    }
}
