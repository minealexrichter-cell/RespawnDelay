package ru.example.respawndelay;

import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class RespawnBossBarManager {

    private static final Map<UUID, ServerBossBar> BARS = new HashMap<>();

    private static ServerBossBar createBar() {
        return new ServerBossBar(
                Text.literal("§cВозрождение"),
                BossBar.Color.RED,
                BossBar.Style.NOTCHED_10 // 🔥 ДЕЛЕНИЯ
        );
    }

    public static void show(ServerPlayerEntity player) {
        BARS.computeIfAbsent(player.getUuid(), id -> {
            ServerBossBar bar = createBar();
            bar.addPlayer(player);
            return bar;
        });
    }

    public static void update(ServerPlayerEntity player,
                              long start,
                              long end,
                              long time) {

        ServerBossBar bar = BARS.get(player.getUuid());
        if (bar == null) return;

        float progress =
                1f - (float) (time - start) / (float) (end - start);

        bar.setPercent(MathHelper.clamp(progress, 0f, 1f));
    }

    public static void remove(ServerPlayerEntity player) {
        ServerBossBar bar = BARS.remove(player.getUuid());
        if (bar != null) {
            bar.removePlayer(player);
        }
    }
}
