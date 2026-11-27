package net.axolabs.antique_atlas_reborn.register.client;

import net.axolabs.antique_atlas_reborn.marker.MarkerType;
import net.axolabs.antique_atlas_reborn.register.MarkerRegistries;
import net.axolabs.antique_atlas_reborn.structure.client.MagicMapIcons;
import net.axolabs.antique_atlas_reborn.structure.client.StructureTileProviders;
import net.axolabs.antique_atlas_reborn.texture.BiomeCompatAliases;
import net.axolabs.antique_atlas_reborn.texture.BiomeTileProviders;
import net.axolabs.antique_atlas_reborn.texture.TileTextures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import static net.axolabs.antique_atlas_reborn.AntiqueAtlasReborn.prefix;

/** Клиентская регистрация, общая для лоадеров; вызывается из platform/neoforge и platform/fabric. */
public final class ClientRegistries {

    private ClientRegistries() {
    }

    /** Мипы маркеров — после каждой загрузки ресурсов (слушатель marker_mips); при client setup ресурсов ещё нет. */
    public static void onClientSetup() {
        MarkerRegistries.MARKER_REGISTRY.forEach(MarkerType::initMips);
    }

    /** Слушатели зависят друг от друга по порядку {@link #reloadListeners()}: каждый следующий — после предыдущего. */
    public static void reloadOrder(BiConsumer<ResourceLocation, ResourceLocation> order) {
        ResourceLocation previous = null;
        for (var id : reloadListeners().keySet()) {
            if (previous != null) order.accept(previous, id);
            previous = id;
        }
    }

    /** Слушатели перезагрузки клиентских ресурсов в порядке регистрации; id нужны Fabric. */
    public static Map<ResourceLocation, PreparableReloadListener> reloadListeners() {
        var listeners = new LinkedHashMap<ResourceLocation, PreparableReloadListener>();
        listeners.put(prefix("tile_textures"), TileTextures.getInstance());
        listeners.put(prefix("biome_compat_aliases"), BiomeCompatAliases.getInstance());
        listeners.put(prefix("biome_tile_providers"), BiomeTileProviders.getInstance());
        listeners.put(prefix("magic_map_icons"), MagicMapIcons.getInstance());
        listeners.put(prefix("structure_tile_providers"), StructureTileProviders.getInstance());
        listeners.put(prefix("marker_mips"), new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager manager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void prepared, ResourceManager manager, ProfilerFiller profiler) {
                onClientSetup();
            }
        });
        return listeners;
    }
}
