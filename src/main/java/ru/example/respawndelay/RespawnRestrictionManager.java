package ru.example.respawndelay;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.item.ItemStack;

public class RespawnRestrictionManager {

    public static void register() {

        // ❌ Ломание блоков
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (!(player instanceof ServerPlayerEntity serverPlayer)) {
                return true;
            }
            return !RespawnWaitingUtil.isWaiting(serverPlayer);
        });

        // ❌ Атака сущностей
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (player instanceof ServerPlayerEntity serverPlayer
                    && RespawnWaitingUtil.isWaiting(serverPlayer)) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });

        // ❌ Использование предметов
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (player instanceof ServerPlayerEntity serverPlayer
                    && RespawnWaitingUtil.isWaiting(serverPlayer)) {
                return TypedActionResult.fail(ItemStack.EMPTY);
            }
            return TypedActionResult.pass(player.getStackInHand(hand));
        });

        // ❌ Взаимодействие с блоками
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (player instanceof ServerPlayerEntity serverPlayer
                    && RespawnWaitingUtil.isWaiting(serverPlayer)) {
                return ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity player) {
                if (RespawnWaitingUtil.isWaiting(player)) {
                    return false; // ❌ никакого урона
                }
            }
            return true;
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {

            if (RespawnWaitingUtil.isWaiting(oldPlayer)) {
                return; // ❌ игнорируем повторную "смерть"
            }
        });
    }
}
