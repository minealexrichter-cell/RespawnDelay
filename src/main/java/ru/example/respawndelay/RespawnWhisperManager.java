package ru.example.respawndelay;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;


public final class RespawnWhisperManager {

    private static final float MIN_VOLUME = 0.02f;
    private static final float MAX_VOLUME = 0.35f;

    private static final int MIN_DELAY = 60;
    private static final int MAX_DELAY = 160;

    private static final net.minecraft.util.math.random.Random RANDOM =
            net.minecraft.util.math.random.Random.create();

    private RespawnWhisperManager() {}

    public static void tick(
            ServerPlayerEntity player,
            ServerWorld world,
            double cx, double cy, double cz,
            double radius
    ) {
        if (player.age % 20 != 0) return; // проверяем раз в секунду

        double px = player.getX();
        double py = player.getY();
        double pz = player.getZ();

        double dx = radius - Math.abs(px - cx);
        double dy = radius - Math.abs(py - cy);
        double dz = radius - Math.abs(pz - cz);

        double distanceToWall = Math.min(dx, Math.min(dy, dz));
        distanceToWall = MathHelper.clamp(distanceToWall, 0.0, radius);

        float t = 1.0f - (float)(distanceToWall / radius);
        t = MathHelper.clamp(t, 0.0f, 1.0f);

        // сглаживание (очень важно для атмосферы)
        float volume = MIN_VOLUME + t * t * (MAX_VOLUME - MIN_VOLUME);

        // шанс срабатывания зависит от близости
        int delay = MathHelper.lerp(t, MAX_DELAY, MIN_DELAY);
        if (player.age % delay != 0) return;

        // точка звука — ближайшая стена
        double sx = px;
        double sy = py;
        double sz = pz;

        if (dx <= dy && dx <= dz) {
            sx = cx + Math.signum(px - cx) * radius;
        } else if (dy <= dx && dy <= dz) {
            sy = cy + Math.signum(py - cy) * radius;
        } else {
            sz = cz + Math.signum(pz - cz) * radius;
        }

        world.playSound(
                null,
                sx, sy, sz,
                SoundEvents.AMBIENT_SOUL_SAND_VALLEY_ADDITIONS.value(),
                SoundCategory.AMBIENT,
                volume,
                0.8f + RANDOM.nextFloat() * 0.4f
        );
    }
}