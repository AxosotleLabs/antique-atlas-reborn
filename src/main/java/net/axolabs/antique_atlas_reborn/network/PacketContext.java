package net.axolabs.antique_atlas_reborn.network;

import net.minecraft.world.entity.player.Player;

/** Контекст пакета, общий для лоадеров: отправитель/получатель и выполнение в главном потоке. */
public interface PacketContext {

    Player player();

    void enqueueWork(Runnable work);
}
