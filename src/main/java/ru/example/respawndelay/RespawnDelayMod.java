package ru.example.respawndelay;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.world.GameRules;

public class RespawnDelayMod implements ModInitializer {

    public static boolean BOSSBAR_ENABLED = true;

    public static final GameRules.Key<GameRules.IntRule> RESPAWN_DELAY_SECONDS =
            GameRuleRegistry.register(
                    "respawnDelaySeconds",
                    GameRules.Category.PLAYER,
                    GameRuleFactory.createIntRule(10, 0)
            );

    @Override
    public void onInitialize() {
        RespawnManager.register();
        RespawnDelayCommand.register();
        RespawnRestrictionManager.register();
    }
}
