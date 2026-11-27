package net.axolabs.antique_atlas_reborn.network.s2c;

import net.axolabs.antique_atlas_reborn.platform.Platform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public interface S2CPacket extends CustomPacketPayload {

    default void send(ServerPlayer player) {
        Platform.sendToPlayer(player, this);
    }

    default void send(Iterable<? extends ServerPlayer> players) {
        for (var player : players) Platform.sendToPlayer(player, this);
    }

    default void sendToAll() {
        var server = Platform.getServer();
        if (server == null) return;
        send(server.getPlayerList().getPlayers());
    }
}
