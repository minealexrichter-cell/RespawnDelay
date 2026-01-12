package ru.example.respawndelay.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface RespawnEndCallback {

    Event<RespawnEndCallback> EVENT =
            EventFactory.createArrayBacked(
                    RespawnEndCallback.class,
                    listeners -> player -> {
                        for (RespawnEndCallback listener : listeners) {
                            listener.onRespawnEnd(player);
                        }
                    }
            );

    void onRespawnEnd(ServerPlayerEntity player);
}


