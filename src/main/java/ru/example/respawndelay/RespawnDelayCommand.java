package ru.example.respawndelay;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

public class RespawnDelayCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    CommandManager.literal("respawndelay")
                            .requires(source -> source.hasPermissionLevel(2))
                            .then(CommandManager.literal("bossbar")
                                    .then(CommandManager.literal("on")
                                            .executes(ctx -> {
                                                RespawnDelayMod.BOSSBAR_ENABLED = true;
                                                ctx.getSource().sendFeedback(
                                                        () -> Text.literal("§aBossBar включён"),
                                                        true
                                                );
                                                return 1;
                                            })
                                    )
                                    .then(CommandManager.literal("off")
                                            .executes(ctx -> {
                                                RespawnDelayMod.BOSSBAR_ENABLED = false;
                                                ctx.getSource().sendFeedback(
                                                        () -> Text.literal("§cBossBar выключен"),
                                                        true
                                                );
                                                return 1;
                                            })
                                    )
                            )

                            .then(CommandManager.literal("get")
                                    .executes(ctx -> {
                                        int value = ctx.getSource().getServer()
                                                .getGameRules()
                                                .get(RespawnDelayMod.RESPAWN_DELAY_SECONDS)
                                                .get();

                                        ctx.getSource().sendFeedback(
                                                () -> Text.literal("§aRespawn delay: " + value + " сек."),
                                                false
                                        );
                                        return 1;
                                    })
                            )

                            .then(CommandManager.literal("set")
                                    .then(CommandManager.argument("seconds", IntegerArgumentType.integer(0))
                                            .executes(ctx -> {
                                                int seconds = IntegerArgumentType.getInteger(ctx, "seconds");

                                                ctx.getSource().getServer()
                                                        .getGameRules()
                                                        .get(RespawnDelayMod.RESPAWN_DELAY_SECONDS)
                                                        .set(seconds, ctx.getSource().getServer());

                                                ctx.getSource().sendFeedback(
                                                        () -> Text.literal("§aRespawn delay установлен: " + seconds + " сек."),
                                                        true
                                                );
                                                return 1;
                                            })
                                    )
                            )
            );
        });
    }
}
