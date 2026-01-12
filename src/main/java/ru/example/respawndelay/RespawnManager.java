package ru.example.respawndelay;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.registry.RegistryKey;
import ru.example.respawndelay.api.RespawnEndCallback;
import ru.example.respawndelay.api.RespawnReconnectCallback;
import ru.example.respawndelay.api.RespawnStartCallback;
import ru.example.respawndelay.api.RespawnTickCallback;
import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;
import ru.example.respawndelay.api.ApiSmokeTest;



public final class RespawnManager {
    private static final Queue<Runnable> NEXT_TICK = new ConcurrentLinkedQueue<>();

    private static void nextTick(Runnable task) {
        NEXT_TICK.add(task);
    }

    public static final double RADIUS = 50.0;

    /* ====================================================== */
    /* ================= DEATH CAPTURE ====================== */
    /* ====================================================== */

    private static final Map<UUID, DeathData> LAST_DEATH = new HashMap<>();

    private record DeathData(
            RegistryKey<World> world,
            double x,
            double y,
            double z
    ) {}

    /* ====================================================== */
    /* ================= POSITION LIMIT ===================== */
    /* ====================================================== */

    private static void clampPosition(ServerPlayerEntity player,
                                      RespawnDelayState.RespawnEntry e) {

        double x = MathHelper.clamp(player.getX(), e.deathX - RADIUS, e.deathX + RADIUS);
        double y = MathHelper.clamp(player.getY(), e.deathY - RADIUS, e.deathY + RADIUS);
        double z = MathHelper.clamp(player.getZ(), e.deathZ - RADIUS, e.deathZ + RADIUS);

        if (x != player.getX() || y != player.getY() || z != player.getZ()) {
            player.teleport(x, y, z);
        }
    }
    private static void enableGhostFlight(ServerPlayerEntity player) {
        player.sendAbilitiesUpdate();
    }

    /* ====================================================== */
    /* ================= REGISTER =========================== */
    /* ====================================================== */

