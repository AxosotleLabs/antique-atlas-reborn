package net.axolabs.antique_atlas_reborn.network.s2c;

import io.netty.buffer.ByteBuf;
import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.marker.Marker;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.axolabs.antique_atlas_reborn.network.client.ClientPacketHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public record PutMarkersS2CPacket(int atlasId, ResourceKey<Level> world, List<Marker> markers) implements S2CPacket {
    private static final StreamCodec<ByteBuf, ResourceKey<Level>> WORLD_CODEC = ResourceKey.streamCodec(Registries.DIMENSION);

    public static final Type<PutMarkersS2CPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("put_markers"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PutMarkersS2CPacket> STREAM_CODEC =
            CustomPacketPayload.codec(PutMarkersS2CPacket::write, PutMarkersS2CPacket::read);

    @Override
    public @NotNull Type<PutMarkersS2CPacket> type() {
        return TYPE;
    }

    private static void write(PutMarkersS2CPacket packet, RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(packet.atlasId);
        WORLD_CODEC.encode(buf, packet.world);
        buf.writeVarInt(packet.markers.size());
        for (var marker : packet.markers) {
            Marker.Precursor.STREAM_CODEC.encode(buf, marker.getPrecursor());
        }
    }

    private static PutMarkersS2CPacket read(RegistryFriendlyByteBuf buf) {
        int atlasId = buf.readVarInt();
        var world = WORLD_CODEC.decode(buf);
        int count = buf.readVarInt();
        var markers = new ArrayList<Marker>(Math.min(count, 1024));
        for (int i = 0; i < count; i++) {
            markers.add(new Marker(world, Marker.Precursor.STREAM_CODEC.decode(buf)));
        }
        return new PutMarkersS2CPacket(atlasId, world, markers);
    }

    public static void handle(PutMarkersS2CPacket packet, PacketContext context) {
        context.enqueueWork(() -> ClientPacketHandler.handlePutMarkers(packet));
    }
}
