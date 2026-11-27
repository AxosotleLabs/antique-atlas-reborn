package net.axolabs.antique_atlas_reborn.event;

import net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn;
import net.axolabs.antique_atlas_reborn.data.CaveDimensionsLoader;
import net.axolabs.antique_atlas_reborn.network.s2c.CaveDimensionsS2CPacket;
import net.axolabs.antique_atlas_reborn.util.CaveLayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;

import java.util.List;

/** Список измерений со слоем пещер: загрузка из датапаков и рассылка клиентам. */
public final class CaveLayerHandler {
    public static final ResourceLocation RELOAD_LISTENER_ID = AntiqueAtlasReborn.prefix("cave_dimensions");


    private CaveLayerHandler() {
    }

    public static PreparableReloadListener createReloadListener() {
        return new CaveDimensionsLoader();
    }

    /** И при входе игрока, и после /reload — для каждого игрока. */
    public static void onDatapackSync(Iterable<ServerPlayer> players) {
        new CaveDimensionsS2CPacket(List.copyOf(CaveLayers.getServerDimensions())).send(players);
    }
}
