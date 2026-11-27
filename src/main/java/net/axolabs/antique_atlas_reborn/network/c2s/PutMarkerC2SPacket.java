package net.axolabs.antique_atlas_reborn.network.c2s;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.api.AtlasAPI;
import net.axolabs.antique_atlas_reborn.data.AtlasStorage;
import net.axolabs.antique_atlas_reborn.marker.MarkerType;
import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public record PutMarkerC2SPacket(int atlasId, ResourceLocation markerType, int x, int z,
                                 boolean visibleAhead, Component label, int color) implements C2SPacket {
    public static final int MAX_LABEL_LENGTH = 64;

    public static final Type<PutMarkerC2SPacket> TYPE = new Type<>(AntiqueAtlasReborn.prefix("put_marker"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PutMarkerC2SPacket> STREAM_CODEC =
            CustomPacketPayload.codec(PutMarkerC2SPacket::write, PutMarkerC2SPacket::read);

    @Override
    public @NotNull Type<PutMarkerC2SPacket> type() {
        return TYPE;
    }

    private static void write(PutMarkerC2SPacket packet, RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(packet.atlasId);
        buf.writeResourceLocation(packet.markerType);
        buf.writeVarInt(packet.x);
        buf.writeVarInt(packet.z);
        buf.writeBoolean(packet.visibleAhead);
        ComponentSerialization.STREAM_CODEC.encode(buf, packet.label);
        buf.writeInt(packet.color);
    }

    private static PutMarkerC2SPacket read(RegistryFriendlyByteBuf buf) {
        return new PutMarkerC2SPacket(
                buf.readVarInt(),
                buf.readResourceLocation(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                ComponentSerialization.STREAM_CODEC.decode(buf),
                buf.readInt()
        );
    }

    public static void handle(PutMarkerC2SPacket packet, PacketContext context) {
        if (!(context.player() instanceof ServerPlayer sp)) return;
        context.enqueueWork(() -> {
            if (!AtlasAPI.hasAtlas(sp, packet.atlasId)) {
                AntiqueAtlasReborn.LOGGER.warn("Player {} attempted to put marker into someone else's Atlas #{}", sp.getScoreboardName(), packet.atlasId);
                return;
            }
            if (Math.abs(packet.x) > Level.MAX_LEVEL_SIZE || Math.abs(packet.z) > Level.MAX_LEVEL_SIZE) return;
            if (packet.label.getString().length() > MAX_LABEL_LENGTH) return;
            if (MarkerType.find(packet.markerType) == null) return;

            var level = sp.level();
            AtlasAPI.getMarkerAPI().putMarker(level, packet.visibleAhead, packet.atlasId, packet.markerType,
                    packet.label, packet.x, packet.z, packet.color | 0xFF000000);

            // новый атлас без меток ещё не синкался этому игроку — шлём всё целиком
            var data = AtlasStorage.MARKERS.getMarkersData(packet.atlasId, level);
            if (data != null && !data.isEmpty() && !data.isSyncedOnPlayer(sp)) data.syncToPlayer(packet.atlasId, sp);
        });
    }
}
