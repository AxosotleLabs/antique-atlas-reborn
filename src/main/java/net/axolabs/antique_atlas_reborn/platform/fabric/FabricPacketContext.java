package net.axolabs.antique_atlas_reborn.platform.fabric;

import net.axolabs.antique_atlas_reborn.network.PacketContext;
import net.minecraft.world.entity.player.Player;

import java.util.concurrent.Executor;

/** Контекст пакета Fabric: игрок и главный поток его стороны (сервер или клиент). */
public record FabricPacketContext(Player player, Executor mainThread) implements PacketContext {

    @Override
    public void enqueueWork(Runnable work) {
        mainThread.execute(work);
    }
}
