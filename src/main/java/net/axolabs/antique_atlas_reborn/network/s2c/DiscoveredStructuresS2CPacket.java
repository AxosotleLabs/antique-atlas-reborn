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

/** Игрок с атласом подошёл к структурам — их метки теперь видны в этом атласе. */
public record DiscoveredStructuresS2CPacket(int atlasId, ResourceKey<Level> world, List<StructureSummary.Key> structures) implements S2CPacket {
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> WORLD_CODEC = ResourceKey.streamCodec(Registries.DIMENSION);

    public static final Type<DiscoveredStructuresS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("discovered_structures"));
    public static final StreamCodec<FriendlyByteBuf, DiscoveredStructuresS2CPacket> STREAM_CODEC =
            CustomPacketPayload.codec(DiscoveredStructuresS2CPacket::write, DiscoveredStructuresS2CPacket::read);

    @Override
    public @NotNull Type<DiscoveredStructuresS2CPacket> type() {
        return TYPE;
    }

    private static void write(DiscoveredStructuresS2CPacket packet, FriendlyByteBuf buf) {
        buf.writeVarInt(packet.atlasId);
        WORLD_CODEC.encode(buf, packet.world);
        PacketCodecs.writeList(buf, packet.structures, (b, key) -> {
            b.writeResourceLocation(key.structure());
            b.writeLong(key.chunk());
        });
    }

    private static DiscoveredStructuresS2CPacket read(FriendlyByteBuf buf) {
        return new DiscoveredStructuresS2CPacket(buf.readVarInt(), WORLD_CODEC.decode(buf),
                PacketCodecs.readList(buf, b -> new StructureSummary.Key(b.readResourceLocation(), b.readLong())));
    }

    public static void handle(DiscoveredStructuresS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handleDiscoveredStructures(packet));
    }
}
