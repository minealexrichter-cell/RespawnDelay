package ru.example.respawndelay;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class RespawnGhostGlideManager {

    private static final Set<UUID> ACTIVE = new HashSet<>();

    private static final double MAX_SPEED = 0.30;
    private static final double UP_FORCE = 0.05;
    private static final double DOWN_FORCE = -0.08;

    /* ================= API ================= */

    public static void start(ServerPlayerEntity player) {
        ACTIVE.add(player.getUuid());

        player.getAbilities().allowFlying = true;
        player.getAbilities().flying = false;
        player.sendAbilitiesUpdate();

        player.setNoGravity(false);
    }

    public static void stop(ServerPlayerEntity player) {
        ACTIVE.remove(player.getUuid());

        player.getAbilities().allowFlying = false;
        player.getAbilities().flying = false;
        player.sendAbilitiesUpdate();

        player.setNoGravity(false);
    }

    public static void tick(ServerPlayerEntity player) {
        if (!ACTIVE.contains(player.getUuid())) return;

        if (!player.getAbilities().flying) return;

        applyGhostFlight(player);
    }

    /* ================= PHYSICS ================= */

    private static void applyGhostFlight(ServerPlayerEntity player) {

        Vec3d look = player.getRotationVec(1.0f);
        Vec3d vel = player.getVelocity();

        // горизонтальное движение
        Vec3d horizontal = new Vec3d(look.x, 0, look.z);
        if (horizontal.lengthSquared() > 0.001) {
            horizontal = horizontal.normalize().multiply(MAX_SPEED);
        }

        // подъём только если игрок СМОТРИТ ВВЕРХ
        double pitch = player.getPitch();

        double y;
        if (pitch < -10) {
            y = Math.min(vel.y + UP_FORCE, 0.35);
        } else {
            y = Math.max(vel.y + DOWN_FORCE, -0.4);
        }

        player.setVelocity(horizontal.x, y, horizontal.z);
        player.velocityModified = true;
    }
}


