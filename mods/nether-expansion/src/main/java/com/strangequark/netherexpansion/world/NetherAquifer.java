package com.strangequark.netherexpansion.world;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import org.jspecify.annotations.Nullable;

public record NetherAquifer(Aquifer.FluidPicker lavaPicker, int seaLevel) implements Aquifer.FluidPicker {
    @Override
    public Aquifer.FluidStatus computeFluid(int x, int y, int z) {
        return lavaPicker.computeFluid(x, y, z);
    }

    public Aquifer.FluidPicker aquiferPicker() {
        // Vanilla fills every cavity below the sea if its fluid is lava. Use water internally to keep the vanilla
        // aquifer's dry pockets and sea level, then turn its water into lava before terrain receives a block.
        Aquifer.FluidStatus sea = new Aquifer.FluidStatus(seaLevel, Blocks.WATER.defaultBlockState());
        return (x, y, z) -> {
            Aquifer.FluidStatus fluid = lavaPicker.computeFluid(x, y, z);
            return fluid.fluidLevel() == seaLevel && fluid.fluidType().is(Blocks.LAVA) ? sea : fluid;
        };
    }

    public Aquifer restoreLava(Aquifer aquifer) {
        return new Aquifer() {
            @Override
            public @Nullable BlockState computeSubstance(int x, int y, int z, double density) {
                BlockState block = aquifer.computeSubstance(x, y, z, density);
                return block == Blocks.WATER.defaultBlockState() ? Blocks.LAVA.defaultBlockState() : block;
            }

            @Override
            public boolean shouldScheduleFluidUpdate() {
                return aquifer.shouldScheduleFluidUpdate();
            }
        };
    }
}
