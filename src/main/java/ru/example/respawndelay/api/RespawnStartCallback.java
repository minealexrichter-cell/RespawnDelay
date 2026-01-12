package ru.example.respawndelay.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface RespawnStartCallback {

    Event<RespawnStartCallback> EVENT =
            EventFactory.createArrayBacked(
                    RespawnStartCallback.class,
                    listeners -> (player, startTime, endTime) -> {
                        for (RespawnStartCallback listener : listeners) {
                            listener.onRespawnStart(player, startTime, endTime);
                        }
                    }
            );

    void onRespawnStart(ServerPlayerEntity player, long startTime, long endTime);
}

