// Based on Moonlight Lib's TextureImage by MehVahdJukaar (https://github.com/MehVahdJukaar/Moonlight), GPL-3.0.
package com.immersive_nature.dynamicpack;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;

/** A texture (image and, for animated ones, its .mcmeta), split into its animation frames. Client only. */
public final class Texture implements AutoCloseable {

    private final NativeImage image;
    @Nullable
    private final byte[] mcmeta;
    private final int frameWidth;
    private final int frameHeight;
    private final int frameCount;
    private final int frameScale;

    private Texture(NativeImage image, @Nullable byte[] mcmeta, FrameSize frameSize) {
        this.image = image;
        this.mcmeta = mcmeta;
        this.frameWidth = frameSize.width();
        this.frameHeight = frameSize.height();
        this.frameScale = image.getWidth() / frameWidth;
        int frameScaleHeight = image.getHeight() / frameHeight;
        this.frameCount = frameScale * frameScaleHeight;
    }

    /** opens textures/(path).png, path like "minecraft:block/oak_leaves" */
    public static Texture open(ResourceManager manager, ResourceLocation relativePath) throws IOException {
        if (relativePath.getPath().endsWith(".png")) {
            relativePath = relativePath.withPath(relativePath.getPath().substring(0, relativePath.getPath().length() - 4));
        }
        ResourceLocation textureLoc = relativePath.withPath("textures/" + relativePath.getPath() + ".png");
        ResourceLocation metadataLoc = relativePath.withPath("textures/" + relativePath.getPath() + ".png.mcmeta");
        Resource resource = manager.getResource(textureLoc).orElseThrow(() ->
                new IOException("Failed to open texture at location " + textureLoc + ": no such file"));
        NativeImage image;
        try (InputStream in = resource.open()) {
            image = NativeImage.read(in);
        }
        byte[] mcmeta = null;
        FrameSize frameSize = new FrameSize(image.getWidth(), image.getHeight());
        var meta = manager.getResource(metadataLoc);
        if (meta.isPresent()) {
            try (InputStream in = meta.get().open()) {
                mcmeta = in.readAllBytes();
            }
            try {
                var animation = resource.metadata().getSection(AnimationMetadataSection.SERIALIZER);
                if (animation.isPresent()) frameSize = animation.get().calculateFrameSize(image.getWidth(), image.getHeight());
            } catch (Exception e) {
                image.close();
                throw new IOException("Failed to open texture at location " + relativePath + ": failed to read mcmeta file", e);
            }
        }
        return new Texture(image, mcmeta, frameSize);
    }

    public int imageWidth() {
        return image.getWidth();
    }

    public int imageHeight() {
        return image.getHeight();
    }

    public NativeImage getImage() {
        return image;
    }

    @Nullable
    public byte[] mcmeta() {
        return mcmeta;
    }

    public int getPixel(int x, int y) {
        return image.getPixelRGBA(x, y);
    }

    private int frameStartX(int frameIndex) {
        return (frameIndex % frameScale) * frameWidth;
    }

    private int frameStartY(int frameIndex) {
        return (frameIndex / frameScale) * frameHeight;
    }

    /** every pixel of every frame, frame by frame, column by column: (frame index, x, y) with x, y in the image */
    public void forEachFramePixel(FramePixelConsumer consumer) {
        for (int ind = 0; ind < frameCount; ind++) {
            int xOff = frameStartX(ind);
            int yOff = frameStartY(ind);
            for (int x = 0; x < frameWidth; x++) {
                for (int y = 0; y < frameHeight; y++) {
                    consumer.accept(ind, x + xOff, y + yOff);
                }
            }
        }
    }

    public Texture makeCopy() {
        NativeImage im = new NativeImage(this.imageWidth(), this.imageHeight(), false);
        im.copyFrom(image);
        return new Texture(im, mcmeta, new FrameSize(frameWidth, frameHeight));
    }

    /** transparent pixels get the background color, the others become fully opaque */
    public void makeOpaque(int backgroundColor) {
        forEachFramePixel((i, x, y) -> {
            int oldValue = image.getPixelRGBA(x, y);
            int alpha = FastColor.ABGR32.alpha(oldValue);
            if (alpha == 0) {
                image.setPixelRGBA(x, y, backgroundColor);
            } else {
                image.setPixelRGBA(x, y, FastColor.ABGR32.color(255, FastColor.ABGR32.blue(oldValue),
                        FastColor.ABGR32.green(oldValue), FastColor.ABGR32.red(oldValue)));
            }
        });
    }

    @Override
    public void close() {
        this.image.close();
    }

    @FunctionalInterface
    public interface FramePixelConsumer {
        void accept(int frameIndex, int x, int y);
    }
}
