package ru.example.respawndelay.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface RespawnTickCallback {

    Event<RespawnTickCallback> EVENT =
            EventFactory.createArrayBacked(
                    RespawnTickCallback.class,
                    listeners -> (player, remainingTicks) -> {
                        for (RespawnTickCallback listener : listeners) {
                            listener.onRespawnTick(player, remainingTicks);
                        }
                    }
            );

    void onRespawnTick(ServerPlayerEntity player, long remainingTicks);
}
