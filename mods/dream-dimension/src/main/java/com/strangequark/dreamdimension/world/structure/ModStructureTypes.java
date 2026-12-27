package com.strangequark.dreamdimension.world.structure;

import com.mojang.serialization.MapCodec;
import com.strangequark.dreamdimension.DreamDimensionMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

public final class ModStructureTypes {
    public static final StructureType<DreamVillageStructure> DREAM_VILLAGE = register("dream_village", DreamVillageStructure.CODEC);

    private ModStructureTypes() {
    }

    public static void registerStructureTypes() {
    }

    private static <S extends Structure> StructureType<S> register(String name, MapCodec<S> codec) {
        return Registry.register(BuiltInRegistries.STRUCTURE_TYPE, DreamDimensionMod.id(name), () -> codec);
    }
}
