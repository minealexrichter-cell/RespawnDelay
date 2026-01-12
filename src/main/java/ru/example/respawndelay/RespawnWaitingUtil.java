package ru.example.respawndelay;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.GameMode;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class RespawnWaitingUtil {

    private static final Set<UUID> WAITING = new HashSet<>();

    private RespawnWaitingUtil() {}

    /* ================= STATE ================= */

    public static boolean isWaiting(ServerPlayerEntity player) {
        return WAITING.contains(player.getUuid());
    }

    public static boolean isWaiting(UUID uuid) {
        return WAITING.contains(uuid);
    }

    /* ================= ENTER ================= */

    public static void enter(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();

        if (WAITING.contains(uuid)) return;

        WAITING.add(uuid);

        // ⛔ никаких spectator
        player.changeGameMode(GameMode.ADVENTURE);

        // ✈ Разрешаем полёт
        player.sendAbilitiesUpdate();
        player.setInvulnerable(true);
        player.setFireTicks(0);
        player.extinguish();
    }

    /* ================= EXIT ================= */

    public static void exit(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();

        if (!WAITING.remove(uuid)) return;

        // ✅ Возврат в норму
        player.changeGameMode(GameMode.SURVIVAL);

        player.sendAbilitiesUpdate();
        player.setInvulnerable(false);
    }

    /* ================= SAFETY ================= */

    /** На всякий случай — ручной сброс */
    public static void forceClear(ServerPlayerEntity player) {
        WAITING.remove(player.getUuid());

        player.changeGameMode(GameMode.SURVIVAL);

        player.getAbilities().allowFlying = false;
        player.getAbilities().flying = false;
        player.sendAbilitiesUpdate();
    }
}
