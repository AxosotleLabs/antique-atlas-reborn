package net.axolabs.antique_atlas_reborn.platform.fabric;

//? if <1.21.9 {
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

// Ванильный слушатель перезагрузки с id, которого требует старый resource-loader Fabric (с 1.21.9 — ResourceLoader с id)
public record FabricReloadListener(ResourceLocation id, PreparableReloadListener listener) implements IdentifiableResourceReloadListener {

    @Override
    public ResourceLocation getFabricId() {
        return id;
    }

    @Override
    public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager, ProfilerFiller prepProfiler,
                                          ProfilerFiller reloadProfiler, Executor bgExecutor, Executor gameExecutor) {
        return listener.reload(barrier, manager, prepProfiler, reloadProfiler, bgExecutor, gameExecutor);
    }

    @Override
    public String getName() {
        return listener.getName();
    }
}
//?}
