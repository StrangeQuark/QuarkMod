package com.strangequark.vampirism.item;

import com.strangequark.vampirism.VampirismMod;
import com.strangequark.vampirism.entity.ModEntities;
import com.strangequark.vampirism.vampire.BloodType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumable;
import java.util.function.Function;

public final class ModItems {
    public static final Item ANIMAL_BLOOD_BOTTLE = register(
            "animal_blood_bottle",
            settings -> new BloodBottleItem(settings, BloodType.ANIMAL.bottleThirst(), BloodType.ANIMAL.saturationModifier()),
            bloodBottleSettings()
    );
    public static final Item HUMANOID_BLOOD_BOTTLE = register(
            "humanoid_blood_bottle",
            settings -> new BloodBottleItem(settings, BloodType.HUMANOID.bottleThirst(), BloodType.HUMANOID.saturationModifier()),
            bloodBottleSettings()
    );
    public static final Item ILLAGER_BLOOD_BOTTLE = register(
            "illager_blood_bottle",
            settings -> new BloodBottleItem(settings, BloodType.ILLAGER.bottleThirst(), BloodType.ILLAGER.saturationModifier()),
            bloodBottleSettings()
    );
    public static final Item WITCH_BLOOD_BOTTLE = register(
            "witch_blood_bottle",
            settings -> new BloodBottleItem(settings, BloodType.WITCH.bottleThirst(), BloodType.WITCH.saturationModifier()),
            bloodBottleSettings()
    );
    public static final Item BLOOD_SIPHON = register(
            "blood_siphon",
            BloodSiphonItem::new,
            new Item.Properties()
                    .stacksTo(1)
                    .component(DataComponents.CUSTOM_DATA, BloodSiphonItem.createSiphonData())
    );
    public static final Item VAMPIRIC_BLOOD = register(
            "vampiric_blood",
            VampiricBloodItem::new,
            new Item.Properties()
                    .stacksTo(16)
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .food(
                            new FoodProperties(0, 0.0F, true),
                            Consumable.builder()
                                    .consumeSeconds(1.6F)
                                    .animation(ItemUseAnimation.DRINK)
                                    .sound(SoundEvents.HONEY_DRINK)
                                    .hasConsumeParticles(false)
                                    .build()
                    )
    );

    public static final Item VAMPIRE_SPAWN_EGG = register(
            "vampire_spawn_egg",
            settings -> new SpawnEggItem(settings.spawns(ModEntities.VAMPIRE)),
            new Item.Properties()
    );

    private ModItems() {
    }

    public static void registerModItems() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
            entries.accept(ANIMAL_BLOOD_BOTTLE);
            entries.accept(HUMANOID_BLOOD_BOTTLE);
            entries.accept(ILLAGER_BLOOD_BOTTLE);
            entries.accept(WITCH_BLOOD_BOTTLE);
            entries.accept(VAMPIRIC_BLOOD);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> entries.accept(BLOOD_SIPHON));
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> entries.accept(VAMPIRE_SPAWN_EGG));
    }

    public static Item bloodBottleFor(BloodType bloodType) {
        return switch (bloodType) {
            case ANIMAL -> ANIMAL_BLOOD_BOTTLE;
            case HUMANOID -> HUMANOID_BLOOD_BOTTLE;
            case ILLAGER -> ILLAGER_BLOOD_BOTTLE;
            case WITCH -> WITCH_BLOOD_BOTTLE;
        };
    }

    private static Item.Properties bloodBottleSettings() {
        return new Item.Properties()
                .stacksTo(16)
                .usingConvertsTo(Items.GLASS_BOTTLE)
                .component(
                        DataComponents.CONSUMABLE,
                        Consumable.builder()
                                .consumeSeconds(1.6F)
                                .animation(ItemUseAnimation.DRINK)
                                .sound(SoundEvents.HONEY_DRINK)
                                .hasConsumeParticles(false)
                                .build()
                );
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties settings) {
        Identifier id = Identifier.fromNamespaceAndPath(VampirismMod.REGISTRY_NAMESPACE, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        T item = factory.apply(settings.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
}
