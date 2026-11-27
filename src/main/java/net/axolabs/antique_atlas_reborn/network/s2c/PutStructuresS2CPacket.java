package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.network.PacketCodecs;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.axolabs.antique_atlas_reborn.structure.StructureSummary;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record PutStructuresS2CPacket(ResourceKey<Level> world, List<StructureSummary> structures) implements S2CPacket {
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> WORLD_CODEC = ResourceKey.streamCodec(Registries.DIMENSION);

    public static final Type<PutStructuresS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("put_structures"));
    public static final StreamCodec<FriendlyByteBuf, PutStructuresS2CPacket> STREAM_CODEC =
            CustomPacketPayload.codec(PutStructuresS2CPacket::write, PutStructuresS2CPacket::read);

    @Override
    public @NotNull Type<PutStructuresS2CPacket> type() {
        return TYPE;
    }

    private static void write(PutStructuresS2CPacket packet, FriendlyByteBuf buf) {
        WORLD_CODEC.encode(buf, packet.world);
        PacketCodecs.writeList(buf, packet.structures, (b, s) -> StructureSummary.STREAM_CODEC.encode(b, s));
    }

    private static PutStructuresS2CPacket read(FriendlyByteBuf buf) {
        return new PutStructuresS2CPacket(WORLD_CODEC.decode(buf), PacketCodecs.readList(buf, b -> StructureSummary.STREAM_CODEC.decode(b)));
    }

    public static void handle(PutStructuresS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handlePutStructures(packet));
    }
}
