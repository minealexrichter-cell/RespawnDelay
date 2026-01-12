package ru.example.respawndelay;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public final class RespawnCubeVisualizer {

    private RespawnCubeVisualizer() {}

    private static final double RADIUS = 50.0;
    private static final double STEP = 2.5;

    private static final double FLOW_AMPLITUDE = 0.5;
    private static final double FLOW_SPEED = 0.05;

    private static final double REACT_DISTANCE = 10.0;
    private static final double PUSH_STRENGTH = 0.6;

    public static void render(ServerPlayerEntity player,
                              ServerWorld world,
                              double cx, double cy, double cz) {

        double time = world.getTime();

        renderXWall(player, world, cx - RADIUS, cy, cz, time);
        renderXWall(player, world, cx + RADIUS, cy, cz, time);

        renderZWall(player, world, cx, cy, cz - RADIUS, time);
        renderZWall(player, world, cx, cy, cz + RADIUS, time);

        renderYWall(player, world, cx, cy - RADIUS, cz, time);
        renderYWall(player, world, cx, cy + RADIUS, cz, time);
    }

    /* ================= WALLS ================= */

    private static void renderXWall(ServerPlayerEntity p, ServerWorld w,
                                    double x, double cy, double cz, double t) {

        for (double y = cy - RADIUS; y <= cy + RADIUS; y += STEP) {
            for (double z = cz - RADIUS; z <= cz + RADIUS; z += STEP) {

                spawnReactive(p, w, x, y, z, t);
            }
        }
    }

    private static void renderZWall(ServerPlayerEntity p, ServerWorld w,
                                    double cx, double cy, double z, double t) {

        for (double x = cx - RADIUS; x <= cx + RADIUS; x += STEP) {
            for (double y = cy - RADIUS; y <= cy + RADIUS; y += STEP) {

                spawnReactive(p, w, x, y, z, t);
            }
        }
    }

    private static void renderYWall(ServerPlayerEntity p, ServerWorld w,
                                    double cx, double y, double cz, double t) {

        for (double x = cx - RADIUS; x <= cx + RADIUS; x += STEP) {
            for (double z = cz - RADIUS; z <= cz + RADIUS; z += STEP) {

                spawnReactive(p, w, x, y, z, t);
            }
        }
    }

    /* ================= REACTIVE PARTICLE ================= */

    private static void spawnReactive(ServerPlayerEntity player,
                                      ServerWorld world,
                                      double x, double y, double z,
                                      double time) {

        Vec3d playerPos = player.getPos();
        Vec3d particlePos = new Vec3d(x, y, z);

        double distance = playerPos.distanceTo(particlePos);

        double flow = Math.sin(time * FLOW_SPEED + x * 0.1 + z * 0.1)
                * FLOW_AMPLITUDE;

        Vec3d offset = Vec3d.ZERO;

        int count = 1;

        if (distance < REACT_DISTANCE) {

            double strength =
                    1.0 - (distance / REACT_DISTANCE);

            Vec3d push =
                    particlePos.subtract(playerPos)
                            .normalize()
                            .multiply(PUSH_STRENGTH * strength);

            offset = push;

            flow *= 1.0 + strength * 2.0;
            count = 2 + (int)(strength * 3);
        }

        world.spawnParticles(
                player,
                ParticleTypes.SOUL_FIRE_FLAME,
                true,
                x + offset.x,
                y + flow + offset.y,
                z + offset.z,
                count,
                0.0, 0.0, 0.0,
                0.0
        );
    }
}


