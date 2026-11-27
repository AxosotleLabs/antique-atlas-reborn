package net.axolabs.antique_atlas_reborn.network;

import net.axolabs.antique_atlas_reborn.network.c2s.DeleteMarkerC2SPacket;
import net.axolabs.antique_atlas_reborn.network.c2s.PutBrowsingPositionC2SPacket;
import net.axolabs.antique_atlas_reborn.network.c2s.PutMarkerC2SPacket;
import net.axolabs.antique_atlas_reborn.network.c2s.PutTileC2SPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.CaveDimensionsS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DeleteGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DeleteMarkerS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DimensionUpdateS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.DiscoveredStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.MapDataS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutGlobalTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutMarkersS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutStructuresS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.PutTileS2CPacket;
import net.axolabs.antique_atlas_reborn.network.s2c.TileGroupsS2CPacket;

public class PacketRegistries {
    public static final String VERSION = "1";


    /** Вызывается лоадером: NeoForge — из RegisterPayloadHandlersEvent, Fabric — в общей и клиентской инициализации. */
    public static void register(PacketRegistrar registrar) {
        registerC2SPackets(registrar);
        registerS2CPackets(registrar);
    }

    private static void registerC2SPackets(PacketRegistrar registrar) {
        registrar
                .playToServer(
                        PutMarkerC2SPacket.TYPE,
                        PutMarkerC2SPacket.STREAM_CODEC,
                        PutMarkerC2SPacket::handle
                )
                .playToServer(
                        DeleteMarkerC2SPacket.TYPE,
                        DeleteMarkerC2SPacket.STREAM_CODEC,
                        DeleteMarkerC2SPacket::handle
                )
                .playToServer(
                        PutTileC2SPacket.TYPE,
                        PutTileC2SPacket.STREAM_CODEC,
                        PutTileC2SPacket::handle
                )
                .playToServer(
                        PutBrowsingPositionC2SPacket.TYPE,
                        PutBrowsingPositionC2SPacket.STREAM_CODEC,
                        PutBrowsingPositionC2SPacket::handle
                );
    }

    private static void registerS2CPackets(PacketRegistrar registrar) {
        registrar
                .playToClient(
                        MapDataS2CPacket.TYPE,
                        MapDataS2CPacket.STREAM_CODEC,
                        MapDataS2CPacket::handle
                )
                .playToClient(
                        TileGroupsS2CPacket.TYPE,
                        TileGroupsS2CPacket.STREAM_CODEC,
                        TileGroupsS2CPacket::handle
                )
                .playToClient(
                        DimensionUpdateS2CPacket.TYPE,
                        DimensionUpdateS2CPacket.STREAM_CODEC,
                        DimensionUpdateS2CPacket::handle
                )
                .playToClient(
                        PutTileS2CPacket.TYPE,
                        PutTileS2CPacket.STREAM_CODEC,
                        PutTileS2CPacket::handle
                )
                .playToClient(
                        PutGlobalTileS2CPacket.TYPE,
                        PutGlobalTileS2CPacket.STREAM_CODEC,
                        PutGlobalTileS2CPacket::handle
                )
                .playToClient(
                        DeleteGlobalTileS2CPacket.TYPE,
                        DeleteGlobalTileS2CPacket.STREAM_CODEC,
                        DeleteGlobalTileS2CPacket::handle
                )
                .playToClient(
                        PutMarkersS2CPacket.TYPE,
                        PutMarkersS2CPacket.STREAM_CODEC,
                        PutMarkersS2CPacket::handle
                )
                .playToClient(
                        DeleteMarkerS2CPacket.TYPE,
                        DeleteMarkerS2CPacket.STREAM_CODEC,
                        DeleteMarkerS2CPacket::handle
                )
                .playToClient(
                        PutStructuresS2CPacket.TYPE,
                        PutStructuresS2CPacket.STREAM_CODEC,
                        PutStructuresS2CPacket::handle
                )
                .playToClient(
                        DiscoveredStructuresS2CPacket.TYPE,
                        DiscoveredStructuresS2CPacket.STREAM_CODEC,
                        DiscoveredStructuresS2CPacket::handle
                )
                .playToClient(
                        CaveDimensionsS2CPacket.TYPE,
                        CaveDimensionsS2CPacket.STREAM_CODEC,
                        CaveDimensionsS2CPacket::handle
                );
    }
}
