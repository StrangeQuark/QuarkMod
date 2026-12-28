package com.strangequark.netherexpansion.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;

record NetherrackOreSprites(Map<Identifier, Identifier> overlays) implements SpriteSource {
    static final MapCodec<NetherrackOreSprites> CODEC = Codec.unboundedMap(Identifier.CODEC, Identifier.CODEC)
            .fieldOf("overlays").xmap(NetherrackOreSprites::new, NetherrackOreSprites::overlays);
    private static final Logger LOGGER = LoggerFactory.getLogger(NetherrackOreSprites.class);
    private static final Identifier NETHERRACK = Identifier.withDefaultNamespace("block/netherrack");

    @Override
    public void run(ResourceManager resources, Output output) {
        overlays.forEach((sprite, overlay) -> {
            // Resource packs can supply a complete replacement sprite or change the netherrack base.
            var replacement = resources.getResource(TEXTURE_ID_CONVERTER.idToFile(sprite));
            if (replacement.isPresent()) {
                output.add(sprite, replacement.get());
            } else {
                output.add(sprite, loader -> compose(resources, sprite, overlay));
            }
        });
    }

    private static @Nullable SpriteContents compose(ResourceManager resources, Identifier sprite, Identifier overlay) {
        try {
            Resource base = resources.getResourceOrThrow(TEXTURE_ID_CONVERTER.idToFile(NETHERRACK));
            var metadata = base.metadata();
            var animation = metadata.getSection(AnimationMetadataSection.TYPE);
            var texture = metadata.getSection(TextureMetadataSection.TYPE);
            try (var baseStream = base.open();
                 var oreStream = resources.open(TEXTURE_ID_CONVERTER.idToFile(overlay));
                 var minerals = NativeImage.read(oreStream)) {
                NativeImage netherrack = NativeImage.read(baseStream);
                try {
                    int width = netherrack.getWidth();
                    int height = netherrack.getHeight();
                    FrameSize frame = animation.map(section -> section.calculateFrameSize(width, height))
                            .orElseGet(() -> new FrameSize(width, height));
                    for (int y = 0; y < height; y++) {
                        int oreY = y % frame.height() * minerals.getHeight() / frame.height();
                        for (int x = 0; x < width; x++) {
                            int oreX = x % frame.width() * minerals.getWidth() / frame.width();
                            netherrack.setPixel(x, y, ARGB.alphaBlend(netherrack.getPixel(x, y), minerals.getPixel(oreX, oreY)));
                        }
                    }
                    return new SpriteContents(sprite, frame, netherrack, animation, List.of(), texture);
                } catch (RuntimeException exception) {
                    netherrack.close();
                    throw exception;
                }
            }
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("Could not build netherrack ore sprite {}", sprite, exception);
            return null;
        }
    }

    @Override
    public MapCodec<NetherrackOreSprites> codec() {
        return CODEC;
    }
}
