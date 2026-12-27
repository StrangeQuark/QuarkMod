package com.strangequark.dreamdimension.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public record DreamReturnLocation(String dimension, double x, double y, double z, float yaw, float pitch) {
    public static final Codec<DreamReturnLocation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dimension").forGetter(DreamReturnLocation::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(DreamReturnLocation::x),
            Codec.DOUBLE.fieldOf("y").forGetter(DreamReturnLocation::y),
            Codec.DOUBLE.fieldOf("z").forGetter(DreamReturnLocation::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(DreamReturnLocation::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(DreamReturnLocation::pitch)
    ).apply(instance, DreamReturnLocation::new));

    public static DreamReturnLocation of(ResourceKey<Level> dimension, Vec3 pos, float yaw, float pitch) {
        return new DreamReturnLocation(dimension.identifier().toString(), pos.x, pos.y, pos.z, yaw, pitch);
    }

    public ResourceKey<Level> dimensionKey() {
        return ResourceKey.create(Registries.DIMENSION, Identifier.parse(this.dimension));
    }

    public Vec3 pos() {
        return new Vec3(this.x, this.y, this.z);
    }
}
