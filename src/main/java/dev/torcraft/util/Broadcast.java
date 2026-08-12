package dev.torcraft.util;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Manda uma mensagem so para quem esta perto de um ponto do mundo.
 *
 * <p>Usado por rolagens de dado (comando e dado fisico): quem esta na mesa ve o
 * resultado, o servidor inteiro nao precisa ver.
 */
public final class Broadcast {

    private Broadcast() {
    }

    public static void nearby(ServerLevel level, Vec3 origin, double radius, Component message) {
        double radiusSqr = radius * radius;
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(origin) <= radiusSqr) {
                player.sendSystemMessage(message);
            }
        }
    }
}