    public static void register() {

        /* ========== CAPTURE REAL DEATH POSITION ========== */

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (!(entity instanceof ServerPlayerEntity player)) return;

            LAST_DEATH.put(
                    player.getUuid(),
                    new DeathData(
                            player.getServerWorld().getRegistryKey(),
                            player.getX(),
                            player.getY(),
                            player.getZ()
                    )
            );
        });

        /* ========== AFTER RESPAWN ========== */

        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {

            if (newPlayer.hasPermissionLevel(6)) return;

            DeathData death = LAST_DEATH.remove(newPlayer.getUuid());
            if (death == null) return;

            int delaySeconds = newPlayer.getServer()
                    .getGameRules()
                    .get(RespawnDelayMod.RESPAWN_DELAY_SECONDS)
                    .get();

            if (delaySeconds <= 0) return;

            ServerWorld world = newPlayer.getServer().getOverworld();
            RespawnDelayState state = RespawnDelayState.get(world);

            long start = world.getTime();
            long end = start + delaySeconds * 20L;

            state.getTimers().put(
                    newPlayer.getUuid(),
                    new RespawnDelayState.RespawnEntry(
                            start,
                            end,
                            death.world(),
                            death.x(),
                            death.y(),
                            death.z()
                    )
            );
            state.markDirty();
            RespawnStartCallback.EVENT.invoker().onRespawnStart(
                    newPlayer,
                    start,
                    end
            );

            RespawnWaitingUtil.enter(newPlayer);
            RespawnBossBarManager.show(newPlayer);
            newPlayer.getAbilities().allowFlying = false;
            newPlayer.sendAbilitiesUpdate();
            RespawnGhostGlideManager.start(newPlayer);

// ⬇️ КРИТИЧЕСКИ ВАЖНО
            nextTick(() -> {
                ServerPlayerEntity p =
                        newPlayer.getServer()
                                .getPlayerManager()
                                .getPlayer(newPlayer.getUuid());

                if (p != null) {
                    RespawnSkinManager.applyGhostSkin(p);
                }
            });

            newPlayer.sendMessage(
                    Text.literal("§eВозрождение через " + delaySeconds + " сек."),
                    false
            );
        });

        /* ========== SERVER TICK ========== */

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Runnable task;
            while ((task = NEXT_TICK.poll()) != null) {
                task.run();
            }
            ServerWorld world = server.getOverworld();
            RespawnDelayState state = RespawnDelayState.get(world);

            long time = world.getTime();

            Iterator<Map.Entry<UUID, RespawnDelayState.RespawnEntry>> it =
                    state.getTimers().entrySet().iterator();

            while (it.hasNext()) {
                Map.Entry<UUID, RespawnDelayState.RespawnEntry> entry = it.next();
                UUID uuid = entry.getKey();
                RespawnDelayState.RespawnEntry data = entry.getValue();

                ServerPlayerEntity player =
                        server.getPlayerManager().getPlayer(uuid);

                /* ===== ONE-TIME TELEPORT TO DEATH POSITION ===== */

                if (player != null && !data.positioned) {

                    player.getHungerManager().setFoodLevel(20);
                    player.getHungerManager().setSaturationLevel(20.0f);

                    ServerWorld deathWorld = server.getWorld(data.deathWorld);
                    if (deathWorld != null) {

                        Vec3d safe = findSafePosition(
                                deathWorld,
                                new Vec3d(data.deathX, data.deathY, data.deathZ)
                        );

                        player.teleport(
                                deathWorld,
                                safe.x,
                                safe.y,
                                safe.z,
                                player.getYaw(),
                                player.getPitch()
                        );

                        // 🔥 КРИТИЧНО
                        player.setNoGravity(false);
                        player.setVelocity(Vec3d.ZERO);

                        enableGhostFlight(player);
                    }

                    data.positioned = true;
                }

                /* ===== TIMER FINISHED ===== */

                if (time >= data.endTime) {

                    if (player != null) {

                        teleportToSpawn(player, server);
                        RespawnWaitingUtil.exit(player);
                        RespawnBossBarManager.remove(player);
                        player.setNoGravity(false);
                        RespawnGhostGlideManager.stop(player);
                        nextTick(() -> {
                            ServerPlayerEntity p =
                                    server.getPlayerManager().getPlayer(uuid);
                            if (p != null) {
                                RespawnSkinManager.restoreOriginalSkin(p);
                            }
                        });

                        player.sendMessage(
                                Text.literal("§aВы возродились!"),
                                false
                        );
                    }
                    if (player != null) {
                        RespawnEndCallback.EVENT.invoker().onRespawnEnd(player);
                    }

                    it.remove();
                    state.markDirty();
                    continue;
                }

                /* ===== TIMER RUNNING ===== */

                if (player != null && data.positioned) {
                    int ticksLeft = (int)(data.endTime - time);
                    if (!data.flightRestored) {
                        player.getAbilities().allowFlying = true;
                        player.getAbilities().flying = true;
                        player.sendAbilitiesUpdate();
                        data.flightRestored = true;
                    }
                    RespawnTickCallback.EVENT.invoker().onRespawnTick(
                            player,
                            ticksLeft
                    );
                    player.setNoGravity(false);

                    clampPosition(player, data);
                    RespawnGhostGlideManager.tick(player);

                    RespawnCubeVisualizer.render(
                            player,
                            player.getServerWorld(),
                            data.deathX,
                            data.deathY,
                            data.deathZ
                    );

                    RespawnWhisperManager.tick(
                            player,
                            world,
                            data.deathX,
                            data.deathY,
                            data.deathZ,
                            RADIUS
                    );

                    RespawnBossBarManager.show(player);
                    RespawnBossBarManager.update(
                            player,
                            data.startTime,
                            data.endTime,
                            time
                    );
                }
            }
        });

        /* ========== JOIN ========== */

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            ServerWorld world = player.getServerWorld();

            RespawnDelayState state = RespawnDelayState.get(world);
            RespawnDelayState.RespawnEntry entry =
                    state.getTimers().get(player.getUuid());

            if (entry == null) {
                RespawnWaitingUtil.forceClear(player);
                RespawnBossBarManager.remove(player);
                return;
            }
            RespawnReconnectCallback.EVENT.invoker().onReconnect(player);
            if (entry != null) {
                nextTick(() -> RespawnSkinManager.applyGhostSkin(player));
                player.getAbilities().allowFlying = true;
                player.getAbilities().flying = true;
                player.sendAbilitiesUpdate();
            }

            long time = world.getTime();

            if (time >= entry.endTime) {
                state.getTimers().remove(player.getUuid());
                state.markDirty();

                teleportToSpawn(player, server);
                RespawnWaitingUtil.forceClear(player);
                RespawnWaitingUtil.enter(player);
                RespawnBossBarManager.remove(player);
                player.getAbilities().allowFlying = false;
                player.sendAbilitiesUpdate();
                return;
            }

            // 🔥 ПОЛНАЯ ПЕРЕИНИЦИАЛИЗАЦИЯ РЕЖИМА ОЖИДАНИЯ
            RespawnWaitingUtil.forceClear(player);
            RespawnWaitingUtil.enter(player);
            RespawnSkinManager.applyGhostSkin(player);

            RespawnBossBarManager.remove(player);
            RespawnBossBarManager.show(player);
        });
    }

    /* ====================================================== */
    /* ================= SAFE POSITION ====================== */
    /* ====================================================== */

    private static Vec3d findSafePosition(ServerWorld world, Vec3d origin) {

        for (int dy = 0; dy <= 4; dy++) {
            Vec3d up = origin.add(0, dy, 0);
            if (world.isAir(BlockPos.ofFloored(up))
                    && world.isAir(BlockPos.ofFloored(up).up())) {
                return up;
            }
        }

        return origin.add(0, 1, 0);
    }

    /* ====================================================== */
    /* ================= TELEPORT =========================== */
    /* ====================================================== */

    private static void teleportToSpawn(ServerPlayerEntity player,
                                        MinecraftServer server) {

        ServerWorld spawnWorld =
                server.getWorld(player.getSpawnPointDimension());

        if (spawnWorld == null) {
            spawnWorld = server.getOverworld();
        }

        var pos = player.getSpawnPointPosition();
        if (pos == null) {
            pos = spawnWorld.getSpawnPos();
        }

        player.teleport(
                spawnWorld,
                pos.getX() + 0.5,
                pos.getY(),
                pos.getZ() + 0.5,
                player.getYaw(),
                player.getPitch()
        );
    }
}

