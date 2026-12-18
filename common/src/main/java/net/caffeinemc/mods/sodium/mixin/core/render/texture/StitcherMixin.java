
package net.caffeinemc.mods.sodium.mixin.core.render.texture;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import net.minecraft.client.renderer.texture.Stitcher;

@Mixin(Stitcher.class)
public abstract class StitcherMixin<T extends Stitcher.Entry> {
    @Shadow
    @Final
    private List<Stitcher.Holder<T>> texturesToBeStitched;

    @Shadow
    @Final
    private List<Stitcher.Region<T>> storage;

    @Shadow
    private int storageX;

    @Shadow
    private int storageY;

    @Shadow
    private int mipLevel;

    @Shadow
    private int maxWidth;

    @Shadow
    private int maxHeight;

    /**
     * @author Sodium
     * @reason Find a compact layout for the texture atlas.
     */
    @Overwrite
    public void stitch() {
        List<Stitcher.Holder<T>> holders = new ArrayList<>(this.texturesToBeStitched);

        holders.sort(Comparator
                .comparingInt(Stitcher.Holder<T>::height).reversed()
                .thenComparing(Comparator.comparingInt(Stitcher.Holder<T>::width).reversed())
                .thenComparing(holder -> holder.entry().name().toString()));

        long totalArea = 0;
        int minWidth = 1;
        int minHeight = 1;

        for (Stitcher.Holder<T> holder : holders) {
            int width = holder.width();
            int height = holder.height();

            totalArea += (long) width * height;
            minWidth = Math.max(minWidth, width);
            minHeight = Math.max(minHeight, height);
        }

        int alignment = 1 << this.mipLevel;

        int bestWidth = this.maxWidth;
        int bestHeight = this.maxHeight;
        long bestArea = (long) bestWidth * bestHeight + 1;

        Stitcher.Region<T> bestRegion = null;

        for (int height = alignUp(minHeight, alignment);
             height <= this.maxHeight;
             height += alignment) {

            int width = Math.max(
                    alignUp(minWidth, alignment),
                    alignUp((int) ((totalArea + height - 1) / height), alignment)
            );

            int maxWidth = Math.min(
                    this.maxWidth,
                    (int) ((bestArea - 1) / height)
            );

            for (; width <= maxWidth; width += alignment) {
                Stitcher.Region<T> region = new Stitcher.Region<>(0, 0, width, height);

                boolean fits = true;

                for (Stitcher.Holder<T> holder : holders) {
                    if (!region.add(holder)) {
                        fits = false;
                        break;
                    }
                }

                if (!fits) {
                    continue;
                }

                long area = (long) width * height;

                if (area < bestArea ||
                        (area == bestArea && Math.max(width, height) < Math.max(bestWidth, bestHeight))) {

                    bestWidth = width;
                    bestHeight = height;
                    bestArea = area;
                    bestRegion = region;

                    maxWidth = Math.min(
                            maxWidth,
                            (int) ((bestArea - 1) / height)
                    );
                }
            }
        }

        if (bestRegion == null) {
            throw new IllegalStateException(
                    "Unable to pack texture atlas within the maximum texture size"
            );
        }

        this.storage.clear();
        this.storage.add(bestRegion);

        this.storageX = bestWidth;
        this.storageY = bestHeight;
    }

    private static int alignUp(int value, int alignment) {
        return ((value + alignment - 1) / alignment) * alignment;
    }
}
