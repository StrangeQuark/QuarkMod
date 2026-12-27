package com.strangequark.dreamdimension.potion;

import com.strangequark.dreamdimension.DreamDimensionMod;
import com.strangequark.dreamdimension.effect.ModStatusEffects;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import java.util.List;
import java.util.Optional;

public final class ModPotions {
    public static final int STRANGE_POTION_COLOR = 0x210033;
    public static final int RESTLESS_POTION_COLOR = 0x7442A8;

    public static final Holder<Potion> STRANGE_POTION = register(
            "strange_potion",
            "quarkmod.strange_potion"
    );
    public static final Holder<Potion> RESTLESS_POTION = register(
            "restless_potion",
            "quarkmod.restless_potion"
    );
    public static final Holder<Potion> DREAM_POTION = register(
            "dream_potion",
            "quarkmod.dream_potion",
            new MobEffectInstance(ModStatusEffects.DREAM_READINESS, 20 * 60, 0, false, true, true)
    );

    private ModPotions() {
    }

    public static void registerPotions() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries ->
                entries.accept(createStack(Items.POTION, DREAM_POTION))
        );
        CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((group, entries) -> {
            normalizeDreamPotionCreativeEntries(entries.getDisplayStacks());
            normalizeDreamPotionCreativeEntries(entries.getSearchTabStacks());
        });
    }

    public static boolean isDreamPotionFamily(ItemStack stack) {
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        return potionContents != null
                && (potionContents.is(STRANGE_POTION)
                || potionContents.is(RESTLESS_POTION)
                || potionContents.is(DREAM_POTION));
    }

    public static boolean isUnsupportedDreamPotionVariant(ItemStack stack) {
        return isDreamPotionFamily(stack)
                && (stack.is(Items.SPLASH_POTION)
                || stack.is(Items.LINGERING_POTION)
                || stack.is(Items.TIPPED_ARROW));
    }

    public static ItemStack createStack(Item item, Holder<Potion> potion) {
        ItemStack stack = PotionContents.createItemStack(item, potion);
        applyDreamPotionColor(stack);
        return stack;
    }

    public static void applyDreamPotionColor(ItemStack stack) {
        PotionContents potionContents = stack.get(DataComponents.POTION_CONTENTS);
        if (potionContents == null) {
            return;
        }

        Optional<Integer> color = colorFor(potionContents);
        if (color.isEmpty()) {
            return;
        }

        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(
                potionContents.potion(),
                color,
                potionContents.customEffects(),
                potionContents.customName()
        ));
    }

    private static Optional<Integer> colorFor(PotionContents potionContents) {
        if (potionContents.is(STRANGE_POTION)) {
            return Optional.of(STRANGE_POTION_COLOR);
        }
        if (potionContents.is(RESTLESS_POTION)) {
            return Optional.of(RESTLESS_POTION_COLOR);
        }
        return Optional.empty();
    }

    private static void normalizeDreamPotionCreativeEntries(List<ItemStack> stacks) {
        stacks.removeIf(ModPotions::isUnsupportedDreamPotionVariant);
        for (ItemStack stack : stacks) {
            applyDreamPotionColor(stack);
        }
    }

    private static Holder<Potion> register(
            String path,
            String baseName,
            MobEffectInstance... effects
    ) {
        return Registry.registerForHolder(
                BuiltInRegistries.POTION,
                ResourceKey.create(Registries.POTION, DreamDimensionMod.id(path)),
                new Potion(baseName, effects)
        );
    }
}
