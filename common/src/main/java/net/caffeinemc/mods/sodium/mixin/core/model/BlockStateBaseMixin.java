package net.caffeinemc.mods.sodium.mixin.core.model;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
    /**
     * Face culling reference-compares occlusion shapes against {@link Shapes#block()},
     * but a face shape that covers the whole face can be a distinct instance (such as for the flat side of a stair block),
     * so occlusion can fail to cull faces that could be culled.
     */
    @ModifyExpressionValue(method = "initCache", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/shapes/VoxelShape;getFaceShape(Lnet/minecraft/core/Direction;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape sodium$internFullFaceShape(VoxelShape faceShape) {
        if (faceShape != Shapes.block() && !faceShape.isEmpty() && Block.isShapeFullBlock(faceShape)) {
            return Shapes.block();
        }

        return faceShape;
    }
}
