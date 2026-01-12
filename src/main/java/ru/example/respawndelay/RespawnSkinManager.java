package ru.example.respawndelay;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.GameMode;

import java.util.*;

public final class RespawnSkinManager {

    /* ================================================= */
    /* ================= GHOST SKIN ==================== */
    /* ================================================= */

    private static final String GHOST_VALUE =
            "ewogICJ0aW1lc3RhbXAiIDogMTc1NDMwOTUxMzczNywKICAicHJvZmlsZUlkIiA6ICIxMTM0OTAxMTU3ZTE0Yzg0OTE1YTNjMGY3M2RmYzM0NSIsCiAgInByb2ZpbGVOYW1lIiA6ICJab2xlZWV5IiwKICAic2lnbmF0dXJlUmVxdWlyZWQiIDogdHJ1ZSwKICAidGV4dHVyZXMiIDogewogICAgIlNLSU4iIDogewogICAgICAidXJsIiA6ICJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzc3ZTkzYmE4Yzk2MmJiZTMyYzk4OTk2ZjJlNTgzZGY3NmExMDVkOGMzMWExNmFjMzBhMWZlZjRiODdkNDQ2NTgiLAogICAgICAibWV0YWRhdGEiIDogewogICAgICAgICJtb2RlbCIgOiAic2xpbSIKICAgICAgfQogICAgfQogIH0KfQ==";

    private static final String GHOST_SIGNATURE =
            "jiWYvrES9WM5RlRLEx/WmfLXNMRuAAh5zAOVFmbe4YpSY4TLqhkeQt9eGULfEW/V2w0EYcwvdB5+DHFxOjcWtl5WhWxqpzGyi99ohQIgph8KOosULPZ/rigAIwGdy4uUi/PPLuJagYw+qi9sHqUZ1BcpbXcl2IpuF3pdOwlpK/DEeWnCfjh2CILOK77pK2cdyzHtV5xSah3+wGwRbOmGHlrNhqdZ7VbJkGlDAbjT2tmpOBjeE1o1DXewDjyLVrJzRvnoQSVzfMtemz9sjb/sO5SX55UeAifLjFBwgYxI1VK0fiKXmJifmSjToQ7pCFHn3qfLOJSxhrQtSAaeXQONyvWb6Th3C1YFs84zxrsF1TKnH9pB6D1vb0ytOYVDNBtpVqpg0LpAIQNzmnspwmka7uaoTSNxmI+vnUnD8/rxIG7pRe119lr4PV+7aRPtE18nXCgNh5/8IA5vQw3FObH9WToafsVlTJLDsJWoCB5gSxpQUfleqXhsTutqbF5RG7b76cwTX9KIdPtTqRLy8RjKRLsqpnmiSWjtD2Nt9isRvGxLYT2x9CtsVX16Ukibsk6mm5bviGMU2yhxcbnoH6qgf00A1owgsTOAb4jTOgRg31pNKxpV6nAFZd2cmI57eodpHhGHl4UC6Du3T7chBJnuFXg+LPv1zxWGiZVL+kjL6Ew=";

    /* ================================================= */
    /* ============== ORIGINAL STORAGE ================= */
    /* ================================================= */

    private static final Map<UUID, Collection<Property>> ORIGINAL_SKINS = new HashMap<>();

    private RespawnSkinManager() {}

    /* ================================================= */
    /* ================= APPLY GHOST =================== */
    /* ================================================= */

    public static void applyGhostSkin(ServerPlayerEntity player) {
        GameProfile profile = player.getGameProfile();
        UUID uuid = player.getUuid();

        // сохраняем оригинальный скин один раз
        ORIGINAL_SKINS.computeIfAbsent(
                uuid,
                u -> new ArrayList<>(profile.getProperties().get("textures"))
        );

        profile.getProperties().removeAll("textures");
        profile.getProperties().put(
                "textures",
                new Property("textures", GHOST_VALUE, GHOST_SIGNATURE)
        );

        forceClientRefresh(player);
    }

    /* ================================================= */
    /* ================= RESTORE ======================= */
    /* ================================================= */

    public static void restoreOriginalSkin(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        Collection<Property> original = ORIGINAL_SKINS.remove(uuid);
        if (original == null) return;

        GameProfile profile = player.getGameProfile();
        profile.getProperties().removeAll("textures");
        original.forEach(p -> profile.getProperties().put("textures", p));

        forceClientRefresh(player);
    }

    /* ================================================= */
    /* ================= INTERNAL ====================== */
    /* ================================================= */

    private static void forceClientRefresh(ServerPlayerEntity player) {
        var server = player.getServer();
        if (server == null) return;

        UUID uuid = player.getUuid();

        // убрать из tab-list
        server.getPlayerManager().sendToAll(
                new PlayerRemoveS2CPacket(List.of(uuid))
        );

        // добавить обратно
        server.getPlayerManager().sendToAll(
                new PlayerListS2CPacket(
                        EnumSet.of(PlayerListS2CPacket.Action.ADD_PLAYER),
                        List.of(player)
                )
        );

        // КЛЮЧЕВО: клиентский respawn → перечитывает GameProfile
        player.networkHandler.sendPacket(
                new PlayerRespawnS2CPacket(
                        player.getServerWorld().getDimensionKey(),
                        player.getServerWorld().getRegistryKey(),
                        player.getServerWorld().getSeed(),
                        player.interactionManager.getGameMode(),
                        player.interactionManager.getPreviousGameMode(),
                        false,
                        false,
                        (byte) PlayerRespawnS2CPacket.KEEP_ALL,
                        Optional.of(GlobalPos.create(
                                player.getServerWorld().getRegistryKey(),
                                player.getBlockPos()
                        )),
                        0
                )
        );

        // финальная синхронизация позиции
        player.updatePositionAndAngles(
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYaw(),
                player.getPitch()
        );
    }
}





