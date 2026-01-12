package ru.example.respawndelay.api;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.network.ServerPlayerEntity;

@FunctionalInterface
public interface RespawnReconnectCallback {

    Event<RespawnReconnectCallback> EVENT =
            EventFactory.createArrayBacked(
                    RespawnReconnectCallback.class,
                    listeners -> player -> {
                        for (RespawnReconnectCallback listener : listeners) {
                            listener.onReconnect(player);
                        }
                    }
            );

    void onReconnect(ServerPlayerEntity player);
}


