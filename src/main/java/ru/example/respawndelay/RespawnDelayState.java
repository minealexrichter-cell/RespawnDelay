package ru.example.respawndelay;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RespawnDelayState extends PersistentState {

    private final Map<UUID, RespawnEntry> timers = new HashMap<>();

    public Map<UUID, RespawnEntry> getTimers() {
        return timers;
    }

    /* ================= GET ================= */

    public static RespawnDelayState get(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(
                RespawnDelayState::fromNbt,
                RespawnDelayState::new,
                "respawn_delay"
        );
    }

    /* ================= SAVE ================= */

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtList list = new NbtList();

        for (var entry : timers.entrySet()) {
            RespawnEntry r = entry.getValue();
            NbtCompound t = new NbtCompound();

            t.putUuid("uuid", entry.getKey());
            t.putLong("start", r.startTime);
            t.putLong("end", r.endTime);
            t.putString("world", r.deathWorld.getValue().toString());
            t.putDouble("x", r.deathX);
            t.putDouble("y", r.deathY);
            t.putDouble("z", r.deathZ);

            list.add(t);
        }

        nbt.put("timers", list);
        return nbt;
    }

    public static RespawnDelayState fromNbt(NbtCompound nbt) {
        RespawnDelayState state = new RespawnDelayState();
        NbtList list = nbt.getList("timers", 10);

        for (int i = 0; i < list.size(); i++) {
            NbtCompound t = list.getCompound(i);

            UUID uuid = t.getUuid("uuid");
            long start = t.getLong("start");
            long end = t.getLong("end");

            RegistryKey<World> world =
                    RegistryKey.of(
                            RegistryKeys.WORLD,
                            new Identifier(t.getString("world"))
                    );

            double x = t.getDouble("x");
            double y = t.getDouble("y");
            double z = t.getDouble("z");

            state.timers.put(
                    uuid,
                    new RespawnEntry(start, end, world, x, y, z)
            );
        }

        return state;
    }

    /* ================= ENTRY ================= */

    public static class RespawnEntry {
        public final long startTime;
        public final long endTime;
        public boolean flightRestored = false;

        public final RegistryKey<World> deathWorld;
        public final double deathX;
        public final double deathY;
        public final double deathZ;

        public boolean positioned = false;

        public RespawnEntry(long startTime, long endTime,
                            RegistryKey<World> world,
                            double x, double y, double z) {
            this.startTime = startTime;
            this.endTime = endTime;
            this.deathWorld = world;
            this.deathX = x;
            this.deathY = y;
            this.deathZ = z;
        }
    }
}
