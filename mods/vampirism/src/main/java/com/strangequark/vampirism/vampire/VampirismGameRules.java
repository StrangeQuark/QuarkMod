package com.strangequark.vampirism.vampire;

import com.mojang.serialization.Codec;
import com.strangequark.vampirism.VampirismMod;
import net.minecraft.commands.arguments.BooleanArgument;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

public final class VampirismGameRules {
    public static final GameRule<Boolean> START_AS_VAMPIRE = Registry.register(
            BuiltInRegistries.GAME_RULE,
            VampirismMod.id("start_as_vampire"),
            new GameRule<>(GameRuleCategory.PLAYER, GameRuleType.BOOL, BooleanArgument.INSTANCE,
                    GameRuleTypeVisitor::visitBoolean, Codec.BOOL, enabled -> enabled ? 1 : 0,
                    false, FeatureFlagSet.of())
    );

    private VampirismGameRules() {
    }

    public static void register() {
    }

    public static boolean startAsVampire(ServerLevel world) {
        return world.getGameRules().get(START_AS_VAMPIRE);
    }
}
